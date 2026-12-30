package com.example.orng.ui.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.orng.online.BounzeGlobalBroadcastSuperDirectory
import com.example.orng.ui.BounzeFullBleedDialog
import com.example.ui.theme.LocalOrngTokens
import java.util.Locale

/**
 * Interactive Global Broadcast Super-Directory Explorer for BOUNZE!.
 *
 * Lets listeners browse and tune live lossless FLAC Radio streams (Radio Browser FLAC, SomaFM,
 * NTS Radio Live 1 & 2) and inspect all 63+ dynamic worldwide IPTV-org / Free-TV / FAST TV
 * provider directories (including Philippines, K-Pop/KR, JP, CN, TW, US, UK, Europe & LATAM).
 */
@Composable
fun BounzeBroadcastSuperDirectoryDialog(
    onPlayLiveStream: (title: String, streamUrl: String, genre: String) -> Unit,
    onShowToast: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    var activeTab by remember { mutableIntStateOf(0) } // 0=LOSSLESS FLAC RADIO, 1=SOMAFM & NTS, 2=GLOBAL TV PROVIDERS
    var flacStations by remember { mutableStateOf<List<BounzeGlobalBroadcastSuperDirectory.LiveRadioDirectoryEntry>>(emptyList()) }
    var indieStations by remember { mutableStateOf<List<BounzeGlobalBroadcastSuperDirectory.LiveRadioDirectoryEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var tvRegionFilter by remember { mutableStateOf("ALL") }

    LaunchedEffect(Unit) {
        loading = true
        flacStations = runCatching { BounzeGlobalBroadcastSuperDirectory.fetchLosslessFlacRadioStations(45) }.getOrDefault(emptyList())
        val soma = runCatching { BounzeGlobalBroadcastSuperDirectory.fetchSomaFmDirectory() }.getOrDefault(emptyList())
        val nts = runCatching { BounzeGlobalBroadcastSuperDirectory.fetchNtsLiveChannels() }.getOrDefault(emptyList())
        indieStations = nts + soma
        loading = false
    }

    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = !tokens.palette.isDark) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.palette.bg)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text("WORLDWIDE BROADCAST DIRECTORY", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                    Text("FLAC Radio & Global TV Feeds", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 21.sp, fontWeight = FontWeight.Black)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(38.dp).clip(CircleShape).background(tokens.palette.surface).border(2.dp, tokens.palette.borderColor, CircleShape).clickable(onClick = onDismiss),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.palette.ink)
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
                listOf("FLAC RADIO (${flacStations.size})", "NTS & SOMAFM (${indieStations.size})", "TV FEEDS (${BounzeGlobalBroadcastSuperDirectory.tvDirectoryFeeds.size})").forEachIndexed { idx, lbl ->
                    val sel = activeTab == idx
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) Color(0xFFCCFF00) else tokens.palette.surface)
                            .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                            .clickable { activeTab = idx }
                            .padding(vertical = 8.dp),
                    ) {
                        Text(lbl, color = if (sel) Color(0xFF111114) else tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            when (activeTab) {
                0 -> {
                    if (loading && flacStations.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("QUERYING LOSSLESS FLAC RADIO DIRECTORIES...", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 11.sp, fontWeight = FontWeight.Black)
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                            itemsIndexed(flacStations, key = { idx, st -> "flac_${idx}_${st.id}" }) { _, st ->
                                BroadcastRadioStationRow(st = st, accent = Color(0xFF7CD4FF)) {
                                    onPlayLiveStream(st.name, st.streamUrl, st.genre.ifBlank { "Lossless FLAC Radio" })
                                    onShowToast("Tuning FLAC stream: ${st.name}")
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (loading && indieStations.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("LOADING SOMAFM & NTS LIVE SCHEDULES...", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 11.sp, fontWeight = FontWeight.Black)
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                            itemsIndexed(indieStations, key = { idx, st -> "indie_${idx}_${st.id}" }) { _, st ->
                                BroadcastRadioStationRow(st = st, accent = Color(0xFFFF9DE2)) {
                                    onPlayLiveStream(st.name, st.streamUrl, st.genre.ifBlank { st.sourceDirectory })
                                    onShowToast("Tuning live broadcast: ${st.name}")
                                }
                            }
                        }
                    }
                }
                else -> {
                    val regions = listOf("ALL", "PH", "FAST", "GLOBAL", "MUSIC", "KR", "JP", "CN", "US", "GB")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                        regions.forEach { reg ->
                            val on = tvRegionFilter == reg
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (on) Color(0xFF7CD4FF) else tokens.palette.surface)
                                    .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(8.dp))
                                    .clickable { tvRegionFilter = reg }
                                    .padding(horizontal = 9.dp, vertical = 5.dp),
                            ) {
                                Text(reg, color = if (on) Color(0xFF111114) else tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    val feeds = remember(tvRegionFilter) {
                        if (tvRegionFilter == "ALL") BounzeGlobalBroadcastSuperDirectory.tvDirectoryFeeds
                        else BounzeGlobalBroadcastSuperDirectory.tvDirectoryFeeds.filter { it.regionOrCategory.equals(tvRegionFilter, true) }
                    }
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        itemsIndexed(feeds, key = { idx, feed -> "tvfeed_${idx}_${feed.id}" }) { _, feed ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(tokens.palette.surface)
                                    .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(13.dp))
                                    .clickable {
                                        onPlayLiveStream(feed.title, feed.playlistUrl, "Live TV Directory (${feed.regionOrCategory})")
                                        onShowToast("Loaded TV feed: ${feed.title}")
                                    }
                                    .padding(11.dp),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFFCCFF00)).border(1.5.dp, Color(0xFF111114), RoundedCornerShape(10.dp)),
                                ) {
                                    Icon(Icons.Rounded.LiveTv, contentDescription = null, tint = Color(0xFF111114), modifier = Modifier.size(20.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(feed.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 14.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                    Text("${feed.regionOrCategory}  |  ${feed.format} Live Directory", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BroadcastRadioStationRow(
    st: BounzeGlobalBroadcastSuperDirectory.LiveRadioDirectoryEntry,
    accent: Color,
    onPlay: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(tokens.palette.surface)
            .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(13.dp))
            .clickable(onClick = onPlay)
            .padding(11.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(38.dp).clip(CircleShape).background(accent).border(1.5.dp, Color(0xFF111114), CircleShape),
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = "Tune", tint = Color(0xFF111114), modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(st.name, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 13.5.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
            Text(
                text = st.nowPlayingHint.ifBlank { "${st.countryCode} | ${st.genre}" },
                color = tokens.palette.inkMuted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(tokens.palette.surface2)
                .border(1.2.dp, tokens.palette.borderColor, RoundedCornerShape(6.dp))
                .padding(horizontal = 6.dp, vertical = 3.dp),
        ) {
            Text("${st.codec} ${st.bitrateKbps}k", color = tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
        }
    }
}
