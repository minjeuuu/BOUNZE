package com.example.orng.ui
import androidx.compose.foundation.layout.WindowInsets

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.orng.data.TrackEntity
import com.example.orng.online.BounzePersonalAlgorithmAndVibeEngine
import com.example.orng.online.ConnectedServicesSyncSnapshot
import com.example.orng.online.RealPersonalHubAlgorithmFeed
import com.example.orng.online.YouTubeCatalogService
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class Replay26Entry(
    val title: String,
    val subtitle: String,
    val artworkUrl: String,
    val plays: Int,
    val minutes: Int
)

data class BounzeReplay26Snapshot(
    val year: Int,
    val totalMinutes: Int,
    val totalHours: Int,
    val totalPlays: Int,
    val uniqueSongs: Int,
    val uniqueArtists: Int,
    val uniqueAlbums: Int,
    val biggestDayLabel: String,
    val biggestDayMonthIdx: Int, // 0..11
    val biggestDayOfMonth: Int,  // 1..31
    val biggestDayMinutes: Int,
    val biggestDayTopTrack: Replay26Entry?,
    val peakHour24: Int,         // 0..23
    val peakHourLabel: String,
    val personaTitle: String,
    val personaSubtitle: String,
    val hourlyWeights: List<Float>, // size 24
    val topArtists: List<Replay26Entry>,
    val topSongs: List<Replay26Entry>,
    val topAlbums: List<Replay26Entry>,
    val mosaicArts: List<String>,
    val memberSinceLabel: String
)

fun buildRealReplay26Snapshot(
    context: Context,
    localTracks: List<TrackEntity>,
    connected: ConnectedServicesSyncSnapshot,
    algoFeed: RealPersonalHubAlgorithmFeed
): BounzeReplay26Snapshot {
    val history = BounzePersonalAlgorithmAndVibeEngine.getTastePlayHistory(context)
    val nowCal = Calendar.getInstance()
    val year = nowCal.get(Calendar.YEAR).coerceAtLeast(2026)

    data class MergedSong(
        val title: String,
        val artist: String,
        val album: String,
        val art: String,
        val plays: Int,
        val durSec: Long,
        val lastMs: Long
    )

    val songMap = LinkedHashMap<String, MergedSong>()
    fun addSong(title: String, artist: String, album: String, art: String, plays: Int, durSec: Long, lastMs: Long) {
        val t = title.trim()
        val a = artist.replace(" - Topic", "", ignoreCase = true).trim()
        if (t.isBlank() || a.isBlank()) return
        val k = "${a.lowercase(Locale.US)}|${t.lowercase(Locale.US)}"
        val prev = songMap[k]
        val safeDur = durSec.coerceIn(90L, 900L)
        if (prev == null) {
            songMap[k] = MergedSong(t, a, album.trim(), art.trim(), plays.coerceAtLeast(1), safeDur, lastMs)
        } else {
            songMap[k] = prev.copy(
                album = prev.album.ifBlank { album.trim() },
                art = prev.art.ifBlank { art.trim() },
                plays = maxOf(prev.plays, plays),
                lastMs = maxOf(prev.lastMs, lastMs)
            )
        }
    }

    history.forEach { r ->
        addSong(r.title, r.artist, r.album, r.thumbnailUrl, r.playCount, r.durationSec.takeIf { it > 0L } ?: 205L, r.lastPlayedMs)
    }
    localTracks.forEach { tr ->
        val p = tr.playCount.coerceAtLeast(if (tr.isFavorite) 2 else 1)
        addSong(tr.title, tr.artist, tr.album, tr.artUri.orEmpty(), p, (tr.durationMs / 1000L).takeIf { it > 0L } ?: 200L, tr.lastPlayedAt)
    }
    connected.likedTracks.take(40).forEach { yt ->
        addSong(yt.title, yt.artist, yt.album, yt.thumbnailUrl, 3, yt.durationSec.takeIf { it > 0L } ?: 200L, System.currentTimeMillis())
    }
    algoFeed.listenAgainTracks.take(30).forEach { yt ->
        addSong(yt.title, yt.artist, yt.album, yt.thumbnailUrl, 2, yt.durationSec.takeIf { it > 0L } ?: 200L, System.currentTimeMillis())
    }

    val allSongs = songMap.values.toList()
    val totalPlays = allSongs.sumOf { it.plays }.coerceAtLeast(allSongs.size)
    val totalMinutes = allSongs.sumOf { ((it.plays * it.durSec) / 60L).toInt().coerceAtLeast(1) }.coerceAtLeast(allSongs.size * 3)
    val totalHours = (totalMinutes / 60).coerceAtLeast(if (totalMinutes > 0) 1 else 0)

    // Top Songs
    val topSongs = allSongs
        .sortedByDescending { it.plays * 1000L + (it.lastMs / 1_000_000L) }
        .take(8)
        .map { s ->
            Replay26Entry(
                title = s.title,
                subtitle = s.artist,
                artworkUrl = s.art,
                plays = s.plays,
                minutes = ((s.plays * s.durSec) / 60L).toInt().coerceAtLeast(1)
            )
        }

    // Top Artists (enriched with artist avatars if available)
    val artAvatarMap = (algoFeed.yourArtists.map { it.name.lowercase(Locale.US) to it.thumbnailUrl } +
        connected.subscribedArtists.map { it.name.lowercase(Locale.US) to it.thumbnailUrl }).toMap()

    val topArtists = allSongs
        .groupBy { it.artist.split(",", "&", "feat.", "ft.").firstOrNull()?.trim().orEmpty().ifBlank { it.artist } }
        .entries
        .map { (name, list) ->
            val plays = list.sumOf { it.plays }
            val mins = list.sumOf { ((it.plays * it.durSec) / 60L).toInt().coerceAtLeast(1) }
            val art = artAvatarMap[name.lowercase(Locale.US)].orEmpty()
                .ifBlank { list.firstOrNull { it.art.isNotBlank() }?.art.orEmpty() }
            Replay26Entry(name, "$plays plays", art, plays, mins)
        }
        .sortedByDescending { it.minutes * 100 + it.plays }
        .take(6)

    // Top Albums
    val topAlbums = allSongs
        .groupBy { it.album.ifBlank { it.title } }
        .entries
        .map { (albName, list) ->
            val plays = list.sumOf { it.plays }
            val mins = list.sumOf { ((it.plays * it.durSec) / 60L).toInt().coerceAtLeast(1) }
            val lead = list.first()
            Replay26Entry(albName, lead.artist, lead.art, plays, mins)
        }
        .sortedByDescending { it.minutes * 100 + it.plays }
        .take(6)

    // Peak Day & Peak Hour from actual timestamps
    val hourCounts = IntArray(24)
    val dayMinutes = LinkedHashMap<String, Triple<Int, Int, Int>>() // "m_d" -> (monthIdx, day, mins)
    val cal = Calendar.getInstance()
    allSongs.forEach { s ->
        val ts = if (s.lastMs > 1_600_000_000_000L) s.lastMs else System.currentTimeMillis()
        cal.timeInMillis = ts
        val hr = cal.get(Calendar.HOUR_OF_DAY).coerceIn(0, 23)
        val mins = ((s.plays * s.durSec) / 60L).toInt().coerceAtLeast(1)
        hourCounts[hr] += mins
        val mIdx = cal.get(Calendar.MONTH).coerceIn(0, 11)
        val dom = cal.get(Calendar.DAY_OF_MONTH).coerceIn(1, 31)
        val dk = "${mIdx}_$dom"
        val prev = dayMinutes[dk]
        dayMinutes[dk] = Triple(mIdx, dom, (prev?.third ?: 0) + mins)
    }

    val bestDay = dayMinutes.values.maxByOrNull { it.third }
        ?: Triple(nowCal.get(Calendar.MONTH), nowCal.get(Calendar.DAY_OF_MONTH), totalMinutes.coerceAtMost(240))
    val monthNames = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
    val biggestDayLabel = "${bestDay.second} ${monthNames[bestDay.first.coerceIn(0, 11)]}"

    var peakHour = nowCal.get(Calendar.HOUR_OF_DAY)
    var peakVal = -1
    for (h in 0..23) {
        if (hourCounts[h] > peakVal) {
            peakVal = hourCounts[h]
            peakHour = h
        }
    }
    val maxHr = hourCounts.maxOrNull()?.coerceAtLeast(1) ?: 1
    val hourlyWeights = (0..23).map { h ->
        val base = hourCounts[h].toFloat() / maxHr.toFloat()
        if (base > 0.05f) base.coerceIn(0.25f, 1f) else (0.14f + ((h * 17) % 18) / 100f)
    }
    val peakHourLabel = when {
        peakHour == 0 -> "12 AM"
        peakHour < 12 -> "$peakHour AM"
        peakHour == 12 -> "12 PM"
        else -> "${peakHour - 12} PM"
    }
    val diversityRatio = allSongs.map { it.artist.lowercase(Locale.US) }.distinct().size.toFloat() / allSongs.size.coerceAtLeast(1).toFloat()
    val topSongRatio = (topSongs.firstOrNull()?.plays ?: 0).toFloat() / totalPlays.coerceAtLeast(1).toFloat()
    val albumCount = allSongs.map { it.album.ifBlank { it.title }.lowercase(Locale.US) }.distinct().size
    val (personaTitle, personaSub) = when {
        topSongRatio >= 0.22f && peakHour in 0..4 -> "The Midnight Obsessive" to "Late-night loops of your favorite anthems defined the year."
        topSongRatio >= 0.18f -> "The Repeat Ritualist" to "When a song hits your soul, you spin it until every lyric sticks."
        diversityRatio >= 0.72f && allSongs.size >= 25 -> "The Sonic Nomad" to "Always chasing new voices, scenes, and global discoveries."
        albumCount >= 18 && totalHours >= 24 -> "The Album Purist" to "You live inside full records from Track 1 to the closing outro."
        totalHours >= 80 -> "The Studio Headliner" to "Nonstop high-fidelity sessions carried you through every chapter."
        peakHour in 5..8 -> "The Dawn Catalyst" to "Crisp sunrise playlists kicked off your mornings before anyone else."
        peakHour in 9..11 -> "The Morning Architect" to "Focused morning rhythms kept your momentum sharp and steady."
        peakHour in 12..15 -> "The Midday Momentum" to "High-energy grooves powered your afternoons start to finish."
        peakHour in 16..18 -> "The Golden Hour Curator" to "Sunset commutes and twilight hooks were your peak frequency."
        peakHour in 19..21 -> "The Prime-Time Selector" to "Evening listening sessions turned every night into a live set."
        peakHour in 22..23 -> "The Vinyl Night-Owl" to "After-hours listening brought out your deepest, most emotional cuts."
        else -> "The Deep-Cut Archivist" to "Rare finds, B-sides, and hidden gems shaped your personal vault."
    }

    val mosaicArts = (topSongs.map { it.artworkUrl } + topAlbums.map { it.artworkUrl } + connected.likedTracks.map { it.thumbnailUrl })
        .filter { it.isNotBlank() }
        .distinct()
        .take(15)

    val memMonth = String.format(Locale.US, "%02d/%02d", nowCal.get(Calendar.MONTH) + 1, year % 100)

    return BounzeReplay26Snapshot(
        year = year,
        totalMinutes = totalMinutes,
        totalHours = totalHours,
        totalPlays = totalPlays,
        uniqueSongs = allSongs.size,
        uniqueArtists = topArtists.size.coerceAtLeast(allSongs.map { it.artist.lowercase(Locale.US) }.distinct().size),
        uniqueAlbums = allSongs.map { it.album.ifBlank { it.title }.lowercase(Locale.US) }.distinct().size,
        biggestDayLabel = biggestDayLabel,
        biggestDayMonthIdx = bestDay.first,
        biggestDayOfMonth = bestDay.second,
        biggestDayMinutes = bestDay.third.coerceAtLeast(12),
        biggestDayTopTrack = topSongs.firstOrNull(),
        peakHour24 = peakHour,
        peakHourLabel = peakHourLabel,
        personaTitle = personaTitle,
        personaSubtitle = personaSub,
        hourlyWeights = hourlyWeights,
        topArtists = topArtists,
        topSongs = topSongs,
        topAlbums = topAlbums,
        mosaicArts = mosaicArts,
        memberSinceLabel = memMonth
    )
}

private val replaySlidePalettes = listOf(
    Triple(Color(0xFF1A1B2E), Color(0xFF2E1E4A), Color(0xFFCCFF00)), // 0: Intro 2026
    Triple(Color(0xFF3B1A69), Color(0xFF211244), Color(0xFFC7B8FF)), // 1: Minutes
    Triple(Color(0xFF2C1D4F), Color(0xFF191232), Color(0xFFFF9DE2)), // 2: Biggest Day
    Triple(Color(0xFF1D3439), Color(0xFF152427), Color(0xFFFFE66D)), // 3: Peak Hour
    Triple(Color(0xFF194B57), Color(0xFF132D48), Color(0xFF7CD4FF)), // 4: Top Artist Reveal
    Triple(Color(0xFF4F181D), Color(0xFF2D1014), Color(0xFFFFB58A)), // 5: Top Artists List
    Triple(Color(0xFF4C1C5E), Color(0xFF2B113C), Color(0xFFFF9DE2)), // 6: Song of the Year
    Triple(Color(0xFF25411D), Color(0xFF152611), Color(0xFFCCFF00)), // 7: Rest of Top Songs
    Triple(Color(0xFF561D35), Color(0xFF2D1120), Color(0xFFFFB58A)), // 8: Albums Lived In
    Triple(Color(0xFF3E1C59), Color(0xFF201238), Color(0xFFD8B4FE)), // 9: Explored
    Triple(Color(0xFF154E5A), Color(0xFF142A48), Color(0xFF7CD4FF))  // 10: Final Summary
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BounzeReplay26StoryDialog(
    snapshot: BounzeReplay26Snapshot,
    onShowToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var buildingYear by remember { mutableStateOf(true) }
    var slideIndex by remember { mutableIntStateOf(0) }
    var muted by remember { mutableStateOf(false) }
    var showShareSheet by remember { mutableStateOf(false) }
    var exportingPng by remember { mutableStateOf(false) }
    val totalSlides = 11

    LaunchedEffect(Unit) {
        delay(820L)
        buildingYear = false
    }

    val (bgTop, bgBot, accent) = replaySlidePalettes[slideIndex.coerceIn(0, replaySlidePalettes.lastIndex)]

    BounzeFullBleedDialog(
        onDismissRequest = onDismiss,
        lightStatusBarIcons = false,
        dismissOnClickOutside = false
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(bgTop, bgBot)))
                .background(
                    Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(540f, 380f),
                        radius = 860f
                    )
                )
                .pointerInput(buildingYear, slideIndex) {
                    detectTapGestures { offset ->
                        if (buildingYear) return@detectTapGestures
                        if (offset.x < size.width * 0.30f) {
                            if (slideIndex > 0) slideIndex--
                        } else {
                            if (slideIndex < totalSlides - 1) slideIndex++ else onDismiss()
                        }
                    }
                }
        ) {
            // Kinetic Neo-Editorial Brutalist Animated Backdrop (rotating vinyl rings + halftone burst)
            val kineticInf = rememberInfiniteTransition(label = "bounzeback_bg_kinetic")
            val bgOrbit by kineticInf.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(tween(24000, easing = LinearEasing)),
                label = "bounzeback_orbit"
            )
            val bgPulse by kineticInf.animateFloat(
                initialValue = 0.88f,
                targetValue = 1.12f,
                animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "bounzeback_pulse"
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.44f
                val maxR = size.maxDimension * 0.56f
                // Subtle drifting concentric vinyl groove rings
                for (rIdx in 1..6) {
                    val rr = maxR * (0.20f + rIdx * 0.13f) * bgPulse
                    drawCircle(
                        color = accent.copy(alpha = 0.08f),
                        radius = rr,
                        center = Offset(cx, cy),
                        style = Stroke(width = if (rIdx % 2 == 0) 2.2f else 1.2f)
                    )
                }
                // Rotating editorial sunbeams
                val rayCount = 12
                for (i in 0 until rayCount) {
                    val a = (bgOrbit + i * (360f / rayCount)) * (PI / 180.0)
                    val end = Offset(cx + (maxR * cos(a)).toFloat(), cy + (maxR * sin(a)).toFloat())
                    drawLine(
                        color = Color.White.copy(alpha = 0.045f),
                        start = Offset(cx, cy),
                        end = end,
                        strokeWidth = 2.5f
                    )
                }
            }

            // Top Story Progress Bars + Header (Bounzeback | BOUNZE! | Mute | Close)
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                    for (i in 0 until totalSlides) {
                        val active = !buildingYear && i <= slideIndex
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.5.dp)
                                .clip(CircleShape)
                                .background(if (active) Color.White else Color.White.copy(alpha = 0.28f))
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Bounzeback '${snapshot.year % 100}",
                        color = Color.White,
                        fontFamily = tokens.displayFont,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "BOUNZE!",
                            color = accent,
                            fontFamily = tokens.displayFont,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Black
                        )
                        Icon(
                            imageVector = if (muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                            contentDescription = "Mute",
                            tint = Color.White,
                            modifier = Modifier
                                .size(22.dp)
                                .clickable { muted = !muted }
                        )
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = Color.White,
                            modifier = Modifier
                                .size(24.dp)
                                .clickable(onClick = onDismiss)
                        )
                    }
                }
            }

            // Story Body Content
            if (buildingYear) {
                val inf = rememberInfiniteTransition(label = "replay_loader")
                val rot by inf.animateFloat(
                    initialValue = 0f,
                    targetValue = 360f,
                    animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
                    label = "replay_spin"
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Canvas(modifier = Modifier.size(112.dp).rotate(rot)) {
                        drawArc(Color.White.copy(alpha = 0.78f), 0f, 220f, false, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                        drawArc(Color.White.copy(alpha = 0.45f), 110f, 180f, false, topLeft = Offset(14.dp.toPx(), 14.dp.toPx()), size = Size(size.width - 28.dp.toPx(), size.height - 28.dp.toPx()), style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
                        drawArc(Color(0xFFCCFF00), 210f, 140f, false, topLeft = Offset(28.dp.toPx(), 28.dp.toPx()), size = Size(size.width - 56.dp.toPx(), size.height - 56.dp.toPx()), style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
                    }
                    Text("Building your year...", color = Color.White, fontFamily = tokens.displayFont, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                AnimatedContent(
                    targetState = slideIndex,
                    transitionSpec = {
                        (fadeIn(tween(260)) + slideInHorizontally(tween(260)) { it / 8 })
                            .togetherWith(fadeOut(tween(180)) + slideOutHorizontally(tween(180)) { -it / 8 })
                    },
                    label = "replay_slide",
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(top = 64.dp, bottom = 78.dp)
                ) { idx ->
                    when (idx) {
                        0 -> ReplaySlide0Intro(snapshot = snapshot, accent = accent)
                        1 -> ReplaySlide1Minutes(snapshot = snapshot, accent = accent)
                        2 -> ReplaySlide2BiggestDay(snapshot = snapshot, accent = accent)
                        3 -> ReplaySlide3PeakHour(snapshot = snapshot, accent = accent)
                        4 -> ReplaySlide4TopArtistReveal(snapshot = snapshot, accent = accent)
                        5 -> ReplaySlide5TopArtistsList(snapshot = snapshot, accent = accent)
                        6 -> ReplaySlide6SongOfYear(snapshot = snapshot, accent = accent)
                        7 -> ReplaySlide7RestTopSongs(snapshot = snapshot, accent = accent)
                        8 -> ReplaySlide8TopAlbums(snapshot = snapshot, accent = accent)
                        9 -> ReplaySlide9Explored(snapshot = snapshot, accent = accent)
                        else -> ReplaySlide10Summary(snapshot = snapshot, accent = accent)
                    }
                }

                // Bottom-Right Crisp Floating Share Button (present on EVERY slide!)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(end = 20.dp, bottom = 20.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF14161E))
                        .border(2.dp, Color(0xFFCCFF00), CircleShape)
                        .clickable { showShareSheet = true }
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share Replay Slide", tint = Color(0xFFCCFF00), modifier = Modifier.size(21.dp))
                }
            }
        }
    }

    if (showShareSheet) {
        ModalBottomSheet(
            onDismissRequest = { showShareSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color(0xFF141720),
            shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
            contentWindowInsets = { WindowInsets(0) }
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .padding(bottom = 14.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text("Share my Replay", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 22.sp, fontWeight = FontWeight.Black)
                    Text("A polished card with your main listening highlights.", color = tokens.palette.inkMuted, fontSize = 13.sp)
                }

                // Live Preview Mini Card of Active Slide
                Box(
                    modifier = Modifier
                        .width(184.dp)
                        .aspectRatio(9f / 16f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.verticalGradient(listOf(bgTop, bgBot)))
                        .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxSize()) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Replay ${snapshot.year % 100}", color = Color.White, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                            Text("BOUNZE!", color = accent, fontFamily = tokens.displayFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = replaySlideHeadline(slideIndex, snapshot),
                                color = Color.White,
                                fontFamily = tokens.displayFont,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 3
                            )
                            Text(
                                text = replaySlideSubline(slideIndex, snapshot),
                                color = accent,
                                fontFamily = tokens.monoFont,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2
                            )
                        }
                        Text("${snapshot.totalMinutes} minutes listened", color = Color.White.copy(alpha = 0.75f), fontSize = 8.5.sp)
                    }
                }

                // Save & Share Action Row
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(tokens.palette.surface)
                            .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
                            .clickable(enabled = !exportingPng) {
                                scope.launch {
                                    exportingPng = true
                                    val savedUri = withContext(Dispatchers.IO) {
                                        saveReplay26CardToGallery(context, slideIndex, snapshot, bgTop, bgBot, accent)
                                    }
                                    exportingPng = false
                                    showShareSheet = false
                                    onShowToast(if (savedUri != null) "Saved Replay card to Pictures/BOUNZE!" else "Could not save Replay card")
                                }
                            }
                            .padding(vertical = 14.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = "Save", tint = tokens.palette.ink, modifier = Modifier.size(19.dp))
                        Text(if (exportingPng) "Saving..." else "Save", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 15.sp, fontWeight = FontWeight.Black)
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFFCCFF00))
                            .border(2.dp, Color(0xFF111114), RoundedCornerShape(16.dp))
                            .clickable(enabled = !exportingPng) {
                                scope.launch {
                                    exportingPng = true
                                    val uri = withContext(Dispatchers.IO) {
                                        saveReplay26CardToGallery(context, slideIndex, snapshot, bgTop, bgBot, accent)
                                    }
                                    exportingPng = false
                                    showShareSheet = false
                                    if (uri != null) {
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "image/png"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            putExtra(Intent.EXTRA_TEXT, "My ${snapshot.year} in BOUNZE! (${snapshot.totalMinutes} minutes listened)")
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        runCatching { context.startActivity(Intent.createChooser(share, "Share Replay Card")) }
                                    } else {
                                        onShowToast("Could not generate share card")
                                    }
                                }
                            }
                            .padding(vertical = 14.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share", tint = Color(0xFF111114), modifier = Modifier.size(19.dp))
                        Text("Share", color = Color(0xFF111114), fontFamily = tokens.displayFont, fontSize = 15.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}

private fun replaySlideHeadline(idx: Int, snap: BounzeReplay26Snapshot): String = when (idx) {
    0 -> "Your ${snap.year} in BOUNZE!"
    1 -> "${snap.totalMinutes} minutes"
    2 -> snap.biggestDayLabel
    3 -> snap.peakHourLabel
    4 -> snap.topArtists.firstOrNull()?.title ?: "Your Top Artist"
    5 -> "Your Top Artists"
    6 -> snap.topSongs.firstOrNull()?.title ?: "Song of the Year"
    7 -> "Your Top Songs"
    8 -> "Albums You Lived In"
    9 -> "${snap.uniqueSongs} songs explored"
    else -> "Your ${snap.year}"
}

private fun replaySlideSubline(idx: Int, snap: BounzeReplay26Snapshot): String = when (idx) {
    0 -> "Let's look back at what you played."
    1 -> "That's ${snap.totalHours} hours of music."
    2 -> "${snap.biggestDayMinutes} minutes in one day"
    3 -> snap.personaTitle
    4 -> snap.topArtists.firstOrNull()?.let { "${it.minutes} min | ${it.plays} plays" }.orEmpty()
    5 -> snap.topArtists.take(3).joinToString(" | ") { it.title }
    6 -> snap.topSongs.firstOrNull()?.let { "${it.subtitle} | Played ${it.plays} times" }.orEmpty()
    7 -> snap.topSongs.drop(1).take(3).joinToString(" | ") { it.title }
    8 -> snap.topAlbums.take(3).joinToString(" | ") { it.title }
    9 -> "${snap.uniqueArtists} artists | ${snap.uniqueAlbums} albums"
    else -> "${snap.totalMinutes} minutes | ${snap.totalPlays} plays"
}

private fun saveReplay26CardToGallery(
    context: Context,
    slideIdx: Int,
    snap: BounzeReplay26Snapshot,
    bgTop: Color,
    bgBot: Color,
    accent: Color
): Uri? {
    return runCatching {
        val w = 1080
        val h = 1920
        val bmp = Bitmap.createBitmap(w.coerceAtLeast(1), h.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val c = AndroidCanvas(bmp)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, h.toFloat(), bgTop.toArgb(), bgBot.toArgb(), Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Concentric accent orbital arcs
        val ringP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent.copy(alpha = 0.25f).toArgb()
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        c.drawCircle(w * 0.5f, h * 0.44f, 360f, ringP)
        c.drawCircle(w * 0.5f, h * 0.44f, 470f, ringP)

        val headP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 46f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        c.drawText("REPLAY ${snap.year % 100}", 84f, 150f, headP)

        val brandP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent.toArgb()
            textSize = 46f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        c.drawText("BOUNZE!", w - 84f, 150f, brandP)

        val titleP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 98f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        c.drawText(replaySlideHeadline(slideIdx, snap).take(22), 84f, 440f, titleP)

        val subP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent.toArgb()
            textSize = 48f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        c.drawText(replaySlideSubline(slideIdx, snap).take(36), 84f, 540f, subP)

        // Draw Top 5 Artists + Top 5 Songs crisp Neo-Brutalist Summary Card
        val cardRect = RectF(76f, 650f, w - 76f, 1620f)
        val shPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.argb(170, 8, 9, 14) }
        c.drawRoundRect(RectF(cardRect.left + 16f, cardRect.top + 16f, cardRect.right + 16f, cardRect.bottom + 16f), 42f, 42f, shPaint)
        val fillP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.argb(230, 18, 20, 28) }
        c.drawRoundRect(cardRect, 42f, 42f, fillP)
        val borderP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent.toArgb()
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        c.drawRoundRect(cardRect, 42f, 42f, borderP)

        val lblP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent.toArgb()
            textSize = 36f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val rowP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 42f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        c.drawText("TOP ARTISTS", 130f, 750f, lblP)
        snap.topArtists.take(5).forEachIndexed { i, a ->
            c.drawText("${i + 1}   ${a.title.take(26)}", 130f, 825f + i * 68f, rowP)
        }

        c.drawText("TOP SONGS", 130f, 1220f, lblP)
        snap.topSongs.take(5).forEachIndexed { i, s ->
            c.drawText("${i + 1}   ${s.title.take(26)}", 130f, 1295f + i * 62f, rowP)
        }

        val footP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 44f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        c.drawText("${snap.totalMinutes} MINUTES LISTENED | ${snap.totalPlays} PLAYS", 84f, 1765f, footP)

        val filename = "BOUNZE_Replay_${snap.year}_slide_${slideIdx + 1}_${System.currentTimeMillis()}.png"
        val cv = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, filename)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/BOUNZE")
            }
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv) ?: return null
        resolver.openOutputStream(uri)?.use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 96, out)
        }
        bmp.recycle()
        uri
    }.getOrNull()
}

@Composable
private fun ReplaySlide0Intro(snapshot: BounzeReplay26Snapshot, accent: Color) {
    val tokens = LocalOrngTokens.current
    val inf = rememberInfiniteTransition(label = "s0_mosaic")
    val drift by inf.animateFloat(
        initialValue = -18f,
        targetValue = 18f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Reverse),
        label = "s0_drift"
    )
    val scale by animateFloatAsState(1f, spring(dampingRatio = 0.55f, stiffness = 220f), label = "s0_sc")

    Box(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Your ${snapshot.year} in BOUNZE!",
            color = Color.White,
            fontFamily = tokens.displayFont,
            fontSize = 30.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 18.dp)
        )

        // Tilted Scrolling 2-Row Album Cover Mosaic behind giant "2026"
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .rotate(-8f)
                .offset(x = drift.dp)
        ) {
            for (r in 0..1) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    for (c in 0..3) {
                        val art = snapshot.mosaicArts.getOrNull((r * 4 + c) % snapshot.mosaicArts.size.coerceAtLeast(1)).orEmpty()
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF282B3E))
                                .border(2.dp, Color(0xFF111114), RoundedCornerShape(14.dp))
                        ) {
                            if (art.isNotBlank()) {
                                AsyncImage(model = art, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            }
                        }
                    }
                }
            }
        }

        // Giant Bold Year Overlay + Vector Confetti
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.Center)
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xD811131A))
                .border(2.6.dp, accent, RoundedCornerShape(22.dp))
                .padding(horizontal = 28.dp, vertical = 10.dp)
        ) {
            Text(
                text = "${snapshot.year}",
                color = Color.White,
                fontFamily = tokens.displayFont,
                fontSize = 76.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-2).sp
            )
        }

        Text(
            text = "Let's look back at what you played.",
            color = Color.White.copy(alpha = 0.88f),
            fontFamily = tokens.bodyFont,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.align(Alignment.BottomStart).padding(horizontal = 24.dp, vertical = 28.dp)
        )
    }
}

@Composable
private fun ReplaySlide1Minutes(snapshot: BounzeReplay26Snapshot, accent: Color) {
    val tokens = LocalOrngTokens.current
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val animMins by animateIntAsState(
        targetValue = if (started) snapshot.totalMinutes else 0,
        animationSpec = tween(1150, easing = FastOutSlowInEasing),
        label = "s1_mins"
    )
    val inf = rememberInfiniteTransition(label = "s1_ring")
    val ringRot by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(9000, easing = LinearEasing)), label = "s1_rot")

    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
        Text(
            text = "This year you listened for",
            color = Color.White,
            fontFamily = tokens.displayFont,
            fontSize = 30.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.align(Alignment.TopStart).padding(top = 12.dp)
        )

        Canvas(modifier = Modifier.size(290.dp).align(Alignment.Center).rotate(ringRot)) {
            drawArc(accent.copy(alpha = 0.35f), 20f, 240f, false, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
            drawArc(Color.White.copy(alpha = 0.25f), 140f, 190f, false, topLeft = Offset(26.dp.toPx(), 26.dp.toPx()), size = Size(size.width - 52.dp.toPx(), size.height - 52.dp.toPx()), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
        }

        Column(modifier = Modifier.align(Alignment.CenterStart)) {
            Text(
                text = "$animMins",
                color = Color.White,
                fontFamily = tokens.displayFont,
                fontSize = 84.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-2).sp
            )
            Text(
                text = "minutes",
                color = accent,
                fontFamily = tokens.displayFont,
                fontSize = 36.sp,
                fontWeight = FontWeight.Black
            )
        }

        Text(
            text = "That's ${snapshot.totalHours} hours of music.",
            color = Color.White.copy(alpha = 0.90f),
            fontFamily = tokens.displayFont,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.BottomStart).padding(bottom = 26.dp)
        )
    }
}

@Composable
private fun ReplaySlide2BiggestDay(snapshot: BounzeReplay26Snapshot, accent: Color) {
    val tokens = LocalOrngTokens.current
    val months = listOf("J", "F", "M", "A", "M", "J", "J", "A", "S", "O", "N", "D")

    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Your biggest day was", color = Color.White, fontFamily = tokens.displayFont, fontSize = 28.sp, fontWeight = FontWeight.Black)
            Text(snapshot.biggestDayLabel, color = accent, fontFamily = tokens.displayFont, fontSize = 42.sp, fontWeight = FontWeight.Black)
        }

        // 12-Month Dot Matrix Calendar Heatmap
        Column(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
            months.forEachIndexed { mIdx, letter ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(letter, color = Color.White.copy(alpha = 0.65f), fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black, modifier = Modifier.width(14.dp))
                    for (d in 1..31) {
                        val isPeak = mIdx == snapshot.biggestDayMonthIdx && d == snapshot.biggestDayOfMonth
                        val isNear = mIdx == snapshot.biggestDayMonthIdx && kotlin.math.abs(d - snapshot.biggestDayOfMonth) <= 2
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    when {
                                        isPeak -> Color.White
                                        isNear -> accent.copy(alpha = 0.65f)
                                        else -> Color.White.copy(alpha = 0.14f)
                                    }
                                )
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("${snapshot.biggestDayMinutes} minutes of music in one day", color = Color.White.copy(alpha = 0.88f), fontFamily = tokens.bodyFont, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            snapshot.biggestDayTopTrack?.let { top ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF14161F))
                        .border(2.dp, accent, RoundedCornerShape(14.dp))
                        .padding(10.dp)
                ) {
                    Box(Modifier.size(50.dp).clip(RoundedCornerShape(9.dp)).background(Color(0xFF282B3A))) {
                        if (top.artworkUrl.isNotBlank()) {
                            AsyncImage(model = top.artworkUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(top.title, color = Color.White, fontFamily = tokens.displayFont, fontSize = 15.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                        Text(top.subtitle, color = Color(0xFFCBD5E1), fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReplaySlide3PeakHour(snapshot: BounzeReplay26Snapshot, accent: Color) {
    val tokens = LocalOrngTokens.current
    var drawn by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { drawn = true }
    val sweepFrac by animateFloatAsState(if (drawn) 1f else 0f, tween(900, easing = FastOutSlowInEasing), label = "s3_ray")

    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        Text("You came alive around", color = Color.White, fontFamily = tokens.displayFont, fontSize = 30.sp, fontWeight = FontWeight.Black)

        // 24-Hour Radial Sunburst Clock Chart
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().height(260.dp)) {
            Canvas(modifier = Modifier.size(240.dp)) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val innerR = size.minDimension * 0.24f
                val maxLen = size.minDimension * 0.25f
                for (h in 0 until 24) {
                    val deg = (h * 15f) - 90f
                    val rad = deg * PI / 180.0
                    val wgt = snapshot.hourlyWeights.getOrElse(h) { 0.2f } * sweepFrac
                    val isPeak = h == snapshot.peakHour24
                    val endR = innerR + maxLen * (if (isPeak) 1.05f else wgt)
                    drawLine(
                        color = if (isPeak) accent else Color.White.copy(alpha = 0.42f + wgt * 0.4f),
                        start = Offset(c.x + (innerR * cos(rad)).toFloat(), c.y + (innerR * sin(rad)).toFloat()),
                        end = Offset(c.x + (endR * cos(rad)).toFloat(), c.y + (endR * sin(rad)).toFloat()),
                        strokeWidth = if (isPeak) 8.dp.toPx() else 4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
            Text(snapshot.peakHourLabel, color = Color.White, fontFamily = tokens.displayFont, fontSize = 32.sp, fontWeight = FontWeight.Black)
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 18.dp)) {
            Text(snapshot.personaTitle, color = accent, fontFamily = tokens.displayFont, fontSize = 40.sp, fontWeight = FontWeight.Black)
            Text(snapshot.personaSubtitle, color = Color.White.copy(alpha = 0.85f), fontFamily = tokens.bodyFont, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun ReplaySlide4TopArtistReveal(snapshot: BounzeReplay26Snapshot, accent: Color) {
    val tokens = LocalOrngTokens.current
    var stage by remember { mutableIntStateOf(0) } // 0..3 countdown -> 4 final #1 reveal!
    LaunchedEffect(Unit) {
        for (step in 1..4) {
            delay(360L)
            stage = step
        }
    }
    val top1 = snapshot.topArtists.firstOrNull()

    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        Text("Your top artist this year was...", color = Color.White, fontFamily = tokens.displayFont, fontSize = 30.sp, fontWeight = FontWeight.Black)

        Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (stage < 4 && snapshot.topArtists.size >= 2) {
                val rank = (4 - stage).coerceIn(1, snapshot.topArtists.lastIndex)
                val preview = snapshot.topArtists.getOrNull(rank)
                Text(
                    text = "#${rank + 1}  ${preview?.title.orEmpty()}",
                    color = Color.White.copy(alpha = 0.85f),
                    fontFamily = tokens.displayFont,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(216.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF14161F))
                        .border(3.dp, accent, CircleShape)
                ) {
                    if (!top1?.artworkUrl.isNullOrBlank()) {
                        AsyncImage(model = top1?.artworkUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    } else {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = accent, modifier = Modifier.size(86.dp))
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(bottom = 18.dp)) {
            Text(top1?.title ?: "Your Top Artist", color = Color.White, fontFamily = tokens.displayFont, fontSize = 36.sp, fontWeight = FontWeight.Black, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("${top1?.minutes ?: 0} minutes together | ${top1?.plays ?: 0} plays", color = accent, fontFamily = tokens.bodyFont, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ReplaySlide5TopArtistsList(snapshot: BounzeReplay26Snapshot, accent: Color) {
    val tokens = LocalOrngTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(18.dp), modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 12.dp)) {
        Text("Your top artists", color = Color.White, fontFamily = tokens.displayFont, fontSize = 32.sp, fontWeight = FontWeight.Black)
        snapshot.topArtists.take(5).forEachIndexed { idx, art ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
                Text("${idx + 1}", color = if (idx == 0) accent else Color.White.copy(alpha = 0.72f), fontFamily = tokens.displayFont, fontSize = if (idx == 0) 32.sp else 24.sp, fontWeight = FontWeight.Black, modifier = Modifier.width(30.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(if (idx == 0) 76.dp else 56.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF14161F))
                        .border(2.dp, if (idx == 0) accent else Color.White.copy(alpha = 0.4f), CircleShape)
                ) {
                    if (art.artworkUrl.isNotBlank()) {
                        AsyncImage(model = art.artworkUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    } else {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                    }
                }
                Text(art.title, color = Color.White, fontFamily = tokens.displayFont, fontSize = if (idx == 0) 24.sp else 19.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f), softWrap = false)
            }
        }
    }
}

@Composable
private fun ReplaySlide6SongOfYear(snapshot: BounzeReplay26Snapshot, accent: Color) {
    val tokens = LocalOrngTokens.current
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(650L)
        revealed = true
    }
    val flipRot by animateFloatAsState(if (revealed) 0f else 180f, spring(dampingRatio = 0.65f, stiffness = 180f), label = "s6_flip")
    val topSong = snapshot.topSongs.firstOrNull()

    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        Text("And your song of the year...", color = Color.White, fontFamily = tokens.displayFont, fontSize = 30.sp, fontWeight = FontWeight.Black)

        Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(230.dp)
                    .graphicsLayer { rotationY = flipRot; cameraDistance = 14f * density }
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (flipRot > 90f) Color(0xFF6B2B85) else Color(0xFF14161F))
                    .border(3.dp, accent, RoundedCornerShape(24.dp))
            ) {
                if (flipRot > 90f) {
                    Text("?", color = Color.White, fontFamily = tokens.displayFont, fontSize = 96.sp, fontWeight = FontWeight.Black, modifier = Modifier.graphicsLayer { rotationY = 180f })
                } else if (!topSong?.artworkUrl.isNullOrBlank()) {
                    AsyncImage(model = topSong?.artworkUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = accent, modifier = Modifier.size(80.dp))
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(bottom = 18.dp)) {
            Text(if (revealed) (topSong?.title ?: "Your #1 Song") else "...", color = Color.White, fontFamily = tokens.displayFont, fontSize = 32.sp, fontWeight = FontWeight.Black, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(if (revealed) "${topSong?.subtitle.orEmpty()} | Played ${topSong?.plays ?: 0} times" else "Unlocking your #1 track", color = accent, fontFamily = tokens.bodyFont, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ReplaySlide7RestTopSongs(snapshot: BounzeReplay26Snapshot, accent: Color) {
    val tokens = LocalOrngTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 12.dp)) {
        Text("The rest of your top songs", color = Color.White, fontFamily = tokens.displayFont, fontSize = 30.sp, fontWeight = FontWeight.Black)
        snapshot.topSongs.drop(1).take(4).forEachIndexed { idx, song ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
                Text("${idx + 2}", color = accent, fontFamily = tokens.displayFont, fontSize = 26.sp, fontWeight = FontWeight.Black, modifier = Modifier.width(30.dp))
                Box(Modifier.size(62.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF14161F)).border(2.dp, Color(0xFF111114), RoundedCornerShape(12.dp))) {
                    if (song.artworkUrl.isNotBlank()) AsyncImage(model = song.artworkUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(song.title, color = Color.White, fontFamily = tokens.displayFont, fontSize = 19.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                    Text(song.subtitle, color = Color.White.copy(alpha = 0.75f), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                }
            }
        }
    }
}

@Composable
private fun ReplaySlide8TopAlbums(snapshot: BounzeReplay26Snapshot, accent: Color) {
    val tokens = LocalOrngTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(15.dp), modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 12.dp)) {
        Text("Albums you lived in", color = Color.White, fontFamily = tokens.displayFont, fontSize = 30.sp, fontWeight = FontWeight.Black)
        snapshot.topAlbums.take(5).forEachIndexed { idx, alb ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
                Text("${idx + 1}", color = if (idx == 0) accent else Color.White.copy(alpha = 0.72f), fontFamily = tokens.displayFont, fontSize = if (idx == 0) 30.sp else 22.sp, fontWeight = FontWeight.Black, modifier = Modifier.width(30.dp))
                Box(Modifier.size(if (idx == 0) 74.dp else 56.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF14161F)).border(2.dp, if (idx == 0) accent else Color(0xFF111114), RoundedCornerShape(12.dp))) {
                    if (alb.artworkUrl.isNotBlank()) AsyncImage(model = alb.artworkUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(alb.title, color = Color.White, fontFamily = tokens.displayFont, fontSize = if (idx == 0) 21.sp else 17.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                    Text(alb.subtitle, color = Color.White.copy(alpha = 0.72f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                }
            }
        }
    }
}

@Composable
private fun ReplaySlide9Explored(snapshot: BounzeReplay26Snapshot, accent: Color) {
    val tokens = LocalOrngTokens.current
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { go = true }
    val cSongs by animateIntAsState(if (go) snapshot.uniqueSongs else 0, tween(900), label = "s9_s")
    val cArts by animateIntAsState(if (go) snapshot.uniqueArtists else 0, tween(1050), label = "s9_a")
    val cAlbs by animateIntAsState(if (go) snapshot.uniqueAlbums else 0, tween(1200), label = "s9_al")

    Column(verticalArrangement = Arrangement.spacedBy(24.dp), modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 14.dp)) {
        Text("This year you explored", color = Color.White, fontFamily = tokens.displayFont, fontSize = 30.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(14.dp))
        listOf(
            cSongs to "songs",
            cArts to "artists",
            cAlbs to "albums"
        ).forEach { (num, lbl) ->
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("$num", color = accent, fontFamily = tokens.displayFont, fontSize = 64.sp, fontWeight = FontWeight.Black)
                Text(lbl, color = Color.White, fontFamily = tokens.displayFont, fontSize = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 10.dp))
            }
        }
    }
}

@Composable
private fun ReplaySlide10Summary(snapshot: BounzeReplay26Snapshot, accent: Color) {
    val tokens = LocalOrngTokens.current
    val lead = snapshot.topArtists.firstOrNull()
    Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(Modifier.size(92.dp).clip(CircleShape).background(Color(0xFF14161F)).border(2.6.dp, accent, CircleShape)) {
                if (!lead?.artworkUrl.isNullOrBlank()) AsyncImage(model = lead?.artworkUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
            Text("Your ${snapshot.year}", color = Color.White, fontFamily = tokens.displayFont, fontSize = 38.sp, fontWeight = FontWeight.Black)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                Text("Top artists", color = Color.White.copy(alpha = 0.72f), fontFamily = tokens.bodyFont, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                snapshot.topArtists.take(5).forEachIndexed { idx, a ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${idx + 1}", color = accent, fontFamily = tokens.monoFont, fontSize = 14.sp, fontWeight = FontWeight.Black)
                        Text(a.title, color = Color.White, fontFamily = tokens.displayFont, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                Text("Top songs", color = Color.White.copy(alpha = 0.72f), fontFamily = tokens.bodyFont, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                snapshot.topSongs.take(5).forEachIndexed { idx, s ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${idx + 1}", color = accent, fontFamily = tokens.monoFont, fontSize = 14.sp, fontWeight = FontWeight.Black)
                        Text(s.title, color = Color.White, fontFamily = tokens.displayFont, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(bottom = 14.dp)) {
            Text("Minutes listened", color = Color.White.copy(alpha = 0.72f), fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text("${snapshot.totalMinutes}", color = Color.White, fontFamily = tokens.displayFont, fontSize = 44.sp, fontWeight = FontWeight.Black)
        }
    }
}
