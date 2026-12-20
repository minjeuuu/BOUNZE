package com.example.bounze.ui.stages

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

enum class VinylPressingFinish {
    PICTURE_DISC,
    SHIMMER,
    METALLIC,
    GLITTER,
    PINWHEEL,
    TRI_COLOR
}

enum class RechordStageLayout {
    OVERSIZED_VINYL,
    FULL_BLEED_LP_PHOTO,
    CURVED_ARC_LYRICS
}

@Immutable
data class RechordStageUiState(
    val title: String,
    val artist: String,
    val playingFromLabel: String = "",
    val coverModel: Any? = null,
    val isPlaying: Boolean = false,
    val isLiked: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 1L,
    val activeLyricLine: String = "",
    val nextLyricLine: String = "",
    val romanizationLine: String = "",
    val codec: String = "FLAC",
    val bitDepth: Int = 24,
    val sampleRateKhz: Float = 96.0f,
    val bitrateKbps: Int = 0,
    val channelLabel: String = "Stereo",
    val isHiRes: Boolean = false,
    val isLossless: Boolean = true,
    val outputDeviceName: String = "Phone Speaker",
    val isWiredOrUsbOutput: Boolean = false,
    val hideVolumeBar: Boolean = true,
    val volumeFraction: Float = 0.7f,
    val pressingFinish: VinylPressingFinish = VinylPressingFinish.PICTURE_DISC,
    val useBrutalistChrome: Boolean = true,
    val dominantBackgroundColor: Color = Color(0xFF211B1D),
    val accentColor: Color = Color(0xFFC8FF2E)
) {
    val progressFraction: Float
        get() = if (durationMs <= 0L) 0f else (currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
}

@Immutable
data class RechordStageCallbacks(
    val onTogglePlayPause: () -> Unit = {},
    val onPrevious: () -> Unit = {},
    val onNext: () -> Unit = {},
    val onSeekToMs: (Long) -> Unit = {},
    val onToggleLike: () -> Unit = {},
    val onOpenOverflowMenu: () -> Unit = {},
    val onToggleOrientationOrStage: () -> Unit = {},
    val onOpenLyrics: () -> Unit = {},
    val onOpenOutputPicker: () -> Unit = {},
    val onOpenQueue: () -> Unit = {},
    val onOpenAudioPipeline: () -> Unit = {},
    val onVolumeChange: (Float) -> Unit = {},
    val onLongPressStage: () -> Unit = {}
)

object RechordStagePaletteGuard {

    val InkBlack = Color(0xFF111114)
    val PaperWhite = Color(0xFFFAF9F6)

    fun contrastRatio(fg: Color, bg: Color): Float {
        val l1 = fg.luminance()
        val l2 = bg.luminance()
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    fun readableTextOn(bg: Color): Color =
        if (contrastRatio(PaperWhite, bg) >= contrastRatio(InkBlack, bg)) PaperWhite else InkBlack

    fun mutedTextOn(bg: Color): Color =
        readableTextOn(bg).copy(alpha = 0.72f)

    fun deepBackdropFrom(source: Color): Color {
        val r = (source.red * 0.34f).coerceIn(0.06f, 0.28f)
        val g = (source.green * 0.34f).coerceIn(0.06f, 0.28f)
        val b = (source.blue * 0.34f).coerceIn(0.07f, 0.30f)
        return Color(r, g, b, 1f)
    }

    fun safeAccentOn(accent: Color, bg: Color): Color {
        if (contrastRatio(accent, bg) >= 3.2f) return accent
        val target = readableTextOn(bg)
        return Color(
            red = (accent.red * 0.55f + target.red * 0.45f).coerceIn(0f, 1f),
            green = (accent.green * 0.55f + target.green * 0.45f).coerceIn(0f, 1f),
            blue = (accent.blue * 0.55f + target.blue * 0.45f).coerceIn(0f, 1f),
            alpha = 1f
        )
    }

    fun formatDuration(ms: Long): String {
        val totalSec = (ms.coerceAtLeast(0L) / 1000L)
        val minutes = totalSec / 60L
        val seconds = totalSec % 60L
        return if (seconds < 10L) "$minutes:0$seconds" else "$minutes:$seconds"
    }

    fun formatRemaining(currentMs: Long, durationMs: Long): String {
        val rem = (durationMs - currentMs).coerceAtLeast(0L)
        return "-${formatDuration(rem)}"
    }
}

@Composable
fun RechordCircleControlButton(
    onClick: () -> Unit,
    containerColor: Color,
    borderColor: Color,
    useBrutalistChrome: Boolean,
    size: Dp = 48.dp,
    content: @Composable () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Box(modifier = Modifier.size(if (useBrutalistChrome) size + 3.dp else size)) {
        if (useBrutalistChrome) {
            Box(
                modifier = Modifier
                    .size(size)
                    .offset(x = 2.5.dp, y = 2.5.dp)
                    .clip(CircleShape)
                    .background(RechordStagePaletteGuard.InkBlack.copy(alpha = 0.85f))
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(containerColor)
                .then(
                    if (useBrutalistChrome) {
                        Modifier.border(2.dp, borderColor, CircleShape)
                    } else {
                        Modifier.border(1.dp, borderColor.copy(alpha = 0.16f), CircleShape)
                    }
                )
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = onClick
                )
        ) {
            content()
        }
    }
}

@Composable
fun VectorDotSeparator(color: Color, size: Dp = 3.5.dp) {
    Canvas(modifier = Modifier.size(size)) {
        drawCircle(color = color, radius = this.size.minDimension / 2f)
    }
}

@Composable
fun VectorPlayIcon(tint: Color, size: Dp = 22.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.24f, h * 0.15f)
            lineTo(w * 0.86f, h * 0.50f)
            lineTo(w * 0.24f, h * 0.85f)
            close()
        }
        drawPath(path, color = tint)
    }
}

@Composable
fun VectorPauseIcon(tint: Color, size: Dp = 22.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val barW = w * 0.24f
        val barH = h * 0.68f
        val top = h * 0.16f
        val rad = CornerRadius(w * 0.08f, w * 0.08f)
        drawRoundRect(tint, Offset(w * 0.20f, top), Size(barW, barH), rad)
        drawRoundRect(tint, Offset(w * 0.56f, top), Size(barW, barH), rad)
    }
}

@Composable
fun VectorSkipPrevIcon(tint: Color, size: Dp = 22.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val p1 = Path().apply {
            moveTo(w * 0.50f, h * 0.22f)
            lineTo(w * 0.14f, h * 0.50f)
            lineTo(w * 0.50f, h * 0.78f)
            close()
        }
        val p2 = Path().apply {
            moveTo(w * 0.86f, h * 0.22f)
            lineTo(w * 0.50f, h * 0.50f)
            lineTo(w * 0.86f, h * 0.78f)
            close()
        }
        drawPath(p1, color = tint)
        drawPath(p2, color = tint)
    }
}

@Composable
fun VectorSkipNextIcon(tint: Color, size: Dp = 22.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val p1 = Path().apply {
            moveTo(w * 0.14f, h * 0.22f)
            lineTo(w * 0.50f, h * 0.50f)
            lineTo(w * 0.14f, h * 0.78f)
            close()
        }
        val p2 = Path().apply {
            moveTo(w * 0.50f, h * 0.22f)
            lineTo(w * 0.86f, h * 0.50f)
            lineTo(w * 0.50f, h * 0.78f)
            close()
        }
        drawPath(p1, color = tint)
        drawPath(p2, color = tint)
    }
}

@Composable
fun VectorHeartIcon(tint: Color, filled: Boolean, size: Dp = 21.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.50f, h * 0.84f)
            cubicTo(w * 0.14f, h * 0.60f, w * 0.08f, h * 0.28f, w * 0.30f, h * 0.18f)
            cubicTo(w * 0.42f, h * 0.13f, w * 0.50f, h * 0.24f, w * 0.50f, h * 0.30f)
            cubicTo(w * 0.50f, h * 0.24f, w * 0.58f, h * 0.13f, w * 0.70f, h * 0.18f)
            cubicTo(w * 0.92f, h * 0.28f, w * 0.86f, h * 0.60f, w * 0.50f, h * 0.84f)
            close()
        }
        if (filled) {
            drawPath(path, color = tint)
        } else {
            drawPath(path, color = tint, style = Stroke(width = w * 0.10f, join = StrokeJoin.Round))
        }
    }
}

@Composable
fun VectorStarIcon(tint: Color, filled: Boolean, size: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val outerR = this.size.minDimension * 0.42f
        val innerR = outerR * 0.45f
        val path = Path()
        for (i in 0 until 10) {
            val angle = Math.toRadians((-90.0 + i * 36.0))
            val r = if (i % 2 == 0) outerR else innerR
            val x = cx + (r * cos(angle)).toFloat()
            val y = cy + (r * sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        if (filled) {
            drawPath(path, color = tint)
        } else {
            drawPath(path, color = tint, style = Stroke(width = this.size.minDimension * 0.09f, join = StrokeJoin.Round))
        }
    }
}

@Composable
fun VectorMoreDotsIcon(tint: Color, size: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val cy = this.size.height / 2f
        val r = this.size.minDimension * 0.095f
        drawCircle(tint, r, Offset(this.size.width * 0.24f, cy))
        drawCircle(tint, r, Offset(this.size.width * 0.50f, cy))
        drawCircle(tint, r, Offset(this.size.width * 0.76f, cy))
    }
}

@Composable
fun VectorOrientationIcon(tint: Color, size: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val rectPath = Path().apply {
            moveTo(w * 0.48f, h * 0.16f)
            lineTo(w * 0.84f, h * 0.52f)
            lineTo(w * 0.52f, h * 0.84f)
            lineTo(w * 0.16f, h * 0.48f)
            close()
        }
        drawPath(rectPath, color = tint, style = stroke)
        drawArc(
            color = tint,
            startAngle = -140f,
            sweepAngle = 55f,
            useCenter = false,
            topLeft = Offset(w * 0.08f, h * 0.08f),
            size = Size(w * 0.84f, h * 0.84f),
            style = stroke
        )
        drawArc(
            color = tint,
            startAngle = 40f,
            sweepAngle = 55f,
            useCenter = false,
            topLeft = Offset(w * 0.08f, h * 0.08f),
            size = Size(w * 0.84f, h * 0.84f),
            style = stroke
        )
    }
}

@Composable
fun VectorMusicNoteIcon(tint: Color, size: Dp = 16.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.11f
        drawCircle(tint, w * 0.15f, Offset(w * 0.25f, h * 0.76f))
        drawCircle(tint, w * 0.15f, Offset(w * 0.72f, h * 0.68f))
        drawLine(tint, Offset(w * 0.36f, h * 0.74f), Offset(w * 0.36f, h * 0.22f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.83f, h * 0.66f), Offset(w * 0.83f, h * 0.16f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.36f, h * 0.22f), Offset(w * 0.83f, h * 0.16f), stroke * 1.3f, StrokeCap.Round)
    }
}

@Composable
fun VectorLosslessWaveIcon(tint: Color, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.06f, h * 0.56f)
            cubicTo(w * 0.16f, h * 0.15f, w * 0.26f, h * 0.85f, w * 0.38f, h * 0.50f)
            cubicTo(w * 0.48f, h * 0.14f, w * 0.58f, h * 0.86f, w * 0.70f, h * 0.50f)
            cubicTo(w * 0.80f, h * 0.22f, w * 0.88f, h * 0.74f, w * 0.96f, h * 0.46f)
        }
        drawPath(path, color = tint, style = Stroke(width = h * 0.11f, cap = StrokeCap.Round))
    }
}

@Composable
fun VectorLyricsQuoteIcon(tint: Color, size: Dp = 23.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val bubble = Path().apply {
            moveTo(w * 0.18f, h * 0.16f)
            lineTo(w * 0.82f, h * 0.16f)
            quadraticTo(w * 0.90f, h * 0.16f, w * 0.90f, h * 0.26f)
            lineTo(w * 0.90f, h * 0.66f)
            quadraticTo(w * 0.90f, h * 0.76f, w * 0.82f, h * 0.76f)
            lineTo(w * 0.40f, h * 0.76f)
            lineTo(w * 0.20f, h * 0.90f)
            lineTo(w * 0.22f, h * 0.76f)
            lineTo(w * 0.18f, h * 0.76f)
            quadraticTo(w * 0.10f, h * 0.76f, w * 0.10f, h * 0.66f)
            lineTo(w * 0.10f, h * 0.26f)
            quadraticTo(w * 0.10f, h * 0.16f, w * 0.18f, h * 0.16f)
            close()
        }
        drawPath(bubble, tint, style = stroke)
        drawCircle(tint, w * 0.075f, Offset(w * 0.38f, h * 0.42f))
        drawCircle(tint, w * 0.075f, Offset(w * 0.62f, h * 0.42f))
        drawLine(tint, Offset(w * 0.43f, h * 0.44f), Offset(w * 0.37f, h * 0.56f), w * 0.07f, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.67f, h * 0.44f), Offset(w * 0.61f, h * 0.56f), w * 0.07f, StrokeCap.Round)
    }
}

@Composable
fun VectorCastOutputIcon(tint: Color, isWiredOrUsb: Boolean, size: Dp = 23.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        if (isWiredOrUsb) {
            drawArc(
                color = tint,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(w * 0.16f, h * 0.16f),
                size = Size(w * 0.68f, h * 0.68f),
                style = stroke
            )
            drawRoundRect(tint, Offset(w * 0.12f, h * 0.50f), Size(w * 0.16f, h * 0.32f), CornerRadius(w * 0.06f, w * 0.06f))
            drawRoundRect(tint, Offset(w * 0.72f, h * 0.50f), Size(w * 0.16f, h * 0.32f), CornerRadius(w * 0.06f, w * 0.06f))
        } else {
            val frame = Path().apply {
                moveTo(w * 0.12f, h * 0.32f)
                lineTo(w * 0.12f, h * 0.22f)
                lineTo(w * 0.88f, h * 0.22f)
                lineTo(w * 0.88f, h * 0.78f)
                lineTo(w * 0.58f, h * 0.78f)
            }
            drawPath(frame, tint, style = stroke)
            drawArc(tint, -90f, 90f, false, Offset(-w * 0.04f, h * 0.62f), Size(w * 0.36f, h * 0.36f), style = stroke)
            drawArc(tint, -90f, 90f, false, Offset(-w * 0.14f, h * 0.48f), Size(w * 0.62f, h * 0.62f), style = stroke)
            drawCircle(tint, w * 0.06f, Offset(w * 0.16f, h * 0.78f))
        }
    }
}

@Composable
fun VectorQueueListIcon(tint: Color, size: Dp = 23.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.095f
        drawLine(tint, Offset(w * 0.34f, h * 0.26f), Offset(w * 0.88f, h * 0.26f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.34f, h * 0.50f), Offset(w * 0.88f, h * 0.50f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.34f, h * 0.74f), Offset(w * 0.88f, h * 0.74f), stroke, StrokeCap.Round)
        drawCircle(tint, w * 0.065f, Offset(w * 0.16f, h * 0.26f))
        drawCircle(tint, w * 0.065f, Offset(w * 0.16f, h * 0.50f))
        drawCircle(tint, w * 0.065f, Offset(w * 0.16f, h * 0.74f))
    }
}
