package com.example.orng.ui.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.data.ListeningEventEntity
import com.example.orng.data.TrackEntity
import com.example.orng.ui.BounzeFullBleedDialog
import com.example.orng.ui.BrutalModalTopHeader
import com.example.ui.theme.LocalOrngTokens
import java.util.Calendar
import java.util.Locale

/**
 * Listener Profile, Daily Listening Streak Calculator, Sonic DNA Personality Engine & Affinity Analytics.
 */
object BounzeListenerProfileAnalytics {

    data class ListenerProfileSummary(
        val totalMinutes: Long,
        val totalPlays: Int,
        val activeStreakDays: Int,
        val uniqueArtists: Int,
        val losslessRatioPercent: Int,
        val averageBpm: Int,
        val sonicPersonaTitle: String,
        val sonicPersonaSubtitle: String,
        val topGenres: List<Pair<String, Int>>,
        val topArtists: List<Pair<String, Int>>,
        val badges: List<String>,
    )

    fun computeProfile(
        tracks: List<TrackEntity>,
        events: List<ListeningEventEntity>,
    ): ListenerProfileSummary {
        val totalPlays = events.size.coerceAtLeast(tracks.sumOf { it.playCount })
        val totalMs = if (events.isNotEmpty()) {
            events.sumOf { it.durationMs.coerceAtLeast(30_000L) }
        } else {
            tracks.sumOf { it.durationMs * it.playCount.coerceAtLeast(0) }
        }
        val totalMinutes = (totalMs / 60_000L).coerceAtLeast(0L)

        // Compute consecutive daily listening streak
        val dayBuckets = events.map { ev ->
            val cal = Calendar.getInstance().apply { timeInMillis = ev.timestamp }
            cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
        }.distinct().sortedDescending()
        var streak = if (dayBuckets.isNotEmpty()) 1 else 0
        for (i in 1 until dayBuckets.size) {
            if (dayBuckets[i - 1] - dayBuckets[i] == 1) streak++ else break
        }

        val uniqueArtists = tracks.map { it.artist.trim() }.filter { it.isNotBlank() }.distinct().size
        val losslessCount = tracks.count {
            it.codec.uppercase(Locale.US) in setOf("FLAC", "ALAC", "WAV", "DSD", "DSF", "APE", "WV", "PCM")
        }
        val losslessPct = if (tracks.isEmpty()) 0 else ((losslessCount * 100) / tracks.size)
        val avgBpm = tracks.map { it.bpm }.filter { it in 40..220 }.average().let { if (it.isNaN()) 112 else it.toInt() }

        val topGenres = tracks
            .groupBy { it.genre.ifBlank { "Eclectic" } }
            .mapValues { (_, list) -> list.sumOf { it.playCount.coerceAtLeast(1) } }
            .entries.sortedByDescending { it.value }.take(5).map { it.key to it.value }

        val topArtists = tracks
            .groupBy { it.artist.ifBlank { "Unknown Artist" } }
            .mapValues { (_, list) -> list.sumOf { it.playCount.coerceAtLeast(1) } }
            .entries.sortedByDescending { it.value }.take(5).map { it.key to it.value }

        val (personaTitle, personaSub) = when {
            losslessPct >= 45 -> "AUDIOPHILE ARCHIVIST" to "Bit-perfect lossless collector chasing studio master fidelity."
            avgBpm >= 126 -> "KINETIC TEMPO RUNNER" to "High-energy rhythmic catalog built for momentum and late-night pulse."
            uniqueArtists >= 40 -> "GLOBAL GENRE NOMAD" to "Boundary-crossing curator spanning continents, eras, and deep cuts."
            else -> "EDITORIAL VINYL CURATOR" to "Intentional album-first listener savoring full records and lyric craft."
        }

        val badges = buildList {
            if (streak >= 3) add("$streak-DAY STREAK")
            if (losslessPct >= 25) add("HI-RES LISTENER")
            if (tracks.size >= 50) add("VAULT COLLECTOR")
            if (uniqueArtists >= 15) add("WORLD EXPLORER")
            add("BOUNZE! STUDIO MEMBER")
        }

        return ListenerProfileSummary(
            totalMinutes = totalMinutes,
            totalPlays = totalPlays,
            activeStreakDays = streak,
            uniqueArtists = uniqueArtists,
            losslessRatioPercent = losslessPct,
            averageBpm = avgBpm,
            sonicPersonaTitle = personaTitle,
            sonicPersonaSubtitle = personaSub,
            topGenres = topGenres,
            topArtists = topArtists,
            badges = badges,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BounzeListenerProfileDialog(
    displayName: String,
    tracks: List<TrackEntity>,
    events: List<ListeningEventEntity>,
    onDismiss: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val summary = remember(tracks, events) {
        BounzeListenerProfileAnalytics.computeProfile(tracks, events)
    }

    BounzeFullBleedDialog(onDismissRequest = onDismiss, compactCardMaxWidth = 600.dp) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.palette.surface)
                .navigationBarsPadding()
                .imePadding(),
        ) {
            BrutalModalTopHeader(
                title = "LISTENER PROFILE",
                subtitle = summary.sonicPersonaTitle,
                headerBg = Color(0xFFFFD84D),
                onClose = onDismiss,
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            ) {
                // Hero Profile Identity Card
                Box(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
                    Box(Modifier.matchParentSize().offset(x = 4.dp, y = 4.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xFFCCFF00)))
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF121520))
                            .border(2.4.dp, Color(0xFF111114), RoundedCornerShape(18.dp))
                            .padding(16.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFCCFF00))
                                    .border(2.dp, Color(0xFF111114), CircleShape),
                            ) {
                                Text(
                                    text = displayName.trim().take(2).uppercase(Locale.US).ifBlank { "BZ" },
                                    color = Color(0xFF111114),
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 20.sp,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(displayName.ifBlank { "BOUNZE! Listener" }, color = Color.White, fontFamily = tokens.displayFont, fontWeight = FontWeight.Black, fontSize = 19.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                    Icon(Icons.Rounded.Verified, contentDescription = null, tint = Color(0xFFCCFF00), modifier = Modifier.size(16.dp))
                                }
                                Text(summary.sonicPersonaTitle, color = Color(0xFFCCFF00), fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.sp)
                                Text(summary.sonicPersonaSubtitle, color = Color(0xFFCBD5E1), fontSize = 11.5.sp, lineHeight = 16.sp)
                            }
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            summary.badges.forEach { badge ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF232838))
                                        .border(1.2.dp, Color(0xFFCCFF00), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                ) {
                                    Text(badge, color = Color(0xFFCCFF00), fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        }
                    }
                }

                // 4-Metric Bento Grid
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    ProfileStatTile("MINUTES", "${summary.totalMinutes}", Color(0xFF7CD4FF), Modifier.weight(1f))
                    ProfileStatTile("PLAYS", "${summary.totalPlays}", Color(0xFFFF9DE2), Modifier.weight(1f))
                    ProfileStatTile("STREAK", "${summary.activeStreakDays}d", Color(0xFFCCFF00), Modifier.weight(1f))
                    ProfileStatTile("AVG BPM", "${summary.averageBpm}", Color(0xFFFFD84D), Modifier.weight(1f))
                }

                if (summary.topArtists.isNotEmpty()) {
                    Text("TOP ARTISTS AFFINITY", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                    summary.topArtists.forEachIndexed { idx, (artist, score) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.palette.surface2)
                                .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Text("#${idx + 1}  $artist", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontWeight = FontWeight.Black, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f), softWrap = false)
                            Text("$score PLAYS", color = Color(0xFF7CD4FF), fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                if (summary.topGenres.isNotEmpty()) {
                    Text("SONIC GENRE DNA", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        summary.topGenres.forEach { (g, c) ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFCCFF00))
                                    .border(1.6.dp, Color(0xFF111114), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Text("$g ($c)", color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun ProfileStatTile(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    val tokens = LocalOrngTokens.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.palette.surface2)
            .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
            .padding(vertical = 10.dp, horizontal = 6.dp),
    ) {
        Text(value, color = accent, fontFamily = tokens.displayFont, fontSize = 18.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        Text(label, color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 8.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
    }
}
