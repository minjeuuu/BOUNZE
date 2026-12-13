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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.orng.audio.AudioAnalysisBus
import com.example.orng.audio.AudioFidelityTier
import com.example.orng.audio.AudioHapticsMode
import com.example.orng.audio.AutoEqProfile
import com.example.orng.audio.BounzeAudiophileEngine
import com.example.orng.audio.LosslessVerificationReport
import com.example.orng.audio.ReplayGainMode
import com.example.orng.data.TrackEntity
import com.example.orng.lyrics.BounzeDictionaryAndFlashcardEngine
import com.example.orng.lyrics.BounzeLyricsSuperAggregator
import com.example.orng.lyrics.LyricWordDefinition
import com.example.orng.lyrics.LyricsTimingCalibratorStore
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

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
            karaokeActive = karaokeActive
        )
    }

    var verifying by remember { mutableStateOf(false) }
    var verifyReport by remember { mutableStateOf<LosslessVerificationReport?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.palette.bg)
                .padding(horizontal = if (isLandscapeTablet) 28.dp else 14.dp, vertical = 14.dp)
        ) {
            Spacer(Modifier.height(rememberSafeEdgeTopPadding()))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "LIVE AUDIO SIGNAL PATH",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = tokens.palette.ink
                    )
                    Text(
                        text = "${signalPath.fidelityTier.label} | SCORE ${signalPath.fidelityScore}/100",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold
                        ),
                        color = tokens.palette.inkMuted
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF111111))
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color(0xFFCCFF00))
                }
            }

            Spacer(Modifier.height(14.dp))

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
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = Color(0xFF111111),
                        modifier = Modifier.size(28.dp)
                    )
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
    val tabs = listOf("AUTOEQ", "4-STEM & A-B", "HAPTICS & LAB")

    var eqQuery by remember { mutableStateOf("") }
    var peqPasteText by remember { mutableStateOf("") }
    var showPeqImport by remember { mutableStateOf(false) }

    val stemState by BounzeAudiophileEngine.stemMix.collectAsState()
    val abLoop by BounzeAudiophileEngine.abLoop.collectAsState()
    val dspState by BounzeAudiophileEngine.dspState.collectAsState()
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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.palette.bg)
                .padding(horizontal = if (isLandscapeTablet) 28.dp else 14.dp, vertical = 14.dp)
        ) {
            Spacer(Modifier.height(rememberSafeEdgeTopPadding()))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AUDIOPHILE PRO LAB",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = tokens.palette.ink
                    )
                    Text(
                        text = "AutoEQ | 4-Stem Mixer | A-B Loop | Haptics | Theory",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                        color = tokens.palette.inkMuted
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF111111))
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color(0xFFCCFF00))
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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

                else -> {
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
    val tabs = listOf("TIMING", "TAP-SYNC", "DICTIONARY")

    var offsetMs by remember(track.id) { mutableLongStateOf(LyricsTimingCalibratorStore.getOffsetMs(context, track.id)) }
    val stampedMap = remember(track.id) { mutableStateListOf<Pair<Long, String>>() }
    var cursorLineIdx by remember(track.id) { mutableIntStateOf(0) }
    var publishing by remember { mutableStateOf(false) }

    var lookupQuery by remember { mutableStateOf("") }
    var lookupLoading by remember { mutableStateOf(false) }
    var lookupResult by remember { mutableStateOf<LyricWordDefinition?>(null) }
    var flashcards by remember { mutableStateOf(BounzeDictionaryAndFlashcardEngine.loadFlashcards(context)) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.palette.bg)
                .padding(horizontal = if (isLandscapeTablet) 28.dp else 14.dp, vertical = 14.dp)
        ) {
            Spacer(Modifier.height(rememberSafeEdgeTopPadding()))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "LYRICS STUDIO & DICTIONARY",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = tokens.palette.ink
                    )
                    Text(
                        text = "${track.title} | ${track.artist}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                        color = tokens.palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF111111))
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color(0xFFCCFF00))
                }
            }

            Spacer(Modifier.height(10.dp))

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

                else -> {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = lookupQuery,
                                onValueChange = { lookupQuery = it },
                                placeholder = { Text("Enter any word (EN/JA/ZH-TW/KO)...") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            NeoLabBtn(
                                label = if (lookupLoading) "..." else "DEFINE",
                                bg = Color(0xFFCCFF00),
                                modifier = Modifier.width(86.dp)
                            ) {
                                if (lookupQuery.isNotBlank() && !lookupLoading) {
                                    lookupLoading = true
                                    scope.launch {
                                        lookupResult = BounzeDictionaryAndFlashcardEngine.lookupWord(
                                            rawWord = lookupQuery,
                                            detectedLangCode = "auto",
                                            fullSongContext = rawLines.joinToString("\n"),
                                            songTitle = track.title,
                                            songArtist = track.artist
                                        )
                                        lookupLoading = false
                                    }
                                }
                            }
                        }

                        val sampleWords = remember(rawLines) {
                            rawLines.take(8)
                                .flatMap { it.split(Regex("\\s+")) }
                                .map { it.trim(',', '.', '!', '?', '"', '\'', '(', ')') }
                                .filter { it.length >= 2 }
                                .distinct()
                                .take(14)
                        }
                        if (sampleWords.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                sampleWords.forEach { w ->
                                    Text(
                                        text = w,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = tokens.palette.ink,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(tokens.palette.surface)
                                            .border(1.5.dp, tokens.palette.ink, RoundedCornerShape(8.dp))
                                            .clickable {
                                                lookupQuery = w
                                                lookupLoading = true
                                                scope.launch {
                                                    lookupResult = BounzeDictionaryAndFlashcardEngine.lookupWord(
                                                        rawWord = w,
                                                        detectedLangCode = "auto",
                                                        fullSongContext = rawLines.joinToString("\n"),
                                                        songTitle = track.title,
                                                        songArtist = track.artist
                                                    )
                                                    lookupLoading = false
                                                }
                                            }
                                            .padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        lookupResult?.let { res ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFFCCFF00))
                                    .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(14.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${res.word} (${res.sourceLabel.ifBlank { res.languageCode.uppercase(Locale.US) }})",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                            color = Color(0xFF111111)
                                        )
                                        if (res.reading.isNotBlank()) {
                                            Text(
                                                text = res.reading,
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                                color = Color(0xFF222222)
                                            )
                                        }
                                    }
                                    NeoLabBtn("SAVE CARD", Color(0xFF111111), textColor = Color(0xFFCCFF00)) {
                                        flashcards = BounzeDictionaryAndFlashcardEngine.saveFlashcard(
                                            context = context,
                                            def = res,
                                            songTitle = track.title
                                        )
                                        onShowToast("Saved to Lyric Flashcards")
                                    }
                                }
                                res.meanings.take(3).forEach { def ->
                                    Text(
                                        text = def,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFF111111)
                                    )
                                }
                                if (res.exampleSentence.isNotBlank()) {
                                    Text(
                                        text = "Example: ${res.exampleSentence}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF222222)
                                    )
                                }
                            }
                        }

                        Text(
                            text = "SAVED FLASHCARDS (${flashcards.size})",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = tokens.palette.inkMuted
                        )
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(flashcards, key = { it.id }) { card ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(tokens.palette.surface)
                                        .border(1.8.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${card.word} | ${card.reading}",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black),
                                            color = tokens.palette.ink
                                        )
                                        Text(
                                            text = card.meaning,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.palette.inkMuted,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "Delete",
                                        tint = tokens.palette.inkMuted,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clickable {
                                                flashcards = BounzeDictionaryAndFlashcardEngine.deleteFlashcard(context, card.id)
                                            }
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
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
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
