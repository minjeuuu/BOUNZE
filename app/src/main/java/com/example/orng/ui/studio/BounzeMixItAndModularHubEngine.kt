package com.example.orng.ui.studio

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.data.TrackEntity
import com.example.orng.ui.BounzeFullBleedDialog
import com.example.orng.ui.BrutalModalTopHeader
import com.example.ui.theme.LocalOrngTokens
import java.util.Locale

/**
 * Modular Hub Shelf Registry & Interactive Mix-It Smart Playlist Generator.
 *
 * Lets listeners:
 *  1. Craft instant personalized Mix-It sessions by Mood, Era/Decade, BPM window, Familiarity vs Discovery ratio, and Favorites bias.
 *  2. Toggle & reorder every Music Hub & Explore shelf dynamically with persisted preferences.
 */
object BounzeModularHubRegistry {

    private const val PREFS_NAME = "bounze_modular_hub_shelves_v1"

    data class HubModuleBlock(
        val id: String,
        val title: String,
        val category: String,
        val defaultVisible: Boolean = true,
    )

    val defaultModules: List<HubModuleBlock> = listOf(
        HubModuleBlock("bounzeback_pill", "Bounzeback & 16-Platform Row", "HERO", true),
        HubModuleBlock("jump_back_in", "Jump Back In 2x3 Cover Grid", "PERSONAL", true),
        HubModuleBlock("artists_spotlight", "Artists Spotlight Shelf", "DISCOVERY", true),
        HubModuleBlock("featured_carousel", "Featured Editorial Carousel", "HERO", true),
        HubModuleBlock("recents_pager", "Recents 4-Row Pager", "PERSONAL", true),
        HubModuleBlock("find_mood", "Find Your Mood (28 Vibes)", "MOOD", true),
        HubModuleBlock("mixed_for_you", "Mixed For You Supermixes", "ALGO", true),
        HubModuleBlock("synced_playlists", "Synced Multi-Platform Playlists", "LIBRARY", true),
        HubModuleBlock("daily_discover", "Daily Discover Feed", "ALGO", true),
        HubModuleBlock("top_songs", "Top Songs & Charts", "CHARTS", true),
        HubModuleBlock("albums_for_you", "Albums For You", "DISCOVERY", true),
        HubModuleBlock("offline_studio_lab", "Offline 48 kHz Studio Lab", "STUDIO", true),
    )

    fun loadHiddenIds(context: Context): Set<String> =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getStringSet("hidden_modules", emptySet())
            .orEmpty()

    fun setModuleVisible(context: Context, moduleId: String, visible: Boolean): Set<String> {
        val next = loadHiddenIds(context).toMutableSet()
        if (visible) next.remove(moduleId) else next.add(moduleId)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet("hidden_modules", next)
            .apply()
        return next
    }

    data class MixItCriteria(
        val selectedMoods: Set<String> = setOf("Focus"),
        val selectedDecade: String = "ANY",
        val minBpm: Int = 70,
        val maxBpm: Int = 160,
        val discoveryRatio: Float = 0.35f,
        val favoritesBoost: Boolean = true,
        val targetTrackCount: Int = 25,
    )

    /** Scores and builds a balanced Mix-It playlist from the local library matching [criteria]. */
    fun generateMixItPlaylist(tracks: List<TrackEntity>, criteria: MixItCriteria): List<TrackEntity> {
        if (tracks.isEmpty()) return emptyList()
        val decadeStart = criteria.selectedDecade.removeSuffix("s").toIntOrNull()
        val scored = tracks.map { t ->
            var score = 10.0
            if (t.bpm in criteria.minBpm..criteria.maxBpm) score += 28.0
            else score -= (kotlin.math.min(kotlin.math.abs(t.bpm - criteria.minBpm), kotlin.math.abs(t.bpm - criteria.maxBpm)) * 0.25)

            if (decadeStart != null && t.year in decadeStart..(decadeStart + 9)) score += 24.0
            val hay = "${t.genre} ${t.moodTags} ${t.title}".lowercase(Locale.US)
            criteria.selectedMoods.forEach { m ->
                if (hay.contains(m.lowercase(Locale.US))) score += 22.0
            }
            if (criteria.favoritesBoost && t.isFavorite) score += 16.0
            // Familiarity vs Discovery balance
            val isFamiliar = t.playCount >= 3
            score += if (isFamiliar) (1.0 - criteria.discoveryRatio) * 18.0 else criteria.discoveryRatio * 18.0
            // Slight deterministic tie-break jitter for fresh mixes
            score += ((t.id.hashCode() and 0xFF) / 255.0) * 6.0
            t to score
        }
        return scored.sortedByDescending { it.second }.take(criteria.targetTrackCount).map { it.first }
    }
}

/**
 * Full-Screen Edge-to-Edge Interactive Mix-It Smart Playlist Builder Dialog.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BounzeMixItStudioDialog(
    tracks: List<TrackEntity>,
    onPlayMix: (List<TrackEntity>) -> Unit,
    onDismiss: () -> Unit,
    onShowToast: (String) -> Unit = {},
) {
    val tokens = LocalOrngTokens.current
    val moods = listOf("Focus", "Chill", "Workout", "Late Night", "Pop", "Indie", "Lo-Fi", "Rock", "R&B", "K-Pop", "J-Pop", "C-Pop", "Acoustic", "Electronic")
    val decades = listOf("ANY", "1980s", "1990s", "2000s", "2010s", "2020s")

    var selectedMoods by remember { mutableStateOf(setOf("Focus", "Chill")) }
    var selectedDecade by remember { mutableStateOf("ANY") }
    var minBpm by remember { mutableFloatStateOf(75f) }
    var maxBpm by remember { mutableFloatStateOf(150f) }
    var discoveryRatio by remember { mutableFloatStateOf(0.4f) }
    var favoritesBoost by remember { mutableStateOf(true) }

    val previewMix = remember(tracks, selectedMoods, selectedDecade, minBpm, maxBpm, discoveryRatio, favoritesBoost) {
        BounzeModularHubRegistry.generateMixItPlaylist(
            tracks = tracks,
            criteria = BounzeModularHubRegistry.MixItCriteria(
                selectedMoods = selectedMoods,
                selectedDecade = selectedDecade,
                minBpm = minBpm.toInt(),
                maxBpm = maxBpm.toInt().coerceAtLeast(minBpm.toInt() + 10),
                discoveryRatio = discoveryRatio,
                favoritesBoost = favoritesBoost,
                targetTrackCount = 25,
            ),
        )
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
                title = "MIX-IT SMART STUDIO",
                subtitle = "${previewMix.size} MATCHED TRACKS | ${minBpm.toInt()}-${maxBpm.toInt()} BPM",
                headerBg = Color(0xFFFF9DE2),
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
                Text("SELECT VIBES & GENRES", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    moods.forEach { mood ->
                        val active = mood in selectedMoods
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) Color(0xFFCCFF00) else tokens.palette.surface2)
                                .border(if (active) 2.dp else 1.4.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                                .clickable {
                                    selectedMoods = if (active && selectedMoods.size > 1) selectedMoods - mood else selectedMoods + mood
                                }
                                .padding(horizontal = 11.dp, vertical = 7.dp),
                        ) {
                            Text(mood, color = if (active) Color(0xFF111114) else tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }

                Text("ERA / DECADE FILTER", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    decades.forEach { dec ->
                        val active = dec == selectedDecade
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (active) Color(0xFF7CD4FF) else tokens.palette.surface2)
                                .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(9.dp))
                                .clickable { selectedDecade = dec }
                                .padding(vertical = 8.dp),
                        ) {
                            Text(dec, color = if (active) Color(0xFF111114) else tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.palette.surface2)
                        .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("TEMPO FLOOR", color = tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
                        Text("${minBpm.toInt()} BPM", color = Color(0xFFCCFF00), fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
                    }
                    Slider(
                        value = minBpm,
                        onValueChange = { minBpm = it; if (maxBpm < it + 10f) maxBpm = (it + 10f).coerceAtMost(200f) },
                        valueRange = 50f..180f,
                        colors = SliderDefaults.colors(thumbColor = Color(0xFFCCFF00), activeTrackColor = Color(0xFFCCFF00)),
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("TEMPO CEILING", color = tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
                        Text("${maxBpm.toInt()} BPM", color = Color(0xFF7CD4FF), fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
                    }
                    Slider(
                        value = maxBpm,
                        onValueChange = { maxBpm = it.coerceAtLeast(minBpm + 10f) },
                        valueRange = 60f..200f,
                        colors = SliderDefaults.colors(thumbColor = Color(0xFF7CD4FF), activeTrackColor = Color(0xFF7CD4FF)),
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("FAMILIAR <-> DISCOVERY", color = tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
                        Text("${(discoveryRatio * 100).toInt()}% FRESH", color = Color(0xFFFF9DE2), fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
                    }
                    Slider(
                        value = discoveryRatio,
                        onValueChange = { discoveryRatio = it },
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(thumbColor = Color(0xFFFF9DE2), activeTrackColor = Color(0xFFFF9DE2)),
                    )
                }

                // Preview queue tracks
                if (previewMix.isNotEmpty()) {
                    Text("LIVE MIX PREVIEW (${previewMix.size} TRACKS)", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                    previewMix.take(6).forEachIndexed { idx, t ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(tokens.palette.surface2)
                                .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                                .padding(horizontal = 11.dp, vertical = 8.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${idx + 1}. ${t.title}", color = tokens.palette.ink, fontWeight = FontWeight.Black, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                Text("${t.artist} | ${t.bpm} BPM | ${t.genre}", color = tokens.palette.inkMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                            }
                            Icon(Icons.Rounded.Tune, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFCCFF00))
                            .border(2.dp, Color(0xFF111114), RoundedCornerShape(12.dp))
                            .clickable(enabled = previewMix.isNotEmpty()) {
                                onPlayMix(previewMix)
                                onShowToast("Launching Mix-It (${previewMix.size} tracks)")
                                onDismiss()
                            }
                            .padding(vertical = 12.dp),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF111114), modifier = Modifier.size(18.dp))
                        Text("PLAY MIX NOW", color = Color(0xFF111114), fontFamily = tokens.displayFont, fontWeight = FontWeight.Black, fontSize = 13.sp)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        modifier = Modifier
                            .weight(0.75f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF7CD4FF))
                            .border(2.dp, Color(0xFF111114), RoundedCornerShape(12.dp))
                            .clickable(enabled = previewMix.isNotEmpty()) {
                                onPlayMix(previewMix.shuffled())
                                onShowToast("Shuffling Mix-It session")
                                onDismiss()
                            }
                            .padding(vertical = 12.dp),
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = Color(0xFF111114), modifier = Modifier.size(16.dp))
                        Text("SHUFFLE", color = Color(0xFF111114), fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.5.sp)
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}
