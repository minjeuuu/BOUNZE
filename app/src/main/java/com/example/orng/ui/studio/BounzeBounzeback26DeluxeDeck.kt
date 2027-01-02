package com.example.orng.ui.studio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Environment
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.data.ListeningEventEntity
import com.example.orng.data.TrackEntity
import com.example.orng.ui.BounzeFullBleedDialog
import com.example.ui.theme.LocalOrngTokens
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar
import java.util.Locale

/**
 * Interactive 10-Slide Neo-Editorial Brutalist BOUNZEBACK '26 Story Deck & 1080x1920 PNG Exporter.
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

    /** Renders a crisp 1080x1920 Neo-Editorial Brutalist BOUNZEBACK '26 story poster PNG. */
    fun exportStoryPosterPng(context: Context, summary: Bounzeback26Summary): File? = runCatching {
        val w = 1080
        val h = 1920
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = AndroidCanvas(bmp)
        val ink = 0xFF111114.toInt()
        val accent = summary.auraAccentHex.toInt()

        c.drawColor(0xFF0E1018.toInt())
        val gridP = Paint().apply { color = 0x18FFFFFF; strokeWidth = 2f }
        var gx = 0f
        while (gx < w) { c.drawLine(gx, 0f, gx, h.toFloat(), gridP); gx += 72f }
        var gy = 0f
        while (gy < h) { c.drawLine(0f, gy, w.toFloat(), gy, gridP); gy += 72f }

        // Top Acid-Lime Header Ribbon
        c.drawRoundRect(RectF(64f, 84f, w - 64f, 224f), 32f, 32f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent })
        c.drawRoundRect(RectF(64f, 84f, w - 64f, 224f), 32f, 32f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; style = Paint.Style.STROKE; strokeWidth = 8f })
        val headP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; textSize = 54f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }
        c.drawText("BOUNZEBACK '26", 104f, 174f, headP)

        // Archetype Card
        val card1 = RectF(64f, 280f, w - 64f, 680f)
        c.drawRoundRect(RectF(card1.left + 14f, card1.top + 14f, card1.right + 14f, card1.bottom + 14f), 36f, 36f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent })
        c.drawRoundRect(card1, 36f, 36f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF181C29.toInt() })
        c.drawRoundRect(card1, 36f, 36f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFAF9F6.toInt(); style = Paint.Style.STROKE; strokeWidth = 6f })

        val monoP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; textSize = 32f; typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD) }
        val bigP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFAF9F6.toInt(); textSize = 68f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }
        val bodyP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFCBD5E1.toInt(); textSize = 36f; typeface = Typeface.SANS_SERIF }

        c.drawText("AUDIO ARCHETYPE", 108f, 360f, monoP)
        c.drawText(summary.archetypeTitle, 108f, 456f, bigP)
        c.drawText("${summary.totalMinutes} MIN  |  ${summary.totalPlays} PLAYS  |  ${summary.averageBpm} BPM", 108f, 540f, monoP)
        c.drawText("TOP ARTIST: ${summary.topArtistName.take(26)}", 108f, 624f, bodyP)

        // Top Tracks Block
        val card2 = RectF(64f, 740f, w - 64f, 1520f)
        c.drawRoundRect(card2, 36f, 36f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF181C29.toInt() })
        c.drawRoundRect(card2, 36f, 36f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; style = Paint.Style.STROKE; strokeWidth = 6f })
        c.drawText("TOP 5 TRACKS OF 2026", 108f, 824f, monoP)
        summary.topTracks.take(5).forEachIndexed { idx, (label, plays) ->
            val y = 920f + idx * 116f
            c.drawText("0${idx + 1}  ${label.take(32)}", 108f, y, bodyP)
            c.drawText("$plays PLAYS", w - 280f, y, monoP)
        }

        // Footer Signature with Real Vector BOUNZE! 3-Bar Emblem + Boxy BOUNZY Headphone Mascot
        val badgeRect = RectF(96f, h - 188f, 180f, h - 104f)
        c.drawRoundRect(badgeRect, 22f, 22f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent })
        c.drawRoundRect(badgeRect, 22f, 22f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; style = Paint.Style.STROKE; strokeWidth = 5f })
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink }
        c.drawRoundRect(RectF(badgeRect.left + 16f, badgeRect.top + 30f, badgeRect.left + 28f, badgeRect.bottom - 18f), 5f, 5f, barPaint)
        c.drawRoundRect(RectF(badgeRect.left + 36f, badgeRect.top + 16f, badgeRect.left + 48f, badgeRect.bottom - 18f), 5f, 5f, barPaint)
        c.drawRoundRect(RectF(badgeRect.left + 56f, badgeRect.top + 26f, badgeRect.left + 68f, badgeRect.bottom - 18f), 5f, 5f, barPaint)

        c.drawText("BOUNZE!", 204f, h - 146f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFAF9F6.toInt(); textSize = 44f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        })
        c.drawText("minjeuuu.github.io/BOUNZE", 204f, h - 106f, bodyP)

        // Boxy BOUNZY mascot stamp on bottom-right
        val mx = w - 196f
        val my = h - 196f
        val mBody = RectF(mx, my + 16f, mx + 92f, my + 98f)
        c.drawArc(RectF(mx - 6f, my - 4f, mx + 98f, my + 74f), 180f, 180f, false, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFAF9F6.toInt(); style = Paint.Style.STROKE; strokeWidth = 10f
        })
        c.drawRoundRect(RectF(mx - 14f, my + 34f, mx + 4f, my + 72f), 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent })
        c.drawRoundRect(RectF(mx + 88f, my + 34f, mx + 106f, my + 72f), 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent })
        c.drawRoundRect(mBody, 22f, 22f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent })
        c.drawRoundRect(mBody, 22f, 22f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; style = Paint.Style.STROKE; strokeWidth = 5f })
        c.drawCircle(mx + 30f, my + 52f, 6f, barPaint)
        c.drawCircle(mx + 62f, my + 52f, 6f, barPaint)
        c.drawArc(RectF(mx + 32f, my + 58f, mx + 60f, my + 80f), 15f, 150f, false, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink; style = Paint.Style.STROKE; strokeWidth = 5f
        })

        val dir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.cacheDir
        val outDir = File(dir, "BOUNZE_Bounzeback").apply { mkdirs() }
        val file = File(outDir, "BOUNZEBACK_26_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { fos -> bmp.compress(Bitmap.CompressFormat.PNG, 100, fos) }
        bmp.recycle()
        file
    }.getOrNull()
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
    val tokens = LocalOrngTokens.current
    val summary = remember(listenerName, tracks.size, events.size) {
        BounzeBounzeback26AnalyticsEngine.compute(listenerName, tracks, events)
    }
    var slideIdx by remember { mutableIntStateOf(0) }
    var showShareStudio by remember { mutableStateOf(false) }
    val topCoverUrls = remember(tracks) {
        tracks.sortedByDescending { it.playCount }.mapNotNull { it.artUri?.takeIf { u -> u.isNotBlank() } }.distinct().take(6)
    }
    val totalSlides = 10
    val slideAccents = remember(tokens.palette.accent) {
        listOf(
            tokens.palette.accent, Color(0xFF38BDF8), Color(0xFFA78BFA), Color(0xFFF472B6),
            Color(0xFF34D399), Color(0xFFFBBF24), Color(0xFFFB7185), Color(0xFF2DD4BF),
            Color(0xFF818CF8), tokens.palette.accent,
        )
    }
    val accent = slideAccents[slideIdx % slideAccents.size]

    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = false) {
        if (showShareStudio) {
            BounzeBounzebackSharePosterStudio(
                summary = summary,
                topArtistCoverUrls = topCoverUrls,
                onShowToast = onShowToast,
                onClose = { showShareStudio = false },
                modifier = Modifier.fillMaxSize()
            )
            return@BounzeFullBleedDialog
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(
                            Color(0xFF0A0D16),
                            accent.copy(alpha = 0.16f),
                            Color(0xFF090B12),
                        )
                    )
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            // 10-Segment Story Progress Bar
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                for (i in 0 until totalSlides) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.5.dp)
                            .clip(CircleShape)
                            .background(if (i <= slideIdx) accent else Color.White.copy(alpha = 0.22f)),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                ) {
                    Text("BOUNZEBACK '26 · ${slideIdx + 1}/$totalSlides", color = Color.White, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(1.dp, Color.White.copy(alpha = 0.20f), CircleShape)
                        .clickable(onClick = onDismiss),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }

            Spacer(Modifier.height(16.dp))

            // Frosted Editorial Story Slide Card with floating ambient studio objects & animated cursive headlines
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            androidx.compose.ui.graphics.Brush.linearGradient(
                                listOf(
                                    Color(0xFF141826),
                                    Color(0xFF0F131F),
                                )
                            )
                        )
                        .border(1.2.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(28.dp))
                ) {
                    BounzeFloatingStudioObjectsOverlay(
                        accentColor = accent,
                        secondaryColor = Color(0xFFF472B6),
                        particleCount = 12,
                        modifier = Modifier.fillMaxSize()
                    )
                    AnimatedContent(
                        targetState = slideIdx,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "bounzeback_slide",
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                    ) { idx ->
                        BounzebackSlideBody(idx = idx, summary = summary, accent = accent)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Bottom Navigation & 1080x1920 PNG Export
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF1B2030))
                        .border(2.dp, Color(0xFF333B52), RoundedCornerShape(14.dp))
                        .clickable { if (slideIdx > 0) slideIdx-- },
                ) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Prev", tint = Color.White)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent)
                        .border(2.2.dp, Color(0xFF111114), RoundedCornerShape(14.dp))
                        .clickable {
                            showShareStudio = true
                        },
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, tint = Color(0xFF111114), modifier = Modifier.size(18.dp))
                    Text("SHARE POSTER STUDIO (6 STYLES)", color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 11.sp, fontWeight = FontWeight.Black)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF1B2030))
                        .border(2.dp, Color(0xFF333B52), RoundedCornerShape(14.dp))
                        .clickable { slideIdx = (slideIdx + 1) % totalSlides },
                ) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Next", tint = Color.White)
                }
            }
        }
    }
}

@Composable
private fun BounzebackSlideBody(
    idx: Int,
    summary: BounzeBounzeback26AnalyticsEngine.Bounzeback26Summary,
    accent: Color,
) {
    val tokens = LocalOrngTokens.current
    Column(
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize(),
    ) {
        val cursiveTitle = when (idx) {
            0 -> "Bounzeback"
            1 -> "Time in Sound"
            2 -> "Top Artist"
            3 -> "On Repeat"
            4 -> "Soundscape"
            5 -> "Peak Hours"
            6 -> "Hi-Res Fidelity"
            7 -> "Sonic Tempo"
            8 -> "Your Persona"
            else -> "Encore '26"
        }
        BounzeAnimatedCursiveHeadline(
            text = cursiveTitle,
            accentColor = accent,
            inkColor = Color.White
        )
        Spacer(Modifier.height(10.dp))
        when (idx) {
            0 -> {
                Text("WELCOME TO YOUR YEAR", color = accent, fontFamily = tokens.monoFont, fontSize = 11.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(10.dp))
                Text("BOUNZEBACK '26", color = Color.White, fontFamily = tokens.displayFont, fontSize = 36.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Text(summary.listenerName, color = accent, fontFamily = tokens.displayFont, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(14.dp))
                Text("Every beat, lossless press, late-night session, and chorus you lived through.", color = Color(0xFFCBD5E1), textAlign = TextAlign.Center, fontSize = 14.sp)
            }
            1 -> {
                Text("TOTAL LISTENING TIME", color = accent, fontFamily = tokens.monoFont, fontSize = 11.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(10.dp))
                Text("${summary.totalMinutes}", color = accent, fontFamily = tokens.displayFont, fontSize = 58.sp, fontWeight = FontWeight.Black)
                Text("MINUTES SPUN", color = Color.White, fontFamily = tokens.monoFont, fontSize = 14.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(12.dp))
                Text("${summary.totalPlays} total plays across ${summary.uniqueArtists} artists", color = Color(0xFFCBD5E1), fontSize = 14.sp)
            }
            2 -> {
                Text("YOUR AUDIO ARCHETYPE", color = accent, fontFamily = tokens.monoFont, fontSize = 11.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(12.dp))
                Text(summary.archetypeTitle, color = Color.White, fontFamily = tokens.displayFont, fontSize = 32.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                Text(summary.archetypeDesc, color = Color(0xFFCBD5E1), fontSize = 15.sp, textAlign = TextAlign.Center)
            }
            3 -> {
                Text("TOP ARTIST OBSESSION", color = accent, fontFamily = tokens.monoFont, fontSize = 11.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(10.dp))
                Text(summary.topArtistName, color = Color.White, fontFamily = tokens.displayFont, fontSize = 34.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(10.dp))
                Text("${summary.topArtistPlays} PLAYS  |  ${summary.topArtistSharePercent}% OF YOUR YEAR", color = accent, fontFamily = tokens.monoFont, fontSize = 12.sp, fontWeight = FontWeight.Black)
            }
            4 -> {
                Text("TOP 5 TRACKS COUNTDOWN", color = accent, fontFamily = tokens.monoFont, fontSize = 11.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(14.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    summary.topTracks.ifEmpty { listOf("Spin tracks to populate your countdown" to 0) }.forEachIndexed { i, (label, plays) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF202536)).padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Text("0${i + 1}", color = accent, fontFamily = tokens.monoFont, fontSize = 14.sp, fontWeight = FontWeight.Black)
                            Text(label, color = Color.White, fontFamily = tokens.displayFont, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f), softWrap = false)
                            Text("${plays}x", color = accent, fontFamily = tokens.monoFont, fontSize = 11.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
            5 -> {
                Text("24-HOUR LISTENING CLOCK", color = accent, fontFamily = tokens.monoFont, fontSize = 11.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(8.dp))
                Text("PEAK HOUR: ${summary.peakHourLabel}", color = Color.White, fontFamily = tokens.displayFont, fontSize = 24.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(18.dp))
                val maxH = (summary.hourlyActivity24.maxOrNull() ?: 1).coerceAtLeast(1)
                Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
                    val barW = size.width / 24f
                    summary.hourlyActivity24.forEachIndexed { h, cnt ->
                        val frac = (cnt.toFloat() / maxH.toFloat()).coerceIn(0.08f, 1f)
                        val bh = size.height * frac
                        drawRoundRect(
                            color = if (cnt == maxH) accent else accent.copy(alpha = 0.45f),
                            topLeft = Offset(h * barW + 2f, size.height - bh),
                            size = Size((barW - 4f).coerceAtLeast(2f), bh),
                            cornerRadius = CornerRadius(4f, 4f),
                        )
                    }
                }
            }
            6 -> {
                Text("GENRE PALETTE", color = accent, fontFamily = tokens.monoFont, fontSize = 11.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(14.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    val maxG = (summary.topGenres.firstOrNull()?.second ?: 1).coerceAtLeast(1)
                    summary.topGenres.ifEmpty { listOf("Pop" to 1) }.forEach { (g, cnt) ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text(g.uppercase(Locale.US), color = Color.White, fontFamily = tokens.monoFont, fontSize = 12.sp, fontWeight = FontWeight.Black)
                                Text("$cnt", color = accent, fontFamily = tokens.monoFont, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Box(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(Color(0xFF242A3E))) {
                                Box(Modifier.fillMaxWidth((cnt.toFloat() / maxG).coerceIn(0.12f, 1f)).fillMaxHeight().clip(CircleShape).background(accent))
                            }
                        }
                    }
                }
            }
            7 -> {
                Text("AUDIOPHILE FIDELITY BADGE", color = accent, fontFamily = tokens.monoFont, fontSize = 11.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(12.dp))
                Text("${summary.losslessPercent}%", color = accent, fontFamily = tokens.displayFont, fontSize = 58.sp, fontWeight = FontWeight.Black)
                Text("LOSSLESS & HI-RES LIBRARY", color = Color.White, fontFamily = tokens.monoFont, fontSize = 13.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(10.dp))
                Text("Average library tempo: ${summary.averageBpm} BPM", color = Color(0xFFCBD5E1), fontSize = 14.sp)
            }
            8 -> {
                Text("SOUND PULSE", color = accent, fontFamily = tokens.monoFont, fontSize = 11.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(12.dp))
                Text("${summary.averageBpm} BPM", color = Color.White, fontFamily = tokens.displayFont, fontSize = 52.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(8.dp))
                Text("Your heartbeat stayed locked in rhythm all year long.", color = Color(0xFFCBD5E1), textAlign = TextAlign.Center, fontSize = 14.5.sp)
            }
            else -> {
                Text("READY TO SHARE", color = accent, fontFamily = tokens.monoFont, fontSize = 11.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(10.dp))
                Text("BOUNZEBACK '26", color = Color.White, fontFamily = tokens.displayFont, fontSize = 34.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(8.dp))
                Text("${summary.archetypeTitle}  |  ${summary.totalMinutes} MIN", color = accent, fontFamily = tokens.monoFont, fontSize = 13.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(10.dp))
                Text("Tap Export 1080p Poster below to save your custom story card.", color = Color(0xFFCBD5E1), textAlign = TextAlign.Center, fontSize = 14.sp)
                Spacer(Modifier.height(18.dp))
                Text("MADE BY MATTHEW CORPUZ", color = Color(0xFF94A3B8), fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}
