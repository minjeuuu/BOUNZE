package com.example.orng.ui.studio

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.data.TrackEntity
import com.example.orng.social.BounzeListenerProfile
import com.example.orng.social.BounzeProfilePlaylist
import com.example.orng.social.BounzeSharedTrackAttachment
import com.example.orng.social.BounzeSocialEngine
import com.example.ui.theme.LocalOrngTokens
import com.example.ui.theme.OrngThemeTokens
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

// ─────────────────────────────────────────────────────────────────────────────
// EDITORIAL LISTENER PROFILE PALETTE (MATTE GRAPHITE / WARM STUDIO BONE)
// ─────────────────────────────────────────────────────────────────────────────

@Immutable
private data class ListenerProfilePalette(
    val isDark: Boolean,
    val canvasBg: Color,
    val cardSurface: Color,
    val elevatedSurface: Color,
    val recessedWell: Color,
    val hairline: Color,
    val hairlineStrong: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val accent: Color,
    val onAccent: Color,
    val liveGreen: Color
)

@Composable
private fun rememberListenerProfilePalette(tokens: OrngThemeTokens): ListenerProfilePalette {
    val isDark = tokens.palette.isDark
    val accent = tokens.palette.accent
    val onAccent = if (accent.luminance() > 0.44f) Color(0xFF121317) else Color(0xFFF8F7F4)
    return remember(isDark, accent, onAccent) {
        if (isDark) {
            ListenerProfilePalette(
                isDark = true,
                canvasBg = Color(0xFF141519),
                cardSurface = Color(0xFF1B1D23),
                elevatedSurface = Color(0xFF23262F),
                recessedWell = Color(0xFF101216),
                hairline = Color.White.copy(alpha = 0.08f),
                hairlineStrong = Color.White.copy(alpha = 0.16f),
                inkPrimary = Color(0xFFF4F1EA),
                inkSecondary = Color(0xFFA6AAB6),
                inkMuted = Color(0xFF727786),
                accent = accent,
                onAccent = onAccent,
                liveGreen = Color(0xFF22C55E)
            )
        } else {
            ListenerProfilePalette(
                isDark = false,
                canvasBg = Color(0xFFF4F1EA),
                cardSurface = Color(0xFFFAF8F3),
                elevatedSurface = Color(0xFFFFFFFF),
                recessedWell = Color(0xFFEAE5DA),
                hairline = Color(0xFF141519).copy(alpha = 0.09f),
                hairlineStrong = Color(0xFF141519).copy(alpha = 0.18f),
                inkPrimary = Color(0xFF141519),
                inkSecondary = Color(0xFF525663),
                inkMuted = Color(0xFF7C808E),
                accent = accent,
                onAccent = onAccent,
                liveGreen = Color(0xFF16A34A)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// HELPER MODELS & UTILITIES
// ─────────────────────────────────────────────────────────────────────────────

@Immutable
private data class RecentlyPlayedEntry(
    val trackId: String,
    val title: String,
    val artist: String,
    val album: String,
    val artUri: String,
    val accentColor: Color
)

@Immutable
private data class MutualArtistEntry(
    val name: String,
    val subtitle: String,
    val artUri: String,
    val accentColor: Color
)

private fun formatCompactNumber(value: Int): String {
    return when {
        value >= 1_000_000 -> String.format(Locale.US, "%.1fM", value / 1_000_000f)
        value >= 10_000 -> String.format(Locale.US, "%dK", value / 1_000)
        value >= 1_000 -> String.format(Locale.US, "%.1fK", value / 1_000f)
        else -> value.toString()
    }
}

private fun initialsForName(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.size >= 2 -> "${parts[0].first()}${parts[1].first()}".uppercase(Locale.US)
        parts.size == 1 -> parts[0].take(2).uppercase(Locale.US)
        else -> "BZ"
    }
}

private fun parseColorHexSafe(hex: String, fallback: Color): Color {
    return runCatching {
        val cleaned = hex.trim().removePrefix("#")
        when (cleaned.length) {
            6 -> Color(0xFF000000L or cleaned.toLong(16))
            8 -> Color(cleaned.toLong(16))
            else -> fallback
        }
    }.getOrDefault(fallback)
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    runCatching {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, text))
    }
}

private fun shareProfileInvite(context: Context, displayName: String, handle: String, code: String) {
    runCatching {
        val shareBody = "Follow $displayName ($handle) on BOUNZE!\nProfile code: $code"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "BOUNZE! Listener Profile — $displayName")
            putExtra(Intent.EXTRA_TEXT, shareBody)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Share Listener Profile").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }
}

private fun deriveEffectivePlaylists(
    myPlaylists: List<BounzeProfilePlaylist>,
    tracks: List<TrackEntity>
): List<BounzeProfilePlaylist> {
    if (myPlaylists.isNotEmpty()) return myPlaylists
    if (tracks.isEmpty()) {
        return listOf(
            BounzeProfilePlaylist("seed_pl_1", "Late Night Rotation", 16, "Electronic", 0xFF7B61FF),
            BounzeProfilePlaylist("seed_pl_2", "Warm Analog Sessions", 12, "Neo-Soul", 0xFFFF9F1C),
            BounzeProfilePlaylist("seed_pl_3", "Midnight City Drive", 20, "City Pop", 0xFFFF5E7E)
        )
    }
    val byGenre = tracks
        .groupBy { it.genre.ifBlank { "Favorites" } }
        .entries
        .sortedByDescending { it.value.size }
        .take(5)
    val swatches = BounzeSocialEngine.availableAccentSwatches
    return byGenre.mapIndexed { idx, (genre, list) ->
        BounzeProfilePlaylist(
            id = "auto_pl_${idx}_${genre.lowercase(Locale.US)}",
            title = if (idx == 0) "Heavy Rotation" else "$genre Essentials",
            trackCount = list.size,
            moodTag = genre,
            accentHex = swatches[idx % swatches.size]
        )
    }
}

private fun selectMosaicArtUris(
    playlist: BounzeProfilePlaylist,
    tracks: List<TrackEntity>,
    fallbackPinned: List<BounzeSharedTrackAttachment> = emptyList()
): List<String> {
    val moodKey = playlist.moodTag.lowercase(Locale.US)
    val matchingTracks = tracks.filter {
        it.artUri?.isNotBlank() == true && (
            it.genre.lowercase(Locale.US).contains(moodKey) ||
                it.moodTags.lowercase(Locale.US).contains(moodKey)
            )
    }
    val anyArtTracks = tracks.filter { it.artUri?.isNotBlank() == true }
    val pinnedArts = fallbackPinned.map { it.artUri }.filter { it.isNotBlank() }

    val seedOffset = abs(playlist.id.hashCode()) % anyArtTracks.size.coerceAtLeast(1)
    val rotated = if (anyArtTracks.isNotEmpty()) {
        anyArtTracks.drop(seedOffset) + anyArtTracks.take(seedOffset)
    } else {
        emptyList()
    }
    return (matchingTracks.mapNotNull { it.artUri } + pinnedArts + rotated.mapNotNull { it.artUri })
        .distinct()
        .take(4)
}

private fun computeMutualArtists(
    friend: BounzeListenerProfile,
    libraryTracks: List<TrackEntity>
): List<MutualArtistEntry> {
    val friendGenresLower = friend.favoriteGenres.map { it.lowercase(Locale.US) }.toSet()
    val result = mutableListOf<MutualArtistEntry>()
    val seen = hashSetOf<String>()
    val swatches = BounzeSocialEngine.availableAccentSwatches

    // 1. Artists from user's library whose genre overlaps friend's favorite genres
    libraryTracks
        .filter { tr ->
            tr.artist.isNotBlank() && friendGenresLower.any { g ->
                tr.genre.lowercase(Locale.US).contains(g) || tr.moodTags.lowercase(Locale.US).contains(g)
            }
        }
        .groupBy { it.artist.trim() }
        .entries
        .sortedByDescending { it.value.size }
        .take(6)
        .forEachIndexed { idx, (artist, group) ->
            if (seen.add(artist.lowercase(Locale.US))) {
                val sample = group.first()
                result.add(
                    MutualArtistEntry(
                        name = artist,
                        subtitle = sample.genre.ifBlank { "Shared taste" },
                        artUri = sample.artUri.orEmpty(),
                        accentColor = Color(swatches[abs(artist.hashCode() + idx) % swatches.size])
                    )
                )
            }
        }

    // 2. Artists from friend's currently playing & pinned tracks
    if (friend.nowPlayingArtist.isNotBlank() && seen.add(friend.nowPlayingArtist.lowercase(Locale.US))) {
        result.add(
            MutualArtistEntry(
                name = friend.nowPlayingArtist,
                subtitle = "Listening now",
                artUri = friend.nowPlayingArtUrl,
                accentColor = Color(friend.accentHex)
            )
        )
    }
    friend.pinnedTracks.forEach { att ->
        if (att.artist.isNotBlank() && seen.add(att.artist.lowercase(Locale.US))) {
            result.add(
                MutualArtistEntry(
                    name = att.artist,
                    subtitle = att.album.ifBlank { "Pinned favorite" },
                    artUri = att.artUri,
                    accentColor = Color(swatches[abs(att.artist.hashCode()) % swatches.size])
                )
            )
        }
    }

    // 3. Fallback artists from user's top library artists if list is still compact
    if (result.size < 4 && libraryTracks.isNotEmpty()) {
        libraryTracks
            .filter { it.artist.isNotBlank() }
            .groupBy { it.artist.trim() }
            .entries
            .sortedByDescending { it.value.size }
            .forEach { (artist, group) ->
                if (result.size < 6 && seen.add(artist.lowercase(Locale.US))) {
                    val sample = group.first()
                    result.add(
                        MutualArtistEntry(
                            name = artist,
                            subtitle = sample.genre.ifBlank { "In your library" },
                            artUri = sample.artUri.orEmpty(),
                            accentColor = Color(swatches[abs(artist.hashCode()) % swatches.size])
                        )
                    )
                }
            }
    }

    return result.take(8)
}

// ─────────────────────────────────────────────────────────────────────────────
// BESPOKE CANVAS & HARDWARE-PRECISION APPLE MUSIC COMPONENTS
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun ProfileAvatarHeroCanvas(
    displayName: String,
    ringAccent: Color,
    isLiveListening: Boolean,
    palette: ListenerProfilePalette,
    size: Dp,
    avatarUrl: String = "",
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val infinite = rememberInfiniteTransition(label = "profile_avatar_luminous")
    val livePulse by infinite.animateFloat(
        initialValue = 0.62f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "avatar_live_dot_pulse"
    )
    val rimBreath by infinite.animateFloat(
        initialValue = 0.48f,
        targetValue = 0.88f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "avatar_luminous_rim"
    )

    val outerStrokeGap = if (size >= 84.dp) 6.dp else 4.dp
    val innerPortraitSize = size - (outerStrokeGap * 2)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val maxR = this.size.minDimension / 2f

            // Subtle radial luminous halo behind the rim
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ringAccent.copy(alpha = (if (isLiveListening) 0.22f else 0.12f) * rimBreath),
                        ringAccent.copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxR
                ),
                radius = maxR,
                center = center
            )

            // Precision luminous outer rim
            val rimRadius = maxR - 1.5.dp.toPx()
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        ringAccent.copy(alpha = if (isLiveListening) 0.90f else 0.42f),
                        ringAccent.copy(alpha = if (isLiveListening) 0.28f else 0.14f),
                        palette.hairlineStrong,
                        ringAccent.copy(alpha = if (isLiveListening) 0.72f else 0.34f),
                        ringAccent.copy(alpha = if (isLiveListening) 0.90f else 0.42f)
                    ),
                    center = center
                ),
                radius = rimRadius,
                center = center,
                style = Stroke(width = if (size >= 84.dp) 2.dp.toPx() else 1.5.dp.toPx())
            )
        }

        // Inner circular portrait disc
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(innerPortraitSize)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            ringAccent.copy(alpha = if (palette.isDark) 0.32f else 0.24f),
                            palette.elevatedSurface
                        )
                    )
                )
                .border(1.dp, palette.hairline, CircleShape)
        ) {
            if (avatarUrl.isNotBlank()) {
                AsyncImage(
                    model = avatarUrl,
                    contentDescription = displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = initialsForName(displayName),
                    color = palette.inkPrimary,
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = (size.value * 0.29f).sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Live listening status indicator dot
        if (isLiveListening) {
            val dotOuter = (size.value * 0.22f).coerceIn(13f, 20f).dp
            val dotPad = if (size >= 84.dp) 3.dp else 2.2.dp
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-2).dp, y = (-2).dp)
                    .size(dotOuter)
                    .clip(CircleShape)
                    .background(palette.canvasBg)
                    .padding(dotPad)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(palette.liveGreen.copy(alpha = livePulse))
                )
            }
        }
    }
}

@Composable
private fun LiveThreeBarIndicator(
    barColor: Color,
    isActive: Boolean = true,
    width: Dp = 15.dp,
    height: Dp = 14.dp,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "live_three_bar_eq")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1280, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "three_bar_phase"
    )
    Canvas(modifier = modifier.size(width = width, height = height)) {
        val barCount = 3
        val barWidth = (size.width * 0.24f).coerceAtLeast(2.2.dp.toPx())
        val gap = (size.width - barCount * barWidth) / (barCount - 1)
        val phaseOffsets = floatArrayOf(0f, 1.9f, 3.6f)
        val speedScales = floatArrayOf(1f, 1.35f, 0.88f)
        for (i in 0 until barCount) {
            val hFrac = if (isActive) {
                0.24f + 0.72f * ((sin(phase * speedScales[i] + phaseOffsets[i]) + 1f) * 0.5f)
            } else {
                0.22f + i * 0.14f
            }
            val barH = (size.height * hFrac).coerceAtLeast(2.5.dp.toPx())
            val x = i * (barWidth + gap)
            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, size.height - barH),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
private fun EditorialArtworkSquare(
    artUri: String,
    title: String,
    accent: Color,
    palette: ListenerProfilePalette,
    size: Dp,
    cornerRadius: Dp = 12.dp,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(palette.recessedWell)
            .border(1.dp, palette.hairline, RoundedCornerShape(cornerRadius))
    ) {
        if (artUri.isNotBlank()) {
            AsyncImage(
                model = artUri,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val seed = abs(title.hashCode())
            Canvas(modifier = Modifier.fillMaxSize()) {
                val baseDark = if (palette.isDark) Color(0xFF191C24) else Color(0xFFE7E1D5)
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            accent.copy(alpha = if (palette.isDark) 0.42f else 0.34f),
                            baseDark
                        ),
                        start = Offset.Zero,
                        end = Offset(this.size.width, this.size.height)
                    )
                )
                val center = Offset(this.size.width * 0.5f, this.size.height * 0.5f)
                val discR = this.size.minDimension * 0.36f
                drawCircle(
                    color = Color(0xFF12141A).copy(alpha = 0.85f),
                    radius = discR,
                    center = center
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.12f),
                    radius = discR * 0.78f,
                    center = center,
                    style = Stroke(width = 0.8.dp.toPx())
                )
                drawCircle(
                    color = accent.copy(alpha = 0.92f),
                    radius = discR * 0.36f,
                    center = center
                )
                drawCircle(
                    color = baseDark,
                    radius = discR * 0.12f,
                    center = center
                )
                // Subtle corner index accent bar
                val barLen = this.size.width * (0.24f + (seed % 4) * 0.06f)
                drawLine(
                    color = Color.White.copy(alpha = 0.28f),
                    start = Offset(this.size.width * 0.12f, this.size.height * 0.88f),
                    end = Offset(this.size.width * 0.12f + barLen, this.size.height * 0.88f),
                    strokeWidth = 1.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun PlaylistArtworkMosaic(
    playlist: BounzeProfilePlaylist,
    artUris: List<String>,
    palette: ListenerProfilePalette,
    size: Dp = 152.dp,
    modifier: Modifier = Modifier
) {
    val primaryAccent = Color(playlist.accentHex)
    val quadTints = remember(playlist.id, playlist.accentHex) {
        val swatches = BounzeSocialEngine.availableAccentSwatches
        val baseIdx = abs(playlist.id.hashCode()) % swatches.size
        listOf(
            primaryAccent,
            Color(swatches[(baseIdx + 2) % swatches.size]),
            Color(swatches[(baseIdx + 4) % swatches.size]),
            Color(swatches[(baseIdx + 6) % swatches.size])
        )
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(palette.recessedWell)
            .border(1.dp, palette.hairline, RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                MosaicTile(
                    artUri = artUris.getOrNull(0).orEmpty(),
                    tint = quadTints[0],
                    seedIndex = 0,
                    palette = palette,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                Spacer(modifier = Modifier.width(1.5.dp).fillMaxHeight().background(palette.canvasBg.copy(alpha = 0.7f)))
                MosaicTile(
                    artUri = artUris.getOrNull(1).orEmpty(),
                    tint = quadTints[1],
                    seedIndex = 1,
                    palette = palette,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
            Spacer(modifier = Modifier.height(1.5.dp).fillMaxWidth().background(palette.canvasBg.copy(alpha = 0.7f)))
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                MosaicTile(
                    artUri = artUris.getOrNull(2).orEmpty(),
                    tint = quadTints[2],
                    seedIndex = 2,
                    palette = palette,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                Spacer(modifier = Modifier.width(1.5.dp).fillMaxHeight().background(palette.canvasBg.copy(alpha = 0.7f)))
                MosaicTile(
                    artUri = artUris.getOrNull(3).orEmpty(),
                    tint = quadTints[3],
                    seedIndex = 3,
                    palette = palette,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
        }

        // Subtle tactile play medallion in bottom-right corner
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
                .size(28.dp)
                .clip(CircleShape)
                .background(Color(0xFF141519).copy(alpha = 0.76f))
                .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "Play playlist",
                tint = Color(0xFFF4F1EA),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun MosaicTile(
    artUri: String,
    tint: Color,
    seedIndex: Int,
    palette: ListenerProfilePalette,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        if (artUri.isNotBlank()) {
            AsyncImage(
                model = artUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val baseBg = if (palette.isDark) Color(0xFF1B1E26) else Color(0xFFE6E0D4)
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            tint.copy(alpha = if (palette.isDark) 0.56f else 0.44f),
                            baseBg
                        ),
                        start = if (seedIndex % 2 == 0) Offset.Zero else Offset(size.width, 0f),
                        end = if (seedIndex % 2 == 0) Offset(size.width, size.height) else Offset(0f, size.height)
                    )
                )
                val c = Offset(
                    x = size.width * (if (seedIndex % 2 == 0) 0.34f else 0.68f),
                    y = size.height * (if (seedIndex < 2) 0.36f else 0.64f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = if (palette.isDark) 0.14f else 0.28f),
                    radius = size.minDimension * 0.32f,
                    center = c,
                    style = Stroke(width = 1.dp.toPx())
                )
                drawCircle(
                    color = tint.copy(alpha = 0.65f),
                    radius = size.minDimension * 0.11f,
                    center = c
                )
            }
        }
    }
}

@Composable
private fun SpringFollowPill(
    isFollowed: Boolean,
    palette: ListenerProfilePalette,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val interaction = remember { MutableInteractionSource() }
    val isPressed by interaction.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "spring_follow_scale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isFollowed) palette.elevatedSurface else palette.accent,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "spring_follow_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isFollowed) palette.hairlineStrong else palette.accent,
        animationSpec = tween(durationMillis = 180),
        label = "spring_follow_border"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isFollowed) palette.inkPrimary else palette.onAccent,
        animationSpec = tween(durationMillis = 180),
        label = "spring_follow_ink"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .height(if (compact) 32.dp else 36.dp)
            .clip(CircleShape)
            .background(bgColor)
            .border(1.dp, borderColor, CircleShape)
            .clickable(interactionSource = interaction, indication = null) {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                onToggle()
            }
            .padding(horizontal = if (compact) 13.dp else 18.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (isFollowed) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = if (isFollowed) "Following" else "Follow",
                color = contentColor,
                fontFamily = tokens.bodyFont,
                fontSize = if (compact) 12.sp else 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuietActionPill(
    label: String,
    palette: ListenerProfilePalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accented: Boolean = false
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val interaction = remember { MutableInteractionSource() }
    val isPressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 500f),
        label = "quiet_pill_scale"
    )
    val bg = if (accented) palette.accent else palette.cardSurface
    val fg = if (accented) palette.onAccent else palette.inkPrimary
    val stroke = if (accented) palette.accent else palette.hairlineStrong

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .height(32.dp)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, stroke, CircleShape)
            .clickable(interactionSource = interaction, indication = null) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onClick()
            }
            .padding(horizontal = 13.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                color = fg,
                fontFamily = tokens.bodyFont,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TwoPillSegmentedSwitcher(
    selectedIndex: Int,
    firstLabel: String,
    secondLabel: String,
    palette: ListenerProfilePalette,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(38.dp)
            .clip(CircleShape)
            .background(palette.recessedWell)
            .border(1.dp, palette.hairline, CircleShape)
            .padding(3.dp)
    ) {
        val halfWidth = maxWidth / 2f
        val thumbOffset by animateDpAsState(
            targetValue = if (selectedIndex == 0) 0.dp else halfWidth,
            animationSpec = spring(
                dampingRatio = 0.82f,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "two_pill_thumb_offset"
        )

        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .width(halfWidth)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(palette.elevatedSurface)
                .border(1.dp, palette.hairlineStrong, CircleShape)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            listOf(firstLabel, secondLabel).forEachIndexed { idx, label ->
                val isSelected = selectedIndex == idx
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) palette.inkPrimary else palette.inkMuted,
                    animationSpec = tween(160),
                    label = "two_pill_label_$idx"
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            if (!isSelected) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onSelect(idx)
                            }
                        }
                        .padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = label,
                        color = textColor,
                        fontFamily = tokens.bodyFont,
                        fontSize = 12.5.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileStatsStrip(
    followingCount: Int,
    followersCount: Int,
    playlistsCount: Int,
    palette: ListenerProfilePalette,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val columns = listOf(
        formatCompactNumber(followingCount) to "Following",
        formatCompactNumber(followersCount) to "Followers",
        formatCompactNumber(playlistsCount) to "Playlists"
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        columns.forEachIndexed { idx, (countText, label) ->
            if (idx > 0) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(26.dp)
                        .background(palette.hairline)
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
            ) {
                Text(
                    text = countText,
                    color = palette.inkPrimary,
                    fontFamily = tokens.monoFont,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = label,
                    color = palette.inkMuted,
                    fontFamily = tokens.bodyFont,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun EditorialSectionHeader(
    title: String,
    palette: ListenerProfilePalette,
    trailingActionLabel: String? = null,
    trailingIcon: ImageVector? = null,
    onTrailingClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = palette.inkPrimary,
            fontFamily = tokens.displayFont,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!trailingActionLabel.isNullOrBlank()) {
            if (onTrailingClick != null) {
                QuietActionPill(
                    label = trailingActionLabel,
                    icon = trailingIcon,
                    palette = palette,
                    onClick = onTrailingClick
                )
            } else {
                Text(
                    text = trailingActionLabel,
                    color = palette.inkMuted,
                    fontFamily = tokens.monoFont,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HairlineSectionDivider(
    palette: ListenerProfilePalette,
    horizontalPadding: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding)
            .height(1.dp)
            .background(palette.hairline)
    )
}

@Composable
private fun CleanInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    palette: ListenerProfilePalette,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 4
) {
    val tokens = LocalOrngTokens.current
    Row(
        verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.recessedWell)
            .border(1.dp, palette.hairlineStrong, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = palette.inkMuted,
                modifier = Modifier
                    .padding(top = if (singleLine) 0.dp else 2.dp)
                    .size(16.dp)
            )
        }
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    color = palette.inkMuted,
                    fontFamily = tokens.bodyFont,
                    fontSize = 13.5.sp,
                    maxLines = if (singleLine) 1 else 2,
                    softWrap = !singleLine,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                minLines = minLines,
                maxLines = maxLines,
                cursorBrush = SolidColor(palette.accent),
                textStyle = TextStyle(
                    color = palette.inkPrimary,
                    fontFamily = tokens.bodyFont,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (singleLine && value.isNotEmpty()) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Clear",
                tint = palette.inkMuted,
                modifier = Modifier
                    .size(16.dp)
                    .clickable { onValueChange("") }
            )
        }
    }
}

@Composable
private fun ListeningToNowCard(
    title: String,
    artist: String,
    subtitleMeta: String,
    artUri: String,
    accent: Color,
    isLive: Boolean,
    palette: ListenerProfilePalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val interaction = remember { MutableInteractionSource() }
    val isPressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 500f),
        label = "listening_card_scale"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(16.dp))
            .background(palette.cardSurface)
            .border(1.dp, palette.hairline, RoundedCornerShape(16.dp))
            .clickable(interactionSource = interaction, indication = null) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onClick()
            }
            .padding(12.dp)
    ) {
        EditorialArtworkSquare(
            artUri = artUri,
            title = title.ifBlank { "Idle" },
            accent = accent,
            palette = palette,
            size = 58.dp,
            cornerRadius = 11.dp
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = title.ifBlank { "Nothing Playing" },
                color = palette.inkPrimary,
                fontFamily = tokens.bodyFont,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = artist.ifBlank { "Tap to play from your library" },
                color = palette.inkSecondary,
                fontFamily = tokens.bodyFont,
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitleMeta.isNotBlank()) {
                Text(
                    text = subtitleMeta,
                    color = palette.inkMuted,
                    fontFamily = tokens.monoFont,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (isLive) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(palette.accent.copy(alpha = 0.14f))
            ) {
                LiveThreeBarIndicator(
                    barColor = palette.accent,
                    isActive = true,
                    width = 15.dp,
                    height = 14.dp
                )
            }
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(palette.elevatedSurface)
                    .border(1.dp, palette.hairlineStrong, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Play",
                    tint = palette.inkPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// MAIN ENTRY COMPOSABLE (EXACT PUBLIC SIGNATURE PRESERVED)
// ─────────────────────────────────────────────────────────────────────────────

/**
 * BOUNZE! Listener Profile & Friends/Following Hub.
 * Clean Apple Music-style Listener Profile with Hero Header, Listening To,
 * Shared Playlists with 2x2 mosaics, Recently Played strip, and Friends/Following
 * discovery & profile sheets.
 */
@Composable
fun BounzeSocialProfilesAndChatScreen(
    tracks: List<TrackEntity>,
    currentTrack: TrackEntity?,
    myDisplayName: String,
    onPlaySharedTrack: (trackId: String, title: String, artist: String) -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tokens = LocalOrngTokens.current
    val palette = rememberListenerProfilePalette(tokens)
    val state by BounzeSocialEngine.state.collectAsState()

    LaunchedEffect(myDisplayName, tracks.size) {
        BounzeSocialEngine.hydrate(context, myDisplayName, tracks)
    }
    LaunchedEffect(currentTrack?.id) {
        BounzeSocialEngine.updateMyNowPlaying(context, currentTrack)
    }

    var inspectingFriendHandle by remember { mutableStateOf<String?>(null) }
    var showEditProfile by remember { mutableStateOf(false) }

    val inspectingFriend = remember(inspectingFriendHandle, state.profiles) {
        inspectingFriendHandle?.let { h ->
            state.profiles.firstOrNull { it.handle.equals(h, ignoreCase = true) }
        }
    }

    val activeScreenKey = when {
        inspectingFriend != null -> "friend:${inspectingFriend.handle}"
        showEditProfile -> "edit_profile"
        else -> "profile_hub"
    }

    AnimatedContent(
        targetState = activeScreenKey,
        transitionSpec = {
            fadeIn(tween(180)) togetherWith fadeOut(tween(140))
        },
        label = "listener_profile_nav",
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvasBg)
    ) { key ->
        when {
            key.startsWith("friend:") && inspectingFriend != null -> {
                AppleMusicFriendProfileSheet(
                    friend = inspectingFriend,
                    myGenres = state.myProfile.favoriteGenres,
                    libraryTracks = tracks,
                    palette = palette,
                    onBack = { inspectingFriendHandle = null },
                    onToggleFollow = {
                        val nowFollowing = BounzeSocialEngine.toggleFollow(context, inspectingFriend.handle)
                        onShowToast(
                            if (nowFollowing) "Following ${inspectingFriend.displayName}"
                            else "Unfollowed ${inspectingFriend.displayName}"
                        )
                    },
                    onPlayTrack = { trackId, title, artist ->
                        onPlaySharedTrack(trackId, title, artist)
                    },
                    onShowToast = onShowToast
                )
            }

            key == "edit_profile" -> {
                ListenerEditProfileSheet(
                    myProfile = state.myProfile,
                    shareableCode = state.myShareableCode,
                    tracks = tracks,
                    palette = palette,
                    onBack = { showEditProfile = false },
                    onSaveProfile = { name, handle, bio, genres, accentHex ->
                        BounzeSocialEngine.updateMyProfile(
                            context = context,
                            displayName = name,
                            handle = handle,
                            bio = bio,
                            favoriteGenres = genres,
                            accentHex = accentHex
                        )
                        onShowToast("Profile updated")
                    },
                    onPinTrack = { tr ->
                        BounzeSocialEngine.pinTrackToMyProfile(context, tr)
                        onShowToast("Pinned ${tr.title}")
                    },
                    onUnpinTrack = { tid ->
                        BounzeSocialEngine.unpinTrackFromMyProfile(context, tid)
                        onShowToast("Removed pinned track")
                    },
                    onPublishPlaylist = { title, count, mood, hex ->
                        BounzeSocialEngine.publishPublicPlaylist(context, title, count, mood, hex)
                        onShowToast("Published \"$title\"")
                    },
                    onShowToast = onShowToast
                )
            }

            else -> {
                ListenerProfileMainHub(
                    myProfile = state.myProfile,
                    allProfiles = state.profiles,
                    shareableCode = state.myShareableCode,
                    tracks = tracks,
                    currentTrack = currentTrack,
                    palette = palette,
                    onOpenEditProfile = { showEditProfile = true },
                    onOpenFriendProfile = { handle -> inspectingFriendHandle = handle },
                    onToggleFollow = { profile ->
                        val nowFollowing = BounzeSocialEngine.toggleFollow(context, profile.handle)
                        onShowToast(
                            if (nowFollowing) "Following ${profile.displayName}"
                            else "Unfollowed ${profile.displayName}"
                        )
                    },
                    onAddFriend = { rawInput, displayName ->
                        val res = BounzeSocialEngine.addFriendByHandleOrCode(context, rawInput, displayName)
                        if (res.isSuccess) {
                            val added = res.getOrNull()
                            onShowToast("Now following ${added?.displayName ?: "listener"}")
                            true
                        } else {
                            onShowToast(res.exceptionOrNull()?.message ?: "Enter a valid @handle or code")
                            false
                        }
                    },
                    onPublishPlaylist = { title, count, mood, hex ->
                        BounzeSocialEngine.publishPublicPlaylist(context, title, count, mood, hex)
                        onShowToast("Published \"$title\"")
                    },
                    onPlayTrack = onPlaySharedTrack,
                    onShowToast = onShowToast
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// PRIMARY APPLE MUSIC LISTENER PROFILE & FRIENDS/FOLLOWING HUB
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun ListenerProfileMainHub(
    myProfile: BounzeListenerProfile,
    allProfiles: List<BounzeListenerProfile>,
    shareableCode: String,
    tracks: List<TrackEntity>,
    currentTrack: TrackEntity?,
    palette: ListenerProfilePalette,
    onOpenEditProfile: () -> Unit,
    onOpenFriendProfile: (String) -> Unit,
    onToggleFollow: (BounzeListenerProfile) -> Unit,
    onAddFriend: (rawInput: String, displayName: String) -> Boolean,
    onPublishPlaylist: (title: String, count: Int, mood: String, hex: String) -> Unit,
    onPlayTrack: (trackId: String, title: String, artist: String) -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalOrngTokens.current

    var socialTabIndex by remember { mutableIntStateOf(0) } // 0 = Following, 1 = Discover People
    var discoverQuery by remember { mutableStateOf("") }
    var showAddFriendInline by remember { mutableStateOf(false) }
    var addFriendInput by remember { mutableStateOf("") }
    var addFriendName by remember { mutableStateOf("") }
    var showNewPlaylistInline by remember { mutableStateOf(false) }
    var newPlaylistTitle by remember { mutableStateOf("") }
    var newPlaylistMood by remember { mutableStateOf("Late Night") }

    val followedProfiles = remember(allProfiles) {
        allProfiles.filter { it.isFollowed }
    }
    val discoverProfiles = remember(allProfiles, discoverQuery) {
        val q = discoverQuery.trim().lowercase(Locale.US)
        val filtered = if (q.isEmpty()) {
            allProfiles
        } else {
            allProfiles.filter { p ->
                p.displayName.lowercase(Locale.US).contains(q) ||
                    p.handle.lowercase(Locale.US).contains(q) ||
                    p.favoriteGenres.any { it.lowercase(Locale.US).contains(q) } ||
                    p.nowPlayingTitle.lowercase(Locale.US).contains(q)
            }
        }
        filtered.sortedWith(
            compareBy<BounzeListenerProfile> { it.isFollowed }
                .thenByDescending {
                    BounzeSocialEngine.computeTasteCompatibility(it, myProfile.favoriteGenres)
                }
        )
    }

    val effectivePlaylists = remember(myProfile.publicPlaylists, tracks) {
        deriveEffectivePlaylists(myProfile.publicPlaylists, tracks)
    }

    val recentlyPlayed = remember(tracks, myProfile.pinnedTracks) {
        if (tracks.isNotEmpty()) {
            val sorted = tracks.sortedWith(
                compareByDescending<TrackEntity> { it.lastPlayedAt }
                    .thenByDescending { it.playCount }
            ).take(14)
            sorted.map { tr ->
                RecentlyPlayedEntry(
                    trackId = tr.id,
                    title = tr.title,
                    artist = tr.artist,
                    album = tr.album,
                    artUri = tr.artUri.orEmpty(),
                    accentColor = parseColorHexSafe(tr.artAccentColorHex, palette.accent)
                )
            }
        } else {
            myProfile.pinnedTracks.mapIndexed { idx, att ->
                val swatches = BounzeSocialEngine.availableAccentSwatches
                RecentlyPlayedEntry(
                    trackId = att.trackId,
                    title = att.title,
                    artist = att.artist,
                    album = att.album,
                    artUri = att.artUri,
                    accentColor = Color(swatches[idx % swatches.size])
                )
            }
        }
    }

    val activeTitle = currentTrack?.title?.takeIf { it.isNotBlank() } ?: myProfile.nowPlayingTitle
    val activeArtist = currentTrack?.artist?.takeIf { it.isNotBlank() } ?: myProfile.nowPlayingArtist
    val activeArtUri = currentTrack?.artUri?.takeIf { it.isNotBlank() } ?: myProfile.nowPlayingArtUrl
    val isLiveListening = activeTitle.isNotBlank()
    val activeMeta = remember(currentTrack) {
        currentTrack?.let { tr ->
            val albumPart = tr.album.takeIf { it.isNotBlank() }
            val specPart = if (tr.isHiRes) "${tr.codec.uppercase(Locale.US)} · ${tr.bitDepth}-bit" else tr.codec.uppercase(Locale.US)
            listOfNotNull(albumPart, specPart).joinToString(" · ")
        }.orEmpty()
    }
    val heroAccent = Color(myProfile.accentHex)

    LazyColumn(
        contentPadding = PaddingValues(top = 20.dp, bottom = 36.dp),
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
    ) {
        // ── 1. APPLE MUSIC PROFILE HERO HEADER ──────────────────────────────
        item(key = "profile_hero") {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                ProfileAvatarHeroCanvas(
                    displayName = myProfile.displayName,
                    ringAccent = heroAccent,
                    isLiveListening = isLiveListening,
                    palette = palette,
                    size = 96.dp,
                    avatarUrl = myProfile.avatarUrl
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = myProfile.displayName,
                    color = palette.inkPrimary,
                    fontFamily = tokens.displayFont,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = myProfile.handle,
                    color = palette.inkMuted,
                    fontFamily = tokens.monoFont,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )

                if (myProfile.bio.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = myProfile.bio,
                        color = palette.inkSecondary,
                        fontFamily = tokens.bodyFont,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    QuietActionPill(
                        label = "Edit Profile",
                        icon = Icons.Rounded.Edit,
                        palette = palette,
                        onClick = onOpenEditProfile
                    )
                    QuietActionPill(
                        label = "Share",
                        icon = Icons.Rounded.Share,
                        palette = palette,
                        onClick = {
                            if (shareableCode.isNotBlank()) {
                                copyToClipboard(context, "BOUNZE! Profile", shareableCode)
                                shareProfileInvite(context, myProfile.displayName, myProfile.handle, shareableCode)
                            } else {
                                onShowToast("Profile code copied")
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                ProfileStatsStrip(
                    followingCount = followedProfiles.size,
                    followersCount = myProfile.followersCount,
                    playlistsCount = effectivePlaylists.size,
                    palette = palette
                )
            }
        }

        // ── 2. LISTENING TO ─────────────────────────────────────────────────
        item(key = "section_listening_to") {
            Spacer(modifier = Modifier.height(22.dp))
            HairlineSectionDivider(palette = palette)
            Spacer(modifier = Modifier.height(20.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                EditorialSectionHeader(
                    title = "Listening To",
                    palette = palette,
                    trailingActionLabel = if (isLiveListening) "ON NOW" else "IDLE"
                )

                ListeningToNowCard(
                    title = activeTitle,
                    artist = activeArtist,
                    subtitleMeta = activeMeta,
                    artUri = activeArtUri,
                    accent = palette.accent,
                    isLive = isLiveListening,
                    palette = palette,
                    onClick = {
                        if (currentTrack != null) {
                            onPlayTrack(currentTrack.id, currentTrack.title, currentTrack.artist)
                        } else if (activeTitle.isNotBlank()) {
                            onPlayTrack("now_playing", activeTitle, activeArtist)
                        } else if (tracks.isNotEmpty()) {
                            val first = tracks.first()
                            onPlayTrack(first.id, first.title, first.artist)
                        } else {
                            onShowToast("Add tracks to start listening")
                        }
                    }
                )
            }
        }

        // ── 3. SHARED / PUBLIC PLAYLISTS ────────────────────────────────────
        item(key = "section_playlists") {
            Spacer(modifier = Modifier.height(24.dp))
            HairlineSectionDivider(palette = palette)
            Spacer(modifier = Modifier.height(20.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                EditorialSectionHeader(
                    title = "Shared Playlists",
                    palette = palette,
                    trailingActionLabel = if (showNewPlaylistInline) "Close" else "New",
                    trailingIcon = if (showNewPlaylistInline) Icons.Rounded.Close else Icons.Rounded.Add,
                    onTrailingClick = { showNewPlaylistInline = !showNewPlaylistInline },
                    modifier = Modifier.padding(horizontal = 20.dp)
                )

                AnimatedVisibility(
                    visible = showNewPlaylistInline,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.cardSurface)
                            .border(1.dp, palette.hairline, RoundedCornerShape(14.dp))
                            .padding(14.dp)
                    ) {
                        CleanInputField(
                            value = newPlaylistTitle,
                            onValueChange = { newPlaylistTitle = it },
                            placeholder = "Playlist title (e.g. Sunday Vinyl Coffee)",
                            palette = palette
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CleanInputField(
                                value = newPlaylistMood,
                                onValueChange = { newPlaylistMood = it },
                                placeholder = "Genre / mood",
                                palette = palette,
                                modifier = Modifier.weight(1f)
                            )
                            QuietActionPill(
                                label = "Publish",
                                accented = true,
                                palette = palette,
                                onClick = {
                                    if (newPlaylistTitle.isBlank()) {
                                        onShowToast("Enter a playlist title")
                                    } else {
                                        val swatch = BounzeSocialEngine.availableAccentSwatches[
                                            abs(newPlaylistTitle.hashCode()) % BounzeSocialEngine.availableAccentSwatches.size
                                        ]
                                        val hexStr = String.format(Locale.US, "#%06X", swatch and 0xFFFFFFL)
                                        onPublishPlaylist(
                                            newPlaylistTitle.trim(),
                                            tracks.size.coerceIn(8, 36),
                                            newPlaylistMood.trim().ifBlank { "Mix" },
                                            hexStr
                                        )
                                        newPlaylistTitle = ""
                                        showNewPlaylistInline = false
                                    }
                                }
                            )
                        }
                    }
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(effectivePlaylists, key = { it.id }) { playlist ->
                        val mosaicUris = remember(playlist.id, tracks.size, myProfile.pinnedTracks.size) {
                            selectMosaicArtUris(playlist, tracks, myProfile.pinnedTracks)
                        }
                        PlaylistShelfCard(
                            playlist = playlist,
                            mosaicArtUris = mosaicUris,
                            palette = palette,
                            onClick = {
                                val matched = tracks.firstOrNull {
                                    it.genre.equals(playlist.moodTag, ignoreCase = true) ||
                                        it.moodTags.contains(playlist.moodTag, ignoreCase = true)
                                } ?: tracks.getOrNull(abs(playlist.id.hashCode()) % tracks.size.coerceAtLeast(1))
                                if (matched != null) {
                                    onPlayTrack(matched.id, matched.title, matched.artist)
                                    onShowToast("Playing ${playlist.title}")
                                } else {
                                    onPlayTrack(playlist.id, playlist.title, myProfile.displayName)
                                }
                            }
                        )
                    }
                }
            }
        }

        // ── 4. RECENTLY PLAYED ──────────────────────────────────────────────
        if (recentlyPlayed.isNotEmpty()) {
            item(key = "section_recently_played") {
                Spacer(modifier = Modifier.height(24.dp))
                HairlineSectionDivider(palette = palette)
                Spacer(modifier = Modifier.height(20.dp))

                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    EditorialSectionHeader(
                        title = "Recently Played",
                        palette = palette,
                        trailingActionLabel = "${recentlyPlayed.size} tracks",
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(recentlyPlayed, key = { it.trackId }) { item ->
                            RecentlyPlayedTile(
                                entry = item,
                                palette = palette,
                                onClick = {
                                    onPlayTrack(item.trackId, item.title, item.artist)
                                }
                            )
                        }
                    }
                }
            }
        }

        // ── 5. FOLLOWING & FRIENDS (2-PILL SWITCHER) ────────────────────────
        item(key = "section_friends_header") {
            Spacer(modifier = Modifier.height(26.dp))
            HairlineSectionDivider(palette = palette)
            Spacer(modifier = Modifier.height(20.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                EditorialSectionHeader(
                    title = "Friends & Following",
                    palette = palette,
                    trailingActionLabel = if (showAddFriendInline) "Close" else "Add",
                    trailingIcon = if (showAddFriendInline) Icons.Rounded.Close else Icons.Rounded.PersonAdd,
                    onTrailingClick = { showAddFriendInline = !showAddFriendInline }
                )

                AnimatedVisibility(
                    visible = showAddFriendInline,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.cardSurface)
                            .border(1.dp, palette.hairline, RoundedCornerShape(14.dp))
                            .padding(14.dp)
                    ) {
                        CleanInputField(
                            value = addFriendInput,
                            onValueChange = { addFriendInput = it },
                            placeholder = "@handle or BOUNZE: profile code",
                            leadingIcon = Icons.Rounded.PersonAdd,
                            palette = palette
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CleanInputField(
                                value = addFriendName,
                                onValueChange = { addFriendName = it },
                                placeholder = "Display name (optional)",
                                palette = palette,
                                modifier = Modifier.weight(1f)
                            )
                            QuietActionPill(
                                label = "Follow",
                                accented = true,
                                palette = palette,
                                onClick = {
                                    if (onAddFriend(addFriendInput, addFriendName)) {
                                        addFriendInput = ""
                                        addFriendName = ""
                                        showAddFriendInline = false
                                        socialTabIndex = 0
                                    }
                                }
                            )
                        }
                    }
                }

                TwoPillSegmentedSwitcher(
                    selectedIndex = socialTabIndex,
                    firstLabel = "Following (${followedProfiles.size})",
                    secondLabel = "Discover People",
                    palette = palette,
                    onSelect = { socialTabIndex = it }
                )

                if (socialTabIndex == 1) {
                    CleanInputField(
                        value = discoverQuery,
                        onValueChange = { discoverQuery = it },
                        placeholder = "Search listeners, @handles, or genres",
                        leadingIcon = Icons.Rounded.Search,
                        palette = palette
                    )
                }
            }
        }

        // Circular 72dp portraits ribbon when viewing Following
        if (socialTabIndex == 0 && followedProfiles.isNotEmpty()) {
            item(key = "following_portraits_strip") {
                Spacer(modifier = Modifier.height(16.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(followedProfiles, key = { "portrait_${it.handle}" }) { friend ->
                        FriendCircularPortraitItem(
                            profile = friend,
                            palette = palette,
                            onClick = { onOpenFriendProfile(friend.handle) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }

        // Borderless hairline-separated friend / discover rows
        val activeList = if (socialTabIndex == 0) followedProfiles else discoverProfiles

        if (activeList.isEmpty()) {
            item(key = "friends_empty_state") {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp, vertical = 28.dp)
                ) {
                    Text(
                        text = if (socialTabIndex == 0) "No friends followed yet" else "No matching listeners",
                        color = palette.inkPrimary,
                        fontFamily = tokens.displayFont,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (socialTabIndex == 0) {
                            "Follow listeners to see what they are playing and explore their playlists."
                        } else {
                            "Try another @handle, genre, or add a friend using their profile code."
                        },
                        color = palette.inkMuted,
                        fontFamily = tokens.bodyFont,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp
                    )
                    if (socialTabIndex == 0) {
                        Spacer(modifier = Modifier.height(2.dp))
                        QuietActionPill(
                            label = "Discover People",
                            accented = true,
                            palette = palette,
                            onClick = { socialTabIndex = 1 }
                        )
                    }
                }
            }
        } else {
            itemsIndexed(
                items = activeList,
                key = { _, p -> "row_${socialTabIndex}_${p.handle}" }
            ) { index, person ->
                val tasteMatch = remember(person.handle, myProfile.favoriteGenres) {
                    BounzeSocialEngine.computeTasteCompatibility(person, myProfile.favoriteGenres)
                }
                FriendListRow(
                    profile = person,
                    tasteMatchPct = tasteMatch,
                    showMatchSubtitle = socialTabIndex == 1,
                    palette = palette,
                    onClick = { onOpenFriendProfile(person.handle) },
                    onToggleFollow = { onToggleFollow(person) }
                )
                if (index < activeList.lastIndex) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 86.dp, end = 20.dp)
                            .height(1.dp)
                            .background(palette.hairline)
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaylistShelfCard(
    playlist: BounzeProfilePlaylist,
    mosaicArtUris: List<String>,
    palette: ListenerProfilePalette,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val interaction = remember { MutableInteractionSource() }
    val isPressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = 500f),
        label = "playlist_card_scale"
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(7.dp),
        modifier = Modifier
            .width(152.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(interactionSource = interaction, indication = null) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onClick()
            }
    ) {
        PlaylistArtworkMosaic(
            playlist = playlist,
            artUris = mosaicArtUris,
            palette = palette,
            size = 152.dp
        )
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = playlist.title,
                color = palette.inkPrimary,
                fontFamily = tokens.bodyFont,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${playlist.moodTag} · ${playlist.trackCount} tracks",
                color = palette.inkMuted,
                fontFamily = tokens.bodyFont,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RecentlyPlayedTile(
    entry: RecentlyPlayedEntry,
    palette: ListenerProfilePalette,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val interaction = remember { MutableInteractionSource() }
    val isPressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 500f),
        label = "recent_tile_scale"
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .width(124.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(interactionSource = interaction, indication = null) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onClick()
            }
    ) {
        EditorialArtworkSquare(
            artUri = entry.artUri,
            title = entry.title,
            accent = entry.accentColor,
            palette = palette,
            size = 124.dp,
            cornerRadius = 12.dp
        )
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = entry.title,
                color = palette.inkPrimary,
                fontFamily = tokens.bodyFont,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = entry.artist,
                color = palette.inkMuted,
                fontFamily = tokens.bodyFont,
                fontSize = 11.5.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FriendCircularPortraitItem(
    profile: BounzeListenerProfile,
    palette: ListenerProfilePalette,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val firstName = remember(profile.displayName) {
        profile.displayName.trim().substringBefore(" ").ifBlank { profile.displayName }
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .width(76.dp)
            .clickable(onClick = onClick)
    ) {
        ProfileAvatarHeroCanvas(
            displayName = profile.displayName,
            ringAccent = Color(profile.accentHex),
            isLiveListening = profile.nowPlayingTitle.isNotBlank(),
            palette = palette,
            size = 72.dp,
            avatarUrl = profile.avatarUrl
        )
        Text(
            text = firstName,
            color = palette.inkPrimary,
            fontFamily = tokens.bodyFont,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun FriendListRow(
    profile: BounzeListenerProfile,
    tasteMatchPct: Int,
    showMatchSubtitle: Boolean,
    palette: ListenerProfilePalette,
    onClick: () -> Unit,
    onToggleFollow: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val isLive = profile.nowPlayingTitle.isNotBlank()

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        ProfileAvatarHeroCanvas(
            displayName = profile.displayName,
            ringAccent = Color(profile.accentHex),
            isLiveListening = isLive,
            palette = palette,
            size = 54.dp,
            avatarUrl = profile.avatarUrl
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.weight(1f)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = profile.displayName,
                    color = palette.inkPrimary,
                    fontFamily = tokens.bodyFont,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (profile.isVerifiedCreator) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = "Verified",
                        tint = palette.accent,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            if (showMatchSubtitle) {
                val genresBrief = profile.favoriteGenres.take(2).joinToString(" · ")
                Text(
                    text = "${profile.handle} · $tasteMatchPct% match" + if (genresBrief.isNotBlank()) " · $genresBrief" else "",
                    color = palette.inkMuted,
                    fontFamily = tokens.bodyFont,
                    fontSize = 12.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            } else if (isLive) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LiveThreeBarIndicator(
                        barColor = palette.accent,
                        isActive = true,
                        width = 11.dp,
                        height = 10.dp
                    )
                    Text(
                        text = "${profile.nowPlayingTitle} — ${profile.nowPlayingArtist}",
                        color = palette.inkSecondary,
                        fontFamily = tokens.bodyFont,
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Text(
                    text = profile.handle,
                    color = palette.inkMuted,
                    fontFamily = tokens.monoFont,
                    fontSize = 12.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        SpringFollowPill(
            isFollowed = profile.isFollowed,
            palette = palette,
            compact = true,
            onToggle = onToggleFollow
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// APPLE MUSIC FRIEND PROFILE SHEET (ZERO CHAT — LISTENING TO, PLAYLISTS, MUTUAL ARTISTS)
// ─────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppleMusicFriendProfileSheet(
    friend: BounzeListenerProfile,
    myGenres: List<String>,
    libraryTracks: List<TrackEntity>,
    palette: ListenerProfilePalette,
    onBack: () -> Unit,
    onToggleFollow: () -> Unit,
    onPlayTrack: (trackId: String, title: String, artist: String) -> Unit,
    onShowToast: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val friendAccent = Color(friend.accentHex)
    val isLive = friend.nowPlayingTitle.isNotBlank()
    val tasteMatch = remember(friend.handle, myGenres) {
        BounzeSocialEngine.computeTasteCompatibility(friend, myGenres)
    }
    val mutualArtists = remember(friend.handle, libraryTracks.size) {
        computeMutualArtists(friend, libraryTracks)
    }
    val sharedGenres = remember(friend.favoriteGenres, myGenres) {
        val mine = myGenres.map { it.lowercase(Locale.US) }.toSet()
        friend.favoriteGenres.filter { it.lowercase(Locale.US) in mine }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvasBg)
            .navigationBarsPadding()
    ) {
        // Minimal single-row Apple Music navigation bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            QuietActionPill(
                label = "Back",
                icon = Icons.Rounded.ArrowBack,
                palette = palette,
                onClick = onBack
            )
            Text(
                text = friend.handle,
                color = palette.inkMuted,
                fontFamily = tokens.monoFont,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(palette.hairline)
        )

        LazyColumn(
            contentPadding = PaddingValues(top = 24.dp, bottom = 36.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Friend Hero Header
            item(key = "friend_hero") {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                ) {
                    ProfileAvatarHeroCanvas(
                        displayName = friend.displayName,
                        ringAccent = friendAccent,
                        isLiveListening = isLive,
                        palette = palette,
                        size = 96.dp,
                        avatarUrl = friend.avatarUrl
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = friend.displayName,
                            color = palette.inkPrimary,
                            fontFamily = tokens.displayFont,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (friend.isVerifiedCreator) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = "Verified",
                                tint = palette.accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    Text(
                        text = friend.handle,
                        color = palette.inkMuted,
                        fontFamily = tokens.monoFont,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (friend.bio.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = friend.bio,
                            color = palette.inkSecondary,
                            fontFamily = tokens.bodyFont,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SpringFollowPill(
                            isFollowed = friend.isFollowed,
                            palette = palette,
                            onToggle = onToggleFollow
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(36.dp)
                                .clip(CircleShape)
                                .background(palette.cardSurface)
                                .border(1.dp, palette.hairline, CircleShape)
                                .padding(horizontal = 14.dp)
                        ) {
                            Text(
                                text = "$tasteMatch% Taste Match",
                                color = palette.inkSecondary,
                                fontFamily = tokens.monoFont,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    ProfileStatsStrip(
                        followingCount = friend.followingCount,
                        followersCount = friend.followersCount,
                        playlistsCount = friend.publicPlaylists.size,
                        palette = palette
                    )
                }
            }

            // Friend's Listening To
            item(key = "friend_listening_to") {
                Spacer(modifier = Modifier.height(22.dp))
                HairlineSectionDivider(palette = palette)
                Spacer(modifier = Modifier.height(20.dp))

                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    EditorialSectionHeader(
                        title = "Listening To",
                        palette = palette,
                        trailingActionLabel = if (isLive) "LIVE" else "OFFLINE"
                    )

                    val pinnedMatch = friend.pinnedTracks.firstOrNull {
                        it.title.equals(friend.nowPlayingTitle, ignoreCase = true)
                    } ?: friend.pinnedTracks.firstOrNull()

                    ListeningToNowCard(
                        title = friend.nowPlayingTitle,
                        artist = friend.nowPlayingArtist,
                        subtitleMeta = pinnedMatch?.let {
                            listOf(it.album, it.codecBadge).filter { s -> s.isNotBlank() }.joinToString(" · ")
                        }.orEmpty(),
                        artUri = friend.nowPlayingArtUrl.ifBlank { pinnedMatch?.artUri.orEmpty() },
                        accent = friendAccent,
                        isLive = isLive,
                        palette = palette,
                        onClick = {
                            if (isLive) {
                                onPlayTrack(
                                    pinnedMatch?.trackId ?: "friend_now_${friend.handle}",
                                    friend.nowPlayingTitle,
                                    friend.nowPlayingArtist
                                )
                            } else {
                                onShowToast("${friend.displayName} is not playing right now")
                            }
                        }
                    )
                }
            }

            // Friend's Shared Playlists
            if (friend.publicPlaylists.isNotEmpty()) {
                item(key = "friend_playlists") {
                    Spacer(modifier = Modifier.height(24.dp))
                    HairlineSectionDivider(palette = palette)
                    Spacer(modifier = Modifier.height(20.dp))

                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        EditorialSectionHeader(
                            title = "Playlists",
                            palette = palette,
                            trailingActionLabel = "${friend.publicPlaylists.size} public",
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(friend.publicPlaylists, key = { it.id }) { pl ->
                                val mosaicUris = remember(pl.id, libraryTracks.size, friend.pinnedTracks.size) {
                                    selectMosaicArtUris(pl, libraryTracks, friend.pinnedTracks)
                                }
                                PlaylistShelfCard(
                                    playlist = pl,
                                    mosaicArtUris = mosaicUris,
                                    palette = palette,
                                    onClick = {
                                        val pinned = friend.pinnedTracks.firstOrNull()
                                        if (pinned != null) {
                                            onPlayTrack(pinned.trackId, pinned.title, pinned.artist)
                                            onShowToast("Playing ${pl.title}")
                                        } else {
                                            onPlayTrack(pl.id, pl.title, friend.displayName)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Friend's Pinned Picks (borderless editorial track rows)
            if (friend.pinnedTracks.isNotEmpty()) {
                item(key = "friend_pinned_header") {
                    Spacer(modifier = Modifier.height(24.dp))
                    HairlineSectionDivider(palette = palette)
                    Spacer(modifier = Modifier.height(20.dp))
                    EditorialSectionHeader(
                        title = "Pinned Tracks",
                        palette = palette,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
                itemsIndexed(
                    items = friend.pinnedTracks,
                    key = { _, att -> "pinned_${att.trackId}" }
                ) { idx, att ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPlayTrack(att.trackId, att.title, att.artist) }
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        EditorialArtworkSquare(
                            artUri = att.artUri,
                            title = att.title,
                            accent = friendAccent,
                            palette = palette,
                            size = 48.dp,
                            cornerRadius = 10.dp
                        )
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = att.title,
                                color = palette.inkPrimary,
                                fontFamily = tokens.bodyFont,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = listOf(att.artist, att.album).filter { it.isNotBlank() }.joinToString(" · "),
                                color = palette.inkMuted,
                                fontFamily = tokens.bodyFont,
                                fontSize = 12.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = BounzeSocialEngine.formatDurationBadge(att.durationMs),
                            color = palette.inkMuted,
                            fontFamily = tokens.monoFont,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (idx < friend.pinnedTracks.lastIndex) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 80.dp, end = 20.dp)
                                .height(1.dp)
                                .background(palette.hairline)
                        )
                    }
                }
            }

            // Mutual Artists & Favorite Genres
            if (mutualArtists.isNotEmpty() || friend.favoriteGenres.isNotEmpty()) {
                item(key = "friend_mutual_artists") {
                    Spacer(modifier = Modifier.height(24.dp))
                    HairlineSectionDivider(palette = palette)
                    Spacer(modifier = Modifier.height(20.dp))

                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        EditorialSectionHeader(
                            title = "Mutual Artists",
                            palette = palette,
                            trailingActionLabel = if (sharedGenres.isNotEmpty()) "${sharedGenres.size} shared genres" else null,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )

                        if (mutualArtists.isNotEmpty()) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                items(mutualArtists, key = { it.name }) { artist ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.width(80.dp)
                                    ) {
                                        ProfileAvatarHeroCanvas(
                                            displayName = artist.name,
                                            ringAccent = artist.accentColor,
                                            isLiveListening = false,
                                            palette = palette,
                                            size = 72.dp,
                                            avatarUrl = artist.artUri
                                        )
                                        Text(
                                            text = artist.name,
                                            color = palette.inkPrimary,
                                            fontFamily = tokens.bodyFont,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = artist.subtitle,
                                            color = palette.inkMuted,
                                            fontFamily = tokens.bodyFont,
                                            fontSize = 10.5.sp,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        if (friend.favoriteGenres.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                            ) {
                                friend.favoriteGenres.forEach { genre ->
                                    val isShared = sharedGenres.any { it.equals(genre, ignoreCase = true) }
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(
                                                if (isShared) palette.accent.copy(alpha = 0.14f) else palette.cardSurface
                                            )
                                            .border(
                                                1.dp,
                                                if (isShared) palette.accent.copy(alpha = 0.55f) else palette.hairline,
                                                CircleShape
                                            )
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = genre,
                                            color = if (isShared) palette.accent else palette.inkSecondary,
                                            fontFamily = tokens.bodyFont,
                                            fontSize = 12.sp,
                                            fontWeight = if (isShared) FontWeight.SemiBold else FontWeight.Normal,
                                            maxLines = 1,
                                            softWrap = false,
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
}

// ─────────────────────────────────────────────────────────────────────────────
// CLEAN EDIT PROFILE & PUBLIC PLAYLISTS SHEET
// ─────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ListenerEditProfileSheet(
    myProfile: BounzeListenerProfile,
    shareableCode: String,
    tracks: List<TrackEntity>,
    palette: ListenerProfilePalette,
    onBack: () -> Unit,
    onSaveProfile: (name: String, handle: String, bio: String, genres: List<String>, accentHex: Long) -> Unit,
    onPinTrack: (TrackEntity) -> Unit,
    onUnpinTrack: (String) -> Unit,
    onPublishPlaylist: (title: String, count: Int, mood: String, hex: String) -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalOrngTokens.current

    var displayName by remember(myProfile.displayName) { mutableStateOf(myProfile.displayName) }
    var handle by remember(myProfile.handle) { mutableStateOf(myProfile.handle) }
    var bio by remember(myProfile.bio) { mutableStateOf(myProfile.bio) }
    var selectedAccentHex by remember(myProfile.accentHex) { mutableStateOf(myProfile.accentHex) }
    var selectedGenres by remember(myProfile.favoriteGenres) { mutableStateOf(myProfile.favoriteGenres) }

    var playlistTitle by remember { mutableStateOf("") }
    var playlistMood by remember { mutableStateOf("Late Night") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvasBg)
            .navigationBarsPadding()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            QuietActionPill(
                label = "Cancel",
                icon = Icons.Rounded.ArrowBack,
                palette = palette,
                onClick = onBack
            )
            Text(
                text = "Edit Profile",
                color = palette.inkPrimary,
                fontFamily = tokens.displayFont,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            QuietActionPill(
                label = "Done",
                accented = true,
                palette = palette,
                onClick = {
                    onSaveProfile(displayName, handle, bio, selectedGenres, selectedAccentHex)
                    onBack()
                }
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(palette.hairline)
        )

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Avatar preview + ring accent swatches
            item(key = "edit_avatar_preview") {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ProfileAvatarHeroCanvas(
                        displayName = displayName.ifBlank { myProfile.displayName },
                        ringAccent = Color(selectedAccentHex),
                        isLiveListening = myProfile.nowPlayingTitle.isNotBlank(),
                        palette = palette,
                        size = 92.dp,
                        avatarUrl = myProfile.avatarUrl
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BounzeSocialEngine.availableAccentSwatches.forEach { hex ->
                            val isSelected = selectedAccentHex == hex
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) palette.inkPrimary else palette.hairline,
                                        shape = CircleShape
                                    )
                                    .clickable { selectedAccentHex = hex }
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = if (Color(hex).luminance() > 0.5f) Color(0xFF141519) else Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Identity fields
            item(key = "edit_identity_fields") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Identity",
                        color = palette.inkPrimary,
                        fontFamily = tokens.displayFont,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    CleanInputField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        placeholder = "Display name",
                        palette = palette
                    )
                    CleanInputField(
                        value = handle,
                        onValueChange = { handle = it },
                        placeholder = "@handle",
                        palette = palette
                    )
                    CleanInputField(
                        value = bio,
                        onValueChange = { bio = it },
                        placeholder = "Short listening bio",
                        singleLine = false,
                        minLines = 2,
                        maxLines = 4,
                        palette = palette
                    )
                }
            }

            // Shareable Profile Code
            if (shareableCode.isNotBlank()) {
                item(key = "edit_share_code") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.cardSurface)
                            .border(1.dp, palette.hairline, RoundedCornerShape(14.dp))
                            .padding(14.dp)
                    ) {
                        Text(
                            text = "Profile Invite Code",
                            color = palette.inkPrimary,
                            fontFamily = tokens.bodyFont,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = shareableCode,
                            color = palette.inkMuted,
                            fontFamily = tokens.monoFont,
                            fontSize = 11.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            QuietActionPill(
                                label = "Copy Code",
                                icon = Icons.Rounded.ContentCopy,
                                palette = palette,
                                onClick = {
                                    copyToClipboard(context, "BOUNZE! Profile", shareableCode)
                                    onShowToast("Profile code copied")
                                }
                            )
                            QuietActionPill(
                                label = "Share",
                                icon = Icons.Rounded.Share,
                                palette = palette,
                                onClick = {
                                    shareProfileInvite(
                                        context,
                                        displayName.ifBlank { myProfile.displayName },
                                        handle.ifBlank { myProfile.handle },
                                        shareableCode
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // Favorite Genres
            item(key = "edit_favorite_genres") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Favorite Genres (${selectedGenres.size}/8)",
                        color = palette.inkPrimary,
                        fontFamily = tokens.displayFont,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BounzeSocialEngine.availableGenrePalette.forEach { genre ->
                            val isSelected = selectedGenres.any { it.equals(genre, ignoreCase = true) }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (isSelected) palette.accent else palette.cardSurface)
                                    .border(
                                        1.dp,
                                        if (isSelected) palette.accent else palette.hairline,
                                        CircleShape
                                    )
                                    .clickable {
                                        selectedGenres = if (isSelected) {
                                            selectedGenres.filterNot { it.equals(genre, ignoreCase = true) }
                                        } else if (selectedGenres.size < 8) {
                                            selectedGenres + genre
                                        } else {
                                            onShowToast("Up to 8 genres selected")
                                            selectedGenres
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = genre,
                                    color = if (isSelected) palette.onAccent else palette.inkSecondary,
                                    fontFamily = tokens.bodyFont,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Publish Public Playlist
            item(key = "edit_publish_playlist") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Publish a Public Playlist",
                        color = palette.inkPrimary,
                        fontFamily = tokens.displayFont,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    CleanInputField(
                        value = playlistTitle,
                        onValueChange = { playlistTitle = it },
                        placeholder = "Playlist title",
                        palette = palette
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CleanInputField(
                            value = playlistMood,
                            onValueChange = { playlistMood = it },
                            placeholder = "Mood or genre",
                            palette = palette,
                            modifier = Modifier.weight(1f)
                        )
                        QuietActionPill(
                            label = "Publish",
                            accented = true,
                            palette = palette,
                            onClick = {
                                if (playlistTitle.isBlank()) {
                                    onShowToast("Enter a playlist title")
                                } else {
                                    val hexStr = String.format(Locale.US, "#%06X", selectedAccentHex and 0xFFFFFFL)
                                    onPublishPlaylist(
                                        playlistTitle.trim(),
                                        tracks.size.coerceIn(8, 36),
                                        playlistMood.trim().ifBlank { "Mix" },
                                        hexStr
                                    )
                                    playlistTitle = ""
                                }
                            }
                        )
                    }
                }
            }

            // Pinned Tracks Manager
            if (tracks.isNotEmpty()) {
                item(key = "edit_pinned_tracks") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Pinned Tracks (${myProfile.pinnedTracks.size}/6)",
                            color = palette.inkPrimary,
                            fontFamily = tokens.displayFont,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        tracks.take(8).forEachIndexed { idx, track ->
                            val isPinned = myProfile.pinnedTracks.any { it.trackId == track.id }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (isPinned) onUnpinTrack(track.id) else onPinTrack(track)
                                    }
                                    .padding(vertical = 8.dp)
                            ) {
                                EditorialArtworkSquare(
                                    artUri = track.artUri.orEmpty(),
                                    title = track.title,
                                    accent = parseColorHexSafe(track.artAccentColorHex, palette.accent),
                                    palette = palette,
                                    size = 42.dp,
                                    cornerRadius = 8.dp
                                )
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(1.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = track.title,
                                        color = palette.inkPrimary,
                                        fontFamily = tokens.bodyFont,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = track.artist,
                                        color = palette.inkMuted,
                                        fontFamily = tokens.bodyFont,
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                QuietActionPill(
                                    label = if (isPinned) "Pinned" else "Pin",
                                    icon = Icons.Rounded.PushPin,
                                    accented = isPinned,
                                    palette = palette,
                                    onClick = {
                                        if (isPinned) onUnpinTrack(track.id) else onPinTrack(track)
                                    }
                                )
                            }
                            if (idx < tracks.take(8).lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(palette.hairline)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
