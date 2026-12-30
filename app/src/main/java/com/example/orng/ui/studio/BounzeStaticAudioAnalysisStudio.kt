package com.example.orng.ui.studio

import android.graphics.Bitmap
import android.media.AudioFormat
import android.os.SystemClock
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.audiofusion.playback.analysis.AudioReport
import com.example.orng.audiofusion.playback.analysis.BounzeFullTrackAudioAnalyzer
import com.example.orng.audiofusion.playback.analysis.Fidelity
import com.example.orng.audiofusion.playback.analysis.Levels
import com.example.orng.audiofusion.playback.analysis.Loudness
import com.example.orng.audiofusion.playback.analysis.Mastering
import com.example.orng.audiofusion.playback.analysis.Spectrogram
import com.example.orng.audiofusion.playback.analysis.Spectrum
import com.example.orng.audiofusion.playback.analysis.SpectrumMeter
import com.example.orng.audiofusion.playback.analysis.Stereo
import com.example.orng.audiofusion.playback.analysis.Tone
import com.example.orng.data.TrackEntity
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

private const val VIEW_FLOOR_DB = -120f
private const val SPECTRUM_TOP_DB = 0f
private const val SPECTRUM_BOTTOM_DB = -150f
private const val FLOOR_16_BIT_DB = -98.1f
private const val FLOOR_24_BIT_DB = -146.3f

private val PlotBgColor = Color(0xFF070910)
private val GoodTint = Color(0xFF22C55E)
private val WarnTint = Color(0xFFF59E0B)
private val BadTint = Color(0xFFEF4444)
private val AccentLime = Color(0xFFCCFF00)

private object StaticSpectroColormap {
    // 256-entry precomputed LUTs for instant 800x256 ARGB bitmap rendering
    private val infernoStops = arrayOf(
        0.00f to intArrayOf(4, 3, 12),
        0.18f to intArrayOf(44, 11, 86),
        0.38f to intArrayOf(120, 28, 109),
        0.56f to intArrayOf(188, 55, 84),
        0.74f to intArrayOf(237, 105, 37),
        0.89f to intArrayOf(251, 180, 26),
        1.00f to intArrayOf(252, 255, 164),
    )

    private val magmaStops = arrayOf(
        0.00f to intArrayOf(4, 4, 10),
        0.22f to intArrayOf(36, 17, 94),
        0.46f to intArrayOf(114, 31, 129),
        0.68f to intArrayOf(196, 60, 117),
        0.86f to intArrayOf(248, 134, 96),
        1.00f to intArrayOf(252, 253, 191),
    )

    private val viridisStops = arrayOf(
        0.00f to intArrayOf(8, 6, 20),
        0.25f to intArrayOf(59, 82, 139),
        0.52f to intArrayOf(33, 145, 140),
        0.78f to intArrayOf(94, 201, 98),
        1.00f to intArrayOf(253, 231, 37),
    )

    private val emeraldStops = arrayOf(
        0.00f to intArrayOf(4, 10, 8),
        0.30f to intArrayOf(6, 78, 59),
        0.62f to intArrayOf(16, 185, 129),
        0.86f to intArrayOf(167, 243, 208),
        1.00f to intArrayOf(240, 253, 250),
    )

    private val luts: Array<IntArray> = arrayOf(
        buildLut(infernoStops),
        buildLut(magmaStops),
        buildLut(viridisStops),
        buildLut(emeraldStops),
    )

    private fun buildLut(stops: Array<Pair<Float, IntArray>>): IntArray {
        val out = IntArray(256)
        for (i in 0..255) {
            val t = i / 255f
            var idx = 0
            while (idx < stops.lastIndex - 1 && t > stops[idx + 1].first) idx++
            val (t0, c0) = stops[idx]
            val (t1, c1) = stops[idx + 1]
            val f = ((t - t0) / (t1 - t0).coerceAtLeast(0.0001f)).coerceIn(0f, 1f)
            val r = (c0[0] + (c1[0] - c0[0]) * f).roundToInt().coerceIn(0, 255)
            val g = (c0[1] + (c1[1] - c0[1]) * f).roundToInt().coerceIn(0, 255)
            val b = (c0[2] + (c1[2] - c0[2]) * f).roundToInt().coerceIn(0, 255)
            out[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
        return out
    }

    fun argb(t: Float, paletteIdx: Int): Int {
        val lut = luts[paletteIdx.coerceIn(0, luts.lastIndex)]
        val idx = (t.coerceIn(0f, 1f) * 255f).roundToInt().coerceIn(0, 255)
        return lut[idx]
    }

    fun lutFor(paletteIdx: Int): IntArray = luts[paletteIdx.coerceIn(0, luts.lastIndex)]
}

private suspend fun renderSpectrogramBitmap(
    grid: ByteArray,
    columns: Int,
    rows: Int,
    paletteIdx: Int,
): ImageBitmap = withContext(Dispatchers.Default) {
    val lut = StaticSpectroColormap.lutFor(paletteIdx)
    val pixels = IntArray(columns * rows)
    val span = -VIEW_FLOOR_DB
    for (c in 0 until columns) {
        val colBase = c * rows
        for (r in 0 until rows) {
            val db = Spectrogram.dbOf(grid[colBase + r])
            val norm = ((db - VIEW_FLOOR_DB) / span).coerceIn(0f, 1f)
            val py = rows - 1 - r
            pixels[py * columns + c] = lut[(norm * 255f).roundToInt().coerceIn(0, 255)]
        }
    }
    Bitmap.createBitmap(pixels, columns, rows, Bitmap.Config.ARGB_8888).asImageBitmap()
}

private fun formatClockMs(ms: Long, tenths: Boolean = false): String {
    val safe = ms.coerceAtLeast(0L)
    val totalSec = safe / 1_000L
    val m = totalSec / 60L
    val s = totalSec % 60L
    return if (tenths) {
        val t = (safe % 1_000L) / 100L
        String.format(Locale.US, "%d:%02d.%d", m, s, t)
    } else {
        String.format(Locale.US, "%d:%02d", m, s)
    }
}

private fun formatHzLabel(hz: Float): String = when {
    hz >= 10_000f -> String.format(Locale.US, "%.1f kHz", hz / 1_000f)
    hz >= 1_000f -> String.format(Locale.US, "%.2f kHz", hz / 1_000f)
    else -> "${hz.roundToInt()} Hz"
}

private fun formatShortHz(hz: Float): String =
    if (hz >= 1_000f) "${(hz / 1_000f).roundToInt()}k" else "${hz.roundToInt()}"

private fun formatDb(db: Float, decimals: Int = 1): String {
    val v = if (abs(db) < 0.05f) 0f else db
    return String.format(Locale.US, "%.${decimals}f dB", v)
}

private fun formatSigned(v: Float, decimals: Int = 2): String =
    String.format(Locale.US, "%+.${decimals}f", v)

private fun formatFileSizeBytes(bytes: Long): String {
    if (bytes <= 0L) return "Stream"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) String.format(Locale.US, "%.2f MB", mb)
    else String.format(Locale.US, "%.0f KB", bytes / 1024.0)
}

/**
 * Complete Static Full-Song Forensic Audio Analysis & Spectrogram Suite.
 * Decodes every PCM sample of the entire song once, caches to disk, and presents:
 * - Static 800x256 full-track Spectrogram (Log/Linear, All/Left/Right, 4 colormaps, brick-wall cutoff line, touch probe)
 * - Fidelity Verdict (Genuine Lossless / Lossy Transcode / Upsampled Hi-Res / Lossy Stream + effective bit depth)
 * - 1,024-pt Long-Term Frequency Spectrum (Peak Hold + Average + 16-bit/24-bit theoretical noise floors + probe)
 * - Loudness & Dynamics (Integrated LUFS, LRA, Short-Term loudness curve, True Peak dBTP, DR score, Inter-sample overs)
 * - Stereo Correlation & 5-Band Tonal Energy Distribution
 * - Mastering Quality Score Ring (0..100) + File & Silence Facts
 */
@Composable
fun BounzeStaticFullTrackAudioAnalysisPanel(
    track: TrackEntity?,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val state by BounzeFullTrackAudioAnalyzer.state.collectAsState()
    val uriString = track?.uriString.orEmpty()
    val trackKey = remember(track?.id, uriString) {
        if (track != null && uriString.isNotBlank()) {
            BounzeFullTrackAudioAnalyzer.cacheKeyFor(track.id, uriString)
        } else ""
    }

    LaunchedEffect(trackKey) {
        if (track != null && uriString.isNotBlank()) {
            BounzeFullTrackAudioAnalyzer.startAnalysis(
                context = context,
                trackId = track.id,
                uriString = uriString,
                codecHint = track.codec,
                durationMsHint = track.durationMs,
                forceRescan = false,
            )
        }
    }

    val cardBg = tokens.palette.surface
    val cardRim = if (tokens.palette.isDark) Color.White.copy(alpha = 0.12f) else tokens.palette.borderColor.copy(alpha = 0.28f)

    if (track == null || uriString.isBlank()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(cardBg)
                .border(1.dp, cardRim, RoundedCornerShape(18.dp))
                .padding(24.dp),
        ) {
            Text(
                text = "No Track Loaded",
                color = tokens.palette.ink,
                fontFamily = tokens.displayFont,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
            )
            Text(
                text = "Play any local track or audio stream to run full-track static spectrogram & forensic analysis.",
                color = tokens.palette.inkMuted,
                fontSize = 12.5.sp,
            )
        }
        return
    }

    val mine = state?.takeIf { it.key == trackKey }
    when (mine) {
        is BounzeFullTrackAudioAnalyzer.AnalysisState.Done -> {
            val report = mine.report
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = modifier.fillMaxWidth(),
            ) {
                StaticFidelityVerdictCard(report, cardBg, cardRim)
                StaticFullTrackSpectrogramCard(
                    spectrogram = report.spectrogram,
                    durationMs = report.file.durationMs,
                    cutoffHz = report.fidelity.cutoffHz,
                    cardBg = cardBg,
                    cardRim = cardRim,
                )
                StaticLongTermSpectrumCard(
                    spectrum = report.spectrum,
                    cutoffHz = report.fidelity.cutoffHz,
                    cardBg = cardBg,
                    cardRim = cardRim,
                )
                StaticLoudnessAndDynamicsCard(
                    loudness = report.loudness,
                    levels = report.levels,
                    durationMs = report.file.durationMs,
                    cardBg = cardBg,
                    cardRim = cardRim,
                )
                report.stereo?.let { stereo ->
                    StaticStereoAndToneCard(
                        stereo = stereo,
                        tone = report.tone,
                        cardBg = cardBg,
                        cardRim = cardRim,
                    )
                }
                StaticMasteringAndFileCard(
                    report = report,
                    cardBg = cardBg,
                    cardRim = cardRim,
                    onRescan = {
                        BounzeFullTrackAudioAnalyzer.startAnalysis(
                            context = context,
                            trackId = track.id,
                            uriString = uriString,
                            codecHint = track.codec,
                            durationMsHint = track.durationMs,
                            forceRescan = true,
                        )
                    },
                )
            }
        }

        is BounzeFullTrackAudioAnalyzer.AnalysisState.Failed -> {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(cardBg)
                    .border(1.dp, cardRim, RoundedCornerShape(18.dp))
                    .padding(16.dp),
            ) {
                Text(
                    text = "Full-Track Decode Unavailable",
                    color = tokens.palette.ink,
                    fontFamily = tokens.displayFont,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                )
                Text(
                    text = mine.reason,
                    color = tokens.palette.inkMuted,
                    fontSize = 12.5.sp,
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(tokens.palette.accent)
                        .clickable {
                            BounzeFullTrackAudioAnalyzer.startAnalysis(
                                context = context,
                                trackId = track.id,
                                uriString = uriString,
                                codecHint = track.codec,
                                durationMsHint = track.durationMs,
                                forceRescan = true,
                            )
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = "Try Again",
                        color = tokens.palette.onAccent,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }

        else -> {
            val reading = mine as? BounzeFullTrackAudioAnalyzer.AnalysisState.Reading
            StaticDecodingProgressCard(
                reading = reading,
                trackKey = trackKey,
                cardBg = cardBg,
                cardRim = cardRim,
            )
        }
    }
}

@Composable
private fun StaticDecodingProgressCard(
    reading: BounzeFullTrackAudioAnalyzer.AnalysisState.Reading?,
    trackKey: String,
    cardBg: Color,
    cardRim: Color,
) {
    val tokens = LocalOrngTokens.current
    val startedAt = remember(trackKey) { SystemClock.elapsedRealtime() }
    val progress = reading?.progress ?: 0.05f
    val animProg by animateFloatAsState(progress, tween(220), label = "static_spectro_prog")
    var previewImg by remember(trackKey) { mutableStateOf<ImageBitmap?>(null) }
    val previewBytes = reading?.preview
    LaunchedEffect(previewBytes) {
        if (previewBytes != null) {
            previewImg = renderSpectrogramBitmap(previewBytes, SpectrumMeter.Columns, SpectrumMeter.Rows, 0)
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(cardBg)
            .border(1.dp, cardRim, RoundedCornerShape(18.dp))
            .padding(16.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Analyzing Full Track…",
                color = tokens.palette.ink,
                fontFamily = tokens.displayFont,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
            )
            Text(
                text = "${(animProg * 100f).roundToInt()}%",
                color = tokens.palette.accent,
                fontFamily = tokens.monoFont,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
            )
        }
        // Left-to-right progressive spectrogram painting while decoding
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(144.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(PlotBgColor),
        ) {
            previewImg?.let { img ->
                drawImage(
                    image = img,
                    dstSize = IntSize(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1)),
                    filterQuality = FilterQuality.Low,
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .drawBehind {
                    val cr = CornerRadius(size.height / 2f)
                    drawRoundRect(tokens.palette.ink.copy(alpha = 0.12f), cornerRadius = cr)
                    drawRoundRect(tokens.palette.accent, size = Size(size.width * animProg, size.height), cornerRadius = cr)
                },
        )
        if (reading != null && reading.decodedMs > 0L) {
            val elapsed = (SystemClock.elapsedRealtime() - startedAt).coerceAtLeast(1L)
            val speedX = reading.decodedMs.toFloat() / elapsed.toFloat()
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "${formatClockMs(reading.decodedMs)} / ${formatClockMs(reading.totalMs)}",
                    color = tokens.palette.inkMuted,
                    fontFamily = tokens.monoFont,
                    fontSize = 11.sp,
                    maxLines = 1,
                    softWrap = false,
                )
                Text(
                    text = String.format(Locale.US, "%.1fx realtime", speedX),
                    color = tokens.palette.inkMuted,
                    fontFamily = tokens.monoFont,
                    fontSize = 11.sp,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

private data class VerdictVisual(
    val headline: String,
    val badgeText: String,
    val badgeTint: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
)

@Composable
private fun StaticFidelityVerdictCard(report: AudioReport, cardBg: Color, cardRim: Color) {
    val tokens = LocalOrngTokens.current
    val f = report.fidelity
    val pct = (f.confidence * 100f).roundToInt()
    val visual = when (f.verdict) {
        Fidelity.Verdict.Lossless -> VerdictVisual("Genuine Lossless", "$pct% Verified", GoodTint, Icons.Rounded.CheckCircle)
        Fidelity.Verdict.LossyTranscode -> VerdictVisual("Lossy Transcode", "$pct% Flagged", WarnTint, Icons.Rounded.Warning)
        Fidelity.Verdict.Upsampled -> VerdictVisual("Upsampled Hi-Res", "$pct% Flagged", WarnTint, Icons.Rounded.Warning)
        Fidelity.Verdict.LossyStream -> VerdictVisual("Lossy Audio", "Expected", Color(0xFF38BDF8), Icons.Rounded.Info)
        Fidelity.Verdict.Unclear -> VerdictVisual("Inconclusive", "Soft Top End", tokens.palette.inkMuted, Icons.Rounded.Info)
    }
    val detailText = when (f.verdict) {
        Fidelity.Verdict.Lossless -> "Spectral energy reaches ${formatHzLabel(f.reachHz)} with no encoder low-pass brick wall."
        Fidelity.Verdict.LossyTranscode -> "Sharp low-pass shelf detected at ${formatHzLabel(f.cutoffHz ?: f.reachHz)} inside a lossless container."
        Fidelity.Verdict.Upsampled -> "High sample rate file with spectral content stopping near ${formatHzLabel(f.cutoffHz ?: f.reachHz)}."
        Fidelity.Verdict.LossyStream -> {
            val c = report.file.codec ?: "Lossy"
            if (f.cutoffHz != null) "$c stream with expected low-pass shelf near ${formatHzLabel(f.cutoffHz)}."
            else "$c stream reaching ${formatHzLabel(f.reachHz)}."
        }
        Fidelity.Verdict.Unclear -> "Top-end content stops gently at ${formatHzLabel(f.reachHz)} without a steep encoder shelf."
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(cardBg)
            .border(1.dp, cardRim, RoundedCornerShape(18.dp))
            .padding(15.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(visual.icon, contentDescription = null, tint = visual.badgeTint, modifier = Modifier.size(20.dp))
            Text(
                text = visual.headline,
                color = tokens.palette.ink,
                fontFamily = tokens.displayFont,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(visual.badgeTint.copy(alpha = 0.16f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = visual.badgeText,
                    color = visual.badgeTint,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        Text(text = detailText, color = tokens.palette.inkMuted, fontSize = 12.5.sp, lineHeight = 17.sp)
        HorizontalDivider(color = cardRim, thickness = 0.8.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            val bitVal = when {
                !report.file.lossless -> "Lossy"
                report.levels.effectiveBits != null -> "${report.levels.effectiveBits}-bit"
                report.file.sourceBits != null -> "${report.file.sourceBits}-bit"
                else -> "PCM"
            }
            val bitSub = when {
                !report.file.lossless -> report.file.codec ?: "Encoded"
                report.file.decodedEncoding == AudioFormat.ENCODING_PCM_16BIT && (report.file.sourceBits ?: 16) > 16 -> "16-bit decode"
                report.levels.effectiveBits != null && report.file.sourceBits != null && report.levels.effectiveBits < report.file.sourceBits -> "Padded in ${report.file.sourceBits}-bit"
                else -> "Active bits"
            }
            AnalysisStatCell("Bit Depth", bitVal, bitSub, Modifier.weight(1f))
            AnalysisStatCell(
                "Bandwidth",
                formatHzLabel(f.reachHz),
                f.cutoffHz?.let { "Shelf ${formatHzLabel(it)}" } ?: "No brick wall",
                Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            AnalysisStatCell(
                "Loudness",
                String.format(Locale.US, "%.1f LUFS", report.loudness.integratedLufs),
                "DR${report.levels.dr} · LRA ${String.format(Locale.US, "%.1f", report.loudness.rangeLu)} LU",
                Modifier.weight(1f),
            )
            AnalysisStatCell(
                "True Peak",
                String.format(Locale.US, "%.2f dBTP", report.levels.truePeakDb),
                if (report.levels.interSampleOvers > 0L) "${report.levels.interSampleOvers} overs" else "Clean headroom",
                Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun StaticFullTrackSpectrogramCard(
    spectrogram: Spectrogram,
    durationMs: Long,
    cutoffHz: Float?,
    cardBg: Color,
    cardRim: Color,
) {
    val tokens = LocalOrngTokens.current
    val hasStereo = spectrogram.grid(Spectrogram.Channel.Left, Spectrogram.Scale.Log) != null
    var scaleIdx by remember { mutableIntStateOf(0) } // 0=Log, 1=Linear
    var chanIdx by remember { mutableIntStateOf(0) }  // 0=All, 1=Left, 2=Right
    var paletteIdx by remember { mutableIntStateOf(0) } // 0=Inferno, 1=Magma, 2=Viridis, 3=Emerald

    val pickedChan = Spectrogram.Channel.entries[if (hasStereo) chanIdx else 0]
    val pickedScale = Spectrogram.Scale.entries[scaleIdx]
    val grid = spectrogram.grid(pickedChan, pickedScale)

    var bitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(grid, paletteIdx) {
        if (grid != null) {
            bitmap = renderSpectrogramBitmap(grid, spectrogram.columns, spectrogram.rows, paletteIdx)
        }
    }

    var probe by remember { mutableStateOf<Offset?>(null) }
    var plotRect by remember { mutableStateOf(Rect.Zero) }

    val measurer = rememberTextMeasurer()
    val axisLabelStyle = remember { TextStyle(color = Color.White.copy(alpha = 0.62f), fontSize = 9.sp) }
    val freqTicks = remember(pickedScale, spectrogram.nyquistHz) {
        when (pickedScale) {
            Spectrogram.Scale.Log -> listOf(50f, 100f, 200f, 500f, 1_000f, 2_000f, 5_000f, 10_000f, 20_000f, 40_000f, 80_000f)
                .filter { it < spectrogram.nyquistHz * 0.97f }
            Spectrogram.Scale.Linear -> {
                val step = if (spectrogram.nyquistHz > 30_000f) 10_000f else 5_000f
                generateSequence(step) { it + step }.takeWhile { it < spectrogram.nyquistHz * 0.97f }.toList()
            }
        }
    }
    val freqLabels = remember(freqTicks) { freqTicks.map { measurer.measure(formatShortHz(it), axisLabelStyle) } }
    val timeLabels = remember(durationMs) { (0..4).map { measurer.measure(formatClockMs(durationMs * it / 4L), axisLabelStyle) } }
    val dbLabels = remember { (0..4).map { measurer.measure("${-30 * it}", axisLabelStyle) } }
    val cutoffLabel = remember(cutoffHz) { cutoffHz?.let { measurer.measure(formatHzLabel(it), axisLabelStyle.copy(color = Color.White)) } }

    fun yFracOf(hz: Float): Float = when (pickedScale) {
        Spectrogram.Scale.Linear -> (hz / spectrogram.nyquistHz).coerceIn(0f, 1f)
        Spectrogram.Scale.Log -> (ln(hz / spectrogram.logLowHz) / ln(spectrogram.nyquistHz / spectrogram.logLowHz)).coerceIn(0f, 1f)
    }

    fun hzAt(yFrac: Float): Float = when (pickedScale) {
        Spectrogram.Scale.Linear -> yFrac * spectrogram.nyquistHz
        Spectrogram.Scale.Log -> spectrogram.logLowHz * (spectrogram.nyquistHz / spectrogram.logLowHz).pow(yFrac)
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(cardBg)
            .border(1.dp, cardRim, RoundedCornerShape(18.dp))
            .padding(14.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Spectrogram",
                color = tokens.palette.ink,
                fontFamily = tokens.displayFont,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
            )
            AnalysisTogglePills(
                options = listOf("Log", "Linear"),
                selected = scaleIdx,
                onSelect = { scaleIdx = it },
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
        ) {
            if (hasStereo) {
                AnalysisTogglePills(
                    options = listOf("All", "Left", "Right"),
                    selected = chanIdx,
                    onSelect = { chanIdx = it },
                )
            }
            AnalysisTogglePills(
                options = listOf("Inferno", "Magma", "Viridis", "Emerald"),
                selected = paletteIdx,
                onSelect = { paletteIdx = it },
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(242.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(PlotBgColor)
                .border(0.8.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                .padding(top = 6.dp, bottom = 4.dp, start = 4.dp, end = 4.dp),
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) { detectTapGestures { probe = it } }
                    .pointerInput(Unit) {
                        detectDragGesturesAfterLongPress(onDragStart = { probe = it }) { change, _ ->
                            probe = change.position
                        }
                    },
            ) {
                val axisW = 34.dp.toPx()
                val barGap = 7.dp.toPx()
                val barW = 7.dp.toPx()
                val barLblW = 26.dp.toPx()
                val timeAxisH = 18.dp.toPx()
                val area = Rect(
                    left = axisW,
                    top = 4f,
                    right = (size.width - (barGap + barW + barLblW)).coerceAtLeast(axisW + 40f),
                    bottom = (size.height - timeAxisH).coerceAtLeast(40f),
                )
                plotRect = area

                drawRect(PlotBgColor, topLeft = area.topLeft, size = area.size)
                bitmap?.let { img ->
                    drawImage(
                        image = img,
                        dstOffset = IntOffset(area.left.toInt(), area.top.toInt()),
                        dstSize = IntSize(area.width.toInt().coerceAtLeast(1), area.height.toInt().coerceAtLeast(1)),
                        filterQuality = FilterQuality.Low,
                    )
                }

                // Frequency grid lines + labels
                freqTicks.forEachIndexed { i, hz ->
                    val y = area.bottom - yFracOf(hz) * area.height
                    drawLine(Color.White.copy(alpha = 0.12f), Offset(area.left, y), Offset(area.right, y), strokeWidth = 0.9f)
                    val lbl = freqLabels[i]
                    drawText(lbl, topLeft = Offset((area.left - lbl.size.width - 5.dp.toPx()).coerceAtLeast(0f), y - lbl.size.height / 2f))
                }

                // Time ticks along bottom
                timeLabels.forEachIndexed { i, lbl ->
                    val x = area.left + area.width * i / 4f
                    val maxL = (area.right - lbl.size.width).coerceAtLeast(area.left)
                    drawText(lbl, topLeft = Offset((x - lbl.size.width / 2f).coerceIn(area.left, maxL), area.bottom + 3.dp.toPx()))
                }

                // Right dBFS color scale bar
                drawVerticalSpectroBar(area, barGap, barW, paletteIdx, dbLabels)

                // Codec brick-wall cutoff dashed line
                cutoffHz?.let { cut ->
                    val cy = area.bottom - yFracOf(cut) * area.height
                    if (cy in area.top..area.bottom) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.88f),
                            start = Offset(area.left, cy),
                            end = Offset(area.right, cy),
                            strokeWidth = 1.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())),
                        )
                        cutoffLabel?.let { cl ->
                            drawText(cl, topLeft = Offset(area.right - cl.size.width - 4.dp.toPx(), (cy - cl.size.height - 2.dp.toPx()).coerceAtLeast(area.top)))
                        }
                    }
                }

                // Interactive crosshair probe
                probe?.let { pt ->
                    val px = pt.x.coerceIn(area.left, area.right)
                    val py = pt.y.coerceIn(area.top, area.bottom)
                    drawLine(Color.White.copy(alpha = 0.72f), Offset(px, area.top), Offset(px, area.bottom), strokeWidth = 1.dp.toPx())
                    drawLine(Color.White.copy(alpha = 0.72f), Offset(area.left, py), Offset(area.right, py), strokeWidth = 1.dp.toPx())
                    drawCircle(Color.White, radius = 3.5.dp.toPx(), center = Offset(px, py))
                }
            }
        }

        // Interactive crosshair readout
        val probeText = if (probe == null || grid == null || plotRect.width <= 0f) {
            "Tap or hold-drag on the spectrogram to inspect timestamp, frequency & dBFS."
        } else {
            val pt = probe!!
            val xFrac = ((pt.x - plotRect.left) / plotRect.width).coerceIn(0f, 0.9999f)
            val yFrac = ((plotRect.bottom - pt.y) / plotRect.height).coerceIn(0f, 0.9999f)
            val col = (xFrac * spectrogram.columns).toInt().coerceIn(0, spectrogram.columns - 1)
            val row = (yFrac * spectrogram.rows).toInt().coerceIn(0, spectrogram.rows - 1)
            val db = Spectrogram.dbOf(grid[col * spectrogram.rows + row]).coerceAtLeast(VIEW_FLOOR_DB)
            "${formatClockMs((xFrac * durationMs).toLong(), tenths = true)}  ·  ${formatHzLabel(hzAt(yFrac))}  ·  ${formatDb(db, 0)}"
        }
        Text(
            text = probeText,
            color = if (probe == null) tokens.palette.inkMuted else tokens.palette.ink,
            fontFamily = if (probe == null) tokens.bodyFont else tokens.monoFont,
            fontSize = 11.5.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun DrawScope.drawVerticalSpectroBar(
    area: Rect,
    barGapPx: Float,
    barWidthPx: Float,
    paletteIdx: Int,
    labels: List<TextLayoutResult>,
) {
    val left = area.right + barGapPx
    val stops = (0..10).map { i -> Color(StaticSpectroColormap.argb(1f - i / 10f, paletteIdx)) }
    drawRect(
        brush = Brush.verticalGradient(stops, startY = area.top, endY = area.bottom),
        topLeft = Offset(left, area.top),
        size = Size(barWidthPx, area.height),
    )
    labels.forEachIndexed { idx, lbl ->
        val y = area.top + area.height * idx / 4f
        val maxTop = (size.height - lbl.size.height).coerceAtLeast(0f)
        drawText(lbl, topLeft = Offset(left + barWidthPx + 3.dp.toPx(), (y - lbl.size.height / 2f).coerceIn(0f, maxTop)))
    }
}

@Composable
private fun StaticLongTermSpectrumCard(
    spectrum: Spectrum,
    cutoffHz: Float?,
    cardBg: Color,
    cardRim: Color,
) {
    val tokens = LocalOrngTokens.current
    var probe by remember { mutableStateOf<Offset?>(null) }
    var plotRect by remember { mutableStateOf(Rect.Zero) }
    val measurer = rememberTextMeasurer()
    val axisStyle = remember { TextStyle(color = Color.White.copy(alpha = 0.56f), fontSize = 9.sp) }
    val step = if (spectrum.nyquistHz > 30_000f) 10_000f else 5_000f

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(cardBg)
            .border(1.dp, cardRim, RoundedCornerShape(18.dp))
            .padding(14.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Long-Term Spectrum",
                color = tokens.palette.ink,
                fontFamily = tokens.displayFont,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                SpectrumLegendDot(AccentLime, "Peak")
                SpectrumLegendDot(Color.White.copy(alpha = 0.78f), "Average")
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(196.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(PlotBgColor)
                .border(0.8.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                .padding(6.dp)
                .pointerInput(Unit) { detectTapGestures { probe = it } }
                .pointerInput(Unit) {
                    detectDragGesturesAfterLongPress(onDragStart = { probe = it }) { change, _ ->
                        probe = change.position
                    }
                }
                .drawWithCache {
                    val axisW = 36.dp.toPx()
                    val freqH = 16.dp.toPx()
                    val area = Rect(axisW, 4f, size.width - 4f, size.height - freqH)
                    fun xOf(i: Int, n: Int): Float = area.left + area.width * i / (n - 1).coerceAtLeast(1)
                    fun yOf(db: Float): Float = area.top + area.height * ((SPECTRUM_TOP_DB - db.coerceIn(SPECTRUM_BOTTOM_DB, SPECTRUM_TOP_DB)) / (SPECTRUM_TOP_DB - SPECTRUM_BOTTOM_DB))
                    val avgPath = Path()
                    val peakPath = Path()
                    val n = spectrum.averageDb.size
                    for (i in 0 until n) {
                        val px = xOf(i, n)
                        val ay = yOf(spectrum.averageDb[i])
                        val py = yOf(spectrum.peakDb[i])
                        if (i == 0) {
                            avgPath.moveTo(px, ay)
                            peakPath.moveTo(px, py)
                        } else {
                            avgPath.lineTo(px, ay)
                            peakPath.lineTo(px, py)
                        }
                    }
                    val fillPath = Path().apply {
                        addPath(peakPath)
                        lineTo(area.right, area.bottom)
                        lineTo(area.left, area.bottom)
                        close()
                    }
                    val fillBrush = Brush.verticalGradient(
                        listOf(AccentLime.copy(alpha = 0.28f), AccentLime.copy(alpha = 0.02f)),
                        startY = area.top,
                        endY = area.bottom,
                    )
                    val dbLabels = (0..6).map { it to measurer.measure("${-25 * it}", axisStyle) }
                    val freqLabels = generateSequence(step) { it + step }
                        .takeWhile { it < spectrum.nyquistHz * 0.97f }
                        .map { it to measurer.measure("${(it / 1_000f).toInt()}k", axisStyle) }
                        .toList()
                    val floor16Lbl = measurer.measure("16-bit", axisStyle)
                    val floor24Lbl = measurer.measure("24-bit", axisStyle)
                    val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
                    plotRect = area

                    onDrawBehind {
                        dbLabels.forEach { (idx, lbl) ->
                            val yy = yOf(-25f * idx)
                            drawLine(Color.White.copy(alpha = 0.08f), Offset(area.left, yy), Offset(area.right, yy), strokeWidth = 0.8f)
                            drawText(lbl, topLeft = Offset((area.left - lbl.size.width - 5.dp.toPx()).coerceAtLeast(0f), yy - lbl.size.height / 2f))
                        }
                        listOf(FLOOR_16_BIT_DB to floor16Lbl, FLOOR_24_BIT_DB to floor24Lbl).forEach { (fdb, flbl) ->
                            val yy = yOf(fdb)
                            drawLine(Color.White.copy(alpha = 0.20f), Offset(area.left, yy), Offset(area.right, yy), strokeWidth = 0.9f, pathEffect = dash)
                            drawText(flbl, topLeft = Offset(area.right - flbl.size.width - 4.dp.toPx(), yy - flbl.size.height - 1f))
                        }
                        drawPath(fillPath, brush = fillBrush)
                        drawPath(peakPath, color = AccentLime.copy(alpha = 0.90f), style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round))
                        drawPath(avgPath, color = Color.White.copy(alpha = 0.85f), style = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round))

                        cutoffHz?.let { cut ->
                            val cx = area.left + area.width * (cut / spectrum.nyquistHz).coerceIn(0f, 1f)
                            drawLine(Color.White.copy(alpha = 0.82f), Offset(cx, area.top), Offset(cx, area.bottom), strokeWidth = 1.1.dp.toPx(), pathEffect = dash)
                        }

                        freqLabels.forEach { (hz, lbl) ->
                            val xx = area.left + area.width * (hz / spectrum.nyquistHz)
                            drawText(lbl, topLeft = Offset((xx - lbl.size.width / 2f).coerceIn(area.left, area.right - lbl.size.width), area.bottom + 2.dp.toPx()))
                        }

                        probe?.let { pt ->
                            val px = pt.x.coerceIn(area.left, area.right)
                            drawLine(Color.White.copy(alpha = 0.72f), Offset(px, area.top), Offset(px, area.bottom), strokeWidth = 1.dp.toPx())
                        }
                    }
                },
        )

        val specReadout = if (probe == null || plotRect.width <= 0f) {
            "Tap or hold-drag to inspect average and peak dB at any frequency."
        } else {
            val xFrac = ((probe!!.x - plotRect.left) / plotRect.width).coerceIn(0f, 1f)
            val idx = (xFrac * (spectrum.averageDb.size - 1)).toInt().coerceIn(0, spectrum.averageDb.lastIndex)
            val hz = xFrac * spectrum.nyquistHz
            "${formatHzLabel(hz)}  ·  Avg ${formatDb(spectrum.averageDb[idx].coerceAtLeast(SPECTRUM_BOTTOM_DB), 0)}  ·  Peak ${formatDb(spectrum.peakDb[idx].coerceAtLeast(SPECTRUM_BOTTOM_DB), 0)}"
        }
        Text(
            text = specReadout,
            color = if (probe == null) tokens.palette.inkMuted else tokens.palette.ink,
            fontFamily = if (probe == null) tokens.bodyFont else tokens.monoFont,
            fontSize = 11.5.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StaticLoudnessAndDynamicsCard(
    loudness: Loudness,
    levels: Levels,
    durationMs: Long,
    cardBg: Color,
    cardRim: Color,
) {
    val tokens = LocalOrngTokens.current
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(cardBg)
            .border(1.dp, cardRim, RoundedCornerShape(18.dp))
            .padding(14.dp),
    ) {
        Text(
            text = "Loudness & Dynamics",
            color = tokens.palette.ink,
            fontFamily = tokens.displayFont,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
        )

        // Short-Term Loudness Curve across entire song
        if (loudness.curve.size >= 4) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(PlotBgColor)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
            ) {
                val n = loudness.curve.size
                val topLufs = -4f
                val botLufs = -42f
                val p = Path()
                for (i in 0 until n) {
                    val x = size.width * i / (n - 1).coerceAtLeast(1)
                    val norm = ((loudness.curve[i].coerceIn(botLufs, topLufs) - botLufs) / (topLufs - botLufs))
                    val y = size.height * (1f - norm)
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                val fill = Path().apply {
                    addPath(p)
                    lineTo(size.width, size.height)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(fill, Brush.verticalGradient(listOf(AccentLime.copy(alpha = 0.28f), Color.Transparent)))
                drawPath(p, color = AccentLime, style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round))
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            AnalysisStatCell("Integrated", String.format(Locale.US, "%.1f LUFS", loudness.integratedLufs), "LRA ${String.format(Locale.US, "%.1f", loudness.rangeLu)} LU", Modifier.weight(1f))
            AnalysisStatCell("Max Short-Term", String.format(Locale.US, "%.1f LUFS", loudness.maxShortTermLufs), "at ${formatClockMs(loudness.maxShortTermAtMs)}", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            AnalysisStatCell("Sample Peak", formatDb(levels.peakDb, 2), "at ${formatClockMs(levels.peakAtMs)}", Modifier.weight(1f))
            AnalysisStatCell("RMS Level", formatDb(levels.rmsDb, 1), "Dynamic Range DR${levels.dr}", Modifier.weight(1f))
        }
        val totalClipped = levels.channels.sumOf { it.clippedRuns }
        val maxDc = levels.channels.maxOfOrNull { abs(it.dcPercent) } ?: 0f
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            AnalysisStatCell("Clipped Runs", "$totalClipped", if (totalClipped == 0) "No hard clipping" else "3+ full-scale samples", Modifier.weight(1f))
            AnalysisStatCell("DC Offset", String.format(Locale.US, "%.2f%%", maxDc), "Duration ${formatClockMs(durationMs)}", Modifier.weight(1f))
        }
    }
}

@Composable
private fun StaticStereoAndToneCard(
    stereo: Stereo,
    tone: Tone,
    cardBg: Color,
    cardRim: Color,
) {
    val tokens = LocalOrngTokens.current
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(cardBg)
            .border(1.dp, cardRim, RoundedCornerShape(18.dp))
            .padding(14.dp),
    ) {
        Text(
            text = "Stereo Image & Tonal Balance",
            color = tokens.palette.ink,
            fontFamily = tokens.displayFont,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            AnalysisStatCell(
                "Correlation",
                formatSigned(stereo.correlation, 2),
                if (stereo.effectivelyMono) "Effectively mono" else if (stereo.outOfPhaseSeconds > 0) "${stereo.outOfPhaseSeconds}s out of phase" else "Phase coherent",
                Modifier.weight(1f),
            )
            AnalysisStatCell(
                "L / R Balance",
                "${formatSigned(stereo.balanceDb, 2)} dB",
                "Side/Mid ${formatDb(stereo.sideToMidDb, 1)}",
                Modifier.weight(1f),
            )
        }

        // 5-Band Tonal Energy Distribution
        val bands = listOf(
            "Sub" to tone.subDb,
            "Bass" to tone.bassDb,
            "Mid" to tone.midDb,
            "Treble" to tone.trebleDb,
            "Air" to tone.airDb,
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            bands.forEach { (label, db) ->
                val frac = ((db + 48f) / 48f).coerceIn(0.04f, 1f)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = label,
                        color = tokens.palette.inkMuted,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.width(46.dp),
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(7.dp)
                            .clip(CircleShape)
                            .background(tokens.palette.surface2),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(frac)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(tokens.palette.accent),
                        )
                    }
                    Text(
                        text = formatDb(db, 0),
                        color = tokens.palette.ink,
                        fontFamily = tokens.monoFont,
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.width(48.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun StaticMasteringAndFileCard(
    report: AudioReport,
    cardBg: Color,
    cardRim: Color,
    onRescan: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val m = report.mastering
    val (grade, color) = when {
        m.score >= 85 -> "Reference Master" to GoodTint
        m.score >= 70 -> "Clean Master" to GoodTint
        m.score >= 50 -> "Modern Loud" to WarnTint
        m.score >= 30 -> "Heavily Compressed" to WarnTint
        else -> "Brickwalled" to BadTint
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(cardBg)
            .border(1.dp, cardRim, RoundedCornerShape(18.dp))
            .padding(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(66.dp)) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val sw = 6.5.dp.toPx()
                    val inset = sw / 2f
                    val sz = Size(size.width - sw, size.height - sw)
                    drawArc(color.copy(alpha = 0.16f), 135f, 270f, false, Offset(inset, inset), sz, style = Stroke(sw, cap = StrokeCap.Round))
                    drawArc(color, 135f, 270f * (m.score / 100f), false, Offset(inset, inset), sz, style = Stroke(sw, cap = StrokeCap.Round))
                }
                Text(
                    text = "${m.score}",
                    color = tokens.palette.ink,
                    fontFamily = tokens.displayFont,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
                Text(
                    text = grade,
                    color = color,
                    fontFamily = tokens.displayFont,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Dynamics ${m.dynamics}/50 · Peaks ${m.peaks}/25 · Clipping ${m.clipping}/25",
                    color = tokens.palette.inkMuted,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        HorizontalDivider(color = cardRim, thickness = 0.8.dp)

        val f = report.file
        val s = report.silence
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            AnalysisStatCell("Format", "${f.codec ?: "PCM"} · ${formatHzLabel(f.sampleRate.toFloat())}", "${f.channels} ch · ${formatFileSizeBytes(f.sizeBytes)}", Modifier.weight(1f))
            AnalysisStatCell("Silence", "Lead ${s.leadingMs}ms · Trail ${s.trailingMs}ms", if (s.gaps > 0) "${s.gaps} internal gaps" else "Continuous", Modifier.weight(1f))
        }

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = String.format(Locale.US, "Decoded full track in %.1fs", report.tookMs / 1_000f),
                color = tokens.palette.inkMuted,
                fontSize = 11.5.sp,
                maxLines = 1,
                softWrap = false,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .clip(CircleShape)
                    .background(tokens.palette.surface2)
                    .clickable(onClick = onRescan)
                    .padding(horizontal = 11.dp, vertical = 6.dp),
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = tokens.palette.ink, modifier = Modifier.size(14.dp))
                Text(
                    text = "Re-Scan",
                    color = tokens.palette.ink,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun AnalysisStatCell(label: String, value: String, sub: String, modifier: Modifier = Modifier) {
    val tokens = LocalOrngTokens.current
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.palette.surface2.copy(alpha = 0.65f))
            .padding(horizontal = 11.dp, vertical = 9.dp),
    ) {
        Text(label, color = tokens.palette.inkMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        Text(value, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        Text(sub, color = tokens.palette.inkMuted, fontSize = 10.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun AnalysisTogglePills(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    val tokens = LocalOrngTokens.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier
            .clip(CircleShape)
            .background(tokens.palette.surface2)
            .padding(3.dp),
    ) {
        options.forEachIndexed { idx, label ->
            val sel = idx == selected
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (sel) tokens.palette.accent else Color.Transparent)
                    .clickable { onSelect(idx) }
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = label,
                    color = if (sel) tokens.palette.onAccent else tokens.palette.inkMuted,
                    fontSize = 11.sp,
                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun SpectrumLegendDot(color: Color, label: String) {
    val tokens = LocalOrngTokens.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(color))
        Text(label, color = tokens.palette.inkMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
    }
}
