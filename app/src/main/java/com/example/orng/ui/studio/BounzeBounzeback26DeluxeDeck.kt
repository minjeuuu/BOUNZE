package com.example.orng.ui.studio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.LinearGradient as AndroidLinearGradient
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.RadialGradient as AndroidRadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Environment
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.orng.audio.AudioAnalysisBus
import com.example.orng.data.ListeningEventEntity
import com.example.orng.data.TrackEntity
import com.example.orng.ui.BounzeFullBleedDialog
import com.example.orng.ui.BounzyMood
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// =================================================================================================
// UNIFIED BOUNZEBACK '26 + REPLAY ANALYTICS ENGINE & 1080x1920 HARDWARE EDITORIAL PNG EXPORTER
// =================================================================================================

/**
 * Interactive 10-Slide Unified Musical BOUNZEBACK '26 + Replay Analytics Engine & 1080x1920 Exporter.
 * Preserves 100% compatibility with [Bounzeback26Summary], [compute], and [exportStoryPosterPng].
 */
object BounzeBounzeback26AnalyticsEngine {

    data class Bounzeback26Summary(
        val listenerName: String,
        val totalMinutes: Long,
        val totalPlays: Int,
        val uniqueArtists: Int,
        val topArtistName: String,
        val topArtistPlays: Int,
        val topArtistSharePercent: Int,
        val topTracks: List<Pair<String, Int>>,
        val topGenres: List<Pair<String, Int>>,
        val hourlyActivity24: List<Int>,
        val peakHourLabel: String,
        val losslessPercent: Int,
        val averageBpm: Int,
        val archetypeTitle: String,
        val archetypeDesc: String,
        val auraAccentHex: Long,
    )

    @Immutable
    data class TopArtistInsight(
        val rank: Int,
        val name: String,
        val plays: Int,
        val minutes: Long,
        val sharePercent: Int,
        val coverUri: String?,
        val signatureTrack: TrackEntity?
    )

    @Immutable
    data class TopTrackInsight(
        val rank: Int,
        val title: String,
        val artist: String,
        val album: String,
        val plays: Int,
        val durationMs: Long,
        val bpm: Int,
        val codec: String,
        val isHiRes: Boolean,
        val artUri: String?,
        val trackEntity: TrackEntity?
    )

    @Immutable
    data class MonthlyReplayPoint(
        val monthIndex: Int,
        val monthShort: String,
        val plays: Int,
        val minutes: Long,
        val leadArtist: String
    )

    @Immutable
    data class CodecBreakdownEntry(
        val codec: String,
        val trackCount: Int,
        val sharePercent: Int,
        val isLossless: Boolean
    )

    @Immutable
    data class DayPartBreakdown(
        val morningPct: Int,    // 05..11
        val afternoonPct: Int,  // 12..17
        val eveningPct: Int,    // 18..22
        val afterHoursPct: Int  // 23..04
    )

    @Immutable
    data class Bounzeback26RichDeckModel(
        val summary: Bounzeback26Summary,
        val topArtists: List<TopArtistInsight>,
        val topTracks: List<TopTrackInsight>,
        val monthlyArc: List<MonthlyReplayPoint>,
        val peakMonthLabel: String,
        val codecBreakdown: List<CodecBreakdownEntry>,
        val dayParts: DayPartBreakdown,
        val topCoverUrls: List<String>,
        val slideTracks: List<TrackEntity?>,
        val playablePool: List<TrackEntity>,
        val activeDaysCount: Int,
        val longestStreakDays: Int,
        val hiResTrackCount: Int,
        val avgSampleRateKhz: Float,
        val archetypeTraits: List<String>,
        val archetypeMascotMood: BounzyMood
    )

    fun compute(
        listenerName: String,
        tracks: List<TrackEntity>,
        events: List<ListeningEventEntity>,
    ): Bounzeback26Summary {
        val byId = tracks.associateBy { it.id }
        val totalMs = events.sumOf { it.durationMs.coerceAtLeast(0L) }
            .takeIf { it > 0L }
            ?: tracks.sumOf { it.playCount.toLong() * it.durationMs.coerceAtLeast(180_000L) }
        val totalMinutes = (totalMs / 60_000L).coerceAtLeast(0L)
        val totalPlays = events.size.takeIf { it > 0 } ?: tracks.sumOf { it.playCount }

        val artistCounts = LinkedHashMap<String, Int>()
        val trackCounts = LinkedHashMap<String, Int>()
        val genreCounts = LinkedHashMap<String, Int>()
        val hours = IntArray(24)

        if (events.isNotEmpty()) {
            val cal = Calendar.getInstance()
            events.forEach { ev ->
                cal.timeInMillis = ev.timestamp
                hours[cal.get(Calendar.HOUR_OF_DAY).coerceIn(0, 23)]++
                val t = byId[ev.trackId]
                val art = t?.artist?.takeIf { it.isNotBlank() } ?: "BOUNZE! Artist"
                val title = t?.title?.takeIf { it.isNotBlank() } ?: ev.trackId
                val genre = t?.genre?.takeIf { it.isNotBlank() } ?: "Pop"
                artistCounts[art] = (artistCounts[art] ?: 0) + 1
                trackCounts["$title - $art"] = (trackCounts["$title - $art"] ?: 0) + 1
                genreCounts[genre] = (genreCounts[genre] ?: 0) + 1
            }
        } else {
            tracks.filter { it.playCount > 0 || it.isFavorite }.forEach { t ->
                val w = t.playCount.coerceAtLeast(1)
                val art = t.artist.ifBlank { "BOUNZE! Artist" }
                artistCounts[art] = (artistCounts[art] ?: 0) + w
                trackCounts["${t.title} - $art"] = (trackCounts["${t.title} - $art"] ?: 0) + w
                val g = t.genre.ifBlank { "Pop" }
                genreCounts[g] = (genreCounts[g] ?: 0) + w
            }
        }

        val sortedArtists = artistCounts.entries.sortedByDescending { it.value }
        val topArtist = sortedArtists.firstOrNull()
        val topArtistName = topArtist?.key ?: "Your Favorite Artist"
        val topArtistPlays = topArtist?.value ?: 0
        val topArtistShare = if (totalPlays > 0) ((topArtistPlays * 100f) / totalPlays).toInt().coerceIn(1, 100) else 0

        val topTracks = trackCounts.entries.sortedByDescending { it.value }.take(5).map { it.key to it.value }
        val topGenres = genreCounts.entries.sortedByDescending { it.value }.take(5).map { it.key to it.value }

        val peakIdx = hours.indices.maxByOrNull { hours[it] } ?: 21
        val peakHourLabel = when {
            peakIdx == 0 -> "12 AM MIDNIGHT"
            peakIdx < 12 -> "$peakIdx AM"
            peakIdx == 12 -> "12 PM NOON"
            else -> "${peakIdx - 12} PM"
        }

        val losslessCount = tracks.count { t ->
            val c = t.codec.uppercase(Locale.ROOT)
            c.contains("FLAC") || c.contains("ALAC") || c.contains("WAV") || c.contains("DSD") || t.bitDepth >= 24
        }
        val losslessPct = if (tracks.isNotEmpty()) ((losslessCount * 100f) / tracks.size).toInt().coerceIn(0, 100) else 0

        val bpmTracks = tracks.filter { it.bpm in 55..200 }
        val avgBpm = if (bpmTracks.isNotEmpty()) bpmTracks.map { it.bpm }.average().toInt() else 118

        val topGenreName = topGenres.firstOrNull()?.first.orEmpty().lowercase(Locale.US)
        val listeningArchetypes = listOf(
            Triple("BIT-PERFECT PURIST", "Zero compression, full dynamic range, studio-reference ears.", 0xFF38BDF8L),
            Triple("24-BIT CONNOISSEUR", "Every breath, room tail, and master harmonic accounted for.", 0xFF60A5FAL),
            Triple("3 AM LYRICIST", "Your favorite verses hit sharpest long after the city goes quiet.", 0xFFA78BFAL),
            Triple("MIDNIGHT CRATE DIGGER", "Late-night deep cuts, rare B-sides, and glowing vinyl sleeves.", 0xFFC084FCL),
            Triple("SUNRISE GROOVE SEEKER", "Early light, crisp rhythms, and upbeat starts every morning.", 0xFFFBBF24L),
            Triple("GOLDEN-HOUR CRUISER", "Warm chords and effortless melodies made for sunset drives.", 0xFFFB923CL),
            Triple("HIGH-VOLTAGE SPRINTER", "Fast tempos, kinetic hooks, and unstoppable momentum.", 0xFF34D399L),
            Triple("VELVET BALLADEER", "Slow burns, soaring choruses, and pure vocal emotion.", 0xFFF472B6L),
            Triple("LOYAL ENCORE DEVOTEE", "When an artist captures your world, you know every single bridge.", 0xFFEC4899L),
            Triple("B-SIDE ARCHAEOLOGIST", "You skip the obvious singles and uncover the hidden album gems.", 0xFF2DD4BFL),
            Triple("STAGE-LIGHT ROMANTIC", "Live arrangements, stadium anthems, and electric guitar swells.", 0xFFF87171L),
            Triple("SUB-BASS TACTICIAN", "Deep low-end punch, crisp snares, and immaculate pocket.", 0xFF818CF8L),
            Triple("ACOUSTIC DREAMER", "Unplugged strings, intimate harmonies, and warm room tone.", 0xFFFCD34DL),
            Triple("ANALOG TAPE KEEPER", "Rich saturation, classic songwriting, and timeless albums.", 0xFFF59E0BL),
            Triple("HYPER-MELODIC EXPLORER", "Bright synths, fearless hooks, and boundary-pushing pop.", 0xFF22D3EEL),
            Triple("VOCAL HARMONY CHASER", "Layered ad-libs, angelic choruses, and unforgettable voices.", 0xFFE879F9L),
            Triple("RIFF & SYNTH WEAVER", "Rock energy fused with shimmering modern electronics.", 0xFFFB7185L),
            Triple("SYMPHONIC WANDERER", "Cinematic builds, lush arrangements, and grand finales.", 0xFF6366F1L),
            Triple("CROSS-GENRE ALCHEMIST", "Mixing eras, languages, and sounds across every queue.", 0xFF14B8A6L),
            Triple("DEEP-CUT CARTOGRAPHER", "Mapping full discographies from debut EP to secret deluxe bonus.", 0xFF0EA5E9L),
            Triple("INDIE VAULT CURATOR", "Ahead of the curve with impeccable underground taste.", 0xFF10B981L),
            Triple("CHORUS CHOREOGRAPHER", "Impossible-to-sit-still dance breaks and crisp beat switches.", 0xFFF43F5EL),
            Triple("FIRST-LISTEN TRENDSETTER", "Always first to spot tomorrow's anthems before everyone else.", 0xFF8B5CF6L),
            Triple("NEON SKYLINE DRIVER", "Dreamy night-drive synths and atmospheric basslines.", 0xFF06B6D4L),
            Triple("STUDIO SIGNAL SEEKER", "Tuned into pristine mixes, clean masters, and crisp detail.", 0xFF3B82F6L),
            Triple("TIMELESS ALBUM KEEPER", "Front-to-back listener who respects tracklist sequencing.", 0xFFD97706L),
            Triple("LATE-NIGHT REVERIE", "Soft glow, introspective verses, and floating ambient textures.", 0xFF7C3AEDL),
            Triple("GLOBAL FREQUENCY TUNER", "Crossing borders from K-Pop and C-Pop to Euro anthems.", 0xFF059669L),
            Triple("RHYTHM PERFECTIONIST", "Locked tight to the pocket, chasing infectious grooves all year.", 0xFFE11D48L),
            Triple("ENCORE COLLECTOR", "One play is never enough — you live for the final chorus.", 0xFF4F46E5L),
        )
        val (archetype, desc, aura) = when {
            losslessPct >= 65 -> listeningArchetypes[0]
            losslessPct >= 40 -> listeningArchetypes[1]
            peakIdx in 1..4 -> listeningArchetypes[2]
            peakIdx >= 22 || peakIdx == 0 -> listeningArchetypes[3]
            peakIdx in 5..9 -> listeningArchetypes[4]
            peakIdx in 16..19 -> listeningArchetypes[5]
            topGenreName.contains("rock") || topGenreName.contains("metal") -> listeningArchetypes[16]
            topGenreName.contains("hip") || topGenreName.contains("rap") || topGenreName.contains("r&b") -> listeningArchetypes[11]
            topGenreName.contains("acoustic") || topGenreName.contains("folk") -> listeningArchetypes[12]
            topGenreName.contains("indie") || topGenreName.contains("alt") -> listeningArchetypes[20]
            topGenreName.contains("pop") || topGenreName.contains("k-pop") || topGenreName.contains("c-pop") -> listeningArchetypes[27]
            topGenreName.contains("elec") || topGenreName.contains("dance") || topGenreName.contains("edm") -> listeningArchetypes[21]
            topGenreName.contains("jazz") || topGenreName.contains("soul") -> listeningArchetypes[13]
            topGenreName.contains("classical") || topGenreName.contains("ost") || topGenreName.contains("score") -> listeningArchetypes[17]
            avgBpm >= 132 -> listeningArchetypes[6]
            avgBpm in 55..94 -> listeningArchetypes[7]
            topArtistShare >= 38 -> listeningArchetypes[8]
            artistCounts.size >= 45 -> listeningArchetypes[18]
            totalMinutes >= 6000L -> listeningArchetypes[25]
            else -> {
                val seed = (totalPlays + artistCounts.size * 7 + avgBpm + peakIdx * 13).coerceAtLeast(0)
                listeningArchetypes[seed % listeningArchetypes.size]
            }
        }

        return Bounzeback26Summary(
            listenerName = listenerName.ifBlank { "BOUNZE! Listener" },
            totalMinutes = totalMinutes,
            totalPlays = totalPlays,
            uniqueArtists = artistCounts.size,
            topArtistName = topArtistName,
            topArtistPlays = topArtistPlays,
            topArtistSharePercent = topArtistShare,
            topTracks = topTracks,
            topGenres = topGenres,
            hourlyActivity24 = hours.toList(),
            peakHourLabel = peakHourLabel,
            losslessPercent = losslessPct,
            averageBpm = avgBpm,
            archetypeTitle = archetype,
            archetypeDesc = desc,
            auraAccentHex = aura,
        )
    }

    /**
     * Computes deep unified BOUNZEBACK + Replay intelligence including per-slide preview tracks,
     * Top 5 Artists with art & signature tracks, Top 5 Tracks with real [TrackEntity] references,
     * 12-month Replay timeline, codec fidelity distribution, and day-part telemetry.
     */
    fun computeRichDeckModel(
        listenerName: String,
        tracks: List<TrackEntity>,
        events: List<ListeningEventEntity>
    ): Bounzeback26RichDeckModel {
        val summary = compute(listenerName, tracks, events)
        val byId = tracks.associateBy { it.id }

        // Per-track weighted play count & total duration
        val trackPlayMap = LinkedHashMap<String, Int>()
        val trackMsMap = LinkedHashMap<String, Long>()
        val artistPlayMap = LinkedHashMap<String, Int>()
        val artistMsMap = LinkedHashMap<String, Long>()
        val monthPlays = IntArray(12)
        val monthMs = LongArray(12)
        val monthArtistCounts = Array(12) { LinkedHashMap<String, Int>() }
        val activeDayKeys = LinkedHashSet<String>()

        if (events.isNotEmpty()) {
            val cal = Calendar.getInstance()
            events.forEach { ev ->
                if (ev.dayKey.isNotBlank()) activeDayKeys.add(ev.dayKey)
                cal.timeInMillis = ev.timestamp
                val mIdx = cal.get(Calendar.MONTH).coerceIn(0, 11)
                val dur = ev.durationMs.coerceAtLeast(120_000L)
                monthPlays[mIdx]++
                monthMs[mIdx] += dur

                val t = byId[ev.trackId]
                val artName = t?.artist?.takeIf { it.isNotBlank() } ?: "BOUNZE! Artist"
                trackPlayMap[ev.trackId] = (trackPlayMap[ev.trackId] ?: 0) + 1
                trackMsMap[ev.trackId] = (trackMsMap[ev.trackId] ?: 0L) + dur
                artistPlayMap[artName] = (artistPlayMap[artName] ?: 0) + 1
                artistMsMap[artName] = (artistMsMap[artName] ?: 0L) + dur
                monthArtistCounts[mIdx][artName] = (monthArtistCounts[mIdx][artName] ?: 0) + 1
            }
        } else {
            val cal = Calendar.getInstance()
            tracks.sortedByDescending { it.playCount }.forEachIndexed { idx, t ->
                val w = t.playCount.coerceAtLeast(if (t.isFavorite) 1 else 0)
                if (w > 0) {
                    val dur = t.durationMs.coerceAtLeast(180_000L) * w
                    val artName = t.artist.ifBlank { "BOUNZE! Artist" }
                    trackPlayMap[t.id] = w
                    trackMsMap[t.id] = dur
                    artistPlayMap[artName] = (artistPlayMap[artName] ?: 0) + w
                    artistMsMap[artName] = (artistMsMap[artName] ?: 0L) + dur

                    cal.timeInMillis = t.lastPlayedAt.takeIf { it > 0L } ?: t.dateAdded
                    val mIdx = if (t.lastPlayedAt > 0L) cal.get(Calendar.MONTH).coerceIn(0, 11) else (idx % 12)
                    monthPlays[mIdx] += w
                    monthMs[mIdx] += dur
                    monthArtistCounts[mIdx][artName] = (monthArtistCounts[mIdx][artName] ?: 0) + w
                }
            }
        }

        val totalPlaysSafe = summary.totalPlays.coerceAtLeast(1)

        // Build Top 5 Artists with cover URI & best playable signature track
        val tracksByArtist = tracks.groupBy { it.artist.ifBlank { "BOUNZE! Artist" } }
        val topArtists = artistPlayMap.entries
            .sortedByDescending { it.value }
            .take(5)
            .mapIndexed { idx, (artistName, plays) ->
                val artistTracks = tracksByArtist[artistName].orEmpty()
                    .sortedByDescending { (trackPlayMap[it.id] ?: 0) * 10 + it.playCount + if (it.isLocalFile) 3 else 0 }
                val sigTrack = artistTracks.firstOrNull { isPreviewPlayable(it) } ?: artistTracks.firstOrNull()
                val cover = artistTracks.firstNotNullOfOrNull { it.artUri?.takeIf { u -> u.isNotBlank() } }
                TopArtistInsight(
                    rank = idx + 1,
                    name = artistName,
                    plays = plays,
                    minutes = ((artistMsMap[artistName] ?: (plays * 195_000L)) / 60_000L).coerceAtLeast(1L),
                    sharePercent = ((plays * 100f) / totalPlaysSafe).roundToInt().coerceIn(1, 100),
                    coverUri = cover,
                    signatureTrack = sigTrack
                )
            }

        // Build Top 5 Tracks with real TrackEntity links
        val topTrackEntries = trackPlayMap.entries
            .sortedByDescending { it.value }
            .take(5)
            .mapIndexed { idx, (trackId, plays) ->
                val entity = byId[trackId]
                TopTrackInsight(
                    rank = idx + 1,
                    title = entity?.title?.ifBlank { "Track ${idx + 1}" } ?: trackId,
                    artist = entity?.artist?.ifBlank { "BOUNZE! Artist" } ?: "BOUNZE! Artist",
                    album = entity?.album?.ifBlank { "Single" } ?: "Single",
                    plays = plays,
                    durationMs = entity?.durationMs ?: 195_000L,
                    bpm = entity?.bpm?.takeIf { it in 55..200 } ?: summary.averageBpm,
                    codec = entity?.codec?.uppercase(Locale.ROOT) ?: "WAV",
                    isHiRes = entity?.isHiRes == true,
                    artUri = entity?.artUri?.takeIf { it.isNotBlank() },
                    trackEntity = entity
                )
            }
            .ifEmpty {
                tracks.take(5).mapIndexed { idx, entity ->
                    TopTrackInsight(
                        rank = idx + 1,
                        title = entity.title.ifBlank { "Track ${idx + 1}" },
                        artist = entity.artist.ifBlank { "BOUNZE! Artist" },
                        album = entity.album.ifBlank { "Single" },
                        plays = entity.playCount.coerceAtLeast(1),
                        durationMs = entity.durationMs.coerceAtLeast(180_000L),
                        bpm = entity.bpm.takeIf { it in 55..200 } ?: summary.averageBpm,
                        codec = entity.codec.uppercase(Locale.ROOT),
                        isHiRes = entity.isHiRes,
                        artUri = entity.artUri?.takeIf { it.isNotBlank() },
                        trackEntity = entity
                    )
                }
            }

        // Build 12-Month Replay Arc
        val monthNames = listOf("JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC")
        val monthlyArc = (0 until 12).map { m ->
            val lead = monthArtistCounts[m].entries.maxByOrNull { it.value }?.key ?: summary.topArtistName
            MonthlyReplayPoint(
                monthIndex = m,
                monthShort = monthNames[m],
                plays = monthPlays[m],
                minutes = (monthMs[m] / 60_000L).coerceAtLeast(0L),
                leadArtist = lead
            )
        }
        val peakMonth = monthlyArc.maxByOrNull { it.plays } ?: monthlyArc.first()
        val peakMonthLabel = if (peakMonth.plays > 0) "${peakMonth.monthShort} '26" else "ALL YEAR"

        // Build Codec Breakdown
        val codecCounts = LinkedHashMap<String, Int>()
        tracks.forEach { t ->
            val c = t.codec.uppercase(Locale.ROOT).trim().ifBlank { "PCM" }
            codecCounts[c] = (codecCounts[c] ?: 0) + 1
        }
        val trackTotalSafe = tracks.size.coerceAtLeast(1)
        val codecBreakdown = codecCounts.entries
            .sortedByDescending { it.value }
            .take(5)
            .map { (codec, count) ->
                val lossless = codec.contains("FLAC") || codec.contains("ALAC") || codec.contains("WAV") || codec.contains("DSD") || codec.contains("PCM")
                CodecBreakdownEntry(
                    codec = codec,
                    trackCount = count,
                    sharePercent = ((count * 100f) / trackTotalSafe).roundToInt().coerceIn(1, 100),
                    isLossless = lossless
                )
            }

        // Day-part breakdown from 24-hour activity array
        val h24 = summary.hourlyActivity24
        val totalHourEvents = h24.sum().coerceAtLeast(1)
        val morningSum = (5..11).sumOf { h24.getOrElse(it) { 0 } }
        val afternoonSum = (12..17).sumOf { h24.getOrElse(it) { 0 } }
        val eveningSum = (18..22).sumOf { h24.getOrElse(it) { 0 } }
        val afterHoursSum = listOf(23, 0, 1, 2, 3, 4).sumOf { h24.getOrElse(it) { 0 } }
        val dayParts = DayPartBreakdown(
            morningPct = ((morningSum * 100f) / totalHourEvents).roundToInt(),
            afternoonPct = ((afternoonSum * 100f) / totalHourEvents).roundToInt(),
            eveningPct = ((eveningSum * 100f) / totalHourEvents).roundToInt(),
            afterHoursPct = ((afterHoursSum * 100f) / totalHourEvents).roundToInt()
        )

        // Curate playable audio preview pool ranked by play count + local playability
        val playablePool = buildList {
            topTrackEntries.mapNotNull { it.trackEntity }.filter { isPreviewPlayable(it) }.forEach { add(it) }
            topArtists.mapNotNull { it.signatureTrack }.filter { isPreviewPlayable(it) }.forEach { t ->
                if (none { it.id == t.id }) add(t)
            }
            tracks.sortedByDescending { it.playCount }
                .filter { isPreviewPlayable(it) }
                .take(12)
                .forEach { t -> if (none { it.id == t.id }) add(t) }
        }

        // Assign distinct soundtrack preview tracks across the 10 slides
        val slideTracks = List(10) { slideIdx ->
            when {
                playablePool.isEmpty() -> topTrackEntries.firstOrNull()?.trackEntity
                slideIdx == 0 -> playablePool.first()
                slideIdx == 3 -> topArtists.firstOrNull()?.signatureTrack?.takeIf { isPreviewPlayable(it) }
                    ?: playablePool[slideIdx % playablePool.size]
                slideIdx == 4 -> topTrackEntries.firstOrNull()?.trackEntity?.takeIf { isPreviewPlayable(it) }
                    ?: playablePool[slideIdx % playablePool.size]
                else -> playablePool[slideIdx % playablePool.size]
            }
        }

        val topCoverUrls = buildList {
            topTrackEntries.mapNotNull { it.artUri }.forEach { if (!contains(it)) add(it) }
            topArtists.mapNotNull { it.coverUri }.forEach { if (!contains(it)) add(it) }
            tracks.sortedByDescending { it.playCount }
                .mapNotNull { it.artUri?.takeIf { u -> u.isNotBlank() } }
                .forEach { if (size < 6 && !contains(it)) add(it) }
        }.take(6)

        val hiResCount = tracks.count { it.isHiRes }
        val avgKhz = if (tracks.isNotEmpty()) {
            tracks.map { it.sampleRateHz.coerceIn(44100, 192000) / 1000f }.average().toFloat()
        } else {
            48.0f
        }

        val activeDays = activeDayKeys.size.takeIf { it > 0 } ?: (summary.totalMinutes / 35L).toInt().coerceIn(1, 365)
        val longestStreak = computeLongestDayStreak(activeDayKeys).coerceAtLeast(1)

        val (traits, mood) = resolveArchetypeTraitsAndMood(summary)

        return Bounzeback26RichDeckModel(
            summary = summary,
            topArtists = topArtists,
            topTracks = topTrackEntries,
            monthlyArc = monthlyArc,
            peakMonthLabel = peakMonthLabel,
            codecBreakdown = codecBreakdown,
            dayParts = dayParts,
            topCoverUrls = topCoverUrls,
            slideTracks = slideTracks,
            playablePool = playablePool,
            activeDaysCount = activeDays,
            longestStreakDays = longestStreak,
            hiResTrackCount = hiResCount,
            avgSampleRateKhz = avgKhz,
            archetypeTraits = traits,
            archetypeMascotMood = mood
        )
    }

    private fun isPreviewPlayable(track: TrackEntity): Boolean {
        val uri = track.uriString.trim()
        if (uri.isBlank()) return false
        if (track.isLocalFile) return true
        val lower = uri.lowercase(Locale.ROOT)
        return (lower.startsWith("http://") || lower.startsWith("https://")) &&
            (lower.contains(".mp3") || lower.contains(".m4a") || lower.contains(".aac") ||
                lower.contains(".ogg") || lower.contains(".flac") || lower.contains(".wav") ||
                lower.contains("preview") || lower.contains("audio"))
    }

    private fun computeLongestDayStreak(dayKeys: Set<String>): Int {
        if (dayKeys.isEmpty()) return 1
        val sorted = dayKeys.sorted()
        var best = 1
        var current = 1
        val calPrev = Calendar.getInstance()
        val calCur = Calendar.getInstance()
        for (i in 1 until sorted.size) {
            val prevParts = sorted[i - 1].split("-")
            val curParts = sorted[i].split("-")
            if (prevParts.size == 3 && curParts.size == 3) {
                val py = prevParts[0].toIntOrNull()
                val pm = prevParts[1].toIntOrNull()
                val pd = prevParts[2].toIntOrNull()
                val cy = curParts[0].toIntOrNull()
                val cm = curParts[1].toIntOrNull()
                val cd = curParts[2].toIntOrNull()
                if (py != null && pm != null && pd != null && cy != null && cm != null && cd != null) {
                    calPrev.set(py, pm - 1, pd, 12, 0, 0)
                    calCur.set(cy, cm - 1, cd, 12, 0, 0)
                    val diffDays = ((calCur.timeInMillis - calPrev.timeInMillis) / 86_400_000L).toInt()
                    if (diffDays == 1) {
                        current++
                        if (current > best) best = current
                    } else if (diffDays > 1) {
                        current = 1
                    }
                }
            }
        }
        return best
    }

    private fun resolveArchetypeTraitsAndMood(summary: Bounzeback26Summary): Pair<List<String>, BounzyMood> {
        val titleUpper = summary.archetypeTitle.uppercase(Locale.US)
        val traits = buildList {
            if (summary.losslessPercent >= 40) add("HI-RES EARS") else add("CURATED QUEUE")
            if (summary.averageBpm >= 126) add("HIGH MOMENTUM") else if (summary.averageBpm <= 96) add("DEEP FEEL") else add("LOCKED GROOVE")
            if (summary.topArtistSharePercent >= 25) add("LOYAL FAN") else add("WIDE RADAR")
            add("PEAK ${summary.peakHourLabel.substringBefore(" ")}")
        }.take(3)

        val mood = when {
            titleUpper.contains("PURIST") || titleUpper.contains("CONNOISSEUR") || titleUpper.contains("SIGNAL") -> BounzyMood.SHADES_COOL
            titleUpper.contains("3 AM") || titleUpper.contains("MIDNIGHT") || titleUpper.contains("REVERIE") -> BounzyMood.STAR_GAZER
            titleUpper.contains("SPRINTER") || titleUpper.contains("CHOREOGRAPHER") -> BounzyMood.EXCITED_JUMP
            titleUpper.contains("BALLADEER") || titleUpper.contains("DREAMER") -> BounzyMood.ROMANTIC_SWAY
            titleUpper.contains("RIFF") || titleUpper.contains("STAGE") -> BounzyMood.ROCK_HYPE
            titleUpper.contains("BASS") || titleUpper.contains("RHYTHM") -> BounzyMood.DJ_SCRATCH
            titleUpper.contains("TAPE") || titleUpper.contains("ALBUM") -> BounzyMood.VINYL_SPIN_HUG
            else -> BounzyMood.CROWN_CHAMPION
        }
        return traits to mood
    }

    /**
     * Renders a museum-grade 1080x1920 Industrial Editorial BOUNZEBACK '26 story poster PNG.
     * Features:
     * - Matte anodized graphite chassis with fine precision grid & radial archetype phosphor aura
     * - Archetype hero plate with tabular monospace telemetry bar
     * - Top 5 Tracks numbered rack with proportional meter bars
     * - 24-Hour Listening Rhythm bar sparkline
     * - Clean transparent footer featuring custom `BOUNZE!` wordmark + clean `BOUNZY` mascot
     *   silhouette (zero boxy square emblem frame!).
     */
    fun exportStoryPosterPng(context: Context, summary: Bounzeback26Summary): File? = runCatching {
        val w = 1080
        val h = 1920
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = AndroidCanvas(bmp)
        val chassisDark = 0xFF111319.toInt()
        val plateDark = 0xFF171B26.toInt()
        val boneWhite = 0xFFF4F1EA.toInt()
        val mutedInk = 0xFF94A3B8.toInt()
        val accent = summary.auraAccentHex.toInt()
        val accentSoft = (accent and 0x00FFFFFF) or 0x36000000

        // 1. Matte anodized graphite backdrop + soft directional phosphor aura
        c.drawColor(chassisDark)
        val auraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = AndroidRadialGradient(
                w * 0.50f, h * 0.22f, w * 0.78f,
                intArrayOf(accentSoft, 0x00111319),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), auraPaint)

        // Subtle milled studio grid hairlines
        val gridP = Paint().apply { color = 0x10FFFFFF; strokeWidth = 1.6f }
        var gx = 72f
        while (gx < w) { c.drawLine(gx, 0f, gx, h.toFloat(), gridP); gx += 72f }
        var gy = 72f
        while (gy < h) { c.drawLine(0f, gy, w.toFloat(), gy, gridP); gy += 72f }

        // Outer precision chassis frame hairline
        val frameRect = RectF(36f, 36f, w - 36f, h - 36f)
        c.drawRoundRect(
            frameRect, 42f, 42f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x26FFFFFF; style = Paint.Style.STROKE; strokeWidth = 2.5f
            }
        )

        // 2. Top Industrial Stamp Ribbon
        val monoBold = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        val displayBold = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        val cursiveBold = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)

        val stampBg = RectF(72f, 76f, w - 72f, 194f)
        c.drawRoundRect(stampBg, 28f, 28f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = plateDark })
        c.drawRoundRect(
            stampBg, 28f, 28f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; style = Paint.Style.STROKE; strokeWidth = 4f }
        )
        // Accent pill indicator dot
        c.drawCircle(118f, 135f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent })
        c.drawText(
            "BOUNZEBACK '26  ·  REPLAY ARCHIVE",
            148f, 148f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = boneWhite; textSize = 34f; typeface = monoBold }
        )

        // Cursive signature headline above archetype plate
        c.drawText(
            "Your Year in Sound",
            78f, 276f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; textSize = 54f; typeface = cursiveBold }
        )
        c.drawText(
            summary.listenerName.uppercase(Locale.US).take(26),
            78f, 326f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = mutedInk; textSize = 28f; typeface = monoBold }
        )

        // 3. Archetype & Core Telemetry Hero Plate
        val heroRect = RectF(72f, 362f, w - 72f, 804f)
        c.drawRoundRect(heroRect, 34f, 34f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = plateDark })
        c.drawRoundRect(
            heroRect, 34f, 34f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x38FFFFFF; style = Paint.Style.STROKE; strokeWidth = 3f }
        )
        // Top accent bar inside hero plate
        c.drawRoundRect(
            RectF(108f, 396f, 260f, 404f), 4f, 4f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        )

        val monoAccentP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; textSize = 28f; typeface = monoBold }
        val heroTitleP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = boneWhite; textSize = 58f; typeface = displayBold }
        val bodyP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFCBD5E1.toInt(); textSize = 31f; typeface = Typeface.SANS_SERIF }

        c.drawText("AUDIO ARCHETYPE", 108f, 448f, monoAccentP)
        c.drawText(summary.archetypeTitle.take(22), 108f, 524f, heroTitleP)

        // Wrapped archetype subtitle (2 clean lines max)
        val descWords = summary.archetypeDesc.split(" ")
        val line1 = StringBuilder()
        val line2 = StringBuilder()
        for (word in descWords) {
            if (line1.length + word.length < 44) {
                if (line1.isNotEmpty()) line1.append(' ')
                line1.append(word)
            } else {
                if (line2.isNotEmpty()) line2.append(' ')
                line2.append(word)
            }
        }
        c.drawText(line1.toString(), 108f, 578f, bodyP)
        if (line2.isNotEmpty()) c.drawText(line2.toString().take(46), 108f, 618f, bodyP)

        // Hairline divider inside hero plate
        c.drawLine(108f, 654f, w - 108f, 654f, Paint().apply { color = 0x26FFFFFF; strokeWidth = 2f })

        // 4 Tabular Hardware Metric Columns (MINUTES, PLAYS, BPM, LOSSLESS)
        val metrics = listOf(
            "${summary.totalMinutes}" to "MINUTES",
            "${summary.totalPlays}" to "PLAYS",
            "${summary.averageBpm}" to "AVG BPM",
            "${summary.losslessPercent}%" to "HI-RES"
        )
        val colW = (w - 216f) / 4f
        val metricValP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = boneWhite; textSize = 44f; typeface = monoBold }
        val metricLblP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = mutedInk; textSize = 22f; typeface = monoBold }
        metrics.forEachIndexed { idx, (valStr, lblStr) ->
            val mx = 108f + idx * colW
            c.drawText(valStr, mx, 722f, metricValP)
            c.drawText(lblStr, mx, 760f, metricLblP)
        }

        // 4. Top Artist + Top 5 Tracks Studio Rack
        val rackRect = RectF(72f, 838f, w - 72f, 1444f)
        c.drawRoundRect(rackRect, 34f, 34f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = plateDark })
        c.drawRoundRect(
            rackRect, 34f, 34f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; style = Paint.Style.STROKE; strokeWidth = 3f }
        )

        c.drawText("TOP ARTIST  ·  ${summary.topArtistSharePercent}% SHARE", 108f, 898f, monoAccentP)
        c.drawText(
            summary.topArtistName.take(24),
            108f, 956f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = boneWhite; textSize = 46f; typeface = displayBold }
        )
        c.drawLine(108f, 988f, w - 108f, 988f, Paint().apply { color = 0x24FFFFFF; strokeWidth = 2f })

        c.drawText("TOP 5 TRACKS ON REPEAT", 108f, 1038f, monoAccentP)
        val top5 = summary.topTracks.take(5).ifEmpty { listOf("Spin your favorites in BOUNZE!" to 1) }
        val maxPlays = (top5.firstOrNull()?.second ?: 1).coerceAtLeast(1)
        val trackTextP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = boneWhite; textSize = 31f; typeface = displayBold }
        val playCountP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; textSize = 27f; typeface = monoBold; textAlign = Paint.Align.RIGHT }

        top5.forEachIndexed { idx, (label, plays) ->
            val rowY = 1106f + idx * 66f
            c.drawText("0${idx + 1}", 108f, rowY, monoAccentP)
            c.drawText(label.take(30), 170f, rowY, trackTextP)
            c.drawText("${plays}x", w - 108f, rowY, playCountP)

            // Mini proportional progress bar underneath each track
            val barLeft = 170f
            val barRight = w - 108f
            val barW = barRight - barLeft
            val frac = (plays.toFloat() / maxPlays).coerceIn(0.10f, 1f)
            c.drawRoundRect(
                RectF(barLeft, rowY + 12f, barRight, rowY + 20f), 4f, 4f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x22FFFFFF }
            )
            c.drawRoundRect(
                RectF(barLeft, rowY + 12f, barLeft + barW * frac, rowY + 20f), 4f, 4f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = AndroidLinearGradient(barLeft, 0f, barLeft + barW * frac, 0f, accent, boneWhite, Shader.TileMode.CLAMP)
                }
            )
        }

        // 5. Compact 24-Hour Rhythm Telemetry Strip
        val rhythmRect = RectF(72f, 1476f, w - 72f, 1666f)
        c.drawRoundRect(rhythmRect, 28f, 28f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = plateDark })
        c.drawText("24H LISTENING CLOCK  ·  PEAK ${summary.peakHourLabel}", 108f, 1524f, monoAccentP)
        val maxH = (summary.hourlyActivity24.maxOrNull() ?: 1).coerceAtLeast(1)
        val sparkLeft = 108f
        val sparkW = w - 216f
        val barSlot = sparkW / 24f
        val sparkBottom = 1636f
        val sparkMaxH = 88f
        summary.hourlyActivity24.forEachIndexed { hIdx, cnt ->
            val f = (cnt.toFloat() / maxH).coerceIn(0.10f, 1f)
            val bh = sparkMaxH * f
            val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (cnt == maxH) accent else ((accent and 0x00FFFFFF) or 0x70000000)
            }
            c.drawRoundRect(
                RectF(sparkLeft + hIdx * barSlot + 3f, sparkBottom - bh, sparkLeft + (hIdx + 1) * barSlot - 3f, sparkBottom),
                5f, 5f, barPaint
            )
        }

        // 6. Clean Transparent Footer Signature: Typographic `BOUNZE!` Wordmark + Clean `BOUNZY` Silhouette
        // (Zero boxy square icon container!)
        val wordmarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = boneWhite
            textSize = 62f
            typeface = displayBold
            letterSpacing = 0.08f
        }
        c.drawText("BOUNZE", 78f, h - 134f, wordmarkPaint)
        val bounzeWidth = wordmarkPaint.measureText("BOUNZE")
        c.drawText(
            "!",
            78f + bounzeWidth + 2f, h - 134f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; textSize = 64f; typeface = displayBold }
        )
        // Subtle calligraphic swoosh beneath BOUNZE! wordmark
        val swoosh = AndroidPath().apply {
            moveTo(78f, h - 116f)
            cubicTo(175f, h - 126f, 260f, h - 106f, 344f, h - 118f)
        }
        c.drawPath(
            swoosh,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accent; style = Paint.Style.STROKE; strokeWidth = 5f; strokeCap = Paint.Cap.ROUND
            }
        )
        c.drawText(
            "BOUNZEBACK '26  ·  MADE BY MATTHEW CORPUZ",
            78f, h - 78f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = mutedInk; textSize = 24f; typeface = monoBold }
        )

        // Clean floating BOUNZY mascot silhouette (transparent backdrop, organic headphones + friendly smile)
        val mx = w - 204f
        val my = h - 202f
        val silhouetteInk = chassisDark
        // Headphone arc
        c.drawArc(
            RectF(mx - 8f, my - 4f, mx + 104f, my + 82f), 180f, 180f, false,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = boneWhite; style = Paint.Style.STROKE; strokeWidth = 10f; strokeCap = Paint.Cap.ROUND
            }
        )
        // Earcups
        c.drawRoundRect(
            RectF(mx - 16f, my + 36f, mx + 4f, my + 78f), 10f, 10f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        )
        c.drawRoundRect(
            RectF(mx + 92f, my + 36f, mx + 112f, my + 78f), 10f, 10f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        )
        // Organic rounded BOUNZY head silhouette (no square box!)
        c.drawOval(
            RectF(mx + 2f, my + 16f, mx + 94f, my + 102f),
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        )
        // Expressive eyes + happy bounce smile
        c.drawCircle(mx + 33f, my + 52f, 6.2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = silhouetteInk })
        c.drawCircle(mx + 64f, my + 52f, 6.2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = silhouetteInk })
        c.drawCircle(mx + 31f, my + 49.5f, 2.2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = boneWhite })
        c.drawCircle(mx + 62f, my + 49.5f, 2.2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = boneWhite })
        c.drawArc(
            RectF(mx + 33f, my + 58f, mx + 64f, my + 82f), 16f, 148f, false,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = silhouetteInk; style = Paint.Style.STROKE; strokeWidth = 5.5f; strokeCap = Paint.Cap.ROUND
            }
        )

        val dir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.cacheDir
        val outDir = File(dir, "BOUNZE_Bounzeback").apply { mkdirs() }
        val file = File(outDir, "BOUNZEBACK_26_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { fos -> bmp.compress(Bitmap.CompressFormat.PNG, 100, fos) }
        bmp.recycle()
        file
    }.getOrNull()
}

// =================================================================================================
// BUILT-IN 25-SECOND LIVE MUSIC PREVIEW PLAYER (MediaPlayer + AudioAttributes + SAFE CLEANUP)
// =================================================================================================

private enum class PreviewPlayerStatus {
    IDLE,
    PREPARING,
    PLAYING,
    MUTED,
    DEMO_PULSE
}

/**
 * Lifecycle-safe, self-contained 25-second music preview player built on Android [MediaPlayer]
 * and [AudioAttributes]. Automatically resolves local track URIs (`content://` / `file://`) or
 * playable preview streams, jumps into the chorus (~22% offset), fades volume smoothly in & out,
 * and guarantees zero audio leaks on release or lifecycle pause.
 */
@Stable
private class BounzeSlideMusicPreviewController(
    private val context: Context,
    private val scope: CoroutineScope
) {
    companion object {
        private const val PREVIEW_WINDOW_MS = 25_000L
        private const val MAX_PREVIEW_GAIN = 0.84f
    }

    var isMuted by mutableStateOf(false)
        private set
    var status by mutableStateOf(PreviewPlayerStatus.IDLE)
        private set
    var currentTrack by mutableStateOf<TrackEntity?>(null)
        private set
    var previewProgress by mutableFloatStateOf(0f)
        private set
    var previewElapsedSec by mutableIntStateOf(0)
        private set

    private var mediaPlayer: MediaPlayer? = null
    private var fadeAndWindowJob: Job? = null
    private var windowStartPosMs: Int = 0
    private var released = false
    private var pausedByLifecycle = false

    val isActivelySounding: Boolean
        get() = !isMuted && status == PreviewPlayerStatus.PLAYING

    fun playPreviewForTrack(
        track: TrackEntity?,
        fallbackPool: List<TrackEntity> = emptyList(),
        forceRestart: Boolean = false
    ) {
        if (released) return
        if (track == null && fallbackPool.isEmpty()) {
            stopInternal()
            currentTrack = null
            status = if (isMuted) PreviewPlayerStatus.MUTED else PreviewPlayerStatus.DEMO_PULSE
            return
        }

        val target = track ?: fallbackPool.firstOrNull()
        if (!forceRestart && target != null && currentTrack?.id == target.id &&
            (status == PreviewPlayerStatus.PLAYING || status == PreviewPlayerStatus.PREPARING)
        ) {
            return
        }

        currentTrack = target
        previewProgress = 0f
        previewElapsedSec = 0

        if (isMuted) {
            stopInternal()
            status = PreviewPlayerStatus.MUTED
            return
        }

        if (target == null) {
            stopInternal()
            status = PreviewPlayerStatus.DEMO_PULSE
            return
        }

        val nextFallback = fallbackPool.firstOrNull { it.id != target.id }
        prepareAndStart(target, nextFallback)
    }

    private fun prepareAndStart(track: TrackEntity, fallbackTrack: TrackEntity?) {
        stopInternal()
        if (released) return
        val uriStr = track.uriString.trim()
        if (uriStr.isBlank()) {
            if (fallbackTrack != null) {
                currentTrack = fallbackTrack
                prepareAndStart(fallbackTrack, null)
            } else {
                status = PreviewPlayerStatus.DEMO_PULSE
            }
            return
        }

        status = PreviewPlayerStatus.PREPARING
        val mp = MediaPlayer()
        mediaPlayer = mp

        runCatching {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            val parsedUri = Uri.parse(uriStr)
            if (uriStr.startsWith("http://", ignoreCase = true) || uriStr.startsWith("https://", ignoreCase = true)) {
                mp.setDataSource(uriStr)
            } else {
                mp.setDataSource(context.applicationContext, parsedUri)
            }
            mp.isLooping = false
            mp.setVolume(0f, 0f)

            mp.setOnPreparedListener { preparedPlayer ->
                if (released || mediaPlayer !== preparedPlayer || isMuted || pausedByLifecycle) {
                    runCatching { preparedPlayer.release() }
                    return@setOnPreparedListener
                }
                val durMs = runCatching { preparedPlayer.duration }.getOrDefault(0)
                // Jump into chorus hook (~22% into song) if track is long enough
                val hookStart = if (durMs > 62_000) {
                    ((durMs * 0.22f).roundToInt()).coerceAtMost((durMs - 26_000).coerceAtLeast(0))
                } else {
                    0
                }
                windowStartPosMs = hookStart
                if (hookStart > 0) {
                    runCatching { preparedPlayer.seekTo(hookStart) }
                }
                runCatching { preparedPlayer.start() }
                status = PreviewPlayerStatus.PLAYING
                startPreviewWindowLoop(preparedPlayer, durMs)
            }

            mp.setOnCompletionListener { completedPlayer ->
                if (released || mediaPlayer !== completedPlayer || isMuted) return@setOnCompletionListener
                runCatching {
                    completedPlayer.seekTo(windowStartPosMs)
                    completedPlayer.start()
                }
            }

            mp.setOnErrorListener { erroredPlayer, _, _ ->
                if (mediaPlayer === erroredPlayer) {
                    stopInternal()
                    if (fallbackTrack != null && !released) {
                        currentTrack = fallbackTrack
                        prepareAndStart(fallbackTrack, null)
                    } else {
                        status = if (isMuted) PreviewPlayerStatus.MUTED else PreviewPlayerStatus.DEMO_PULSE
                    }
                }
                true
            }

            mp.prepareAsync()
        }.onFailure {
            stopInternal()
            if (fallbackTrack != null && !released) {
                currentTrack = fallbackTrack
                prepareAndStart(fallbackTrack, null)
            } else {
                status = if (isMuted) PreviewPlayerStatus.MUTED else PreviewPlayerStatus.DEMO_PULSE
            }
        }
    }

    private fun startPreviewWindowLoop(player: MediaPlayer, totalDurationMs: Int) {
        fadeAndWindowJob?.cancel()
        fadeAndWindowJob = scope.launch {
            val effectiveWindowMs = if (totalDurationMs in 5_000..24_999) {
                totalDurationMs.toLong()
            } else {
                PREVIEW_WINDOW_MS
            }
            var startedWallMs = System.currentTimeMillis()

            while (isActive && !released && mediaPlayer === player && !isMuted) {
                val elapsed = (System.currentTimeMillis() - startedWallMs).coerceAtLeast(0L)
                val progress = (elapsed.toFloat() / effectiveWindowMs.toFloat()).coerceIn(0f, 1f)
                previewProgress = progress
                previewElapsedSec = (elapsed / 1000L).toInt().coerceAtMost(25)

                // Smooth 650ms fade-in + 1200ms tail fade-out for zero pops/clicks
                val gain = when {
                    elapsed < 650L -> (elapsed / 650f) * MAX_PREVIEW_GAIN
                    elapsed > effectiveWindowMs - 1200L -> {
                        val rem = (effectiveWindowMs - elapsed).coerceAtLeast(0L)
                        (rem / 1200f) * MAX_PREVIEW_GAIN
                    }
                    else -> MAX_PREVIEW_GAIN
                }.coerceIn(0f, MAX_PREVIEW_GAIN)

                runCatching {
                    if (player.isPlaying) {
                        player.setVolume(gain, gain)
                    }
                }

                if (elapsed >= effectiveWindowMs) {
                    runCatching {
                        player.seekTo(windowStartPosMs)
                        if (!player.isPlaying) player.start()
                    }
                    startedWallMs = System.currentTimeMillis()
                    previewProgress = 0f
                }

                delay(60L)
            }
        }
    }

    fun toggleMute(fallbackPool: List<TrackEntity> = emptyList()) {
        if (released) return
        isMuted = !isMuted
        if (isMuted) {
            fadeAndWindowJob?.cancel()
            runCatching {
                mediaPlayer?.setVolume(0f, 0f)
                if (mediaPlayer?.isPlaying == true) mediaPlayer?.pause()
            }
            status = PreviewPlayerStatus.MUTED
        } else {
            val mp = mediaPlayer
            if (mp != null && currentTrack != null) {
                runCatching {
                    mp.start()
                    status = PreviewPlayerStatus.PLAYING
                    startPreviewWindowLoop(mp, mp.duration)
                }.onFailure {
                    playPreviewForTrack(currentTrack, fallbackPool, forceRestart = true)
                }
            } else {
                playPreviewForTrack(currentTrack, fallbackPool, forceRestart = true)
            }
        }
    }

    fun onLifecyclePause() {
        pausedByLifecycle = true
        fadeAndWindowJob?.cancel()
        runCatching {
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.pause()
            }
        }
    }

    fun onLifecycleResume(fallbackPool: List<TrackEntity>) {
        if (!pausedByLifecycle || released) return
        pausedByLifecycle = false
        if (!isMuted) {
            val mp = mediaPlayer
            if (mp != null) {
                runCatching {
                    mp.start()
                    status = PreviewPlayerStatus.PLAYING
                    startPreviewWindowLoop(mp, mp.duration)
                }.onFailure {
                    playPreviewForTrack(currentTrack, fallbackPool, forceRestart = true)
                }
            } else if (currentTrack != null) {
                playPreviewForTrack(currentTrack, fallbackPool, forceRestart = true)
            }
        }
    }

    fun pauseForSubStudio() {
        fadeAndWindowJob?.cancel()
        runCatching {
            if (mediaPlayer?.isPlaying == true) mediaPlayer?.pause()
        }
    }

    fun resumeFromSubStudio(fallbackPool: List<TrackEntity>) {
        if (!isMuted && !released) {
            val mp = mediaPlayer
            if (mp != null) {
                runCatching {
                    mp.start()
                    status = PreviewPlayerStatus.PLAYING
                    startPreviewWindowLoop(mp, mp.duration)
                }.onFailure {
                    playPreviewForTrack(currentTrack, fallbackPool, forceRestart = true)
                }
            }
        }
    }

    private fun stopInternal() {
        fadeAndWindowJob?.cancel()
        fadeAndWindowJob = null
        val mp = mediaPlayer
        mediaPlayer = null
        if (mp != null) {
            runCatching {
                if (mp.isPlaying) mp.stop()
            }
            runCatching { mp.reset() }
            runCatching { mp.release() }
        }
    }

    fun release() {
        released = true
        stopInternal()
        status = PreviewPlayerStatus.IDLE
    }
}

// =================================================================================================
// MAIN UNIFIED BOUNZEBACK '26 + REPLAY DELUXE DIALOG
// =================================================================================================

private enum class BounzebackViewMode {
    STORY_DECK,
    REPLAY_ARCHIVE
}

@Composable
fun BounzeBounzeback26DeluxeDialog(
    listenerName: String,
    tracks: List<TrackEntity>,
    events: List<ListeningEventEntity>,
    onShowToast: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val tokens = LocalOrngTokens.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val audioTelemetry by AudioAnalysisBus.telemetry.collectAsState()

    val richModel = remember(listenerName, tracks.size, events.size) {
        BounzeBounzeback26AnalyticsEngine.computeRichDeckModel(listenerName, tracks, events)
    }
    val summary = richModel.summary

    val totalSlides = 10
    var viewMode by remember { mutableStateOf(BounzebackViewMode.STORY_DECK) }
    var slideIdx by remember { mutableIntStateOf(0) }
    var slideDirection by remember { mutableIntStateOf(1) }
    var transitionNonce by remember { mutableIntStateOf(0) }
    var confettiNonce by remember { mutableIntStateOf(0) }
    var autoAdvanceEnabled by remember { mutableStateOf(false) }
    var showShareStudio by remember { mutableStateOf(false) }
    var isExportingPng by remember { mutableStateOf(false) }
    var selectedClockHour by remember { mutableStateOf<Int?>(null) }

    val waterSplashState = rememberBounzeWaterSplashState()
    val previewController = remember { BounzeSlideMusicPreviewController(context, scope) }

    // Strict lifecycle & composition disposal so MediaPlayer NEVER leaks audio!
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> previewController.onLifecyclePause()
                Lifecycle.Event.ON_RESUME -> previewController.onLifecycleResume(richModel.playablePool)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            previewController.release()
        }
    }

    // Pause preview while user is inside the 6-style Poster Studio, resume cleanly on return
    LaunchedEffect(showShareStudio) {
        if (showShareStudio) {
            previewController.pauseForSubStudio()
        } else {
            previewController.resumeFromSubStudio(richModel.playablePool)
        }
    }

    val slideAccents = remember(tokens.palette.accent, summary.auraAccentHex) {
        listOf(
            tokens.palette.accent,
            Color(0xFF38BDF8),
            Color(summary.auraAccentHex),
            Color(0xFFF472B6),
            Color(0xFF34D399),
            Color(0xFFFBBF24),
            Color(0xFFFB7185),
            Color(0xFF2DD4BF),
            Color(0xFF818CF8),
            tokens.palette.accent
        )
    }
    val accent = slideAccents[slideIdx % slideAccents.size]

    // Auto-switch the 25-second preview track whenever the story slide changes
    LaunchedEffect(slideIdx, viewMode, showShareStudio) {
        if (!showShareStudio && viewMode == BounzebackViewMode.STORY_DECK) {
            val slideTrack = richModel.slideTracks.getOrNull(slideIdx)
            previewController.playPreviewForTrack(slideTrack, richModel.playablePool)
            // Milestone confetti celebrations on Overture, Persona, Top Artist, and Encore finale!
            if (slideIdx == 0 || slideIdx == 2 || slideIdx == 3 || slideIdx == 9) {
                confettiNonce++
            }
        }
    }

    // Optional auto-advance story timer (9.5 seconds per slide when enabled)
    val slideTimerAnim = remember(slideIdx, autoAdvanceEnabled, viewMode, showShareStudio) { Animatable(0f) }
    LaunchedEffect(slideIdx, autoAdvanceEnabled, viewMode, showShareStudio) {
        if (autoAdvanceEnabled && viewMode == BounzebackViewMode.STORY_DECK && !showShareStudio) {
            slideTimerAnim.snapTo(0f)
            slideTimerAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 9500, easing = FastOutSlowInEasing)
            )
            if (slideIdx < totalSlides - 1) {
                slideDirection = 1
                slideIdx++
                transitionNonce++
                waterSplashState.triggerSplash(Offset(0.84f, 0.50f), intensity = 1.0f, tintOverride = slideAccents[slideIdx])
            } else {
                autoAdvanceEnabled = false
            }
        } else {
            slideTimerAnim.snapTo(1f)
        }
    }

    fun navigateToSlide(targetIndex: Int, originNorm: Offset = Offset(0.5f, 0.5f)) {
        val clamped = targetIndex.coerceIn(0, totalSlides - 1)
        if (clamped == slideIdx) return
        slideDirection = if (clamped > slideIdx) 1 else -1
        slideIdx = clamped
        transitionNonce++
        runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
        waterSplashState.triggerSplash(
            normalizedOrigin = originNorm,
            intensity = 1.06f,
            tintOverride = slideAccents[clamped % slideAccents.size]
        )
    }

    fun exportDirect1080pPoster() {
        if (isExportingPng) return
        isExportingPng = true
        scope.launch {
            val savedFile = withContext(Dispatchers.IO) {
                BounzeBounzeback26AnalyticsEngine.exportStoryPosterPng(context, summary)
            }
            isExportingPng = false
            if (savedFile != null) {
                confettiNonce++
                waterSplashState.triggerSplash(Offset(0.5f, 0.78f), intensity = 1.25f, tintOverride = accent)
                onShowToast("Saved 1080×1920 BOUNZEBACK '26 poster: ${savedFile.name}")
            } else {
                onShowToast("Could not export poster PNG — check storage permissions")
            }
        }
    }

    val liveBeatPulse = if (audioTelemetry.beatPulse > 0.05f) {
        audioTelemetry.beatPulse
    } else if (previewController.isActivelySounding) {
        0.38f
    } else {
        0f
    }

    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = false) {
        if (showShareStudio) {
            BounzeBounzebackSharePosterStudio(
                summary = summary,
                topArtistCoverUrls = richModel.topCoverUrls,
                onShowToast = onShowToast,
                onClose = { showShareStudio = false },
                modifier = Modifier.fillMaxSize()
            )
            return@BounzeFullBleedDialog
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0E1017))
        ) {
            // Subtle single-accent ambient hardware chassis wash
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.20f),
                            accent.copy(alpha = 0.06f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.26f),
                        radius = size.maxDimension * 0.65f
                    ),
                    radius = size.maxDimension * 0.65f,
                    center = Offset(size.width * 0.5f, size.height * 0.26f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                // 1. Segmented Story Progress Rail (interactive tap-to-jump)
                if (viewMode == BounzebackViewMode.STORY_DECK) {
                    BounzeStoryProgressRail(
                        totalSlides = totalSlides,
                        currentIndex = slideIdx,
                        currentSlideProgress = slideTimerAnim.value,
                        accentColor = accent,
                        onSelectSlide = { idx ->
                            val fracX = (idx + 0.5f) / totalSlides.toFloat()
                            navigateToSlide(idx, Offset(fracX, 0.14f))
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                }

                // 2. Top Industrial HUD: Mode Switch + Floating Live Music On / Mute Pill + Close
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Unified Story / Replay Mode Toggle
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFF171B26))
                            .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                            .padding(3.dp)
                    ) {
                        BounzebackHudModeChip(
                            label = "STORY",
                            selected = viewMode == BounzebackViewMode.STORY_DECK,
                            accentColor = accent,
                            monoFont = tokens.monoFont,
                            onClick = {
                                viewMode = BounzebackViewMode.STORY_DECK
                                waterSplashState.triggerSplash(Offset(0.18f, 0.12f), 0.78f, accent)
                            }
                        )
                        BounzebackHudModeChip(
                            label = "REPLAY",
                            selected = viewMode == BounzebackViewMode.REPLAY_ARCHIVE,
                            accentColor = accent,
                            monoFont = tokens.monoFont,
                            onClick = {
                                viewMode = BounzebackViewMode.REPLAY_ARCHIVE
                                waterSplashState.triggerSplash(Offset(0.32f, 0.12f), 0.78f, accent)
                            }
                        )
                    }

                    // Live Built-In Music Preview Floating Pill (`Music On / Mute` + Live EQ + 25s Ring)
                    BounzeFloatingMusicPreviewPill(
                        controller = previewController,
                        accentColor = accent,
                        bpm = previewController.currentTrack?.bpm?.takeIf { it in 55..200 } ?: summary.averageBpm,
                        monoFont = tokens.monoFont,
                        onToggleMute = {
                            previewController.toggleMute(richModel.playablePool)
                            runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                            waterSplashState.triggerSplash(Offset(0.68f, 0.10f), 0.72f, accent)
                        },
                        modifier = Modifier.weight(1f)
                    )

                    // Close Button
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .bounzeSpringPress()
                            .clip(CircleShape)
                            .background(Color(0xFF171B26))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                            .clickable {
                                previewController.release()
                                onDismiss()
                            }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = Color(0xFFF4F1EA),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // 3. Main Stage: Either 10-Slide Animated Story Deck OR Unified Replay Hub
                if (viewMode == BounzebackViewMode.STORY_DECK) {
                    var dragAccumPx by remember { mutableFloatStateOf(0f) }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(26.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF151926), Color(0xFF10131E))
                                )
                            )
                            .border(1.2.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(26.dp))
                            .pointerInput(slideIdx) {
                                detectHorizontalDragGestures(
                                    onDragStart = { dragAccumPx = 0f },
                                    onHorizontalDrag = { _, dragAmount -> dragAccumPx += dragAmount },
                                    onDragEnd = {
                                        if (dragAccumPx < -64f && slideIdx < totalSlides - 1) {
                                            navigateToSlide(slideIdx + 1, Offset(0.86f, 0.50f))
                                        } else if (dragAccumPx > 64f && slideIdx > 0) {
                                            navigateToSlide(slideIdx - 1, Offset(0.14f, 0.50f))
                                        }
                                        dragAccumPx = 0f
                                    }
                                )
                            }
                    ) {
                        // Layer A: Subtle 60fps floating studio objects backdrop
                        BounzeFloatingStudioObjectsOverlay(
                            accentColor = accent,
                            secondaryColor = Color(0xFFF4F1EA),
                            particleCount = 11,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Layer B: Top slide counter & auto-play pill strip inside the deck
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .align(Alignment.TopCenter)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color(0xCC10131C))
                                    .border(1.dp, accent.copy(alpha = 0.38f), CircleShape)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "BOUNZEBACK '26 · ${slideIdx + 1}/$totalSlides",
                                    color = Color(0xFFF4F1EA),
                                    fontFamily = tokens.monoFont,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .bounzeSpringPress()
                                    .clip(CircleShape)
                                    .background(if (autoAdvanceEnabled) accent else Color(0xCC10131C))
                                    .border(1.dp, if (autoAdvanceEnabled) accent else Color.White.copy(alpha = 0.16f), CircleShape)
                                    .clickable { autoAdvanceEnabled = !autoAdvanceEnabled }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = if (autoAdvanceEnabled) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = if (autoAdvanceEnabled) Color(0xFF111319) else Color(0xFFF4F1EA),
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = if (autoAdvanceEnabled) "AUTO ON" else "AUTO",
                                    color = if (autoAdvanceEnabled) Color(0xFF111319) else Color(0xFFF4F1EA),
                                    fontFamily = tokens.monoFont,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Layer C: Animated Musical Story Slide Body
                        AnimatedContent(
                            targetState = slideIdx,
                            transitionSpec = {
                                val dir = if (targetState >= initialState) 1 else -1
                                (fadeIn(tween(320)) +
                                    slideInHorizontally(tween(380, easing = FastOutSlowInEasing)) { fullW -> dir * (fullW / 5) } +
                                    scaleIn(tween(360), initialScale = 0.96f)) togetherWith
                                    (fadeOut(tween(240)) +
                                        slideOutHorizontally(tween(300)) { fullW -> -dir * (fullW / 6) } +
                                        scaleOut(tween(240), targetScale = 0.97f))
                            },
                            label = "bounzeback_unified_slide",
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = 42.dp, bottom = 14.dp, start = 18.dp, end = 18.dp)
                        ) { idx ->
                            BounzebackDeluxeSlideStage(
                                idx = idx,
                                model = richModel,
                                accent = accent,
                                isMusicPlaying = previewController.isActivelySounding,
                                activePreviewTrackId = previewController.currentTrack?.id,
                                beatPulse = liveBeatPulse,
                                selectedClockHour = selectedClockHour,
                                onSelectClockHour = { hr ->
                                    selectedClockHour = hr
                                    waterSplashState.triggerSplash(Offset(0.5f, 0.54f), 0.72f, accent)
                                },
                                onPreviewTrack = { track ->
                                    previewController.playPreviewForTrack(track, richModel.playablePool, forceRestart = true)
                                    waterSplashState.triggerSplash(Offset(0.5f, 0.52f), 0.85f, accent)
                                    onShowToast("25s Preview: ${track.title}")
                                },
                                onExportDirectPng = { exportDirect1080pPoster() },
                                isExportingPng = isExportingPng,
                                onOpenShareStudio = { showShareStudio = true },
                                onRestartDeck = { navigateToSlide(0, Offset(0.5f, 0.5f)) }
                            )
                        }

                        // Layer D: Playful Liquid Transition Wave Curtain + Water-Splash Ripples + Confetti
                        BounzeLiquidTransitionCurtain(
                            transitionNonce = transitionNonce,
                            direction = slideDirection,
                            accentColor = accent,
                            modifier = Modifier.fillMaxSize()
                        )
                        BounzeWaterSplashRippleOverlay(
                            accentColor = accent,
                            secondaryColor = Color(0xFF38BDF8),
                            splashState = waterSplashState,
                            beatPulse = liveBeatPulse,
                            modifier = Modifier.fillMaxSize()
                        )
                        BounzeConfettiSparkleCelebrationCanvas(
                            accentColor = accent,
                            secondaryColor = Color(0xFFF472B6),
                            tertiaryColor = Color(0xFF38BDF8),
                            burstNonce = confettiNonce,
                            ambientMode = slideIdx == 9,
                            beatPulse = liveBeatPulse,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    // 4. Bottom Hardware Deck Transport Bar
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .bounzeSpringPress(enabled = slideIdx > 0)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF171B26))
                                .border(
                                    1.4.dp,
                                    if (slideIdx > 0) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f),
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable(enabled = slideIdx > 0) {
                                    navigateToSlide(slideIdx - 1, Offset(0.16f, 0.56f))
                                }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = "Previous slide",
                                tint = if (slideIdx > 0) Color(0xFFF4F1EA) else Color(0xFF475569)
                            )
                        }

                        // Direct 1080p PNG Quick-Export button
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .bounzeSpringPress(enabled = !isExportingPng)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF171B26))
                                .border(1.4.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                .clickable(enabled = !isExportingPng) { exportDirect1080pPoster() }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = "Save 1080p Poster PNG",
                                tint = accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Primary Share Poster Studio CTA
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .bounzeSpringPress()
                                .clip(RoundedCornerShape(14.dp))
                                .background(accent)
                                .border(1.6.dp, Color(0xFF111319), RoundedCornerShape(14.dp))
                                .clickable { showShareStudio = true }
                                .padding(horizontal = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = Color(0xFF111319),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "POSTER STUDIO (6 STYLES)",
                                color = Color(0xFF111319),
                                fontFamily = tokens.monoFont,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .bounzeSpringPress()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF171B26))
                                .border(1.4.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
                                .clickable {
                                    val next = (slideIdx + 1) % totalSlides
                                    navigateToSlide(next, Offset(0.84f, 0.56f))
                                }
                        ) {
                            Icon(
                                imageVector = if (slideIdx == totalSlides - 1) Icons.Rounded.Replay else Icons.Rounded.ChevronRight,
                                contentDescription = "Next slide",
                                tint = Color(0xFFF4F1EA)
                            )
                        }
                    }
                } else {
                    // UNIFIED REPLAY ARCHIVE HUB (deep scrollable interactive dashboard + instant track previews)
                    BounzebackUnifiedReplayArchiveView(
                        model = richModel,
                        accent = accent,
                        isMusicPlaying = previewController.isActivelySounding,
                        activePreviewTrackId = previewController.currentTrack?.id,
                        onPreviewTrack = { track ->
                            previewController.playPreviewForTrack(track, richModel.playablePool, forceRestart = true)
                            onShowToast("25s Preview: ${track.title}")
                        },
                        onLaunchStoryAtSlide = { targetSlide ->
                            viewMode = BounzebackViewMode.STORY_DECK
                            navigateToSlide(targetSlide, Offset(0.5f, 0.5f))
                        },
                        onExportDirectPng = { exportDirect1080pPoster() },
                        isExportingPng = isExportingPng,
                        onOpenShareStudio = { showShareStudio = true },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }
            }
        }
    }
}

// =================================================================================================
// FLOATING HUD MODE CHIP & LIVE MUSIC PREVIEW PILL
// =================================================================================================

@Composable
private fun BounzebackHudModeChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    monoFont: FontFamily,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .bounzeSpringPress(pressedScale = 0.92f)
            .clip(CircleShape)
            .background(if (selected) accentColor else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            color = if (selected) Color(0xFF111319) else Color(0xFF94A3B8),
            fontFamily = monoFont,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BounzeFloatingMusicPreviewPill(
    controller: BounzeSlideMusicPreviewController,
    accentColor: Color,
    bpm: Int,
    monoFont: FontFamily,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isOn = !controller.isMuted
    val isPlaying = controller.isActivelySounding
    val trackTitle = controller.currentTrack?.title?.takeIf { it.isNotBlank() }

    val statusLabel = when {
        controller.isMuted -> "MUTED · TAP ON"
        controller.status == PreviewPlayerStatus.PREPARING -> "LOADING PREVIEW..."
        controller.status == PreviewPlayerStatus.PLAYING && trackTitle != null -> "ON · $trackTitle"
        controller.status == PreviewPlayerStatus.DEMO_PULSE -> "MUSIC ON · SILENT"
        else -> "MUSIC ON"
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        modifier = modifier
            .height(36.dp)
            .bounzeSpringPress(pressedScale = 0.94f)
            .clip(CircleShape)
            .background(Color(0xFF171B26))
            .border(
                1.1.dp,
                if (isPlaying) accentColor.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.16f),
                CircleShape
            )
            .clickable(onClick = onToggleMute)
            .padding(horizontal = 8.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(22.dp)) {
            BounzeAudioPreviewProgressRing(
                progress = controller.previewProgress,
                isPlaying = isPlaying,
                accentColor = accentColor,
                size = 22.dp
            )
            Icon(
                imageVector = if (isOn) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                contentDescription = if (isOn) "Mute preview" else "Enable preview",
                tint = if (isOn) accentColor else Color(0xFF94A3B8),
                modifier = Modifier.size(12.dp)
            )
        }

        if (isOn) {
            BounzeBeatSyncedEqualizerBars(
                isPlaying = isPlaying,
                accentColor = accentColor,
                secondaryColor = Color(0xFFF4F1EA),
                barCount = 5,
                bpm = bpm,
                height = 14.dp,
                showPeakCaps = false,
                modifier = Modifier.width(22.dp)
            )
        }

        Text(
            text = statusLabel,
            color = if (isOn) Color(0xFFF4F1EA) else Color(0xFF94A3B8),
            fontFamily = monoFont,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

// =================================================================================================
// 10-SLIDE DELUXE MUSICAL STORY STAGE
// =================================================================================================

@Composable
private fun BounzebackDeluxeSlideStage(
    idx: Int,
    model: BounzeBounzeback26AnalyticsEngine.Bounzeback26RichDeckModel,
    accent: Color,
    isMusicPlaying: Boolean,
    activePreviewTrackId: String?,
    beatPulse: Float,
    selectedClockHour: Int?,
    onSelectClockHour: (Int) -> Unit,
    onPreviewTrack: (TrackEntity) -> Unit,
    onExportDirectPng: () -> Unit,
    isExportingPng: Boolean,
    onOpenShareStudio: () -> Unit,
    onRestartDeck: () -> Unit
) {
    val summary = model.summary
    val cursiveSpec = remember(idx) {
        when (idx) {
            0 -> Triple("Bounzeback", "2026 MUSICAL EDITION", BounzeCursiveFlourishStyle.FOUNTAIN_RIBBON)
            1 -> Triple("Time in Sound", "EVERY MINUTE ACCOUNTED FOR", BounzeCursiveFlourishStyle.HARMONIC_WAVE)
            2 -> Triple("Your Persona", "SONIC ARCHETYPE DOSSIER", BounzeCursiveFlourishStyle.CROWN_ACCENT)
            3 -> Triple("Top Artist", "YOUR #1 SOUNDTRACK OBSESSION", BounzeCursiveFlourishStyle.LOOP_SIGNATURE)
            4 -> Triple("On Repeat", "TAP ANY TRACK FOR 25S PREVIEW", BounzeCursiveFlourishStyle.DOUBLE_SWASH)
            5 -> Triple("Peak Hours", "24-HOUR LISTENING CHRONOGRAPH", BounzeCursiveFlourishStyle.HARMONIC_WAVE)
            6 -> Triple("Soundscape", "GENRES & MONTHLY ARC", BounzeCursiveFlourishStyle.FOUNTAIN_RIBBON)
            7 -> Triple("Hi-Res Fidelity", "STUDIO SIGNAL & CODEC RACK", BounzeCursiveFlourishStyle.DOUBLE_SWASH)
            8 -> Triple("Sonic Tempo", "HEARTBEAT & GROOVE METER", BounzeCursiveFlourishStyle.LOOP_SIGNATURE)
            else -> Triple("Encore '26", "READY TO PRESS & SHARE", BounzeCursiveFlourishStyle.CROWN_ACCENT)
        }
    }

    Column(
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        BounzeAnimatedCursiveHeadline(
            text = cursiveSpec.first,
            accentColor = accent,
            inkColor = Color(0xFFF4F1EA),
            subCaption = cursiveSpec.second,
            fontSizeSp = if (idx == 0 || idx == 9) 46f else 40f,
            flourishStyle = cursiveSpec.third,
            playTriggerKey = idx,
            beatPulse = beatPulse
        )

        Spacer(Modifier.height(10.dp))

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (idx) {
                0 -> Slide0OvertureVinylStage(model = model, accent = accent, isMusicPlaying = isMusicPlaying)
                1 -> Slide1TimeInSoundStage(model = model, accent = accent)
                2 -> Slide2ArchetypePosterStage(model = model, accent = accent)
                3 -> Slide3TopArtistSpotlightStage(
                    model = model,
                    accent = accent,
                    activePreviewTrackId = activePreviewTrackId,
                    onPreviewTrack = onPreviewTrack
                )
                4 -> Slide4TopTracksCountdownStage(
                    model = model,
                    accent = accent,
                    isMusicPlaying = isMusicPlaying,
                    activePreviewTrackId = activePreviewTrackId,
                    onPreviewTrack = onPreviewTrack
                )
                5 -> Slide5ListeningRhythmClockStage(
                    model = model,
                    accent = accent,
                    selectedHour = selectedClockHour,
                    onSelectHour = onSelectClockHour
                )
                6 -> Slide6GenreAndMonthlyPaletteStage(model = model, accent = accent)
                7 -> Slide7HiResFidelityStage(model = model, accent = accent)
                8 -> Slide8SonicTempoStage(model = model, accent = accent, isMusicPlaying = isMusicPlaying)
                else -> Slide9EncoreExportStage(
                    model = model,
                    accent = accent,
                    isExportingPng = isExportingPng,
                    onExportDirectPng = onExportDirectPng,
                    onOpenShareStudio = onOpenShareStudio,
                    onRestartDeck = onRestartDeck
                )
            }
        }
    }
}

// --- SLIDE 0: OVERTURE & KINETIC VINYL STACK REVEAL ---
@Composable
private fun Slide0OvertureVinylStage(
    model: BounzeBounzeback26AnalyticsEngine.Bounzeback26RichDeckModel,
    accent: Color,
    isMusicPlaying: Boolean
) {
    val tokens = LocalOrngTokens.current
    val summary = model.summary

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize()
    ) {
        BounzeVinylCoverStackReveal(
            coverUrls = model.topCoverUrls,
            accentColor = accent,
            isPlaying = isMusicPlaying,
            centerLabelText = "VOL. 26",
            size = 178.dp
        )

        Spacer(Modifier.height(14.dp))

        // Listener hardware nameplate
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF1A1F2E))
                .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            BounzeInteractiveMascotStageCompanion(
                defaultMood = BounzyMood.CELEBRATE,
                accentColor = accent,
                secondaryColor = Color(0xFFF4F1EA),
                size = 42.dp
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "LISTENER ARCHIVE",
                    color = accent,
                    fontFamily = tokens.monoFont,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = summary.listenerName,
                    color = Color(0xFFF4F1EA),
                    fontFamily = tokens.displayFont,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        BounzeHarmonicWaveDivider(accentColor = accent, isAnimated = true)
        Spacer(Modifier.height(10.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            HardwareCompactStatPill(
                label = "MINUTES",
                value = "${summary.totalMinutes}",
                accent = accent,
                monoFont = tokens.monoFont,
                modifier = Modifier.weight(1f)
            )
            HardwareCompactStatPill(
                label = "ARTISTS",
                value = "${summary.uniqueArtists}",
                accent = accent,
                monoFont = tokens.monoFont,
                modifier = Modifier.weight(1f)
            )
            HardwareCompactStatPill(
                label = "STREAK",
                value = "${model.longestStreakDays}D",
                accent = accent,
                monoFont = tokens.monoFont,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

// --- SLIDE 1: TIME IN SOUND (ANIMATED ODOMETER COUNTERS) ---
@Composable
private fun Slide1TimeInSoundStage(
    model: BounzeBounzeback26AnalyticsEngine.Bounzeback26RichDeckModel,
    accent: Color
) {
    val tokens = LocalOrngTokens.current
    val summary = model.summary
    val totalHours = (summary.totalMinutes / 60f)
    val albumsWorth = (summary.totalMinutes / 42L).coerceAtLeast(1L)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize()
    ) {
        // Recessed hardware odometer display window
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF0D1018))
                .border(1.2.dp, accent.copy(alpha = 0.48f), RoundedCornerShape(22.dp))
                .padding(vertical = 20.dp, horizontal = 16.dp)
        ) {
            Text(
                text = "TOTAL MINUTES SPUN IN 2026",
                color = accent,
                fontFamily = tokens.monoFont,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            BounzeKineticOdometerCounter(
                targetValue = summary.totalMinutes,
                accentColor = accent,
                textColor = Color(0xFFF4F1EA),
                fontFamily = tokens.monoFont,
                fontSizeSp = 56f,
                suffix = "MIN",
                triggerKey = "slide1_min_${summary.totalMinutes}"
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = String.format(Locale.US, "≈ %.1f HOURS  ·  %d FULL ALBUMS", totalHours, albumsWorth),
                color = Color(0xFF94A3B8),
                fontFamily = tokens.monoFont,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.height(14.dp))

        // Secondary twin odometer readouts
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF1A1F2E))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
                    .padding(vertical = 14.dp, horizontal = 10.dp)
            ) {
                BounzeKineticOdometerCounter(
                    targetValue = summary.totalPlays.toLong(),
                    accentColor = accent,
                    textColor = Color(0xFFF4F1EA),
                    fontFamily = tokens.monoFont,
                    fontSizeSp = 30f,
                    durationMs = 950,
                    triggerKey = "slide1_plays_${summary.totalPlays}"
                )
                Text(
                    text = "TOTAL PLAYS",
                    color = Color(0xFF94A3B8),
                    fontFamily = tokens.monoFont,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF1A1F2E))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
                    .padding(vertical = 14.dp, horizontal = 10.dp)
            ) {
                BounzeKineticOdometerCounter(
                    targetValue = summary.uniqueArtists.toLong(),
                    accentColor = accent,
                    textColor = Color(0xFFF4F1EA),
                    fontFamily = tokens.monoFont,
                    fontSizeSp = 30f,
                    durationMs = 1020,
                    triggerKey = "slide1_art_${summary.uniqueArtists}"
                )
                Text(
                    text = "UNIQUE ARTISTS",
                    color = Color(0xFF94A3B8),
                    fontFamily = tokens.monoFont,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            HardwareCompactStatPill(
                label = "ACTIVE DAYS",
                value = "${model.activeDaysCount}",
                accent = accent,
                monoFont = tokens.monoFont,
                modifier = Modifier.weight(1f)
            )
            HardwareCompactStatPill(
                label = "PEAK MONTH",
                value = model.peakMonthLabel,
                accent = accent,
                monoFont = tokens.monoFont,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

// --- SLIDE 2: MUSICAL PERSONALITY ARCHETYPE POSTER ---
@Composable
private fun Slide2ArchetypePosterStage(
    model: BounzeBounzeback26AnalyticsEngine.Bounzeback26RichDeckModel,
    accent: Color
) {
    val tokens = LocalOrngTokens.current
    val summary = model.summary

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFF10131D))
            .border(1.4.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(24.dp))
            .padding(horizontal = 18.dp, vertical = 18.dp)
    ) {
        // Custom Geometric Archetype Emblem + Interactive BOUNZY companion
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(116.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension * 0.48f
                val c = Offset(size.width * 0.5f, size.height * 0.5f)
                // Precision orbital rings
                drawCircle(
                    color = accent.copy(alpha = 0.22f),
                    radius = r,
                    center = c,
                    style = Stroke(width = 1.6.dp.toPx())
                )
                drawCircle(
                    color = accent.copy(alpha = 0.50f),
                    radius = r * 0.78f,
                    center = c,
                    style = Stroke(width = 1.2.dp.toPx())
                )
                // 6-vertex sacred geometry prism frame
                val hex = Path()
                for (k in 0 until 6) {
                    val ang = ((k * 60f - 90f) * PI / 180.0).toFloat()
                    val px = c.x + cos(ang) * r * 0.92f
                    val py = c.y + sin(ang) * r * 0.92f
                    if (k == 0) hex.moveTo(px, py) else hex.lineTo(px, py)
                }
                hex.close()
                drawPath(hex, color = accent.copy(alpha = 0.36f), style = Stroke(width = 1.5.dp.toPx(), join = StrokeJoin.Round))
            }
            BounzeInteractiveMascotStageCompanion(
                defaultMood = model.archetypeMascotMood,
                accentColor = accent,
                secondaryColor = Color(0xFFF4F1EA),
                size = 66.dp
            )
        }

        Spacer(Modifier.height(10.dp))

        Text(
            text = "LISTENING ARCHETYPE",
            color = accent,
            fontFamily = tokens.monoFont,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = summary.archetypeTitle,
            color = Color(0xFFF4F1EA),
            fontFamily = tokens.displayFont,
            fontSize = 27.sp,
            lineHeight = 31.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = summary.archetypeDesc,
            color = Color(0xFFCBD5E1),
            fontSize = 13.5.sp,
            lineHeight = 19.sp,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(Modifier.height(14.dp))

        // Trait pills (strict single-line hygiene)
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            modifier = Modifier.fillMaxWidth()
        ) {
            model.archetypeTraits.forEach { trait ->
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.14f))
                        .border(1.dp, accent.copy(alpha = 0.45f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = trait,
                        color = Color(0xFFF4F1EA),
                        fontFamily = tokens.monoFont,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// --- SLIDE 3: TOP ARTIST SPOTLIGHT + TOP 5 ARTISTS LADDER ---
@Composable
private fun Slide3TopArtistSpotlightStage(
    model: BounzeBounzeback26AnalyticsEngine.Bounzeback26RichDeckModel,
    accent: Color,
    activePreviewTrackId: String?,
    onPreviewTrack: (TrackEntity) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val summary = model.summary
    val lead = model.topArtists.firstOrNull()

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize()
    ) {
        // Spotlight Hero Plate for #1 Artist
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .bounzeSpringPress(enabled = lead?.signatureTrack != null)
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF10131D))
                .border(1.3.dp, accent.copy(alpha = 0.52f), RoundedCornerShape(22.dp))
                .clickable(enabled = lead?.signatureTrack != null) {
                    lead?.signatureTrack?.let(onPreviewTrack)
                }
                .padding(14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1D2232))
                    .border(2.dp, accent, CircleShape)
            ) {
                if (!lead?.coverUri.isNullOrBlank()) {
                    AsyncImage(
                        model = lead?.coverUri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Album,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "#1 ARTIST · ${summary.topArtistSharePercent}% OF YOUR YEAR",
                    color = accent,
                    fontFamily = tokens.monoFont,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = summary.topArtistName,
                    color = Color(0xFFF4F1EA),
                    fontFamily = tokens.displayFont,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${summary.topArtistPlays} PLAYS  ·  ${lead?.minutes ?: (summary.totalMinutes / 4).coerceAtLeast(1)} MIN",
                    color = Color(0xFF94A3B8),
                    fontFamily = tokens.monoFont,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Top 5 Artists Compact Podium Ladder
        Column(
            verticalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            val runners = model.topArtists.drop(1).take(4)
            if (runners.isEmpty()) {
                Text(
                    text = "Spin more artists to expand your Top 5 leaderboard",
                    color = Color(0xFF94A3B8),
                    fontFamily = tokens.monoFont,
                    fontSize = 10.5.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                )
            } else {
                runners.forEach { artist ->
                    val isSelected = artist.signatureTrack?.id != null && artist.signatureTrack.id == activePreviewTrackId
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .bounzeSpringPress(enabled = artist.signatureTrack != null)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSelected) accent.copy(alpha = 0.16f) else Color(0xFF1A1F2E))
                            .border(
                                1.dp,
                                if (isSelected) accent else Color.White.copy(alpha = 0.10f),
                                RoundedCornerShape(14.dp)
                            )
                            .clickable(enabled = artist.signatureTrack != null) {
                                artist.signatureTrack?.let(onPreviewTrack)
                            }
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = "0${artist.rank}",
                            color = accent,
                            fontFamily = tokens.monoFont,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = artist.name,
                            color = Color(0xFFF4F1EA),
                            fontFamily = tokens.displayFont,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${artist.plays}x",
                            color = accent,
                            fontFamily = tokens.monoFont,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

// --- SLIDE 4: TOP 5 TRACKS INTERACTIVE PREVIEW RACK ---
@Composable
private fun Slide4TopTracksCountdownStage(
    model: BounzeBounzeback26AnalyticsEngine.Bounzeback26RichDeckModel,
    accent: Color,
    isMusicPlaying: Boolean,
    activePreviewTrackId: String?,
    onPreviewTrack: (TrackEntity) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val tracks = model.topTracks.take(5)

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        modifier = Modifier.fillMaxSize()
    ) {
        if (tracks.isEmpty()) {
            Text(
                text = "Spin tracks in BOUNZE! to populate your Top 5 countdown",
                color = Color(0xFF94A3B8),
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            tracks.forEach { item ->
                val isPlayingThis = item.trackEntity?.id != null && item.trackEntity.id == activePreviewTrackId
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .bounzeSpringPress(enabled = item.trackEntity != null)
                        .clip(RoundedCornerShape(15.dp))
                        .background(if (isPlayingThis) accent.copy(alpha = 0.16f) else Color(0xFF191E2D))
                        .border(
                            1.1.dp,
                            if (isPlayingThis) accent else Color.White.copy(alpha = 0.10f),
                            RoundedCornerShape(15.dp)
                        )
                        .clickable(enabled = item.trackEntity != null) {
                            item.trackEntity?.let(onPreviewTrack)
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "0${item.rank}",
                        color = if (item.rank == 1) accent else Color(0xFF94A3B8),
                        fontFamily = tokens.monoFont,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false
                    )

                    // Cover thumbnail
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color(0xFF10131C))
                            .border(1.dp, accent.copy(alpha = if (isPlayingThis) 0.8f else 0.25f), RoundedCornerShape(9.dp))
                    ) {
                        if (!item.artUri.isNullOrBlank()) {
                            AsyncImage(
                                model = item.artUri,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = item.title,
                            color = Color(0xFFF4F1EA),
                            fontFamily = tokens.displayFont,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = item.artist,
                            color = Color(0xFF94A3B8),
                            fontFamily = tokens.monoFont,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (isPlayingThis && isMusicPlaying) {
                        BounzeBeatSyncedEqualizerBars(
                            isPlaying = true,
                            accentColor = accent,
                            barCount = 4,
                            bpm = item.bpm,
                            height = 16.dp,
                            showPeakCaps = false,
                            modifier = Modifier.width(18.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFF10131C))
                            .border(1.dp, accent.copy(alpha = 0.40f), CircleShape)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "${item.plays}x",
                            color = accent,
                            fontFamily = tokens.monoFont,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

// --- SLIDE 5: 24-HOUR INTERACTIVE LISTENING RHYTHM CLOCK ---
@Composable
private fun Slide5ListeningRhythmClockStage(
    model: BounzeBounzeback26AnalyticsEngine.Bounzeback26RichDeckModel,
    accent: Color,
    selectedHour: Int?,
    onSelectHour: (Int) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val summary = model.summary
    val dp = model.dayParts

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize()
    ) {
        BounzeRadialClockVisualizer(
            hourlyActivity24 = summary.hourlyActivity24,
            accentColor = accent,
            peakHourLabel = summary.peakHourLabel,
            selectedHour = selectedHour,
            onSelectHour = onSelectHour,
            size = 212.dp
        )

        Spacer(Modifier.height(10.dp))

        Text(
            text = "TAP ANY HOUR SPOKE TO INSPECT ACTIVITY",
            color = Color(0xFF94A3B8),
            fontFamily = tokens.monoFont,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(Modifier.height(12.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            HardwareCompactStatPill("AM", "${dp.morningPct}%", accent, tokens.monoFont, Modifier.weight(1f))
            HardwareCompactStatPill("PM", "${dp.afternoonPct}%", accent, tokens.monoFont, Modifier.weight(1f))
            HardwareCompactStatPill("EVE", "${dp.eveningPct}%", accent, tokens.monoFont, Modifier.weight(1f))
            HardwareCompactStatPill("LATE", "${dp.afterHoursPct}%", accent, tokens.monoFont, Modifier.weight(1f))
        }
    }
}

// --- SLIDE 6: GENRE SOUNDSCAPE & MONTHLY ARC ---
@Composable
private fun Slide6GenreAndMonthlyPaletteStage(
    model: BounzeBounzeback26AnalyticsEngine.Bounzeback26RichDeckModel,
    accent: Color
) {
    val tokens = LocalOrngTokens.current
    val genres = model.summary.topGenres.ifEmpty { listOf("Pop" to 1) }
    val maxG = (genres.firstOrNull()?.second ?: 1).coerceAtLeast(1)
    val paletteColors = remember(accent) {
        listOf(accent, Color(0xFF38BDF8), Color(0xFFF472B6), Color(0xFF34D399), Color(0xFFFBBF24))
    }

    Column(
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize()
    ) {
        // Weighted Sonic Spectrum Ribbon
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(CircleShape)
        ) {
            val total = genres.sumOf { it.second }.coerceAtLeast(1).toFloat()
            var cursor = 0f
            genres.forEachIndexed { idx, (_, cnt) ->
                val segW = size.width * (cnt / total)
                drawRect(
                    color = paletteColors[idx % paletteColors.size],
                    topLeft = Offset(cursor, 0f),
                    size = Size(segW, size.height)
                )
                cursor += segW
            }
        }

        Spacer(Modifier.height(14.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            genres.take(5).forEachIndexed { idx, (genre, cnt) ->
                BounzeHardwareMeterBar(
                    label = genre.uppercase(Locale.US),
                    valueText = "${cnt}x",
                    fraction = (cnt.toFloat() / maxG.toFloat()),
                    accentColor = paletteColors[idx % paletteColors.size],
                    triggerKey = "genre_${idx}_$genre"
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Compact 12-Month Activity Mini Sparkline
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF10131D))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "MONTHLY REPLAY ARC",
                    color = Color(0xFF94A3B8),
                    fontFamily = tokens.monoFont,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = "PEAK: ${model.peakMonthLabel}",
                    color = accent,
                    fontFamily = tokens.monoFont,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Spacer(Modifier.height(8.dp))
            MonthlySparklineCanvas(
                months = model.monthlyArc,
                accentColor = accent,
                modifier = Modifier.fillMaxWidth().height(42.dp)
            )
        }
    }
}

// --- SLIDE 7: HI-RES STUDIO FIDELITY & CODEC RACK ---
@Composable
private fun Slide7HiResFidelityStage(
    model: BounzeBounzeback26AnalyticsEngine.Bounzeback26RichDeckModel,
    accent: Color
) {
    val tokens = LocalOrngTokens.current
    val summary = model.summary
    val gradeBadge = when {
        summary.losslessPercent >= 70 -> "MASTER STUDIO GRADE"
        summary.losslessPercent >= 40 -> "AUDIOPHILE CERTIFIED"
        summary.losslessPercent >= 15 -> "HYBRID HI-FI VAULT"
        else -> "PORTABLE STREAM MIX"
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f))
                .border(1.dp, accent.copy(alpha = 0.60f), CircleShape)
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Text(
                text = gradeBadge,
                color = accent,
                fontFamily = tokens.monoFont,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.height(8.dp))

        BounzeKineticOdometerCounter(
            targetValue = summary.losslessPercent.toLong(),
            accentColor = accent,
            textColor = Color(0xFFF4F1EA),
            fontFamily = tokens.monoFont,
            fontSizeSp = 54f,
            suffix = "%",
            triggerKey = "lossless_${summary.losslessPercent}"
        )

        Text(
            text = String.format(Locale.US, "LOSSLESS LIBRARY  ·  AVG %.1f kHz", model.avgSampleRateKhz),
            color = Color(0xFF94A3B8),
            fontFamily = tokens.monoFont,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(Modifier.height(14.dp))

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF10131D))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
                .padding(14.dp)
        ) {
            val entries = model.codecBreakdown.take(4)
            if (entries.isEmpty()) {
                Text(
                    text = "Import local FLAC, WAV, or ALAC files to inspect codec fidelity",
                    color = Color(0xFF94A3B8),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                entries.forEach { entry ->
                    BounzeHardwareMeterBar(
                        label = if (entry.isLossless) "${entry.codec} · LOSSLESS" else entry.codec,
                        valueText = "${entry.sharePercent}%",
                        fraction = entry.sharePercent / 100f,
                        accentColor = if (entry.isLossless) accent else Color(0xFF94A3B8),
                        triggerKey = "codec_${entry.codec}"
                    )
                }
            }
        }
    }
}

// --- SLIDE 8: SONIC TEMPO PENDULUM & LIVE EQUALIZER ---
@Composable
private fun Slide8SonicTempoStage(
    model: BounzeBounzeback26AnalyticsEngine.Bounzeback26RichDeckModel,
    accent: Color,
    isMusicPlaying: Boolean
) {
    val tokens = LocalOrngTokens.current
    val bpm = model.summary.averageBpm

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize()
    ) {
        BounzeTempoPendulumGauge(
            bpm = bpm,
            accentColor = accent,
            isPlaying = true,
            size = 196.dp
        )

        Spacer(Modifier.height(6.dp))

        BounzeKineticOdometerCounter(
            targetValue = bpm.toLong(),
            accentColor = accent,
            textColor = Color(0xFFF4F1EA),
            fontFamily = tokens.monoFont,
            fontSizeSp = 48f,
            suffix = "BPM",
            triggerKey = "bpm_$bpm"
        )

        Text(
            text = if (isMusicPlaying) "LOCKED TO LIVE PREVIEW AUDIO" else "LOCKED TO YOUR $bpm BPM PULSE",
            color = Color(0xFF94A3B8),
            fontFamily = tokens.monoFont,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF10131D))
                .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            BounzeBeatSyncedEqualizerBars(
                isPlaying = true,
                accentColor = accent,
                secondaryColor = Color(0xFFF4F1EA),
                barCount = 18,
                bpm = bpm,
                height = 38.dp,
                showPeakCaps = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// --- SLIDE 9: ENCORE '26 FINALE & 1080x1920 POSTER PREVIEW ---
@Composable
private fun Slide9EncoreExportStage(
    model: BounzeBounzeback26AnalyticsEngine.Bounzeback26RichDeckModel,
    accent: Color,
    isExportingPng: Boolean,
    onExportDirectPng: () -> Unit,
    onOpenShareStudio: () -> Unit,
    onRestartDeck: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val summary = model.summary

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize()
    ) {
        // Mini 1080x1920 Share Card Preview with Transparent BOUNZE! Wordmark + Clean BOUNZY Silhouette
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF0E1017))
                .border(1.4.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(22.dp))
                .padding(16.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "1080×1920 POSTER READY",
                    color = accent,
                    fontFamily = tokens.monoFont,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${summary.totalMinutes} MIN · ${summary.averageBpm} BPM",
                    color = Color(0xFF94A3B8),
                    fontFamily = tokens.monoFont,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = summary.archetypeTitle,
                color = Color(0xFFF4F1EA),
                fontFamily = tokens.displayFont,
                fontSize = 21.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "TOP ARTIST: ${summary.topArtistName}",
                color = Color(0xFFCBD5E1),
                fontFamily = tokens.monoFont,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.12f)))
            Spacer(Modifier.height(10.dp))

            // Clean transparent BOUNZE! wordmark + clean BOUNZY silhouette preview (zero boxy icon!)
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "BOUNZE",
                        color = Color(0xFFF4F1EA),
                        fontFamily = tokens.displayFont,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = "!",
                        color = accent,
                        fontFamily = tokens.displayFont,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                BounzeInteractiveMascotStageCompanion(
                    defaultMood = BounzyMood.CELEBRATE,
                    accentColor = accent,
                    secondaryColor = Color(0xFFF4F1EA),
                    size = 40.dp
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Action Buttons Row
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .bounzeSpringPress(enabled = !isExportingPng)
                    .clip(RoundedCornerShape(13.dp))
                    .background(accent)
                    .clickable(enabled = !isExportingPng, onClick = onExportDirectPng)
                    .padding(horizontal = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    tint = Color(0xFF111319),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (isExportingPng) "SAVING..." else "SAVE 1080P PNG",
                    color = Color(0xFF111319),
                    fontFamily = tokens.monoFont,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                modifier = Modifier
                    .height(44.dp)
                    .bounzeSpringPress()
                    .clip(RoundedCornerShape(13.dp))
                    .background(Color(0xFF1A1F2E))
                    .border(1.2.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(13.dp))
                    .clickable(onClick = onRestartDeck)
                    .padding(horizontal = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Replay,
                    contentDescription = null,
                    tint = Color(0xFFF4F1EA),
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "REPLAY",
                    color = Color(0xFFF4F1EA),
                    fontFamily = tokens.monoFont,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = "TAP POSTER STUDIO BELOW FOR 6 CUSTOM SHARE TEMPLATES",
            color = Color(0xFF94A3B8),
            fontFamily = tokens.monoFont,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onOpenShareStudio
            )
        )
    }
}

// =================================================================================================
// UNIFIED REPLAY ARCHIVE HUB (DEEP INTERACTIVE BREAKDOWN INSIDE BOUNZEBACK)
// =================================================================================================

@Composable
private fun BounzebackUnifiedReplayArchiveView(
    model: BounzeBounzeback26AnalyticsEngine.Bounzeback26RichDeckModel,
    accent: Color,
    isMusicPlaying: Boolean,
    activePreviewTrackId: String?,
    onPreviewTrack: (TrackEntity) -> Unit,
    onLaunchStoryAtSlide: (Int) -> Unit,
    onExportDirectPng: () -> Unit,
    isExportingPng: Boolean,
    onOpenShareStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val summary = model.summary

    LazyColumn(
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
    ) {
        // Section 1: Replay Hero Telemetry Banner
        item(key = "replay_hero") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF151926))
                    .border(1.2.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                    .padding(16.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "BOUNZEBACK '26 · REPLAY ARCHIVE",
                            color = accent,
                            fontFamily = tokens.monoFont,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = summary.archetypeTitle,
                            color = Color(0xFFF4F1EA),
                            fontFamily = tokens.displayFont,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BounzeInteractiveMascotStageCompanion(
                        defaultMood = model.archetypeMascotMood,
                        accentColor = accent,
                        secondaryColor = Color(0xFFF4F1EA),
                        size = 46.dp
                    )
                }

                Spacer(Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    HardwareCompactStatPill("MINUTES", "${summary.totalMinutes}", accent, tokens.monoFont, Modifier.weight(1f))
                    HardwareCompactStatPill("PLAYS", "${summary.totalPlays}", accent, tokens.monoFont, Modifier.weight(1f))
                    HardwareCompactStatPill("AVG BPM", "${summary.averageBpm}", accent, tokens.monoFont, Modifier.weight(1f))
                    HardwareCompactStatPill("HI-RES", "${summary.losslessPercent}%", accent, tokens.monoFont, Modifier.weight(1f))
                }
            }
        }

        // Section 2: Top 5 Artists Shelf (tap to play signature track preview)
        item(key = "replay_artists") {
            ReplaySectionShell(
                title = "TOP 5 ARTISTS",
                actionLabel = "OPEN SLIDE",
                accent = accent,
                monoFont = tokens.monoFont,
                onAction = { onLaunchStoryAtSlide(3) }
            ) {
                if (model.topArtists.isEmpty()) {
                    Text(
                        text = "Listen to artists in BOUNZE! to populate your Replay leaderboard.",
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        model.topArtists.forEach { artist ->
                            val isActive = artist.signatureTrack?.id != null && artist.signatureTrack.id == activePreviewTrackId
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bounzeSpringPress(enabled = artist.signatureTrack != null)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isActive) accent.copy(alpha = 0.16f) else Color(0xFF10131D))
                                    .border(
                                        1.dp,
                                        if (isActive) accent else Color.White.copy(alpha = 0.10f),
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable(enabled = artist.signatureTrack != null) {
                                        artist.signatureTrack?.let(onPreviewTrack)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "0${artist.rank}",
                                    color = accent,
                                    fontFamily = tokens.monoFont,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF1A1F2E))
                                        .border(1.dp, accent.copy(alpha = 0.4f), CircleShape)
                                ) {
                                    if (!artist.coverUri.isNullOrBlank()) {
                                        AsyncImage(
                                            model = artist.coverUri,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(Icons.Rounded.Album, null, tint = accent, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = artist.name,
                                        color = Color(0xFFF4F1EA),
                                        fontFamily = tokens.displayFont,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${artist.minutes} MIN · ${artist.sharePercent}% SHARE",
                                        color = Color(0xFF94A3B8),
                                        fontFamily = tokens.monoFont,
                                        fontSize = 9.5.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "${artist.plays}x",
                                    color = accent,
                                    fontFamily = tokens.monoFont,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section 3: Top 5 Tracks Interactive Preview Rack
        item(key = "replay_tracks") {
            ReplaySectionShell(
                title = "TOP 5 TRACKS · TAP TO PREVIEW",
                actionLabel = "OPEN SLIDE",
                accent = accent,
                monoFont = tokens.monoFont,
                onAction = { onLaunchStoryAtSlide(4) }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    model.topTracks.forEach { track ->
                        val isPlayingThis = track.trackEntity?.id != null && track.trackEntity.id == activePreviewTrackId
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .bounzeSpringPress(enabled = track.trackEntity != null)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isPlayingThis) accent.copy(alpha = 0.16f) else Color(0xFF10131D))
                                .border(
                                    1.dp,
                                    if (isPlayingThis) accent else Color.White.copy(alpha = 0.10f),
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable(enabled = track.trackEntity != null) {
                                    track.trackEntity?.let(onPreviewTrack)
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "0${track.rank}",
                                color = accent,
                                fontFamily = tokens.monoFont,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                softWrap = false
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    color = Color(0xFFF4F1EA),
                                    fontFamily = tokens.displayFont,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${track.artist} · ${track.codec} · ${track.bpm} BPM",
                                    color = Color(0xFF94A3B8),
                                    fontFamily = tokens.monoFont,
                                    fontSize = 9.5.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isPlayingThis && isMusicPlaying) {
                                BounzeBeatSyncedEqualizerBars(
                                    isPlaying = true,
                                    accentColor = accent,
                                    barCount = 4,
                                    bpm = track.bpm,
                                    height = 16.dp,
                                    showPeakCaps = false,
                                    modifier = Modifier.width(18.dp)
                                )
                            }
                            Text(
                                text = "${track.plays}x",
                                color = accent,
                                fontFamily = tokens.monoFont,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // Section 4: 12-Month Replay Timeline
        item(key = "replay_months") {
            ReplaySectionShell(
                title = "2026 MONTHLY TIMELINE",
                actionLabel = "PEAK ${model.peakMonthLabel}",
                accent = accent,
                monoFont = tokens.monoFont,
                onAction = { onLaunchStoryAtSlide(6) }
            ) {
                MonthlySparklineCanvas(
                    months = model.monthlyArc,
                    accentColor = accent,
                    modifier = Modifier.fillMaxWidth().height(72.dp)
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf("JAN", "APR", "JUL", "OCT", "DEC").forEach { m ->
                        Text(
                            text = m,
                            color = Color(0xFF64748B),
                            fontFamily = tokens.monoFont,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // Section 5: Direct Export & 6-Style Poster Studio Bar
        item(key = "replay_export_actions") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .bounzeSpringPress(enabled = !isExportingPng)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF171B26))
                        .border(1.3.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                        .clickable(enabled = !isExportingPng, onClick = onExportDirectPng)
                        .padding(horizontal = 10.dp)
                ) {
                    Icon(Icons.Rounded.Download, null, tint = accent, modifier = Modifier.size(16.dp))
                    Text(
                        text = if (isExportingPng) "EXPORTING..." else "SAVE 1080P PNG",
                        color = Color(0xFFF4F1EA),
                        fontFamily = tokens.monoFont,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .bounzeSpringPress()
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent)
                        .clickable(onClick = onOpenShareStudio)
                        .padding(horizontal = 10.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = Color(0xFF111319), modifier = Modifier.size(16.dp))
                    Text(
                        text = "6-STYLE STUDIO",
                        color = Color(0xFF111319),
                        fontFamily = tokens.monoFont,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// =================================================================================================
// SHARED INDUSTRIAL HARDWARE SUB-COMPONENTS
// =================================================================================================

@Composable
private fun ReplaySectionShell(
    title: String,
    actionLabel: String,
    accent: Color,
    monoFont: FontFamily,
    onAction: () -> Unit,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF151926))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
            .padding(14.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = title,
                color = Color(0xFFF4F1EA),
                fontFamily = monoFont,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            )
            Box(
                modifier = Modifier
                    .bounzeSpringPress()
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f))
                    .border(1.dp, accent.copy(alpha = 0.45f), CircleShape)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Text(
                    text = actionLabel,
                    color = accent,
                    fontFamily = monoFont,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        content()
    }
}

@Composable
private fun HardwareCompactStatPill(
    label: String,
    value: String,
    accent: Color,
    monoFont: FontFamily,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF10131D))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
            .padding(horizontal = 6.dp, vertical = 8.dp)
    ) {
        Text(
            text = value,
            color = accent,
            fontFamily = monoFont,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            color = Color(0xFF94A3B8),
            fontFamily = monoFont,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MonthlySparklineCanvas(
    months: List<BounzeBounzeback26AnalyticsEngine.MonthlyReplayPoint>,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val maxPlays = remember(months) { (months.maxOfOrNull { it.plays } ?: 1).coerceAtLeast(1) }

    Canvas(modifier = modifier) {
        val count = months.size.coerceAtLeast(1)
        val slotW = size.width / count
        val gap = (slotW * 0.24f).coerceIn(2.dp.toPx(), 6.dp.toPx())
        val barW = (slotW - gap).coerceAtLeast(3.dp.toPx())

        months.forEachIndexed { i, pt ->
            val frac = (pt.plays.toFloat() / maxPlays.toFloat()).coerceIn(0.10f, 1f)
            val barH = size.height * frac
            val left = i * slotW + gap * 0.5f
            val isPeak = pt.plays == maxPlays && pt.plays > 0
            drawRoundRect(
                color = if (isPeak) accentColor else accentColor.copy(alpha = 0.42f),
                topLeft = Offset(left, size.height - barH),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW * 0.35f, barW * 0.35f)
            )
            if (isPeak) {
                drawCircle(
                    color = Color.White,
                    radius = 2.4.dp.toPx(),
                    center = Offset(left + barW * 0.5f, (size.height - barH - 4.dp.toPx()).coerceAtLeast(2.dp.toPx()))
                )
            }
        }
    }
}
