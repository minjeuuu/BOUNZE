package com.example.orng.ui

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.orng.lyrics.LiveVocalSyncSnapshot
import com.example.orng.lyrics.TimedLyricLinePlan
import com.example.orng.lyrics.VoiceSyncGranularity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import coil.compose.AsyncImage
import com.example.orng.data.NowPlayingSkin
import com.example.ui.theme.LocalOrngTokens
import com.example.orng.data.TrackEntity
import com.example.orng.audio.AudioTelemetry
import com.example.orng.data.RepeatModeState
import com.example.orng.PlaybackUiState
import com.example.orng.data.OrngSettingsState

data class DynamicNowPlayingPalette(
    val canvasTop: Color,
    val canvasBottom: Color,
    val surfaceTint: Color,
    val surfaceBorder: Color,
    val accent: Color,
    val primaryInk: Color,
    val mutedInk: Color
)

private fun parseColorHexOrNull(raw: String?): Color? {
    val clean = raw?.trim().orEmpty()
    if (clean.isBlank()) return null
    return runCatching {
        Color(android.graphics.Color.parseColor(if (clean.startsWith("#")) clean else "#$clean"))
    }.getOrNull()
}

private fun deriveRichStagePaletteFromSeed(seedColor: Color, vividHint: Color? = null): DynamicNowPlayingPalette {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(
        android.graphics.Color.rgb(
            (seedColor.red * 255).toInt(),
            (seedColor.green * 255).toInt(),
            (seedColor.blue * 255).toInt()
        ),
        hsv
    )
    val hue = hsv[0]
    val sat = hsv[1]
    val isNeutral = sat < 0.14f

    // Deep rich studio background derived directly from the song's album cover hue (like 1000017946 / 1000018047 / 1000018046!)
    val topBg = if (isNeutral) {
        Color(0xFF232732)
    } else {
        Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat.coerceIn(0.32f, 0.78f), 0.27f)))
    }
    val botBg = if (isNeutral) {
        Color(0xFF12141A)
    } else {
        Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat.coerceIn(0.36f, 0.85f), 0.14f)))
    }
    val surf = if (isNeutral) {
        Color(0xFF2D3240)
    } else {
        Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat.coerceIn(0.28f, 0.68f), 0.34f)))
    }
    val border = lerp(surf, Color.White, 0.22f)

    // Bright WCAG-verified accent ink (automatically lifts deep purple/blue/red hues so purple-on-purple never happens!)
    val rawAccent = when {
        vividHint != null && vividHint.luminance() > 0.42f -> vividHint
        isNeutral -> Color(0xFFD6E0FF)
        else -> Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat.coerceIn(0.32f, 0.76f), 0.96f)))
    }
    val accent = when {
        rawAccent.luminance() < 0.34f -> lerp(rawAccent, Color(0xFFFAF9F6), 0.62f)
        rawAccent.luminance() < 0.50f -> lerp(rawAccent, Color(0xFFFAF9F6), 0.36f)
        else -> rawAccent
    }
    val primaryInk = lerp(Color(0xFFFAF9F6), accent, 0.14f)
    val mutedInk = lerp(Color(0xFFD5DAE4), accent, 0.18f).copy(alpha = 0.86f)

    return DynamicNowPlayingPalette(
        canvasTop = topBg,
        canvasBottom = botBg,
        surfaceTint = surf,
        surfaceBorder = border,
        accent = accent,
        primaryInk = primaryInk,
        mutedInk = mutedInk
    )
}

/**
 * Extracts a true harmonious album-art color palette asynchronously from the current track's cover bitmap,
 * animating smoothly on every track switch (matching 1000017946, 1000017949, 1000018046, 1000018047, 1000018048!).
 */
@Composable
fun rememberDynamicNowPlayingPalette(track: TrackEntity?): DynamicNowPlayingPalette {
    val context = LocalContext.current
    val tokens = LocalOrngTokens.current
    val themePal = tokens.palette
    val initialSeed = remember(track?.id, track?.artSeedColorHex) {
        parseColorHexOrNull(track?.artSeedColorHex) ?: themePal.bg
    }
    val initialAccent = remember(track?.id, track?.artAccentColorHex) {
        parseColorHexOrNull(track?.artAccentColorHex)
    }

    val extracted by produceState(
        initialValue = deriveRichStagePaletteFromSeed(initialSeed, initialAccent),
        key1 = track?.id,
        key2 = track?.artUri
    ) {
        val uri = track?.artUri?.takeIf { it.isNotBlank() } ?: return@produceState
        val sampled = withContext(Dispatchers.IO) {
            runCatching {
                val loader = ImageLoader(context)
                val req = ImageRequest.Builder(context)
                    .data(uri)
                    .size(48)
                    .allowHardware(false)
                    .build()
                val res = loader.execute(req)
                val bmp = ((res as? SuccessResult)?.drawable as? BitmapDrawable)?.bitmap ?: return@runCatching null
                extractDominantAndVivid(bmp)
            }.getOrNull()
        }
        if (sampled != null) {
            value = deriveRichStagePaletteFromSeed(sampled.first, sampled.second)
        }
    }

    // Apply the user's active BOUNZE! theme directly to the editorial Now Playing layout:
    // Light/Paper BOUNZE! themes stay crisp & luminous with strong Neo-Brutalist ink;
    // Dark BOUNZE! themes blend the album's hue cleanly into the active BOUNZE! dark surface.
    val targetTop = if (!themePal.isDark) {
        themePal.bg
    } else {
        lerp(themePal.bg, extracted.canvasTop, 0.42f)
    }
    val targetBot = if (!themePal.isDark) {
        themePal.surface2
    } else {
        lerp(themePal.bg, extracted.canvasBottom, 0.55f)
    }
    val targetSurf = if (!themePal.isDark) themePal.surface else lerp(themePal.surface, extracted.surfaceTint, 0.25f)
    val targetBord = themePal.borderColor
    val targetAcc = if (!themePal.isDark) themePal.ink else themePal.accent
    val targetInk = themePal.ink
    val targetMut = themePal.inkMuted

    val animTop by animateColorAsState(targetTop, tween(380), label = "np_top")
    val animBot by animateColorAsState(targetBot, tween(380), label = "np_bot")
    val animSurf by animateColorAsState(targetSurf, tween(380), label = "np_surf")
    val animBord by animateColorAsState(targetBord, tween(380), label = "np_bord")
    val animAcc by animateColorAsState(targetAcc, tween(380), label = "np_acc")
    val animInk by animateColorAsState(targetInk, tween(380), label = "np_ink")
    val animMut by animateColorAsState(targetMut, tween(380), label = "np_mut")

    return DynamicNowPlayingPalette(animTop, animBot, animSurf, animBord, animAcc, animInk, animMut)
}

private fun extractDominantAndVivid(bmp: Bitmap): Pair<Color, Color?> {
    val w = bmp.width
    val h = bmp.height
    var sumR = 0L; var sumG = 0L; var sumB = 0L; var count = 0L
    var bestVividScore = 0f
    var bestVividColor: Color? = null
    val hsv = FloatArray(3)

    val stepX = (w / 14).coerceAtLeast(1)
    val stepY = (h / 14).coerceAtLeast(1)
    var y = 0
    while (y < h) {
        var x = 0
        while (x < w) {
            val px = bmp.getPixel(x, y)
            val r = (px shr 16) and 0xFF
            val g = (px shr 8) and 0xFF
            val b = px and 0xFF
            android.graphics.Color.RGBToHSV(r, g, b, hsv)
            val s = hsv[1]
            val v = hsv[2]
            if (v > 0.12f) {
                val wt = if (s > 0.25f) 3L else 1L
                sumR += r * wt; sumG += g * wt; sumB += b * wt; count += wt
            }
            val vividScore = s * 1.4f + v * 0.8f
            if (s > 0.35f && v > 0.52f && vividScore > bestVividScore) {
                bestVividScore = vividScore
                bestVividColor = Color(
                    android.graphics.Color.HSVToColor(floatArrayOf(hsv[0], s.coerceIn(0.45f, 0.90f), v.coerceIn(0.84f, 0.98f)))
                )
            }
            x += stepX
        }
        y += stepY
    }
    val avg = if (count > 0L) {
        Color((sumR / count).toInt(), (sumG / count).toInt(), (sumB / count).toInt())
    } else Color(0xFF282E3D)
    return avg to bestVividColor
}

private fun formatAdaptiveTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val m = totalSec / 60L
    val s = totalSec % 60L
    return if (s < 10L) "$m:0$s" else "$m:$s"
}

private fun formatAdaptiveRemaining(posMs: Long, durMs: Long): String {
    val rem = (durMs - posMs).coerceAtLeast(0L)
    return "-${formatAdaptiveTime(rem)}"
}

@Composable
fun rememberAudioOutputDeviceLabel(): String {
    val dev = rememberActiveAudioOutputDevice()
    return dev.activeExternalName ?: dev.phoneName
}

internal fun buildSpecAndQuality(track: TrackEntity): Pair<String, String> {
    val codec = track.codec.uppercase(Locale.US).ifBlank { "STREAM" }
    val khz = String.format(Locale.US, "%.1f kHz", track.sampleRateHz.coerceAtLeast(44100) / 1000f)
    val isAtmos = codec.contains("ATMOS") || codec.contains("E-AC-3") || codec.contains("EAC3") || codec.contains("AC-4")
    val isLossless = codec in setOf("FLAC", "WAV", "ALAC", "AIFF", "DSD", "DSF", "DFF", "WV", "APE")
    val isHiRes = isLossless && (track.sampleRateHz > 48000 || track.bitDepth > 16)
    val br = if (isLossless && track.bitrateKbps in 1..420) {
        ((track.sampleRateHz.coerceAtLeast(44100) * track.bitDepth.coerceAtLeast(16) * track.channels.coerceIn(1, 2)) / 1000 * 68) / 100
    } else track.bitrateKbps
    val ch = when {
        isAtmos -> "Dolby Atmos"
        track.channels >= 6 -> "5.1"
        track.channels == 1 -> "Mono"
        else -> "Stereo"
    }
    val summary = buildList {
        add(codec)
        if (isLossless && track.bitDepth > 0) add("${track.bitDepth}-bit")
        add(khz)
        if (br > 0) add("$br kbps")
        add(ch)
    }.joinToString(" | ")
    val qualityLbl = when {
        isAtmos -> "Dolby Atmos"
        isHiRes -> "Hi-Res Lossless"
        isLossless -> "Lossless"
        else -> "High quality"
    }
    return summary to qualityLbl
}

/**
 * Authentic Vector Lossless Audio Wave Emblem (zero emojis!).
 */
@Composable
private fun LosslessWaveGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(16.dp, 12.dp)) {
        val w = size.width
        val h = size.height
        val p = Path().apply {
            moveTo(w * 0.04f, h * 0.60f)
            cubicTo(w * 0.16f, h * 0.08f, w * 0.28f, h * 0.92f, w * 0.40f, h * 0.50f)
            cubicTo(w * 0.52f, h * 0.08f, w * 0.64f, h * 0.92f, w * 0.76f, h * 0.50f)
            cubicTo(w * 0.85f, h * 0.18f, w * 0.92f, h * 0.74f, w * 0.98f, h * 0.48f)
        }
        drawPath(p, color = tint, style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round))
    }
}

@Composable
private fun QualityIndicatorRow(
    qualityLabel: String,
    tint: Color,
    onClick: () -> Unit
) {
    val isLossless = qualityLabel.contains("Lossless", ignoreCase = true) || qualityLabel.contains("Atmos", ignoreCase = true)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 1.dp)
    ) {
        if (isLossless) {
            LosslessWaveGlyph(tint = tint)
        } else {
            Icon(Icons.Rounded.Headphones, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
        }
        Text(qualityLabel, color = tint, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

/**
 * Sleek Album-Tinted Volume Slider.
 */
@Composable
fun BounzeNeoBrutalVolumeBar(
    volume: Float,
    onVolumeChange: (Float) -> Unit,
    accentColor: Color? = null,
    mutedTint: Color? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val clamped = volume.coerceIn(0f, 1f)
    var barWidthPx by remember { mutableFloatStateOf(1f) }
    var isDraggingVol by remember { mutableStateOf(false) }
    val trackHeightDp by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (isDraggingVol) 9.5.dp else 5.5.dp,
        animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.68f, stiffness = 420f),
        label = "vol_bar_h"
    )
    val fillCol = accentColor ?: if (tokens.palette.isDark) Color(0xFFCCFF00) else tokens.palette.ink
    val iconCol = mutedTint ?: tokens.palette.inkMuted
    val trackBg = fillCol.copy(alpha = 0.22f)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = Icons.Rounded.VolumeDown,
            contentDescription = "Volume Down",
            tint = iconCol,
            modifier = Modifier.size(18.dp).clickable { onVolumeChange((clamped - 0.1f).coerceIn(0f, 1f)) }
        )
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .weight(1f)
                .height(24.dp)
                .onSizeChanged { barWidthPx = it.width.coerceAtLeast(1).toFloat() }
                .pointerInput(Unit) { detectTapGestures { offset -> onVolumeChange((offset.x / barWidthPx).coerceIn(0f, 1f)) } }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { isDraggingVol = true },
                        onDragEnd = { isDraggingVol = false },
                        onDragCancel = { isDraggingVol = false }
                    ) { change, _ ->
                        change.consume()
                        onVolumeChange((change.position.x / barWidthPx).coerceIn(0f, 1f))
                    }
                }
        ) {
            Box(Modifier.fillMaxWidth().height(trackHeightDp).clip(CircleShape).background(trackBg))
            Box(Modifier.fillMaxWidth(clamped.coerceAtLeast(0.02f)).height(trackHeightDp).clip(CircleShape).background(fillCol))
        }
        Icon(
            imageVector = Icons.Rounded.VolumeUp,
            contentDescription = "Volume Up",
            tint = iconCol,
            modifier = Modifier.size(18.dp).clickable { onVolumeChange((clamped + 0.1f).coerceIn(0f, 1f)) }
        )
    }
}

@Composable
fun BounzeCompactInlineScrubber(
    positionMs: Long,
    durationMs: Long,
    centerQualityLabel: String? = null,
    onClickQuality: (() -> Unit)? = null,
    compactMode: Boolean = false,
    accentColor: Color? = null,
    mutedTint: Color? = null,
    onSeekMs: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val safeDur = durationMs.coerceAtLeast(1L)
    val frac = (positionMs.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f)
    var wPx by remember { mutableFloatStateOf(1f) }
    var isScrubbing by remember { mutableStateOf(false) }
    val barHeightDp by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (isScrubbing) (if (compactMode) 7.5.dp else 10.dp) else (if (compactMode) 4.dp else 5.5.dp),
        animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.65f, stiffness = 420f),
        label = "scrub_bar_h"
    )
    val fillCol = accentColor ?: if (tokens.palette.isDark) Color(0xFFCCFF00) else tokens.palette.ink
    val mTint = mutedTint ?: tokens.palette.inkMuted
    val trackBg = fillCol.copy(alpha = 0.22f)

    Column(verticalArrangement = Arrangement.spacedBy(if (compactMode) 2.dp else 5.dp), modifier = modifier.fillMaxWidth()) {
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compactMode) 18.dp else 22.dp)
                .onSizeChanged { wPx = it.width.coerceAtLeast(1).toFloat() }
                .pointerInput(safeDur) { detectTapGestures { off -> onSeekMs(((off.x / wPx).coerceIn(0f, 1f) * safeDur).toLong()) } }
                .pointerInput(safeDur) {
                    detectHorizontalDragGestures(
                        onDragStart = { isScrubbing = true },
                        onDragEnd = { isScrubbing = false },
                        onDragCancel = { isScrubbing = false }
                    ) { change, _ ->
                        change.consume()
                        onSeekMs(((change.position.x / wPx).coerceIn(0f, 1f) * safeDur).toLong())
                    }
                }
        ) {
            Box(Modifier.fillMaxWidth().height(barHeightDp).clip(CircleShape).background(trackBg))
            Box(Modifier.fillMaxWidth(frac.coerceAtLeast(0.015f)).height(barHeightDp).clip(CircleShape).background(fillCol))
        }
        if (!compactMode) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(formatAdaptiveTime(positionMs), color = mTint, fontFamily = tokens.bodyFont, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                if (!centerQualityLabel.isNullOrBlank()) {
                    QualityIndicatorRow(qualityLabel = centerQualityLabel, tint = mTint, onClick = { onClickQuality?.invoke() })
                }
                Text(formatAdaptiveRemaining(positionMs, durationMs), color = mTint, fontFamily = tokens.bodyFont, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

/**
 * Album-Tinted Floating 6-Button Right Control Rail (exact look of 1000017946 / 1000018047 / 1000018314!).
 */
@Composable
private fun BounzeFloatingRightControlRail(
    pal: DynamicNowPlayingPalette,
    isFavorite: Boolean,
    isPlaying: Boolean,
    onOpenStageGrid: () -> Unit,
    onOpenMore: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    @Composable
    fun RailBtn(
        bg: Color = pal.surfaceTint,
        borderCol: Color = pal.surfaceBorder.copy(alpha = 0.55f),
        onClick: () -> Unit,
        content: @Composable BoxScope.() -> Unit
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(bg)
                .border(1.2.dp, borderCol, CircleShape)
                .bouncyClick(onClick = onClick),
            content = content
        )
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        RailBtn(onClick = onOpenStageGrid) {
            Icon(Icons.Rounded.GridView, contentDescription = "Now Playing Layouts", tint = pal.accent, modifier = Modifier.size(19.dp))
        }
        RailBtn(onClick = onOpenMore) {
            Icon(Icons.Rounded.MoreHoriz, contentDescription = "More Options", tint = pal.accent, modifier = Modifier.size(21.dp))
        }
        RailBtn(
            bg = if (isFavorite) pal.accent else pal.surfaceTint,
            borderCol = if (isFavorite) pal.accent else pal.surfaceBorder.copy(alpha = 0.55f),
            onClick = onToggleFavorite
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = "Favorite",
                tint = if (isFavorite) Color(0xFF111114) else pal.accent,
                modifier = Modifier.size(20.dp)
            )
        }
        RailBtn(onClick = onPrev) {
            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = pal.accent, modifier = Modifier.size(22.dp))
        }
        RailBtn(bg = pal.surfaceTint.copy(alpha = 0.96f), borderCol = pal.accent.copy(alpha = 0.72f), onClick = onTogglePlay) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = pal.accent,
                modifier = Modifier.size(24.dp)
            )
        }
        RailBtn(onClick = onNext) {
            Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = pal.accent, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
fun BounzeScreenshotExactBottomFooter(
    qualityLabel: String?,
    accentTint: Color? = null,
    mutedTint: Color? = null,
    onClickQuality: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenAudioOutput: () -> Unit,
    onOpenQueue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val outDev = rememberActiveAudioOutputDevice()
    val outputIcon = when (outDev.routeKind) {
        "BLUETOOTH", "WIRED" -> Icons.Rounded.Headphones
        "USB" -> Icons.Rounded.Usb
        else -> Icons.Rounded.Cast
    }
    val deviceLabel = outDev.activeExternalName ?: outDev.phoneName
    val iconCol = accentTint ?: tokens.palette.ink.copy(alpha = 0.85f)
    val subCol = mutedTint ?: tokens.palette.inkMuted

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 8.dp)
    ) {
        if (!qualityLabel.isNullOrBlank()) {
            QualityIndicatorRow(qualityLabel = qualityLabel, tint = subCol, onClick = onClickQuality)
        }

        Row(
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(44.dp).clip(CircleShape).bouncyClick(onClick = onOpenLyrics)) {
                Icon(Icons.Rounded.Lyrics, contentDescription = "Lyrics", tint = iconCol, modifier = Modifier.size(23.dp))
            }
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(44.dp).clip(CircleShape).bouncyClick(onClick = onOpenAudioOutput)) {
                Icon(outputIcon, contentDescription = "Audio Output", tint = iconCol, modifier = Modifier.size(24.dp))
            }
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(44.dp).clip(CircleShape).bouncyClick(onClick = onOpenQueue)) {
                Icon(Icons.Rounded.QueueMusic, contentDescription = "Queue", tint = iconCol, modifier = Modifier.size(24.dp))
            }
        }

        Text(
            text = deviceLabel,
            color = subCol,
            fontFamily = tokens.bodyFont,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.clickable(onClick = onOpenAudioOutput),
            softWrap = false,
        )
    }
}

/**
 * UNIVERSAL FULLSCREEN ADAPTIVE NOW PLAYING DECK SHELL WITH 5 DISTINCT PER-CATEGORY ARCHITECTURES!
 */
@Composable
fun BounzeAdaptiveNowPlayingDeckShell(
    stageMode: String,
    activeSkin: NowPlayingSkin,
    track: TrackEntity,
    playback: PlaybackUiState,
    activeLyricLine: String,
    activePronunciationLine: String = "",
    firstLyricFallback: String,
    activeLinePlan: TimedLyricLinePlan?,
    vocalSnap: LiveVocalSyncSnapshot,
    onCollapse: () -> Unit,
    onOpenStageGrid: () -> Unit,
    onOpenTrackMenu: () -> Unit,
    onOpenSignalPath: () -> Unit,
    onOpenAudioOutput: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSelectMode: (String) -> Unit,
    stageContent: @Composable () -> Unit
) {
    val pal = rememberDynamicNowPlayingPalette(track)
    val cfg = androidx.compose.ui.platform.LocalConfiguration.current
    val isCompactLandscape = cfg.screenWidthDp > cfg.screenHeightDp && cfg.screenHeightDp < 620

    if (isCompactLandscape) {
        BounzeCompactLandscapeNowPlayingShell(
            pal = pal,
            track = track,
            playback = playback,
            activeLyricLine = activeLyricLine,
            firstLyricFallback = firstLyricFallback,
            onCollapse = onCollapse,
            onOpenStageGrid = onOpenStageGrid,
            onOpenTrackMenu = onOpenTrackMenu,
            onOpenSignalPath = onOpenSignalPath,
            onOpenAudioOutput = onOpenAudioOutput,
            onToggleFavorite = onToggleFavorite,
            onPrev = onPrev,
            onTogglePlay = onTogglePlay,
            onNext = onNext,
            onSeekMs = onSeekMs,
            onSelectMode = onSelectMode,
            stageContent = stageContent
        )
        return
    }

    when {
        // ARCHITECTURE 1: CURVED ARC + GIANT KINETIC LYRICS + PRONUNCIATION + FLOATING RIGHT RAIL
        stageMode == "CURVED_ARC" -> {
            BounzeCurvedArcHeroLyricsLayout(
                pal = pal,
                track = track,
                playback = playback,
                activeLyricLine = activeLyricLine,
                activePronunciationLine = activePronunciationLine,
                firstLyricFallback = firstLyricFallback,
                activeLinePlan = activeLinePlan,
                vocalSnap = vocalSnap,
                onCollapse = onCollapse,
                onOpenStageGrid = onOpenStageGrid,
                onOpenTrackMenu = onOpenTrackMenu,
                onOpenSignalPath = onOpenSignalPath,
                onOpenAudioOutput = onOpenAudioOutput,
                onToggleFavorite = onToggleFavorite,
                onPrev = onPrev,
                onTogglePlay = onTogglePlay,
                onNext = onNext,
                onSeekMs = onSeekMs,
                onVolumeChange = onVolumeChange,
                onSelectMode = onSelectMode
            )
        }

        // ARCHITECTURE 2: FULL-BLEED COVER HERO + MORPHING GLOW + LARGE OPEN TRANSPORT
        stageMode == "COVER" || stageMode == "MORPH_GLOW" || (stageMode == "SKIN" && activeSkin == NowPlayingSkin.EDITORIAL) -> {
            BounzeFullscreenHeroCoverLayout(
                pal = pal,
                stageMode = stageMode,
                track = track,
                playback = playback,
                activeLyricLine = activeLyricLine,
                firstLyricFallback = firstLyricFallback,
                onCollapse = onCollapse,
                onOpenStageGrid = onOpenStageGrid,
                onOpenTrackMenu = onOpenTrackMenu,
                onOpenSignalPath = onOpenSignalPath,
                onOpenAudioOutput = onOpenAudioOutput,
                onToggleFavorite = onToggleFavorite,
                onPrev = onPrev,
                onTogglePlay = onTogglePlay,
                onNext = onNext,
                onSeekMs = onSeekMs,
                onVolumeChange = onVolumeChange,
                onSelectMode = onSelectMode,
                stageContent = stageContent
            )
        }

        // ARCHITECTURE 3: EDGE-BLEED MECHANICAL DECKS + FLOATING RIGHT RAIL (Vinyl, Reel-to-Reel, Cassette, CD, MiniDisc, Walkman, Turntable)
        stageMode in setOf("PICTURE_VINYL", "REEL_TO_REEL", "CLEAR_WALKMAN") ||
            (stageMode == "SKIN" && activeSkin in setOf(NowPlayingSkin.CASSETTE_DECK, NowPlayingSkin.CD_DISCMAN, NowPlayingSkin.MINIDISC, NowPlayingSkin.VINYL_TURNTABLE)) -> {
            BounzeLayeredVerticalRailLayout(
                pal = pal,
                isEdgeBleed = true,
                track = track,
                playback = playback,
                activeLyricLine = activeLyricLine,
                firstLyricFallback = firstLyricFallback,
                onCollapse = onCollapse,
                onOpenStageGrid = onOpenStageGrid,
                onOpenTrackMenu = onOpenTrackMenu,
                onOpenSignalPath = onOpenSignalPath,
                onOpenAudioOutput = onOpenAudioOutput,
                onToggleFavorite = onToggleFavorite,
                onPrev = onPrev,
                onTogglePlay = onTogglePlay,
                onNext = onNext,
                onSeekMs = onSeekMs,
                onVolumeChange = onVolumeChange,
                onSelectMode = onSelectMode,
                stageContent = stageContent
            )
        }

        // ARCHITECTURE 4: CINEMA LIVE AUDIO VISUALIZER STAGE (Visualizer, Retro D3, Dot-Matrix Scope)
        stageMode in setOf("VISUALIZER", "RETRO_D3", "DOT_MATRIX_SCOPE") -> {
            BounzeCinemaVisualizerStageLayout(
                pal = pal,
                track = track,
                playback = playback,
                activeLyricLine = activeLyricLine,
                onCollapse = onCollapse,
                onOpenStageGrid = onOpenStageGrid,
                onOpenTrackMenu = onOpenTrackMenu,
                onOpenSignalPath = onOpenSignalPath,
                onOpenAudioOutput = onOpenAudioOutput,
                onToggleFavorite = onToggleFavorite,
                onPrev = onPrev,
                onTogglePlay = onTogglePlay,
                onNext = onNext,
                onSeekMs = onSeekMs,
                onVolumeChange = onVolumeChange,
                onSelectMode = onSelectMode,
                stageContent = stageContent
            )
        }

        // ARCHITECTURE 5: FULL-BODY INTERACTIVE IPOD CLASSIC
        stageMode == "SKIN" && activeSkin == NowPlayingSkin.IPOD_CLASSIC -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(pal.canvasTop, pal.canvasBottom)))
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    stageContent()
                }
                BounzeScreenshotExactBottomFooter(
                    qualityLabel = null,
                    accentTint = pal.accent,
                    mutedTint = pal.mutedInk,
                    onClickQuality = onOpenSignalPath,
                    onOpenLyrics = { onSelectMode("LYRICS") },
                    onOpenAudioOutput = onOpenAudioOutput,
                    onOpenQueue = { onSelectMode("QUEUE") }
                )
            }
        }

        // ARCHITECTURE 6: EDITORIAL PRINT & ART GALLERY DECK (Swiss Poster, Bauhaus Grid, Risograph, Zine, Photobook, Art Boards)
        stageMode in setOf("SWISS_POSTER", "BAUHAUS_GRID", "RISO_PRINT", "ZINE_POSTER", "CARTOON") ||
            (stageMode == "SKIN" && activeSkin == NowPlayingSkin.BOOK_SPREAD) -> {
            BounzeEditorialGalleryPrintLayout(
                pal = pal,
                track = track,
                playback = playback,
                activeLyricLine = activeLyricLine,
                firstLyricFallback = firstLyricFallback,
                onCollapse = onCollapse,
                onOpenStageGrid = onOpenStageGrid,
                onOpenTrackMenu = onOpenTrackMenu,
                onOpenSignalPath = onOpenSignalPath,
                onOpenAudioOutput = onOpenAudioOutput,
                onToggleFavorite = onToggleFavorite,
                onPrev = onPrev,
                onTogglePlay = onTogglePlay,
                onNext = onNext,
                onSeekMs = onSeekMs,
                onVolumeChange = onVolumeChange,
                onSelectMode = onSelectMode,
                stageContent = stageContent
            )
        }

        // ARCHITECTURE 7: COLLECTIBLE SHOWCASE DECK (3D Holo Photocard & Instant Polaroid Film)
        stageMode in setOf("HOLO_CARD", "POLAROID") -> {
            BounzeCollectibleShowcaseLayout(
                pal = pal,
                track = track,
                playback = playback,
                activeLyricLine = activeLyricLine,
                firstLyricFallback = firstLyricFallback,
                onCollapse = onCollapse,
                onOpenStageGrid = onOpenStageGrid,
                onOpenTrackMenu = onOpenTrackMenu,
                onOpenSignalPath = onOpenSignalPath,
                onOpenAudioOutput = onOpenAudioOutput,
                onToggleFavorite = onToggleFavorite,
                onPrev = onPrev,
                onTogglePlay = onTogglePlay,
                onNext = onNext,
                onSeekMs = onSeekMs,
                onSelectMode = onSelectMode,
                stageContent = stageContent
            )
        }

        // ARCHITECTURE 8: STUDIO RACKMOUNT HARDWARE CONSOLE (Radio, Boombox, MPC Drum Pad, Dual DJ, Neon Jukebox, CRT, DMG, VU, Coverflow, Y2K)
        else -> {
            BounzeStudioConsoleAndGalleryLayout(
                pal = pal,
                track = track,
                playback = playback,
                activeLyricLine = activeLyricLine,
                firstLyricFallback = firstLyricFallback,
                onCollapse = onCollapse,
                onOpenStageGrid = onOpenStageGrid,
                onOpenTrackMenu = onOpenTrackMenu,
                onOpenSignalPath = onOpenSignalPath,
                onOpenAudioOutput = onOpenAudioOutput,
                onToggleFavorite = onToggleFavorite,
                onPrev = onPrev,
                onTogglePlay = onTogglePlay,
                onNext = onNext,
                onSeekMs = onSeekMs,
                onVolumeChange = onVolumeChange,
                onSelectMode = onSelectMode,
                stageContent = stageContent
            )
        }
    }
}

// ==============================================================================
// ARCHITECTURE 3: EDGE-BLEED MECHANICAL DECK + FLOATING RIGHT RAIL (1000018314 / 1000018383 / 1000018047 / 1000017946!)
// ==============================================================================
@Composable
fun BounzeLayeredVerticalRailLayout(
    pal: DynamicNowPlayingPalette,
    isEdgeBleed: Boolean,
    track: TrackEntity,
    playback: PlaybackUiState,
    activeLyricLine: String,
    firstLyricFallback: String,
    onCollapse: () -> Unit,
    onOpenStageGrid: () -> Unit,
    onOpenTrackMenu: () -> Unit,
    onOpenSignalPath: () -> Unit,
    onOpenAudioOutput: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSelectMode: (String) -> Unit,
    stageContent: @Composable () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val (specSummary, qualityLbl) = remember(track.id, track.codec, track.sampleRateHz, track.bitDepth, track.bitrateKbps) {
        buildSpecAndQuality(track)
    }
    val lyricPreview = activeLyricLine.trim().ifBlank { firstLyricFallback }.ifBlank { "Just the groove for now" }
    val sourceSubtitle = track.album.takeIf { it.isNotBlank() && !it.equals(track.title, true) }
        ?: track.folderLabel.ifBlank { "Top songs" }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(pal.canvasTop, pal.canvasBottom)))
    ) {
        // LAYER 1: MASSIVE EDGE-TO-EDGE MECHANICAL HARDWARE STAGE (68% height!)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.68f)
                .then(if (isEdgeBleed) Modifier else Modifier.statusBarsPadding().padding(top = 14.dp, start = 10.dp, end = 10.dp))
        ) {
            stageContent()
            // Seamless bottom canvas feather so hardware integrates organically into lower deck
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(68.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, pal.canvasBottom.copy(alpha = 0.85f), pal.canvasBottom)))
            )
        }

        // Minimal top pill handle
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 8.dp)
                .width(38.dp)
                .height(4.5.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.38f))
                .clickable(onClick = onCollapse)
        )

        // LAYER 2: LOWER DECK + FLOATING RIGHT RAIL
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(end = 60.dp, bottom = 4.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(track.title, color = pal.accent, fontFamily = tokens.displayFont, fontSize = 26.sp, fontWeight = FontWeight.Black, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(track.artist, color = pal.mutedInk, fontFamily = tokens.bodyFont, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                        Text("Playing from $sourceSubtitle", color = pal.mutedInk.copy(alpha = 0.86f), fontFamily = tokens.bodyFont, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectMode("LYRICS") }
                            .padding(top = 4.dp)
                    ) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = pal.accent, modifier = Modifier.size(16.dp))
                        Text(
                            text = lyricPreview,
                            color = pal.primaryInk,
                            fontFamily = tokens.bodyFont,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                            softWrap = false,
                        )
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Open Lyrics", tint = pal.mutedInk, modifier = Modifier.size(18.dp))
                    }

                    BounzeCompactInlineScrubber(
                        positionMs = playback.positionMs,
                        durationMs = playback.durationMs,
                        compactMode = true,
                        accentColor = pal.accent,
                        mutedTint = pal.mutedInk,
                        onSeekMs = onSeekMs
                    )
                }

                BounzeFloatingRightControlRail(
                    pal = pal,
                    isFavorite = track.isFavorite,
                    isPlaying = playback.isPlaying,
                    onOpenStageGrid = onOpenStageGrid,
                    onOpenMore = onOpenTrackMenu,
                    onToggleFavorite = onToggleFavorite,
                    onPrev = onPrev,
                    onTogglePlay = onTogglePlay,
                    onNext = onNext,
                    modifier = Modifier.align(Alignment.BottomEnd)
                )
            }

            Text(
                text = specSummary,
                color = pal.mutedInk,
                fontFamily = tokens.bodyFont,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.CenterHorizontally).clickable(onClick = onOpenSignalPath),
                softWrap = false,
            )

            BounzeNeoBrutalVolumeBar(
                volume = playback.volume,
                onVolumeChange = onVolumeChange,
                accentColor = pal.accent,
                mutedTint = pal.mutedInk
            )

            BounzeScreenshotExactBottomFooter(
                qualityLabel = qualityLbl,
                accentTint = pal.accent,
                mutedTint = pal.mutedInk,
                onClickQuality = onOpenSignalPath,
                onOpenLyrics = { onSelectMode("LYRICS") },
                onOpenAudioOutput = onOpenAudioOutput,
                onOpenQueue = { onSelectMode("QUEUE") }
            )
        }
    }
}

// ==============================================================================
// ARCHITECTURE 2: FULL-BLEED COVER HERO + LARGE OPEN TRANSPORT (1000018046 / 1000018327!)
// ==============================================================================
@Composable
fun BounzeFullscreenHeroCoverLayout(
    pal: DynamicNowPlayingPalette,
    stageMode: String,
    track: TrackEntity,
    playback: PlaybackUiState,
    activeLyricLine: String,
    firstLyricFallback: String,
    onCollapse: () -> Unit,
    onOpenStageGrid: () -> Unit,
    onOpenTrackMenu: () -> Unit,
    onOpenSignalPath: () -> Unit,
    onOpenAudioOutput: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSelectMode: (String) -> Unit,
    stageContent: @Composable () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val (specSummary, qualityLbl) = remember(track.id, track.codec, track.sampleRateHz, track.bitDepth, track.bitrateKbps) {
        buildSpecAndQuality(track)
    }
    val lyricPreview = activeLyricLine.trim().ifBlank { firstLyricFallback }.ifBlank { "Tap for live lyrics" }
    val sourceSubtitle = track.album.takeIf { it.isNotBlank() && !it.equals(track.title, true) }
        ?: track.folderLabel.ifBlank { "Top songs" }

    val coverMotionUrl by produceState(initialValue = "", key1 = track.id, key2 = track.artist, key3 = track.album) {
        value = if (stageMode == "COVER") {
            runCatching {
                com.example.orng.online.BounzeRichMetadataAndArtEngine.fetchTrackAnimatedCoverUrl(
                    artistName = track.artist,
                    albumTitle = track.album,
                    trackTitle = track.title
                )
            }.getOrDefault("")
        } else ""
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(pal.canvasTop, pal.canvasBottom)))
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.56f)
        ) {
            if (stageMode == "COVER") {
                Box(modifier = Modifier.fillMaxSize().background(pal.canvasTop)) {
                    if (!track.artUri.isNullOrBlank()) {
                        AsyncImage(model = track.artUri, contentDescription = track.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                    if (coverMotionUrl.startsWith("http")) {
                        BounzeAnimatedCanvasPlayer(hlsUrl = coverMotionUrl, isPlaying = playback.isPlaying, modifier = Modifier.fillMaxSize())
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 10.dp)) {
                    stageContent()
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(150.dp)
                    .background(
                        Brush.verticalGradient(
                            0.00f to Color.Transparent,
                            0.48f to pal.canvasTop.copy(alpha = 0.58f),
                            0.85f to pal.canvasTop.copy(alpha = 0.94f),
                            1.00f to pal.canvasTop
                        )
                    )
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 8.dp)
                    .clickable(onClick = onCollapse)
            ) {
                Box(Modifier.width(38.dp).height(4.5.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.85f)))
                Text("Playing from $sourceSubtitle", color = Color.White, fontFamily = tokens.bodyFont, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        ) {
            Text(
                text = specSummary,
                color = pal.mutedInk,
                fontFamily = tokens.bodyFont,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.CenterHorizontally).clickable(onClick = onOpenSignalPath),
                softWrap = false,
            )

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(track.title, color = pal.accent, fontFamily = tokens.displayFont, fontSize = 24.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                    Text(track.artist, color = pal.mutedInk, fontFamily = tokens.bodyFont, fontSize = 17.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (track.isFavorite) pal.accent else pal.surfaceTint)
                        .border(1.2.dp, pal.surfaceBorder.copy(alpha = 0.6f), CircleShape)
                        .bouncyClick(onClick = onToggleFavorite)
                ) {
                    Icon(
                        imageVector = if (track.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = "Favorite",
                        tint = if (track.isFavorite) Color(0xFF111114) else pal.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(pal.surfaceTint)
                        .border(1.2.dp, pal.surfaceBorder.copy(alpha = 0.6f), CircleShape)
                        .bouncyClick(onClick = onOpenTrackMenu)
                ) {
                    Icon(Icons.Rounded.MoreHoriz, contentDescription = "More Options", tint = pal.accent, modifier = Modifier.size(20.dp))
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth().clickable { onSelectMode("LYRICS") }.padding(vertical = 2.dp)
            ) {
                Text(lyricPreview, color = pal.primaryInk, fontFamily = tokens.bodyFont, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false), softWrap = false)
                Icon(Icons.Rounded.ChevronRight, contentDescription = "Open Lyrics", tint = pal.mutedInk, modifier = Modifier.size(18.dp))
            }

            BounzeCompactInlineScrubber(
                positionMs = playback.positionMs,
                durationMs = playback.durationMs,
                centerQualityLabel = qualityLbl,
                onClickQuality = onOpenSignalPath,
                accentColor = pal.accent,
                mutedTint = pal.mutedInk,
                onSeekMs = onSeekMs
            )

            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(56.dp).clip(CircleShape).bouncyClick(onClick = onPrev)) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = pal.accent, modifier = Modifier.size(44.dp))
                }
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(68.dp).clip(CircleShape).bouncyClick(onClick = onTogglePlay)) {
                    Icon(if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Play/Pause", tint = pal.accent, modifier = Modifier.size(54.dp))
                }
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(56.dp).clip(CircleShape).bouncyClick(onClick = onNext)) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = pal.accent, modifier = Modifier.size(44.dp))
                }
            }

            BounzeNeoBrutalVolumeBar(volume = playback.volume, onVolumeChange = onVolumeChange, accentColor = pal.accent, mutedTint = pal.mutedInk)

            BounzeScreenshotExactBottomFooter(
                qualityLabel = null,
                accentTint = pal.accent,
                mutedTint = pal.mutedInk,
                onClickQuality = onOpenSignalPath,
                onOpenLyrics = { onSelectMode("LYRICS") },
                onOpenAudioOutput = onOpenAudioOutput,
                onOpenQueue = { onSelectMode("QUEUE") }
            )
        }
    }
}

// ==============================================================================
// ARCHITECTURE 1: CURVED ARC + GIANT KINETIC LYRICS + PRONUNCIATION LINE 2 + RIGHT RAIL (1000018048 / 1000017949!)
// ==============================================================================
@Composable
fun BounzeCurvedArcHeroLyricsLayout(
    pal: DynamicNowPlayingPalette,
    track: TrackEntity,
    playback: PlaybackUiState,
    activeLyricLine: String,
    activePronunciationLine: String = "",
    firstLyricFallback: String,
    activeLinePlan: TimedLyricLinePlan?,
    vocalSnap: LiveVocalSyncSnapshot,
    onCollapse: () -> Unit,
    onOpenStageGrid: () -> Unit,
    onOpenTrackMenu: () -> Unit,
    onOpenSignalPath: () -> Unit,
    onOpenAudioOutput: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSelectMode: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val safeDur = playback.durationMs.coerceAtLeast(1L)
    val progFrac = (playback.positionMs.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f)
    val (specSummary, qualityLbl) = remember(track.id, track.codec, track.sampleRateHz, track.bitDepth, track.bitrateKbps) {
        buildSpecAndQuality(track)
    }
    val heroLyricText = activeLyricLine.trim().ifBlank { firstLyricFallback }.ifBlank { "Instrumental" }
    val cleanPronLine = activePronunciationLine.trim().takeIf {
        it.isNotBlank() && !it.equals(heroLyricText, ignoreCase = true)
    }.orEmpty()
    val sourceSubtitle = track.album.takeIf { it.isNotBlank() && !it.equals(track.title, true) }
        ?: track.folderLabel.ifBlank { "Top songs" }

    val arcMotionUrl by produceState(initialValue = "", key1 = track.id, key2 = track.artist, key3 = track.album) {
        value = runCatching {
            com.example.orng.online.BounzeRichMetadataAndArtEngine.fetchTrackAnimatedCoverUrl(
                artistName = track.artist,
                albumTitle = track.album,
                trackTitle = track.title
            )
        }.getOrDefault("")
    }

    val arcClipShape = remember {
        GenericShape { size, _ ->
            val w = size.width
            val h = size.height
            moveTo(0f, 0f)
            lineTo(w, 0f)
            lineTo(w, h * 0.72f)
            quadraticTo(w * 0.56f, h * 0.99f, 0f, h * 0.96f)
            close()
        }
    }

    var arcWidthPx by remember { mutableFloatStateOf(1f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(pal.canvasTop, pal.canvasBottom)))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.43f)
                .onSizeChanged { arcWidthPx = it.width.coerceAtLeast(1).toFloat() }
                .pointerInput(safeDur) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        onSeekMs(((change.position.x / arcWidthPx).coerceIn(0f, 1f) * safeDur).toLong())
                    }
                }
        ) {
            Box(modifier = Modifier.fillMaxSize().clip(arcClipShape).background(pal.canvasTop)) {
                if (!track.artUri.isNullOrBlank()) {
                    AsyncImage(model = track.artUri, contentDescription = track.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
                if (arcMotionUrl.startsWith("http")) {
                    BounzeAnimatedCanvasPlayer(hlsUrl = arcMotionUrl, isPlaying = playback.isPlaying, modifier = Modifier.fillMaxSize())
                }
            }

            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val p0 = Offset(0f, h * 0.985f)
                val p1 = Offset(w * 0.56f, h * 1.015f)
                val p2 = Offset(w, h * 0.745f)

                val fullCurve = Path().apply { moveTo(p0.x, p0.y); quadraticTo(p1.x, p1.y, p2.x, p2.y) }
                drawPath(fullCurve, pal.accent.copy(alpha = 0.25f), style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round))

                val steps = 46
                val maxStep = (steps * progFrac).toInt().coerceAtLeast(1)
                val progPath = Path()
                for (i in 0..maxStep) {
                    val t = (i.toFloat() / steps.toFloat()).coerceAtMost(progFrac)
                    val inv = 1f - t
                    val x = inv * inv * p0.x + 2f * inv * t * p1.x + t * t * p2.x
                    val y = inv * inv * p0.y + 2f * inv * t * p1.y + t * t * p2.y
                    if (i == 0) progPath.moveTo(x, y) else progPath.lineTo(x, y)
                }
                drawPath(progPath, pal.accent, style = Stroke(width = 3.8.dp.toPx(), cap = StrokeCap.Round))
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 8.dp)
                    .width(38.dp)
                    .height(4.5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.85f))
                    .clickable(onClick = onCollapse)
            )

            Text(formatAdaptiveTime(playback.positionMs), color = pal.mutedInk, fontFamily = tokens.bodyFont, fontSize = 11.sp, fontWeight = FontWeight.Medium, modifier = Modifier.align(Alignment.BottomStart).padding(start = 10.dp))
            Text(formatAdaptiveTime(playback.durationMs), color = pal.mutedInk, fontFamily = tokens.bodyFont, fontSize = 11.sp, fontWeight = FontWeight.Medium, modifier = Modifier.align(Alignment.BottomEnd).padding(end = 10.dp, bottom = 44.dp))
        }

        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.57f)
                .padding(horizontal = 20.dp)
        ) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxSize().padding(end = 60.dp, top = 8.dp, bottom = 8.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clickable { onSelectMode("LYRICS") }
                    ) {
                        AnimatedContent(
                            targetState = heroLyricText,
                            transitionSpec = {
                                (fadeIn(tween(260)) + slideInVertically(tween(280)) { it / 3 })
                                    .togetherWith(fadeOut(tween(190)) + slideOutVertically(tween(210)) { -it / 3 })
                            },
                            label = "curved_arc_hero_lyric_glide"
                        ) { animatedText ->
                            if (activeLinePlan != null && animatedText == heroLyricText) {
                                VoiceSyncedSyllableLine(
                                    plan = activeLinePlan,
                                    fallbackText = animatedText,
                                    snapshot = vocalSnap,
                                    granularity = VoiceSyncGranularity.SYLLABLE,
                                    isActiveLine = true,
                                    isPassedLine = false,
                                    fontSize = 31.sp,
                                    activeColor = Color.White,
                                    sungColor = Color.White,
                                    upcomingColor = pal.mutedInk.copy(alpha = 0.45f),
                                    activePillBg = Color.Transparent,
                                    activePillInk = Color.White
                                )
                            } else {
                                Text(
                                    text = animatedText,
                                    color = Color.White,
                                    fontFamily = tokens.displayFont,
                                    fontSize = 31.sp,
                                    lineHeight = 37.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Live Pronunciation / Romanization Line right beneath Hero Lyrics (matching 1000018048.jpg!)
                        if (cleanPronLine.isNotBlank()) {
                            Text(
                                text = cleanPronLine,
                                color = pal.mutedInk,
                                fontFamily = tokens.bodyFont,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(track.title, color = pal.accent, fontFamily = tokens.displayFont, fontSize = 24.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                        Text(track.artist, color = pal.mutedInk, fontFamily = tokens.bodyFont, fontSize = 15.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                        Text("Playing from $sourceSubtitle", color = pal.mutedInk.copy(alpha = 0.85f), fontFamily = tokens.bodyFont, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                    }
                }

                BounzeFloatingRightControlRail(
                    pal = pal,
                    isFavorite = track.isFavorite,
                    isPlaying = playback.isPlaying,
                    onOpenStageGrid = onOpenStageGrid,
                    onOpenMore = onOpenTrackMenu,
                    onToggleFavorite = onToggleFavorite,
                    onPrev = onPrev,
                    onTogglePlay = onTogglePlay,
                    onNext = onNext,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = 6.dp)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Text(specSummary, color = pal.mutedInk, fontFamily = tokens.bodyFont, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.clickable(onClick = onOpenSignalPath), softWrap = false)
                BounzeNeoBrutalVolumeBar(volume = playback.volume, onVolumeChange = onVolumeChange, accentColor = pal.accent, mutedTint = pal.mutedInk)
                BounzeScreenshotExactBottomFooter(
                    qualityLabel = qualityLbl,
                    accentTint = pal.accent,
                    mutedTint = pal.mutedInk,
                    onClickQuality = onOpenSignalPath,
                    onOpenLyrics = { onSelectMode("LYRICS") },
                    onOpenAudioOutput = onOpenAudioOutput,
                    onOpenQueue = { onSelectMode("QUEUE") }
                )
            }
        }
    }
}

// ==============================================================================
// ARCHITECTURE 4: CINEMA LIVE-VISUALIZER STAGE (68% Live Reactive Audio Canvas + Minimal Floating Controls)
// ==============================================================================
@Composable
fun BounzeCinemaVisualizerStageLayout(
    pal: DynamicNowPlayingPalette,
    track: TrackEntity,
    playback: PlaybackUiState,
    activeLyricLine: String,
    onCollapse: () -> Unit,
    onOpenStageGrid: () -> Unit,
    onOpenTrackMenu: () -> Unit,
    onOpenSignalPath: () -> Unit,
    onOpenAudioOutput: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSelectMode: (String) -> Unit,
    stageContent: @Composable () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val (_, qualityLbl) = remember(track.id, track.codec, track.sampleRateHz, track.bitDepth, track.bitrateKbps) { buildSpecAndQuality(track) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(pal.canvasTop, pal.canvasBottom)))
            .statusBarsPadding()
    ) {
        // Minimal top handle + Layout Switcher button
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Box(Modifier.width(34.dp).height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.45f)).clickable(onClick = onCollapse))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(34.dp).clip(CircleShape).background(pal.surfaceTint).bouncyClick(onClick = onOpenStageGrid)
            ) {
                Icon(Icons.Rounded.GridView, contentDescription = "Layouts", tint = pal.accent, modifier = Modifier.size(17.dp))
            }
        }

        // Fullscreen 68% Live Audio-Reactive Visualizer Stage
        Box(modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 10.dp)) {
            stageContent()
        }

        // Sleek Compact Cinema Lower Console
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(track.title, color = pal.accent, fontFamily = tokens.displayFont, fontSize = 20.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                    Text(if (activeLyricLine.isNotBlank()) activeLyricLine else track.artist, color = pal.mutedInk, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                }
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(36.dp).clip(CircleShape).background(pal.surfaceTint).bouncyClick(onClick = onPrev)) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = pal.accent, modifier = Modifier.size(20.dp))
                }
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(44.dp).clip(CircleShape).background(pal.accent).bouncyClick(onClick = onTogglePlay)) {
                    Icon(if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Play/Pause", tint = Color(0xFF111114), modifier = Modifier.size(24.dp))
                }
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(36.dp).clip(CircleShape).background(pal.surfaceTint).bouncyClick(onClick = onNext)) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = pal.accent, modifier = Modifier.size(20.dp))
                }
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(36.dp).clip(CircleShape).background(pal.surfaceTint).bouncyClick(onClick = onOpenTrackMenu)) {
                    Icon(Icons.Rounded.MoreHoriz, contentDescription = "More", tint = pal.accent, modifier = Modifier.size(19.dp))
                }
            }

            BounzeCompactInlineScrubber(
                positionMs = playback.positionMs,
                durationMs = playback.durationMs,
                centerQualityLabel = qualityLbl,
                onClickQuality = onOpenSignalPath,
                accentColor = pal.accent,
                mutedTint = pal.mutedInk,
                onSeekMs = onSeekMs
            )

            BounzeScreenshotExactBottomFooter(
                qualityLabel = null,
                accentTint = pal.accent,
                mutedTint = pal.mutedInk,
                onClickQuality = onOpenSignalPath,
                onOpenLyrics = { onSelectMode("LYRICS") },
                onOpenAudioOutput = onOpenAudioOutput,
                onOpenQueue = { onSelectMode("QUEUE") }
            )
        }
    }
}

// ==============================================================================
// ARCHITECTURE 6: IMMERSIVE STUDIO CONSOLE & GALLERY COLLECTIBLE DECK
//                 (Distinct Balanced Studio Layout for Radio, Boombox, Drum Pad, CRT, DMG, VU,
//                  DJ, Jukebox, Posters, Photocard, Polaroid, 40 Art Boards, Book, Coverflow, Y2K!)
// ==============================================================================
@Composable
fun BounzeStudioConsoleAndGalleryLayout(
    pal: DynamicNowPlayingPalette,
    track: TrackEntity,
    playback: PlaybackUiState,
    activeLyricLine: String,
    firstLyricFallback: String,
    onCollapse: () -> Unit,
    onOpenStageGrid: () -> Unit,
    onOpenTrackMenu: () -> Unit,
    onOpenSignalPath: () -> Unit,
    onOpenAudioOutput: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSelectMode: (String) -> Unit,
    stageContent: @Composable () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val (specSummary, qualityLbl) = remember(track.id, track.codec, track.sampleRateHz, track.bitDepth, track.bitrateKbps) {
        buildSpecAndQuality(track)
    }
    val lyricPreview = activeLyricLine.trim().ifBlank { firstLyricFallback }.ifBlank { "Tap for live lyrics" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(pal.canvasTop, pal.canvasBottom)))
            .statusBarsPadding()
    ) {
        // Minimal editorial top bar styled in active BOUNZE! theme
        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(38.dp)
                    .height(4.5.dp)
                    .clip(CircleShape)
                    .background(pal.mutedInk.copy(alpha = 0.45f))
                    .clickable(onClick = onCollapse)
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(pal.surfaceTint)
                    .border(1.8.dp, pal.surfaceBorder, CircleShape)
                    .bouncyClick(onClick = onOpenStageGrid)
            ) {
                Icon(Icons.Rounded.GridView, contentDescription = "Switch Layout", tint = pal.primaryInk, modifier = Modifier.size(18.dp))
            }
        }

        // Spacious 60% Full-Width Interactive Stage Canvas (zero inner cropping!)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 10.dp)
        ) {
            stageContent()
        }

        // Balanced Clean Studio Lower Deck (distinct from both Cover & Right-Rail layouts!)
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(top = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(track.title, color = pal.accent, fontFamily = tokens.displayFont, fontSize = 22.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                    Text(track.artist, color = pal.mutedInk, fontFamily = tokens.bodyFont, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (track.isFavorite) tokens.palette.accent else pal.surfaceTint)
                        .border(1.8.dp, pal.surfaceBorder, CircleShape)
                        .bouncyClick(onClick = onToggleFavorite)
                ) {
                    Icon(
                        if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (track.isFavorite) tokens.palette.onAccent else pal.primaryInk,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(pal.surfaceTint)
                        .border(1.8.dp, pal.surfaceBorder, CircleShape)
                        .bouncyClick(onClick = onOpenTrackMenu)
                ) {
                    Icon(Icons.Rounded.MoreHoriz, contentDescription = "More", tint = pal.primaryInk, modifier = Modifier.size(20.dp))
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth().clickable { onSelectMode("LYRICS") }
            ) {
                Text(lyricPreview, color = pal.primaryInk, fontFamily = tokens.bodyFont, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false), softWrap = false)
                Icon(Icons.Rounded.ChevronRight, contentDescription = "Lyrics", tint = pal.mutedInk, modifier = Modifier.size(17.dp))
            }

            BounzeCompactInlineScrubber(
                positionMs = playback.positionMs,
                durationMs = playback.durationMs,
                centerQualityLabel = qualityLbl,
                onClickQuality = onOpenSignalPath,
                accentColor = pal.accent,
                mutedTint = pal.mutedInk,
                onSeekMs = onSeekMs
            )

            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(50.dp).clip(CircleShape).bouncyClick(onClick = onPrev)) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = pal.accent, modifier = Modifier.size(36.dp))
                }
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(62.dp).clip(CircleShape).background(pal.accent).bouncyClick(onClick = onTogglePlay)) {
                    Icon(if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Play/Pause", tint = Color(0xFF111114), modifier = Modifier.size(36.dp))
                }
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(50.dp).clip(CircleShape).bouncyClick(onClick = onNext)) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = pal.accent, modifier = Modifier.size(36.dp))
                }
            }

            Text(specSummary, color = pal.mutedInk, fontFamily = tokens.bodyFont, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.align(Alignment.CenterHorizontally).clickable(onClick = onOpenSignalPath), softWrap = false)

            BounzeNeoBrutalVolumeBar(volume = playback.volume, onVolumeChange = onVolumeChange, accentColor = pal.accent, mutedTint = pal.mutedInk)

            BounzeScreenshotExactBottomFooter(
                qualityLabel = null,
                accentTint = pal.accent,
                mutedTint = pal.mutedInk,
                onClickQuality = onOpenSignalPath,
                onOpenLyrics = { onSelectMode("LYRICS") },
                onOpenAudioOutput = onOpenAudioOutput,
                onOpenQueue = { onSelectMode("QUEUE") }
            )
        }
    }
}

/**
 * ARCHITECTURE 6: EDITORIAL PRINT & ART GALLERY LAYOUT
 * Designed specifically for Swiss Poster, Bauhaus Grid, Risograph Print, Zine Spread, Photobook & Art Boards.
 * Features centered architectural gallery plaque, hairline progress rail, and capsule transport bar.
 */
@Composable
fun BounzeEditorialGalleryPrintLayout(
    pal: DynamicNowPlayingPalette,
    track: TrackEntity,
    playback: PlaybackUiState,
    activeLyricLine: String,
    firstLyricFallback: String,
    onCollapse: () -> Unit,
    onOpenStageGrid: () -> Unit,
    onOpenTrackMenu: () -> Unit,
    onOpenSignalPath: () -> Unit,
    onOpenAudioOutput: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSelectMode: (String) -> Unit,
    stageContent: @Composable () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val (_, qualityLbl) = remember(track.id, track.codec, track.sampleRateHz, track.bitDepth, track.bitrateKbps) {
        buildSpecAndQuality(track)
    }
    val lyricPreview = activeLyricLine.trim().ifBlank { firstLyricFallback }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(pal.canvasTop, pal.canvasBottom)))
            .statusBarsPadding()
            .padding(horizontal = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(34.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(pal.mutedInk.copy(alpha = 0.45f))
                    .clickable(onClick = onCollapse)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(pal.surfaceTint)
                        .border(1.5.dp, pal.surfaceBorder, RoundedCornerShape(10.dp))
                        .bouncyClick(onClick = onOpenStageGrid)
                ) {
                    Icon(Icons.Rounded.GridView, contentDescription = "Layouts", tint = pal.primaryInk, modifier = Modifier.size(17.dp))
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(pal.surfaceTint)
                        .border(1.5.dp, pal.surfaceBorder, RoundedCornerShape(10.dp))
                        .bouncyClick(onClick = onOpenTrackMenu)
                ) {
                    Icon(Icons.Rounded.MoreHoriz, contentDescription = "Options", tint = pal.primaryInk, modifier = Modifier.size(18.dp))
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 4.dp)
        ) {
            stageContent()
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Text(
                text = track.title,
                color = pal.primaryInk,
                fontFamily = tokens.displayFont,
                fontSize = 21.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
            Text(
                text = "${track.artist}${if (track.album.isNotBlank()) " · ${track.album}" else ""}",
                color = pal.mutedInk,
                fontFamily = tokens.bodyFont,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
            if (lyricPreview.isNotBlank()) {
                Text(
                    text = lyricPreview,
                    color = pal.accent,
                    fontFamily = tokens.bodyFont,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable { onSelectMode("LYRICS") },
                    softWrap = false,
                )
            }
            BounzeCompactInlineScrubber(
                positionMs = playback.positionMs,
                durationMs = playback.durationMs,
                centerQualityLabel = qualityLbl,
                onClickQuality = onOpenSignalPath,
                accentColor = pal.accent,
                mutedTint = pal.mutedInk,
                onSeekMs = onSeekMs
            )

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(pal.surfaceTint)
                    .border(1.6.dp, pal.surfaceBorder, RoundedCornerShape(22.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(38.dp).clip(CircleShape).bouncyClick(onClick = onToggleFavorite)) {
                    Icon(
                        if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (track.isFavorite) Color(0xFFFF4D8D) else pal.primaryInk,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(42.dp).clip(CircleShape).bouncyClick(onClick = onPrev)) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Prev", tint = pal.primaryInk, modifier = Modifier.size(28.dp))
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(pal.accent)
                        .bouncyClick(onClick = onTogglePlay)
                ) {
                    Icon(
                        if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = Color(0xFF111114),
                        modifier = Modifier.size(30.dp)
                    )
                }
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(42.dp).clip(CircleShape).bouncyClick(onClick = onNext)) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = pal.primaryInk, modifier = Modifier.size(28.dp))
                }
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(38.dp).clip(CircleShape).bouncyClick { onSelectMode("QUEUE") }) {
                    Icon(Icons.Rounded.QueueMusic, contentDescription = "Queue", tint = pal.primaryInk, modifier = Modifier.size(20.dp))
                }
            }

            BounzeScreenshotExactBottomFooter(
                qualityLabel = null,
                accentTint = pal.accent,
                mutedTint = pal.mutedInk,
                onClickQuality = onOpenSignalPath,
                onOpenLyrics = { onSelectMode("LYRICS") },
                onOpenAudioOutput = onOpenAudioOutput,
                onOpenQueue = { onSelectMode("QUEUE") }
            )
        }
    }
}

/**
 * ARCHITECTURE 7: COLLECTIBLE SHOWCASE LAYOUT
 * Ultra-spacious showcase tailored for 3D Holographic Photocard & Instant Polaroid Film,
 * giving maximum tilt/flip room with a sleek floating lower collector console.
 */
@Composable
fun BounzeCollectibleShowcaseLayout(
    pal: DynamicNowPlayingPalette,
    track: TrackEntity,
    playback: PlaybackUiState,
    activeLyricLine: String,
    firstLyricFallback: String,
    onCollapse: () -> Unit,
    onOpenStageGrid: () -> Unit,
    onOpenTrackMenu: () -> Unit,
    onOpenSignalPath: () -> Unit,
    onOpenAudioOutput: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onSelectMode: (String) -> Unit,
    stageContent: @Composable () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val (specSummary, qualityLbl) = remember(track.id, track.codec, track.sampleRateHz, track.bitDepth, track.bitrateKbps) {
        buildSpecAndQuality(track)
    }
    val lyricLine = activeLyricLine.trim().ifBlank { firstLyricFallback }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(pal.canvasTop, pal.canvasBottom)))
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "DRAG TO TILT · TAP TO FLIP",
                color = pal.mutedInk,
                fontFamily = tokens.monoFont,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable(onClick = onCollapse)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(pal.surfaceTint)
                        .border(1.4.dp, pal.surfaceBorder, CircleShape)
                        .bouncyClick(onClick = onOpenStageGrid)
                ) {
                    Icon(Icons.Rounded.GridView, contentDescription = "Layouts", tint = pal.primaryInk, modifier = Modifier.size(16.dp))
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(pal.surfaceTint)
                        .border(1.4.dp, pal.surfaceBorder, CircleShape)
                        .bouncyClick(onClick = onOpenTrackMenu)
                ) {
                    Icon(Icons.Rounded.MoreHoriz, contentDescription = "More", tint = pal.primaryInk, modifier = Modifier.size(17.dp))
                }
            }
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 4.dp)
        ) {
            stageContent()
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(9.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(pal.surfaceTint.copy(alpha = 0.92f))
                .border(1.5.dp, pal.surfaceBorder, RoundedCornerShape(24.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(track.title, color = pal.primaryInk, fontFamily = tokens.displayFont, fontSize = 19.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                    Text(track.artist, color = pal.mutedInk, fontFamily = tokens.bodyFont, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (track.isFavorite) pal.accent else pal.canvasBottom.copy(alpha = 0.45f))
                        .bouncyClick(onClick = onToggleFavorite)
                ) {
                    Icon(
                        if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (track.isFavorite) Color(0xFF111114) else pal.primaryInk,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (lyricLine.isNotBlank()) {
                Text(
                    text = lyricLine,
                    color = pal.accent,
                    fontFamily = tokens.bodyFont,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable { onSelectMode("LYRICS") },
                    softWrap = false,
                )
            }

            BounzeCompactInlineScrubber(
                positionMs = playback.positionMs,
                durationMs = playback.durationMs,
                centerQualityLabel = qualityLbl,
                onClickQuality = onOpenSignalPath,
                accentColor = pal.accent,
                mutedTint = pal.mutedInk,
                onSeekMs = onSeekMs
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(44.dp).clip(CircleShape).bouncyClick(onClick = onPrev)) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = pal.primaryInk, modifier = Modifier.size(30.dp))
                }
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(56.dp).clip(CircleShape).background(pal.accent).bouncyClick(onClick = onTogglePlay)) {
                    Icon(if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Play/Pause", tint = Color(0xFF111114), modifier = Modifier.size(32.dp))
                }
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(44.dp).clip(CircleShape).bouncyClick(onClick = onNext)) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = pal.primaryInk, modifier = Modifier.size(30.dp))
                }
            }
            Text(
                text = specSummary,
                color = pal.mutedInk,
                fontFamily = tokens.monoFont,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.CenterHorizontally).clickable(onClick = onOpenSignalPath),
                softWrap = false,
            )
        }

        BounzeScreenshotExactBottomFooter(
            qualityLabel = null,
            accentTint = pal.accent,
            mutedTint = pal.mutedInk,
            onClickQuality = onOpenSignalPath,
            onOpenLyrics = { onSelectMode("LYRICS") },
            onOpenAudioOutput = onOpenAudioOutput,
            onOpenQueue = { onSelectMode("QUEUE") }
        )
    }
}

@Composable
fun BounzeQueueMiniNowPlayingHeader(
    track: TrackEntity?,
    onBackToDeck: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenTrackMenu: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    if (track == null) return
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(14.dp)).background(tokens.palette.surface).clickable(onClick = onBackToDeck).padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        GenerativeAlbumCover(track = track, size = 44.dp, cornerRadius = 9.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(track.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 14.5.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
            Text(track.artist, color = tokens.palette.inkMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
        }
    }
}

@Composable
fun BounzeQueuePersistentTransportDeck(
    playback: PlaybackUiState,
    activeLyricLine: String,
    isShuffleOn: Boolean,
    repeatMode: RepeatModeState,
    onOpenLyrics: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onCycleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onBackToDeck: () -> Unit
) {
    BounzeNeoBrutalVolumeBar(volume = playback.volume, onVolumeChange = onVolumeChange)
}

/**
 * Dedicated 2-Pane Compact Landscape Now Playing Shell for Phones, Foldables, DAPs & HiBy Screens.
 * Left pane preserves any of the 34+ fullscreen stages with zero squishing; right pane presents
 * crisp high-contrast title/artist, live tappable synced lyric bar, scrubber, transport & dock.
 */
@Composable
fun BounzeCompactLandscapeNowPlayingShell(
    pal: DynamicNowPlayingPalette,
    track: TrackEntity,
    playback: PlaybackUiState,
    activeLyricLine: String,
    firstLyricFallback: String,
    onCollapse: () -> Unit,
    onOpenStageGrid: () -> Unit,
    onOpenTrackMenu: () -> Unit,
    onOpenSignalPath: () -> Unit,
    onOpenAudioOutput: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onSelectMode: (String) -> Unit,
    stageContent: @Composable () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val (_, qualityLbl) = remember(track.id, track.codec, track.sampleRateHz, track.bitDepth, track.bitrateKbps) {
        buildSpecAndQuality(track)
    }
    val lyricPreview = activeLyricLine.trim().ifBlank { firstLyricFallback }.ifBlank { "Tap to open live synced lyrics" }

    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.horizontalGradient(listOf(pal.canvasTop, pal.canvasBottom)))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // Left Pane: Full active visual stage (45% width)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(0.45f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(20.dp))
                .border(2.dp, pal.accent.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
        ) {
            stageContent()
        }

        // Right Pane: Editorial Track Info + Live Lyric Strip + Scrubber + Transport + Dock (55% width)
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .weight(0.55f)
                .fillMaxHeight()
                .padding(vertical = 2.dp)
        ) {
            // Top utility strip (no distracting left pill over artwork)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        color = pal.primaryInk,
                        fontFamily = tokens.displayFont,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                    Text(
                        text = track.artist,
                        color = pal.mutedInk,
                        fontFamily = tokens.bodyFont,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(pal.surfaceTint)
                            .border(1.5.dp, pal.accent.copy(alpha = 0.5f), CircleShape)
                            .bouncyClick(onClick = onOpenStageGrid)
                    ) {
                        Icon(Icons.Rounded.GridView, contentDescription = "Stage Layout", tint = pal.primaryInk, modifier = Modifier.size(17.dp))
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(pal.surfaceTint)
                            .border(1.5.dp, pal.accent.copy(alpha = 0.5f), CircleShape)
                            .bouncyClick(onClick = onToggleFavorite)
                    ) {
                        Icon(
                            imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (track.isFavorite) Color(0xFFFF48B0) else pal.primaryInk,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(pal.surfaceTint)
                            .border(1.5.dp, pal.accent.copy(alpha = 0.5f), CircleShape)
                            .bouncyClick(onClick = onOpenTrackMenu)
                    ) {
                        Icon(Icons.Rounded.MoreHoriz, contentDescription = "More", tint = pal.primaryInk, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Live tappable lyric strip
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(pal.surfaceTint)
                    .border(1.5.dp, pal.accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .clickable { onSelectMode("LYRICS") }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Rounded.Lyrics, contentDescription = null, tint = pal.accent, modifier = Modifier.size(16.dp))
                Text(
                    text = lyricPreview,
                    color = pal.primaryInk,
                    fontFamily = tokens.displayFont,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                    softWrap = false,
                )
            }

            // Scrubber
            BounzeCompactInlineScrubber(
                positionMs = playback.positionMs,
                durationMs = playback.durationMs,
                centerQualityLabel = qualityLbl,
                onClickQuality = onOpenSignalPath,
                compactMode = false,
                accentColor = pal.accent,
                mutedTint = pal.mutedInk,
                onSeekMs = onSeekMs
            )

            // Transport + Footer Icons combined cleanly
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(42.dp).clip(CircleShape).bouncyClick(onClick = onPrev)) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = pal.primaryInk, modifier = Modifier.size(30.dp))
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(pal.accent)
                            .border(2.dp, Color(0xFF111114), CircleShape)
                            .bouncyClick(onClick = onTogglePlay)
                    ) {
                        Icon(
                            imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = Color(0xFF111114),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(42.dp).clip(CircleShape).bouncyClick(onClick = onNext)) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = pal.primaryInk, modifier = Modifier.size(30.dp))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(36.dp).clip(CircleShape).background(pal.surfaceTint).clickable { onSelectMode("LYRICS") }) {
                        Icon(Icons.Rounded.Lyrics, contentDescription = "Lyrics", tint = pal.accent, modifier = Modifier.size(18.dp))
                    }
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(36.dp).clip(CircleShape).background(pal.surfaceTint).clickable(onClick = onOpenAudioOutput)) {
                        Icon(Icons.Rounded.Headphones, contentDescription = "Audio Output", tint = pal.primaryInk, modifier = Modifier.size(18.dp))
                    }
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(36.dp).clip(CircleShape).background(pal.surfaceTint).clickable { onSelectMode("QUEUE") }) {
                        Icon(Icons.Rounded.QueueMusic, contentDescription = "Queue", tint = pal.primaryInk, modifier = Modifier.size(18.dp))
                    }
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(36.dp).clip(CircleShape).background(pal.surfaceTint).clickable(onClick = onCollapse)) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Minimize", tint = pal.mutedInk, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}
