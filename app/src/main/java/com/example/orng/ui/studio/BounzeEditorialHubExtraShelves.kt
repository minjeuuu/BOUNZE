package com.example.orng.ui.studio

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.data.BounzeTasteHistoryAndQueueUndoEngine
import com.example.ui.theme.LocalOrngTokens
import java.util.Locale

/**
 * Editorial Hub Discovery Modules for BOUNZE! Music & Video Hub:
 *  - 15 Interactive Mood & Genre Chips (K-Pop, C-Pop, J-Pop, OPM, Rock, Eurovision/JESC, City Pop, Lo-Fi, etc.)
 *  - 18-Country Live Charts Switcher (PH, Global, KR, JP, CN, TW, US, UK, IT, ES, FR, DE, BR, IN, ID, VN, TH, AU)
 *  - Time-of-Day Personalized Taste Spotlight powered by `TimeOfDayTasteStore`
 *  - Archival, Regional & Physical Bonus Discography Quick-Jump Cards
 */
object BounzeEditorialHubCatalog {

    data class MoodChipSpec(
        val id: String,
        val label: String,
        val querySeed: String,
        val accent: Color,
    )

    data class CountryChartSpec(
        val code: String,
        val country: String,
        val chartQuery: String,
        val accent: Color,
    )

    data class ArchivalSpotlightCard(
        val id: String,
        val title: String,
        val subtitle: String,
        val searchQuery: String,
        val badge: String,
        val accent: Color,
    )

    val moodChips: List<MoodChipSpec> = listOf(
        MoodChipSpec("focus", "Focus", "instrumental focus lo-fi beats", Color(0xFF7CD4FF)),
        MoodChipSpec("workout", "Workout", "high energy workout pop rock", Color(0xFFCCFF00)),
        MoodChipSpec("late_night", "Late Night", "midnight r&b chill synth", Color(0xFFC7B8FF)),
        MoodChipSpec("emotional", "Emotional", "emotional rock ballad anthem", Color(0xFFFF9DE2)),
        MoodChipSpec("kpop", "K-Pop", "k-pop latest hits", Color(0xFFFF76B8)),
        MoodChipSpec("cpop", "C-Pop", "c-pop mandopop hits", Color(0xFFFFD84D)),
        MoodChipSpec("jpop", "J-Pop", "j-pop anime city pop", Color(0xFF8CFF9B)),
        MoodChipSpec("opm", "OPM / Pinoy", "OPM Filipino pop indie rock", Color(0xFF7CD4FF)),
        MoodChipSpec("rock", "Rock / Band", "modern rock band anthem", Color(0xFFFF8A65)),
        MoodChipSpec("citypop", "City Pop", "80s japanese city pop vinyl", Color(0xFFFF9DE2)),
        MoodChipSpec("jesc", "Eurovision & JESC", "Eurovision Junior Eurovision hits", Color(0xFFCCFF00)),
        MoodChipSpec("rnb", "R&B / Soul", "neo soul contemporary r&b", Color(0xFFC7B8FF)),
        MoodChipSpec("jazz", "Jazz Lounge", "tokyo jazz piano trio", Color(0xFFFFD84D)),
        MoodChipSpec("classical", "Classical", "orchestral classical studio", Color(0xFFFAF6EE)),
        MoodChipSpec("electronic", "Electronic", "melodic house synthwave", Color(0xFF00F5B8)),
    )

    val countryCharts: List<CountryChartSpec> = listOf(
        CountryChartSpec("PH", "Philippines", "Top 50 Philippines OPM Pop", Color(0xFFCCFF00)),
        CountryChartSpec("GL", "Global", "Global Top 50 Hits", Color(0xFF7CD4FF)),
        CountryChartSpec("KR", "South Korea", "Melon Top 50 Korea K-Pop", Color(0xFFFF76B8)),
        CountryChartSpec("JP", "Japan", "Oricon Top 50 Japan J-Pop", Color(0xFFFFD84D)),
        CountryChartSpec("CN", "China", "QQ Music Top 50 China C-Pop", Color(0xFFFF8A65)),
        CountryChartSpec("TW", "Taiwan", "KKBOX Top 50 Taiwan", Color(0xFF8CFF9B)),
        CountryChartSpec("US", "United States", "Billboard Hot 100 USA", Color(0xFFC7B8FF)),
        CountryChartSpec("GB", "United Kingdom", "UK Official Charts Top 40", Color(0xFF7CD4FF)),
        CountryChartSpec("IT", "Italy", "FIMI Top 50 Italia", Color(0xFFCCFF00)),
        CountryChartSpec("ES", "Spain", "PROMUSICAE Top 50 Spain", Color(0xFFFFD84D)),
        CountryChartSpec("FR", "France", "SNEP Top 50 France", Color(0xFFFF9DE2)),
        CountryChartSpec("DE", "Germany", "Offizielle Charts Germany", Color(0xFF8CFF9B)),
        CountryChartSpec("BR", "Brazil", "Top 50 Brazil", Color(0xFFCCFF00)),
        CountryChartSpec("IN", "India", "Top 50 India Bollywood Indie", Color(0xFFFF8A65)),
        CountryChartSpec("ID", "Indonesia", "Top 50 Indonesia Pop", Color(0xFF7CD4FF)),
        CountryChartSpec("VN", "Vietnam", "Top 50 Vietnam V-Pop", Color(0xFFFF76B8)),
        CountryChartSpec("TH", "Thailand", "Top 50 Thailand T-Pop", Color(0xFFC7B8FF)),
        CountryChartSpec("AU", "Australia", "ARIA Top 50 Australia", Color(0xFFFFD84D)),
    )

    val archivalSpotlights: List<ArchivalSpotlightCard> = listOf(
        ArchivalSpotlightCard("cpop_vault", "C-Pop Complete Vault", "R1SE, UNINE, NINE PERCENT, INTO1 & THE9", "R1SE", "REGIONAL", Color(0xFFFFD84D)),
        ArchivalSpotlightCard("jesc_archive", "Eurovision & JESC Archive", "Malta 2014 & European Song Contest editions", "Junior Eurovision Song Contest 2014", "ARCHIVE", Color(0xFF7CD4FF)),
        ArchivalSpotlightCard("cd_bonus", "Physical & CD-Only Tracks", "Hidden tracks, rock editions & studio bonuses", "ROMANCE UNTOLD Highway 1009", "CD BONUS", Color(0xFFFF9DE2)),
        ArchivalSpotlightCard("cn_exclusives", "Regional Digital Singles", "Cross-storefront regional & Mandarin releases", "Meaning of Meeting", "MULTI-REGION", Color(0xFFCCFF00)),
    )
}

@Composable
fun BounzeEditorialHubExtraShelves(
    onTriggerSearchQuery: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val tokens = LocalOrngTokens.current
    var selectedMoodId by remember { mutableStateOf("focus") }
    var selectedChartCode by remember { mutableStateOf("PH") }
    val dayWindow = remember { BounzeTasteHistoryAndQueueUndoEngine.TimeOfDayTasteStore.currentWindow() }
    val windowTaste = remember(dayWindow) { BounzeTasteHistoryAndQueueUndoEngine.TimeOfDayTasteStore.topEntriesForCurrentWindow(context, 8) }

    Column(verticalArrangement = Arrangement.spacedBy(18.dp), modifier = modifier.fillMaxWidth()) {
        // 1. Mood & Genre Quick Chips
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "MOODS & GENRES",
                color = tokens.palette.inkMuted,
                fontFamily = tokens.monoFont,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(BounzeEditorialHubCatalog.moodChips, key = { idx, chip -> "mood_${idx}_${chip.id}" }) { _, chip ->
                    val sel = selectedMoodId == chip.id
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (sel) chip.accent else tokens.palette.surface)
                            .border(if (sel) 2.dp else 1.4.dp, tokens.palette.borderColor, CircleShape)
                            .clickable {
                                selectedMoodId = chip.id
                                onTriggerSearchQuery(chip.querySeed)
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = chip.label,
                            color = if (sel) Color(0xFF111114) else tokens.palette.ink,
                            fontFamily = tokens.displayFont,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Black,
                        )
                    }
                }
            }
        }

        // 2. Time-of-Day Taste Spotlight (when history exists)
        if (windowTaste.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 20.dp),
                ) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, tint = Color(0xFFCCFF00), modifier = Modifier.size(15.dp))
                    Text(
                        text = dayWindow.label.uppercase(Locale.US),
                        color = tokens.palette.ink,
                        fontFamily = tokens.displayFont,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(windowTaste, key = { idx, entry -> "wt_${idx}_${entry.key}" }) { _, entry ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .width(210.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(tokens.palette.surface)
                                .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                                .clickable { onTriggerSearchQuery("${entry.displayTitle} ${entry.artist}") }
                                .padding(10.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFCCFF00))
                                    .border(1.5.dp, Color(0xFF111114), CircleShape),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF111114), modifier = Modifier.size(18.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.displayTitle, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 13.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                Text(entry.artist, color = tokens.palette.inkMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                            }
                        }
                    }
                }
            }
        }

        // 3. 18-Country Global Charts Strip
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 20.dp),
            ) {
                Icon(Icons.Rounded.Public, contentDescription = null, tint = Color(0xFF7CD4FF), modifier = Modifier.size(16.dp))
                Text("CHARTS BY COUNTRY", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 16.sp, fontWeight = FontWeight.Black)
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(BounzeEditorialHubCatalog.countryCharts, key = { idx, chart -> "cc_${idx}_${chart.code}" }) { _, chart ->
                    val sel = selectedChartCode == chart.code
                    Box(modifier = Modifier.padding(end = 3.dp, bottom = 3.dp)) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(x = 3.dp, y = 3.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(tokens.shadowColor),
                        )
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .width(138.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (sel) chart.accent else tokens.palette.surface)
                                .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                                .clickable {
                                    selectedChartCode = chart.code
                                    onTriggerSearchQuery(chart.chartQuery)
                                }
                                .padding(12.dp),
                        ) {
                            Text(chart.code, color = if (sel) Color(0xFF111114) else chart.accent, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
                            Text(chart.country, color = if (sel) Color(0xFF111114) else tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 14.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                            Text("TOP 50 LIVE", color = if (sel) Color(0xFF111114).copy(alpha = 0.72f) else tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 4. Archival & Regional Vault Spotlights
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "ARCHIVAL & REGIONAL VAULT",
                color = tokens.palette.inkMuted,
                fontFamily = tokens.monoFont,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                itemsIndexed(BounzeEditorialHubCatalog.archivalSpotlights, key = { idx, card -> "arch_${idx}_${card.id}" }) { _, card ->
                    Box(modifier = Modifier.padding(end = 3.dp, bottom = 3.dp)) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(x = 3.dp, y = 3.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(tokens.shadowColor),
                        )
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .width(224.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(tokens.palette.surface)
                                .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
                                .clickable { onTriggerSearchQuery(card.searchQuery) }
                                .padding(13.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(card.accent)
                                    .border(1.3.dp, Color(0xFF111114), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                            ) {
                                Text(card.badge, color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
                            }
                            Text(card.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 15.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                            Text(card.subtitle, color = tokens.palette.inkMuted, fontSize = 11.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}
