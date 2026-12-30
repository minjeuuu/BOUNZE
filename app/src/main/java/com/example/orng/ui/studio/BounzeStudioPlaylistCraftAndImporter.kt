package com.example.orng.ui.studio

import android.graphics.Color as AndroidColor
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.orng.data.TrackEntity
import com.example.orng.online.BounzeMultiServicePlaylistEngine
import com.example.orng.online.ConnectedServicePlaylist
import com.example.orng.online.StreamingServiceSource
import com.example.orng.online.YtMusicItem
import com.example.orng.ui.BounzeFullBleedDialog
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.launch
import java.text.Normalizer
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

// =================================================================================================
// BOUNZE! FLAGSHIP PLAYLIST CRAFT, COVER DESIGNER, TRACK EDITOR & UNIVERSAL IMPORTER STUDIO
// =================================================================================================

private enum class PlaylistStudioTab(
    val id: String,
    val shortLabel: String,
    val fullTitle: String,
    val icon: ImageVector
) {
    CRAFT_COVER(
        id = "craft_cover",
        shortLabel = "Craft & Cover",
        fullTitle = "Cover Designer & Liner Notes",
        icon = Icons.Rounded.Palette
    ),
    TRACKS_REORDER(
        id = "tracks_reorder",
        shortLabel = "Tracks",
        fullTitle = "Sequence, Tempo & Library",
        icon = Icons.Rounded.QueueMusic
    ),
    UNIVERSAL_IMPORT(
        id = "universal_import",
        shortLabel = "Import",
        fullTitle = "Universal Multi-Platform Import",
        icon = Icons.Rounded.CloudDownload
    )
}

private enum class PlaylistCoverStyle(
    val id: String,
    val label: String,
    val subtitle: String
) {
    MOSAIC_4("mosaic_4", "4-Tile Mosaic", "2×2 album grid"),
    VINYL_JACKET("vinyl_jacket", "Vinyl Jacket", "Die-cut LP sleeve"),
    EDITORIAL_TYPE("editorial_type", "Editorial Type", "Label typography"),
    GRADIENT_AURA("gradient_aura", "Gradient Aura", "Prism acoustic mesh")
}

private enum class PlaylistSortMode(
    val id: String,
    val label: String
) {
    MANUAL("manual", "Manual"),
    TITLE_AZ("title_az", "A\u2192Z Title"),
    ARTIST_AZ("artist_az", "Artist"),
    BPM_ASC("bpm_asc", "BPM Asc"),
    BPM_DESC("bpm_desc", "BPM Desc"),
    SHUFFLE("shuffle", "Shuffle Order")
}

private enum class PlaylistLibraryFilter(
    val id: String,
    val label: String
) {
    ALL("all", "All Library"),
    NOT_ADDED("not_added", "Not Added"),
    LOSSLESS("lossless", "Lossless / Hi-Res"),
    FAVORITES("favorites", "Favorites"),
    HIGH_ENERGY("high_energy", "120+ BPM"),
    CHILL("chill", "Chill < 96 BPM")
}

private enum class PlaylistImportSubMode(
    val id: String,
    val label: String,
    val icon: ImageVector
) {
    URL_IMPORT("url", "Import by URL", Icons.Rounded.Link),
    TEXT_M3U("text", "Text / M3U8", Icons.Rounded.Description),
    SAVED_IMPORTS("saved", "Recent Imports", Icons.Rounded.History)
}

private enum class PlaylistMatchConfidence(
    val label: String,
    val shortBadge: String,
    val minScore: Float
) {
    EXACT("Exact Local Match", "EXACT", 0.90f),
    HIGH("High Confidence", "HIGH", 0.72f),
    CLOSE("Close Match", "CLOSE", 0.52f),
    UNMATCHED("Not In Local Library", "NO FILE", 0.0f)
}

private data class PlaylistStudioSwatch(
    val id: String,
    val label: String,
    val hex: String,
    val primary: Color,
    val secondary: Color,
    val deepTone: Color
)

private val BounzeStudioAccentSwatches: List<PlaylistStudioSwatch> = listOf(
    PlaylistStudioSwatch(
        id = "lilac",
        label = "Studio Lilac",
        hex = "#D0B8F6",
        primary = Color(0xFFD0B8F6),
        secondary = Color(0xFF8C72CB),
        deepTone = Color(0xFF281E42)
    ),
    PlaylistStudioSwatch(
        id = "acid_lime",
        label = "Acid Lime",
        hex = "#C7F258",
        primary = Color(0xFFC7F258),
        secondary = Color(0xFF53C96E),
        deepTone = Color(0xFF172D18)
    ),
    PlaylistStudioSwatch(
        id = "velvet_rose",
        label = "Velvet Rose",
        hex = "#FF6B8B",
        primary = Color(0xFFFF6B8B),
        secondary = Color(0xFFD93B6B),
        deepTone = Color(0xFF3A1320)
    ),
    PlaylistStudioSwatch(
        id = "cyan_pulse",
        label = "Cyan Pulse",
        hex = "#38BDF8",
        primary = Color(0xFF38BDF8),
        secondary = Color(0xFF2563EB),
        deepTone = Color(0xFF0E253B)
    ),
    PlaylistStudioSwatch(
        id = "amber_tape",
        label = "Amber Tape",
        hex = "#F59E0B",
        primary = Color(0xFFF59E0B),
        secondary = Color(0xFFEA580C),
        deepTone = Color(0xFF382008)
    ),
    PlaylistStudioSwatch(
        id = "emerald_hifi",
        label = "Emerald Hi-Fi",
        hex = "#10B981",
        primary = Color(0xFF10B981),
        secondary = Color(0xFF0D9488),
        deepTone = Color(0xFF0A2C22)
    ),
    PlaylistStudioSwatch(
        id = "coral_sunset",
        label = "Coral Sunset",
        hex = "#FB7185",
        primary = Color(0xFFFB7185),
        secondary = Color(0xFFF97316),
        deepTone = Color(0xFF3C161D)
    ),
    PlaylistStudioSwatch(
        id = "mono_vinyl",
        label = "Monochrome",
        hex = "#E4E4E7",
        primary = Color(0xFFE4E4E7),
        secondary = Color(0xFF71717A),
        deepTone = Color(0xFF18181B)
    )
)

private data class PlaylistMoodSpec(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val tint: Color,
    val bpmMin: Int,
    val bpmMax: Int,
    val keywords: List<String>,
    val suggestedTitles: List<String>
)

private val BounzePlaylistMoodSpecs: List<PlaylistMoodSpec> = listOf(
    PlaylistMoodSpec(
        id = "late_night",
        label = "Late Night",
        icon = Icons.Rounded.Bedtime,
        tint = Color(0xFF818CF8),
        bpmMin = 68,
        bpmMax = 104,
        keywords = listOf("night", "midnight", "velvet", "ambient", "chill", "r&b", "soul", "lo-fi", "dream"),
        suggestedTitles = listOf("2AM Neon Transit", "After Hours Tape", "Velvet Midnight")
    ),
    PlaylistMoodSpec(
        id = "focus",
        label = "Focus",
        icon = Icons.Rounded.Headphones,
        tint = Color(0xFF38BDF8),
        bpmMin = 72,
        bpmMax = 108,
        keywords = listOf("focus", "study", "instrumental", "jazz", "lo-fi", "classical", "ambient", "piano"),
        suggestedTitles = listOf("Deep Signal Focus", "Studio Flow State", "Analog Study Desk")
    ),
    PlaylistMoodSpec(
        id = "gym",
        label = "Gym",
        icon = Icons.Rounded.LocalFireDepartment,
        tint = Color(0xFFF97316),
        bpmMin = 122,
        bpmMax = 180,
        keywords = listOf("gym", "workout", "hip-hop", "rap", "trap", "electronic", "drum", "rock", "metal", "hype"),
        suggestedTitles = listOf("Iron Tempo 140", "Kinetic Drive", "Overdrive Warmup")
    ),
    PlaylistMoodSpec(
        id = "road_trip",
        label = "Road Trip",
        icon = Icons.Rounded.Speed,
        tint = Color(0xFF10B981),
        bpmMin = 96,
        bpmMax = 132,
        keywords = listOf("road", "drive", "indie", "pop", "rock", "classic", "sunset", "highway", "cruis"),
        suggestedTitles = listOf("Coastal Highway FM", "Open Horizon Mix", "Golden Mile Tape")
    ),
    PlaylistMoodSpec(
        id = "throwback",
        label = "Throwback",
        icon = Icons.Rounded.Album,
        tint = Color(0xFFF59E0B),
        bpmMin = 84,
        bpmMax = 128,
        keywords = listOf("90s", "80s", "2000s", "retro", "classic", "vintage", "old", "soul", "funk", "disco"),
        suggestedTitles = listOf("Cassette Memory Bank", "Gold Pressing Vault", "Rewind Classics")
    ),
    PlaylistMoodSpec(
        id = "hi_res",
        label = "Hi-Res",
        icon = Icons.Rounded.HighQuality,
        tint = Color(0xFFC7F258),
        bpmMin = 60,
        bpmMax = 170,
        keywords = listOf("flac", "wav", "alac", "aiff", "dsd", "studio", "master", "acoustic", "jazz"),
        suggestedTitles = listOf("Reference Master Tape", "24-Bit Listening Room", "Audiophile Showcase")
    ),
    PlaylistMoodSpec(
        id = "sad_hours",
        label = "Sad Hours",
        icon = Icons.Rounded.MusicNote,
        tint = Color(0xFFA78BFA),
        bpmMin = 56,
        bpmMax = 92,
        keywords = listOf("sad", "rain", "blue", "ballad", "acoustic", "indie", "folk", "piano", "slow"),
        suggestedTitles = listOf("Rain On Glass", "Quiet Echoes", "Soft Static Melancholy")
    ),
    PlaylistMoodSpec(
        id = "party",
        label = "Party",
        icon = Icons.Rounded.Bolt,
        tint = Color(0xFFFF6B8B),
        bpmMin = 114,
        bpmMax = 152,
        keywords = listOf("party", "dance", "house", "club", "pop", "disco", "funk", "edm", "afro", "upbeat"),
        suggestedTitles = listOf("Rooftop Strobe Set", "Peak Floor Rotation", "Electric Weekend")
    )
)

private data class ExternalPlatformDescriptor(
    val source: StreamingServiceSource,
    val shortName: String,
    val accent: Color,
    val urlPatterns: List<String>,
    val sampleHint: String
)

private val BounzeImportPlatforms: List<ExternalPlatformDescriptor> = listOf(
    ExternalPlatformDescriptor(
        source = StreamingServiceSource.SPOTIFY,
        shortName = "Spotify",
        accent = Color(0xFF1DB954),
        urlPatterns = listOf("open.spotify.com/playlist", "spotify.com/playlist"),
        sampleHint = "https://open.spotify.com/playlist/..."
    ),
    ExternalPlatformDescriptor(
        source = StreamingServiceSource.APPLE_MUSIC,
        shortName = "Apple Music",
        accent = Color(0xFFFA2D48),
        urlPatterns = listOf("music.apple.com"),
        sampleHint = "https://music.apple.com/us/playlist/..."
    ),
    ExternalPlatformDescriptor(
        source = StreamingServiceSource.YOUTUBE_MUSIC,
        shortName = "YouTube / YT Music",
        accent = Color(0xFFFF3B30),
        urlPatterns = listOf("music.youtube.com", "youtube.com/playlist", "youtu.be", "list="),
        sampleHint = "https://music.youtube.com/playlist?list=..."
    ),
    ExternalPlatformDescriptor(
        source = StreamingServiceSource.SOUNDCLOUD,
        shortName = "SoundCloud",
        accent = Color(0xFFFF5500),
        urlPatterns = listOf("soundcloud.com"),
        sampleHint = "https://soundcloud.com/artist/sets/..."
    ),
    ExternalPlatformDescriptor(
        source = StreamingServiceSource.TIDAL,
        shortName = "Tidal",
        accent = Color(0xFF00D4FF),
        urlPatterns = listOf("tidal.com"),
        sampleHint = "https://tidal.com/browse/playlist/..."
    ),
    ExternalPlatformDescriptor(
        source = StreamingServiceSource.DEEZER,
        shortName = "Deezer",
        accent = Color(0xFFA238FF),
        urlPatterns = listOf("deezer.com"),
        sampleHint = "https://www.deezer.com/playlist/..."
    ),
    ExternalPlatformDescriptor(
        source = StreamingServiceSource.QOBUZ,
        shortName = "Qobuz",
        accent = Color(0xFF00A8E8),
        urlPatterns = listOf("qobuz.com"),
        sampleHint = "https://play.qobuz.com/playlist/..."
    )
)

private fun detectExternalPlatformFromUrl(rawUrl: String): ExternalPlatformDescriptor? {
    val clean = rawUrl.trim().lowercase(Locale.US)
    if (clean.isBlank()) return null
    return BounzeImportPlatforms.firstOrNull { desc ->
        desc.urlPatterns.any { pat -> clean.contains(pat) }
    }
}

private data class PlaylistAnalyticsSnapshot(
    val trackCount: Int,
    val totalDurationMs: Long,
    val formattedRuntime: String,
    val losslessCount: Int,
    val hiResCount: Int,
    val averageBpm: Int,
    val minBpm: Int,
    val maxBpm: Int,
    val dominantGenre: String,
    val uniqueArtistCount: Int,
    val uniqueAlbumCount: Int,
    val bpmSeries: List<Int>
)

private fun isTrackLossless(track: TrackEntity): Boolean {
    val c = track.codec.uppercase(Locale.US)
    return c.contains("FLAC") ||
        c.contains("WAV") ||
        c.contains("ALAC") ||
        c.contains("AIFF") ||
        c.contains("APE") ||
        c.contains("DSD") ||
        c.contains("WV") ||
        c.contains("PCM") ||
        track.bitDepth >= 24 ||
        track.sampleRateHz > 48000
}

private fun formatPlaylistDuration(totalMs: Long): String {
    val safeSec = (totalMs / 1000L).coerceAtLeast(0L)
    val hours = safeSec / 3600L
    val mins = (safeSec % 3600L) / 60L
    val secs = safeSec % 60L
    return when {
        hours > 0L -> "${hours}h ${mins}m"
        mins > 0L -> "${mins}m ${secs}s"
        else -> "${secs}s"
    }
}

private fun formatTrackDuration(durationMs: Long): String {
    val totalSec = (durationMs / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", mins, secs)
}

private fun formatSecondsLabel(durationSec: Long): String {
    if (durationSec <= 0L) return "--:--"
    val mins = durationSec / 60L
    val secs = durationSec % 60L
    return String.format(Locale.US, "%d:%02d", mins, secs)
}

private fun computePlaylistAnalytics(tracks: List<TrackEntity>): PlaylistAnalyticsSnapshot {
    if (tracks.isEmpty()) {
        return PlaylistAnalyticsSnapshot(
            trackCount = 0,
            totalDurationMs = 0L,
            formattedRuntime = "0m 0s",
            losslessCount = 0,
            hiResCount = 0,
            averageBpm = 0,
            minBpm = 0,
            maxBpm = 0,
            dominantGenre = "Open Canvas",
            uniqueArtistCount = 0,
            uniqueAlbumCount = 0,
            bpmSeries = emptyList()
        )
    }
    val totalMs = tracks.sumOf { it.durationMs.coerceAtLeast(0L) }
    val lossless = tracks.count { isTrackLossless(it) }
    val hiRes = tracks.count { it.isHiRes }
    val validBpms = tracks.map { it.bpm }.filter { it in 40..220 }
    val avgBpm = if (validBpms.isNotEmpty()) validBpms.average().roundToInt() else 0
    val minBpm = validBpms.minOrNull() ?: 0
    val maxBpm = validBpms.maxOrNull() ?: 0
    val topGenre = tracks
        .map { it.genre.trim() }
        .filter { it.isNotBlank() }
        .groupingBy { it }
        .eachCount()
        .maxByOrNull { it.value }
        ?.key
        ?: "Mixed"
    val artistCount = tracks.map { it.artist.trim().lowercase(Locale.US) }.filter { it.isNotBlank() }.distinct().size
    val albumCount = tracks.map { it.album.trim().lowercase(Locale.US) }.filter { it.isNotBlank() }.distinct().size
    val series = tracks.map { t -> if (t.bpm in 40..220) t.bpm else (avgBpm.takeIf { it > 0 } ?: 100) }

    return PlaylistAnalyticsSnapshot(
        trackCount = tracks.size,
        totalDurationMs = totalMs,
        formattedRuntime = formatPlaylistDuration(totalMs),
        losslessCount = lossless,
        hiResCount = hiRes,
        averageBpm = avgBpm,
        minBpm = minBpm,
        maxBpm = maxBpm,
        dominantGenre = topGenre,
        uniqueArtistCount = artistCount,
        uniqueAlbumCount = albumCount,
        bpmSeries = series
    )
}

private fun generateEditorialTitle(
    selectedMoods: Set<String>,
    selectedTracks: List<TrackEntity>,
    cycleSeed: Int
): String {
    val moodCandidates = BounzePlaylistMoodSpecs
        .filter { it.id in selectedMoods }
        .flatMap { it.suggestedTitles }
    if (moodCandidates.isNotEmpty()) {
        return moodCandidates[abs(cycleSeed) % moodCandidates.size]
    }
    val topArtist = selectedTracks.firstOrNull()?.artist?.trim()?.takeIf { it.isNotBlank() }
    val topGenre = selectedTracks.firstOrNull()?.genre?.trim()?.takeIf { it.isNotBlank() }
    val curatedFallbacks = listOfNotNull(
        topArtist?.let { "$it & Co. Rotation" },
        topGenre?.let { "$it Studio Pressing" },
        "Side A — Listening Notes",
        "Magnetic Tape Vol. 04",
        "Bounze Reference Cut",
        "Daybreak To Dusk Mix",
        "Studio Session 26",
        "Warm Analog Sequence"
    )
    return curatedFallbacks[abs(cycleSeed) % curatedFallbacks.size]
}

private fun buildLinerNotesTemplate(
    templateKey: String,
    analytics: PlaylistAnalyticsSnapshot,
    selectedMoods: Set<String>
): String {
    val moodLabels = BounzePlaylistMoodSpecs.filter { it.id in selectedMoods }.map { it.label }
    val moodLine = if (moodLabels.isNotEmpty()) moodLabels.joinToString(" \u2022 ") else "Curated Studio Flow"
    return when (templateKey) {
        "session" -> buildString {
            append("Recorded for $moodLine sessions. ")
            if (analytics.trackCount > 0) {
                append("${analytics.trackCount} tracks spanning ${analytics.formattedRuntime}")
                if (analytics.dominantGenre.isNotBlank()) append(" rooted in ${analytics.dominantGenre}")
                append(".")
            } else {
                append("Hand-picked cuts sequenced for uninterrupted front-to-back listening.")
            }
        }
        "bpm_arc" -> buildString {
            append("Tempo progression notes: ")
            if (analytics.averageBpm > 0) {
                append("Averaging ${analytics.averageBpm} BPM (${analytics.minBpm}\u2013${analytics.maxBpm} BPM arc). ")
            }
            append("Built to breathe cleanly between openers, peak energy, and a soft landing.")
        }
        else -> buildString {
            append("Listening Room Notes \u2014 $moodLine. ")
            if (analytics.losslessCount > 0) {
                append("Features ${analytics.losslessCount} lossless / hi-res masters for wide dynamic staging.")
            } else {
                append("Sequenced for headphones and late-night speaker playback.")
            }
        }
    }
}

// =================================================================================================
// UNIVERSAL MULTI-PLATFORM -> LOCAL LIBRARY FUZZY MATCHING ENGINE
// =================================================================================================

private data class ImportedTrackMatchCandidate(
    val index: Int,
    val externalItem: YtMusicItem,
    val matchedTrack: TrackEntity?,
    val confidence: PlaylistMatchConfidence,
    val score: Float,
    val isManuallyLinked: Boolean = false
)

private data class UniversalImportMatchSummary(
    val playlist: ConnectedServicePlaylist,
    val candidates: List<ImportedTrackMatchCandidate>,
    val exactCount: Int,
    val highCount: Int,
    val closeCount: Int,
    val unmatchedCount: Int
) {
    val totalMatched: Int get() = exactCount + highCount + closeCount
    val matchRatio: Float
        get() = if (candidates.isEmpty()) 0f else (totalMatched.toFloat() / candidates.size.toFloat()).coerceIn(0f, 1f)
}

private fun normalizeMusicText(raw: String): String {
    if (raw.isBlank()) return ""
    val decomposed = Normalizer.normalize(raw, Normalizer.Form.NFD)
        .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
    return decomposed
        .lowercase(Locale.US)
        .replace(Regex("""\s*[\(\[](feat\.?|ft\.?|featuring|official.*|audio|video|lyric.*|remaster.*|deluxe.*|explicit|clean|version|edit|hd|hq)[^\)\]]*[\)\]]"""), " ")
        .replace(Regex("""\b(feat\.?|ft\.?|featuring)\b.*$"""), " ")
        .replace("&", " and ")
        .replace(Regex("[^a-z0-9\\s]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
}

private fun tokenizeNormalized(normalized: String): Set<String> {
    if (normalized.isBlank()) return emptySet()
    return normalized.split(" ").filter { it.length >= 2 }.toSet()
}

private fun jaccardSimilarity(a: Set<String>, b: Set<String>): Float {
    if (a.isEmpty() || b.isEmpty()) return 0f
    val inter = a.intersect(b).size.toFloat()
    val union = a.union(b).size.toFloat()
    return if (union <= 0f) 0f else inter / union
}

private fun computeTrackSimilarityScore(
    extTitleNorm: String,
    extTitleTokens: Set<String>,
    extArtistNorm: String,
    extArtistTokens: Set<String>,
    extDurationSec: Long,
    localTitleNorm: String,
    localTitleTokens: Set<String>,
    localArtistNorm: String,
    localArtistTokens: Set<String>,
    localDurationMs: Long
): Float {
    if (extTitleNorm.isBlank() || localTitleNorm.isBlank()) return 0f

    val titleScore = when {
        extTitleNorm == localTitleNorm -> 1.0f
        extTitleNorm.length >= 4 && localTitleNorm.contains(extTitleNorm) -> 0.88f
        localTitleNorm.length >= 4 && extTitleNorm.contains(localTitleNorm) -> 0.86f
        else -> jaccardSimilarity(extTitleTokens, localTitleTokens)
    }

    if (titleScore < 0.34f) return titleScore * 0.45f

    val hasMeaningfulExtArtist = extArtistNorm.isNotBlank() &&
        extArtistNorm != "imported" &&
        extArtistNorm != "spotify" &&
        extArtistNorm != "apple music" &&
        extArtistNorm != "youtube music" &&
        extArtistNorm != "deezer" &&
        extArtistNorm != "track"

    val artistScore = if (!hasMeaningfulExtArtist || localArtistNorm.isBlank()) {
        0.65f
    } else {
        when {
            extArtistNorm == localArtistNorm -> 1.0f
            extArtistNorm.length >= 3 && localArtistNorm.contains(extArtistNorm) -> 0.90f
            localArtistNorm.length >= 3 && extArtistNorm.contains(localArtistNorm) -> 0.88f
            else -> jaccardSimilarity(extArtistTokens, localArtistTokens)
        }
    }

    val durationBonus = if (extDurationSec > 10L && localDurationMs > 10_000L) {
        val diffSec = abs(extDurationSec - (localDurationMs / 1000L))
        when {
            diffSec <= 4L -> 0.06f
            diffSec <= 12L -> 0.03f
            diffSec > 90L -> -0.08f
            else -> 0f
        }
    } else 0f

    return (titleScore * 0.68f + artistScore * 0.32f + durationBonus).coerceIn(0f, 1f)
}

private fun matchImportedPlaylistToLocalLibrary(
    playlist: ConnectedServicePlaylist,
    localTracks: List<TrackEntity>
): UniversalImportMatchSummary {
    val preparedLocal = localTracks.map { track ->
        val tNorm = normalizeMusicText(track.title)
        val aNorm = normalizeMusicText(track.artist)
        PreparedLocalTrack(
            track = track,
            titleNorm = tNorm,
            titleTokens = tokenizeNormalized(tNorm),
            artistNorm = aNorm,
            artistTokens = tokenizeNormalized(aNorm)
        )
    }

    val candidates = playlist.tracks.mapIndexed { idx, item ->
        val extTNorm = normalizeMusicText(item.title)
        val extTTokens = tokenizeNormalized(extTNorm)
        val extANorm = normalizeMusicText(item.artist)
        val extATokens = tokenizeNormalized(extANorm)

        var bestTrack: TrackEntity? = null
        var bestScore = 0f

        for (local in preparedLocal) {
            val s = computeTrackSimilarityScore(
                extTitleNorm = extTNorm,
                extTitleTokens = extTTokens,
                extArtistNorm = extANorm,
                extArtistTokens = extATokens,
                extDurationSec = item.durationSec,
                localTitleNorm = local.titleNorm,
                localTitleTokens = local.titleTokens,
                localArtistNorm = local.artistNorm,
                localArtistTokens = local.artistTokens,
                localDurationMs = local.track.durationMs
            )
            if (s > bestScore) {
                bestScore = s
                bestTrack = local.track
            }
        }

        val confidence = when {
            bestScore >= PlaylistMatchConfidence.EXACT.minScore -> PlaylistMatchConfidence.EXACT
            bestScore >= PlaylistMatchConfidence.HIGH.minScore -> PlaylistMatchConfidence.HIGH
            bestScore >= PlaylistMatchConfidence.CLOSE.minScore -> PlaylistMatchConfidence.CLOSE
            else -> PlaylistMatchConfidence.UNMATCHED
        }

        ImportedTrackMatchCandidate(
            index = idx,
            externalItem = item,
            matchedTrack = if (confidence == PlaylistMatchConfidence.UNMATCHED) null else bestTrack,
            confidence = confidence,
            score = if (confidence == PlaylistMatchConfidence.UNMATCHED) 0f else bestScore
        )
    }

    return UniversalImportMatchSummary(
        playlist = playlist,
        candidates = candidates,
        exactCount = candidates.count { it.confidence == PlaylistMatchConfidence.EXACT },
        highCount = candidates.count { it.confidence == PlaylistMatchConfidence.HIGH },
        closeCount = candidates.count { it.confidence == PlaylistMatchConfidence.CLOSE },
        unmatchedCount = candidates.count { it.confidence == PlaylistMatchConfidence.UNMATCHED }
    )
}

private data class PreparedLocalTrack(
    val track: TrackEntity,
    val titleNorm: String,
    val titleTokens: Set<String>,
    val artistNorm: String,
    val artistTokens: Set<String>
)

// =================================================================================================
// COLOR, CONTRAST & MONOGRAM UTILITIES
// =================================================================================================

private fun contrastInkFor(background: Color): Color {
    return if (background.luminance() > 0.44f) Color(0xFF0E0E14) else Color(0xFFFDFDFF)
}

private fun parseStudioHexColor(hex: String, fallback: Color): Color {
    return runCatching {
        val cleaned = hex.trim().let { if (it.startsWith("#")) it else "#$it" }
        Color(AndroidColor.parseColor(cleaned))
    }.getOrDefault(fallback)
}

private fun blendStudioColors(a: Color, b: Color, fraction: Float): Color {
    val t = fraction.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * t,
        green = a.green + (b.green - a.green) * t,
        blue = a.blue + (b.blue - a.blue) * t,
        alpha = a.alpha + (b.alpha - a.alpha) * t
    )
}

private fun darkenColor(color: Color, factor: Float): Color =
    blendStudioColors(color, Color(0xFF08080D), factor)

private fun lightenColor(color: Color, factor: Float): Color =
    blendStudioColors(color, Color.White, factor)

private fun extractPlaylistMonogram(title: String): String {
    val words = title.trim()
        .split(Regex("\\s+"))
        .map { it.filter { ch -> ch.isLetterOrDigit() } }
        .filter { it.isNotBlank() }
    return when {
        words.isEmpty() -> "BZ"
        words.size == 1 -> words[0].take(2).uppercase(Locale.US)
        else -> "${words[0].first()}${words[1].first()}".uppercase(Locale.US)
    }
}

private fun buildSampleM3u8Text(allTracks: List<TrackEntity>): String {
    val sampleLines = if (allTracks.isNotEmpty()) {
        allTracks.take(5).map { t ->
            val sec = (t.durationMs / 1000L).coerceAtLeast(180L)
            "#EXTINF:$sec,${t.artist} - ${t.title}\n/Music/${t.artist}/${t.title}.flac"
        }
    } else {
        listOf(
            "#EXTINF:214,Daft Punk - Digital Love\n/Music/Daft Punk/Digital Love.flac",
            "#EXTINF:248,Frank Ocean - Nights\n/Music/Frank Ocean/Nights.flac",
            "#EXTINF:196,Tame Impala - Let It Happen\n/Music/Tame Impala/Let It Happen.flac",
            "#EXTINF:232,Nujabes - Feather\n/Music/Nujabes/Feather.flac"
        )
    }
    return buildString {
        appendLine("#EXTM3U")
        sampleLines.forEach { appendLine(it) }
    }.trim()
}


// =================================================================================================
// PUBLIC REUSABLE COVER MOSAIC TILE & LIVE STUDIO COVER STAGE RENDERERS
// =================================================================================================

/**
 * Reusable 2×2 album-art mosaic tile with graceful 1-cover, 2-cover, 3-cover, and bespoke
 * geometric vinyl emblem fallback, subtle glass rim, smooth elevation, and optional PUBLIC badge.
 * Designed for use across Library, Editorial Hub, Playlist Studio, and Social Profiles.
 */
@Composable
fun BounzePlaylistCoverMosaicTile(
    title: String,
    artUrls: List<String>,
    accentColor: Color,
    isPublicBadge: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val distinctArts = remember(artUrls) {
        artUrls.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(4)
    }
    val tileShape = RoundedCornerShape(18.dp)
    val deepBackdrop = remember(accentColor) { darkenColor(accentColor, 0.72f) }
    val rimBrush = remember(accentColor, tokens.palette.isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (tokens.palette.isDark) 0.34f else 0.62f),
                accentColor.copy(alpha = 0.48f),
                Color.Black.copy(alpha = if (tokens.palette.isDark) 0.42f else 0.16f)
            )
        )
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .shadow(
                elevation = if (tokens.palette.isDark) 12.dp else 8.dp,
                shape = tileShape,
                ambientColor = accentColor.copy(alpha = 0.32f),
                spotColor = Color.Black.copy(alpha = 0.38f)
            )
            .clip(tileShape)
            .background(deepBackdrop)
    ) {
        when (distinctArts.size) {
            0 -> {
                BounzeProceduralVinylEmblemCanvas(
                    title = title,
                    accentColor = accentColor,
                    modifier = Modifier.fillMaxSize()
                )
            }
            1 -> {
                BounzeMosaicArtCell(
                    artUrl = distinctArts[0],
                    fallbackAccent = accentColor,
                    fallbackLabel = extractPlaylistMonogram(title),
                    modifier = Modifier.fillMaxSize()
                )
            }
            2 -> {
                Row(modifier = Modifier.fillMaxSize()) {
                    BounzeMosaicArtCell(
                        artUrl = distinctArts[0],
                        fallbackAccent = accentColor,
                        fallbackLabel = "A",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    Box(
                        modifier = Modifier
                            .width(1.5.dp)
                            .fillMaxHeight()
                            .background(Color.Black.copy(alpha = 0.48f))
                    )
                    BounzeMosaicArtCell(
                        artUrl = distinctArts[1],
                        fallbackAccent = darkenColor(accentColor, 0.25f),
                        fallbackLabel = "B",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
            3 -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        BounzeMosaicArtCell(
                            artUrl = distinctArts[0],
                            fallbackAccent = accentColor,
                            fallbackLabel = "1",
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        Box(
                            modifier = Modifier
                                .width(1.5.dp)
                                .fillMaxHeight()
                                .background(Color.Black.copy(alpha = 0.45f))
                        )
                        BounzeMosaicArtCell(
                            artUrl = distinctArts[1],
                            fallbackAccent = accentColor,
                            fallbackLabel = "2",
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.5.dp)
                            .background(Color.Black.copy(alpha = 0.45f))
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        BounzeMosaicArtCell(
                            artUrl = distinctArts[2],
                            fallbackAccent = accentColor,
                            fallbackLabel = "3",
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        Box(
                            modifier = Modifier
                                .width(1.5.dp)
                                .fillMaxHeight()
                                .background(Color.Black.copy(alpha = 0.45f))
                        )
                        BounzeProceduralVinylEmblemCanvas(
                            title = title,
                            accentColor = accentColor,
                            compactQuarter = true,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }
            }
            else -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        BounzeMosaicArtCell(
                            artUrl = distinctArts[0],
                            fallbackAccent = accentColor,
                            fallbackLabel = "1",
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        Box(
                            modifier = Modifier
                                .width(1.5.dp)
                                .fillMaxHeight()
                                .background(Color.Black.copy(alpha = 0.45f))
                        )
                        BounzeMosaicArtCell(
                            artUrl = distinctArts[1],
                            fallbackAccent = accentColor,
                            fallbackLabel = "2",
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.5.dp)
                            .background(Color.Black.copy(alpha = 0.45f))
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        BounzeMosaicArtCell(
                            artUrl = distinctArts[2],
                            fallbackAccent = accentColor,
                            fallbackLabel = "3",
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        Box(
                            modifier = Modifier
                                .width(1.5.dp)
                                .fillMaxHeight()
                                .background(Color.Black.copy(alpha = 0.45f))
                        )
                        BounzeMosaicArtCell(
                            artUrl = distinctArts[3],
                            fallbackAccent = accentColor,
                            fallbackLabel = "4",
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }
            }
        }

        // Subtle studio specular glaze & bottom depth gradient
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.16f),
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.24f)
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
            )
            // Subtle accent corner hairline
            drawLine(
                color = accentColor.copy(alpha = 0.55f),
                start = Offset(size.width * 0.08f, size.height * 0.94f),
                end = Offset(size.width * 0.28f, size.height * 0.94f),
                strokeWidth = 3f,
                cap = StrokeCap.Round
            )
        }

        // Translucent outer glass rim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(
                    width = 1.5.dp,
                    brush = rimBrush,
                    shape = tileShape
                )
        )

        // Optional PUBLIC micro-badge
        if (isPublicBadge) {
            val badgeBg = Color(0xD80D0E14)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(7.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(badgeBg)
                    .border(
                        width = 1.dp,
                        color = accentColor.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(999.dp)
                    )
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Public,
                    contentDescription = "Public Playlist",
                    tint = accentColor,
                    modifier = Modifier.size(10.dp)
                )
                Text(
                    text = "PUBLIC",
                    fontFamily = tokens.monoFont,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp,
                    color = Color(0xFFFDFDFF),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun BounzeMosaicArtCell(
    artUrl: String,
    fallbackAccent: Color,
    fallbackLabel: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tokens = LocalOrngTokens.current
    val cellBg = remember(fallbackAccent) {
        Brush.linearGradient(
            colors = listOf(
                darkenColor(fallbackAccent, 0.58f),
                darkenColor(fallbackAccent, 0.82f)
            )
        )
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.background(cellBg)
    ) {
        Text(
            text = fallbackLabel,
            fontFamily = tokens.displayFont,
            fontSize = 18.sp,
            fontWeight = FontWeight.Black,
            color = fallbackAccent.copy(alpha = 0.42f),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        AsyncImage(
            model = remember(artUrl) {
                ImageRequest.Builder(context)
                    .data(artUrl)
                    .crossfade(true)
                    .build()
            },
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun BounzeProceduralVinylEmblemCanvas(
    title: String,
    accentColor: Color,
    compactQuarter: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val monogram = remember(title) { extractPlaylistMonogram(title) }
    val deepTone = remember(accentColor) { darkenColor(accentColor, 0.78f) }
    val midTone = remember(accentColor) { darkenColor(accentColor, 0.42f) }
    val brightTone = remember(accentColor) { lightenColor(accentColor, 0.25f) }
    val centerInk = remember(accentColor) { contrastInkFor(accentColor) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.5f
            val minDim = min(w, h)

            // Deep editorial radial backdrop
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(midTone, deepTone, Color(0xFF0A0A10)),
                    center = Offset(cx * 0.82f, cy * 0.72f),
                    radius = minDim * 0.92f
                )
            )

            // Subtle architectural studio grid ticks
            val gridColor = Color.White.copy(alpha = 0.06f)
            val step = minDim / 6f
            if (step > 4f) {
                var x = step
                while (x < w) {
                    drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                    x += step
                }
                var y = step
                while (y < h) {
                    drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                    y += step
                }
            }

            // Vinyl outer disc body
            val discRadius = minDim * (if (compactQuarter) 0.40f else 0.39f)
            drawCircle(
                color = Color(0xFF0C0D12),
                radius = discRadius,
                center = Offset(cx, cy)
            )

            // Specular anisotropic reflection wedge across vinyl grooves
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.14f),
                        Color.Transparent,
                        accentColor.copy(alpha = 0.20f),
                        Color.Transparent,
                        Color.White.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy)
                ),
                radius = discRadius * 0.98f,
                center = Offset(cx, cy)
            )

            // Concentric micro vinyl grooves
            val grooveCount = if (compactQuarter) 6 else 11
            for (g in 1..grooveCount) {
                val frac = 0.42f + (g.toFloat() / grooveCount.toFloat()) * 0.54f
                drawCircle(
                    color = if (g % 3 == 0) accentColor.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.09f),
                    radius = discRadius * frac,
                    center = Offset(cx, cy),
                    style = Stroke(width = if (compactQuarter) 1.0f else 1.25f)
                )
            }

            // Outer rim highlight
            drawCircle(
                color = brightTone.copy(alpha = 0.46f),
                radius = discRadius,
                center = Offset(cx, cy),
                style = Stroke(width = if (compactQuarter) 1.4f else 2.2f)
            )

            // Center printed record label
            val labelRadius = discRadius * 0.40f
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(brightTone, accentColor, midTone),
                    start = Offset(cx - labelRadius, cy - labelRadius),
                    end = Offset(cx + labelRadius, cy + labelRadius)
                ),
                radius = labelRadius,
                center = Offset(cx, cy)
            )

            // Inner geometric acoustic ring
            drawCircle(
                color = centerInk.copy(alpha = 0.28f),
                radius = labelRadius * 0.78f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.2f)
            )

            // Corner editorial registration marks (only on full emblem)
            if (!compactQuarter) {
                val m = minDim * 0.09f
                val len = minDim * 0.06f
                val markColor = accentColor.copy(alpha = 0.55f)
                // Top-left
                drawLine(markColor, Offset(m, m), Offset(m + len, m), strokeWidth = 2f, cap = StrokeCap.Round)
                drawLine(markColor, Offset(m, m), Offset(m, m + len), strokeWidth = 2f, cap = StrokeCap.Round)
                // Bottom-right
                drawLine(markColor, Offset(w - m, h - m), Offset(w - m - len, h - m), strokeWidth = 2f, cap = StrokeCap.Round)
                drawLine(markColor, Offset(w - m, h - m), Offset(w - m, h - m - len), strokeWidth = 2f, cap = StrokeCap.Round)
            }

            // Spindle center dot
            drawCircle(
                color = Color(0xFF0A0B10),
                radius = (labelRadius * 0.14f).coerceAtLeast(2.2f),
                center = Offset(cx, cy)
            )
        }

        // Crisp typographic monogram positioned cleanly above spindle
        Text(
            text = monogram,
            fontFamily = tokens.displayFont,
            fontSize = if (compactQuarter) 11.sp else 20.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.2.sp,
            color = centerInk.copy(alpha = 0.92f),
            modifier = Modifier.offset(y = if (compactQuarter) (-9).dp else (-17).dp)
        )
    }
}

/**
 * Interactive Hero Cover Designer Stage inside Tab 1 supporting all 4 curated cover styles:
 * 4-Tile Mosaic, Vinyl Jacket, Editorial Type, and Gradient Aura.
 */
@Composable
private fun BounzeStudioLiveCoverStage(
    title: String,
    artUrls: List<String>,
    swatch: PlaylistStudioSwatch,
    coverStyle: PlaylistCoverStyle,
    selectedMoods: Set<String>,
    isPublicProfile: Boolean,
    analytics: PlaylistAnalyticsSnapshot,
    onCoverTapped: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val haptic = LocalHapticFeedback.current
    val displayTitle = title.trim().ifBlank { "Untitled Studio Mix" }
    val infiniteTransition = rememberInfiniteTransition(label = "cover_stage_anim")
    val vinylSpinDeg by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "vinyl_spin"
    )
    val auraPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aura_phase"
    )

    val animatedAccent by animateColorAsState(
        targetValue = swatch.primary,
        animationSpec = tween(320),
        label = "stage_accent"
    )
    val animatedSecondary by animateColorAsState(
        targetValue = swatch.secondary,
        animationSpec = tween(320),
        label = "stage_secondary"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(
                    colors = if (tokens.palette.isDark) {
                        listOf(
                            blendStudioColors(tokens.palette.surface2, animatedAccent, 0.16f),
                            tokens.palette.surface
                        )
                    } else {
                        listOf(
                            blendStudioColors(tokens.palette.surface, animatedAccent, 0.18f),
                            tokens.palette.surface2
                        )
                    }
                )
            )
            .border(
                width = 1.5.dp,
                color = tokens.palette.borderColor.copy(alpha = 0.72f),
                shape = RoundedCornerShape(24.dp)
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCoverTapped()
            }
            .padding(18.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            // Top micro studio bar
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(animatedAccent)
                    )
                    Text(
                        text = "LIVE PREVIEW \u2022 ${coverStyle.label.uppercase(Locale.US)}",
                        fontFamily = tokens.monoFont,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.9.sp,
                        color = tokens.palette.inkMuted
                    )
                }
                Text(
                    text = swatch.hex,
                    fontFamily = tokens.monoFont,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.palette.ink,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(tokens.palette.bg.copy(alpha = 0.65f))
                        .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }

            // Cover Preview Artwork Area
            when (coverStyle) {
                PlaylistCoverStyle.MOSAIC_4 -> {
                    BounzePlaylistCoverMosaicTile(
                        title = displayTitle,
                        artUrls = artUrls,
                        accentColor = animatedAccent,
                        isPublicBadge = isPublicProfile,
                        modifier = Modifier
                            .fillMaxWidth(0.74f)
                            .heightIn(max = 248.dp)
                    )
                }
                PlaylistCoverStyle.VINYL_JACKET -> {
                    BounzeVinylJacketCoverPreview(
                        title = displayTitle,
                        artUrls = artUrls,
                        accentColor = animatedAccent,
                        secondaryColor = animatedSecondary,
                        vinylSpinDeg = vinylSpinDeg,
                        isPublicBadge = isPublicProfile,
                        trackCount = analytics.trackCount,
                        modifier = Modifier
                            .fillMaxWidth(0.90f)
                            .height(216.dp)
                    )
                }
                PlaylistCoverStyle.EDITORIAL_TYPE -> {
                    BounzeEditorialTypeCoverPreview(
                        title = displayTitle,
                        artUrls = artUrls,
                        accentColor = animatedAccent,
                        deepTone = swatch.deepTone,
                        selectedMoods = selectedMoods,
                        isPublicBadge = isPublicProfile,
                        analytics = analytics,
                        modifier = Modifier
                            .fillMaxWidth(0.76f)
                            .heightIn(max = 248.dp)
                    )
                }
                PlaylistCoverStyle.GRADIENT_AURA -> {
                    BounzeGradientAuraCoverPreview(
                        title = displayTitle,
                        artUrls = artUrls,
                        accentColor = animatedAccent,
                        secondaryColor = animatedSecondary,
                        auraPhase = auraPhase,
                        isPublicBadge = isPublicProfile,
                        analytics = analytics,
                        modifier = Modifier
                            .fillMaxWidth(0.76f)
                            .heightIn(max = 248.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Live title & telemetry caption directly under preview
            Text(
                text = displayTitle,
                fontFamily = tokens.displayFont,
                fontSize = 19.sp,
                fontWeight = FontWeight.Black,
                color = tokens.palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                softWrap = false,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = buildString {
                    append("${analytics.trackCount} ${if (analytics.trackCount == 1) "track" else "tracks"}")
                    append(" \u2022 ${analytics.formattedRuntime}")
                    if (analytics.averageBpm > 0) append(" \u2022 ${analytics.averageBpm} BPM avg")
                    append(if (isPublicProfile) " \u2022 Public" else " \u2022 Private")
                },
                fontFamily = tokens.monoFont,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = tokens.palette.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun BounzeVinylJacketCoverPreview(
    title: String,
    artUrls: List<String>,
    accentColor: Color,
    secondaryColor: Color,
    vinylSpinDeg: Float,
    isPublicBadge: Boolean,
    trackCount: Int,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val labelInk = remember(accentColor) { contrastInkFor(accentColor) }

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
    ) {
        // Peeking grooved 12" LP disc on the right side
        Canvas(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(196.dp)
        ) {
            val cx = size.width * 0.50f
            val cy = size.height * 0.50f
            val r = size.minDimension * 0.47f

            // Drop shadow behind vinyl
            drawCircle(
                color = Color.Black.copy(alpha = 0.34f),
                radius = r * 1.02f,
                center = Offset(cx + 4f, cy + 8f)
            )
            // Main black vinyl body
            drawCircle(
                color = Color(0xFF0D0E13),
                radius = r,
                center = Offset(cx, cy)
            )
            // Rotating grooves & anisotropic highlight
            rotate(degrees = vinylSpinDeg, pivot = Offset(cx, cy)) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.16f),
                            Color.Transparent,
                            accentColor.copy(alpha = 0.22f),
                            Color.Transparent,
                            Color.White.copy(alpha = 0.12f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy)
                    ),
                    radius = r * 0.96f,
                    center = Offset(cx, cy)
                )
                for (i in 1..12) {
                    val f = 0.39f + (i / 12f) * 0.56f
                    drawCircle(
                        color = if (i % 4 == 0) accentColor.copy(alpha = 0.26f) else Color.White.copy(alpha = 0.08f),
                        radius = r * f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.2f)
                    )
                }
                // Center record label
                val lr = r * 0.35f
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(accentColor, secondaryColor),
                        start = Offset(cx - lr, cy - lr),
                        end = Offset(cx + lr, cy + lr)
                    ),
                    radius = lr,
                    center = Offset(cx, cy)
                )
                // Label orientation tick
                drawLine(
                    color = labelInk.copy(alpha = 0.55f),
                    start = Offset(cx - lr * 0.55f, cy - lr * 0.32f),
                    end = Offset(cx + lr * 0.55f, cy - lr * 0.32f),
                    strokeWidth = 2.5f,
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = labelInk.copy(alpha = 0.35f),
                    radius = lr * 0.80f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.3f)
                )
            }
            // Spindle hole
            drawCircle(
                color = Color(0xFF0A0B0F),
                radius = r * 0.06f,
                center = Offset(cx, cy)
            )
        }

        // Front cardboard LP sleeve on the left
        Box(
            modifier = Modifier
                .size(198.dp)
                .shadow(14.dp, RoundedCornerShape(14.dp))
                .clip(RoundedCornerShape(14.dp))
        ) {
            BounzePlaylistCoverMosaicTile(
                title = title,
                artUrls = artUrls,
                accentColor = accentColor,
                isPublicBadge = isPublicBadge,
                modifier = Modifier.fillMaxSize()
            )
            // Left spine crease & subtle sleeve wear sheen
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawLine(
                    color = Color.White.copy(alpha = 0.28f),
                    start = Offset(10f, 0f),
                    end = Offset(10f, size.height),
                    strokeWidth = 2.2f
                )
                drawLine(
                    color = Color.Black.copy(alpha = 0.35f),
                    start = Offset(13f, 0f),
                    end = Offset(13f, size.height),
                    strokeWidth = 1.5f
                )
            }
            // LP Catalog Obi Strip on bottom-left
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xD80D0E14))
                    .border(1.dp, accentColor.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "BNZ-LP \u2022 ${trackCount}T",
                    fontFamily = tokens.monoFont,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun BounzeEditorialTypeCoverPreview(
    title: String,
    artUrls: List<String>,
    accentColor: Color,
    deepTone: Color,
    selectedMoods: Set<String>,
    isPublicBadge: Boolean,
    analytics: PlaylistAnalyticsSnapshot,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val fgInk = remember(accentColor) { contrastInkFor(accentColor) }
    val moodChipLabel = remember(selectedMoods) {
        BounzePlaylistMoodSpecs.firstOrNull { it.id in selectedMoods }?.label ?: "STUDIO EDITION"
    }
    val shape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .shadow(12.dp, shape)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(accentColor, blendStudioColors(accentColor, deepTone, 0.28f))
                )
            )
            .border(1.5.dp, Color.White.copy(alpha = 0.35f), shape)
    ) {
        // Editorial Swiss registration grid & acoustic stripe
        Canvas(modifier = Modifier.fillMaxSize()) {
            val gridInk = fgInk.copy(alpha = 0.14f)
            drawLine(gridInk, Offset(0f, size.height * 0.24f), Offset(size.width, size.height * 0.24f), strokeWidth = 1.5f)
            drawLine(gridInk, Offset(0f, size.height * 0.76f), Offset(size.width, size.height * 0.76f), strokeWidth = 1.5f)
            drawLine(gridInk, Offset(size.width * 0.68f, 0f), Offset(size.width * 0.68f, size.height), strokeWidth = 1.5f)
            // Corner target crosshair
            val cx = size.width * 0.84f
            val cy = size.height * 0.12f
            drawCircle(fgInk.copy(alpha = 0.28f), radius = 12f, center = Offset(cx, cy), style = Stroke(1.6f))
            drawLine(fgInk.copy(alpha = 0.28f), Offset(cx - 17f, cy), Offset(cx + 17f, cy), strokeWidth = 1.4f)
            drawLine(fgInk.copy(alpha = 0.28f), Offset(cx, cy - 17f), Offset(cx, cy + 17f), strokeWidth = 1.4f)
        }

        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
        ) {
            // Top catalog row
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "BOUNZE! PRESS",
                    fontFamily = tokens.monoFont,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.1.sp,
                    color = fgInk.copy(alpha = 0.85f)
                )
                if (isPublicBadge) {
                    Text(
                        text = "PUBLIC",
                        fontFamily = tokens.monoFont,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                        color = accentColor,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(fgInk)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }

            // Middle editorial bold title + inset mosaic art thumbnail
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title.uppercase(Locale.US),
                    fontFamily = tokens.displayFont,
                    fontSize = 22.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.Black,
                    color = fgInk,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (artUrls.isNotEmpty()) {
                    BounzeMosaicArtCell(
                        artUrl = artUrls.first(),
                        fallbackAccent = deepTone,
                        fallbackLabel = extractPlaylistMonogram(title),
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.5.dp, fgInk.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                    )
                }
            }

            // Bottom editorial footer metadata
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = moodChipLabel.uppercase(Locale.US),
                        fontFamily = tokens.monoFont,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = fgInk
                    )
                    Text(
                        text = "${analytics.trackCount} CUTS \u2022 ${analytics.formattedRuntime}",
                        fontFamily = tokens.monoFont,
                        fontSize = 9.sp,
                        color = fgInk.copy(alpha = 0.72f)
                    )
                }
                Text(
                    text = "NO. 026",
                    fontFamily = tokens.monoFont,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    color = fgInk.copy(alpha = 0.78f)
                )
            }
        }
    }
}

@Composable
private fun BounzeGradientAuraCoverPreview(
    title: String,
    artUrls: List<String>,
    accentColor: Color,
    secondaryColor: Color,
    auraPhase: Float,
    isPublicBadge: Boolean,
    analytics: PlaylistAnalyticsSnapshot,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val shape = RoundedCornerShape(18.dp)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .aspectRatio(1f)
            .shadow(12.dp, shape)
            .clip(shape)
            .background(Color(0xFF0A0B12))
            .border(1.5.dp, accentColor.copy(alpha = 0.60f), shape)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val orb1X = w * (0.34f + 0.16f * cos(auraPhase))
            val orb1Y = h * (0.32f + 0.14f * sin(auraPhase))
            val orb2X = w * (0.68f + 0.15f * sin(auraPhase * 1.2f))
            val orb2Y = h * (0.68f + 0.14f * cos(auraPhase * 0.9f))

            drawRect(Color(0xFF0A0B12))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accentColor.copy(alpha = 0.88f), Color.Transparent),
                    center = Offset(orb1X, orb1Y),
                    radius = w * 0.66f
                ),
                radius = w * 0.66f,
                center = Offset(orb1X, orb1Y)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(secondaryColor.copy(alpha = 0.82f), Color.Transparent),
                    center = Offset(orb2X, orb2Y),
                    radius = w * 0.64f
                ),
                radius = w * 0.64f,
                center = Offset(orb2X, orb2Y)
            )
            // Concentric acoustic prism rings
            val center = Offset(w * 0.5f, h * 0.46f)
            for (ring in 1..4) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.16f - ring * 0.025f),
                    radius = w * (0.16f + ring * 0.095f),
                    center = center,
                    style = Stroke(width = 1.4f)
                )
            }
        }

        // Floating glass medallion with album mosaic or monogram
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(98.dp)
                    .clip(CircleShape)
                    .border(2.dp, Color.White.copy(alpha = 0.65f), CircleShape)
            ) {
                if (artUrls.isNotEmpty()) {
                    BounzeMosaicArtCell(
                        artUrl = artUrls.first(),
                        fallbackAccent = accentColor,
                        fallbackLabel = extractPlaylistMonogram(title),
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    BounzeProceduralVinylEmblemCanvas(
                        title = title,
                        accentColor = accentColor,
                        compactQuarter = true,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                fontFamily = tokens.displayFont,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                softWrap = false,
            )
            Text(
                text = if (analytics.averageBpm > 0) "${analytics.averageBpm} BPM \u2022 AURA EDITION" else "BOUNZE! AURA EDITION",
                fontFamily = tokens.monoFont,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.9.sp,
                color = Color.White.copy(alpha = 0.78f)
            )
        }

        if (isPublicBadge) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xD80D0E14))
                    .border(1.dp, accentColor.copy(alpha = 0.85f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Public,
                    contentDescription = "Public",
                    tint = accentColor,
                    modifier = Modifier.size(10.dp)
                )
                Text(
                    text = "PUBLIC",
                    fontFamily = tokens.monoFont,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun BounzeCoverStyleMiniPreview(
    style: PlaylistCoverStyle,
    accent: Color,
    isSelected: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    Canvas(
        modifier = modifier
            .size(34.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (isSelected) darkenColor(accent, 0.70f) else tokens.palette.bg)
    ) {
        val w = size.width
        val h = size.height
        val pad = 4f
        when (style) {
            PlaylistCoverStyle.MOSAIC_4 -> {
                val cellW = (w - pad * 3f) / 2f
                val cellH = (h - pad * 3f) / 2f
                drawRoundRect(accent, Offset(pad, pad), Size(cellW, cellH), CornerRadius(3f, 3f))
                drawRoundRect(accent.copy(alpha = 0.55f), Offset(pad * 2f + cellW, pad), Size(cellW, cellH), CornerRadius(3f, 3f))
                drawRoundRect(accent.copy(alpha = 0.42f), Offset(pad, pad * 2f + cellH), Size(cellW, cellH), CornerRadius(3f, 3f))
                drawRoundRect(lightenColor(accent, 0.25f), Offset(pad * 2f + cellW, pad * 2f + cellH), Size(cellW, cellH), CornerRadius(3f, 3f))
            }
            PlaylistCoverStyle.VINYL_JACKET -> {
                drawCircle(Color(0xFF12131A), radius = h * 0.34f, center = Offset(w * 0.66f, h * 0.5f))
                drawCircle(accent, radius = h * 0.13f, center = Offset(w * 0.66f, h * 0.5f))
                drawRoundRect(accent.copy(alpha = 0.9f), Offset(pad, pad + 2f), Size(w * 0.54f, h - pad * 2f - 4f), CornerRadius(4f, 4f))
            }
            PlaylistCoverStyle.EDITORIAL_TYPE -> {
                drawRoundRect(accent, Offset(pad, pad), Size(w - pad * 2f, h - pad * 2f), CornerRadius(5f, 5f))
                val ink = contrastInkFor(accent)
                drawLine(ink, Offset(pad + 4f, h * 0.36f), Offset(w - pad - 4f, h * 0.36f), strokeWidth = 3f, cap = StrokeCap.Round)
                drawLine(ink.copy(alpha = 0.7f), Offset(pad + 4f, h * 0.58f), Offset(w * 0.64f, h * 0.58f), strokeWidth = 2.4f, cap = StrokeCap.Round)
                drawCircle(ink.copy(alpha = 0.6f), radius = 3f, center = Offset(w - pad - 6f, h * 0.72f))
            }
            PlaylistCoverStyle.GRADIENT_AURA -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accent, accent.copy(alpha = 0.15f), Color.Transparent),
                        center = Offset(w * 0.5f, h * 0.5f),
                        radius = w * 0.48f
                    ),
                    radius = w * 0.48f,
                    center = Offset(w * 0.5f, h * 0.5f)
                )
                drawCircle(Color.White.copy(alpha = 0.75f), radius = w * 0.20f, center = Offset(w * 0.5f, h * 0.5f), style = Stroke(1.8f))
            }
        }
    }
}

@Composable
private fun BounzePlaylistSurfacePreviewStrip(
    title: String,
    artUrls: List<String>,
    accentColor: Color,
    isPublicProfile: Boolean,
    analytics: PlaylistAnalyticsSnapshot,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val safeTitle = title.trim().ifBlank { "Untitled Studio Mix" }

    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(tokens.palette.surface)
            .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
            .padding(10.dp)
    ) {
        BounzePlaylistCoverMosaicTile(
            title = safeTitle,
            artUrls = artUrls,
            accentColor = accentColor,
            isPublicBadge = isPublicProfile,
            modifier = Modifier.size(58.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (isPublicProfile) "PUBLIC PROFILE SHELF PREVIEW" else "LIBRARY CARD PREVIEW",
                fontFamily = tokens.monoFont,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = tokens.palette.accent
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = safeTitle,
                fontFamily = tokens.displayFont,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
            Text(
                text = "${analytics.trackCount} tracks \u2022 ${analytics.formattedRuntime} \u2022 ${analytics.dominantGenre}",
                fontFamily = tokens.bodyFont,
                fontSize = 11.sp,
                color = tokens.palette.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(if (isPublicProfile) accentColor else tokens.palette.surface2)
                .border(
                    1.dp,
                    if (isPublicProfile) accentColor else tokens.palette.borderColor.copy(alpha = 0.6f),
                    RoundedCornerShape(999.dp)
                )
                .padding(horizontal = 9.dp, vertical = 5.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (isPublicProfile) Icons.Rounded.Public else Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = if (isPublicProfile) contrastInkFor(accentColor) else tokens.palette.inkMuted,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = if (isPublicProfile) "Public" else "Private",
                    fontFamily = tokens.monoFont,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isPublicProfile) contrastInkFor(accentColor) else tokens.palette.inkMuted
                )
            }
        }
    }
}


// =================================================================================================
// MAIN PUBLIC STUDIO DIALOG — BOUNZE! PLAYLIST CRAFT, COVER DESIGNER & UNIVERSAL IMPORTER
// =================================================================================================

@Composable
fun BounzeFlagshipPlaylistStudioDialog(
    allTracks: List<TrackEntity>,
    initialName: String = "",
    initialTrackIds: List<String> = emptyList(),
    onSavePlaylist: (title: String, trackIds: List<String>, description: String, coverAccentHex: String, isPublicProfile: Boolean) -> Unit,
    onShowToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalOrngTokens.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val tracksById = remember(allTracks) { allTracks.associateBy { it.id } }

    // Studio navigation state
    var activeTab by remember { mutableStateOf(PlaylistStudioTab.CRAFT_COVER) }

    // Tab 1: Craft & Cover state
    var playlistTitle by remember { mutableStateOf(initialName) }
    var description by remember { mutableStateOf("") }
    var selectedSwatch by remember { mutableStateOf(BounzeStudioAccentSwatches.first()) }
    var selectedCoverStyle by remember { mutableStateOf(PlaylistCoverStyle.MOSAIC_4) }
    var selectedMoods by remember { mutableStateOf<Set<String>>(emptySet()) }
    var isPublicProfile by remember { mutableStateOf(true) }
    var titleIdeaCounter by remember { mutableIntStateOf(0) }

    // Tab 2: Tracks & Reorder state
    var selectedTrackIds by remember {
        mutableStateOf(
            initialTrackIds.distinct().filter { id -> allTracks.any { it.id == id } }
        )
    }
    var activeSortMode by remember { mutableStateOf(PlaylistSortMode.MANUAL) }
    var librarySearchQuery by remember { mutableStateOf("") }
    var libraryFilter by remember { mutableStateOf(PlaylistLibraryFilter.ALL) }
    var lastRemovedTrackId by remember { mutableStateOf<String?>(null) }
    var lastRemovedTrackIndex by remember { mutableIntStateOf(0) }

    // Tab 3: Universal Multi-Platform Import state
    var importSubMode by remember { mutableStateOf(PlaylistImportSubMode.URL_IMPORT) }
    var importUrlInput by remember { mutableStateOf("") }
    var importTextTitle by remember { mutableStateOf("") }
    var importTextBody by remember { mutableStateOf("") }
    var isImportingExternal by remember { mutableStateOf(false) }
    var importStatusBanner by remember { mutableStateOf<String?>(null) }
    var importErrorBanner by remember { mutableStateOf<String?>(null) }
    var activeImportMatchSummary by remember { mutableStateOf<UniversalImportMatchSummary?>(null) }
    var includedImportIndices by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var adoptImportedTitle by remember { mutableStateOf(true) }
    var replaceExistingOnImport by remember { mutableStateOf(false) }
    var savedExternalPlaylists by remember { mutableStateOf<List<ConnectedServicePlaylist>>(emptyList()) }

    LaunchedEffect(Unit) {
        savedExternalPlaylists = BounzeMultiServicePlaylistEngine.getSavedImportedPlaylists(context)
    }

    val selectedTracks = remember(selectedTrackIds, tracksById) {
        selectedTrackIds.mapNotNull { tracksById[it] }
    }
    val analytics = remember(selectedTracks) {
        computePlaylistAnalytics(selectedTracks)
    }
    val coverArtUrls = remember(selectedTracks) {
        selectedTracks.mapNotNull { it.artUri?.trim()?.takeIf { uri -> uri.isNotBlank() } }.distinct().take(4)
    }

    fun applyMatchSummary(summary: UniversalImportMatchSummary) {
        activeImportMatchSummary = summary
        includedImportIndices = summary.candidates
            .filter { it.matchedTrack != null }
            .map { it.index }
            .toSet()
        importErrorBanner = null
        importStatusBanner = "Parsed ${summary.candidates.size} tracks \u2022 Matched ${summary.totalMatched} in your local library"
    }

    fun triggerSavePlaylist() {
        val cleanedTitle = playlistTitle.trim().ifBlank {
            generateEditorialTitle(selectedMoods, selectedTracks, titleIdeaCounter)
        }
        val moodSuffix = if (selectedMoods.isNotEmpty() && !description.contains("#")) {
            val tags = BounzePlaylistMoodSpecs
                .filter { it.id in selectedMoods }
                .joinToString(" \u2022 ") { it.label }
            if (description.isBlank()) "Mood: $tags" else "${description.trim()}\n\nMood: $tags"
        } else {
            description.trim()
        }
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        onSavePlaylist(
            cleanedTitle,
            selectedTrackIds,
            moodSuffix,
            selectedSwatch.hex,
            isPublicProfile
        )
        onShowToast(
            if (isPublicProfile) {
                "Saved \"$cleanedTitle\" (${selectedTrackIds.size} tracks) to Library & Public Profile"
            } else {
                "Saved \"$cleanedTitle\" (${selectedTrackIds.size} tracks) to Library"
            }
        )
        onDismiss()
    }

    fun applySortMode(mode: PlaylistSortMode) {
        activeSortMode = mode
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (mode == PlaylistSortMode.MANUAL || selectedTrackIds.size <= 1) return
        val currentList = selectedTrackIds.mapNotNull { tracksById[it] }
        val sorted = when (mode) {
            PlaylistSortMode.MANUAL -> currentList
            PlaylistSortMode.TITLE_AZ -> currentList.sortedBy { it.title.lowercase(Locale.US) }
            PlaylistSortMode.ARTIST_AZ -> currentList.sortedWith(
                compareBy<TrackEntity> { it.artist.lowercase(Locale.US) }
                    .thenBy { it.title.lowercase(Locale.US) }
            )
            PlaylistSortMode.BPM_ASC -> currentList.sortedWith(
                compareBy<TrackEntity> { if (it.bpm > 0) it.bpm else Int.MAX_VALUE }
                    .thenBy { it.title.lowercase(Locale.US) }
            )
            PlaylistSortMode.BPM_DESC -> currentList.sortedWith(
                compareByDescending<TrackEntity> { it.bpm }
                    .thenBy { it.title.lowercase(Locale.US) }
            )
            PlaylistSortMode.SHUFFLE -> currentList.shuffled()
        }
        selectedTrackIds = sorted.map { it.id }
        onShowToast("Sorted by ${mode.label}")
    }

    BounzeFullBleedDialog(
        onDismissRequest = onDismiss,
        dismissOnClickOutside = false
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.palette.bg)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            val isWideStudio = maxWidth >= 720.dp

            Column(modifier = Modifier.fillMaxSize()) {
                // Studio Header Bar
                BounzePlaylistStudioHeader(
                    playlistTitle = playlistTitle,
                    trackCount = selectedTrackIds.size,
                    accentColor = selectedSwatch.primary,
                    isEditingExisting = initialName.isNotBlank() || initialTrackIds.isNotEmpty(),
                    onDismiss = onDismiss,
                    onSave = ::triggerSavePlaylist
                )

                // Tactile 3-Tab Segmented Switcher
                BounzePlaylistStudioTabBar(
                    activeTab = activeTab,
                    selectedTrackCount = selectedTrackIds.size,
                    importedCandidateCount = activeImportMatchSummary?.totalMatched ?: 0,
                    accentColor = selectedSwatch.primary,
                    onSelectTab = { tab ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        activeTab = tab
                    }
                )

                HorizontalDivider(
                    thickness = 1.dp,
                    color = tokens.palette.borderColor.copy(alpha = 0.55f)
                )

                // Main Tab Content Body
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when (activeTab) {
                        PlaylistStudioTab.CRAFT_COVER -> {
                            BounzePlaylistCraftCoverTab(
                                isWideStudio = isWideStudio,
                                title = playlistTitle,
                                onTitleChange = { playlistTitle = it },
                                description = description,
                                onDescriptionChange = { description = it },
                                selectedSwatch = selectedSwatch,
                                onSelectSwatch = { sw ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedSwatch = sw
                                },
                                selectedCoverStyle = selectedCoverStyle,
                                onSelectCoverStyle = { st ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedCoverStyle = st
                                },
                                selectedMoods = selectedMoods,
                                onToggleMood = { moodId ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedMoods = if (moodId in selectedMoods) {
                                        selectedMoods - moodId
                                    } else {
                                        selectedMoods + moodId
                                    }
                                },
                                isPublicProfile = isPublicProfile,
                                onTogglePublicProfile = { enabled ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    isPublicProfile = enabled
                                },
                                artUrls = coverArtUrls,
                                analytics = analytics,
                                onInspireTitle = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    titleIdeaCounter += 1
                                    playlistTitle = generateEditorialTitle(
                                        selectedMoods = selectedMoods,
                                        selectedTracks = selectedTracks,
                                        cycleSeed = titleIdeaCounter
                                    )
                                },
                                onApplyLinerTemplate = { templateKey ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    description = buildLinerNotesTemplate(templateKey, analytics, selectedMoods)
                                },
                                onAutoPickMoodTracks = {
                                    val matchingSpecs = BounzePlaylistMoodSpecs.filter { it.id in selectedMoods }
                                    val picked = allTracks
                                        .filter { it.id !in selectedTrackIds }
                                        .map { track ->
                                            var score = 0
                                            for (spec in matchingSpecs) {
                                                if (spec.id == "hi_res" && isTrackLossless(track)) score += 4
                                                if (track.bpm in spec.bpmMin..spec.bpmMax) score += 2
                                                val hay = "${track.genre} ${track.moodTags} ${track.title} ${track.album}".lowercase(Locale.US)
                                                if (spec.keywords.any { kw -> hay.contains(kw) }) score += 3
                                            }
                                            if (track.isFavorite) score += 1
                                            track to score
                                        }
                                        .sortedByDescending { it.second }
                                        .take(8)
                                        .map { it.first.id }
                                    if (picked.isNotEmpty()) {
                                        selectedTrackIds = (selectedTrackIds + picked).distinct()
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onShowToast("Added ${picked.size} mood-matched songs to playlist")
                                    } else {
                                        onShowToast("All matching library tracks are already in your playlist")
                                    }
                                },
                                onJumpToTracks = {
                                    activeTab = PlaylistStudioTab.TRACKS_REORDER
                                }
                            )
                        }

                        PlaylistStudioTab.TRACKS_REORDER -> {
                            BounzePlaylistTracksReorderTab(
                                isWideStudio = isWideStudio,
                                allTracks = allTracks,
                                selectedTrackIds = selectedTrackIds,
                                tracksById = tracksById,
                                analytics = analytics,
                                accentColor = selectedSwatch.primary,
                                activeSortMode = activeSortMode,
                                searchQuery = librarySearchQuery,
                                onSearchQueryChange = { librarySearchQuery = it },
                                libraryFilter = libraryFilter,
                                onLibraryFilterChange = { libraryFilter = it },
                                lastRemovedTrack = lastRemovedTrackId?.let { tracksById[it] },
                                onUndoRemove = {
                                    val restoreId = lastRemovedTrackId
                                    if (restoreId != null && restoreId !in selectedTrackIds) {
                                        val mutable = selectedTrackIds.toMutableList()
                                        val safeIdx = lastRemovedTrackIndex.coerceIn(0, mutable.size)
                                        mutable.add(safeIdx, restoreId)
                                        selectedTrackIds = mutable
                                        lastRemovedTrackId = null
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                },
                                onSelectSortMode = ::applySortMode,
                                onMoveTrackUp = { index ->
                                    if (index > 0 && index < selectedTrackIds.size) {
                                        val mutable = selectedTrackIds.toMutableList()
                                        val moved = mutable.removeAt(index)
                                        mutable.add(index - 1, moved)
                                        selectedTrackIds = mutable
                                        activeSortMode = PlaylistSortMode.MANUAL
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                },
                                onMoveTrackDown = { index ->
                                    if (index >= 0 && index < selectedTrackIds.size - 1) {
                                        val mutable = selectedTrackIds.toMutableList()
                                        val moved = mutable.removeAt(index)
                                        mutable.add(index + 1, moved)
                                        selectedTrackIds = mutable
                                        activeSortMode = PlaylistSortMode.MANUAL
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                },
                                onRemoveTrack = { index ->
                                    if (index in selectedTrackIds.indices) {
                                        val mutable = selectedTrackIds.toMutableList()
                                        val removed = mutable.removeAt(index)
                                        selectedTrackIds = mutable
                                        lastRemovedTrackId = removed
                                        lastRemovedTrackIndex = index
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                },
                                onToggleLibraryTrack = { trackId ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedTrackIds = if (trackId in selectedTrackIds) {
                                        selectedTrackIds.filterNot { it == trackId }
                                    } else {
                                        selectedTrackIds + trackId
                                    }
                                },
                                onAddFilteredBatch = { idsToAdd ->
                                    val fresh = idsToAdd.filterNot { it in selectedTrackIds }
                                    if (fresh.isNotEmpty()) {
                                        selectedTrackIds = selectedTrackIds + fresh
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onShowToast("Added ${fresh.size} songs to playlist")
                                    }
                                },
                                onReverseOrder = {
                                    if (selectedTrackIds.size > 1) {
                                        selectedTrackIds = selectedTrackIds.reversed()
                                        activeSortMode = PlaylistSortMode.MANUAL
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onShowToast("Reversed track sequence")
                                    }
                                },
                                onClearAllTracks = {
                                    if (selectedTrackIds.isNotEmpty()) {
                                        selectedTrackIds = emptyList()
                                        lastRemovedTrackId = null
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onShowToast("Cleared playlist tracks")
                                    }
                                },
                                onJumpToImport = {
                                    activeTab = PlaylistStudioTab.UNIVERSAL_IMPORT
                                }
                            )
                        }

                        PlaylistStudioTab.UNIVERSAL_IMPORT -> {
                            BounzePlaylistUniversalImportTab(
                                isWideStudio = isWideStudio,
                                allTracks = allTracks,
                                accentColor = selectedSwatch.primary,
                                subMode = importSubMode,
                                onSelectSubMode = { mode ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    importSubMode = mode
                                },
                                urlInput = importUrlInput,
                                onUrlInputChange = {
                                    importUrlInput = it
                                    importErrorBanner = null
                                },
                                textTitleInput = importTextTitle,
                                onTextTitleChange = { importTextTitle = it },
                                textBodyInput = importTextBody,
                                onTextBodyChange = {
                                    importTextBody = it
                                    importErrorBanner = null
                                },
                                isImporting = isImportingExternal,
                                statusBanner = importStatusBanner,
                                errorBanner = importErrorBanner,
                                matchSummary = activeImportMatchSummary,
                                includedIndices = includedImportIndices,
                                adoptImportedTitle = adoptImportedTitle,
                                onToggleAdoptTitle = { adoptImportedTitle = it },
                                replaceExisting = replaceExistingOnImport,
                                onToggleReplaceExisting = { replaceExistingOnImport = it },
                                savedExternalPlaylists = savedExternalPlaylists,
                                onFetchFromUrl = {
                                    val cleanUrl = importUrlInput.trim()
                                    if (!cleanUrl.startsWith("http://", true) && !cleanUrl.startsWith("https://", true)) {
                                        importErrorBanner = "Paste a full playlist link starting with https:// (Spotify, Apple Music, YouTube, SoundCloud, Tidal, Deezer, or Qobuz)."
                                    } else {
                                        isImportingExternal = true
                                        importErrorBanner = null
                                        importStatusBanner = "Fetching playlist metadata & tracks..."
                                        scope.launch {
                                            val result = runCatching {
                                                BounzeMultiServicePlaylistEngine.importPlaylistFromUrl(context, cleanUrl)
                                            }.getOrNull()
                                            isImportingExternal = false
                                            if (result == null || result.tracks.isEmpty()) {
                                                importStatusBanner = null
                                                importErrorBanner = "Could not extract public tracks from that URL. Make sure the playlist is set to Public, or paste the tracklist in the Text / M3U8 tab."
                                            } else {
                                                savedExternalPlaylists = BounzeMultiServicePlaylistEngine.getSavedImportedPlaylists(context)
                                                val summary = matchImportedPlaylistToLocalLibrary(result, allTracks)
                                                applyMatchSummary(summary)
                                                onShowToast("Fetched \"${result.title}\" (${result.tracks.size} tracks)")
                                            }
                                        }
                                    }
                                },
                                onParseFromText = {
                                    val raw = importTextBody.trim()
                                    if (raw.isBlank()) {
                                        importErrorBanner = "Paste at least one \"Artist - Song Title\" line or #EXTM3U block first."
                                    } else {
                                        val parsed = BounzeMultiServicePlaylistEngine.importPlaylistFromText(
                                            context = context,
                                            playlistTitle = importTextTitle.trim().ifBlank { playlistTitle.trim().ifBlank { "Imported Mix" } },
                                            rawText = raw
                                        )
                                        if (parsed == null || parsed.tracks.isEmpty()) {
                                            importErrorBanner = "No valid track lines found. Try format: Artist - Song Title (one per line) or #EXTINF M3U8."
                                        } else {
                                            savedExternalPlaylists = BounzeMultiServicePlaylistEngine.getSavedImportedPlaylists(context)
                                            val summary = matchImportedPlaylistToLocalLibrary(parsed, allTracks)
                                            applyMatchSummary(summary)
                                            onShowToast("Parsed ${parsed.tracks.size} tracks from text")
                                        }
                                    }
                                },
                                onLoadSavedPlaylist = { savedPl ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val summary = matchImportedPlaylistToLocalLibrary(savedPl, allTracks)
                                    applyMatchSummary(summary)
                                    onShowToast("Loaded \"${savedPl.title}\" (${summary.totalMatched}/${summary.candidates.size} matched)")
                                },
                                onDeleteSavedPlaylist = { savedPl ->
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    BounzeMultiServicePlaylistEngine.deleteSavedImportedPlaylist(context, savedPl.id)
                                    savedExternalPlaylists = BounzeMultiServicePlaylistEngine.getSavedImportedPlaylists(context)
                                    if (activeImportMatchSummary?.playlist?.id == savedPl.id) {
                                        activeImportMatchSummary = null
                                        includedImportIndices = emptySet()
                                    }
                                    onShowToast("Removed saved import \"${savedPl.title}\"")
                                },
                                onToggleCandidateIncluded = { idx ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    includedImportIndices = if (idx in includedImportIndices) {
                                        includedImportIndices - idx
                                    } else {
                                        includedImportIndices + idx
                                    }
                                },
                                onSelectAllMatchedCandidates = {
                                    val sum = activeImportMatchSummary ?: return@BounzePlaylistUniversalImportTab
                                    val allMatched = sum.candidates.filter { it.matchedTrack != null }.map { it.index }.toSet()
                                    includedImportIndices = if (includedImportIndices.size == allMatched.size) emptySet() else allMatched
                                },
                                onManualLinkCandidate = { candidateIndex, chosenTrack ->
                                    val sum = activeImportMatchSummary ?: return@BounzePlaylistUniversalImportTab
                                    val updatedList = sum.candidates.map { cand ->
                                        if (cand.index == candidateIndex) {
                                            cand.copy(
                                                matchedTrack = chosenTrack,
                                                confidence = PlaylistMatchConfidence.EXACT,
                                                score = 1.0f,
                                                isManuallyLinked = true
                                            )
                                        } else cand
                                    }
                                    activeImportMatchSummary = sum.copy(
                                        candidates = updatedList,
                                        exactCount = updatedList.count { it.confidence == PlaylistMatchConfidence.EXACT },
                                        highCount = updatedList.count { it.confidence == PlaylistMatchConfidence.HIGH },
                                        closeCount = updatedList.count { it.confidence == PlaylistMatchConfidence.CLOSE },
                                        unmatchedCount = updatedList.count { it.confidence == PlaylistMatchConfidence.UNMATCHED }
                                    )
                                    includedImportIndices = includedImportIndices + candidateIndex
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onShowToast("Linked \"${chosenTrack.title}\"")
                                },
                                onCommitImportIntoPlaylist = {
                                    val sum = activeImportMatchSummary ?: return@BounzePlaylistUniversalImportTab
                                    val importedIds = sum.candidates
                                        .filter { it.index in includedImportIndices && it.matchedTrack != null }
                                        .mapNotNull { it.matchedTrack?.id }
                                        .distinct()
                                    if (importedIds.isEmpty()) {
                                        onShowToast("No local matched songs selected to import")
                                        return@BounzePlaylistUniversalImportTab
                                    }
                                    selectedTrackIds = if (replaceExistingOnImport) {
                                        importedIds
                                    } else {
                                        (selectedTrackIds + importedIds).distinct()
                                    }
                                    if (adoptImportedTitle && sum.playlist.title.isNotBlank()) {
                                        playlistTitle = sum.playlist.title
                                    }
                                    if (description.isBlank() && sum.playlist.subtitle.isNotBlank()) {
                                        description = "Imported from ${sum.playlist.service.displayName} \u2022 ${sum.playlist.subtitle}"
                                    }
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onShowToast("Imported ${importedIds.size} songs into \"${playlistTitle.ifBlank { sum.playlist.title }}\"")
                                    activeTab = PlaylistStudioTab.TRACKS_REORDER
                                },
                                onShowToast = onShowToast
                            )
                        }
                    }
                }

                // Persistent Studio Footer Bar
                BounzePlaylistStudioFooterBar(
                    analytics = analytics,
                    isPublicProfile = isPublicProfile,
                    accentColor = selectedSwatch.primary,
                    activeTab = activeTab,
                    onAdvanceTab = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        activeTab = when (activeTab) {
                            PlaylistStudioTab.CRAFT_COVER -> PlaylistStudioTab.TRACKS_REORDER
                            PlaylistStudioTab.TRACKS_REORDER -> PlaylistStudioTab.UNIVERSAL_IMPORT
                            PlaylistStudioTab.UNIVERSAL_IMPORT -> PlaylistStudioTab.CRAFT_COVER
                        }
                    },
                    onSavePlaylist = ::triggerSavePlaylist
                )
            }
        }
    }
}

@Composable
private fun BounzePlaylistStudioHeader(
    playlistTitle: String,
    trackCount: Int,
    accentColor: Color,
    isEditingExisting: Boolean,
    onDismiss: () -> Unit,
    onSave: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val saveFg = remember(accentColor) { contrastInkFor(accentColor) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(tokens.palette.surface)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        // Close button
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(tokens.palette.surface2)
                .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.65f), CircleShape)
                .clickable(onClick = onDismiss)
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Close Playlist Studio",
                tint = tokens.palette.ink,
                modifier = Modifier.size(19.dp)
            )
        }

        // Editorial studio title & live subtitle
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (isEditingExisting) "EDIT PLAYLIST STUDIO" else "PLAYLIST STUDIO",
                    fontFamily = tokens.displayFont,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp,
                    color = tokens.palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(accentColor.copy(alpha = 0.22f))
                        .border(1.dp, accentColor.copy(alpha = 0.7f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "$trackCount",
                        fontFamily = tokens.monoFont,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = tokens.palette.ink,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text(
                text = playlistTitle.trim().ifBlank { "Craft cover, sequence tracks & import from any platform" },
                fontFamily = tokens.bodyFont,
                fontSize = 11.5.sp,
                color = tokens.palette.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
        }

        // Save primary pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(accentColor)
                .border(1.2.dp, tokens.palette.ink.copy(alpha = 0.22f), RoundedCornerShape(999.dp))
                .clickable(onClick = onSave)
                .padding(horizontal = 14.dp, vertical = 9.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Save Playlist",
                tint = saveFg,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Save",
                fontFamily = tokens.displayFont,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = saveFg,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun BounzePlaylistStudioTabBar(
    activeTab: PlaylistStudioTab,
    selectedTrackCount: Int,
    importedCandidateCount: Int,
    accentColor: Color,
    onSelectTab: (PlaylistStudioTab) -> Unit
) {
    val tokens = LocalOrngTokens.current

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(tokens.palette.surface)
            .padding(start = 14.dp, end = 14.dp, bottom = 12.dp)
    ) {
        PlaylistStudioTab.entries.forEach { tab ->
            val selected = tab == activeTab
            val bgColor by animateColorAsState(
                targetValue = if (selected) accentColor else tokens.palette.surface2,
                animationSpec = tween(220),
                label = "tab_bg"
            )
            val contentColor = if (selected) contrastInkFor(accentColor) else tokens.palette.inkMuted
            val badgeText = when (tab) {
                PlaylistStudioTab.CRAFT_COVER -> null
                PlaylistStudioTab.TRACKS_REORDER -> if (selectedTrackCount > 0) "$selectedTrackCount" else null
                PlaylistStudioTab.UNIVERSAL_IMPORT -> if (importedCandidateCount > 0) "$importedCandidateCount" else null
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(bgColor)
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) tokens.palette.ink.copy(alpha = 0.28f) else tokens.palette.borderColor.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .clickable { onSelectTab(tab) }
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = tab.icon,
                    contentDescription = tab.shortLabel,
                    tint = contentColor,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = tab.shortLabel,
                    fontFamily = tokens.displayFont,
                    fontSize = 11.5.sp,
                    fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
                if (badgeText != null) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (selected) contentColor.copy(alpha = 0.16f)
                                else tokens.palette.bg.copy(alpha = 0.8f)
                            )
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = badgeText,
                            fontFamily = tokens.monoFont,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) contentColor else tokens.palette.ink
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BounzePlaylistStudioFooterBar(
    analytics: PlaylistAnalyticsSnapshot,
    isPublicProfile: Boolean,
    accentColor: Color,
    activeTab: PlaylistStudioTab,
    onAdvanceTab: () -> Unit,
    onSavePlaylist: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val saveInk = remember(accentColor) { contrastInkFor(accentColor) }
    val nextLabel = when (activeTab) {
        PlaylistStudioTab.CRAFT_COVER -> "Tracks \u2192"
        PlaylistStudioTab.TRACKS_REORDER -> "Import \u2192"
        PlaylistStudioTab.UNIVERSAL_IMPORT -> "Cover \u2192"
    }

    Surface(
        color = tokens.palette.surface,
        tonalElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            HorizontalDivider(thickness = 1.dp, color = tokens.palette.borderColor.copy(alpha = 0.6f))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${analytics.trackCount} ${if (analytics.trackCount == 1) "SONG" else "SONGS"} \u2022 ${analytics.formattedRuntime}",
                        fontFamily = tokens.monoFont,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = tokens.palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                    Text(
                        text = buildString {
                            append(if (isPublicProfile) "Visible on Public Profile" else "Private Library Playlist")
                            if (analytics.losslessCount > 0) append(" \u2022 ${analytics.losslessCount} Lossless")
                        },
                        fontFamily = tokens.bodyFont,
                        fontSize = 10.5.sp,
                        color = tokens.palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.palette.surface2)
                        .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                        .clickable(onClick = onAdvanceTab)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = nextLabel,
                        fontFamily = tokens.monoFont,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.palette.ink
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(accentColor)
                        .clickable(onClick = onSavePlaylist)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Save,
                        contentDescription = null,
                        tint = saveInk,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Save Playlist",
                        fontFamily = tokens.displayFont,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        color = saveInk,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

// =================================================================================================
// TAB 1 — CRAFT & COVER DESIGNER
// =================================================================================================

@Composable
private fun BounzePlaylistCraftCoverTab(
    isWideStudio: Boolean,
    title: String,
    onTitleChange: (String) -> Unit,
    description: String,
    onDescriptionChange: (String) -> Unit,
    selectedSwatch: PlaylistStudioSwatch,
    onSelectSwatch: (PlaylistStudioSwatch) -> Unit,
    selectedCoverStyle: PlaylistCoverStyle,
    onSelectCoverStyle: (PlaylistCoverStyle) -> Unit,
    selectedMoods: Set<String>,
    onToggleMood: (String) -> Unit,
    isPublicProfile: Boolean,
    onTogglePublicProfile: (Boolean) -> Unit,
    artUrls: List<String>,
    analytics: PlaylistAnalyticsSnapshot,
    onInspireTitle: () -> Unit,
    onApplyLinerTemplate: (String) -> Unit,
    onAutoPickMoodTracks: () -> Unit,
    onJumpToTracks: () -> Unit
) {
    val scrollState = rememberScrollState()

    if (isWideStudio) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            // Left Column: Live Stage + Surface Previews
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .weight(0.45f)
                    .verticalScroll(rememberScrollState())
            ) {
                BounzeStudioLiveCoverStage(
                    title = title,
                    artUrls = artUrls,
                    swatch = selectedSwatch,
                    coverStyle = selectedCoverStyle,
                    selectedMoods = selectedMoods,
                    isPublicProfile = isPublicProfile,
                    analytics = analytics,
                    onCoverTapped = {
                        val nextIdx = (PlaylistCoverStyle.entries.indexOf(selectedCoverStyle) + 1) % PlaylistCoverStyle.entries.size
                        onSelectCoverStyle(PlaylistCoverStyle.entries[nextIdx])
                    }
                )
                BounzePlaylistSurfacePreviewStrip(
                    title = title,
                    artUrls = artUrls,
                    accentColor = selectedSwatch.primary,
                    isPublicProfile = isPublicProfile,
                    analytics = analytics
                )
                BounzeCraftQuickTelemetryCard(
                    analytics = analytics,
                    accentColor = selectedSwatch.primary,
                    onManageTracks = onJumpToTracks
                )
            }

            // Right Column: Full Designer Controls
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .weight(0.55f)
                    .verticalScroll(scrollState)
                    .padding(bottom = 24.dp)
            ) {
                BounzeCraftIdentitySection(
                    title = title,
                    onTitleChange = onTitleChange,
                    description = description,
                    onDescriptionChange = onDescriptionChange,
                    accentColor = selectedSwatch.primary,
                    onInspireTitle = onInspireTitle,
                    onApplyLinerTemplate = onApplyLinerTemplate
                )
                BounzeCraftCoverStyleSelector(
                    selectedStyle = selectedCoverStyle,
                    accentColor = selectedSwatch.primary,
                    onSelectStyle = onSelectCoverStyle
                )
                BounzeCraftAccentSwatchesGrid(
                    selectedSwatch = selectedSwatch,
                    onSelectSwatch = onSelectSwatch
                )
                BounzeCraftMoodTagsSection(
                    selectedMoods = selectedMoods,
                    accentColor = selectedSwatch.primary,
                    onToggleMood = onToggleMood,
                    onAutoPickMoodTracks = onAutoPickMoodTracks
                )
                BounzeCraftPublicProfileCard(
                    isPublicProfile = isPublicProfile,
                    accentColor = selectedSwatch.primary,
                    onToggle = onTogglePublicProfile
                )
            }
        }
    } else {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            BounzeStudioLiveCoverStage(
                title = title,
                artUrls = artUrls,
                swatch = selectedSwatch,
                coverStyle = selectedCoverStyle,
                selectedMoods = selectedMoods,
                isPublicProfile = isPublicProfile,
                analytics = analytics,
                onCoverTapped = {
                    val nextIdx = (PlaylistCoverStyle.entries.indexOf(selectedCoverStyle) + 1) % PlaylistCoverStyle.entries.size
                    onSelectCoverStyle(PlaylistCoverStyle.entries[nextIdx])
                }
            )
            BounzeCraftCoverStyleSelector(
                selectedStyle = selectedCoverStyle,
                accentColor = selectedSwatch.primary,
                onSelectStyle = onSelectCoverStyle
            )
            BounzeCraftAccentSwatchesGrid(
                selectedSwatch = selectedSwatch,
                onSelectSwatch = onSelectSwatch
            )
            BounzeCraftIdentitySection(
                title = title,
                onTitleChange = onTitleChange,
                description = description,
                onDescriptionChange = onDescriptionChange,
                accentColor = selectedSwatch.primary,
                onInspireTitle = onInspireTitle,
                onApplyLinerTemplate = onApplyLinerTemplate
            )
            BounzeCraftMoodTagsSection(
                selectedMoods = selectedMoods,
                accentColor = selectedSwatch.primary,
                onToggleMood = onToggleMood,
                onAutoPickMoodTracks = onAutoPickMoodTracks
            )
            BounzeCraftPublicProfileCard(
                isPublicProfile = isPublicProfile,
                accentColor = selectedSwatch.primary,
                onToggle = onTogglePublicProfile
            )
            BounzePlaylistSurfacePreviewStrip(
                title = title,
                artUrls = artUrls,
                accentColor = selectedSwatch.primary,
                isPublicProfile = isPublicProfile,
                analytics = analytics
            )
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun BounzeStudioSectionHeader(
    eyebrow: String,
    title: String,
    trailing: (@Composable () -> Unit)? = null
) {
    val tokens = LocalOrngTokens.current
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = eyebrow.uppercase(Locale.US),
                fontFamily = tokens.monoFont,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = tokens.palette.accent
            )
            Text(
                text = title,
                fontFamily = tokens.displayFont,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                color = tokens.palette.ink
            )
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
private fun BounzeCraftCoverStyleSelector(
    selectedStyle: PlaylistCoverStyle,
    accentColor: Color,
    onSelectStyle: (PlaylistCoverStyle) -> Unit
) {
    val tokens = LocalOrngTokens.current

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(tokens.palette.surface)
            .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
            .padding(14.dp)
    ) {
        BounzeStudioSectionHeader(
            eyebrow = "Artwork Framing",
            title = "Cover Style"
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PlaylistCoverStyle.entries.chunked(2).forEach { rowItems ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    rowItems.forEach { style ->
                        val isSelected = style == selectedStyle
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isSelected) accentColor.copy(alpha = if (tokens.palette.isDark) 0.22f else 0.28f)
                                    else tokens.palette.surface2
                                )
                                .border(
                                    width = if (isSelected) 1.8.dp else 1.dp,
                                    color = if (isSelected) accentColor else tokens.palette.borderColor.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { onSelectStyle(style) }
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            BounzeCoverStyleMiniPreview(
                                style = style,
                                accent = accentColor,
                                isSelected = isSelected
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = style.label,
                                    fontFamily = tokens.displayFont,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    softWrap = false,
                                )
                                Text(
                                    text = style.subtitle,
                                    fontFamily = tokens.bodyFont,
                                    fontSize = 10.sp,
                                    color = tokens.palette.inkMuted,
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
}

@Composable
private fun BounzeCraftAccentSwatchesGrid(
    selectedSwatch: PlaylistStudioSwatch,
    onSelectSwatch: (PlaylistStudioSwatch) -> Unit
) {
    val tokens = LocalOrngTokens.current

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(tokens.palette.surface)
            .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
            .padding(14.dp)
    ) {
        BounzeStudioSectionHeader(
            eyebrow = "Color Grading",
            title = "Studio Accent Swatches",
            trailing = {
                Text(
                    text = "${selectedSwatch.label} \u2022 ${selectedSwatch.hex}",
                    fontFamily = tokens.monoFont,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.palette.ink,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(tokens.palette.surface2)
                        .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            BounzeStudioAccentSwatches.chunked(4).forEach { rowSwatches ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    rowSwatches.forEach { sw ->
                        val active = sw.id == selectedSwatch.id
                        val checkTint = contrastInkFor(sw.primary)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (active) tokens.palette.surface2 else Color.Transparent
                                )
                                .border(
                                    width = if (active) 1.5.dp else 1.dp,
                                    color = if (active) sw.primary else tokens.palette.borderColor.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { onSelectSwatch(sw) }
                                .padding(vertical = 8.dp, horizontal = 4.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(sw.primary, sw.secondary)
                                        )
                                    )
                                    .border(
                                        width = if (active) 2.5.dp else 1.dp,
                                        color = if (active) tokens.palette.ink else Color.White.copy(alpha = 0.45f),
                                        shape = CircleShape
                                    )
                            ) {
                                if (active) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Selected ${sw.label}",
                                        tint = checkTint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = sw.label.substringBefore(" "),
                                fontFamily = tokens.monoFont,
                                fontSize = 9.5.sp,
                                fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (active) tokens.palette.ink else tokens.palette.inkMuted,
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
private fun BounzeCraftIdentitySection(
    title: String,
    onTitleChange: (String) -> Unit,
    description: String,
    onDescriptionChange: (String) -> Unit,
    accentColor: Color,
    onInspireTitle: () -> Unit,
    onApplyLinerTemplate: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val wordCount = remember(description) {
        description.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.size
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(tokens.palette.surface)
            .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
            .padding(14.dp)
    ) {
        BounzeStudioSectionHeader(
            eyebrow = "Editorial Metadata",
            title = "Title & Liner Notes",
            trailing = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(accentColor.copy(alpha = 0.22f))
                        .border(1.dp, accentColor.copy(alpha = 0.7f), RoundedCornerShape(999.dp))
                        .clickable(onClick = onInspireTitle)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "Inspire Title",
                        tint = tokens.palette.ink,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Inspire Title",
                        fontFamily = tokens.monoFont,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.palette.ink,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        )

        // Playlist Title field
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "PLAYLIST TITLE",
                    fontFamily = tokens.monoFont,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.palette.inkMuted
                )
                Text(
                    text = "${title.length} chars",
                    fontFamily = tokens.monoFont,
                    fontSize = 9.5.sp,
                    color = tokens.palette.inkMuted
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(tokens.palette.surface2)
                    .border(
                        width = 1.4.dp,
                        color = if (title.isNotBlank()) accentColor.copy(alpha = 0.85f) else tokens.palette.borderColor.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = null,
                    tint = tokens.palette.inkMuted,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (title.isEmpty()) {
                        Text(
                            text = "e.g. Midnight Velvet Hi-Res, Rooftop Tape...",
                            fontFamily = tokens.bodyFont,
                            fontSize = 14.sp,
                            color = tokens.palette.inkMuted.copy(alpha = 0.7f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                    }
                    BasicTextField(
                        value = title,
                        onValueChange = onTitleChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = tokens.displayFont,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.palette.ink
                        ),
                        cursorBrush = SolidColor(accentColor),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (title.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.Clear,
                        contentDescription = "Clear Title",
                        tint = tokens.palette.inkMuted,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { onTitleChange("") }
                    )
                }
            }
        }

        // Unlimited Description / Liner Notes field
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "DESCRIPTION / LINER NOTES (UNLIMITED)",
                    fontFamily = tokens.monoFont,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.palette.inkMuted
                )
                Text(
                    text = "$wordCount words \u2022 ${description.length} chars",
                    fontFamily = tokens.monoFont,
                    fontSize = 9.5.sp,
                    color = tokens.palette.inkMuted
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 102.dp, max = 210.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(tokens.palette.surface2)
                    .border(
                        width = 1.2.dp,
                        color = if (description.isNotBlank()) accentColor.copy(alpha = 0.65f) else tokens.palette.borderColor.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .padding(12.dp)
            ) {
                if (description.isEmpty()) {
                    Text(
                        text = "Write the story behind this sequence, listening notes, gear recommendations, memories, or track transitions...",
                        fontFamily = tokens.bodyFont,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = tokens.palette.inkMuted.copy(alpha = 0.72f)
                    )
                }
                BasicTextField(
                    value = description,
                    onValueChange = onDescriptionChange,
                    textStyle = TextStyle(
                        fontFamily = tokens.bodyFont,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        color = tokens.palette.ink
                    ),
                    cursorBrush = SolidColor(accentColor),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 78.dp)
                )
            }

            // Quick Liner-Note Templates
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                listOf(
                    "session" to "+ Session Notes",
                    "bpm_arc" to "+ BPM Arc",
                    "audiophile" to "+ Listening Room"
                ).forEach { (key, label) ->
                    Text(
                        text = label,
                        fontFamily = tokens.monoFont,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.palette.ink,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(tokens.palette.bg)
                            .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.6f), RoundedCornerShape(999.dp))
                            .clickable { onApplyLinerTemplate(key) }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                if (description.isNotBlank()) {
                    Text(
                        text = "Clear Notes",
                        fontFamily = tokens.monoFont,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.palette.inkMuted,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(tokens.palette.surface2)
                            .clickable { onDescriptionChange("") }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun BounzeCraftMoodTagsSection(
    selectedMoods: Set<String>,
    accentColor: Color,
    onToggleMood: (String) -> Unit,
    onAutoPickMoodTracks: () -> Unit
) {
    val tokens = LocalOrngTokens.current

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(tokens.palette.surface)
            .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
            .padding(14.dp)
    ) {
        BounzeStudioSectionHeader(
            eyebrow = "Sonic Atmosphere",
            title = "Mood Tags",
            trailing = {
                if (selectedMoods.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(accentColor)
                            .clickable(onClick = onAutoPickMoodTracks)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = contrastInkFor(accentColor),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Auto-Pick 8",
                            fontFamily = tokens.monoFont,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = contrastInkFor(accentColor)
                        )
                    }
                }
            }
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BounzePlaylistMoodSpecs.chunked(2).forEach { rowSpecs ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    rowSpecs.forEach { mood ->
                        val active = mood.id in selectedMoods
                        val chipBg = if (active) mood.tint else tokens.palette.surface2
                        val chipFg = if (active) contrastInkFor(mood.tint) else tokens.palette.ink

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(13.dp))
                                .background(chipBg)
                                .border(
                                    width = if (active) 1.6.dp else 1.dp,
                                    color = if (active) tokens.palette.ink.copy(alpha = 0.28f) else tokens.palette.borderColor.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(13.dp)
                                )
                                .clickable { onToggleMood(mood.id) }
                                .padding(horizontal = 11.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = mood.icon,
                                contentDescription = mood.label,
                                tint = if (active) chipFg else mood.tint,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = mood.label,
                                fontFamily = tokens.displayFont,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Black else FontWeight.SemiBold,
                                color = chipFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                                softWrap = false,
                            )
                            if (active) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = chipFg,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BounzeCraftPublicProfileCard(
    isPublicProfile: Boolean,
    accentColor: Color,
    onToggle: (Boolean) -> Unit
) {
    val tokens = LocalOrngTokens.current

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (isPublicProfile) {
                    blendStudioColors(tokens.palette.surface, accentColor, 0.14f)
                } else {
                    tokens.palette.surface
                }
            )
            .border(
                width = if (isPublicProfile) 1.5.dp else 1.dp,
                color = if (isPublicProfile) accentColor.copy(alpha = 0.85f) else tokens.palette.borderColor.copy(alpha = 0.6f),
                shape = RoundedCornerShape(20.dp)
            )
            .clickable { onToggle(!isPublicProfile) }
            .padding(14.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (isPublicProfile) accentColor else tokens.palette.surface2)
                .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
        ) {
            Icon(
                imageVector = if (isPublicProfile) Icons.Rounded.Public else Icons.Rounded.Lock,
                contentDescription = null,
                tint = if (isPublicProfile) contrastInkFor(accentColor) else tokens.palette.inkMuted,
                modifier = Modifier.size(22.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Show on Public Profile",
                    fontFamily = tokens.displayFont,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    color = tokens.palette.ink
                )
                if (isPublicProfile) {
                    Text(
                        text = "LIVE",
                        fontFamily = tokens.monoFont,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = contrastInkFor(accentColor),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(accentColor)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (isPublicProfile) {
                    "Featured on your BOUNZE! listener profile with its PUBLIC badge and live mosaic cover."
                } else {
                    "Kept private in your personal Library until you choose to showcase it."
                },
                fontFamily = tokens.bodyFont,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                color = tokens.palette.inkMuted
            )
        }

        Switch(
            checked = isPublicProfile,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = contrastInkFor(accentColor),
                checkedTrackColor = accentColor,
                uncheckedThumbColor = tokens.palette.inkMuted,
                uncheckedTrackColor = tokens.palette.surface2,
                uncheckedBorderColor = tokens.palette.borderColor
            )
        )
    }
}

@Composable
private fun BounzeCraftQuickTelemetryCard(
    analytics: PlaylistAnalyticsSnapshot,
    accentColor: Color,
    onManageTracks: () -> Unit
) {
    val tokens = LocalOrngTokens.current

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(tokens.palette.surface)
            .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "SEQUENCE SNAPSHOT",
                fontFamily = tokens.monoFont,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.9.sp,
                color = tokens.palette.inkMuted
            )
            Text(
                text = "Edit Sequence \u2192",
                fontFamily = tokens.monoFont,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.palette.accent,
                modifier = Modifier.clickable(onClick = onManageTracks)
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            BounzeMiniStatPill("TRACKS", "${analytics.trackCount}", accentColor, Modifier.weight(1f))
            BounzeMiniStatPill("RUNTIME", analytics.formattedRuntime, accentColor, Modifier.weight(1f))
            BounzeMiniStatPill("AVG BPM", if (analytics.averageBpm > 0) "${analytics.averageBpm}" else "--", accentColor, Modifier.weight(1f))
        }
    }
}

@Composable
private fun BounzeMiniStatPill(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.palette.surface2)
            .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            fontFamily = tokens.monoFont,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            color = tokens.palette.inkMuted,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            fontFamily = tokens.displayFont,
            fontSize = 14.sp,
            fontWeight = FontWeight.Black,
            color = tokens.palette.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
        )
    }
}


// =================================================================================================
// TAB 2 — TRACKS, BPM TEMPO ARC & LIBRARY PICKER
// =================================================================================================

@Composable
private fun BounzePlaylistTracksReorderTab(
    isWideStudio: Boolean,
    allTracks: List<TrackEntity>,
    selectedTrackIds: List<String>,
    tracksById: Map<String, TrackEntity>,
    analytics: PlaylistAnalyticsSnapshot,
    accentColor: Color,
    activeSortMode: PlaylistSortMode,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    libraryFilter: PlaylistLibraryFilter,
    onLibraryFilterChange: (PlaylistLibraryFilter) -> Unit,
    lastRemovedTrack: TrackEntity?,
    onUndoRemove: () -> Unit,
    onSelectSortMode: (PlaylistSortMode) -> Unit,
    onMoveTrackUp: (Int) -> Unit,
    onMoveTrackDown: (Int) -> Unit,
    onRemoveTrack: (Int) -> Unit,
    onToggleLibraryTrack: (String) -> Unit,
    onAddFilteredBatch: (List<String>) -> Unit,
    onReverseOrder: () -> Unit,
    onClearAllTracks: () -> Unit,
    onJumpToImport: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val selectedIdSet = remember(selectedTrackIds) { selectedTrackIds.toSet() }
    val selectedTracks = remember(selectedTrackIds, tracksById) {
        selectedTrackIds.mapNotNull { tracksById[it] }
    }

    val filteredLibraryTracks = remember(allTracks, searchQuery, libraryFilter, selectedIdSet) {
        val q = searchQuery.trim().lowercase(Locale.US)
        allTracks.filter { track ->
            val matchesFilter = when (libraryFilter) {
                PlaylistLibraryFilter.ALL -> true
                PlaylistLibraryFilter.NOT_ADDED -> track.id !in selectedIdSet
                PlaylistLibraryFilter.LOSSLESS -> isTrackLossless(track)
                PlaylistLibraryFilter.FAVORITES -> track.isFavorite
                PlaylistLibraryFilter.HIGH_ENERGY -> track.bpm >= 120
                PlaylistLibraryFilter.CHILL -> track.bpm in 1..95
            }
            if (!matchesFilter) return@filter false
            if (q.isBlank()) return@filter true
            track.title.lowercase(Locale.US).contains(q) ||
                track.artist.lowercase(Locale.US).contains(q) ||
                track.album.lowercase(Locale.US).contains(q) ||
                track.genre.lowercase(Locale.US).contains(q) ||
                track.codec.lowercase(Locale.US).contains(q) ||
                track.musicalKey.lowercase(Locale.US).contains(q)
        }
    }

    if (isWideStudio) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Left Pane: Summary + BPM Flow + Sort + Selected Tracklist
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier
                    .weight(0.52f)
                    .fillMaxHeight()
            ) {
                item(key = "wide_summary") {
                    BounzeTracksSummaryTelemetryBar(
                        analytics = analytics,
                        accentColor = accentColor
                    )
                }
                if (analytics.bpmSeries.size >= 2) {
                    item(key = "wide_bpm_arc") {
                        BounzePlaylistBpmFlowCanvas(
                            bpmSeries = analytics.bpmSeries,
                            averageBpm = analytics.averageBpm,
                            accentColor = accentColor
                        )
                    }
                }
                item(key = "wide_sort") {
                    BounzeTracksSortControlStrip(
                        activeSortMode = activeSortMode,
                        trackCount = selectedTracks.size,
                        accentColor = accentColor,
                        onSelectSortMode = onSelectSortMode,
                        onReverseOrder = onReverseOrder,
                        onClearAll = onClearAllTracks
                    )
                }
                if (lastRemovedTrack != null) {
                    item(key = "wide_undo") {
                        BounzeRemovedTrackUndoBanner(
                            track = lastRemovedTrack,
                            accentColor = accentColor,
                            onUndo = onUndoRemove
                        )
                    }
                }
                if (selectedTracks.isEmpty()) {
                    item(key = "wide_empty_sel") {
                        BounzeEmptySelectedTracksCard(
                            accentColor = accentColor,
                            onJumpToImport = onJumpToImport
                        )
                    }
                } else {
                    itemsIndexed(
                        items = selectedTracks,
                        key = { idx, t -> "sel_${t.id}_$idx" }
                    ) { index, track ->
                        BounzeSelectedPlaylistTrackRow(
                            index = index,
                            totalCount = selectedTracks.size,
                            track = track,
                            accentColor = accentColor,
                            onMoveUp = { onMoveTrackUp(index) },
                            onMoveDown = { onMoveTrackDown(index) },
                            onRemove = { onRemoveTrack(index) }
                        )
                    }
                }
            }

            // Right Pane: Searchable Add Songs from Library Picker
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier
                    .weight(0.48f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(20.dp))
                    .background(tokens.palette.surface)
                    .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                    .padding(12.dp)
            ) {
                item(key = "wide_lib_hdr") {
                    BounzeLibraryPickerHeaderAndFilters(
                        searchQuery = searchQuery,
                        onSearchQueryChange = onSearchQueryChange,
                        libraryFilter = libraryFilter,
                        onLibraryFilterChange = onLibraryFilterChange,
                        filteredCount = filteredLibraryTracks.size,
                        unaddedFilteredIds = filteredLibraryTracks.filter { it.id !in selectedIdSet }.map { it.id },
                        accentColor = accentColor,
                        onAddAllFiltered = onAddFilteredBatch
                    )
                }
                if (filteredLibraryTracks.isEmpty()) {
                    item(key = "wide_lib_empty") {
                        BounzeEmptyLibraryFilterNotice(
                            hasSearch = searchQuery.isNotBlank() || libraryFilter != PlaylistLibraryFilter.ALL,
                            onResetFilters = {
                                onSearchQueryChange("")
                                onLibraryFilterChange(PlaylistLibraryFilter.ALL)
                            }
                        )
                    }
                } else {
                    items(
                        items = filteredLibraryTracks,
                        key = { t -> "lib_${t.id}" }
                    ) { track ->
                        BounzeLibraryPickerTrackRow(
                            track = track,
                            isAdded = track.id in selectedIdSet,
                            accentColor = accentColor,
                            onToggle = { onToggleLibraryTrack(track.id) }
                        )
                    }
                }
            }
        }
    } else {
        // Compact Phone: Smooth single vertical LazyColumn combining Sequence Editor + Library Picker
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "phone_summary") {
                BounzeTracksSummaryTelemetryBar(
                    analytics = analytics,
                    accentColor = accentColor
                )
            }
            if (analytics.bpmSeries.size >= 2) {
                item(key = "phone_bpm_arc") {
                    BounzePlaylistBpmFlowCanvas(
                        bpmSeries = analytics.bpmSeries,
                        averageBpm = analytics.averageBpm,
                        accentColor = accentColor
                    )
                }
            }
            item(key = "phone_sort") {
                BounzeTracksSortControlStrip(
                    activeSortMode = activeSortMode,
                    trackCount = selectedTracks.size,
                    accentColor = accentColor,
                    onSelectSortMode = onSelectSortMode,
                    onReverseOrder = onReverseOrder,
                    onClearAll = onClearAllTracks
                )
            }
            if (lastRemovedTrack != null) {
                item(key = "phone_undo") {
                    BounzeRemovedTrackUndoBanner(
                        track = lastRemovedTrack,
                        accentColor = accentColor,
                        onUndo = onUndoRemove
                    )
                }
            }
            item(key = "phone_seq_header") {
                BounzeStudioSectionHeader(
                    eyebrow = "Playlist Order",
                    title = "Selected Tracks (${selectedTracks.size})",
                    trailing = {
                        if (selectedTracks.isNotEmpty()) {
                            Text(
                                text = "Use \u2191 \u2193 to reorder",
                                fontFamily = tokens.monoFont,
                                fontSize = 10.sp,
                                color = tokens.palette.inkMuted
                            )
                        }
                    }
                )
            }
            if (selectedTracks.isEmpty()) {
                item(key = "phone_empty_sel") {
                    BounzeEmptySelectedTracksCard(
                        accentColor = accentColor,
                        onJumpToImport = onJumpToImport
                    )
                }
            } else {
                itemsIndexed(
                    items = selectedTracks,
                    key = { idx, t -> "sel_p_${t.id}_$idx" }
                ) { index, track ->
                    BounzeSelectedPlaylistTrackRow(
                        index = index,
                        totalCount = selectedTracks.size,
                        track = track,
                        accentColor = accentColor,
                        onMoveUp = { onMoveTrackUp(index) },
                        onMoveDown = { onMoveTrackDown(index) },
                        onRemove = { onRemoveTrack(index) }
                    )
                }
            }

            item(key = "phone_lib_divider") {
                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(
                    thickness = 1.dp,
                    color = tokens.palette.borderColor.copy(alpha = 0.6f)
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            item(key = "phone_lib_header") {
                BounzeLibraryPickerHeaderAndFilters(
                    searchQuery = searchQuery,
                    onSearchQueryChange = onSearchQueryChange,
                    libraryFilter = libraryFilter,
                    onLibraryFilterChange = onLibraryFilterChange,
                    filteredCount = filteredLibraryTracks.size,
                    unaddedFilteredIds = filteredLibraryTracks.filter { it.id !in selectedIdSet }.map { it.id },
                    accentColor = accentColor,
                    onAddAllFiltered = onAddFilteredBatch
                )
            }

            if (filteredLibraryTracks.isEmpty()) {
                item(key = "phone_lib_empty") {
                    BounzeEmptyLibraryFilterNotice(
                        hasSearch = searchQuery.isNotBlank() || libraryFilter != PlaylistLibraryFilter.ALL,
                        onResetFilters = {
                            onSearchQueryChange("")
                            onLibraryFilterChange(PlaylistLibraryFilter.ALL)
                        }
                    )
                }
            } else {
                items(
                    items = filteredLibraryTracks,
                    key = { t -> "lib_p_${t.id}" }
                ) { track ->
                    BounzeLibraryPickerTrackRow(
                        track = track,
                        isAdded = track.id in selectedIdSet,
                        accentColor = accentColor,
                        onToggle = { onToggleLibraryTrack(track.id) }
                    )
                }
            }

            item(key = "phone_bottom_pad") {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun BounzeTracksSummaryTelemetryBar(
    analytics: PlaylistAnalyticsSnapshot,
    accentColor: Color
) {
    val tokens = LocalOrngTokens.current

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(tokens.palette.surface)
            .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
            .padding(12.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "LIVE PLAYLIST SUMMARY",
                    fontFamily = tokens.monoFont,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.9.sp,
                    color = tokens.palette.ink
                )
            }
            Text(
                text = "${analytics.uniqueArtistCount} artists \u2022 ${analytics.uniqueAlbumCount} albums",
                fontFamily = tokens.monoFont,
                fontSize = 10.sp,
                color = tokens.palette.inkMuted
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            BounzeSummaryMetricCell(
                label = "TRACKS",
                value = "${analytics.trackCount}",
                accentColor = accentColor,
                modifier = Modifier.weight(1f)
            )
            BounzeSummaryMetricCell(
                label = "RUNTIME",
                value = analytics.formattedRuntime,
                accentColor = accentColor,
                modifier = Modifier.weight(1f)
            )
            BounzeSummaryMetricCell(
                label = "LOSSLESS",
                value = "${analytics.losslessCount}",
                accentColor = accentColor,
                modifier = Modifier.weight(1f)
            )
            BounzeSummaryMetricCell(
                label = "AVG BPM",
                value = if (analytics.averageBpm > 0) "${analytics.averageBpm}" else "--",
                accentColor = accentColor,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BounzeSummaryMetricCell(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    Column(
        horizontalAlignment = Alignment.Start,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.palette.surface2)
            .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .padding(horizontal = 9.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            fontFamily = tokens.monoFont,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
            color = tokens.palette.inkMuted,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            fontFamily = tokens.displayFont,
            fontSize = 14.sp,
            fontWeight = FontWeight.Black,
            color = tokens.palette.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
        )
        Spacer(modifier = Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.45f)
                .height(2.5.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(accentColor.copy(alpha = 0.85f))
        )
    }
}

@Composable
private fun BounzePlaylistBpmFlowCanvas(
    bpmSeries: List<Int>,
    averageBpm: Int,
    accentColor: Color
) {
    val tokens = LocalOrngTokens.current
    val gridColor = tokens.palette.inkMuted.copy(alpha = 0.16f)
    val inkColor = tokens.palette.ink

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(tokens.palette.surface)
            .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "TEMPO ENERGY ARC",
                fontFamily = tokens.monoFont,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = tokens.palette.inkMuted
            )
            Text(
                text = "${bpmSeries.minOrNull() ?: 0}\u2013${bpmSeries.maxOrNull() ?: 0} BPM \u2022 AVG $averageBpm",
                fontFamily = tokens.monoFont,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.palette.ink
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            val w = size.width
            val h = size.height
            val minV = (bpmSeries.minOrNull() ?: 70).coerceAtMost(75)
            val maxV = (bpmSeries.maxOrNull() ?: 140).coerceAtLeast(minV + 25)
            val span = (maxV - minV).coerceAtLeast(1).toFloat()

            // Horizontal reference rails
            drawLine(gridColor, Offset(0f, h * 0.2f), Offset(w, h * 0.2f), strokeWidth = 1f)
            drawLine(gridColor, Offset(0f, h * 0.5f), Offset(w, h * 0.5f), strokeWidth = 1f)
            drawLine(gridColor, Offset(0f, h * 0.85f), Offset(w, h * 0.85f), strokeWidth = 1f)

            val padX = 8f
            val usableW = (w - padX * 2f).coerceAtLeast(1f)
            val points = bpmSeries.mapIndexed { i, bpm ->
                val x = if (bpmSeries.size == 1) w * 0.5f else padX + (i.toFloat() / (bpmSeries.size - 1).toFloat()) * usableW
                val norm = ((bpm - minV).toFloat() / span).coerceIn(0f, 1f)
                val y = h * 0.86f - norm * (h * 0.68f)
                Offset(x, y)
            }

            if (points.size >= 2) {
                val linePath = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    for (i in 1 until points.size) {
                        val prev = points[i - 1]
                        val curr = points[i]
                        val midX = (prev.x + curr.x) * 0.5f
                        cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                    }
                }
                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(points.last().x, h)
                    lineTo(points.first().x, h)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(accentColor.copy(alpha = 0.36f), Color.Transparent)
                    )
                )
                drawPath(
                    path = linePath,
                    color = accentColor,
                    style = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            if (points.size <= 24) {
                points.forEach { pt ->
                    drawCircle(color = inkColor, radius = 4.2f, center = pt)
                    drawCircle(color = accentColor, radius = 2.6f, center = pt)
                }
            }
        }
    }
}

@Composable
private fun BounzeTracksSortControlStrip(
    activeSortMode: PlaylistSortMode,
    trackCount: Int,
    accentColor: Color,
    onSelectSortMode: (PlaylistSortMode) -> Unit,
    onReverseOrder: () -> Unit,
    onClearAll: () -> Unit
) {
    val tokens = LocalOrngTokens.current

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Sort,
                    contentDescription = null,
                    tint = tokens.palette.inkMuted,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "SMART QUICK-SORT",
                    fontFamily = tokens.monoFont,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = tokens.palette.inkMuted
                )
            }

            if (trackCount > 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (trackCount > 1) {
                        Text(
                            text = "Reverse",
                            fontFamily = tokens.monoFont,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.palette.ink,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(tokens.palette.surface2)
                                .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                                .clickable(onClick = onReverseOrder)
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "Clear",
                        fontFamily = tokens.monoFont,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFEF4444),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFFEF4444).copy(alpha = 0.12f))
                            .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.4f), RoundedCornerShape(999.dp))
                            .clickable(onClick = onClearAll)
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(PlaylistSortMode.entries, key = { it.id }) { mode ->
                val selected = mode == activeSortMode
                val bg = if (selected) accentColor else tokens.palette.surface
                val fg = if (selected) contrastInkFor(accentColor) else tokens.palette.ink

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(bg)
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) tokens.palette.ink.copy(alpha = 0.25f) else tokens.palette.borderColor.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(999.dp)
                        )
                        .clickable { onSelectSortMode(mode) }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    if (mode == PlaylistSortMode.SHUFFLE) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = null,
                            tint = fg,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        text = mode.label,
                        fontFamily = tokens.monoFont,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = fg
                    )
                }
            }
        }
    }
}

@Composable
private fun BounzeRemovedTrackUndoBanner(
    track: TrackEntity,
    accentColor: Color,
    onUndo: () -> Unit
) {
    val tokens = LocalOrngTokens.current

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.palette.surface2)
            .border(1.dp, accentColor.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        Text(
            text = "Removed \"${track.title}\"",
            fontFamily = tokens.bodyFont,
            fontSize = 12.sp,
            color = tokens.palette.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
            softWrap = false,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(accentColor)
                .clickable(onClick = onUndo)
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Restore,
                contentDescription = "Undo remove",
                tint = contrastInkFor(accentColor),
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = "UNDO",
                fontFamily = tokens.monoFont,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                color = contrastInkFor(accentColor),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun BounzeEmptySelectedTracksCard(
    accentColor: Color,
    onJumpToImport: () -> Unit
) {
    val tokens = LocalOrngTokens.current

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(tokens.palette.surface)
            .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
            .padding(horizontal = 18.dp, vertical = 22.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.22f))
        ) {
            Icon(
                imageVector = Icons.Rounded.PlaylistAdd,
                contentDescription = null,
                tint = tokens.palette.ink,
                modifier = Modifier.size(24.dp)
            )
        }
        Text(
            text = "Your playlist sequence is empty",
            fontFamily = tokens.displayFont,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Black,
            color = tokens.palette.ink,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Tap + Add on songs from your library below, or import a playlist from Spotify, Apple Music, YouTube, SoundCloud, Tidal, or M3U8.",
            fontFamily = tokens.bodyFont,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            color = tokens.palette.inkMuted,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(2.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(accentColor)
                .clickable(onClick = onJumpToImport)
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CloudDownload,
                contentDescription = null,
                tint = contrastInkFor(accentColor),
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = "Open Universal Import",
                fontFamily = tokens.displayFont,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = contrastInkFor(accentColor),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun BounzeSelectedPlaylistTrackRow(
    index: Int,
    totalCount: Int,
    track: TrackEntity,
    accentColor: Color,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val canMoveUp = index > 0
    val canMoveDown = index < totalCount - 1
    val isLossless = remember(track.id) { isTrackLossless(track) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .background(tokens.palette.surface)
            .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.55f), RoundedCornerShape(15.dp))
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        // Track sequence index
        Text(
            text = String.format(Locale.US, "%02d", index + 1),
            fontFamily = tokens.monoFont,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            color = accentColor,
            modifier = Modifier.width(22.dp),
            textAlign = TextAlign.Center
        )

        // Thumbnail
        BounzeTrackMiniArtwork(
            track = track,
            size = 44.dp
        )

        // Metadata
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                fontFamily = tokens.displayFont,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
            Text(
                text = "${track.artist} \u2022 ${formatTrackDuration(track.durationMs)}",
                fontFamily = tokens.bodyFont,
                fontSize = 11.sp,
                color = tokens.palette.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 2.dp)
            ) {
                if (isLossless) {
                    Text(
                        text = if (track.isHiRes) "HI-RES" else track.codec.uppercase(Locale.US),
                        fontFamily = tokens.monoFont,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = contrastInkFor(accentColor),
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(accentColor.copy(alpha = 0.9f))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
                if (track.bpm > 0) {
                    Text(
                        text = "${track.bpm} BPM",
                        fontFamily = tokens.monoFont,
                        fontSize = 9.sp,
                        color = tokens.palette.inkMuted
                    )
                }
            }
        }

        // Tactile Reorder Up / Down + Remove buttons
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BounzeTactileMiniActionButton(
                icon = Icons.Rounded.ArrowUpward,
                contentDescription = "Move Up",
                enabled = canMoveUp,
                tint = tokens.palette.ink,
                background = tokens.palette.surface2,
                onClick = onMoveUp
            )
            BounzeTactileMiniActionButton(
                icon = Icons.Rounded.ArrowDownward,
                contentDescription = "Move Down",
                enabled = canMoveDown,
                tint = tokens.palette.ink,
                background = tokens.palette.surface2,
                onClick = onMoveDown
            )
            BounzeTactileMiniActionButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Remove Track",
                enabled = true,
                tint = Color(0xFFEF4444),
                background = Color(0xFFEF4444).copy(alpha = 0.12f),
                onClick = onRemove
            )
        }
    }
}

@Composable
private fun BounzeTactileMiniActionButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    tint: Color,
    background: Color,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(31.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (enabled) background else tokens.palette.bg.copy(alpha = 0.45f))
            .border(
                width = 1.dp,
                color = if (enabled) tokens.palette.borderColor.copy(alpha = 0.5f) else tokens.palette.borderColor.copy(alpha = 0.22f),
                shape = RoundedCornerShape(9.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else tokens.palette.inkMuted.copy(alpha = 0.35f),
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun BounzeTrackMiniArtwork(
    track: TrackEntity,
    size: Dp
) {
    val context = LocalContext.current
    val tokens = LocalOrngTokens.current
    val seedColor = remember(track.artSeedColorHex) {
        parseStudioHexColor(track.artSeedColorHex, Color(0xFF8C72CB))
    }
    val shape = RoundedCornerShape(10.dp)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(seedColor, darkenColor(seedColor, 0.55f))
                )
            )
            .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.45f), shape)
    ) {
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = contrastInkFor(seedColor).copy(alpha = 0.72f),
            modifier = Modifier.size(size * 0.44f)
        )
        if (!track.artUri.isNullOrBlank()) {
            AsyncImage(
                model = remember(track.artUri) {
                    ImageRequest.Builder(context)
                        .data(track.artUri)
                        .crossfade(true)
                        .build()
                },
                contentDescription = track.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun BounzeLibraryPickerHeaderAndFilters(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    libraryFilter: PlaylistLibraryFilter,
    onLibraryFilterChange: (PlaylistLibraryFilter) -> Unit,
    filteredCount: Int,
    unaddedFilteredIds: List<String>,
    accentColor: Color,
    onAddAllFiltered: (List<String>) -> Unit
) {
    val tokens = LocalOrngTokens.current

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        BounzeStudioSectionHeader(
            eyebrow = "Local Library",
            title = "Add Songs from Library ($filteredCount)",
            trailing = {
                if (unaddedFilteredIds.isNotEmpty()) {
                    val batchCount = min(unaddedFilteredIds.size, 25)
                    Text(
                        text = "+ Add $batchCount",
                        fontFamily = tokens.monoFont,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = contrastInkFor(accentColor),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(accentColor)
                            .clickable { onAddAllFiltered(unaddedFilteredIds.take(25)) }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        )

        // Search Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(tokens.palette.surface2)
                .border(1.2.dp, tokens.palette.borderColor.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Search library",
                tint = tokens.palette.inkMuted,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = "Search title, artist, album, genre, codec...",
                        fontFamily = tokens.bodyFont,
                        fontSize = 13.sp,
                        color = tokens.palette.inkMuted.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = tokens.bodyFont,
                        fontSize = 13.5.sp,
                        color = tokens.palette.ink
                    ),
                    cursorBrush = SolidColor(accentColor),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (searchQuery.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Rounded.Clear,
                    contentDescription = "Clear search",
                    tint = tokens.palette.inkMuted,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable { onSearchQueryChange("") }
                )
            }
        }

        // Filter Chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(PlaylistLibraryFilter.entries, key = { it.id }) { filter ->
                val active = filter == libraryFilter
                Text(
                    text = filter.label,
                    fontFamily = tokens.monoFont,
                    fontSize = 10.5.sp,
                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                    color = if (active) contrastInkFor(accentColor) else tokens.palette.inkMuted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (active) accentColor else tokens.palette.surface2)
                        .border(
                            width = 1.dp,
                            color = if (active) tokens.palette.ink.copy(alpha = 0.25f) else tokens.palette.borderColor.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(999.dp)
                        )
                        .clickable { onLibraryFilterChange(filter) }
                        .padding(horizontal = 11.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun BounzeLibraryPickerTrackRow(
    track: TrackEntity,
    isAdded: Boolean,
    accentColor: Color,
    onToggle: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val pillBg by animateColorAsState(
        targetValue = if (isAdded) accentColor else tokens.palette.surface2,
        animationSpec = tween(180),
        label = "lib_pill_bg"
    )
    val pillFg = if (isAdded) contrastInkFor(accentColor) else tokens.palette.ink

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (isAdded) accentColor.copy(alpha = if (tokens.palette.isDark) 0.12f else 0.16f)
                else tokens.palette.surface
            )
            .border(
                width = 1.dp,
                color = if (isAdded) accentColor.copy(alpha = 0.65f) else tokens.palette.borderColor.copy(alpha = 0.5f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onToggle)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        BounzeTrackMiniArtwork(track = track, size = 42.dp)

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = track.title,
                    fontFamily = tokens.displayFont,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                    softWrap = false,
                )
                if (track.isFavorite) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = "Favorite",
                        tint = Color(0xFFFF6B8B),
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
            Text(
                text = buildString {
                    append(track.artist)
                    if (track.album.isNotBlank()) append(" \u2022 ${track.album}")
                },
                fontFamily = tokens.bodyFont,
                fontSize = 11.sp,
                color = tokens.palette.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
            Text(
                text = "${track.codec.uppercase(Locale.US)} \u2022 ${formatTrackDuration(track.durationMs)}" +
                    if (track.bpm > 0) " \u2022 ${track.bpm} BPM" else "",
                fontFamily = tokens.monoFont,
                fontSize = 9.5.sp,
                color = tokens.palette.inkMuted.copy(alpha = 0.85f),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // 1-tap + Add / ✓ Added pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(pillBg)
                .border(
                    width = 1.dp,
                    color = if (isAdded) accentColor else tokens.palette.borderColor.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(999.dp)
                )
                .padding(horizontal = 11.dp, vertical = 7.dp)
        ) {
            Icon(
                imageVector = if (isAdded) Icons.Rounded.Check else Icons.Rounded.Add,
                contentDescription = if (isAdded) "Added" else "Add",
                tint = pillFg,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = if (isAdded) "Added" else "Add",
                fontFamily = tokens.monoFont,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = pillFg
            )
        }
    }
}

@Composable
private fun BounzeEmptyLibraryFilterNotice(
    hasSearch: Boolean,
    onResetFilters: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(tokens.palette.surface2)
            .padding(20.dp)
    ) {
        Text(
            text = if (hasSearch) "No tracks match your filter" else "No tracks in your local library yet",
            fontFamily = tokens.displayFont,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            color = tokens.palette.ink,
            textAlign = TextAlign.Center
        )
        if (hasSearch) {
            Text(
                text = "Reset Search & Filter",
                fontFamily = tokens.monoFont,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.palette.accent,
                modifier = Modifier.clickable(onClick = onResetFilters)
            )
        }
    }
}


// =================================================================================================
// TAB 3 — UNIVERSAL MULTI-PLATFORM PLAYLIST IMPORTER (URL, TEXT / M3U8 & SMART LOCAL MATCHER)
// =================================================================================================

@Composable
private fun BounzePlaylistUniversalImportTab(
    isWideStudio: Boolean,
    allTracks: List<TrackEntity>,
    accentColor: Color,
    subMode: PlaylistImportSubMode,
    onSelectSubMode: (PlaylistImportSubMode) -> Unit,
    urlInput: String,
    onUrlInputChange: (String) -> Unit,
    textTitleInput: String,
    onTextTitleChange: (String) -> Unit,
    textBodyInput: String,
    onTextBodyChange: (String) -> Unit,
    isImporting: Boolean,
    statusBanner: String?,
    errorBanner: String?,
    matchSummary: UniversalImportMatchSummary?,
    includedIndices: Set<Int>,
    adoptImportedTitle: Boolean,
    onToggleAdoptTitle: (Boolean) -> Unit,
    replaceExisting: Boolean,
    onToggleReplaceExisting: (Boolean) -> Unit,
    savedExternalPlaylists: List<ConnectedServicePlaylist>,
    onFetchFromUrl: () -> Unit,
    onParseFromText: () -> Unit,
    onLoadSavedPlaylist: (ConnectedServicePlaylist) -> Unit,
    onDeleteSavedPlaylist: (ConnectedServicePlaylist) -> Unit,
    onToggleCandidateIncluded: (Int) -> Unit,
    onSelectAllMatchedCandidates: () -> Unit,
    onManualLinkCandidate: (Int, TrackEntity) -> Unit,
    onCommitImportIntoPlaylist: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    var manualLinkTargetIndex by remember { mutableStateOf<Int?>(null) }
    var manualLinkQuery by remember { mutableStateOf("") }

    if (isWideStudio) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Left Pane: Input & Saved Sources
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .weight(0.48f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 24.dp)
            ) {
                BounzeImportSubModeBar(
                    subMode = subMode,
                    savedCount = savedExternalPlaylists.size,
                    accentColor = accentColor,
                    onSelectSubMode = onSelectSubMode
                )
                BounzeImportStatusAndErrorBanners(
                    isImporting = isImporting,
                    statusBanner = statusBanner,
                    errorBanner = errorBanner,
                    accentColor = accentColor
                )
                when (subMode) {
                    PlaylistImportSubMode.URL_IMPORT -> {
                        BounzeImportUrlInputPanel(
                            urlInput = urlInput,
                            onUrlInputChange = onUrlInputChange,
                            isImporting = isImporting,
                            accentColor = accentColor,
                            onFetchFromUrl = onFetchFromUrl,
                            onShowToast = onShowToast
                        )
                    }
                    PlaylistImportSubMode.TEXT_M3U -> {
                        BounzeImportTextM3uInputPanel(
                            allTracks = allTracks,
                            titleInput = textTitleInput,
                            onTitleChange = onTextTitleChange,
                            bodyInput = textBodyInput,
                            onBodyChange = onTextBodyChange,
                            accentColor = accentColor,
                            onParseFromText = onParseFromText,
                            onShowToast = onShowToast
                        )
                    }
                    PlaylistImportSubMode.SAVED_IMPORTS -> {
                        BounzeSavedExternalImportsPanel(
                            savedPlaylists = savedExternalPlaylists,
                            accentColor = accentColor,
                            onLoad = onLoadSavedPlaylist,
                            onDelete = onDeleteSavedPlaylist
                        )
                    }
                }
            }

            // Right Pane: Live Match Workbench & Preview
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier
                    .weight(0.52f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(20.dp))
                    .background(tokens.palette.surface)
                    .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                    .padding(14.dp)
            ) {
                if (matchSummary == null) {
                    item(key = "wide_imp_placeholder") {
                        BounzeImportWorkbenchPlaceholder(
                            localTrackCount = allTracks.size,
                            accentColor = accentColor
                        )
                    }
                } else {
                    item(key = "wide_imp_summary") {
                        BounzeImportMatchSummaryCard(
                            summary = matchSummary,
                            selectedImportCount = includedIndices.size,
                            adoptImportedTitle = adoptImportedTitle,
                            onToggleAdoptTitle = onToggleAdoptTitle,
                            replaceExisting = replaceExisting,
                            onToggleReplaceExisting = onToggleReplaceExisting,
                            accentColor = accentColor,
                            onSelectAllMatched = onSelectAllMatchedCandidates,
                            onCommitImport = onCommitImportIntoPlaylist
                        )
                    }
                    items(
                        items = matchSummary.candidates,
                        key = { c -> "cand_w_${c.index}_${c.externalItem.videoId}" }
                    ) { candidate ->
                        BounzeImportCandidateRow(
                            candidate = candidate,
                            isIncluded = candidate.index in includedIndices,
                            isManualPickerOpen = manualLinkTargetIndex == candidate.index,
                            manualQuery = if (manualLinkTargetIndex == candidate.index) manualLinkQuery else "",
                            onManualQueryChange = { manualLinkQuery = it },
                            allTracks = allTracks,
                            accentColor = accentColor,
                            onToggleIncluded = { onToggleCandidateIncluded(candidate.index) },
                            onToggleManualPicker = {
                                if (manualLinkTargetIndex == candidate.index) {
                                    manualLinkTargetIndex = null
                                } else {
                                    manualLinkTargetIndex = candidate.index
                                    manualLinkQuery = candidate.externalItem.title.take(18)
                                }
                            },
                            onSelectManualTrack = { chosen ->
                                onManualLinkCandidate(candidate.index, chosen)
                                manualLinkTargetIndex = null
                            }
                        )
                    }
                }
            }
        }
    } else {
        // Phone vertical layout
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "phone_imp_sub") {
                BounzeImportSubModeBar(
                    subMode = subMode,
                    savedCount = savedExternalPlaylists.size,
                    accentColor = accentColor,
                    onSelectSubMode = onSelectSubMode
                )
            }
            if (isImporting || statusBanner != null || errorBanner != null) {
                item(key = "phone_imp_banners") {
                    BounzeImportStatusAndErrorBanners(
                        isImporting = isImporting,
                        statusBanner = statusBanner,
                        errorBanner = errorBanner,
                        accentColor = accentColor
                    )
                }
            }
            item(key = "phone_imp_input") {
                when (subMode) {
                    PlaylistImportSubMode.URL_IMPORT -> {
                        BounzeImportUrlInputPanel(
                            urlInput = urlInput,
                            onUrlInputChange = onUrlInputChange,
                            isImporting = isImporting,
                            accentColor = accentColor,
                            onFetchFromUrl = onFetchFromUrl,
                            onShowToast = onShowToast
                        )
                    }
                    PlaylistImportSubMode.TEXT_M3U -> {
                        BounzeImportTextM3uInputPanel(
                            allTracks = allTracks,
                            titleInput = textTitleInput,
                            onTitleChange = onTextTitleChange,
                            bodyInput = textBodyInput,
                            onBodyChange = onTextBodyChange,
                            accentColor = accentColor,
                            onParseFromText = onParseFromText,
                            onShowToast = onShowToast
                        )
                    }
                    PlaylistImportSubMode.SAVED_IMPORTS -> {
                        BounzeSavedExternalImportsPanel(
                            savedPlaylists = savedExternalPlaylists,
                            accentColor = accentColor,
                            onLoad = onLoadSavedPlaylist,
                            onDelete = onDeleteSavedPlaylist
                        )
                    }
                }
            }

            if (matchSummary == null) {
                item(key = "phone_imp_placeholder") {
                    BounzeImportWorkbenchPlaceholder(
                        localTrackCount = allTracks.size,
                        accentColor = accentColor
                    )
                }
            } else {
                item(key = "phone_imp_summary") {
                    BounzeImportMatchSummaryCard(
                        summary = matchSummary,
                        selectedImportCount = includedIndices.size,
                        adoptImportedTitle = adoptImportedTitle,
                        onToggleAdoptTitle = onToggleAdoptTitle,
                        replaceExisting = replaceExisting,
                        onToggleReplaceExisting = onToggleReplaceExisting,
                        accentColor = accentColor,
                        onSelectAllMatched = onSelectAllMatchedCandidates,
                        onCommitImport = onCommitImportIntoPlaylist
                    )
                }
                items(
                    items = matchSummary.candidates,
                    key = { c -> "cand_p_${c.index}_${c.externalItem.videoId}" }
                ) { candidate ->
                    BounzeImportCandidateRow(
                        candidate = candidate,
                        isIncluded = candidate.index in includedIndices,
                        isManualPickerOpen = manualLinkTargetIndex == candidate.index,
                        manualQuery = if (manualLinkTargetIndex == candidate.index) manualLinkQuery else "",
                        onManualQueryChange = { manualLinkQuery = it },
                        allTracks = allTracks,
                        accentColor = accentColor,
                        onToggleIncluded = { onToggleCandidateIncluded(candidate.index) },
                        onToggleManualPicker = {
                            if (manualLinkTargetIndex == candidate.index) {
                                manualLinkTargetIndex = null
                            } else {
                                manualLinkTargetIndex = candidate.index
                                manualLinkQuery = candidate.externalItem.title.take(18)
                            }
                        },
                        onSelectManualTrack = { chosen ->
                            onManualLinkCandidate(candidate.index, chosen)
                            manualLinkTargetIndex = null
                        }
                    )
                }
            }

            item(key = "phone_imp_end_spacer") {
                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun BounzeImportSubModeBar(
    subMode: PlaylistImportSubMode,
    savedCount: Int,
    accentColor: Color,
    onSelectSubMode: (PlaylistImportSubMode) -> Unit
) {
    val tokens = LocalOrngTokens.current

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        PlaylistImportSubMode.entries.forEach { mode ->
            val selected = mode == subMode
            val bg = if (selected) accentColor else tokens.palette.surface
            val fg = if (selected) contrastInkFor(accentColor) else tokens.palette.inkMuted
            val labelText = if (mode == PlaylistImportSubMode.SAVED_IMPORTS && savedCount > 0) {
                "${mode.label} ($savedCount)"
            } else mode.label

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(13.dp))
                    .background(bg)
                    .border(
                        width = if (selected) 1.4.dp else 1.dp,
                        color = if (selected) tokens.palette.ink.copy(alpha = 0.25f) else tokens.palette.borderColor.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(13.dp)
                    )
                    .clickable { onSelectSubMode(mode) }
                    .padding(horizontal = 8.dp, vertical = 9.dp)
            ) {
                Icon(
                    imageVector = mode.icon,
                    contentDescription = mode.label,
                    tint = fg,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = labelText,
                    fontFamily = tokens.monoFont,
                    fontSize = 10.sp,
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun BounzeImportStatusAndErrorBanners(
    isImporting: Boolean,
    statusBanner: String?,
    errorBanner: String?,
    accentColor: Color
) {
    val tokens = LocalOrngTokens.current

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (isImporting) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(accentColor.copy(alpha = 0.16f))
                    .border(1.dp, accentColor.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                CircularProgressIndicator(
                    color = accentColor,
                    strokeWidth = 2.4.dp,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = statusBanner ?: "Fetching external playlist & matching your local library...",
                    fontFamily = tokens.bodyFont,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.palette.ink
                )
            }
        } else if (statusBanner != null && errorBanner == null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF10B981).copy(alpha = 0.14f))
                    .border(1.dp, Color(0xFF10B981).copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF10B981),
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = statusBanner,
                    fontFamily = tokens.bodyFont,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.palette.ink
                )
            }
        }

        if (errorBanner != null) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFEF4444).copy(alpha = 0.14f))
                    .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    tint = Color(0xFFEF4444),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = errorBanner,
                    fontFamily = tokens.bodyFont,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = tokens.palette.ink
                )
            }
        }
    }
}

@Composable
private fun BounzeImportUrlInputPanel(
    urlInput: String,
    onUrlInputChange: (String) -> Unit,
    isImporting: Boolean,
    accentColor: Color,
    onFetchFromUrl: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val clipboard = LocalClipboardManager.current
    val detectedPlatform = remember(urlInput) { detectExternalPlatformFromUrl(urlInput) }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(tokens.palette.surface)
            .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
            .padding(14.dp)
    ) {
        BounzeStudioSectionHeader(
            eyebrow = "Universal Link Engine",
            title = "Import Playlist by URL",
            trailing = {
                if (detectedPlatform != null) {
                    Text(
                        text = "${detectedPlatform.shortName.uppercase(Locale.US)} DETECTED",
                        fontFamily = tokens.monoFont,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        color = contrastInkFor(detectedPlatform.accent),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(detectedPlatform.accent)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        )

        // Supported platforms horizontal strip with live highlight
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(BounzeImportPlatforms, key = { it.source.id }) { plat ->
                val isDetected = detectedPlatform?.source == plat.source
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (isDetected) plat.accent else tokens.palette.surface2
                        )
                        .border(
                            width = if (isDetected) 1.5.dp else 1.dp,
                            color = if (isDetected) tokens.palette.ink.copy(alpha = 0.3f) else tokens.palette.borderColor.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(999.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isDetected) contrastInkFor(plat.accent) else plat.accent)
                    )
                    Text(
                        text = plat.shortName,
                        fontFamily = tokens.monoFont,
                        fontSize = 10.sp,
                        fontWeight = if (isDetected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = if (isDetected) contrastInkFor(plat.accent) else tokens.palette.ink
                    )
                }
            }
        }

        // URL Input Field
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(tokens.palette.surface2)
                    .border(
                        width = 1.4.dp,
                        color = detectedPlatform?.accent ?: if (urlInput.isNotBlank()) accentColor else tokens.palette.borderColor.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Link,
                    contentDescription = null,
                    tint = detectedPlatform?.accent ?: tokens.palette.inkMuted,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (urlInput.isEmpty()) {
                        Text(
                            text = "Paste Spotify, Apple Music, YouTube, SoundCloud, or Tidal link...",
                            fontFamily = tokens.bodyFont,
                            fontSize = 13.sp,
                            color = tokens.palette.inkMuted.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                    }
                    BasicTextField(
                        value = urlInput,
                        onValueChange = onUrlInputChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = tokens.monoFont,
                            fontSize = 12.5.sp,
                            color = tokens.palette.ink
                        ),
                        cursorBrush = SolidColor(accentColor),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (urlInput.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.Clear,
                        contentDescription = "Clear URL",
                        tint = tokens.palette.inkMuted,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { onUrlInputChange("") }
                    )
                }
            }

            // Utility action row: Paste + Fetch
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.palette.surface2)
                        .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                        .clickable {
                            val clipText = clipboard.getText()?.text?.trim().orEmpty()
                            if (clipText.isNotBlank()) {
                                onUrlInputChange(clipText)
                                onShowToast("Pasted link from clipboard")
                            } else {
                                onShowToast("Clipboard is empty")
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 11.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentPaste,
                        contentDescription = "Paste Clipboard",
                        tint = tokens.palette.ink,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Paste",
                        fontFamily = tokens.monoFont,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.palette.ink
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isImporting) tokens.palette.surface2 else accentColor)
                        .clickable(enabled = !isImporting, onClick = onFetchFromUrl)
                        .padding(horizontal = 14.dp, vertical = 11.dp)
                ) {
                    if (isImporting) {
                        CircularProgressIndicator(
                            color = accentColor,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(15.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.CloudDownload,
                            contentDescription = null,
                            tint = contrastInkFor(accentColor),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isImporting) "Fetching..." else "Fetch & Match Playlist",
                        fontFamily = tokens.displayFont,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Black,
                        color = if (isImporting) tokens.palette.inkMuted else contrastInkFor(accentColor)
                    )
                }
            }
        }

        // Clean technical note
        Text(
            text = "Works with public Spotify, Apple Music, YouTube, YouTube Music, SoundCloud, Tidal, Deezer & Qobuz playlists. Parsed tracks are automatically fuzzy-matched to your local BOUNZE! library.",
            fontFamily = tokens.bodyFont,
            fontSize = 11.sp,
            lineHeight = 16.sp,
            color = tokens.palette.inkMuted
        )
    }
}

@Composable
private fun BounzeImportTextM3uInputPanel(
    allTracks: List<TrackEntity>,
    titleInput: String,
    onTitleChange: (String) -> Unit,
    bodyInput: String,
    onBodyChange: (String) -> Unit,
    accentColor: Color,
    onParseFromText: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val clipboard = LocalClipboardManager.current
    val lineCount = remember(bodyInput) {
        bodyInput.lines().count { l ->
            val t = l.trim()
            t.isNotBlank() && !t.startsWith("#EXTM3U", true) && !t.startsWith("http://") && !t.startsWith("https://")
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(tokens.palette.surface)
            .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
            .padding(14.dp)
    ) {
        BounzeStudioSectionHeader(
            eyebrow = "Unlimited Tracklist Parser",
            title = "Text List or M3U8 Import",
            trailing = {
                Text(
                    text = "$lineCount lines",
                    fontFamily = tokens.monoFont,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.palette.inkMuted
                )
            }
        )

        // Optional playlist name
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.palette.surface2)
                .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = null,
                tint = tokens.palette.inkMuted,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (titleInput.isEmpty()) {
                    Text(
                        text = "Optional imported playlist name...",
                        fontFamily = tokens.bodyFont,
                        fontSize = 13.sp,
                        color = tokens.palette.inkMuted.copy(alpha = 0.72f)
                    )
                }
                BasicTextField(
                    value = titleInput,
                    onValueChange = onTitleChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = tokens.displayFont,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.palette.ink
                    ),
                    cursorBrush = SolidColor(accentColor),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Unlimited multi-line M3U8 / Artist - Title input
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 148.dp, max = 260.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(tokens.palette.surface2)
                .border(1.2.dp, tokens.palette.borderColor.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                .padding(12.dp)
        ) {
            if (bodyInput.isEmpty()) {
                Text(
                    text = "Paste unlimited lines or .m3u8 text:\n\nDaft Punk - Digital Love\nFrank Ocean - Nights\n#EXTM3U\n#EXTINF:232,Nujabes - Feather",
                    fontFamily = tokens.monoFont,
                    fontSize = 11.5.sp,
                    lineHeight = 17.sp,
                    color = tokens.palette.inkMuted.copy(alpha = 0.68f)
                )
            }
            BasicTextField(
                value = bodyInput,
                onValueChange = onBodyChange,
                textStyle = TextStyle(
                    fontFamily = tokens.monoFont,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = tokens.palette.ink
                ),
                cursorBrush = SolidColor(accentColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 124.dp)
            )
        }

        // Quick helper pills
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            Text(
                text = "Paste Clipboard",
                fontFamily = tokens.monoFont,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.palette.ink,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(tokens.palette.surface2)
                    .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.6f), RoundedCornerShape(999.dp))
                    .clickable {
                        val clip = clipboard.getText()?.text.orEmpty()
                        if (clip.isNotBlank()) {
                            onBodyChange(clip)
                            onShowToast("Pasted tracklist text")
                        } else {
                            onShowToast("Clipboard is empty")
                        }
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
            Text(
                text = "Load Sample M3U8",
                fontFamily = tokens.monoFont,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.palette.ink,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(tokens.palette.surface2)
                    .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.6f), RoundedCornerShape(999.dp))
                    .clickable {
                        onBodyChange(buildSampleM3u8Text(allTracks))
                        if (titleInput.isBlank()) onTitleChange("Studio M3U8 Test")
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
            if (bodyInput.isNotBlank()) {
                Text(
                    text = "Clear",
                    fontFamily = tokens.monoFont,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFEF4444),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFFEF4444).copy(alpha = 0.12f))
                        .clickable { onBodyChange("") }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Primary Parse CTA
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(13.dp))
                .background(accentColor)
                .clickable(onClick = onParseFromText)
                .padding(vertical = 12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = contrastInkFor(accentColor),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Parse Tracklist & Match Local Library",
                fontFamily = tokens.displayFont,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Black,
                color = contrastInkFor(accentColor)
            )
        }
    }
}

@Composable
private fun BounzeSavedExternalImportsPanel(
    savedPlaylists: List<ConnectedServicePlaylist>,
    accentColor: Color,
    onLoad: (ConnectedServicePlaylist) -> Unit,
    onDelete: (ConnectedServicePlaylist) -> Unit
) {
    val tokens = LocalOrngTokens.current

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(tokens.palette.surface)
            .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
            .padding(14.dp)
    ) {
        BounzeStudioSectionHeader(
            eyebrow = "Import History Vault",
            title = "Previously Imported (${savedPlaylists.size})"
        )

        if (savedPlaylists.isEmpty()) {
            Text(
                text = "Any playlist you fetch via URL or parse via Text / M3U8 is saved here for instant 1-tap re-matching.",
                fontFamily = tokens.bodyFont,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = tokens.palette.inkMuted
            )
        } else {
            savedPlaylists.forEach { pl ->
                val svcAccent = Color(pl.service.accentHex)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.palette.surface2)
                        .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        .clickable { onLoad(pl) }
                        .padding(10.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(svcAccent.copy(alpha = 0.22f))
                            .border(1.dp, svcAccent.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LibraryMusic,
                            contentDescription = null,
                            tint = svcAccent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = pl.title,
                            fontFamily = tokens.displayFont,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                        Text(
                            text = "${pl.service.displayName} \u2022 ${max(pl.trackCount, pl.tracks.size)} songs",
                            fontFamily = tokens.monoFont,
                            fontSize = 10.sp,
                            color = tokens.palette.inkMuted
                        )
                    }
                    Text(
                        text = "Load",
                        fontFamily = tokens.monoFont,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = contrastInkFor(accentColor),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(accentColor)
                            .clickable { onLoad(pl) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete saved import",
                        tint = tokens.palette.inkMuted,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable { onDelete(pl) }
                    )
                }
            }
        }
    }
}

@Composable
private fun BounzeImportWorkbenchPlaceholder(
    localTrackCount: Int,
    accentColor: Color
) {
    val tokens = LocalOrngTokens.current

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(tokens.palette.surface2)
            .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
            .padding(horizontal = 18.dp, vertical = 26.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(50.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.22f))
        ) {
            Icon(
                imageVector = Icons.Rounded.Sync,
                contentDescription = null,
                tint = tokens.palette.ink,
                modifier = Modifier.size(26.dp)
            )
        }
        Text(
            text = "Live Smart Matcher Ready",
            fontFamily = tokens.displayFont,
            fontSize = 15.sp,
            fontWeight = FontWeight.Black,
            color = tokens.palette.ink,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = "Fetch any public streaming playlist URL or parse an M3U8 / \"Artist - Title\" list. BOUNZE! will automatically match songs against your $localTrackCount local tracks so you can import them in 1 tap.",
            fontFamily = tokens.bodyFont,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            color = tokens.palette.inkMuted,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun BounzeImportMatchSummaryCard(
    summary: UniversalImportMatchSummary,
    selectedImportCount: Int,
    adoptImportedTitle: Boolean,
    onToggleAdoptTitle: (Boolean) -> Unit,
    replaceExisting: Boolean,
    onToggleReplaceExisting: (Boolean) -> Unit,
    accentColor: Color,
    onSelectAllMatched: () -> Unit,
    onCommitImport: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val svcColor = Color(summary.playlist.service.accentHex)
    val animatedRatio by animateFloatAsState(
        targetValue = summary.matchRatio,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "match_ratio"
    )
    val trackBg = tokens.palette.bg

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(tokens.palette.surface2)
            .border(1.4.dp, accentColor.copy(alpha = 0.72f), RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        // Imported playlist header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (summary.playlist.artworkUrl.isNotBlank()) {
                BounzeMosaicArtCell(
                    artUrl = summary.playlist.artworkUrl,
                    fallbackAccent = svcColor,
                    fallbackLabel = extractPlaylistMonogram(summary.playlist.title),
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, svcColor.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(svcColor.copy(alpha = 0.24f))
                        .border(1.dp, svcColor.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QueueMusic,
                        contentDescription = null,
                        tint = svcColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = summary.playlist.service.displayName.uppercase(Locale.US),
                    fontFamily = tokens.monoFont,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = svcColor
                )
                Text(
                    text = summary.playlist.title,
                    fontFamily = tokens.displayFont,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    color = tokens.palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
                Text(
                    text = "Matched ${summary.totalMatched} of ${summary.candidates.size} tracks locally",
                    fontFamily = tokens.bodyFont,
                    fontSize = 11.5.sp,
                    color = tokens.palette.inkMuted
                )
            }
        }

        // Visual Match Gauge Canvas
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp))
            ) {
                drawRoundRect(
                    color = trackBg,
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                )
                val fillW = (size.width * animatedRatio).coerceAtLeast(if (animatedRatio > 0f) 10f else 0f)
                if (fillW > 0f) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(accentColor, Color(0xFF10B981))
                        ),
                        size = Size(fillW, size.height),
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Exact: ${summary.exactCount} \u2022 High: ${summary.highCount} \u2022 Close: ${summary.closeCount}",
                    fontFamily = tokens.monoFont,
                    fontSize = 9.5.sp,
                    color = tokens.palette.inkMuted
                )
                Text(
                    text = "${(summary.matchRatio * 100f).roundToInt()}% MATCH",
                    fontFamily = tokens.monoFont,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = tokens.palette.ink
                )
            }
        }

        // Option toggles row
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            BounzeImportOptionToggleChip(
                label = "Use Imported Title",
                checked = adoptImportedTitle,
                accentColor = accentColor,
                onClick = { onToggleAdoptTitle(!adoptImportedTitle) }
            )
            BounzeImportOptionToggleChip(
                label = if (replaceExisting) "Replace Current" else "Append to Playlist",
                checked = replaceExisting,
                accentColor = accentColor,
                onClick = { onToggleReplaceExisting(!replaceExisting) }
            )
            BounzeImportOptionToggleChip(
                label = if (selectedImportCount == summary.totalMatched && summary.totalMatched > 0) "Deselect All" else "Select All Matched",
                checked = selectedImportCount > 0,
                accentColor = accentColor,
                onClick = onSelectAllMatched
            )
        }

        // Primary 1-tap Import into Playlist button
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(13.dp))
                .background(if (selectedImportCount > 0) accentColor else tokens.palette.bg)
                .border(
                    width = 1.dp,
                    color = if (selectedImportCount > 0) accentColor else tokens.palette.borderColor.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(13.dp)
                )
                .clickable(enabled = selectedImportCount > 0, onClick = onCommitImport)
                .padding(vertical = 12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.PlaylistAdd,
                contentDescription = null,
                tint = if (selectedImportCount > 0) contrastInkFor(accentColor) else tokens.palette.inkMuted,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (selectedImportCount > 0) {
                    "Import $selectedImportCount ${if (selectedImportCount == 1) "Song" else "Songs"} into Playlist"
                } else {
                    "Link or Select Matched Songs Below"
                },
                fontFamily = tokens.displayFont,
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
                color = if (selectedImportCount > 0) contrastInkFor(accentColor) else tokens.palette.inkMuted
            )
        }
    }
}

@Composable
private fun BounzeImportOptionToggleChip(
    label: String,
    checked: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (checked) accentColor.copy(alpha = 0.24f) else tokens.palette.surface)
            .border(
                width = 1.dp,
                color = if (checked) accentColor else tokens.palette.borderColor.copy(alpha = 0.55f),
                shape = RoundedCornerShape(999.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Icon(
            imageVector = if (checked) Icons.Rounded.CheckCircle else Icons.Rounded.Add,
            contentDescription = null,
            tint = if (checked) tokens.palette.ink else tokens.palette.inkMuted,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = label,
            fontFamily = tokens.monoFont,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = tokens.palette.ink
        )
    }
}

@Composable
private fun BounzeImportCandidateRow(
    candidate: ImportedTrackMatchCandidate,
    isIncluded: Boolean,
    isManualPickerOpen: Boolean,
    manualQuery: String,
    onManualQueryChange: (String) -> Unit,
    allTracks: List<TrackEntity>,
    accentColor: Color,
    onToggleIncluded: () -> Unit,
    onToggleManualPicker: () -> Unit,
    onSelectManualTrack: (TrackEntity) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val hasMatch = candidate.matchedTrack != null
    val confColor = when (candidate.confidence) {
        PlaylistMatchConfidence.EXACT -> Color(0xFF10B981)
        PlaylistMatchConfidence.HIGH -> Color(0xFF38BDF8)
        PlaylistMatchConfidence.CLOSE -> Color(0xFFF59E0B)
        PlaylistMatchConfidence.UNMATCHED -> Color(0xFF71717A)
    }

    val manualSuggestions = remember(isManualPickerOpen, manualQuery, allTracks) {
        if (!isManualPickerOpen) emptyList()
        else {
            val q = manualQuery.trim().lowercase(Locale.US)
            allTracks.filter { t ->
                q.isBlank() ||
                    t.title.lowercase(Locale.US).contains(q) ||
                    t.artist.lowercase(Locale.US).contains(q) ||
                    t.album.lowercase(Locale.US).contains(q)
            }.take(6)
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (hasMatch && isIncluded) accentColor.copy(alpha = if (tokens.palette.isDark) 0.12f else 0.16f)
                else tokens.palette.surface
            )
            .border(
                width = 1.dp,
                color = if (hasMatch && isIncluded) accentColor.copy(alpha = 0.65f) else tokens.palette.borderColor.copy(alpha = 0.5f),
                shape = RoundedCornerShape(14.dp)
            )
            .padding(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            // Selection toggle checkbox (enabled if matched)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        when {
                            hasMatch && isIncluded -> accentColor
                            hasMatch -> tokens.palette.surface2
                            else -> tokens.palette.bg.copy(alpha = 0.5f)
                        }
                    )
                    .border(
                        width = 1.2.dp,
                        color = if (hasMatch && isIncluded) accentColor else tokens.palette.borderColor.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(8.dp)
                    )
                    .clickable(enabled = hasMatch, onClick = onToggleIncluded)
            ) {
                if (hasMatch && isIncluded) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Include track",
                        tint = contrastInkFor(accentColor),
                        modifier = Modifier.size(15.dp)
                    )
                } else {
                    Text(
                        text = "${candidate.index + 1}",
                        fontFamily = tokens.monoFont,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.palette.inkMuted
                    )
                }
            }

            // External track info + matched local track line
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = candidate.externalItem.title,
                    fontFamily = tokens.displayFont,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
                Text(
                    text = buildString {
                        append(candidate.externalItem.artist)
                        if (candidate.externalItem.durationSec > 0L) {
                            append(" \u2022 ${formatSecondsLabel(candidate.externalItem.durationSec)}")
                        }
                    },
                    fontFamily = tokens.bodyFont,
                    fontSize = 11.sp,
                    color = tokens.palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
                if (candidate.matchedTrack != null) {
                    Text(
                        text = "\u21B3 Local: ${candidate.matchedTrack.title} \u2014 ${candidate.matchedTrack.artist}",
                        fontFamily = tokens.monoFont,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = confColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                        softWrap = false,
                    )
                }
            }

            // Confidence badge + Manual link action
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (candidate.isManuallyLinked) "LINKED" else candidate.confidence.shortBadge,
                    fontFamily = tokens.monoFont,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = contrastInkFor(confColor),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(confColor)
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                )
                Text(
                    text = if (isManualPickerOpen) "Close" else if (hasMatch) "Relink" else "Match",
                    fontFamily = tokens.monoFont,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.palette.accent,
                    modifier = Modifier.clickable(onClick = onToggleManualPicker)
                )
            }
        }

        // Inline manual local-track matcher
        AnimatedVisibility(
            visible = isManualPickerOpen,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(tokens.palette.surface2)
                    .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                    .padding(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(tokens.palette.bg)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = tokens.palette.inkMuted,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (manualQuery.isEmpty()) {
                            Text(
                                text = "Search local track to link...",
                                fontFamily = tokens.bodyFont,
                                fontSize = 12.sp,
                                color = tokens.palette.inkMuted
                            )
                        }
                        BasicTextField(
                            value = manualQuery,
                            onValueChange = onManualQueryChange,
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = tokens.bodyFont,
                                fontSize = 12.sp,
                                color = tokens.palette.ink
                            ),
                            cursorBrush = SolidColor(accentColor),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                if (manualSuggestions.isEmpty()) {
                    Text(
                        text = "No matching local library songs found.",
                        fontFamily = tokens.bodyFont,
                        fontSize = 11.sp,
                        color = tokens.palette.inkMuted
                    )
                } else {
                    manualSuggestions.forEach { localTrack ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(9.dp))
                                .background(tokens.palette.surface)
                                .clickable { onSelectManualTrack(localTrack) }
                                .padding(horizontal = 9.dp, vertical = 7.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = localTrack.title,
                                    fontFamily = tokens.displayFont,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    softWrap = false,
                                )
                                Text(
                                    text = "${localTrack.artist} \u2022 ${formatTrackDuration(localTrack.durationMs)}",
                                    fontFamily = tokens.bodyFont,
                                    fontSize = 10.5.sp,
                                    color = tokens.palette.inkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    softWrap = false,
                                )
                            }
                            Text(
                                text = "Link",
                                fontFamily = tokens.monoFont,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = contrastInkFor(accentColor),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(accentColor)
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
