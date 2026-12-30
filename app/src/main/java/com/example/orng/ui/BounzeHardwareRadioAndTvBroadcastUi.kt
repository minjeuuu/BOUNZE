package com.example.orng.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

@Immutable
data class RadioPresetSlotUi(
    val slotNumber: Int,
    val stationId: String?,
    val shortLabel: String
)

@Immutable
data class HardwareRadioDeckState(
    val stationName: String,
    val cityAndCountry: String,
    val icyStreamTitle: String,
    val codecAndBitrate: String,
    val frequencyMhz: Float = 98.7f,
    val isPlaying: Boolean = false,
    val isRecordingDvr: Boolean = false,
    val presets: List<RadioPresetSlotUi> = (1..6).map { RadioPresetSlotUi(it, null, "CH $it") }
)

enum class LiveTvAspectMode(val label: String) {
    FIT("Fit"),
    FILL("Fill"),
    RATIO_16_9("16:9"),
    RATIO_4_3("4:3"),
    ZOOM("Zoom")
}

@Immutable
data class LiveTvOsdUiState(
    val channelNumber: Int,
    val channelName: String,
    val currentShowTitle: String,
    val showProgressFraction: Float = 0.35f,
    val aspectMode: LiveTvAspectMode = LiveTvAspectMode.FIT,
    val osdVisible: Boolean = true,
    val recoveryStatusTicker: String? = null,
    val errorOverlayMessage: String? = null
)

@Immutable
data class EpgProgramSlotUi(
    val id: String,
    val title: String,
    val timeRange: String,
    val widthDp: Int = 180,
    val isLiveNow: Boolean = false,
    val reminderSet: Boolean = false
)

@Immutable
data class EpgChannelRowUi(
    val channelId: String,
    val channelName: String,
    val programs: List<EpgProgramSlotUi>
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BounzeHardwareRadioDeckScreen(
    state: HardwareRadioDeckState,
    onTuneDelta: (Float) -> Unit = {},
    onTogglePlayPause: () -> Unit = {},
    onSeekPrevStation: () -> Unit = {},
    onSeekNextStation: () -> Unit = {},
    onRecallPreset: (Int) -> Unit = {},
    onStorePreset: (Int) -> Unit = {},
    onToggleDvrRecord: () -> Unit = {},
    onToggleLiveLyrics: () -> Unit = {},
    onOpen3dGlobe: () -> Unit = {},
    onOpenStationDirectory: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF14141A))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (state.isPlaying) Color(0xFFFF3B30) else Color(0xFF5A5A6B))
                )
                Text(
                    text = if (state.isPlaying) "ON AIR" else "STANDBY",
                    color = if (state.isPlaying) Color(0xFFFF5252) else Color(0xFFA9A9B5),
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RadioChassisPill("3D Globe", Color(0xFFC8FF2E), Color(0xFF111114), onOpen3dGlobe)
                RadioChassisPill("Stations", Color(0xFF23232E), Color(0xFFFAF9F6), onOpenStationDirectory)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0D1412))
                .border(2.5.dp, Color(0xFF111114), RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = String.format(Locale.US, "%.1f FM", state.frequencyMhz),
                    color = Color(0xFFC8FF2E),
                    fontSize = 28.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = state.codecAndBitrate,
                    color = Color(0xFF7AF298),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(state.stationName, color = Color(0xFFFAF9F6), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
            Text(state.cityAndCountry, color = Color(0xFFA9A9B5), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = state.icyStreamTitle.ifBlank { "Live Broadcast Feed" },
                color = Color(0xFFC8FF2E),
                fontSize = 14.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF1C1C24))
                .border(2.5.dp, Color(0xFF111114), RoundedCornerShape(14.dp))
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { _, dragAmount ->
                        onTuneDelta(dragAmount * 0.015f)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val ticks = 36
                val step = size.width / ticks
                for (i in 1 until ticks) {
                    val x = i * step
                    val tall = i % 5 == 0
                    val topY = if (tall) size.height * 0.18f else size.height * 0.36f
                    drawLine(
                        color = if (tall) Color(0xFFFAF9F6) else Color(0xFF6B6B7D),
                        start = Offset(x, topY),
                        end = Offset(x, size.height * 0.82f),
                        strokeWidth = if (tall) 3f else 1.8f,
                        cap = StrokeCap.Round
                    )
                }
                val needleFrac = ((state.frequencyMhz - 88.0f) / 20.0f).coerceIn(0.05f, 0.95f)
                val nx = size.width * needleFrac
                drawLine(Color(0xFFFF3B30), Offset(nx, 4f), Offset(nx, size.height - 4f), 4.5f, StrokeCap.Round)
                drawCircle(Color(0xFFFF3B30), 6.5f, Offset(nx, size.height * 0.50f))
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            state.presets.take(6).forEach { slot ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (slot.stationId != null) Color(0xFF262634) else Color(0xFF1C1C24))
                        .border(2.dp, Color(0xFF111114), RoundedCornerShape(12.dp))
                        .combinedClickable(
                            onClick = { onRecallPreset(slot.slotNumber) },
                            onLongClick = { onStorePreset(slot.slotNumber) }
                        )
                        .padding(vertical = 6.dp, horizontal = 2.dp)
                ) {
                    Text("${slot.slotNumber}", color = Color(0xFFC8FF2E), fontSize = 13.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
                    Text(slot.shortLabel, color = Color(0xFFFAF9F6), fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            RadioActionBlock("Seek -", Color(0xFF23232E), Color(0xFFFAF9F6), onSeekPrevStation, Modifier.weight(1f))
            RadioActionBlock(
                label = if (state.isPlaying) "Pause" else "Play",
                bg = Color(0xFFC8FF2E),
                fg = Color(0xFF111114),
                onClick = onTogglePlayPause,
                modifier = Modifier.weight(1.3f)
            )
            RadioActionBlock("Seek +", Color(0xFF23232E), Color(0xFFFAF9F6), onSeekNextStation, Modifier.weight(1f))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            RadioActionBlock(
                label = if (state.isRecordingDvr) "REC ACTIVE" else "REC DVR",
                bg = if (state.isRecordingDvr) Color(0xFFFF3B30) else Color(0xFF23232E),
                fg = Color(0xFFFAF9F6),
                onClick = onToggleDvrRecord,
                modifier = Modifier.weight(1f)
            )
            RadioActionBlock("Live Lyrics", Color(0xFF23232E), Color(0xFFFAF9F6), onToggleLiveLyrics, Modifier.weight(1f))
        }
    }
}

@Composable
private fun RadioChassisPill(label: String, bg: Color, fg: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(2.dp, Color(0xFF111114), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(label, color = fg, fontSize = 12.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun RadioActionBlock(label: String, bg: Color, fg: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(2.dp, Color(0xFF111114), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Text(label, color = fg, fontSize = 13.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
fun BounzeLiveTvBroadcastOverlay(
    state: LiveTvOsdUiState,
    onChannelPrev: () -> Unit = {},
    onChannelNext: () -> Unit = {},
    onCycleAspectRatio: () -> Unit = {},
    onOpenEpgGuide: () -> Unit = {},
    onToggleCaptions: () -> Unit = {},
    onSwitchMirror: () -> Unit = {},
    onEnterPip: () -> Unit = {},
    onReloadStream: () -> Unit = {},
    onForceHls: () -> Unit = {},
    onEnableSoftwareDecode: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        if (!state.recoveryStatusTicker.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 14.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xD9111114))
                    .border(2.dp, Color(0xFFC8FF2E), RoundedCornerShape(50))
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Text(state.recoveryStatusTicker, color = Color(0xFFC8FF2E), fontSize = 12.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
            }
        }

        if (!state.errorOverlayMessage.isNullOrBlank()) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(start = 24.dp, end = 24.dp, bottom = 110.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xEE181216))
                    .border(2.5.dp, Color(0xFFFF453A), RoundedCornerShape(18.dp))
                    .padding(18.dp)
            ) {
                Text(state.errorOverlayMessage, color = Color(0xFFFAF9F6), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    RadioActionBlock("Reload", Color(0xFFC8FF2E), Color(0xFF111114), onReloadStream, Modifier.weight(1f))
                    RadioActionBlock("Force HLS", Color(0xFF252532), Color(0xFFFAF9F6), onForceHls, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    RadioActionBlock("Switch Mirror", Color(0xFF252532), Color(0xFFFAF9F6), onSwitchMirror, Modifier.weight(1f))
                    RadioActionBlock("SW Decode", Color(0xFF252532), Color(0xFFFAF9F6), onEnableSoftwareDecode, Modifier.weight(1f))
                    RadioActionBlock("Next CH", Color(0xFFFFD84D), Color(0xFF111114), onChannelNext, Modifier.weight(1f))
                }
            }
        }

        if (state.osdVisible) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color(0xD9101014))
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "CH ${state.channelNumber}  ${state.channelName}",
                            color = Color(0xFFC8FF2E),
                            fontSize = 15.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                        Text(
                            text = state.currentShowTitle.ifBlank { "Live Broadcast" },
                            color = Color(0xFFFAF9F6),
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RadioChassisPill("CH-", Color(0xFF242430), Color(0xFFFAF9F6), onChannelPrev)
                        RadioChassisPill("CH+", Color(0xFFC8FF2E), Color(0xFF111114), onChannelNext)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF2D2D3A))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(state.showProgressFraction.coerceIn(0.05f, 1f))
                            .fillMaxHeight()
                            .background(Color(0xFFC8FF2E))
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    RadioChassisPill(state.aspectMode.label, Color(0xFF242430), Color(0xFFFAF9F6), onCycleAspectRatio)
                    RadioChassisPill("EPG", Color(0xFF242430), Color(0xFFFAF9F6), onOpenEpgGuide)
                    RadioChassisPill("CC", Color(0xFF242430), Color(0xFFFAF9F6), onToggleCaptions)
                    RadioChassisPill("Mirror", Color(0xFF242430), Color(0xFFFAF9F6), onSwitchMirror)
                    RadioChassisPill("PiP", Color(0xFF242430), Color(0xFFFAF9F6), onEnterPip)
                }
            }
        }
    }
}

@Composable
fun BounzeInteractiveEpgGrid(
    rows: List<EpgChannelRowUi>,
    onSelectProgram: (String, EpgProgramSlotUi) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val hScroll = rememberScrollState()
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF111116))
            .padding(12.dp)
    ) {
        itemsIndexed(rows, key = { i, it -> "ch_${it.channelId}_$i" }) { _, row ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .width(104.dp)
                        .height(62.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF1D1D26))
                        .border(2.dp, Color(0xFF111114), RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = row.channelName,
                        color = Color(0xFFFAF9F6),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(hScroll)
                ) {
                    row.programs.forEach { prog ->
                        Column(
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .width(prog.widthDp.dp)
                                .height(62.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (prog.isLiveNow) Color(0xFF273319) else Color(0xFF191922))
                                .border(2.dp, if (prog.isLiveNow) Color(0xFFC8FF2E) else Color(0xFF2E2E3C), RoundedCornerShape(10.dp))
                                .clickable { onSelectProgram(row.channelId, prog) }
                                .padding(horizontal = 10.dp)
                        ) {
                            Text(
                                text = prog.title,
                                color = Color(0xFFFAF9F6),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                            Text(
                                text = if (prog.reminderSet) "${prog.timeRange} | Reminder ON" else prog.timeRange,
                                color = if (prog.isLiveNow) Color(0xFFC8FF2E) else Color(0xFFA9A9B5),
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
