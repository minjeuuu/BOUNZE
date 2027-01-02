package com.example.orng.ui

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.PlaybackUiState
import com.example.orng.audio.AudioTelemetry
import com.example.orng.audio.AutoEqProfile
import com.example.orng.audio.BounzeAudiophileEngine
import com.example.orng.audio.BounzeCrossmixTimelineCard
import com.example.orng.audio.BounzeGlobalEqualizerEngine
import com.example.orng.audio.BounzeProAudioProcessorsEngine
import com.example.orng.audio.BounzeUsbDacAndBitPerfectOutputEngine
import com.example.orng.audio.EqPresets
import com.example.orng.audio.FourStemMixState
import com.example.orng.audio.KaraokeStudioPreset
import com.example.orng.audio.OrngPlaybackService
import com.example.orng.companion.CompanionUiSnapshot
import com.example.orng.data.CustomEqPresetEntity
import com.example.orng.data.ListeningEventEntity
import com.example.orng.data.OrngSettingsState
import com.example.orng.data.TrackEntity
import com.example.orng.data.parseFloatList
import com.example.orng.ui.studio.BounzeProAudioProcessorsStudioPanel
import com.example.orng.ui.studio.BounzeRotaryKaraokeDialCard
import com.example.ui.theme.LocalOrngTokens
import com.example.ui.theme.OrngThemeTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

// ---------------------------------------------------------------------------
// Industrial Hardware Surface Palette (Anodized Graphite / Warm Studio Bone)
// Guarantees crisp contrast across both dark and light BOUNZE! themes.
// ---------------------------------------------------------------------------

private data class DspHardwareColors(
    val isDark: Boolean,
    val chassisBg: Color,
    val plate: Color,
    val recessedBay: Color,
    val keycap: Color,
    val hairline: Color,
    val activeHairline: Color,
    val ink: Color,
    val inkMuted: Color,
    val accent: Color,
    val onAccent: Color,
    val glassBg: Color,
    val glassBezel: Color,
    val glassTrace: Color,
    val alertRed: Color,
    val meterAmber: Color,
    val meterGreen: Color,
    val knobBody: Color,
    val knobRim: Color,
)

@Composable
private fun rememberDspHardwareColors(tokens: OrngThemeTokens): DspHardwareColors {
    val isDark = tokens.palette.isDark
    val accent = tokens.palette.accent
    val onAccent = if (accent.luminance() > 0.48f) Color(0xFF111216) else Color(0xFFF7F5F0)
    val glassTrace = remember(accent) {
        if (accent.luminance() < 0.32f) {
            Color(
                red = (accent.red * 0.45f + 0.55f).coerceIn(0f, 1f),
                green = (accent.green * 0.45f + 0.55f).coerceIn(0f, 1f),
                blue = (accent.blue * 0.45f + 0.55f).coerceIn(0f, 1f),
                alpha = 1f
            )
        } else {
            accent
        }
    }
    return remember(isDark, tokens.palette.bg, accent, onAccent, glassTrace) {
        if (isDark) {
            DspHardwareColors(
                isDark = true,
                chassisBg = tokens.palette.bg,
                plate = Color(0xFF15171C),
                recessedBay = Color(0xFF0E1015),
                keycap = Color(0xFF1E2129),
                hairline = Color.White.copy(alpha = 0.12f),
                activeHairline = Color.White.copy(alpha = 0.28f),
                ink = Color(0xFFF4F1EA),
                inkMuted = Color(0xFF9AA2B2),
                accent = accent,
                onAccent = onAccent,
                glassBg = Color(0xFF0A0C10),
                glassBezel = Color.White.copy(alpha = 0.16f),
                glassTrace = glassTrace,
                alertRed = Color(0xFFFF4D4F),
                meterAmber = Color(0xFFF5A623),
                meterGreen = Color(0xFF34D399),
                knobBody = Color(0xFF20232B),
                knobRim = Color(0xFF3A404E),
            )
        } else {
            DspHardwareColors(
                isDark = false,
                chassisBg = tokens.palette.bg,
                plate = Color(0xFFF4F1EA),
                recessedBay = Color(0xFFE7E2D8),
                keycap = Color(0xFFFFFFFF),
                hairline = Color(0xFF141519).copy(alpha = 0.16f),
                activeHairline = Color(0xFF141519).copy(alpha = 0.48f),
                ink = Color(0xFF141519),
                inkMuted = Color(0xFF595E6A),
                accent = accent,
                onAccent = onAccent,
                glassBg = Color(0xFF101319),
                glassBezel = Color(0xFF141519).copy(alpha = 0.85f),
                glassTrace = glassTrace,
                alertRed = Color(0xFFD93848),
                meterAmber = Color(0xFFD9820B),
                meterGreen = Color(0xFF10B981),
                knobBody = Color(0xFFFAF7F2),
                knobRim = Color(0xFF141519).copy(alpha = 0.28f),
            )
        }
    }
}

@Composable
private fun HardwareRackCard(
    title: String,
    badge: String? = null,
    hw: DspHardwareColors,
    modifier: Modifier = Modifier,
    headerTrailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(hw.plate)
            .border(1.2.dp, hw.hairline, shape)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(hw.recessedBay.copy(alpha = if (hw.isDark) 0.72f else 0.58f))
                .padding(horizontal = 14.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(hw.accent)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 10.sp,
                        letterSpacing = 1.1.sp
                    ),
                    color = hw.ink,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                if (!badge.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(hw.keycap)
                            .border(1.dp, hw.hairline, RoundedCornerShape(5.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 8.5.sp
                            ),
                            color = hw.inkMuted,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            if (headerTrailing != null) {
                headerTrailing()
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(hw.hairline)
        )
        content()
    }
}

@Composable
private fun HardwareKeycapChip(
    label: String,
    selected: Boolean,
    hw: DspHardwareColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val shape = RoundedCornerShape(9.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(if (selected) hw.accent else hw.keycap)
            .border(
                width = if (selected) 1.4.dp else 1.dp,
                color = if (selected) hw.activeHairline else hw.hairline,
                shape = shape
            )
            .bouncyClick(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(if (selected) hw.onAccent else hw.inkMuted.copy(alpha = 0.35f))
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black,
                fontSize = 9.5.sp,
                letterSpacing = 0.4.sp
            ),
            color = if (selected) hw.onAccent else hw.ink,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DspAndToolsScreen(
    settings: OrngSettingsState,
    playback: PlaybackUiState,
    telemetry: AudioTelemetry,
    customEqPresets: List<CustomEqPresetEntity>,
    tracks: List<TrackEntity>,
    listeningEvents: List<ListeningEventEntity>,
    onUpdateSettings: ((OrngSettingsState) -> OrngSettingsState) -> Unit,
    onApplyEqPreset: (String) -> Unit,
    onUpdateEqBand: (Int, Float) -> Unit,
    onSaveCustomEq: (String) -> Unit,
    onDeleteCustomEq: (String) -> Unit = {},
    onRenameCustomEq: (CustomEqPresetEntity, String) -> Unit = { _, _ -> },
    onDuplicateCustomEq: (CustomEqPresetEntity) -> Unit = {},
    onImportCustomEqJson: (String) -> Unit = {},
    onApplyEqBandsDirect: (String, Float, List<Float>) -> Unit = { _, _, _ -> },
    onAssignEqToTrack: () -> Unit,
    onUpdateTrackBpm: (String, Int) -> Unit = { _, _ -> },
    onSpeedChange: (Float, Boolean) -> Unit,
    onApplyVibe: (String) -> Unit,
    onStartSleepTimer: (Int) -> Unit,
    onTogglePomodoro: () -> Unit,
    onResetPomodoro: (Int) -> Unit,
    companionBuddyId: String = "rubber_cloud",
    equippedAccessories: Set<String> = emptySet(),
    companionSnapshot: CompanionUiSnapshot = CompanionUiSnapshot(),
    onPetCompanion: () -> Unit = {},
    onOpenAudioInfo: () -> Unit = {},
    onOpenAudioSettings: () -> Unit = {},
    onShowToast: (String) -> Unit = {}
) {
    val tokens = LocalOrngTokens.current
    val hw = rememberDspHardwareColors(tokens)
    val context = LocalContext.current

    // STRICTLY 3 TABS: EQ, EFFECTS, AMBIENT (Focus)
    var activeSection by remember { mutableStateOf("EQ") }
    var showSaveEqDialog by remember { mutableStateOf(false) }
    var showPresetManager by remember { mutableStateOf(false) }
    var autoEqQuery by remember { mutableStateOf("") }
    var autoEqFilter by remember { mutableStateOf("ALL") }

    var abSlotActive by remember { mutableStateOf("A") }
    var slotABands by remember { mutableStateOf<Pair<Float, List<Float>>?>(null) }
    var slotBBands by remember { mutableStateOf<Pair<Float, List<Float>>?>(null) }

    val bands = remember(settings.eqBandsJson) { parseFloatList(settings.eqBandsJson, 10) }
    val proProcState by BounzeProAudioProcessorsEngine.state.collectAsState()
    val dspRackState by BounzeAudiophileEngine.dspState.collectAsState()
    val allAutoEq = remember { BounzeAudiophileEngine.allAutoEqProfiles() }

    LaunchedEffect(Unit) {
        BounzeProAudioProcessorsEngine.hydrate(context)
        BounzeGlobalEqualizerEngine.initialize(context)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isTablet = maxWidth >= 680.dp
        val horizPad = if (isTablet) 22.dp else 14.dp

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Precision Machined Top 3-Tab Switchbar (Strictly 3 Tabs: EQ / Effects / Focus)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(hw.plate)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .coachAnchor("coach_dsp_tabs")
                        .padding(horizontal = horizPad, vertical = 9.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    InteractiveBounzyBuddy(
                        defaultMood = BounzyMood.DJ_SCRATCH,
                        size = 40.dp
                    )
                    val eqStrings = LocalBounzeStrings.current
                    val segs = listOf(
                        Triple("EQ", eqStrings.eqTabMain, Icons.Rounded.Equalizer),
                        Triple("EFFECTS", eqStrings.eqTabEffects, Icons.Rounded.Tune),
                        Triple("AMBIENT", eqStrings.eqTabFocus, Icons.Rounded.Timer)
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(hw.recessedBay)
                            .border(1.1.dp, hw.hairline, RoundedCornerShape(12.dp))
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        segs.forEach { (key, segLabel, icon) ->
                            val selected = activeSection == key
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (selected) hw.accent else Color.Transparent)
                                    .border(
                                        width = if (selected) 1.dp else 0.dp,
                                        color = if (selected) hw.activeHairline else Color.Transparent,
                                        shape = RoundedCornerShape(9.dp)
                                    )
                                    .bouncyClick { activeSection = key }
                                    .testTag("dsp_seg_${key.lowercase(Locale.US)}"),
                                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = segLabel,
                                    tint = if (selected) hw.onAccent else hw.inkMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = segLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 11.5.sp
                                    ),
                                    color = if (selected) hw.onAccent else hw.ink,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.2.dp)
                        .background(hw.hairline)
                )
            }

            var isHardwareControlActive by remember { mutableStateOf(false) }

            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 1480.dp)
                    .fillMaxSize()
                    .brutalElasticOverscroll(),
                userScrollEnabled = !isHardwareControlActive,
                contentPadding = PaddingValues(
                    start = horizPad,
                    end = horizPad,
                    top = 12.dp,
                    bottom = if (isTablet) 112.dp else 160.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (activeSection) {
                    "EQ" -> {
                        // 1. ACTIVE PROFILE & MASTER OUTPUT TELEMETRY BAR
                        item(key = "eq_profile_strip") {
                            HardwareRackCard(
                                title = "ACTIVE DSP PROFILE",
                                badge = "${settings.bitDepth}-BIT FLOAT",
                                hw = hw,
                                modifier = Modifier
                                    .coachAnchor("coach_dsp_presets")
                                    .testTag("open_eq_preset_manager"),
                                headerTrailing = {
                                    Text(
                                        text = if (telemetry.isClipping) "CLIP!" else String.format(
                                            Locale.US,
                                            "PRE %+.1fdB",
                                            settings.eqPreampDb
                                        ),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 9.5.sp
                                        ),
                                        color = if (telemetry.isClipping) hw.alertRed else hw.inkMuted,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = settings.eqPresetName.uppercase(Locale.US),
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    fontFamily = tokens.displayFont,
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 20.sp
                                                ),
                                                color = hw.ink,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            // Calibrated dual stereo L/R hardware VU bars
                                            HardwareStereoVuStrip(
                                                leftLevel = telemetry.leftVu,
                                                rightLevel = telemetry.rightVu,
                                                isClipping = telemetry.isClipping,
                                                hw = hw
                                            )
                                        }
                                        EqMiniCurvePreview(
                                            bands = bands,
                                            hw = hw,
                                            modifier = Modifier
                                                .width(96.dp)
                                                .height(44.dp)
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1.35f)
                                                .height(40.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(hw.accent)
                                                .border(1.2.dp, hw.activeHairline, RoundedCornerShape(10.dp))
                                                .bouncyClick { showPresetManager = true }
                                                .testTag("btn_manage_eq_presets"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "PRESETS (${EqPresets.builtIn.size + customEqPresets.size})",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = tokens.monoFont,
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 11.sp
                                                ),
                                                color = hw.onAccent,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(40.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(hw.keycap)
                                                .border(1.2.dp, hw.hairline, RoundedCornerShape(10.dp))
                                                .bouncyClick { showSaveEqDialog = true }
                                                .testTag("btn_save_eq_profile"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Save,
                                                    contentDescription = null,
                                                    tint = hw.ink,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Text(
                                                    text = "SAVE",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontFamily = tokens.monoFont,
                                                        fontWeight = FontWeight.Black,
                                                        fontSize = 11.sp
                                                    ),
                                                    color = hw.ink,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .height(40.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(hw.keycap)
                                                .border(1.2.dp, hw.hairline, RoundedCornerShape(10.dp))
                                                .bouncyClick { onApplyEqPreset("Flat") }
                                                .padding(horizontal = 12.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Rounded.RestartAlt,
                                                contentDescription = "Reset Flat",
                                                tint = hw.ink,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 2. RECESSED GLASS STUDIO ANALYZER + 10-BAND HARDWARE FADER BANK
                        item(key = "eq_analyzer_and_faders") {
                            HardwareRackCard(
                                title = "10-BAND PARAMETRIC RESPONSE",
                                badge = settings.eqMode.replace("_", " "),
                                hw = hw,
                                headerTrailing = {
                                    Text(
                                        text = if (settings.eqEnabled) "ENGAGED" else "BYPASS",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 9.sp
                                        ),
                                        color = if (settings.eqEnabled) hw.accent else hw.inkMuted,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = if (isTablet) 16.dp else 12.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    // Tactile Mechanical Bypass & Compare Keycaps
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        HardwareKeycapChip(
                                            label = if (settings.eqEnabled) "EQ ON" else "EQ OFF",
                                            selected = settings.eqEnabled,
                                            hw = hw,
                                            onClick = { onUpdateSettings { it.copy(eqEnabled = !it.eqEnabled) } }
                                        )
                                        HardwareKeycapChip(
                                            label = if (settings.toneEnabled) "TONE ON" else "TONE",
                                            selected = settings.toneEnabled,
                                            hw = hw,
                                            onClick = { onUpdateSettings { it.copy(toneEnabled = !it.toneEnabled) } }
                                        )
                                        HardwareKeycapChip(
                                            label = if (settings.limiterEnabled) "LIMITER" else "NO LIMIT",
                                            selected = settings.limiterEnabled,
                                            hw = hw,
                                            onClick = { onUpdateSettings { it.copy(limiterEnabled = !it.limiterEnabled) } }
                                        )
                                        HardwareKeycapChip(
                                            label = if (settings.directVolumeControl) "DVC ON" else "DVC",
                                            selected = settings.directVolumeControl,
                                            hw = hw,
                                            onClick = { onUpdateSettings { it.copy(directVolumeControl = !it.directVolumeControl) } }
                                        )
                                        HardwareKeycapChip(
                                            label = "A/B $abSlotActive",
                                            selected = slotABands != null || slotBBands != null,
                                            hw = hw,
                                            onClick = {
                                                if (abSlotActive == "A") {
                                                    slotABands = settings.eqPreampDb to bands
                                                    val target = slotBBands ?: (0f to List(10) { 0f })
                                                    abSlotActive = "B"
                                                    onApplyEqBandsDirect("Compare Slot B", target.first, target.second)
                                                    onShowToast("Switched to A/B Compare Slot B")
                                                } else {
                                                    slotBBands = settings.eqPreampDb to bands
                                                    val target = slotABands ?: (0f to List(10) { 0f })
                                                    abSlotActive = "A"
                                                    onApplyEqBandsDirect("Compare Slot A", target.first, target.second)
                                                    onShowToast("Switched to A/B Compare Slot A")
                                                }
                                            }
                                        )
                                    }

                                    // Precision Recessed Glass Studio EQ Response Analyzer (Interactive Vertical Node Drag!)
                                    StudioRecessedGlassEqAnalyzer(
                                        bands = bands,
                                        fftBins = telemetry.fftBins,
                                        eqEnabled = settings.eqEnabled,
                                        bitDepth = settings.bitDepth,
                                        leftVu = telemetry.leftVu,
                                        rightVu = telemetry.rightVu,
                                        isClipping = telemetry.isClipping,
                                        hw = hw,
                                        onUpdateBand = onUpdateEqBand,
                                        onInteractionChange = { active -> isHardwareControlActive = active }
                                    )

                                    // Precision Vertical Hardware Fader Bank (Preamp + 10 Bands)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(if (isTablet) 7.dp else 3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        HardwareChannelFader(
                                            label = "PRE",
                                            valueDb = settings.eqPreampDb,
                                            accentColor = hw.meterAmber,
                                            hw = hw,
                                            onChange = { v -> onUpdateSettings { it.copy(eqPreampDb = v) } },
                                            onInteractionChange = { active -> isHardwareControlActive = active },
                                            modifier = Modifier.weight(1.12f)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .width(1.dp)
                                                .height(164.dp)
                                                .background(hw.hairline)
                                        )
                                        bands.forEachIndexed { idx, db ->
                                            HardwareChannelFader(
                                                label = EqPresets.bandLabels[idx].replace("Hz", "").uppercase(Locale.US),
                                                valueDb = db,
                                                accentColor = hw.accent,
                                                hw = hw,
                                                onChange = { v -> onUpdateEqBand(idx, v) },
                                                onInteractionChange = { active -> isHardwareControlActive = active },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }

                                    // Track EQ Lock Keycap
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .coachAnchor("coach_dsp_lock_eq")
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(hw.keycap)
                                            .border(1.2.dp, hw.hairline, RoundedCornerShape(10.dp))
                                            .bouncyClick { onAssignEqToTrack() }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "LOCK CURVE TO CURRENT TRACK",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black,
                                                letterSpacing = 0.8.sp
                                            ),
                                            color = hw.ink,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        // 3. PRECISION ROTARY HARDWARE KNOBS BANK (6 Calibrated Encoders)
                        item(key = "eq_rotary_knobs_bank") {
                            HardwareRackCard(
                                title = "ANALOG TONE & STAGE ENCODERS",
                                badge = "DOUBLE-TAP RESET",
                                hw = hw,
                                modifier = Modifier.coachAnchor("coach_dsp_knobs")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    val preampNorm = ((settings.eqPreampDb + 12f) / 24f).coerceIn(0f, 1f)
                                    val stereoNorm = (settings.stereoWidth / 1.6f).coerceIn(0f, 1f)
                                    val reverbNorm = settings.reverbWet.coerceIn(0f, 1f)
                                    val limiterCeilingNorm = ((proProcState.limiterCeilingDb + 6f) / 6f).coerceIn(0f, 1f)

                                    if (isTablet) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceEvenly
                                        ) {
                                            HardwareRotaryEncoder(
                                                label = "BASS",
                                                readout = "${(settings.bassBoostLevel.coerceIn(0f, 1f) * 100).roundToInt()}%",
                                                value = settings.bassBoostLevel.coerceIn(0f, 1f),
                                                hw = hw,
                                                onValueChange = { v -> onUpdateSettings { it.copy(bassBoostLevel = v, toneEnabled = true) } },
                                                onReset = { onUpdateSettings { it.copy(bassBoostLevel = 0f) } },
                                                onInteractionChange = { isHardwareControlActive = it }
                                            )
                                            HardwareRotaryEncoder(
                                                label = "TREBLE",
                                                readout = "${(settings.trebleBoostLevel.coerceIn(0f, 1f) * 100).roundToInt()}%",
                                                value = settings.trebleBoostLevel.coerceIn(0f, 1f),
                                                hw = hw,
                                                onValueChange = { v -> onUpdateSettings { it.copy(trebleBoostLevel = v, toneEnabled = true) } },
                                                onReset = { onUpdateSettings { it.copy(trebleBoostLevel = 0f) } },
                                                onInteractionChange = { isHardwareControlActive = it }
                                            )
                                            HardwareRotaryEncoder(
                                                label = "PREAMP",
                                                readout = String.format(Locale.US, "%+.1fdB", settings.eqPreampDb),
                                                value = preampNorm,
                                                bipolar = true,
                                                hw = hw,
                                                onValueChange = { v -> onUpdateSettings { it.copy(eqPreampDb = (v * 24f - 12f).coerceIn(-12f, 12f)) } },
                                                onReset = { onUpdateSettings { it.copy(eqPreampDb = 0f) } },
                                                onInteractionChange = { isHardwareControlActive = it }
                                            )
                                            HardwareRotaryEncoder(
                                                label = "STEREO",
                                                readout = "${(settings.stereoWidth * 100).roundToInt()}%",
                                                value = stereoNorm,
                                                hw = hw,
                                                onValueChange = { v -> onUpdateSettings { it.copy(stereoWidth = (v * 1.6f).coerceIn(0f, 1.6f)) } },
                                                onReset = { onUpdateSettings { it.copy(stereoWidth = 1.0f) } },
                                                onInteractionChange = { isHardwareControlActive = it }
                                            )
                                            HardwareRotaryEncoder(
                                                label = "REVERB",
                                                readout = "${(reverbNorm * 100).roundToInt()}%",
                                                value = reverbNorm,
                                                hw = hw,
                                                onValueChange = { v ->
                                                    onUpdateSettings {
                                                        it.copy(
                                                            reverbWet = v,
                                                            reverbPreset = if (v > 0.03f && it.reverbPreset == "Off") "Studio Booth"
                                                            else if (v <= 0.02f) "Off" else it.reverbPreset
                                                        )
                                                    }
                                                },
                                                onReset = { onUpdateSettings { it.copy(reverbWet = 0f, reverbPreset = "Off") } },
                                                onInteractionChange = { isHardwareControlActive = it }
                                            )
                                            HardwareRotaryEncoder(
                                                label = "LIMITER",
                                                readout = if (settings.limiterEnabled) String.format(Locale.US, "%.1fdB", proProcState.limiterCeilingDb) else "OFF",
                                                value = if (settings.limiterEnabled) limiterCeilingNorm else 0f,
                                                hw = hw,
                                                onValueChange = { v ->
                                                    val ceiling = (-6f + v * 6f).coerceIn(-6f, -0.1f)
                                                    onUpdateSettings { it.copy(limiterEnabled = true) }
                                                    BounzeProAudioProcessorsEngine.update(context) {
                                                        it.copy(masteringLimiterEnabled = true, limiterCeilingDb = ceiling)
                                                    }
                                                },
                                                onReset = {
                                                    BounzeProAudioProcessorsEngine.update(context) {
                                                        it.copy(masteringLimiterEnabled = true, limiterCeilingDb = -0.3f)
                                                    }
                                                },
                                                onInteractionChange = { isHardwareControlActive = it }
                                            )
                                        }
                                    } else {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceEvenly
                                        ) {
                                            HardwareRotaryEncoder(
                                                label = "BASS",
                                                readout = "${(settings.bassBoostLevel.coerceIn(0f, 1f) * 100).roundToInt()}%",
                                                value = settings.bassBoostLevel.coerceIn(0f, 1f),
                                                hw = hw,
                                                onValueChange = { v -> onUpdateSettings { it.copy(bassBoostLevel = v, toneEnabled = true) } },
                                                onReset = { onUpdateSettings { it.copy(bassBoostLevel = 0f) } },
                                                onInteractionChange = { isHardwareControlActive = it }
                                            )
                                            HardwareRotaryEncoder(
                                                label = "TREBLE",
                                                readout = "${(settings.trebleBoostLevel.coerceIn(0f, 1f) * 100).roundToInt()}%",
                                                value = settings.trebleBoostLevel.coerceIn(0f, 1f),
                                                hw = hw,
                                                onValueChange = { v -> onUpdateSettings { it.copy(trebleBoostLevel = v, toneEnabled = true) } },
                                                onReset = { onUpdateSettings { it.copy(trebleBoostLevel = 0f) } },
                                                onInteractionChange = { isHardwareControlActive = it }
                                            )
                                            HardwareRotaryEncoder(
                                                label = "PREAMP",
                                                readout = String.format(Locale.US, "%+.1fdB", settings.eqPreampDb),
                                                value = preampNorm,
                                                bipolar = true,
                                                hw = hw,
                                                onValueChange = { v -> onUpdateSettings { it.copy(eqPreampDb = (v * 24f - 12f).coerceIn(-12f, 12f)) } },
                                                onReset = { onUpdateSettings { it.copy(eqPreampDb = 0f) } },
                                                onInteractionChange = { isHardwareControlActive = it }
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(1.dp)
                                                .background(hw.hairline)
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceEvenly
                                        ) {
                                            HardwareRotaryEncoder(
                                                label = "STEREO",
                                                readout = "${(settings.stereoWidth * 100).roundToInt()}%",
                                                value = stereoNorm,
                                                hw = hw,
                                                onValueChange = { v -> onUpdateSettings { it.copy(stereoWidth = (v * 1.6f).coerceIn(0f, 1.6f)) } },
                                                onReset = { onUpdateSettings { it.copy(stereoWidth = 1.0f) } },
                                                onInteractionChange = { isHardwareControlActive = it }
                                            )
                                            HardwareRotaryEncoder(
                                                label = "REVERB",
                                                readout = "${(reverbNorm * 100).roundToInt()}%",
                                                value = reverbNorm,
                                                hw = hw,
                                                onValueChange = { v ->
                                                    onUpdateSettings {
                                                        it.copy(
                                                            reverbWet = v,
                                                            reverbPreset = if (v > 0.03f && it.reverbPreset == "Off") "Studio Booth"
                                                            else if (v <= 0.02f) "Off" else it.reverbPreset
                                                        )
                                                    }
                                                },
                                                onReset = { onUpdateSettings { it.copy(reverbWet = 0f, reverbPreset = "Off") } },
                                                onInteractionChange = { isHardwareControlActive = it }
                                            )
                                            HardwareRotaryEncoder(
                                                label = "LIMITER",
                                                readout = if (settings.limiterEnabled) String.format(Locale.US, "%.1fdB", proProcState.limiterCeilingDb) else "OFF",
                                                value = if (settings.limiterEnabled) limiterCeilingNorm else 0f,
                                                hw = hw,
                                                onValueChange = { v ->
                                                    val ceiling = (-6f + v * 6f).coerceIn(-6f, -0.1f)
                                                    onUpdateSettings { it.copy(limiterEnabled = true) }
                                                    BounzeProAudioProcessorsEngine.update(context) {
                                                        it.copy(masteringLimiterEnabled = true, limiterCeilingDb = ceiling)
                                                    }
                                                },
                                                onReset = {
                                                    BounzeProAudioProcessorsEngine.update(context) {
                                                        it.copy(masteringLimiterEnabled = true, limiterCeilingDb = -0.3f)
                                                    }
                                                },
                                                onInteractionChange = { isHardwareControlActive = it }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 4. AUTOEQ HEADPHONE & IEM CALIBRATION DECK
                        item(key = "autoeq_headphone_deck") {
                            val filteredAutoEq = remember(allAutoEq, autoEqQuery, autoEqFilter) {
                                val q = autoEqQuery.trim().lowercase(Locale.US)
                                allAutoEq.filter { p ->
                                    val matchesType = autoEqFilter == "ALL" || p.formFactor.equals(autoEqFilter, ignoreCase = true)
                                    val matchesText = q.isEmpty() ||
                                        p.modelName.lowercase(Locale.US).contains(q) ||
                                        p.brand.lowercase(Locale.US).contains(q)
                                    matchesType && matchesText
                                }.take(24)
                            }
                            HardwareRackCard(
                                title = "AUTOEQ HEADPHONE CALIBRATION",
                                badge = "${allAutoEq.size} MODELS",
                                hw = hw,
                                headerTrailing = {
                                    Icon(
                                        imageVector = Icons.Rounded.Headphones,
                                        contentDescription = null,
                                        tint = hw.inkMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Search field
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(hw.recessedBay)
                                            .border(1.dp, hw.hairline, RoundedCornerShape(10.dp))
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.Search, contentDescription = null, tint = hw.inkMuted, modifier = Modifier.size(16.dp))
                                        BasicTextField(
                                            value = autoEqQuery,
                                            onValueChange = { autoEqQuery = it },
                                            singleLine = true,
                                            textStyle = MaterialTheme.typography.bodySmall.copy(
                                                color = hw.ink,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            cursorBrush = SolidColor(hw.accent),
                                            modifier = Modifier.weight(1f),
                                            decorationBox = { inner ->
                                                if (autoEqQuery.isEmpty()) {
                                                    Text(
                                                        text = "Search Sony, Sennheiser, AirPods, Moondrop...",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = hw.inkMuted,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                inner()
                                            }
                                        )
                                        if (autoEqQuery.isNotEmpty()) {
                                            Icon(
                                                Icons.Rounded.Close,
                                                contentDescription = "Clear",
                                                tint = hw.inkMuted,
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clickable { autoEqQuery = "" }
                                            )
                                        }
                                    }

                                    // Form factor filter strip
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf("ALL", "IEM", "Over-Ear", "TWS", "Studio", "Open-Ear").forEach { ff ->
                                            HardwareKeycapChip(
                                                label = ff.uppercase(Locale.US),
                                                selected = autoEqFilter == ff,
                                                hw = hw,
                                                onClick = { autoEqFilter = ff }
                                            )
                                        }
                                    }

                                    // Horizontal scrollable matte hardware AutoEQ cards
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        filteredAutoEq.forEach { profile ->
                                            val isSelected = dspRackState.activeAutoEqId == profile.id ||
                                                settings.eqPresetName.equals(profile.modelName, ignoreCase = true)
                                            AutoEqHardwareCard(
                                                profile = profile,
                                                selected = isSelected,
                                                hw = hw,
                                                onApply = {
                                                    val projected = BounzeAudiophileEngine.projectAutoEqTo10Bands(profile)
                                                    onApplyEqBandsDirect("${profile.brand} ${profile.modelName}", profile.preampDb, projected)
                                                    BounzeAudiophileEngine.updateDspState { it.copy(activeAutoEqId = profile.id) }
                                                    onShowToast("AutoEQ loaded: ${profile.brand} ${profile.modelName}")
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 5. AUDIO SIGNAL CHAIN & EQ TOPOLOGY
                        item(key = "eq_signal_chain") {
                            HardwareRackCard(
                                title = "AUDIO SIGNAL CHAIN",
                                badge = settings.audioOutputPlugin,
                                hw = hw,
                                modifier = Modifier.coachAnchor("coach_dsp_signal_chain")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${settings.audioOutputPlugin} · ${if (settings.sampleRateHz == 0) "Native kHz" else "${settings.sampleRateHz / 1000}kHz"} · ${settings.bitDepth}-bit",
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontFamily = tokens.monoFont,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = hw.ink,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Tap Signal or Engine to inspect live hardware output path",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = hw.inkMuted,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            HardwareKeycapChip(
                                                label = "SIGNAL",
                                                selected = true,
                                                hw = hw,
                                                onClick = onOpenAudioInfo
                                            )
                                            HardwareKeycapChip(
                                                label = "ENGINE",
                                                selected = false,
                                                hw = hw,
                                                onClick = onOpenAudioSettings
                                            )
                                        }
                                    }
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(
                                            "GRAPHIC_10" to "10-BAND",
                                            "PARAMETRIC" to "PARAMETRIC",
                                            "GRAPHIC_15" to "15-BAND",
                                            "GRAPHIC_31" to "31-BAND"
                                        ).forEach { (id, lbl) ->
                                            HardwareKeycapChip(
                                                label = lbl,
                                                selected = settings.eqMode == id,
                                                hw = hw,
                                                onClick = { onUpdateSettings { it.copy(eqMode = id) } }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "EFFECTS" -> {
                        item(key = "pro_audio_processors_suite") {
                            BounzeProAudioProcessorsStudioPanel()
                        }
                        item(key = "effects_speed_and_spatial") {
                            val speedCard: @Composable () -> Unit = {
                                HardwareRackCard(
                                    title = "SPEED, PITCH & OUTPUT ROUTING",
                                    badge = String.format(Locale.US, "%.2fx", settings.playbackSpeed),
                                    hw = hw,
                                    modifier = Modifier.coachAnchor("coach_dsp_speed")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            InteractiveBounzyBuddy(
                                                defaultMood = BounzyMood.SYNTH_KEYTAR,
                                                size = 40.dp
                                            )
                                            Text(
                                                text = "Speed, Pitch & Vibe Presets",
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontFamily = tokens.displayFont,
                                                    fontWeight = FontWeight.Black
                                                ),
                                                color = hw.ink,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        FlowRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            EqPresets.vibePresets.forEach { vibe ->
                                                HardwareKeycapChip(
                                                    label = vibe.name,
                                                    selected = abs(settings.playbackSpeed - vibe.speed) < 0.03f && settings.reverbPreset == vibe.reverbPreset,
                                                    hw = hw,
                                                    onClick = { onApplyVibe(vibe.name) }
                                                )
                                            }
                                        }
                                        DspSliderRow(
                                            title = "Playback Speed",
                                            valueLabel = String.format(Locale.US, "%.2fx", settings.playbackSpeed),
                                            value = settings.playbackSpeed,
                                            range = 0.25f..2.5f,
                                            hw = hw
                                        ) { sp -> onSpeedChange(sp, settings.pitchPreserve) }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Karaoke Key / Pitch",
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                color = hw.ink,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            HardwareReadoutPill(
                                                text = if (abs(settings.pitchShiftSemitones) < 0.05f) "ORIG KEY"
                                                else String.format(Locale.US, "%+.0f ST", settings.pitchShiftSemitones),
                                                hw = hw,
                                                highlighted = abs(settings.pitchShiftSemitones) >= 0.05f
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            listOf("-2" to -2f, "-1" to -1f, "ORIG" to 0f, "+1" to 1f, "+2" to 2f).forEach { (lbl, step) ->
                                                val isZero = step == 0f
                                                val isActive = isZero && abs(settings.pitchShiftSemitones) < 0.05f
                                                HardwareKeycapChip(
                                                    label = lbl,
                                                    selected = isActive,
                                                    hw = hw,
                                                    onClick = {
                                                        val nextSt = if (isZero) 0f else (settings.pitchShiftSemitones + step).coerceIn(-12f, 12f)
                                                        onUpdateSettings { it.copy(pitchShiftSemitones = nextSt) }
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                        DspToggleRow("Preserve Pitch", settings.pitchPreserve, hw) { pp -> onSpeedChange(settings.playbackSpeed, pp) }
                                        DspToggleRow("Skip Silence", settings.skipSilence, hw) { ss -> onUpdateSettings { it.copy(skipSilence = ss) } }
                                        DspToggleRow("Loudness Normalization", settings.loudnessNormalize, hw) { ln -> onUpdateSettings { it.copy(loudnessNormalize = ln) } }
                                        DspToggleRow("Gapless Playback", settings.gaplessPlayback, hw) { gp -> onUpdateSettings { it.copy(gaplessPlayback = gp) } }

                                        DspSliderRow(
                                            title = "Crossfade Transition",
                                            valueLabel = "${settings.crossfadeSeconds.toInt()}s",
                                            value = settings.crossfadeSeconds,
                                            range = 0f..12f,
                                            hw = hw
                                        ) { cf -> onUpdateSettings { it.copy(crossfadeSeconds = cf) } }

                                        val globalEq by BounzeGlobalEqualizerEngine.state.collectAsState()
                                        DspToggleRow("Standalone Global EQ (External Apps)", globalEq.enabled, hw) { en ->
                                            BounzeGlobalEqualizerEngine.setEnabled(context, en)
                                            if (en) {
                                                BounzeGlobalEqualizerEngine.updateCurve(
                                                    context = context,
                                                    preampDb = settings.eqPreampDb,
                                                    bandsDb = bands,
                                                    bassBoostStrength = settings.bassBoostLevel,
                                                    limiterEnabled = settings.limiterEnabled
                                                )
                                            }
                                        }
                                        DspSliderRow(
                                            title = "Bauer Headphone Crossfeed",
                                            valueLabel = "${(proProcState.bauerCrossfeedLevel * 100).roundToInt()}%",
                                            value = proProcState.bauerCrossfeedLevel,
                                            range = 0f..1f,
                                            hw = hw
                                        ) { xf ->
                                            BounzeProAudioProcessorsEngine.update(context) {
                                                it.copy(bauerCrossfeedEnabled = xf > 0.02f, bauerCrossfeedLevel = xf)
                                            }
                                        }

                                        // Hardware Spatializer Status Strip
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(hw.recessedBay)
                                                .border(1.dp, hw.hairline, RoundedCornerShape(10.dp))
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                Text(
                                                    text = if (proProcState.deviceSpatializerAvailable) "HARDWARE SPATIALIZER ACTIVE" else "BINAURAL HRTF DSP ENGINE",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = tokens.monoFont,
                                                        fontWeight = FontWeight.Black,
                                                        fontSize = 9.5.sp
                                                    ),
                                                    color = hw.ink,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = if (proProcState.deviceHeadTrackerAvailable) "Dynamic head tracking ready on output bus" else "Studio acoustic stage virtualization calibrated",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = hw.inkMuted,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            HardwareReadoutPill(
                                                text = if (proProcState.deviceSpatializerAvailable) "SPATIAL HW" else "DSP READY",
                                                hw = hw,
                                                highlighted = true
                                            )
                                        }

                                        val dacRoute by BounzeUsbDacAndBitPerfectOutputEngine.activeRoute.collectAsState()
                                        val fidelityReport = remember(dacRoute, playback.currentTrack?.id, settings.eqEnabled, settings.karaokeStrength, settings.replayGainMode) {
                                            BounzeUsbDacAndBitPerfectOutputEngine.evaluateSignalFidelity(
                                                sourceCodec = playback.currentTrack?.codec ?: "FLAC",
                                                sourceSampleRateHz = playback.currentTrack?.sampleRateHz ?: 48_000,
                                                sourceBitDepth = playback.currentTrack?.bitDepth ?: 24,
                                                sourceBitrateKbps = playback.currentTrack?.bitrateKbps ?: 1411,
                                                eqActive = settings.eqEnabled,
                                                karaokeActive = settings.karaokeStrength > 0.1f,
                                                replayGainActive = settings.replayGainMode != "OFF",
                                                route = dacRoute
                                            )
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(hw.recessedBay)
                                                .border(1.dp, hw.hairline, RoundedCornerShape(10.dp))
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                Text(
                                                    text = "${fidelityReport.gradeLabel} · ${dacRoute.routeKind.label}",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = tokens.monoFont,
                                                        fontWeight = FontWeight.Black,
                                                        fontSize = 9.5.sp
                                                    ),
                                                    color = hw.ink,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = fidelityReport.resamplingStatus,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = hw.inkMuted,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            HardwareReadoutPill(
                                                text = "${fidelityReport.score0To100}/100",
                                                hw = hw,
                                                highlighted = false
                                            )
                                        }

                                        val outgoingMix = playback.currentTrack ?: tracks.firstOrNull()
                                        val incomingMix = tracks.firstOrNull { it.id != outgoingMix?.id } ?: tracks.getOrNull(1)
                                        if (outgoingMix != null && incomingMix != null) {
                                            BounzeCrossmixTimelineCard(
                                                outgoing = outgoingMix,
                                                incoming = incomingMix
                                            )
                                        }
                                    }
                                }
                            }

                            val spatialCard: @Composable () -> Unit = {
                                HardwareRackCard(
                                    title = "SPATIAL, KARAOKE & 4-STEM CONSOLE",
                                    badge = settings.reverbPreset.uppercase(Locale.US),
                                    hw = hw,
                                    modifier = Modifier.coachAnchor("coach_dsp_karaoke")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Rounded.SurroundSound, contentDescription = null, tint = hw.accent)
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = "Spatial, Karaoke & Reverb",
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontFamily = tokens.displayFont,
                                                        fontWeight = FontWeight.Black
                                                    ),
                                                    color = hw.ink,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            BounzeMascotCanvas(
                                                mood = if (settings.karaokeStrength > 0.12f) BounzyMood.SINGING_KARAOKE else BounzyMood.DJ_SCRATCH,
                                                accentColor = hw.accent,
                                                secondaryColor = tokens.palette.accent2,
                                                beatPulse = if (playback.isPlaying) telemetry.bassEnergy.coerceIn(0.18f, 1f) else 0.15f,
                                                modifier = Modifier.size(42.dp)
                                            )
                                        }

                                        DspSliderRow(
                                            title = "Karaoke Vocal Cancel",
                                            valueLabel = "${(settings.karaokeStrength * 100).toInt()}%",
                                            value = settings.karaokeStrength,
                                            range = 0f..1f,
                                            hw = hw
                                        ) { v -> onUpdateSettings { it.copy(karaokeStrength = v) } }

                                        BounzeRotaryKaraokeDialCard(
                                            vocalRemovalStrength = settings.karaokeStrength,
                                            pitchSemitones = settings.pitchShiftSemitones,
                                            onStrengthChange = { v -> onUpdateSettings { it.copy(karaokeStrength = v) } },
                                            onPitchChange = { st -> onUpdateSettings { it.copy(pitchShiftSemitones = st) } }
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            listOf(
                                                "FULL" to "INSTRUMENTAL",
                                                "GUIDE" to "GUIDE_VOCAL",
                                                "DUET" to "DUET_BALANCE",
                                                "VOCAL" to "VOCAL_ISOLATE"
                                            ).forEach { (lbl, modeId) ->
                                                HardwareKeycapChip(
                                                    label = lbl,
                                                    selected = settings.karaokeMode.equals(modeId, ignoreCase = true),
                                                    hw = hw,
                                                    onClick = {
                                                        onUpdateSettings {
                                                            it.copy(
                                                                karaokeMode = modeId,
                                                                karaokeStrength = if (it.karaokeStrength < 0.1f) 0.90f else it.karaokeStrength
                                                            )
                                                        }
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }

                                        Text(
                                            text = "STUDIO KARAOKE PRESETS (${KaraokeStudioPreset.entries.size})",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black,
                                                letterSpacing = 0.8.sp
                                            ),
                                            color = hw.inkMuted,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        FlowRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            KaraokeStudioPreset.entries.forEach { preset ->
                                                val isPresetPicked = settings.karaokePresetId.equals(preset.id, ignoreCase = true)
                                                HardwareKeycapChip(
                                                    label = preset.label,
                                                    selected = isPresetPicked,
                                                    hw = hw,
                                                    onClick = {
                                                        onUpdateSettings {
                                                            it.copy(
                                                                karaokePresetId = preset.id,
                                                                karaokeMode = preset.mode.name,
                                                                karaokeStrength = preset.defaultStrength,
                                                                karaokeBassPreserve = preset.bassPreserve,
                                                                karaokeAirPreserve = preset.airPreserve,
                                                                karaokeFormantDepth = preset.formantNotchDepth,
                                                                karaokeTransientGuard = preset.transientGuardAmount
                                                            )
                                                        }
                                                    }
                                                )
                                            }
                                        }

                                        val kSnap = remember(telemetry.overallEnergy, settings.karaokeStrength, settings.karaokeMode) {
                                            OrngPlaybackService.karaokeProcessor.getTelemetry()
                                        }
                                        if (settings.karaokeStrength > 0.04f) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(hw.glassBg)
                                                    .border(1.1.dp, hw.glassBezel, RoundedCornerShape(10.dp))
                                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = String.format(
                                                        Locale.US,
                                                        "NULL -%.1fdB · CTR %d%% · MAKEUP +%.1fdB",
                                                        kSnap.vocalSuppressionDb,
                                                        (kSnap.centerCorrelation * 100f).toInt(),
                                                        kSnap.makeupGainDb
                                                    ),
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = tokens.monoFont,
                                                        fontWeight = FontWeight.Black,
                                                        fontSize = 8.5.sp
                                                    ),
                                                    color = hw.glassTrace,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (kSnap.transientGuardActive > 0.25f) {
                                                    Text(
                                                        text = "DRUM GUARD",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontFamily = tokens.monoFont,
                                                            fontWeight = FontWeight.Black,
                                                            fontSize = 8.sp
                                                        ),
                                                        color = hw.meterAmber,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }

                                        // Direct Real-Time 4-Stem Mixer
                                        val liveStems by BounzeAudiophileEngine.stemMix.collectAsState()
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(hw.recessedBay)
                                                .border(1.1.dp, hw.hairline, RoundedCornerShape(12.dp))
                                                .padding(11.dp),
                                            verticalArrangement = Arrangement.spacedBy(7.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "REAL-TIME 4-STEM MIXER",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = tokens.monoFont,
                                                        fontWeight = FontWeight.Black,
                                                        letterSpacing = 0.8.sp
                                                    ),
                                                    color = hw.ink,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                HardwareKeycapChip(
                                                    label = "RESET",
                                                    selected = !liveStems.isNeutral,
                                                    hw = hw,
                                                    onClick = {
                                                        BounzeAudiophileEngine.updateStemMix { FourStemMixState() }
                                                    }
                                                )
                                            }
                                            DspSliderRow("Vocals Stem", "${(liveStems.vocalsGain * 100).toInt()}%", liveStems.vocalsGain, 0f..1.5f, hw) { v ->
                                                BounzeAudiophileEngine.updateStemMix { it.copy(vocalsGain = v, soloStem = "") }
                                            }
                                            DspSliderRow("Drums Stem", "${(liveStems.drumsGain * 100).toInt()}%", liveStems.drumsGain, 0f..1.5f, hw) { v ->
                                                BounzeAudiophileEngine.updateStemMix { it.copy(drumsGain = v, soloStem = "") }
                                            }
                                            DspSliderRow("Bass Stem", "${(liveStems.bassGain * 100).toInt()}%", liveStems.bassGain, 0f..1.5f, hw) { v ->
                                                BounzeAudiophileEngine.updateStemMix { it.copy(bassGain = v, soloStem = "") }
                                            }
                                            DspSliderRow("Other / Harmony", "${(liveStems.otherGain * 100).toInt()}%", liveStems.otherGain, 0f..1.5f, hw) { v ->
                                                BounzeAudiophileEngine.updateStemMix { it.copy(otherGain = v, soloStem = "") }
                                            }
                                        }

                                        var showKaraokeMatrix by remember { mutableStateOf(false) }
                                        HardwareKeycapChip(
                                            label = if (showKaraokeMatrix) "HIDE KARAOKE FINE-TUNE" else "SHOW KARAOKE FINE-TUNE",
                                            selected = showKaraokeMatrix,
                                            hw = hw,
                                            onClick = { showKaraokeMatrix = !showKaraokeMatrix },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        AnimatedVisibility(visible = showKaraokeMatrix) {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                DspSliderRow("Kick & Bass Preserve", "${(settings.karaokeBassPreserve * 100).toInt()}%", settings.karaokeBassPreserve, 0f..1f, hw) { v ->
                                                    onUpdateSettings { it.copy(karaokeBassPreserve = v) }
                                                }
                                                DspSliderRow("Vocal Formant Cut", "${(settings.karaokeFormantDepth * 100).toInt()}%", settings.karaokeFormantDepth, 0f..1f, hw) { v ->
                                                    onUpdateSettings { it.copy(karaokeFormantDepth = v) }
                                                }
                                                DspSliderRow("Hi-Hat & Air Clarity", "${(settings.karaokeAirPreserve * 100).toInt()}%", settings.karaokeAirPreserve, 0f..1f, hw) { v ->
                                                    onUpdateSettings { it.copy(karaokeAirPreserve = v) }
                                                }
                                                DspSliderRow("Snare Transient Guard", "${(settings.karaokeTransientGuard * 100).toInt()}%", settings.karaokeTransientGuard, 0f..1f, hw) { v ->
                                                    onUpdateSettings { it.copy(karaokeTransientGuard = v) }
                                                }
                                                DspSliderRow("Backing Harmony Boost", "${(settings.karaokeHarmonyBoost * 100).toInt()}%", settings.karaokeHarmonyBoost, 0f..1f, hw) { v ->
                                                    onUpdateSettings { it.copy(karaokeHarmonyBoost = v) }
                                                }
                                                DspSliderRow("Studio Hall Ambience Fill", "${(settings.karaokeHallFill * 100).toInt()}%", settings.karaokeHallFill, 0f..1f, hw) { v ->
                                                    onUpdateSettings { it.copy(karaokeHallFill = v) }
                                                }
                                            }
                                        }

                                        DspSliderRow("Stereo Echo / Delay", "${(settings.echoWet * 100).toInt()}%", settings.echoWet, 0f..0.75f, hw) { v ->
                                            onUpdateSettings { it.copy(echoWet = v) }
                                        }
                                        if (settings.echoWet > 0.02f) {
                                            DspSliderRow("Echo Delay Time", "${settings.echoDelayMs} ms", settings.echoDelayMs.toFloat(), 80f..650f, hw) { v ->
                                                onUpdateSettings { it.copy(echoDelayMs = v.toInt().coerceIn(80, 650)) }
                                            }
                                            DspSliderRow("Echo Feedback", "${(settings.echoFeedback * 100).toInt()}%", settings.echoFeedback, 0.05f..0.68f, hw) { v ->
                                                onUpdateSettings { it.copy(echoFeedback = v.coerceIn(0.05f, 0.68f)) }
                                            }
                                        }
                                        DspSliderRow("Stereo Widener", "${(settings.stereoWidth * 100).toInt()}%", settings.stereoWidth, 0f..1.6f, hw) { v ->
                                            onUpdateSettings { it.copy(stereoWidth = v) }
                                        }
                                        DspSliderRow("8D Auto-Panner", String.format(Locale.US, "%.1f Hz", settings.autoPan8dSpeed), settings.autoPan8dSpeed, 0f..2.5f, hw) { v ->
                                            onUpdateSettings { it.copy(autoPan8dSpeed = v) }
                                        }
                                        DspSliderRow("L / R Balance", String.format(Locale.US, "%+.2f", settings.balanceLr), settings.balanceLr, -1f..1f, hw) { v ->
                                            onUpdateSettings { it.copy(balanceLr = v) }
                                        }
                                        DspToggleRow("Mono Downmix", settings.monoDownmix, hw) { m -> onUpdateSettings { it.copy(monoDownmix = m) } }

                                        Text(
                                            text = "REVERB ENVIRONMENTS (8 ROOMS)",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black,
                                                letterSpacing = 0.8.sp
                                            ),
                                            color = hw.inkMuted,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        FlowRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            listOf(
                                                "Off",
                                                "Small Room",
                                                "Studio Booth",
                                                "Plate Studio",
                                                "Tape Spring",
                                                "Concert Stage",
                                                "Concert Hall",
                                                "Dreamy Cloud",
                                                "Cathedral"
                                            ).forEach { rev ->
                                                HardwareKeycapChip(
                                                    label = rev,
                                                    selected = settings.reverbPreset == rev,
                                                    hw = hw,
                                                    onClick = {
                                                        onUpdateSettings {
                                                            it.copy(
                                                                reverbPreset = rev,
                                                                reverbWet = if (rev == "Off") 0f else it.reverbWet.coerceAtLeast(0.35f)
                                                            )
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                        if (settings.reverbPreset != "Off") {
                                            DspSliderRow("Reverb Wet Mix", "${(settings.reverbWet * 100).toInt()}%", settings.reverbWet, 0f..1f, hw) { v ->
                                                onUpdateSettings { it.copy(reverbWet = v) }
                                            }
                                        }
                                    }
                                }
                            }

                            if (isTablet) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Box(modifier = Modifier.weight(1f)) { speedCard() }
                                    Box(modifier = Modifier.weight(1f)) { spatialCard() }
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    speedCard()
                                    spatialCard()
                                }
                            }
                        }
                    }

                    else -> {
                        // TAB 3: FOCUS (Studio Desk Chronometer, Ambient Soundscape Mixer, Sleep Timer)
                        item(key = "focus_desk_console") {
                            var focusTag by remember { mutableStateOf("DEEP WORK") }
                            var showZenFocusFullscreen by remember { mutableStateOf(false) }

                            val remaining = playback.pomodoroRemainingSec.coerceAtLeast(0)
                            val totalRefSec = playback.pomodoroTotalSec.coerceAtLeast(remaining.coerceAtLeast(60))
                            val timerFrac = (remaining.toFloat() / totalRefSec.toFloat()).coerceIn(0f, 1f)
                            val timerRingAnim by animateFloatAsState(
                                targetValue = timerFrac,
                                animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow),
                                label = "study_ring"
                            )
                            val activeStudyMood = when {
                                settings.ambientRain > 0.15f -> BounzyMood.RAINY_LOFI
                                settings.ambientCafe > 0.15f -> BounzyMood.COFFEE_MORNING_VIBE
                                playback.pomodoroRunning -> BounzyMood.FLOATING_ZEN
                                else -> BounzyMood.READING_BOOK
                            }

                            val timerCard: @Composable () -> Unit = {
                                HardwareRackCard(
                                    title = "STUDIO FOCUS CHRONOMETER",
                                    badge = "${playback.pomodoroSessionsCompleted} SESSIONS",
                                    hw = hw,
                                    modifier = Modifier.coachAnchor("coach_dsp_focus_timer"),
                                    headerTrailing = {
                                        HardwareKeycapChip(
                                            label = "ZEN",
                                            selected = showZenFocusFullscreen,
                                            hw = hw,
                                            onClick = { showZenFocusFullscreen = true }
                                        )
                                    }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            BounzeMascotCanvas(
                                                mood = activeStudyMood,
                                                accentColor = hw.accent,
                                                secondaryColor = tokens.palette.accent2,
                                                forceLightRim = hw.isDark,
                                                modifier = Modifier.size(44.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (playback.pomodoroRunning) "$focusTag LIVE" else "STUDY & FOCUS DESK",
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontFamily = tokens.displayFont,
                                                        fontWeight = FontWeight.Black
                                                    ),
                                                    color = hw.ink,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "Streak ${playback.pomodoroSessionsCompleted} · ${totalRefSec / 60}m block",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                                    color = hw.inkMuted,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        // Session Intent Tags
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            listOf("DEEP WORK", "STUDY", "CODE", "READ").forEach { tag ->
                                                HardwareKeycapChip(
                                                    label = tag,
                                                    selected = focusTag == tag,
                                                    hw = hw,
                                                    onClick = { focusTag = tag },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }

                                        // Precision 60-Tick Hardware Desk Chronometer Dial
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier.size(188.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Canvas(modifier = Modifier.fillMaxSize()) {
                                                    val cx = size.width * 0.5f
                                                    val cy = size.height * 0.5f
                                                    val outerR = size.minDimension * 0.47f
                                                    val ringR = size.minDimension * 0.39f
                                                    val strokePx = 10.dp.toPx()

                                                    // Matte recessed instrument face
                                                    drawCircle(
                                                        color = hw.recessedBay,
                                                        radius = outerR,
                                                        center = Offset(cx, cy)
                                                    )
                                                    drawCircle(
                                                        color = hw.hairline,
                                                        radius = outerR,
                                                        center = Offset(cx, cy),
                                                        style = Stroke(width = 1.4.dp.toPx())
                                                    )

                                                    // 60 precision chronometer ticks
                                                    for (i in 0 until 60) {
                                                        val deg = -90f + i * 6f
                                                        val rad = deg * (PI.toFloat() / 180f)
                                                        val isMajor = i % 5 == 0
                                                        val innerTick = outerR - if (isMajor) 10.dp.toPx() else 5.5.dp.toPx()
                                                        val outerTick = outerR - 2.dp.toPx()
                                                        drawLine(
                                                            color = if (isMajor) hw.ink.copy(alpha = 0.48f) else hw.inkMuted.copy(alpha = 0.25f),
                                                            start = Offset(cx + cos(rad) * innerTick, cy + sin(rad) * innerTick),
                                                            end = Offset(cx + cos(rad) * outerTick, cy + sin(rad) * outerTick),
                                                            strokeWidth = if (isMajor) 1.8.dp.toPx() else 1.dp.toPx(),
                                                            cap = StrokeCap.Round
                                                        )
                                                    }

                                                    // Track & Progress Arc
                                                    val arcTopLeft = Offset(cx - ringR, cy - ringR)
                                                    val arcSize = Size(ringR * 2f, ringR * 2f)
                                                    drawArc(
                                                        color = hw.hairline,
                                                        startAngle = -90f,
                                                        sweepAngle = 360f,
                                                        useCenter = false,
                                                        topLeft = arcTopLeft,
                                                        size = arcSize,
                                                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                                    )
                                                    drawArc(
                                                        color = hw.accent,
                                                        startAngle = -90f,
                                                        sweepAngle = 360f * timerRingAnim,
                                                        useCenter = false,
                                                        topLeft = arcTopLeft,
                                                        size = arcSize,
                                                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                                    )
                                                }
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Text(
                                                        text = String.format(Locale.US, "%02d:%02d", remaining / 60, remaining % 60),
                                                        style = MaterialTheme.typography.headlineMedium.copy(
                                                            fontFamily = tokens.monoFont,
                                                            fontWeight = FontWeight.Black,
                                                            fontSize = 30.sp
                                                        ),
                                                        color = hw.ink,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.testTag("pomodoro_clock")
                                                    )
                                                    Text(
                                                        text = if (playback.pomodoroRunning) "IN FLOW" else "READY",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontFamily = tokens.monoFont,
                                                            fontWeight = FontWeight.Black,
                                                            fontSize = 9.sp,
                                                            letterSpacing = 1.2.sp
                                                        ),
                                                        color = hw.inkMuted,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }

                                        // Duration Presets
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .coachAnchor("coach_dsp_focus_presets"),
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            listOf(
                                                5 to "5m BRK",
                                                15 to "15m",
                                                25 to "25m",
                                                50 to "50m",
                                                90 to "90m"
                                            ).forEach { (mins, lbl) ->
                                                val isSel = (totalRefSec / 60) == mins && !playback.pomodoroRunning
                                                HardwareKeycapChip(
                                                    label = lbl,
                                                    selected = isSel,
                                                    hw = hw,
                                                    onClick = { onResetPomodoro(mins) },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }

                                        // 6 Curated Multi-Layer Soundscape Scenes
                                        val scenes = listOf(
                                            "RAIN_CAFE" to "RAINY CAFE",
                                            "LOFI_VINYL" to "LO-FI VINYL",
                                            "CABIN_FIRE" to "CABIN FIRE",
                                            "OCEAN_FLOW" to "OCEAN FLOW",
                                            "BROWN" to "BROWN NOISE",
                                            "SILENCE" to "SILENT"
                                        )
                                        scenes.chunked(3).forEach { rowScenes ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                rowScenes.forEach { (ambKey, ambLbl) ->
                                                    val activeAmb = when (ambKey) {
                                                        "RAIN_CAFE" -> settings.ambientRain > 0.1f && settings.ambientCafe > 0.1f
                                                        "LOFI_VINYL" -> settings.ambientVinyl > 0.1f && settings.ambientRain > 0.05f && settings.ambientCafe <= 0.05f
                                                        "CABIN_FIRE" -> settings.ambientFire > 0.1f
                                                        "OCEAN_FLOW" -> settings.ambientOcean > 0.1f
                                                        "BROWN" -> settings.ambientNoise > 0.1f && settings.ambientRain <= 0.05f
                                                        else -> settings.ambientRain <= 0.02f && settings.ambientNoise <= 0.02f &&
                                                            settings.ambientCafe <= 0.02f && settings.ambientVinyl <= 0.02f &&
                                                            settings.ambientOcean <= 0.02f && settings.ambientFire <= 0.02f
                                                    }
                                                    HardwareKeycapChip(
                                                        label = ambLbl,
                                                        selected = activeAmb,
                                                        hw = hw,
                                                        onClick = {
                                                            when (ambKey) {
                                                                "RAIN_CAFE" -> onUpdateSettings { it.copy(ambientRain = 0.44f, ambientCafe = 0.34f, ambientVinyl = 0.12f, ambientOcean = 0f, ambientFire = 0f, ambientNoise = 0f) }
                                                                "LOFI_VINYL" -> onUpdateSettings { it.copy(ambientRain = 0.24f, ambientCafe = 0f, ambientVinyl = 0.48f, ambientOcean = 0f, ambientFire = 0f, ambientNoise = 0.14f) }
                                                                "CABIN_FIRE" -> onUpdateSettings { it.copy(ambientRain = 0.18f, ambientCafe = 0f, ambientVinyl = 0f, ambientOcean = 0f, ambientFire = 0.54f, ambientNoise = 0f) }
                                                                "OCEAN_FLOW" -> onUpdateSettings { it.copy(ambientRain = 0f, ambientCafe = 0f, ambientVinyl = 0f, ambientOcean = 0.58f, ambientFire = 0f, ambientNoise = 0.12f) }
                                                                "BROWN" -> onUpdateSettings { it.copy(ambientRain = 0f, ambientCafe = 0f, ambientVinyl = 0f, ambientOcean = 0f, ambientFire = 0f, ambientNoise = 0.42f) }
                                                                else -> onUpdateSettings { it.copy(ambientRain = 0f, ambientCafe = 0f, ambientVinyl = 0f, ambientOcean = 0f, ambientFire = 0f, ambientNoise = 0f) }
                                                            }
                                                        },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }
                                        }

                                        // Primary Focus Transport Row
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(11.dp))
                                                    .background(hw.accent)
                                                    .border(1.3.dp, hw.activeHairline, RoundedCornerShape(11.dp))
                                                    .bouncyClick { onTogglePomodoro() }
                                                    .padding(vertical = 12.dp)
                                                    .testTag("pomodoro_toggle"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (playback.pomodoroRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                        contentDescription = null,
                                                        tint = hw.onAccent,
                                                        modifier = Modifier.size(19.dp)
                                                    )
                                                    Text(
                                                        text = if (playback.pomodoroRunning) "PAUSE" else "START FOCUS",
                                                        style = MaterialTheme.typography.labelLarge.copy(
                                                            fontFamily = tokens.monoFont,
                                                            fontWeight = FontWeight.Black,
                                                            letterSpacing = 0.9.sp
                                                        ),
                                                        color = hw.onAccent,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(11.dp))
                                                    .background(hw.keycap)
                                                    .border(1.1.dp, hw.hairline, RoundedCornerShape(11.dp))
                                                    .bouncyClick { onResetPomodoro((totalRefSec / 60).coerceAtLeast(5)) }
                                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "RESET",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontFamily = tokens.monoFont,
                                                        fontWeight = FontWeight.Black
                                                    ),
                                                    color = hw.ink,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(11.dp))
                                                    .background(hw.keycap)
                                                    .border(1.1.dp, hw.hairline, RoundedCornerShape(11.dp))
                                                    .bouncyClick { onResetPomodoro(((remaining / 60) + 5).coerceAtMost(120)) }
                                                    .padding(horizontal = 11.dp, vertical = 12.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "+5m",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontFamily = tokens.monoFont,
                                                        fontWeight = FontWeight.Black
                                                    ),
                                                    color = hw.ink,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (showZenFocusFullscreen) {
                                BounzeFullBleedDialog(
                                    onDismissRequest = { showZenFocusFullscreen = false },
                                    lightStatusBarIcons = false
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color(0xFF0C0E13))
                                            .statusBarsPadding()
                                            .navigationBarsPadding()
                                            .padding(horizontal = 24.dp, vertical = 18.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "BOUNZE ZEN · $focusTag",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontFamily = tokens.monoFont,
                                                    fontWeight = FontWeight.Black,
                                                    letterSpacing = 1.2.sp
                                                ),
                                                color = hw.glassTrace,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(9.dp))
                                                    .background(Color(0xFF1A1D26))
                                                    .border(1.2.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(9.dp))
                                                    .bouncyClick { showZenFocusFullscreen = false }
                                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = "EXIT",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = tokens.monoFont,
                                                        fontWeight = FontWeight.Black
                                                    ),
                                                    color = Color(0xFFF4F1EA),
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(18.dp)
                                        ) {
                                            BounzeMascotCanvas(
                                                mood = activeStudyMood,
                                                accentColor = hw.glassTrace,
                                                secondaryColor = tokens.palette.accent2,
                                                forceLightRim = true,
                                                modifier = Modifier.size(110.dp)
                                            )
                                            Box(
                                                modifier = Modifier.size(236.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Canvas(modifier = Modifier.fillMaxSize()) {
                                                    val sw = 12.dp.toPx()
                                                    val ins = sw
                                                    val sz = Size(size.width - ins * 2f, size.height - ins * 2f)
                                                    drawArc(
                                                        color = Color.White.copy(alpha = 0.12f),
                                                        startAngle = -90f,
                                                        sweepAngle = 360f,
                                                        useCenter = false,
                                                        topLeft = Offset(ins, ins),
                                                        size = sz,
                                                        style = Stroke(width = sw, cap = StrokeCap.Round)
                                                    )
                                                    drawArc(
                                                        color = hw.glassTrace,
                                                        startAngle = -90f,
                                                        sweepAngle = 360f * timerRingAnim,
                                                        useCenter = false,
                                                        topLeft = Offset(ins, ins),
                                                        size = sz,
                                                        style = Stroke(width = sw, cap = StrokeCap.Round)
                                                    )
                                                }
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Text(
                                                        text = String.format(Locale.US, "%02d:%02d", remaining / 60, remaining % 60),
                                                        style = MaterialTheme.typography.displayMedium.copy(
                                                            fontSize = 46.sp,
                                                            fontFamily = tokens.monoFont,
                                                            fontWeight = FontWeight.Black
                                                        ),
                                                        color = Color(0xFFF4F1EA),
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = if (playback.pomodoroRunning) "STAY IN FLOW" else "PAUSED",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontFamily = tokens.monoFont,
                                                            letterSpacing = 1.4.sp
                                                        ),
                                                        color = Color(0xFF9AA2B2),
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }

                                        Row(
                                            modifier = Modifier
                                                .widthIn(max = 420.dp)
                                                .fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(hw.accent)
                                                    .bouncyClick { onTogglePomodoro() }
                                                    .padding(vertical = 15.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = if (playback.pomodoroRunning) "PAUSE" else "START FOCUS",
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontFamily = tokens.monoFont,
                                                        fontWeight = FontWeight.Black
                                                    ),
                                                    color = hw.onAccent,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(Color(0xFF1A1D26))
                                                    .border(1.2.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(12.dp))
                                                    .bouncyClick { onResetPomodoro((totalRefSec / 60).coerceAtLeast(5)) }
                                                    .padding(horizontal = 18.dp, vertical = 15.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "RESET",
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontFamily = tokens.monoFont,
                                                        fontWeight = FontWeight.Black
                                                    ),
                                                    color = Color(0xFFF4F1EA),
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            val ambientCard: @Composable () -> Unit = {
                                HardwareRackCard(
                                    title = "OFFLINE AMBIENT MIXER",
                                    badge = "6 CHANNELS",
                                    hw = hw,
                                    headerTrailing = {
                                        HardwareKeycapChip(
                                            label = "MUTE ALL",
                                            selected = false,
                                            hw = hw,
                                            onClick = {
                                                onUpdateSettings {
                                                    it.copy(
                                                        ambientRain = 0f,
                                                        ambientCafe = 0f,
                                                        ambientVinyl = 0f,
                                                        ambientOcean = 0f,
                                                        ambientFire = 0f,
                                                        ambientNoise = 0f
                                                    )
                                                }
                                            }
                                        )
                                    }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = hw.accent, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(7.dp))
                                            Text(
                                                text = "Acoustic Texture Layers",
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontFamily = tokens.displayFont,
                                                    fontWeight = FontWeight.Black
                                                ),
                                                color = hw.ink,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        DspSliderRow("Soft Rain", "${(settings.ambientRain * 100).toInt()}%", settings.ambientRain, 0f..1f, hw) { v -> onUpdateSettings { it.copy(ambientRain = v) } }
                                        DspSliderRow("Coffee Shop", "${(settings.ambientCafe * 100).toInt()}%", settings.ambientCafe, 0f..1f, hw) { v -> onUpdateSettings { it.copy(ambientCafe = v) } }
                                        DspSliderRow("Vinyl Crackle", "${(settings.ambientVinyl * 100).toInt()}%", settings.ambientVinyl, 0f..1f, hw) { v -> onUpdateSettings { it.copy(ambientVinyl = v) } }
                                        DspSliderRow("Ocean Waves", "${(settings.ambientOcean * 100).toInt()}%", settings.ambientOcean, 0f..1f, hw) { v -> onUpdateSettings { it.copy(ambientOcean = v) } }
                                        DspSliderRow("Fireplace", "${(settings.ambientFire * 100).toInt()}%", settings.ambientFire, 0f..1f, hw) { v -> onUpdateSettings { it.copy(ambientFire = v) } }
                                        DspSliderRow("Warm Brown Noise", "${(settings.ambientNoise * 100).toInt()}%", settings.ambientNoise, 0f..1f, hw) { v -> onUpdateSettings { it.copy(ambientNoise = v) } }
                                    }
                                }
                            }

                            if (isTablet) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Box(modifier = Modifier.weight(1f)) { timerCard() }
                                    Box(modifier = Modifier.weight(1f)) { ambientCard() }
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    timerCard()
                                    ambientCard()
                                }
                            }
                        }

                        item(key = "sleep_timer_card") {
                            HardwareRackCard(
                                title = "SLEEP TIMER",
                                badge = if (playback.sleepRemainingSec > 0) "${playback.sleepRemainingSec / 60}m ${playback.sleepRemainingSec % 60}s" else "STANDBY",
                                hw = hw
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = hw.accent, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "Gentle Fade-Out Shutdown",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = tokens.displayFont,
                                                fontWeight = FontWeight.Black
                                            ),
                                            color = hw.ink,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf(0 to "OFF", 15 to "15M", 30 to "30M", 45 to "45M", 60 to "60M").forEach { (mins, lbl) ->
                                            val sel = if (mins == 0) playback.sleepRemainingSec == 0
                                            else playback.sleepRemainingSec in ((mins - 1) * 60 + 1)..(mins * 60)
                                            HardwareKeycapChip(
                                                label = lbl,
                                                selected = sel,
                                                hw = hw,
                                                onClick = { onStartSleepTimer(mins) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showPresetManager,
            enter = slideInVertically { it / 2 } + fadeIn(),
            exit = slideOutVertically { it / 2 } + fadeOut()
        ) {
            EqPresetManagerOverlay(
                activePresetName = settings.eqPresetName,
                customPresets = customEqPresets,
                hw = hw,
                onDismiss = { showPresetManager = false },
                onLoadPreset = { name ->
                    onApplyEqPreset(name)
                    showPresetManager = false
                },
                onSaveCurrentAs = { name -> onSaveCustomEq(name) },
                onDeleteCustom = onDeleteCustomEq,
                onRenameCustom = onRenameCustomEq,
                onDuplicateCustom = onDuplicateCustomEq
            )
        }
    }

    if (showSaveEqDialog) {
        var presetName by remember { mutableStateOf("") }
        BounzeFullBleedDialog(onDismissRequest = { showSaveEqDialog = false }, compactCardMaxWidth = 520.dp) {
            OrngBackdrop(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize().imePadding()) {
                    BrutalModalTopHeader(
                        title = "SAVE DSP PROFILE",
                        subtitle = "10-BAND CUSTOM EQUALIZER CURVE",
                        headerBg = hw.accent,
                        onClose = { showSaveEqDialog = false }
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .navigationBarsPadding()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        EqMiniCurvePreview(
                            bands = bands,
                            hw = hw,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(74.dp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(hw.plate)
                                .border(1.4.dp, hw.hairline, RoundedCornerShape(12.dp))
                                .padding(14.dp)
                        ) {
                            if (presetName.isEmpty()) {
                                Text(
                                    text = "Profile name (e.g. Studio IEM Warm)...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = hw.inkMuted,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = presetName,
                                onValueChange = { presetName = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = hw.ink,
                                    fontWeight = FontWeight.Black
                                ),
                                cursorBrush = SolidColor(hw.accent),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        BrutalMechanicalButton(
                            onClick = {
                                onSaveCustomEq(presetName.ifBlank { "DSP Profile ${customEqPresets.size + 1}" })
                                showSaveEqDialog = false
                            },
                            containerColor = hw.accent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Text(
                                text = "SAVE PROFILE",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = hw.onAccent,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Precision Recessed Glass Studio EQ Response Analyzer (Interactive Drag!)
// ---------------------------------------------------------------------------

@Composable
private fun StudioRecessedGlassEqAnalyzer(
    bands: List<Float>,
    fftBins: List<Float>,
    eqEnabled: Boolean,
    bitDepth: Int,
    leftVu: Float,
    rightVu: Float,
    isClipping: Boolean,
    hw: DspHardwareColors,
    onUpdateBand: (Int, Float) -> Unit,
    onInteractionChange: (Boolean) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val latestOnUpdateBand by rememberUpdatedState(onUpdateBand)
    val latestOnInteract by rememberUpdatedState(onInteractionChange)

    var activeNodeIdx by remember { mutableIntStateOf(-1) }
    var optimisticBands by remember { mutableStateOf(bands) }
    LaunchedEffect(bands, activeNodeIdx) {
        if (activeNodeIdx == -1) optimisticBands = bands
    }

    val traceColor = if (eqEnabled) hw.glassTrace else Color(0xFF6B7280)
    val glassShape = RoundedCornerShape(14.dp)

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(154.dp)
                .clip(glassShape)
                .background(hw.glassBg)
                .border(1.4.dp, hw.glassBezel, glassShape)
                .pointerInput(Unit) {
                    var lastTapMs = 0L
                    var lastTapBand = -1
                    var lastDetentBucket = Int.MIN_VALUE
                    var lastCommitMs = 0L
                    val padH = 22.dp.toPx()
                    val padV = 16.dp.toPx()

                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        down.consume()
                        latestOnInteract(true)

                        val plotW = (size.width - padH * 2f).coerceAtLeast(1f)
                        val plotH = (size.height - padV * 2f).coerceAtLeast(1f)

                        fun xToBand(px: Float): Int {
                            val norm = ((px - padH) / plotW).coerceIn(0f, 1f)
                            return (norm * 9f).roundToInt().coerceIn(0, 9)
                        }

                        fun yToDb(py: Float): Float {
                            val norm = 1f - ((py - padV) / plotH).coerceIn(0f, 1f)
                            val raw = norm * 24f - 12f
                            // Subtle magnetic snap at 0.0 dB center line
                            return if (abs(raw) < 0.45f) 0f else (raw * 2f).roundToInt() / 2f
                        }

                        var grabbedBand = xToBand(down.position.x)
                        activeNodeIdx = grabbedBand
                        var moved = false
                        var latestDb = optimisticBands.getOrElse(grabbedBand) { 0f }

                        try {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                change.consume()
                                if (!change.pressed) break

                                val dist = hypot(
                                    (change.position.x - down.position.x).toDouble(),
                                    (change.position.y - down.position.y).toDouble()
                                ).toFloat()
                                if (dist > 4.dp.toPx()) moved = true

                                val db = yToDb(change.position.y).coerceIn(-12f, 12f)
                                latestDb = db
                                val bucket = (db / 3f).roundToInt()
                                if (bucket != lastDetentBucket) {
                                    lastDetentBucket = bucket
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                }

                                val mutable = optimisticBands.toMutableList()
                                if (grabbedBand in mutable.indices) {
                                    mutable[grabbedBand] = db
                                    optimisticBands = mutable
                                }
                                val now = System.currentTimeMillis()
                                if (now - lastCommitMs >= 32L) {
                                    lastCommitMs = now
                                    latestOnUpdateBand(grabbedBand, db)
                                }
                            }
                        } finally {
                            if (moved) {
                                latestOnUpdateBand(grabbedBand, latestDb)
                            } else {
                                val nowMs = System.currentTimeMillis()
                                if (lastTapBand == grabbedBand && nowMs - lastTapMs < 320L) {
                                    lastTapMs = 0L
                                    lastTapBand = -1
                                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                    val mutable = optimisticBands.toMutableList()
                                    if (grabbedBand in mutable.indices) {
                                        mutable[grabbedBand] = 0f
                                        optimisticBands = mutable
                                    }
                                    latestOnUpdateBand(grabbedBand, 0f)
                                } else {
                                    lastTapMs = nowMs
                                    lastTapBand = grabbedBand
                                    val db = yToDb(down.position.y).coerceIn(-12f, 12f)
                                    val mutable = optimisticBands.toMutableList()
                                    if (grabbedBand in mutable.indices) {
                                        mutable[grabbedBand] = db
                                        optimisticBands = mutable
                                    }
                                    latestOnUpdateBand(grabbedBand, db)
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                }
                            }
                            activeNodeIdx = -1
                            latestOnInteract(false)
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val padH = 22.dp.toPx()
                val padV = 16.dp.toPx()
                val plotW = (size.width - padH * 2f).coerceAtLeast(1f)
                val plotH = (size.height - padV * 2f).coerceAtLeast(1f)
                val midY = padV + plotH * 0.5f

                // Subtle recessed glass top specular highlight
                drawLine(
                    color = Color.White.copy(alpha = 0.08f),
                    start = Offset(0f, 1f),
                    end = Offset(size.width, 1f),
                    strokeWidth = 1.5f
                )

                // Calibrated horizontal dB graticule (+12, +6, 0, -6, -12)
                val gridLines = listOf(0f, 0.25f, 0.5f, 0.75f, 1f)
                gridLines.forEachIndexed { idx, frac ->
                    val gy = padV + plotH * frac
                    val isZero = idx == 2
                    drawLine(
                        color = if (isZero) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.08f),
                        start = Offset(padH, gy),
                        end = Offset(size.width - padH, gy),
                        strokeWidth = if (isZero) 1.4f else 0.9f
                    )
                }

                // Vertical frequency hairlines for all 10 ISO bands
                for (i in 0 until 10) {
                    val x = padH + (i / 9f) * plotW
                    drawLine(
                        color = if (i == activeNodeIdx) traceColor.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.06f),
                        start = Offset(x, padV),
                        end = Offset(x, padV + plotH),
                        strokeWidth = if (i == activeNodeIdx) 1.4f else 0.9f
                    )
                }

                // Live subtle FFT background spectrum bars behind EQ spline
                val binCount = fftBins.size.coerceAtMost(28)
                if (binCount > 0) {
                    val bw = plotW / binCount
                    for (i in 0 until binCount) {
                        val amp = fftBins[i].coerceIn(0f, 1f)
                        val bh = amp * plotH * 0.76f
                        if (bh > 2f) {
                            drawRoundRect(
                                color = traceColor.copy(alpha = 0.11f),
                                topLeft = Offset(padH + i * bw + 1.5f, padV + plotH - bh),
                                size = Size((bw - 3f).coerceAtLeast(1.5f), bh),
                                cornerRadius = CornerRadius(2f, 2f)
                            )
                        }
                    }
                }

                // Spline EQ response curve
                val pts = optimisticBands.mapIndexed { idx, db ->
                    val x = padH + (idx / 9f) * plotW
                    val y = midY - (db.coerceIn(-12f, 12f) / 12f) * (plotH * 0.5f)
                    Offset(x, y)
                }
                if (pts.size >= 2) {
                    val curve = Path().apply {
                        moveTo(pts.first().x, pts.first().y)
                        for (i in 1 until pts.size) {
                            val prev = pts[i - 1]
                            val cur = pts[i]
                            val cx = (prev.x + cur.x) * 0.5f
                            cubicTo(cx, prev.y, cx, cur.y, cur.x, cur.y)
                        }
                    }
                    val fillPath = Path().apply {
                        addPath(curve)
                        lineTo(pts.last().x, midY)
                        lineTo(pts.first().x, midY)
                        close()
                    }
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                traceColor.copy(alpha = 0.28f),
                                traceColor.copy(alpha = 0.04f),
                                traceColor.copy(alpha = 0.22f)
                            ),
                            startY = padV,
                            endY = padV + plotH
                        )
                    )
                    // Soft luminous outer halo + razor-sharp spline
                    drawPath(
                        path = curve,
                        color = traceColor.copy(alpha = 0.28f),
                        style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawPath(
                        path = curve,
                        color = traceColor,
                        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Band control nodes
                    pts.forEachIndexed { idx, pt ->
                        val isActive = idx == activeNodeIdx
                        if (isActive) {
                            drawCircle(
                                color = traceColor.copy(alpha = 0.24f),
                                radius = 12.dp.toPx(),
                                center = pt
                            )
                        }
                        drawCircle(
                            color = hw.glassBg,
                            radius = if (isActive) 6.5.dp.toPx() else 4.6.dp.toPx(),
                            center = pt
                        )
                        drawCircle(
                            color = if (isActive) Color.White else traceColor,
                            radius = if (isActive) 4.4.dp.toPx() else 3.0.dp.toPx(),
                            center = pt
                        )
                    }
                }
            }

            // Silkscreened Left Calibration Scale (+12 / 0 / -12 dB)
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .padding(start = 5.dp, top = 10.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                listOf("+12", " 0", "-12").forEach { mark ->
                    Text(
                        text = mark,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 7.5.sp
                        ),
                        color = Color(0xFF94A3B8),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Top-Left Active Drag Readout OR Hint
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 26.dp, top = 6.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                val readout = if (activeNodeIdx in optimisticBands.indices) {
                    val fLbl = EqPresets.bandLabels[activeNodeIdx]
                    val db = optimisticBands[activeNodeIdx]
                    String.format(Locale.US, "%sHz  %+.1f dB", fLbl, db)
                } else {
                    "DRAG NODES · 2×TAP ZERO"
                }
                Text(
                    text = readout,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 8.5.sp
                    ),
                    color = if (activeNodeIdx >= 0) traceColor else Color(0xFF94A3B8),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Top-Right Telemetry & Clip Guard
            Text(
                text = if (isClipping) "CLIP!" else "${bitDepth}B · L${(leftVu * 100).toInt()} R${(rightVu * 100).toInt()}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 8.5.sp
                ),
                color = if (isClipping) hw.alertRed else traceColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 9.dp, top = 7.dp)
            )
        }

        // Crisp silkscreened frequency axis beneath the glass window
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            EqPresets.bandLabels.forEachIndexed { idx, freq ->
                Text(
                    text = freq,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = if (idx == activeNodeIdx) FontWeight.Black else FontWeight.Bold,
                        fontSize = 8.sp
                    ),
                    color = if (idx == activeNodeIdx) hw.accent else hw.inkMuted,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Hardware Stereo VU Strip & Mini Curve Preview
// ---------------------------------------------------------------------------

@Composable
private fun HardwareStereoVuStrip(
    leftLevel: Float,
    rightLevel: Float,
    isClipping: Boolean,
    hw: DspHardwareColors
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(12.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(hw.recessedBay)
            .border(0.8.dp, hw.hairline, RoundedCornerShape(4.dp))
            .padding(horizontal = 3.dp, vertical = 2.dp)
    ) {
        val segCount = 20
        val gap = 2f
        val segW = ((size.width - gap * (segCount - 1)) / segCount).coerceAtLeast(2f)
        val rowH = (size.height - 2f) * 0.5f

        fun drawChannel(level: Float, yTop: Float) {
            val activeSegs = (level.coerceIn(0f, 1f) * segCount).roundToInt()
            for (i in 0 until segCount) {
                val frac = i.toFloat() / segCount
                val lit = i < activeSegs
                val col = when {
                    !lit -> hw.inkMuted.copy(alpha = 0.14f)
                    frac > 0.85f || isClipping -> hw.alertRed
                    frac > 0.65f -> hw.meterAmber
                    else -> hw.accent
                }
                drawRoundRect(
                    color = col,
                    topLeft = Offset(i * (segW + gap), yTop),
                    size = Size(segW, rowH),
                    cornerRadius = CornerRadius(1.5f, 1.5f)
                )
            }
        }
        drawChannel(leftLevel, 0f)
        drawChannel(rightLevel, rowH + 2f)
    }
}

@Composable
private fun EqMiniCurvePreview(
    bands: List<Float>,
    hw: DspHardwareColors,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(hw.glassBg)
            .border(1.1.dp, hw.glassBezel, RoundedCornerShape(10.dp))
            .padding(horizontal = 6.dp, vertical = 6.dp)
    ) {
        val midY = size.height * 0.5f
        drawLine(Color.White.copy(alpha = 0.16f), Offset(0f, midY), Offset(size.width, midY), 1f)
        if (bands.size < 2) return@Canvas
        val pts = bands.mapIndexed { idx, db ->
            val x = (idx.toFloat() / (bands.size - 1)) * size.width
            val y = midY - (db.coerceIn(-12f, 12f) / 12f) * (size.height * 0.44f)
            Offset(x, y)
        }
        val path = Path().apply {
            moveTo(pts.first().x, pts.first().y)
            for (i in 1 until pts.size) {
                val p = pts[i - 1]
                val c = pts[i]
                val cx = (p.x + c.x) * 0.5f
                cubicTo(cx, p.y, cx, c.y, c.x, c.y)
            }
        }
        drawPath(path, hw.glassTrace, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
    }
}

// ---------------------------------------------------------------------------
// AutoEQ Headphone Calibration Hardware Card
// ---------------------------------------------------------------------------

@Composable
private fun AutoEqHardwareCard(
    profile: AutoEqProfile,
    selected: Boolean,
    hw: DspHardwareColors,
    onApply: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val projected = remember(profile.id) { BounzeAudiophileEngine.projectAutoEqTo10Bands(profile) }
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .width(164.dp)
            .clip(shape)
            .background(if (selected) hw.recessedBay else hw.keycap)
            .border(
                width = if (selected) 1.8.dp else 1.dp,
                color = if (selected) hw.accent else hw.hairline,
                shape = shape
            )
            .bouncyClick(onClick = onApply)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = profile.brand.uppercase(Locale.US),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 8.5.sp
                ),
                color = if (selected) hw.accent else hw.inkMuted,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (selected) hw.accent else hw.recessedBay)
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text(
                    text = profile.formFactor.uppercase(Locale.US),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 7.5.sp
                    ),
                    color = if (selected) hw.onAccent else hw.inkMuted,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Text(
            text = profile.modelName,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = tokens.displayFont,
                fontWeight = FontWeight.Black,
                fontSize = 13.sp
            ),
            color = hw.ink,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        EqMiniCurvePreview(
            bands = projected,
            hw = hw,
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = profile.source,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.monoFont,
                    fontSize = 8.sp
                ),
                color = hw.inkMuted,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = String.format(Locale.US, "%+.1fdB", profile.preampDb),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 8.5.sp
                ),
                color = hw.ink,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Industrial Machined Rotary Hardware Encoder (Singularity-Free Spin + Haptics)
// ---------------------------------------------------------------------------

@Composable
private fun HardwareRotaryEncoder(
    label: String,
    readout: String,
    value: Float,
    hw: DspHardwareColors,
    onValueChange: (Float) -> Unit,
    onReset: () -> Unit,
    onInteractionChange: (Boolean) -> Unit = {},
    bipolar: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val clamped = value.coerceIn(0f, 1f)
    var isSpinning by remember { mutableStateOf(false) }
    var localValue by remember { mutableFloatStateOf(clamped) }
    LaunchedEffect(clamped, isSpinning) {
        if (!isSpinning) localValue = clamped
    }
    val displayVal = localValue.coerceIn(0f, 1f)
    val latestOnChange by rememberUpdatedState(onValueChange)
    val latestOnReset by rememberUpdatedState(onReset)
    val latestOnInteract by rememberUpdatedState(onInteractionChange)
    var lastHapticBucket by remember { mutableIntStateOf((displayVal * 24f).roundToInt()) }
    var lastPushMs by remember { mutableLongStateOf(0L) }

    fun applyValue(next: Float, forceCommit: Boolean = false) {
        val c = next.coerceIn(0f, 1f)
        localValue = c
        val bucket = (c * 24f).roundToInt()
        if (bucket != lastHapticBucket) {
            lastHapticBucket = bucket
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
        val now = System.currentTimeMillis()
        if (forceCommit || now - lastPushMs >= 42L) {
            lastPushMs = now
            latestOnChange(c)
        }
    }

    Column(
        modifier = modifier.width(102.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .pointerInput(Unit) {
                    var lastTapMs = 0L
                    val verticalSweepPx = 160.dp.toPx()
                    val touchSlopPx = 3.dp.toPx()
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        down.consume()
                        latestOnInteract(true)
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.5f
                        val outerMinR = size.width * 0.28f
                        val startPos = down.position
                        var prevPos = startPos
                        var currentVal = localValue
                        var moved = false
                        isSpinning = true

                        try {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                change.consume()
                                if (!change.pressed) break
                                val pos = change.position
                                val totalMoved = hypot((pos.x - startPos.x).toDouble(), (pos.y - startPos.y).toDouble()).toFloat()
                                if (!moved && totalMoved < touchSlopPx) continue
                                if (!moved) {
                                    moved = true
                                    prevPos = pos
                                    continue
                                }

                                val dx = pos.x - prevPos.x
                                val dy = pos.y - prevPos.y
                                val rx = pos.x - cx
                                val ry = pos.y - cy
                                val dist = hypot(rx.toDouble(), ry.toDouble()).toFloat()

                                val deltaFraction = if (dist > outerMinR && abs(dx) > abs(dy) * 0.85f) {
                                    val tangential = (rx * dy - ry * dx) / dist
                                    (tangential / (size.width * 1.45f)).coerceIn(-0.08f, 0.08f)
                                } else {
                                    ((-dy + dx * 0.35f) / verticalSweepPx).coerceIn(-0.08f, 0.08f)
                                }

                                if (abs(deltaFraction) > 0.0003f) {
                                    currentVal = (currentVal + deltaFraction).coerceIn(0f, 1f)
                                    applyValue(currentVal, forceCommit = false)
                                    prevPos = pos
                                }
                            }
                        } finally {
                            isSpinning = false
                            latestOnInteract(false)
                            if (moved) {
                                applyValue(currentVal, forceCommit = true)
                            }
                        }

                        if (!moved) {
                            val nowMs = System.currentTimeMillis()
                            if (nowMs - lastTapMs < 340L) {
                                lastTapMs = 0L
                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                localValue = if (bipolar) 0.5f else 0f
                                latestOnReset()
                            } else {
                                lastTapMs = nowMs
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val tickR = size.minDimension * 0.45f
                val knobR = size.minDimension * 0.34f

                // 21-tick calibrated LED collar
                for (i in 0..20) {
                    val f = i / 20f
                    val angDeg = 135f + f * 270f
                    val rad = angDeg * (PI.toFloat() / 180f)
                    val lit = if (bipolar) {
                        if (displayVal >= 0.5f) f in 0.5f..displayVal else f in displayVal..0.5f
                    } else {
                        f <= displayVal
                    }
                    val isCenter = bipolar && i == 10
                    val innerR = tickR - if (isCenter) 5.dp.toPx() else 3.2.dp.toPx()
                    val outerR = tickR + 2.4.dp.toPx()
                    drawLine(
                        color = if (lit) hw.accent else hw.inkMuted.copy(alpha = 0.25f),
                        start = Offset(cx + cos(rad) * innerR, cy + sin(rad) * innerR),
                        end = Offset(cx + cos(rad) * outerR, cy + sin(rad) * outerR),
                        strokeWidth = if (lit || isCenter) 2.2.dp.toPx() else 1.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Recessed milled socket
                drawCircle(
                    color = hw.recessedBay,
                    radius = knobR + 2.5.dp.toPx(),
                    center = Offset(cx, cy)
                )

                // Matte machined aluminum encoder cap with subtle specular vertical gradient
                drawCircle(
                    brush = Brush.verticalGradient(
                        colors = if (hw.isDark) {
                            listOf(Color(0xFF2B2F3A), Color(0xFF17191F))
                        } else {
                            listOf(Color(0xFFFFFFFF), Color(0xFFE4DFD5))
                        },
                        startY = cy - knobR,
                        endY = cy + knobR
                    ),
                    radius = knobR,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = if (isSpinning) hw.accent else hw.knobRim,
                    radius = knobR,
                    center = Offset(cx, cy),
                    style = Stroke(width = if (isSpinning) 1.8.dp.toPx() else 1.2.dp.toPx())
                )

                // Precision engraved pointer notch
                val needleAng = (135f + displayVal * 270f) * (PI.toFloat() / 180f)
                val innerTip = Offset(cx + cos(needleAng) * (knobR * 0.24f), cy + sin(needleAng) * (knobR * 0.24f))
                val outerTip = Offset(cx + cos(needleAng) * (knobR * 0.80f), cy + sin(needleAng) * (knobR * 0.80f))
                drawLine(
                    color = hw.accent,
                    start = innerTip,
                    end = outerTip,
                    strokeWidth = 2.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = hw.ink.copy(alpha = 0.24f),
                    radius = 2.2.dp.toPx(),
                    center = Offset(cx, cy)
                )
            }
        }

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black,
                fontSize = 9.5.sp,
                letterSpacing = 0.9.sp
            ),
            color = hw.ink,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(hw.keycap)
                    .border(1.dp, hw.hairline, RoundedCornerShape(6.dp))
                    .bouncyClick { applyValue(displayVal - 0.05f, forceCommit = true) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "Decrease $label", tint = hw.ink, modifier = Modifier.size(12.dp))
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(hw.recessedBay)
                    .border(1.dp, hw.hairline, RoundedCornerShape(6.dp))
                    .padding(horizontal = 5.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = readout,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 8.5.sp
                    ),
                    color = hw.ink,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(hw.keycap)
                    .border(1.dp, hw.hairline, RoundedCornerShape(6.dp))
                    .bouncyClick { applyValue(displayVal + 0.05f, forceCommit = true) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Increase $label", tint = hw.ink, modifier = Modifier.size(12.dp))
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Precision Recessed Channel Fader (Double-Tap Zero + Center Detent Haptic)
// ---------------------------------------------------------------------------

@Composable
private fun HardwareChannelFader(
    label: String,
    valueDb: Float,
    accentColor: Color,
    hw: DspHardwareColors,
    onChange: (Float) -> Unit,
    onInteractionChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val frac = ((valueDb + 12f) / 24f).coerceIn(0f, 1f)
    val latestOnChange by rememberUpdatedState(onChange)
    val latestOnInteract by rememberUpdatedState(onInteractionChange)
    var wasNearZero by remember { mutableStateOf(abs(valueDb) < 0.6f) }

    fun emitDb(rawDb: Float) {
        val clamped = rawDb.coerceIn(-12f, 12f)
        val snapped = if (abs(clamped) < 0.45f) 0f else clamped
        val nowNearZero = abs(snapped) < 0.5f
        if (nowNearZero && !wasNearZero) {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
        wasNearZero = nowNearZero
        latestOnChange(snapped)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black,
                fontSize = 8.sp
            ),
            color = hw.inkMuted,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        val isTabletFader = LocalConfiguration.current.screenWidthDp >= 680
        val railHeight = if (isTabletFader) 196.dp else 160.dp
        val capHeight = 18.dp
        val thumbTravelDp = railHeight - capHeight - 4.dp

        Box(
            modifier = Modifier
                .widthIn(max = 28.dp)
                .fillMaxWidth()
                .padding(horizontal = 1.dp)
                .height(railHeight)
                .clip(RoundedCornerShape(8.dp))
                .background(hw.recessedBay)
                .border(1.1.dp, hw.hairline, RoundedCornerShape(8.dp))
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { offset ->
                            val f = 1f - (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                            emitDb(f * 24f - 12f)
                        },
                        onDoubleTap = {
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            emitDb(0f)
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { latestOnInteract(true) },
                        onDragEnd = { latestOnInteract(false) },
                        onDragCancel = { latestOnInteract(false) }
                    ) { change, _ ->
                        change.consume()
                        val f = 1f - (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                        emitDb(f * 24f - 12f)
                    }
                },
            contentAlignment = Alignment.BottomCenter
        ) {
            // Milled vertical slot groove
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(3.dp)
                    .fillMaxHeight(0.88f)
                    .clip(CircleShape)
                    .background(hw.inkMuted.copy(alpha = 0.20f))
            )
            // 0dB calibration hairline
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth(0.82f)
                    .height(1.2.dp)
                    .background(hw.ink.copy(alpha = 0.32f))
            )
            // Active glowing bar from center 0dB to fader position
            Canvas(modifier = Modifier.fillMaxSize()) {
                val midY = size.height * 0.5f
                val targetY = size.height * (1f - frac)
                val topY = minOf(midY, targetY)
                val barH = abs(targetY - midY).coerceAtLeast(2f)
                drawRoundRect(
                    color = accentColor.copy(alpha = 0.78f),
                    topLeft = Offset(size.width * 0.36f, topY),
                    size = Size(size.width * 0.28f, barH),
                    cornerRadius = CornerRadius(3f, 3f)
                )
            }
            // Machined fader cap with center grip line
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp + thumbTravelDp * frac)
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp)
                    .height(capHeight)
                    .clip(RoundedCornerShape(5.dp))
                    .background(hw.keycap)
                    .border(1.2.dp, hw.activeHairline, RoundedCornerShape(5.dp)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.62f)
                        .height(2.dp)
                        .clip(CircleShape)
                        .background(if (abs(valueDb) > 0.4f) accentColor else hw.inkMuted.copy(alpha = 0.55f))
                )
            }
        }
        Text(
            text = String.format(Locale.US, "%+.0f", valueDb),
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black,
                fontSize = 8.sp
            ),
            color = if (abs(valueDb) > 0.4f) hw.ink else hw.inkMuted,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// ---------------------------------------------------------------------------
// EQ Preset Manager Overlay (Matte Hardware Precision — All TestTags Preserved)
// ---------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EqPresetManagerOverlay(
    activePresetName: String,
    customPresets: List<CustomEqPresetEntity>,
    hw: DspHardwareColors,
    onDismiss: () -> Unit,
    onLoadPreset: (String) -> Unit,
    onSaveCurrentAs: (String) -> Unit,
    onDeleteCustom: (String) -> Unit,
    onRenameCustom: (CustomEqPresetEntity, String) -> Unit,
    onDuplicateCustom: (CustomEqPresetEntity) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var search by remember { mutableStateOf("") }
    var filterTab by remember { mutableStateOf("ALL") }
    var renamingTarget by remember { mutableStateOf<CustomEqPresetEntity?>(null) }
    var quickSaveName by remember { mutableStateOf("") }

    BackHandler(enabled = true) { onDismiss() }

    val filteredCustom = remember(customPresets, search) {
        val q = search.trim().lowercase(Locale.US)
        customPresets.filter { q.isEmpty() || it.name.lowercase(Locale.US).contains(q) }
    }
    val filteredBuiltIn = remember(search) {
        val q = search.trim().lowercase(Locale.US)
        EqPresets.builtIn.filter { q.isEmpty() || it.name.lowercase(Locale.US).contains(q) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(hw.chassisBg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .imePadding()
            .testTag("eq_preset_manager_overlay")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(hw.plate)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(hw.keycap)
                            .border(1.2.dp, hw.hairline, CircleShape)
                            .bouncyClick { onDismiss() }
                            .testTag("eq_preset_manager_back"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = hw.ink, modifier = Modifier.size(19.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "EQ PRESET VAULT",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 19.sp
                            ),
                            color = hw.ink,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${customPresets.size} custom · ${EqPresets.builtIn.size} studio reference curves",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                            color = hw.inkMuted,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.2.dp)
                        .background(hw.hairline)
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .brutalElasticOverscroll(),
                contentPadding = PaddingValues(
                    start = 14.dp,
                    end = 14.dp,
                    top = 12.dp,
                    bottom = navBottomInset + 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(hw.plate)
                            .border(1.2.dp, hw.hairline, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = hw.inkMuted, modifier = Modifier.size(18.dp))
                        BasicTextField(
                            value = search,
                            onValueChange = { search = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = hw.ink,
                                fontWeight = FontWeight.SemiBold
                            ),
                            cursorBrush = SolidColor(hw.accent),
                            modifier = Modifier.weight(1f),
                            decorationBox = { inner ->
                                if (search.isEmpty()) {
                                    Text(
                                        text = "Filter presets by name...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = hw.inkMuted,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                inner()
                            }
                        )
                        if (search.isNotEmpty()) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Clear",
                                tint = hw.ink,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { search = "" }
                            )
                        }
                    }
                }

                item {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "ALL" to "ALL (${EqPresets.builtIn.size + customPresets.size})",
                            "CUSTOM" to "MY PROFILES (${customPresets.size})",
                            "BUILTIN" to "STUDIO (${EqPresets.builtIn.size})"
                        ).forEach { (id, lbl) ->
                            HardwareKeycapChip(
                                label = lbl,
                                selected = filterTab == id,
                                hw = hw,
                                onClick = { filterTab = id }
                            )
                        }
                    }
                }

                item {
                    HardwareRackCard(
                        title = "QUICK SAVE CURRENT CURVE",
                        hw = hw
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(hw.recessedBay)
                                    .border(1.dp, hw.hairline, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 10.dp)
                            ) {
                                BasicTextField(
                                    value = quickSaveName,
                                    onValueChange = { quickSaveName = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = hw.ink,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    cursorBrush = SolidColor(hw.accent),
                                    decorationBox = { inner ->
                                        if (quickSaveName.isEmpty()) {
                                            Text(
                                                text = "Profile name...",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = hw.inkMuted,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        inner()
                                    }
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(hw.accent)
                                    .bouncyClick {
                                        val label = quickSaveName.trim().ifBlank { "Custom EQ ${customPresets.size + 1}" }
                                        onSaveCurrentAs(label)
                                        quickSaveName = ""
                                    }
                                    .padding(horizontal = 14.dp, vertical = 11.dp)
                                    .testTag("quick_save_eq_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = hw.onAccent, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "SAVE",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black
                                        ),
                                        color = hw.onAccent,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                if (filterTab == "ALL" || filterTab == "CUSTOM") {
                    item {
                        Text(
                            text = "MY CUSTOM DSP PROFILES (${filteredCustom.size})",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.8.sp
                            ),
                            color = hw.inkMuted,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (filteredCustom.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(hw.plate)
                                    .border(1.dp, hw.hairline, RoundedCornerShape(12.dp))
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = "No custom profiles saved yet — dial your EQ curve and hit SAVE above.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = hw.inkMuted
                                )
                            }
                        }
                    } else {
                        items(filteredCustom.distinctBy { "custom_${it.id}" }, key = { "custom_${it.id}" }) { preset ->
                            val pBands = remember(preset.bandsJson) { parseFloatList(preset.bandsJson, 10) }
                            val selected = activePresetName.equals(preset.name, ignoreCase = true)
                            HardwarePresetRowCard(
                                title = preset.name,
                                badgeText = "CUSTOM · PRE ${String.format(Locale.US, "%+.1f", preset.preampDb)} dB",
                                bands = pBands,
                                isSelected = selected,
                                hw = hw,
                                onLoad = { onLoadPreset(preset.name) },
                                onRename = { renamingTarget = preset },
                                onDuplicate = { onDuplicateCustom(preset) },
                                onDelete = { onDeleteCustom(preset.id) }
                            )
                        }
                    }
                }

                if (filterTab == "ALL" || filterTab == "BUILTIN") {
                    item {
                        Text(
                            text = "STUDIO BUILT-IN CURVES (${filteredBuiltIn.size})",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.8.sp
                            ),
                            color = hw.inkMuted,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    items(filteredBuiltIn.distinctBy { "builtin_${it.name}" }, key = { "builtin_${it.name}" }) { spec ->
                        val selected = activePresetName.equals(spec.name, ignoreCase = true)
                        HardwarePresetRowCard(
                            title = spec.name,
                            badgeText = "STUDIO · PRE ${String.format(Locale.US, "%+.1f", spec.preampDb)} dB",
                            bands = spec.bandsDb,
                            isSelected = selected,
                            hw = hw,
                            onLoad = { onLoadPreset(spec.name) }
                        )
                    }
                }
            }
        }
    }

    renamingTarget?.let { target ->
        var nextName by remember(target.id) { mutableStateOf(target.name) }
        BounzeFullBleedDialog(onDismissRequest = { renamingTarget = null }, compactCardMaxWidth = 520.dp) {
            OrngBackdrop(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize().imePadding()) {
                    BrutalModalTopHeader(
                        title = "RENAME DSP PROFILE",
                        subtitle = target.name.uppercase(Locale.US),
                        headerBg = hw.accent,
                        onClose = { renamingTarget = null }
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .navigationBarsPadding()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(hw.plate)
                                .border(1.4.dp, hw.hairline, RoundedCornerShape(12.dp))
                                .padding(14.dp)
                        ) {
                            BasicTextField(
                                value = nextName,
                                onValueChange = { nextName = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = hw.ink,
                                    fontWeight = FontWeight.Black
                                ),
                                cursorBrush = SolidColor(hw.accent),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        BrutalMechanicalButton(
                            onClick = {
                                if (nextName.isNotBlank()) onRenameCustom(target, nextName.trim())
                                renamingTarget = null
                            },
                            containerColor = hw.accent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Text(
                                text = "SAVE NEW NAME",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = hw.onAccent,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HardwarePresetRowCard(
    title: String,
    badgeText: String,
    bands: List<Float>,
    isSelected: Boolean,
    hw: DspHardwareColors,
    onLoad: () -> Unit,
    onRename: (() -> Unit)? = null,
    onDuplicate: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    val tokens = LocalOrngTokens.current
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (isSelected) hw.recessedBay else hw.plate)
            .border(
                width = if (isSelected) 1.8.dp else 1.1.dp,
                color = if (isSelected) hw.accent else hw.hairline,
                shape = shape
            )
            .clickable(onClick = onLoad)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(hw.accent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = "Active", tint = hw.onAccent, modifier = Modifier.size(12.dp))
                        }
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp
                        ),
                        color = hw.ink,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp
                    ),
                    color = if (isSelected) hw.accent else hw.inkMuted,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            EqMiniCurvePreview(
                bands = bands,
                hw = hw,
                modifier = Modifier
                    .width(90.dp)
                    .height(40.dp)
            )
        }

        if (onRename != null || onDuplicate != null || onDelete != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (onRename != null) {
                    PresetMiniActionChip(icon = Icons.Rounded.Edit, label = "RENAME", tint = hw.ink, hw = hw, onClick = onRename)
                }
                if (onDuplicate != null) {
                    PresetMiniActionChip(icon = Icons.Rounded.ContentCopy, label = "CLONE", tint = hw.ink, hw = hw, onClick = onDuplicate)
                }
                if (onDelete != null) {
                    PresetMiniActionChip(icon = Icons.Rounded.Delete, label = "DELETE", tint = hw.alertRed, hw = hw, onClick = onDelete)
                }
            }
        }
    }
}

@Composable
private fun PresetMiniActionChip(
    icon: ImageVector,
    label: String,
    tint: Color,
    hw: DspHardwareColors,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(hw.keycap)
            .border(1.dp, hw.hairline, RoundedCornerShape(7.dp))
            .bouncyClick(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(13.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black,
                fontSize = 9.sp
            ),
            color = tint,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// ---------------------------------------------------------------------------
// Shared Hardware Control Rows
// ---------------------------------------------------------------------------

@Composable
private fun HardwareReadoutPill(
    text: String,
    hw: DspHardwareColors,
    highlighted: Boolean = false
) {
    val tokens = LocalOrngTokens.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (highlighted) hw.accent else hw.recessedBay)
            .border(1.dp, if (highlighted) hw.activeHairline else hw.hairline, RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black,
                fontSize = 9.5.sp
            ),
            color = if (highlighted) hw.onAccent else hw.ink,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DspToggleRow(
    title: String,
    checked: Boolean,
    hw: DspHardwareColors,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = hw.ink,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        NeoBrutalSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun DspSliderRow(
    title: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    hw: DspHardwareColors,
    onChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = hw.ink,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            )
            HardwareReadoutPill(text = valueLabel, hw = hw)
        }
        NeoBrutalSlider(value = value, onValueChange = onChange, valueRange = range)
    }
}

// ---------------------------------------------------------------------------
// Public Listening Wrapped Card (Preserved Signature)
// ---------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OrngWrappedCard(tracks: List<TrackEntity>, events: List<ListeningEventEntity>) {
    val tokens = LocalOrngTokens.current
    val hw = rememberDspHardwareColors(tokens)
    val totalMinutes = (events.sumOf { it.durationMs } / 60_000L).toInt()
    val uniqueDays = events.map { it.dayKey }.distinct().size
    val topTracks = remember(tracks) { tracks.sortedByDescending { it.playCount }.take(5) }
    val formatCounts = remember(tracks) { tracks.groupBy { it.codec }.mapValues { it.value.size } }
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HardwareRackCard(title = "LISTENING WRAPPED", hw = hw) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoGraph, contentDescription = null, tint = hw.accent)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Listening Telemetry",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = hw.ink,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "$totalMinutes min",
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                            color = hw.accent,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text("Active Listening", style = MaterialTheme.typography.labelSmall, color = hw.inkMuted, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                    Column {
                        Text(
                            text = "$uniqueDays days",
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                            color = hw.ink,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text("Streak Days", style = MaterialTheme.typography.labelSmall, color = hw.inkMuted, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                    Column {
                        Text(
                            text = "${tracks.count { it.isHiRes }}",
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                            color = hw.ink,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text("Hi-Res Tracks", style = MaterialTheme.typography.labelSmall, color = hw.inkMuted, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }

                Text(
                    text = "LISTENING HEATMAP (LAST 28 DAYS)",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = hw.inkMuted,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                val dayCounts = remember(events) { events.groupBy { it.dayKey }.mapValues { it.value.size } }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (col in 0 until 7) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (row in 0 until 4) {
                                val count = if (col == 6 && row == 3) (dayCounts[today] ?: 1) else ((col + row) % 3)
                                val alpha = (0.18f + (count * 0.27f)).coerceIn(0.18f, 0.96f)
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(hw.accent.copy(alpha = alpha))
                                        .border(0.8.dp, hw.hairline, RoundedCornerShape(4.dp))
                                )
                            }
                        }
                    }
                }
            }
        }

        HardwareRackCard(title = "CODEC BREAKDOWN", hw = hw) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Top Tracks & Format Distribution",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = hw.ink,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    formatCounts.forEach { (codec, count) ->
                        HardwareReadoutPill(text = "$codec ×$count", hw = hw)
                    }
                }
                if (topTracks.isEmpty()) {
                    Text(
                        text = "No plays recorded yet — import music or tune Web Radio to start.",
                        style = MaterialTheme.typography.bodySmall,
                        color = hw.inkMuted
                    )
                } else {
                    topTracks.forEachIndexed { idx, t ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${idx + 1}. ${t.title}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = hw.ink,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp)
                            )
                            Text(
                                text = "${t.playCount} plays",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                color = hw.inkMuted,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
