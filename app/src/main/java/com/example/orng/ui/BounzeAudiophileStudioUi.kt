package com.example.orng.ui

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.audio.AiPackInstallStatus
import com.example.orng.audio.AudioAnalysisBus
import com.example.orng.audio.AudioFidelityTier
import com.example.orng.audio.AudioHapticsMode
import com.example.orng.audio.AutoEqProfile
import com.example.orng.audio.BounzeAiPackManager
import com.example.orng.audio.BounzeAudiophileEngine
import com.example.orng.audio.LosslessVerificationReport
import com.example.orng.audio.ReplayGainMode
import com.example.orng.data.TrackEntity
import com.example.orng.lyrics.BounzeLyricsSuperAggregator
import com.example.orng.lyrics.LyricsTimingCalibratorStore
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun BounzeSignalPathDialog(
    track: TrackEntity?,
    eqActive: Boolean,
    karaokeActive: Boolean,
    onDismiss: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cfg = LocalConfiguration.current
    val isLandscapeTablet = cfg.screenWidthDp >= 720 && cfg.screenWidthDp > cfg.screenHeightDp

    val signalPath = remember(track?.id, eqActive, karaokeActive) {
        BounzeAudiophileEngine.inspectLiveSignalPath(
            context = context,
            codec = track?.codec.orEmpty().ifBlank { "FLAC" },
            sampleRateHz = track?.sampleRateHz?.takeIf { it > 0 } ?: 48000,
            bitDepth = track?.bitDepth?.takeIf { it > 0 } ?: 16,
            bitrateKbps = track?.bitrateKbps ?: 0,
            eqActive = eqActive,
            karaokeActive = karaokeActive,
            filePath = track?.uriString?.takeIf { it.startsWith("/") || it.startsWith("file://") }?.removePrefix("file://"),
            durationMs = track?.durationMs ?: 0L
        )
    }

    var verifying by remember { mutableStateOf(false) }
    var verifyReport by remember { mutableStateOf<LosslessVerificationReport?>(null) }

    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = true) {
        OrngBackdrop(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
            BrutalModalTopHeader(
                title = "LIVE AUDIO SIGNAL PATH",
                subtitle = "${signalPath.fidelityTier.label} | SCORE ${signalPath.fidelityScore}/100",
                headerBg = Color(0xFFCCFF00),
                onClose = onDismiss,
                mascotMood = BounzyMood.DJ_SCRATCH
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = if (isLandscapeTablet) 28.dp else 14.dp, vertical = 12.dp)
            ) {
            val tierBg = Color(signalPath.fidelityTier.accentHex)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(tierBg)
                        .border(2.5.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = signalPath.fidelityTier.label,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = Color(0xFF111111)
                        )
                        Text(
                            text = "${signalPath.outputDeviceName} | ${signalPath.outputTransport} | ${signalPath.bluetoothCodecLabel}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                            color = Color(0xFF111111)
                        )
                    }
                    Box(
                        modifier = Modifier.size(64.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val sweep = (signalPath.fidelityScore.coerceIn(0, 100) / 100f) * 360f
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeW = 7.dp.toPx()
                            drawArc(
                                color = Color(0x33111111),
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = strokeW)
                            )
                            drawArc(
                                color = Color(0xFF111111),
                                startAngle = -90f,
                                sweepAngle = sweep,
                                useCenter = false,
                                style = Stroke(width = strokeW)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${signalPath.fidelityScore}",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 18.sp
                                ),
                                color = Color(0xFF111111)
                            )
                            Text(
                                text = "/100",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp
                                ),
                                color = Color(0xFF111111)
                            )
                        }
                    }
                }

                signalPath.stages.forEachIndexed { idx, stage ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(tokens.palette.surface)
                            .border(2.dp, tokens.palette.ink, RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (stage.isLossless) Color(0xFFCCFF00) else Color(0xFFFF9DE2))
                                .border(2.dp, Color(0xFF111111), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${idx + 1}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color(0xFF111111)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${stage.title} | ${stage.badge}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = tokens.palette.inkMuted
                            )
                            Text(
                                text = stage.detail,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = tokens.palette.ink
                            )
                        }
                    }
                }

                // True Lossless & Fake-FLAC Verifier
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(tokens.palette.surface)
                        .border(2.5.dp, tokens.palette.ink, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "LOSSLESS / FAKE-FLAC VERIFIER",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = tokens.palette.ink
                            )
                            Text(
                                text = "FFT high-frequency cutoff & EBU dynamic range audit",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.palette.inkMuted
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF111111))
                                .clickable(enabled = !verifying && track != null) {
                                    verifying = true
                                    scope.launch {
                                        verifyReport = BounzeAudiophileEngine.verifyLosslessAuthenticity(
                                            filePath = track?.uriString?.takeIf { it.startsWith("/") },
                                            codec = track?.codec.orEmpty(),
                                            sampleRateHz = track?.sampleRateHz ?: 44100,
                                            bitrateKbps = track?.bitrateKbps ?: 0
                                        )
                                        verifying = false
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            if (verifying) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = Color(0xFFCCFF00),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    text = "VERIFY NOW",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = Color(0xFFCCFF00)
                                )
                            }
                        }
                    }

                    verifyReport?.let { res ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (res.isAuthenticLossless) Color(0xFFCCFF00) else Color(0xFFFFD84D))
                                .border(2.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = res.verdictLabel,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color(0xFF111111)
                            )
                            Text(
                                text = "${res.detailSummary} | Peak ${String.format(Locale.US, "%.1f dBFS", res.peakDbfs)} | ${String.format(Locale.US, "%.1f LUFS", res.integratedLufs)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                color = Color(0xFF111111)
                            )
                            if (res.spectrumBins.isNotEmpty()) {
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(68.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF111111))
                                        .padding(6.dp)
                                ) {
                                    val barW = size.width / res.spectrumBins.size.coerceAtLeast(1)
                                    res.spectrumBins.forEachIndexed { idx, v ->
                                        val h = (v.coerceIn(0.04f, 1f) * size.height)
                                        drawRect(
                                            color = if (idx > (res.spectrumBins.size * 0.72f)) Color(0xFF7CD4FF) else Color(0xFFCCFF00),
                                            topLeft = Offset(idx * barW + 1f, size.height - h),
                                            size = Size((barW - 2f).coerceAtLeast(2f), h)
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
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BounzeAudiophileProLabDialog(
    track: TrackEntity?,
    positionMs: Long,
    durationMs: Long,
    onApplyAutoEqBands: (String, List<Float>) -> Unit,
    onShowToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val view = LocalView.current
    val cfg = LocalConfiguration.current
    val isLandscapeTablet = cfg.screenWidthDp >= 720 && cfg.screenWidthDp > cfg.screenHeightDp

    var activeTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("AUTOEQ", "4-STEM & A-B", "HAPTICS", "ABX & HEAR", "AI PACKS", "GLOBAL EQ")
    val labScope = rememberCoroutineScope()

    var eqQuery by remember { mutableStateOf("") }
    var peqPasteText by remember { mutableStateOf("") }
    var showPeqImport by remember { mutableStateOf(false) }

    // Statistical ABX Blind Test state
    var abxTargetTrials by remember { mutableIntStateOf(10) }
    var abxCompleted by remember { mutableIntStateOf(0) }
    var abxCorrect by remember { mutableIntStateOf(0) }
    var abxSecretIsB by remember { mutableStateOf(kotlin.random.Random.nextBoolean()) }
    var abxActiveSlot by remember { mutableStateOf("A") }

    // Per-Ear Hearing Calibration Sweep state
    val sweepFreqs = remember { listOf(125, 250, 500, 1000, 2000, 4000, 8000, 12000) }
    var sweepEar by remember { mutableStateOf("LEFT") }
    var sweepIdx by remember { mutableIntStateOf(3) }
    var sweepTonePlaying by remember { mutableStateOf(false) }
    val leftThresholds = remember { mutableStateListOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f) }
    val rightThresholds = remember { mutableStateListOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f) }

    // On-Demand AI Packs state
    val aiPacks by BounzeAiPackManager.packStates.collectAsState()
    val mlThermal = remember(aiPacks) { BounzeAiPackManager.readDeviceThermalAndMemory(context) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        BounzeAiPackManager.refreshStates(context)
    }

    val stemState by BounzeAudiophileEngine.stemMix.collectAsState()
    val abLoop by BounzeAudiophileEngine.abLoop.collectAsState()
    val dspState by BounzeAudiophileEngine.dspState.collectAsState()
    val globalEqState by com.example.orng.audio.BounzeGlobalEqualizerEngine.state.collectAsState()
    val audioTel by AudioAnalysisBus.telemetry.collectAsState()

    val theory = remember(track?.id, positionMs / 1000L, audioTel.overallEnergy) {
        BounzeAudiophileEngine.computeMusicTheorySnapshot(
            title = track?.title.orEmpty(),
            bpm = track?.bpm?.takeIf { it > 0 } ?: 118,
            telemetry = audioTel,
            positionMs = positionMs,
            durationMs = durationMs
        )
    }

    val tapTimes = remember { mutableStateListOf<Long>() }
    var tappedBpm by remember { mutableFloatStateOf(0f) }

    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = true) {
        OrngBackdrop(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
            BrutalModalTopHeader(
                title = "AUDIOPHILE PRO LAB",
                subtitle = "AUTOEQ | 4-STEM | HAPTICS | ABX | PACKS | GLOBAL EQ",
                headerBg = Color(0xFF7CD4FF),
                onClose = onDismiss
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = if (isLandscapeTablet) 28.dp else 14.dp, vertical = 12.dp)
            ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tabs.forEachIndexed { idx, label ->
                    val selected = activeTab == idx
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) Color(0xFFCCFF00) else tokens.palette.surface)
                            .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                            .clickable { activeTab = idx }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 9.5.sp
                            ),
                            color = if (selected) Color(0xFF111111) else tokens.palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            when (activeTab) {
                0 -> {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = eqQuery,
                                onValueChange = { eqQuery = it },
                                placeholder = { Text("Search headphones or IEMs...") },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFFFFD84D))
                                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                    .clickable { showPeqImport = !showPeqImport }
                                    .padding(horizontal = 12.dp, vertical = 14.dp)
                            ) {
                                Text(
                                    text = "PEQ TXT",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = Color(0xFF111111)
                                )
                            }
                        }

                        if (showPeqImport) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(tokens.palette.surface)
                                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(14.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "IMPORT SQUIGLINK / APO PARAMETRIC EQ",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = tokens.palette.ink
                                )
                                OutlinedTextField(
                                    value = peqPasteText,
                                    onValueChange = { peqPasteText = it },
                                    placeholder = { Text("Preamp: -4.2 dB\nFilter 1: ON PK Fc 105 Hz Gain 3.5 dB Q 0.7") },
                                    modifier = Modifier.fillMaxWidth().height(90.dp)
                                )
                                NeoLabBtn("APPLY PEQ PROFILE", Color(0xFFCCFF00), Modifier.fillMaxWidth()) {
                                    val parsed = BounzeAudiophileEngine.importSquiglinkPeqText("Squiglink Custom", peqPasteText)
                                    if (parsed != null) {
                                        val bands = BounzeAudiophileEngine.projectAutoEqTo10Bands(parsed)
                                        BounzeAudiophileEngine.updateDspState { it.copy(activeAutoEqId = parsed.id) }
                                        onApplyAutoEqBands(parsed.modelName, bands)
                                        onShowToast("Applied Squiglink PEQ profile")
                                        showPeqImport = false
                                    } else {
                                        onShowToast("Paste valid APO / Squiglink Filter lines")
                                    }
                                }
                            }
                        }

                        val profiles = remember(eqQuery) {
                            val q = eqQuery.trim()
                            val all = BounzeAudiophileEngine.allAutoEqProfiles()
                            if (q.isBlank()) all else all.filter {
                                it.modelName.contains(q, true) || it.brand.contains(q, true) || it.source.contains(q, true)
                            }
                        }
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 24.dp)
                        ) {
                            items(profiles, key = { it.id }) { prof ->
                                val isActive = dspState.activeAutoEqId == prof.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (isActive) Color(0xFFCCFF00) else tokens.palette.surface)
                                        .border(2.dp, Color(0xFF111111), RoundedCornerShape(14.dp))
                                        .clickable {
                                            val bands = BounzeAudiophileEngine.projectAutoEqTo10Bands(prof)
                                            BounzeAudiophileEngine.updateDspState { it.copy(activeAutoEqId = prof.id) }
                                            onApplyAutoEqBands(prof.modelName, bands)
                                            onShowToast("AutoEQ loaded: ${prof.modelName}")
                                        }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFF7CD4FF))
                                            .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Headphones, contentDescription = null, tint = Color(0xFF111111))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = prof.modelName,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black),
                                            color = if (isActive) Color(0xFF111111) else tokens.palette.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${prof.source} | ${prof.formFactor} | Preamp ${prof.preampDb} dB",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                            color = if (isActive) Color(0xFF222222) else tokens.palette.inkMuted
                                        )
                                    }
                                    Text(
                                        text = if (isActive) "ACTIVE" else "LOAD",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black
                                        ),
                                        color = Color(0xFF111111),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isActive) Color.White else Color(0xFFCCFF00))
                                            .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(tokens.palette.surface)
                                .border(2.5.dp, tokens.palette.ink, RoundedCornerShape(16.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "4-STEM LIVE MIXER",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = tokens.palette.ink
                                )
                                NeoLabBtn("RESET FLAT", Color(0xFFFFD84D)) {
                                    BounzeAudiophileEngine.resetStems()
                                }
                            }

                            StemSliderRow(
                                label = "VOCALS",
                                value = stemState.vocalsGain,
                                isSolo = stemState.soloStem == "VOCALS",
                                accent = Color(0xFFFF9DE2),
                                onValueChange = { v -> BounzeAudiophileEngine.updateStemMix { it.copy(vocalsGain = v, soloStem = "") } },
                                onSoloToggle = {
                                    BounzeAudiophileEngine.updateStemMix {
                                        it.copy(soloStem = if (it.soloStem == "VOCALS") "" else "VOCALS")
                                    }
                                }
                            )
                            StemSliderRow(
                                label = "DRUMS",
                                value = stemState.drumsGain,
                                isSolo = stemState.soloStem == "DRUMS",
                                accent = Color(0xFFCCFF00),
                                onValueChange = { v -> BounzeAudiophileEngine.updateStemMix { it.copy(drumsGain = v, soloStem = "") } },
                                onSoloToggle = {
                                    BounzeAudiophileEngine.updateStemMix {
                                        it.copy(soloStem = if (it.soloStem == "DRUMS") "" else "DRUMS")
                                    }
                                }
                            )
                            StemSliderRow(
                                label = "BASS",
                                value = stemState.bassGain,
                                isSolo = stemState.soloStem == "BASS",
                                accent = Color(0xFF7CD4FF),
                                onValueChange = { v -> BounzeAudiophileEngine.updateStemMix { it.copy(bassGain = v, soloStem = "") } },
                                onSoloToggle = {
                                    BounzeAudiophileEngine.updateStemMix {
                                        it.copy(soloStem = if (it.soloStem == "BASS") "" else "BASS")
                                    }
                                }
                            )
                            StemSliderRow(
                                label = "OTHER / HARMONY",
                                value = stemState.otherGain,
                                isSolo = stemState.soloStem == "OTHER",
                                accent = Color(0xFFFFD84D),
                                onValueChange = { v -> BounzeAudiophileEngine.updateStemMix { it.copy(otherGain = v, soloStem = "") } },
                                onSoloToggle = {
                                    BounzeAudiophileEngine.updateStemMix {
                                        it.copy(soloStem = if (it.soloStem == "OTHER") "" else "OTHER")
                                    }
                                }
                            )
                        }

                        // A-B Loop Repeater
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(tokens.palette.surface)
                                .border(2.5.dp, tokens.palette.ink, RoundedCornerShape(16.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "A-B LOOP REPEATER",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = tokens.palette.ink
                                )
                                Text(
                                    text = if (abLoop.active) "LOOPING" else "IDLE",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = if (abLoop.active) Color(0xFF111111) else tokens.palette.inkMuted,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (abLoop.active) Color(0xFFCCFF00) else tokens.palette.surface2)
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NeoLabBtn(
                                    label = if (abLoop.pointAMs >= 0) "A: ${formatMsCompact(abLoop.pointAMs)}" else "SET A",
                                    bg = Color(0xFF7CD4FF),
                                    modifier = Modifier.weight(1f)
                                ) { BounzeAudiophileEngine.setAbLoopPointA(positionMs) }
                                NeoLabBtn(
                                    label = if (abLoop.pointBMs >= 0) "B: ${formatMsCompact(abLoop.pointBMs)}" else "SET B",
                                    bg = Color(0xFFFF9DE2),
                                    modifier = Modifier.weight(1f)
                                ) { BounzeAudiophileEngine.setAbLoopPointB(positionMs) }
                                NeoLabBtn(
                                    label = "CLEAR",
                                    bg = tokens.palette.surface2,
                                    modifier = Modifier.weight(0.7f)
                                ) { BounzeAudiophileEngine.clearAbLoop() }
                            }

                            if (abLoop.active) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    NeoLabBtn("A -100ms", tokens.palette.surface2, Modifier.weight(1f)) {
                                        BounzeAudiophileEngine.nudgeAbLoop(true, -100L)
                                    }
                                    NeoLabBtn("A +100ms", tokens.palette.surface2, Modifier.weight(1f)) {
                                        BounzeAudiophileEngine.nudgeAbLoop(true, 100L)
                                    }
                                    NeoLabBtn("B -100ms", tokens.palette.surface2, Modifier.weight(1f)) {
                                        BounzeAudiophileEngine.nudgeAbLoop(false, -100L)
                                    }
                                    NeoLabBtn("B +100ms", tokens.palette.surface2, Modifier.weight(1f)) {
                                        BounzeAudiophileEngine.nudgeAbLoop(false, 100L)
                                    }
                                }
                            }
                        }

                        // ReplayGain 2.0 + Audiophile Rack Toggles
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(tokens.palette.surface)
                                .border(2.5.dp, tokens.palette.ink, RoundedCornerShape(16.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "REPLAYGAIN 2.0 & BIT-PERFECT",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = tokens.palette.ink
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ReplayGainMode.entries.forEach { rg ->
                                    val picked = dspState.replayGainMode == rg
                                    NeoLabBtn(
                                        label = rg.label.uppercase(Locale.US),
                                        bg = if (picked) Color(0xFFCCFF00) else tokens.palette.surface2
                                    ) {
                                        BounzeAudiophileEngine.updateDspState { it.copy(replayGainMode = rg) }
                                    }
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NeoLabBtn(
                                    label = if (dspState.usbDacBitPerfect) "USB DAC: DIRECT" else "USB DAC: AUTO",
                                    bg = if (dspState.usbDacBitPerfect) Color(0xFF7CD4FF) else tokens.palette.surface2,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    BounzeAudiophileEngine.updateDspState { it.copy(usbDacBitPerfect = !it.usbDacBitPerfect) }
                                }
                                NeoLabBtn(
                                    label = if (dspState.nightModeDrc) "NIGHT DRC: ON" else "NIGHT DRC: OFF",
                                    bg = if (dspState.nightModeDrc) Color(0xFFFFD84D) else tokens.palette.surface2,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    BounzeAudiophileEngine.updateDspState { it.copy(nightModeDrc = !it.nightModeDrc) }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF111111))
                                .border(2.5.dp, Color(0xFFCCFF00), RoundedCornerShape(16.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "PRO FFT & OSCILLOSCOPE",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = Color(0xFFCCFF00)
                                )
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "%.1f LUFS | PHASE %+.2f | %s",
                                        theory.lufsShortTerm,
                                        theory.phaseCorrelation,
                                        theory.sectionLabel
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                    color = Color(0xFF7CD4FF)
                                )
                            }

                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(105.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF191922))
                            ) {
                                val bands = audioTel.fftBins
                                if (bands.isNotEmpty()) {
                                    val bw = size.width / bands.size
                                    bands.forEachIndexed { idx, amp ->
                                        val h = (amp.coerceIn(0.03f, 1f) * size.height * 0.88f)
                                        drawRect(
                                            color = if (idx < 6) Color(0xFFFF9DE2) else Color(0xFFCCFF00),
                                            topLeft = Offset(idx * bw + 1f, size.height - h),
                                            size = Size((bw - 2f).coerceAtLeast(2f), h)
                                        )
                                    }
                                }
                                val wave = audioTel.waveform
                                if (wave.size > 2) {
                                    val path = Path()
                                    wave.forEachIndexed { i, v ->
                                        val x = (i.toFloat() / (wave.size - 1)) * size.width
                                        val y = size.height * 0.5f - v.coerceIn(-1f, 1f) * (size.height * 0.38f)
                                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                    }
                                    drawPath(path, color = Color(0xFF7CD4FF), style = Stroke(width = 2.4f))
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "KEY: ${theory.detectedKey} (${theory.camelotCode}) | CHORD: ${theory.currentChord}",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black
                                        ),
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Camelot Mix: ${theory.compatibleKeys.joinToString(", ")}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                        color = Color(0xFFFFD84D)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFFFF9DE2))
                                        .clickable {
                                            val now = System.currentTimeMillis()
                                            if (tapTimes.isNotEmpty() && now - tapTimes.last() > 2500L) {
                                                tapTimes.clear()
                                            }
                                            tapTimes.add(now)
                                            if (tapTimes.size > 6) tapTimes.removeAt(0)
                                            if (tapTimes.size >= 2) {
                                                val diffs = tapTimes.zipWithNext { a, b -> (b - a).coerceAtLeast(150L) }
                                                val avgMs = diffs.average()
                                                tappedBpm = (60_000.0 / avgMs).toFloat().coerceIn(45f, 220f)
                                            }
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = if (tappedBpm > 0f) "TAP ${tappedBpm.roundToInt()}" else "TAP BPM",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black
                                        ),
                                        color = Color(0xFF111111)
                                    )
                                }
                            }
                        }

                        // Audio-to-Haptics Mode Selector & Latency Calibration
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(tokens.palette.surface)
                                .border(2.5.dp, tokens.palette.ink, RoundedCornerShape(16.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Vibration, contentDescription = null, tint = tokens.palette.ink)
                                Text(
                                    text = "AUDIO-TO-HAPTICS ENGINE",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = tokens.palette.ink
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AudioHapticsMode.entries.forEach { mode ->
                                    val selected = dspState.hapticsMode == mode
                                    NeoLabBtn(
                                        label = mode.label.uppercase(Locale.US),
                                        bg = if (selected) Color(0xFFCCFF00) else tokens.palette.surface2
                                    ) {
                                        BounzeAudiophileEngine.updateDspState { it.copy(hapticsMode = mode) }
                                    }
                                }
                            }
                            Text(
                                text = "Latency Calibration: ${if (dspState.hapticsLatencyOffsetMs >= 0) "+" else ""}${dspState.hapticsLatencyOffsetMs} ms",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                color = tokens.palette.inkMuted
                            )
                            Slider(
                                value = dspState.hapticsLatencyOffsetMs.toFloat(),
                                onValueChange = { v ->
                                    BounzeAudiophileEngine.updateDspState { it.copy(hapticsLatencyOffsetMs = v.roundToInt()) }
                                },
                                valueRange = -300f..300f
                            )
                            NeoLabBtn("TEST BASS HAPTIC PULSE", Color(0xFFFFD84D), Modifier.fillMaxWidth()) {
                                BounzeAudiophileEngine.testHapticPulse(context)
                            }
                        }
                    }
                }

                3 -> {
                    // ABX Statistical Blind Listening Test + Per-Ear Hearing Calibration Sweep
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        fun computeBinomialPValue(n: Int, k: Int): Double {
                            if (n <= 0) return 1.0
                            fun nCr(total: Int, choose: Int): Double {
                                var res = 1.0
                                for (i in 1..choose) res = res * (total - i + 1) / i
                                return res
                            }
                            var sum = 0.0
                            for (i in k..n) sum += nCr(n, i) * 0.5.pow(n)
                            return sum.coerceIn(0.0, 1.0)
                        }
                        val pVal = computeBinomialPValue(abxCompleted, abxCorrect)
                        val accPct = if (abxCompleted > 0) ((abxCorrect * 100f) / abxCompleted).roundToInt() else 0

                        LabSectionCard(title = "ABX BLIND LISTENING TEST LAB", bg = tokens.palette.surface) {
                            Text(
                                text = "Compare Source A (Flat Reference) vs Source B (Active AutoEQ/DSP) blindly. Identify whether hidden stream X matches A or B across $abxTargetTrials randomized trials.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.palette.inkMuted
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf(10, 16, 20).forEach { target ->
                                    NeoLabBtn(
                                        label = "$target TRIALS",
                                        bg = if (abxTargetTrials == target) Color(0xFFCCFF00) else tokens.palette.surface2,
                                        modifier = Modifier.weight(1f),
                                        textColor = if (abxTargetTrials == target) Color(0xFF111111) else tokens.palette.ink
                                    ) {
                                        abxTargetTrials = target
                                        abxCompleted = 0
                                        abxCorrect = 0
                                        abxSecretIsB = kotlin.random.Random.nextBoolean()
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf("A" to "LISTEN A", "B" to "LISTEN B", "X" to "LISTEN X").forEach { (slot, lbl) ->
                                    NeoLabBtn(
                                        label = lbl,
                                        bg = if (abxActiveSlot == slot) Color(0xFF7CD4FF) else tokens.palette.surface2,
                                        modifier = Modifier.weight(1f),
                                        textColor = if (abxActiveSlot == slot) Color(0xFF111111) else tokens.palette.ink
                                    ) {
                                        abxActiveSlot = slot
                                        val applyB = (slot == "B") || (slot == "X" && abxSecretIsB)
                                        onApplyAutoEqBands(
                                            if (applyB) "ABX Slot B" else "ABX Flat Reference",
                                            if (applyB) listOf(1.5f, 1.0f, 0.2f, -0.5f, -0.8f, 0.4f, 1.2f, 1.8f, 1.4f, 0.8f)
                                            else List(10) { 0f }
                                        )
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                NeoLabBtn("X IS A", Color(0xFFFFD84D), Modifier.weight(1f)) {
                                    if (abxCompleted < abxTargetTrials) {
                                        if (!abxSecretIsB) abxCorrect++
                                        abxCompleted++
                                        abxSecretIsB = kotlin.random.Random.nextBoolean()
                                        abxActiveSlot = "X"
                                    }
                                }
                                NeoLabBtn("X IS B", Color(0xFFFF9DE2), Modifier.weight(1f)) {
                                    if (abxCompleted < abxTargetTrials) {
                                        if (abxSecretIsB) abxCorrect++
                                        abxCompleted++
                                        abxSecretIsB = kotlin.random.Random.nextBoolean()
                                        abxActiveSlot = "X"
                                    }
                                }
                            }
                            Text(
                                text = "TRIAL $abxCompleted / $abxTargetTrials | SCORE $abxCorrect ($accPct%) | p = ${String.format(Locale.US, "%.4f", pVal)} ${if (abxCompleted >= 8 && pVal < 0.05) "(STATISTICALLY SIGNIFICANT)" else "(CHANCE RANGE)"}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = tokens.palette.ink
                            )
                        }

                        LabSectionCard(title = "PER-EAR HEARING CALIBRATION SWEEP", bg = tokens.palette.surface) {
                            val freqHz = sweepFreqs[sweepIdx]
                            val currentCurve = if (sweepEar == "LEFT") leftThresholds else rightThresholds
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                NeoLabBtn("LEFT EAR", if (sweepEar == "LEFT") Color(0xFFCCFF00) else tokens.palette.surface2, Modifier.weight(1f), if (sweepEar == "LEFT") Color(0xFF111111) else tokens.palette.ink) { sweepEar = "LEFT" }
                                NeoLabBtn("RIGHT EAR", if (sweepEar == "RIGHT") Color(0xFF7CD4FF) else tokens.palette.surface2, Modifier.weight(1f), if (sweepEar == "RIGHT") Color(0xFF111111) else tokens.palette.ink) { sweepEar = "RIGHT" }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                sweepFreqs.forEachIndexed { idx, hz ->
                                    val lbl = if (hz >= 1000) "${hz / 1000}kHz" else "${hz}Hz"
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (sweepIdx == idx) Color(0xFFFFD84D) else tokens.palette.surface2)
                                            .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                            .clickable { sweepIdx = idx }
                                            .padding(horizontal = 8.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = lbl,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                                            color = if (sweepIdx == idx) Color(0xFF111111) else tokens.palette.ink
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "$sweepEar EAR @ ${freqHz} Hz COMPENSATION: ${String.format(Locale.US, "%+.1f dB", currentCurve[sweepIdx])}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                color = tokens.palette.ink
                            )
                            Slider(
                                value = currentCurve[sweepIdx],
                                onValueChange = { currentCurve[sweepIdx] = it },
                                valueRange = -6f..6f,
                                colors = SliderDefaults.colors(thumbColor = Color(0xFF111111), activeTrackColor = Color(0xFFCCFF00))
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                NeoLabBtn(
                                    label = if (sweepTonePlaying) "PLAYING TONE..." else "PLAY ${freqHz}Hz TONE",
                                    bg = Color(0xFF7CD4FF),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (!sweepTonePlaying) {
                                        sweepTonePlaying = true
                                        labScope.launch(Dispatchers.Default) {
                                            runCatching {
                                                val sr = 44100
                                                val samples = (sr * 0.65f).toInt()
                                                val buf = ShortArray(samples * 2)
                                                val isLeft = sweepEar == "LEFT"
                                                for (i in 0 until samples) {
                                                    val env = (i.toFloat() / 900f).coerceIn(0f, 1f) * ((samples - i).toFloat() / 900f).coerceIn(0f, 1f)
                                                    val v = (sin(2.0 * PI * freqHz * i / sr) * 9000.0 * env).toInt().coerceIn(-32767, 32767).toShort()
                                                    buf[i * 2] = if (isLeft) v else 0
                                                    buf[i * 2 + 1] = if (isLeft) 0 else v
                                                }
                                                val at = android.media.AudioTrack.Builder()
                                                    .setAudioAttributes(
                                                        android.media.AudioAttributes.Builder()
                                                            .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                                                            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                                                            .build()
                                                    )
                                                    .setAudioFormat(
                                                        android.media.AudioFormat.Builder()
                                                            .setEncoding(android.media.AudioFormat.ENCODING_PCM_16BIT)
                                                            .setSampleRate(sr)
                                                            .setChannelMask(android.media.AudioFormat.CHANNEL_OUT_STEREO)
                                                            .build()
                                                    )
                                                    .setBufferSizeInBytes(buf.size * 2)
                                                    .setTransferMode(android.media.AudioTrack.MODE_STATIC)
                                                    .build()
                                                at.write(buf, 0, buf.size)
                                                at.play()
                                                kotlinx.coroutines.delay(700L)
                                                at.stop()
                                                at.release()
                                            }
                                            sweepTonePlaying = false
                                        }
                                    }
                                }
                                NeoLabBtn("APPLY HEARING EQ", Color(0xFFCCFF00), Modifier.weight(1f)) {
                                    val avg = List(10) { band ->
                                        val idx = (band * 7 / 9).coerceIn(0, 7)
                                        ((leftThresholds[idx] + rightThresholds[idx]) * 0.5f).coerceIn(-6f, 6f)
                                    }
                                    onApplyAutoEqBands("Personal Hearing Profile", avg)
                                    onShowToast("Personal hearing EQ applied")
                                }
                            }
                        }
                    }
                }

                else -> {
                    // On-Demand Offline AI & DSP Packs Manager (Zero Base-APK Bloat)
                    val totalMb = mlThermal.totalPackStorageMb
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LabSectionCard(title = "ON-DEMAND AI & DSP PACKS", bg = Color(0xFFCCFF00)) {
                            Text(
                                text = "STORAGE: ${String.format(Locale.US, "%.1f MB", totalMb)} | ${aiPacks.count { it.status == AiPackInstallStatus.INSTALLED }} / ${aiPacks.size} READY | RAM ${String.format(Locale.US, "%.1f GB", mlThermal.availRamGb)} FREE (${mlThermal.thermalStatusLabel})",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color(0xFF111111)
                            )
                            Text(
                                text = "Download studio vocal separation, offline forced lyric alignment, chord detection, and offline dictionary packs on demand.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF111111)
                            )
                        }

                        aiPacks.forEach { st ->
                            val pack = st.descriptor
                            val isBusy = st.status == AiPackInstallStatus.DOWNLOADING || st.status == AiPackInstallStatus.VERIFYING
                            val isReady = st.status == AiPackInstallStatus.INSTALLED
                            LabSectionCard(title = "${pack.title.uppercase(Locale.US)} (${pack.approxSizeMb} MB)", bg = tokens.palette.surface) {
                                Text(
                                    text = "${pack.category} | ${pack.subtitle}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.palette.inkMuted
                                )
                                if (isBusy) {
                                    val pctInt = (st.progress * 100f).roundToInt().coerceIn(0, 100)
                                    val dlMb = st.downloadedBytes / (1024f * 1024f)
                                    Text(
                                        text = if (st.status == AiPackInstallStatus.VERIFYING) {
                                            "VERIFYING SHA-256 CHECKSUM"
                                        } else {
                                            "DOWNLOADING $pctInt% (${String.format(Locale.US, "%.1f", dlMb)} / ${pack.approxSizeMb} MB)"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                        color = tokens.palette.ink
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(Color(0xFF1E2230))
                                            .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(5.dp))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(st.progress.coerceIn(0.04f, 1f))
                                                .fillMaxHeight()
                                                .background(Color(0xFFCCFF00))
                                        )
                                    }
                                } else if (st.errorText.isNotBlank()) {
                                    Text(
                                        text = st.errorText,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFFDC2626)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    when {
                                        isBusy -> {
                                            NeoLabBtn("CANCEL DOWNLOAD", Color(0xFFFF9DE2), Modifier.fillMaxWidth()) {
                                                BounzeAiPackManager.cancelDownload(pack.id)
                                            }
                                        }
                                        isReady -> {
                                            NeoLabBtn("INSTALLED & VERIFIED", Color(0xFFCCFF00), Modifier.weight(1f)) {
                                                onShowToast("${pack.title} installed (${st.downloadedBytes / 1024} KB)")
                                            }
                                            NeoLabBtn("DELETE", Color(0xFFFF6B6B), Modifier.width(96.dp)) {
                                                BounzeAiPackManager.deletePack(context, pack.id)
                                                onShowToast("Removed ${pack.title}")
                                            }
                                        }
                                        else -> {
                                            NeoLabBtn("DOWNLOAD PACK (${pack.approxSizeMb} MB)", Color(0xFF7CD4FF), Modifier.fillMaxWidth()) {
                                                BounzeAiPackManager.startDownload(context, pack.id)
                                                onShowToast("Downloading ${pack.title}")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    // Tab 5: Standalone Global Equalizer Mode + Live Bauer Crossfeed + Analog Warmth + Beat-Matched Crossfade
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        item {
                            LabSectionCard(
                                title = "STANDALONE GLOBAL EQUALIZER",
                                bg = if (globalEqState.enabled) Color(0xFFCCFF00) else tokens.palette.surface
                            ) {
                                Text(
                                    text = "Attach BOUNZE! 10-band Parametric EQ, DVC preamp, limiter, and AutoEQ device curves onto external music & video apps.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (globalEqState.enabled) Color(0xFF111111) else tokens.palette.inkMuted
                                )
                                Text(
                                    text = "OUTPUT: ${globalEqState.activeOutputDevice} | ACTIVE EXTERNAL SESSIONS: ${globalEqState.activeSessions.size}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = if (globalEqState.enabled) Color(0xFF111111) else tokens.palette.ink
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    NeoLabBtn(
                                        label = if (globalEqState.enabled) "GLOBAL EQ ACTIVE" else "ENABLE GLOBAL EQ",
                                        bg = if (globalEqState.enabled) Color(0xFF111111) else Color(0xFFCCFF00),
                                        modifier = Modifier.weight(1f),
                                        textColor = if (globalEqState.enabled) Color(0xFFCCFF00) else Color(0xFF111111)
                                    ) {
                                        val next = !globalEqState.enabled
                                        com.example.orng.audio.BounzeGlobalEqualizerEngine.setEnabled(context, next)
                                        onShowToast(if (next) "Standalone Global Equalizer enabled" else "Standalone Global Equalizer off")
                                    }
                                    NeoLabBtn(
                                        label = "SYNC AUTOEQ",
                                        bg = Color(0xFF7CD4FF),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        val prof = BounzeAudiophileEngine.allAutoEqProfiles()
                                            .firstOrNull { it.id == dspState.activeAutoEqId }
                                            ?: BounzeAudiophileEngine.builtInAutoEqProfiles.first()
                                        val projected = BounzeAudiophileEngine.projectAutoEqTo10Bands(prof)
                                        com.example.orng.audio.BounzeGlobalEqualizerEngine.updateCurve(
                                            context = context,
                                            preampDb = prof.preampDb,
                                            bandsDb = projected
                                        )
                                        onShowToast("Synced ${prof.modelName} curve to Global EQ")
                                    }
                                }
                            }
                        }

                        item {
                            LabSectionCard(title = "64-BIT BAUER CROSSFEED & ANALOG WARMTH", bg = tokens.palette.surface) {
                                Text(
                                    text = "Bauer Crossfeed: ${(dspState.bauerCrossfeed * 100f).roundToInt()}% (Natural 700 Hz headphone speaker blend)",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                    color = tokens.palette.ink
                                )
                                Slider(
                                    value = dspState.bauerCrossfeed,
                                    onValueChange = { v -> BounzeAudiophileEngine.updateDspState { it.copy(bauerCrossfeed = v) } },
                                    valueRange = 0f..1f,
                                    colors = SliderDefaults.colors(thumbColor = Color(0xFFCCFF00), activeTrackColor = Color(0xFFCCFF00))
                                )
                                Text(
                                    text = "Analog Tube Warmth: ${(dspState.analogWarmth * 100f).roundToInt()}% (Harmonic soft saturation)",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                    color = tokens.palette.ink
                                )
                                Slider(
                                    value = dspState.analogWarmth,
                                    onValueChange = { v -> BounzeAudiophileEngine.updateDspState { it.copy(analogWarmth = v) } },
                                    valueRange = 0f..1f,
                                    colors = SliderDefaults.colors(thumbColor = Color(0xFFFF9DE2), activeTrackColor = Color(0xFFFF9DE2))
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    com.example.orng.audio.CrossfadeCurve.entries.forEach { curve ->
                                        val active = dspState.crossfadeCurve == curve
                                        NeoLabBtn(
                                            label = curve.label.uppercase(Locale.US),
                                            bg = if (active) Color(0xFFFFD84D) else tokens.palette.surface2,
                                            modifier = Modifier.weight(1f),
                                            textColor = if (active) Color(0xFF111111) else tokens.palette.ink
                                        ) {
                                            BounzeAudiophileEngine.updateDspState { it.copy(crossfadeCurve = curve, beatMatchedAutomix = true) }
                                            onShowToast("Crossfade curve: ${curve.label}")
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            LabSectionCard(title = "KNOWN PLAYERS WHITELIST", bg = tokens.palette.surface) {
                                val knownApps = listOf(
                                    "com.spotify.music" to "Spotify",
                                    "com.google.android.apps.youtube.music" to "YT Music",
                                    "com.google.android.youtube" to "YouTube",
                                    "com.apple.android.music" to "Apple Music",
                                    "com.aspiro.tidal" to "TIDAL",
                                    "deezer.android.app" to "Deezer",
                                    "com.qobuz.music" to "Qobuz",
                                    "com.soundcloud.android" to "SoundCloud",
                                    "com.bandcamp.android" to "Bandcamp",
                                    "org.videolan.vlc" to "VLC"
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    knownApps.forEach { (pkg, appLabel) ->
                                        val isAllowed = pkg in globalEqState.allowedPackages && pkg !in globalEqState.blockedPackages
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(if (isAllowed) Color(0xFFCCFF00) else tokens.palette.surface2)
                                                .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                                                .clickable {
                                                    com.example.orng.audio.BounzeGlobalEqualizerEngine.setPackageAllowed(context, pkg, !isAllowed)
                                                }
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = appLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = tokens.monoFont,
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 10.sp
                                                ),
                                                color = if (isAllowed) Color(0xFF111111) else tokens.palette.ink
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
        }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BounzeLyricsTimingAndVocabDialog(
    track: TrackEntity,
    rawLines: List<String>,
    currentPositionMs: Long,
    onOffsetUpdated: (Long) -> Unit,
    onCustomLrcSaved: (String) -> Unit,
    onShowToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cfg = LocalConfiguration.current
    val isLandscapeTablet = cfg.screenWidthDp >= 720 && cfg.screenWidthDp > cfg.screenHeightDp

    var activeTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("TIMING OFFSET", "TAP-TO-SYNC LRC")

    var offsetMs by remember(track.id) { mutableLongStateOf(LyricsTimingCalibratorStore.getOffsetMs(context, track.id)) }
    val stampedMap = remember(track.id) { mutableStateListOf<Pair<Long, String>>() }
    var cursorLineIdx by remember(track.id) { mutableIntStateOf(0) }
    var publishing by remember { mutableStateOf(false) }

    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = true) {
        OrngBackdrop(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
            BrutalModalTopHeader(
                title = "LYRICS TIMING STUDIO",
                subtitle = "${track.title.uppercase(Locale.US)} | ${track.artist.uppercase(Locale.US)}",
                headerBg = Color(0xFFFFD84D),
                onClose = onDismiss,
                mascotMood = BounzyMood.SINGING_KARAOKE
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = if (isLandscapeTablet) 28.dp else 14.dp, vertical = 12.dp)
            ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tabs.forEachIndexed { idx, label ->
                    val selected = activeTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) Color(0xFFCCFF00) else tokens.palette.surface)
                            .border(2.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                            .clickable { activeTab = idx }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = if (selected) Color(0xFF111111) else tokens.palette.ink
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            when (activeTab) {
                0 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(tokens.palette.surface)
                            .border(2.5.dp, tokens.palette.ink, RoundedCornerShape(16.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "PERSISTENT TRACK SYNC OFFSET",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = tokens.palette.ink
                        )
                        Text(
                            text = "${if (offsetMs >= 0) "+" else ""}$offsetMs ms",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = tokens.palette.ink
                        )
                        Slider(
                            value = offsetMs.toFloat().coerceIn(-500f, 500f),
                            onValueChange = { v ->
                                val next = (v / 10f).roundToInt() * 10L
                                offsetMs = next
                                LyricsTimingCalibratorStore.setOffsetMs(context, track.id, next)
                                onOffsetUpdated(next)
                            },
                            valueRange = -500f..500f
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(-100L, -50L, 0L, 50L, 100L).forEach { delta ->
                                NeoLabBtn(
                                    label = if (delta == 0L) "RESET" else "${if (delta > 0) "+" else ""}${delta}ms",
                                    bg = if (delta == 0L) Color(0xFFFFD84D) else tokens.palette.surface2,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    val next = if (delta == 0L) 0L else (offsetMs + delta).coerceIn(-1500L, 1500L)
                                    offsetMs = next
                                    LyricsTimingCalibratorStore.setOffsetMs(context, track.id, next)
                                    onOffsetUpdated(next)
                                }
                            }
                        }
                    }
                }

                1 -> {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val activeLineText = rawLines.getOrNull(cursorLineIdx).orEmpty()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF111111))
                                .border(2.5.dp, Color(0xFFCCFF00), RoundedCornerShape(14.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "LINE ${cursorLineIdx + 1}/${rawLines.size.coerceAtLeast(1)} | ${formatMsCompact(currentPositionMs)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                color = Color(0xFFCCFF00)
                            )
                            Text(
                                text = activeLineText.ifBlank { "All lines stamped" },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                color = Color.White
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NeoLabBtn(
                                    label = "STAMP LINE",
                                    bg = Color(0xFFCCFF00),
                                    modifier = Modifier.weight(1.4f)
                                ) {
                                    if (cursorLineIdx < rawLines.size) {
                                        stampedMap.add(currentPositionMs to rawLines[cursorLineIdx])
                                        cursorLineIdx++
                                    }
                                }
                                NeoLabBtn(
                                    label = "UNDO",
                                    bg = Color(0xFFFF9DE2),
                                    modifier = Modifier.weight(0.7f)
                                ) {
                                    if (stampedMap.isNotEmpty()) {
                                        stampedMap.removeAt(stampedMap.lastIndex)
                                        cursorLineIdx = (cursorLineIdx - 1).coerceAtLeast(0)
                                    }
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NeoLabBtn(
                                label = "SAVE CUSTOM LRC",
                                bg = Color(0xFF7CD4FF),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (stampedMap.isEmpty()) {
                                    onShowToast("Stamp at least one line first")
                                } else {
                                    val lrc = buildStampedLrc(stampedMap)
                                    LyricsTimingCalibratorStore.saveCustomLrc(context, track.id, lrc)
                                    onCustomLrcSaved(lrc)
                                    onShowToast("Saved custom synced LRC")
                                }
                            }
                            NeoLabBtn(
                                label = if (publishing) "PUBLISHING..." else "PUBLISH LRCLIB",
                                bg = Color(0xFFFFD84D),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (!publishing && stampedMap.isNotEmpty()) {
                                    publishing = true
                                    val lrc = buildStampedLrc(stampedMap)
                                    val plain = stampedMap.joinToString("\n") { it.second }
                                    scope.launch {
                                        val res = BounzeLyricsSuperAggregator.publishToLrclib(
                                            title = track.title,
                                            artist = track.artist,
                                            album = track.album,
                                            durationSec = (track.durationMs / 1000L).toInt().coerceAtLeast(1),
                                            plainLyrics = plain,
                                            syncedLyrics = lrc
                                        )
                                        publishing = false
                                        onShowToast(if (res.isSuccess) "Published to LRCLIB community" else "LRCLIB publish failed")
                                    }
                                }
                            }
                        }

                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            itemsIndexed(stampedMap) { _, (ts, txt) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(tokens.palette.surface)
                                        .border(1.5.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = formatLrcTimestamp(ts),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black
                                        ),
                                        color = tokens.palette.accent
                                    )
                                    Text(
                                        text = txt,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.palette.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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
    }
}

@Composable
private fun StemSliderRow(
    label: String,
    value: Float,
    isSolo: Boolean,
    accent: Color,
    onValueChange: (Float) -> Unit,
    onSoloToggle: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$label ${(value * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black
                ),
                color = tokens.palette.ink
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isSolo) accent else tokens.palette.surface2)
                    .border(1.5.dp, Color(0xFF111111), RoundedCornerShape(6.dp))
                    .clickable { onSoloToggle() }
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = if (isSolo) "SOLO ON" else "SOLO",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 9.sp
                    ),
                    color = Color(0xFF111111)
                )
            }
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0f..1.4f,
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
        )
    }
}

@Composable
private fun LabSectionCard(
    title: String,
    bg: Color,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val tokens = LocalOrngTokens.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black
            ),
            color = if (bg == tokens.palette.surface) tokens.palette.ink else Color(0xFF111111)
        )
        content()
    }
}

@Composable
private fun NeoLabBtn(
    label: String,
    bg: Color,
    modifier: Modifier = Modifier,
    textColor: Color = Color(0xFF111111),
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Box(
        modifier = modifier
            .padding(end = 2.5.dp, bottom = 2.5.dp)
            .drawBehind {
                val off = 2.5.dp.toPx()
                val rad = 10.dp.toPx()
                drawRoundRect(
                    color = Color(0xFF111111),
                    topLeft = Offset(off, off),
                    size = size,
                    cornerRadius = CornerRadius(rad, rad)
                )
            }
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black
            ),
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun formatMsCompact(ms: Long): String {
    val safe = ms.coerceAtLeast(0L)
    val min = safe / 60_000L
    val sec = (safe % 60_000L) / 1000L
    val cs = (safe % 1000L) / 10L
    return String.format(Locale.US, "%02d:%02d.%02d", min, sec, cs)
}

private fun formatLrcTimestamp(ms: Long): String = "[${formatMsCompact(ms)}]"

private fun buildStampedLrc(lines: List<Pair<Long, String>>): String =
    lines.sortedBy { it.first }.joinToString("\n") { (ts, txt) ->
        "${formatLrcTimestamp(ts)}$txt"
    }
