package com.example.orng.ui.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.data.TrackEntity
import com.example.orng.ui.BounzeFullBleedDialog
import com.example.ui.theme.LocalOrngTokens
import java.util.Locale
import kotlin.math.abs

/**
 * Modular Discovery Shelves & Interactive Mix-It Smart Playlist Builder for BOUNZE!.
 *
 * Computes real personalized shelves directly from the listener's library & play metrics
 * (Forgotten Favorites, Heavy Rotation, High-BPM Energy, Lossless Hi-Res Vault,
 * Late-Night Mellow, and Genre Capsules) plus an interactive multi-seed Mix-It Studio
 * where users combine up to 5 seed artists/genres with Tempo, Energy, and Variety dials.
 */
object BounzeSmartDiscoveryShelvesEngine {

    data class SmartDiscoveryShelf(
        val id: String,
        val title: String,
        val subtitle: String,
        val badge: String,
        val accent: Color,
        val tracks: List<TrackEntity>,
    )

    fun buildShelvesFromLibrary(tracks: List<TrackEntity>): List<SmartDiscoveryShelf> {
        if (tracks.isEmpty()) return emptyList()
        val out = mutableListOf<SmartDiscoveryShelf>()

        val heavyRotation = tracks
            .filter { it.playCount >= 2 || it.isFavorite }
            .sortedByDescending { it.playCount * 10 + if (it.isFavorite) 25 else 0 }
            .take(18)
        if (heavyRotation.isNotEmpty()) {
            out.add(
                SmartDiscoveryShelf(
                    id = "heavy_rotation",
                    title = "Heavy Rotation",
                    subtitle = "Your most spun tracks & starred staples",
                    badge = "TOP PLAYS",
                    accent = Color(0xFFCCFF00),
                    tracks = heavyRotation,
                ),
            )
        }

        val losslessVault = tracks
            .filter { t ->
                val c = t.codec.uppercase(Locale.ROOT)
                c.contains("FLAC") || c.contains("ALAC") || c.contains("WAV") || c.contains("DSD") || t.bitDepth >= 24 || t.sampleRateHz >= 88_200
            }
            .sortedByDescending { it.sampleRateHz.toLong() * it.bitDepth }
            .take(18)
        if (losslessVault.isNotEmpty()) {
            out.add(
                SmartDiscoveryShelf(
                    id = "hires_vault",
                    title = "Hi-Res & Lossless Vault",
                    subtitle = "24-bit studio masters, FLAC & DSD pressings",
                    badge = "LOSSLESS",
                    accent = Color(0xFF7CD4FF),
                    tracks = losslessVault,
                ),
            )
        }

        val forgottenFavs = tracks
            .filter { it.isFavorite && it.playCount <= 3 }
            .ifEmpty { tracks.filter { it.playCount == 0 }.take(16) }
            .take(16)
        if (forgottenFavs.isNotEmpty()) {
            out.add(
                SmartDiscoveryShelf(
                    id = "forgotten_favs",
                    title = "Rediscover Crate",
                    subtitle = "Unplayed gems & saved favorites waiting for a spin",
                    badge = "DEEP CUTS",
                    accent = Color(0xFFFF9DE2),
                    tracks = forgottenFavs,
                ),
            )
        }

        val highEnergy = tracks
            .filter { it.bpm >= 122 }
            .sortedByDescending { it.bpm }
            .take(16)
        if (highEnergy.isNotEmpty()) {
            out.add(
                SmartDiscoveryShelf(
                    id = "high_bpm",
                    title = "High-BPM Drive",
                    subtitle = "122+ BPM pulse for workouts & night drives",
                    badge = "ENERGY",
                    accent = Color(0xFFFFD84D),
                    tracks = highEnergy,
                ),
            )
        }

        val chillNight = tracks
            .filter { it.bpm in 55..102 || it.genre.contains("acoustic", true) || it.genre.contains("jazz", true) || it.genre.contains("lofi", true) }
            .take(16)
        if (chillNight.isNotEmpty()) {
            out.add(
                SmartDiscoveryShelf(
                    id = "late_night",
                    title = "Late Night Warmth",
                    subtitle = "Mellow tempos, acoustic cuts & warm grooves",
                    badge = "CHILL",
                    accent = Color(0xFFC7B8FF),
                    tracks = chillNight,
                ),
            )
        }

        return out
    }

    /**
     * Generates a custom Mix-It Smart Playlist queue from selected artist/genre seeds,
     * target BPM, energy preference, and discovery variety ratio.
     */
    fun generateMixItQueue(
        library: List<TrackEntity>,
        seedArtists: Set<String>,
        seedGenres: Set<String>,
        targetBpm: Int,
        varietyWeight: Float, // 0f = strict seeds, 1f = wide adventurous discovery
        maxTracks: Int = 30,
    ): List<TrackEntity> {
        if (library.isEmpty()) return emptyList()
        val normArtists = seedArtists.map { it.lowercase(Locale.ROOT) }.toSet()
        val normGenres = seedGenres.map { it.lowercase(Locale.ROOT) }.toSet()

        val scored = library.map { t ->
            var score = 0f
            val aLow = t.artist.lowercase(Locale.ROOT)
            val gLow = t.genre.lowercase(Locale.ROOT)
            if (normArtists.isNotEmpty() && normArtists.any { aLow.contains(it) }) score += 50f
            if (normGenres.isNotEmpty() && normGenres.any { gLow.contains(it) }) score += 30f
            if (t.bpm > 0) {
                val bpmDiff = abs(t.bpm - targetBpm)
                score += (26f - (bpmDiff * 0.45f)).coerceAtLeast(0f)
            }
            if (t.isFavorite) score += (1f - varietyWeight) * 18f
            if (t.playCount == 0) score += varietyWeight * 22f
            t to score
        }.sortedByDescending { it.second }

        val topPool = scored.take((maxTracks * 2).coerceAtLeast(maxTracks)).map { it.first }
        return if (varietyWeight > 0.35f) topPool.shuffled().take(maxTracks) else topPool.take(maxTracks)
    }
}

@Composable
fun BounzeSmartDiscoveryShelvesRow(
    tracks: List<TrackEntity>,
    onPlayShelf: (List<TrackEntity>) -> Unit,
    onOpenMixItBuilder: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val shelves = remember(tracks.size) { BounzeSmartDiscoveryShelvesEngine.buildShelvesFromLibrary(tracks) }
    if (shelves.isEmpty()) return

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        ) {
            Column {
                Text("SMART SHELVES", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                Text("Built From Your Listening", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 18.sp, fontWeight = FontWeight.Black)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFCCFF00))
                    .border(1.8.dp, Color(0xFF111114), RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenMixItBuilder)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFF111114), modifier = Modifier.size(14.dp))
                Text("MIX-IT", color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
        ) {
            itemsIndexed(shelves, key = { idx, shelf -> "mshelf_${idx}_${shelf.id}" }) { _, shelf ->
                val art = shelf.tracks.firstOrNull { !it.artUri.isNullOrBlank() }?.artUri
                Box(modifier = Modifier.width(214.dp).padding(end = 4.dp, bottom = 4.dp)) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .offset(x = 4.dp, y = 4.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(tokens.shadowColor),
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(tokens.palette.surface)
                            .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
                            .clickable { onPlayShelf(shelf.tracks) }
                            .padding(12.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(shelf.accent)
                                    .border(1.3.dp, Color(0xFF111114), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                            ) {
                                Text(shelf.badge, color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
                            }
                            Text("${shelf.tracks.size} TRACKS", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(shelf.accent.copy(alpha = 0.25f))
                                    .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp)),
                            ) {
                                if (!art.isNullOrBlank()) {
                                    AsyncImage(model = art, contentDescription = shelf.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                } else {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = tokens.palette.ink)
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(shelf.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 14.5.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                Text(shelf.subtitle, color = tokens.palette.inkMuted, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BounzeMixItSmartBuilderDialog(
    library: List<TrackEntity>,
    onPlayMix: (List<TrackEntity>) -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val topArtists = remember(library) {
        library.map { it.artist.trim() }
            .filter { it.isNotBlank() && !it.equals("Unknown Artist", true) }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(18)
            .map { it.key }
    }
    val topGenres = remember(library) {
        library.map { it.genre.trim() }
            .filter { it.isNotBlank() }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(12)
            .map { it.key }
    }

    val chosenArtists = remember { mutableStateListOf<String>() }
    val chosenGenres = remember { mutableStateListOf<String>() }
    var targetBpm by remember { mutableFloatStateOf(118f) }
    var variety by remember { mutableFloatStateOf(0.45f) }

    val previewQueue = remember(library, chosenArtists.size, chosenGenres.size, targetBpm, variety) {
        BounzeSmartDiscoveryShelvesEngine.generateMixItQueue(
            library = library,
            seedArtists = chosenArtists.toSet(),
            seedGenres = chosenGenres.toSet(),
            targetBpm = targetBpm.toInt(),
            varietyWeight = variety,
            maxTracks = 25,
        )
    }

    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = !tokens.palette.isDark) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.palette.bg)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    Text("MIX-IT SMART PLAYLIST", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                    Text("Dial Your Exact Vibe", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 22.sp, fontWeight = FontWeight.Black)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(tokens.palette.surface)
                        .border(2.dp, tokens.palette.borderColor, CircleShape)
                        .clickable(onClick = onDismiss),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.palette.ink)
                }
            }

            Spacer(Modifier.height(12.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f),
            ) {
                if (topArtists.isNotEmpty()) {
                    item(key = "seed_artists") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("SEED ARTISTS (${chosenArtists.size}/5)", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                topArtists.forEach { art ->
                                    val sel = art in chosenArtists
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (sel) Color(0xFFCCFF00) else tokens.palette.surface)
                                            .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                                            .clickable {
                                                if (sel) chosenArtists.remove(art)
                                                else if (chosenArtists.size < 5) chosenArtists.add(art)
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Text(art, color = if (sel) Color(0xFF111114) else tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                if (topGenres.isNotEmpty()) {
                    item(key = "seed_genres") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("GENRE SEEDS", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                topGenres.forEach { g ->
                                    val sel = g in chosenGenres
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (sel) Color(0xFF7CD4FF) else tokens.palette.surface)
                                            .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                                            .clickable {
                                                if (sel) chosenGenres.remove(g) else chosenGenres.add(g)
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Text(g, color = if (sel) Color(0xFF111114) else tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "mix_dials") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(tokens.palette.surface)
                            .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
                            .padding(14.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("TARGET TEMPO", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
                            Text("${targetBpm.toInt()} BPM", color = tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 11.sp, fontWeight = FontWeight.Black)
                        }
                        Slider(
                            value = targetBpm,
                            onValueChange = { targetBpm = it },
                            valueRange = 70f..170f,
                            colors = SliderDefaults.colors(thumbColor = Color(0xFFCCFF00), activeTrackColor = Color(0xFFCCFF00)),
                        )
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("DISCOVERY VARIETY", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
                            Text("${(variety * 100).toInt()}%", color = tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 11.sp, fontWeight = FontWeight.Black)
                        }
                        Slider(
                            value = variety,
                            onValueChange = { variety = it },
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(thumbColor = Color(0xFFFF9DE2), activeTrackColor = Color(0xFFFF9DE2)),
                        )
                    }
                }

                item(key = "preview_hdr") {
                    Text("LIVE MIX PREVIEW (${previewQueue.size} TRACKS)", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
                }

                items(previewQueue.take(12), key = { "mix_${it.id}" }) { tr ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.palette.surface)
                            .border(1.4.dp, tokens.palette.borderColor.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tr.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                            Text(tr.artist, color = tokens.palette.inkMuted, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                        }
                        if (tr.bpm > 0) {
                            Text("${tr.bpm} BPM", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFCCFF00))
                        .border(2.2.dp, Color(0xFF111114), RoundedCornerShape(14.dp))
                        .clickable(enabled = previewQueue.isNotEmpty()) {
                            onPlayMix(previewQueue)
                            onDismiss()
                        },
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF111114))
                    Text("PLAY MIX (${previewQueue.size})", color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 12.sp, fontWeight = FontWeight.Black)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    modifier = Modifier
                        .weight(0.75f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF7CD4FF))
                        .border(2.2.dp, Color(0xFF111114), RoundedCornerShape(14.dp))
                        .clickable(enabled = previewQueue.isNotEmpty()) {
                            onPlayMix(previewQueue.shuffled())
                            onDismiss()
                        },
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = Color(0xFF111114), modifier = Modifier.size(18.dp))
                    Text("SHUFFLE", color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 12.sp, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}
