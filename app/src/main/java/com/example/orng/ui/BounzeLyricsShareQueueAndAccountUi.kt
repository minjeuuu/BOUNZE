package com.example.orng.ui

import coil.compose.AsyncImage
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Immutable
data class ImmersiveLyricLineUi(
    val id: String,
    val startMs: Long,
    val primaryText: String,
    val pronunciationText: String? = null,
    val translationText: String? = null,
    val agentLabel: String? = null,
    val isInterlude: Boolean = false
)

enum class ShareLyricsFormat(val label: String) {
    VIDEO("Video"),
    IMAGE("Image")
}

enum class ShareLyricsCardPreset(val label: String, val bg: Color, val fg: Color, val accent: Color) {
    NEOBRUTAL("Neobrutal", Color(0xFFC8FF2E), Color(0xFF111114), Color(0xFF111114)),
    GRADIENT("Gradient", Color(0xFF2E4759), Color(0xFFFAF9F6), Color(0xFF7AF298)),
    EDITORIAL("Editorial", Color(0xFFFAF9F6), Color(0xFF111114), Color(0xFFFF4D8D)),
    CLASSIC("Classic", Color(0xFF14141A), Color(0xFFFAF9F6), Color(0xFFFFD84D))
}

enum class QueueDiscoveryMode(val label: String) {
    FAMILIAR("Familiar"),
    DISCOVERY("Discovery")
}

@Immutable
data class EditorialQueueItemUi(
    val id: String,
    val title: String,
    val artist: String,
    val coverModel: Any? = null,
    val isActive: Boolean = false
)

@Immutable
data class BounzeUserAccountUi(
    val id: String,
    val displayName: String,
    val handle: String,
    val avatarModel: Any? = null,
    val statusLine: String? = null,
    val isActive: Boolean = false
)

@Composable
private fun LyricsThumb(model: Any?, fallback: Color, modifier: Modifier = Modifier) {
    if (model != null && model.toString().isNotBlank()) {
        AsyncImage(model = model, contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
    } else {
        Box(modifier = modifier.background(fallback))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BounzeImmersiveLyricsReader(
    trackTitle: String,
    artistName: String,
    coverModel: Any? = null,
    lines: List<ImmersiveLyricLineUi>,
    activeLineIndex: Int,
    providerAttribution: String,
    backgroundWash: Color = Color(0xFF1B232B),
    accentColor: Color = Color(0xFFC8FF2E),
    onSeekToMs: (Long) -> Unit = {},
    onOpenProviderPicker: () -> Unit = {},
    onOpenShareLyrics: (List<ImmersiveLyricLineUi>) -> Unit = {},
    onOpenOverflowMenu: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var fullScreenReader by remember { mutableStateOf(false) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIndices by remember { mutableStateOf(setOf<Int>()) }
    var showTranslation by remember { mutableStateOf(false) }
    var showPronunciation by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(backgroundWash, Color(0xFF111318))))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (!selectionMode) fullScreenReader = !fullScreenReader
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                LyricsThumb(
                    model = coverModel,
                    fallback = Color(0xFF282834),
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.8.dp, Color(0xFF111114), RoundedCornerShape(8.dp))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(trackTitle, color = Color(0xFFFAF9F6), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                    Text(artistName, color = Color(0xFFFAF9F6).copy(alpha = 0.72f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFAF9F6).copy(alpha = 0.14f))
                        .border(2.dp, Color(0xFF111114), CircleShape)
                        .clickable {
                            when {
                                selectionMode -> {
                                    selectionMode = false
                                    selectedIndices = emptySet()
                                }
                                fullScreenReader -> {
                                    selectionMode = true
                                    if (activeLineIndex in lines.indices) selectedIndices = setOf(activeLineIndex)
                                }
                                else -> onOpenOverflowMenu()
                            }
                        }
                ) {
                    Text(
                        text = if (selectionMode) "X" else if (fullScreenReader) "SH" else "...",
                        color = Color(0xFFFAF9F6),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                itemsIndexed(lines, key = { i, item -> "${item.id}_$i" }) { idx, line ->
                    val isActive = idx == activeLineIndex
                    val isSelected = idx in selectedIndices

                    if (line.isInterlude) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            repeat(3) {
                                Canvas(modifier = Modifier.size(if (isActive) 10.dp else 7.dp)) {
                                    drawCircle(if (isActive) accentColor else Color(0xFFFAF9F6).copy(alpha = 0.35f))
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (selectionMode) {
                                        Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (isSelected) accentColor.copy(alpha = 0.22f) else Color(0xFF16161C).copy(alpha = 0.65f))
                                            .border(2.dp, if (isSelected) accentColor else Color(0xFF343442), RoundedCornerShape(14.dp))
                                            .padding(14.dp)
                                    } else {
                                        Modifier.padding(vertical = 2.dp)
                                    }
                                )
                                .combinedClickable(
                                    onClick = {
                                        if (selectionMode) {
                                            selectedIndices = if (isSelected) {
                                                selectedIndices - idx
                                            } else if (selectedIndices.size < 6) {
                                                selectedIndices + idx
                                            } else {
                                                selectedIndices
                                            }
                                        } else {
                                            onSeekToMs(line.startMs)
                                        }
                                    },
                                    onLongClick = {
                                        selectionMode = true
                                        selectedIndices = setOf(idx)
                                    }
                                )
                        ) {
                            if (!line.agentLabel.isNullOrBlank()) {
                                Text(
                                    text = line.agentLabel,
                                    color = accentColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                            Text(
                                text = line.primaryText,
                                color = when {
                                    selectionMode && !isSelected -> Color(0xFFFAF9F6).copy(alpha = 0.45f)
                                    isActive || isSelected -> Color(0xFFFAF9F6)
                                    else -> Color(0xFFFAF9F6).copy(alpha = 0.48f)
                                },
                                fontSize = if (isActive) 25.sp else 20.sp,
                                lineHeight = if (isActive) 34.sp else 28.sp,
                                fontWeight = if (isActive) FontWeight.Black else FontWeight.Bold
                            )
                            if (showPronunciation && !line.pronunciationText.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = line.pronunciationText,
                                    color = Color(0xFFFAF9F6).copy(alpha = 0.72f),
                                    fontSize = 14.sp
                                )
                            }
                            if (showTranslation && !line.translationText.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = line.translationText,
                                    color = accentColor.copy(alpha = 0.90f),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            if (selectionMode) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF20202A))
                            .border(2.dp, Color(0xFF111114), RoundedCornerShape(50))
                            .clickable {
                                selectionMode = false
                                selectedIndices = emptySet()
                            }
                    ) {
                        Text("Cancel", color = Color(0xFFFAF9F6), fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(accentColor)
                            .border(2.dp, Color(0xFF111114), RoundedCornerShape(50))
                            .clickable {
                                val picked = selectedIndices.sorted().mapNotNull { lines.getOrNull(it) }
                                if (picked.isNotEmpty()) onOpenShareLyrics(picked)
                            }
                    ) {
                        Text("Share (${selectedIndices.size})", color = Color(0xFF111114), fontSize = 15.sp, fontWeight = FontWeight.Black)
                    }
                }
            } else if (!fullScreenReader) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (showTranslation) accentColor else Color(0xFFFAF9F6).copy(alpha = 0.14f))
                            .border(2.dp, Color(0xFF111114), CircleShape)
                            .clickable { showTranslation = !showTranslation }
                    ) {
                        Text("TR", color = if (showTranslation) Color(0xFF111114) else Color(0xFFFAF9F6), fontSize = 11.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }

                    Text(
                        text = "Lyrics by $providerAttribution",
                        color = Color(0xFFFAF9F6).copy(alpha = 0.78f),
                        fontSize = 12.sp,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onOpenProviderPicker)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (showPronunciation) accentColor else Color(0xFFFAF9F6).copy(alpha = 0.14f))
                            .border(2.dp, Color(0xFF111114), CircleShape)
                            .clickable { showPronunciation = !showPronunciation }
                    ) {
                        Text("PR", color = if (showPronunciation) Color(0xFF111114) else Color(0xFFFAF9F6), fontSize = 11.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
fun BounzeShareLyricsExportSheet(
    visible: Boolean,
    trackTitle: String,
    artistName: String,
    coverModel: Any? = null,
    selectedLines: List<ImmersiveLyricLineUi>,
    onConvertToCardLab: () -> Unit = {},
    onSaveAsset: (ShareLyricsFormat, ShareLyricsCardPreset, Boolean) -> Unit = { _, _, _ -> },
    onShareAsset: (ShareLyricsFormat, ShareLyricsCardPreset, Boolean) -> Unit = { _, _, _ -> },
    onDismiss: () -> Unit = {}
) {
    if (!visible || selectedLines.isEmpty()) return
    var format by remember { mutableStateOf(ShareLyricsFormat.VIDEO) }
    var preset by remember { mutableStateOf(ShareLyricsCardPreset.NEOBRUTAL) }
    var showLogo by remember { mutableStateOf(true) }

    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x88000000))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(Color(0xFF15151C))
                .border(2.5.dp, Color(0xFF343442), RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .navigationBarsPadding()
                .padding(20.dp)
        ) {
            Text("Share lyrics", color = Color(0xFFFAF9F6), fontSize = 21.sp, fontWeight = FontWeight.Black)
            Text("The lines you picked, laid out on a card with the cover.", color = Color(0xFFA9A9B5), fontSize = 13.sp)

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ShareLyricsFormat.values().forEach { fmt ->
                    val active = fmt == format
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (active) Color(0xFFC8FF2E) else Color(0xFF22222C))
                            .border(2.dp, Color(0xFF111114), RoundedCornerShape(50))
                            .clickable { format = fmt }
                    ) {
                        Text(fmt.label, color = if (active) Color(0xFF111114) else Color(0xFFFAF9F6), fontSize = 13.sp, fontWeight = FontWeight.Black)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ShareLyricsCardPreset.values().forEach { p ->
                    val active = p == preset
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) Color(0xFFFAF9F6) else Color(0xFF22222C))
                            .border(2.dp, Color(0xFF111114), RoundedCornerShape(10.dp))
                            .clickable { preset = p }
                    ) {
                        Text(p.label, color = if (active) Color(0xFF111114) else Color(0xFFFAF9F6), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(preset.bg)
                    .border(2.5.dp, Color(0xFF111114), RoundedCornerShape(18.dp))
                    .padding(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LyricsThumb(
                        model = coverModel,
                        fallback = Color(0xFF2B2B36),
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.8.dp, Color(0xFF111114), RoundedCornerShape(8.dp))
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(trackTitle, color = preset.fg, fontSize = 14.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                        Text(artistName, color = preset.fg.copy(alpha = 0.72f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                selectedLines.take(6).forEach { ln ->
                    Text(ln.primaryText, color = preset.fg, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 23.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                }
                if (showLogo) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("BOUNZE!", color = preset.accent, fontSize = 12.sp, fontWeight = FontWeight.Black)
                }
            }

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Convert to card",
                    color = Color(0xFFC8FF2E),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(onClick = onConvertToCardLab)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (showLogo) Color(0xFFC8FF2E) else Color(0xFF262632))
                        .border(1.5.dp, Color(0xFF111114), RoundedCornerShape(50))
                        .clickable { showLogo = !showLogo }
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = if (showLogo) "BOUNZE! logo ON" else "BOUNZE! logo OFF",
                        color = if (showLogo) Color(0xFF111114) else Color(0xFFFAF9F6),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF23232E))
                        .border(2.dp, Color(0xFF3A3A4A), RoundedCornerShape(14.dp))
                        .clickable { onSaveAsset(format, preset, showLogo) }
                ) {
                    Text("Save", color = Color(0xFFFAF9F6), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFC8FF2E))
                        .border(2.dp, Color(0xFF111114), RoundedCornerShape(14.dp))
                        .clickable { onShareAsset(format, preset, showLogo) }
                ) {
                    Text("Share", color = Color(0xFF111114), fontSize = 15.sp, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

@Composable
fun BounzeEditorialQueueSheet(
    items: List<EditorialQueueItemUi>,
    discoveryMode: QueueDiscoveryMode,
    shuffleEnabled: Boolean,
    repeatModeLabel: String,
    autoPlayEnabled: Boolean,
    liveLyricPreview: String = "",
    onChangeDiscoveryMode: (QueueDiscoveryMode) -> Unit = {},
    onToggleSelectMode: () -> Unit = {},
    onSaveQueueAsPlaylist: () -> Unit = {},
    onSelectQueueItem: (EditorialQueueItemUi) -> Unit = {},
    onToggleShuffle: () -> Unit = {},
    onCycleRepeat: () -> Unit = {},
    onToggleAutoPlay: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF13131A))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text("Queue", color = Color(0xFFFAF9F6), fontSize = 21.sp, fontWeight = FontWeight.Black)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF20202A))
                    .border(2.dp, Color(0xFF111114), RoundedCornerShape(50))
                    .padding(3.dp)
            ) {
                QueueDiscoveryMode.values().forEach { mode ->
                    val active = mode == discoveryMode
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (active) Color(0xFFC8FF2E) else Color.Transparent)
                            .clickable { onChangeDiscoveryMode(mode) }
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = mode.label,
                            color = if (active) Color(0xFF111114) else Color(0xFFFAF9F6),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
            Text(
                text = "Select",
                color = Color(0xFFC8FF2E),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable(onClick = onToggleSelectMode)
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF1B1B24))
                .border(1.5.dp, Color(0xFF2D2D3A), RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("AutoPlay", color = Color(0xFFFAF9F6), fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                Text("Similar music selected to play next", color = Color(0xFFA9A9B5), fontSize = 12.sp)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFC8FF2E))
                    .border(1.5.dp, Color(0xFF111114), RoundedCornerShape(10.dp))
                    .clickable(onClick = onSaveQueueAsPlaylist)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text("Save", color = Color(0xFF111114), fontSize = 12.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            itemsIndexed(items, key = { i, it -> "${it.id}_$i" }) { _, entry ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (entry.isActive) Color(0xFF252532) else Color.Transparent)
                        .clickable { onSelectQueueItem(entry) }
                        .padding(8.dp)
                ) {
                    LyricsThumb(
                        model = entry.coverModel,
                        fallback = Color(0xFF282834),
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.5.dp, Color(0xFF111114), RoundedCornerShape(8.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.title,
                            color = if (entry.isActive) Color(0xFFC8FF2E) else Color(0xFFFAF9F6),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                        Text(entry.artist, color = Color(0xFFA9A9B5), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                    }
                    Canvas(modifier = Modifier.size(width = 18.dp, height = 14.dp)) {
                        drawLine(Color(0xFFA9A9B5), Offset(0f, size.height * 0.30f), Offset(size.width, size.height * 0.30f), 3f, StrokeCap.Round)
                        drawLine(Color(0xFFA9A9B5), Offset(0f, size.height * 0.70f), Offset(size.width, size.height * 0.70f), 3f, StrokeCap.Round)
                    }
                }
            }
        }

        if (liveLyricPreview.isNotBlank()) {
            Text(
                text = liveLyricPreview,
                color = Color(0xFFFAF9F6).copy(alpha = 0.85f),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                    softWrap = false,
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            QueueModePill("Shuffle", shuffleEnabled, onToggleShuffle, Modifier.weight(1f))
            QueueModePill(repeatModeLabel, repeatModeLabel != "Repeat Off", onCycleRepeat, Modifier.weight(1f))
            QueueModePill("AutoPlay", autoPlayEnabled, onToggleAutoPlay, Modifier.weight(1f))
        }
    }
}

@Composable
private fun QueueModePill(label: String, active: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(50))
            .background(if (active) Color(0xFFC8FF2E) else Color(0xFF22222C))
            .border(2.dp, Color(0xFF111114), RoundedCornerShape(50))
            .clickable(onClick = onClick)
    ) {
        Text(label, color = if (active) Color(0xFF111114) else Color(0xFFFAF9F6), fontSize = 12.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
fun BounzeAccountSwitcherPopover(
    visible: Boolean,
    accounts: List<BounzeUserAccountUi>,
    ghostModeEnabled: Boolean,
    onSelectAccount: (BounzeUserAccountUi) -> Unit = {},
    onEditProfile: () -> Unit = {},
    onAddAccount: () -> Unit = {},
    onManageAccounts: () -> Unit = {},
    onToggleGhostMode: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onDismiss: () -> Unit = {}
) {
    if (!visible) return
    val scrim = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x73000000))
            .clickable(interactionSource = scrim, indication = null, onClick = onDismiss)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 56.dp, start = 16.dp, end = 16.dp)
                .width(324.dp)
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 5.dp, y = 5.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF111114))
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF17171F))
                    .border(2.5.dp, Color(0xFF343442), RoundedCornerShape(20.dp))
                    .padding(16.dp)
            ) {
                Text("Switch account", color = Color(0xFFFAF9F6), fontSize = 17.sp, fontWeight = FontWeight.Black)
                Spacer(modifier = Modifier.height(10.dp))
                accounts.forEach { acc ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (acc.isActive) Color(0xFF23232F) else Color.Transparent)
                            .clickable { onSelectAccount(acc); onDismiss() }
                            .padding(10.dp)
                    ) {
                        LyricsThumb(
                            model = acc.avatarModel,
                            fallback = Color(0xFF323242),
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .border(2.dp, Color(0xFFFAF9F6), CircleShape)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(acc.displayName, color = Color(0xFFFAF9F6), fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                            Text(acc.handle, color = Color(0xFFA9A9B5), fontSize = 12.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            if (!acc.statusLine.isNullOrBlank()) {
                                Text(acc.statusLine, color = Color(0xFFC8FF2E), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (acc.isActive) {
                            Canvas(modifier = Modifier.size(18.dp)) {
                                val p = Path().apply {
                                    moveTo(size.width * 0.16f, size.height * 0.52f)
                                    lineTo(size.width * 0.42f, size.height * 0.78f)
                                    lineTo(size.width * 0.86f, size.height * 0.24f)
                                }
                                drawPath(p, Color(0xFFC8FF2E), style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF2E2E3C)))
                Spacer(modifier = Modifier.height(6.dp))
                AccountPopoverRow("Edit profile") { onDismiss(); onEditProfile() }
                AccountPopoverRow("Add account") { onDismiss(); onAddAccount() }
                AccountPopoverRow("Manage accounts") { onDismiss(); onManageAccounts() }
                AccountPopoverRow(if (ghostModeEnabled) "Ghost Mode (ON)" else "Ghost Mode (OFF)") { onToggleGhostMode() }
                AccountPopoverRow("Settings") { onDismiss(); onOpenSettings() }
            }
        }
    }
}

@Composable
private fun AccountPopoverRow(title: String, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
    ) {
        Text(title, color = Color(0xFFFAF9F6), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}
