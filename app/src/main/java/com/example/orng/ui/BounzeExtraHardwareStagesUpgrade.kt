package com.example.orng.ui

import coil.compose.AsyncImage
import com.example.orng.data.TrackEntity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
private fun ExtraStageCoverArt(
    model: Any?,
    fallbackColor: Color,
    modifier: Modifier = Modifier
) {
    if (model != null && model.toString().isNotBlank()) {
        AsyncImage(
            model = model,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(modifier = modifier.background(fallbackColor))
    }
}

private enum class VuMeterBacklight(val label: String, val dialTop: Color, val dialBot: Color, val scaleCol: Color, val needleCol: Color) {
    AMBER("WARM", Color(0xFF3E2D14), Color(0xFF1F160A), Color(0xFFFFE199), Color(0xFFFF5A36)),
    SAPPHIRE("BLUE", Color(0xFF0E294D), Color(0xFF07152B), Color(0xFF7CD4FF), Color(0xFFFF4D6D)),
    ACID("ACID", Color(0xFF1A2810), Color(0xFF0D1408), Color(0xFFC8FF2E), Color(0xFFFFF7D6))
}

@Composable
fun BounzeAnalogVuConsoleUpgrade(
    track: TrackEntity?,
    telemetry: Any? = null,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val titleText = track?.title?.toString().orEmpty().ifBlank { "Now Playing" }
    val artistText = track?.artist?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val atmosphere = rememberBounzeStageAtmosphere(coverModel, "$titleText|$artistText")

    var backlight by remember { mutableStateOf(VuMeterBacklight.AMBER) }
    var phase by remember { mutableStateOf(0f) }

    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    phase = (phase + ((ns - lastNs) / 1_000_000_000f)) % 3600f
                }
                lastNs = ns
            }
        }
    }

    val leftEnergy = if (isPlaying) (0.45f + 0.36f * abs(sin(phase * 5.2f)) + 0.16f * abs(cos(phase * 11.7f))).coerceIn(0.05f, 0.98f) else 0.04f
    val rightEnergy = if (isPlaying) (0.43f + 0.35f * abs(cos(phase * 4.8f)) + 0.17f * abs(sin(phase * 12.4f))).coerceIn(0.05f, 0.98f) else 0.04f
    val dbLeft = String.format(Locale.US, "%+.1f dB", (leftEnergy * 23f) - 20f)
    val dbRight = String.format(Locale.US, "%+.1f dB", (rightEnergy * 23f) - 20f)

    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to Color(0xFF23262F),
                    0.5f to Color(0xFF15171E),
                    1.0f to atmosphere.deepWash
                )
            )
            .padding(14.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                ExtraStageCoverArt(
                    model = coverModel,
                    fallbackColor = atmosphere.midWash,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.5.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(8.dp))
                )
                Column {
                    Text("REFERENCE VU BRIDGE", color = backlight.scaleCol, fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
                    Text(titleText, color = Color(0xFFFAF9F6), fontSize = 13.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0x800B0C10))
                    .border(1.dp, backlight.scaleCol.copy(alpha = 0.55f), RoundedCornerShape(50))
                    .clickable {
                        val all = VuMeterBacklight.values()
                        backlight = all[(backlight.ordinal + 1) % all.size]
                    }
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(backlight.label, color = backlight.scaleCol, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 10.dp)
        ) {
            listOf(Triple("CH L", leftEnergy, dbLeft), Triple("CH R", rightEnergy, dbRight)).forEach { (ch, energy, dbTxt) ->
                val needleDeg = -46f + energy * 92f
                val peakLit = energy > 0.86f
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.verticalGradient(listOf(backlight.dialTop, backlight.dialBot)))
                        .border(2.dp, Color(0xFF3E4250), RoundedCornerShape(14.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val pivot = Offset(w / 2f, h * 0.92f)
                        val arcR = minOf(w * 0.44f, h * 0.68f)

                        for (t in 0..16) {
                            val frac = t / 16f
                            val deg = -48.0 + frac * 96.0
                            val rad = (deg - 90.0) * (PI / 180.0)
                            val major = t % 4 == 0
                            val rOuter = arcR
                            val rInner = arcR * (if (major) 0.82f else 0.90f)
                            val col = if (frac >= 0.74f) Color(0xFFFF453A) else backlight.scaleCol.copy(alpha = if (major) 0.95f else 0.55f)
                            drawLine(
                                color = col,
                                start = Offset(pivot.x + (rInner * cos(rad)).toFloat(), pivot.y + (rInner * sin(rad)).toFloat()),
                                end = Offset(pivot.x + (rOuter * cos(rad)).toFloat(), pivot.y + (rOuter * sin(rad)).toFloat()),
                                strokeWidth = if (major) 3f else 1.6f,
                                cap = StrokeCap.Round
                            )
                        }

                        rotate(degrees = needleDeg, pivot = pivot) {
                            drawLine(Color.Black.copy(alpha = 0.45f), Offset(pivot.x + 3f, pivot.y + 3f), Offset(pivot.x + 3f, pivot.y - arcR * 0.96f), 4f, StrokeCap.Round)
                            drawLine(backlight.needleCol, pivot, Offset(pivot.x, pivot.y - arcR * 0.98f), 3.4f, StrokeCap.Round)
                        }
                        drawCircle(Color(0xFF14151B), 10f, pivot)
                        drawCircle(backlight.scaleCol.copy(alpha = 0.6f), 4f, pivot)

                        drawCircle(
                            color = if (peakLit) Color(0xFFFF3B30) else Color(0xFF422020),
                            radius = 5.5f,
                            center = Offset(w - 16f, 16f)
                        )
                    }

                    Text(
                        text = ch,
                        color = backlight.scaleCol,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    )
                    Text(
                        text = dbTxt,
                        color = backlight.scaleCol.copy(alpha = 0.85f),
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 14.dp)
                    )
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("0 VU = +4 dBu", color = Color(0xFF9EA4B3), fontSize = 9.sp, fontFamily = FontFamily.Monospace)
            Text(if (isPlaying) "LOCKED 60FPS" else "IDLE", color = backlight.scaleCol, fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
        }
    }
}

private enum class WalkmanShell(val label: String, val tint: Color, val accent: Color) {
    CRYSTAL("CRYSTAL", Color(0x38DCE4F2), Color(0xFF7CD4FF)),
    SMOKE("SMOKE", Color(0x8814161D), Color(0xFFC8FF2E)),
    COBALT("COBALT", Color(0x66163466), Color(0xFF7CE8FF)),
    ACID("ACID", Color(0x443B5C12), Color(0xFFC8FF2E))
}

@Composable
fun BounzeClearWalkmanUpgrade(
    track: TrackEntity?,
    telemetry: Any? = null,
    isPlaying: Boolean,
    bpm: Int = 120,
    modifier: Modifier = Modifier
) {
    val titleText = track?.title?.toString().orEmpty().ifBlank { "Now Playing" }
    val artistText = track?.artist?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val atmosphere = rememberBounzeStageAtmosphere(coverModel, "$titleText|$artistText")

    var shell by remember { mutableStateOf(WalkmanShell.CRYSTAL) }
    var phase by remember { mutableStateOf(0f) }

    LaunchedEffect(isPlaying, bpm) {
        if (!isPlaying) return@LaunchedEffect
        val speedFactor = (bpm.coerceIn(60, 200) / 120f)
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    phase = (phase + ((ns - lastNs) / 1_000_000_000f) * speedFactor) % 3600f
                }
                lastNs = ns
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(atmosphere.midWash, atmosphere.deepWash, Color(0xFF0A0B0F)))
            )
            .padding(14.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(20.dp))
                .background(shell.tint)
                .border(2.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(20.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                for (t in 0 until 5) {
                    val y = h * (0.18f + t * 0.16f)
                    drawLine(shell.accent.copy(alpha = 0.14f), Offset(w * 0.06f, y), Offset(w * 0.94f, y), 2f)
                }

                val gear1 = Offset(w * 0.50f, h * 0.74f)
                val gear2 = Offset(w * 0.65f, h * 0.78f)
                val r1 = minOf(w, h) * 0.11f
                val r2 = minOf(w, h) * 0.075f

                fun drawGear(c: Offset, r: Float, deg: Float, teeth: Int, col: Color) {
                    drawCircle(col.copy(alpha = 0.35f), r, c)
                    drawCircle(col, r * 0.85f, c, style = Stroke(3f))
                    rotate(degrees = deg, pivot = c) {
                        for (i in 0 until teeth) {
                            val a = (i * (360.0 / teeth)) * (PI / 180.0)
                            val p1 = Offset(c.x + (r * 0.75f * cos(a)).toFloat(), c.y + (r * 0.75f * sin(a)).toFloat())
                            val p2 = Offset(c.x + (r * 1.08f * cos(a)).toFloat(), c.y + (r * 1.08f * sin(a)).toFloat())
                            drawLine(col, p1, p2, 3.5f, StrokeCap.Round)
                        }
                    }
                    drawCircle(Color(0xFF101218), r * 0.28f, c)
                }

                drawGear(gear1, r1, (phase * 95f) % 360f, 10, Color(0xFFD6B56E))
                drawGear(gear2, r2, -(phase * 140f) % 360f, 8, Color(0xFFC5CBD8))

                val reelL = Offset(w * 0.30f, h * 0.44f)
                val reelR = Offset(w * 0.70f, h * 0.44f)
                val reelRSize = minOf(w, h) * 0.16f
                drawLine(Color(0xFF473326), Offset(reelL.x, reelL.y + reelRSize), Offset(reelR.x, reelR.y + reelRSize), 3.5f)
                listOf(reelL to (phase * 120f), reelR to (phase * 105f)).forEach { (rc, ang) ->
                    drawCircle(Color(0xCC121319), reelRSize * 1.15f, rc)
                    drawCircle(Color(0xFFECEFF6), reelRSize * 0.62f, rc, style = Stroke(4f))
                    rotate(degrees = ang % 360f, pivot = rc) {
                        for (k in 0 until 6) {
                            val a = (k * 60.0) * (PI / 180.0)
                            drawLine(
                                Color(0xFFECEFF6),
                                Offset(rc.x + (reelRSize * 0.25f * cos(a)).toFloat(), rc.y + (reelRSize * 0.25f * sin(a)).toFloat()),
                                Offset(rc.x + (reelRSize * 0.62f * cos(a)).toFloat(), rc.y + (reelRSize * 0.62f * sin(a)).toFloat()),
                                3.6f,
                                StrokeCap.Round
                            )
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    ExtraStageCoverArt(
                        model = coverModel,
                        fallbackColor = atmosphere.midWash,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.5.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                    )
                    Column {
                        Text("CLEAR WALKMAN  $bpm BPM", color = shell.accent, fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
                        Text(titleText, color = Color(0xFFFAF9F6), fontSize = 13.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x880B0C10))
                        .border(1.dp, shell.accent.copy(alpha = 0.60f), RoundedCornerShape(50))
                        .clickable {
                            val all = WalkmanShell.values()
                            shell = all[(shell.ordinal + 1) % all.size]
                        }
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(shell.label, color = shell.accent, fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
                }
            }

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(12.dp)
            ) {
                Text(artistText.ifBlank { "AUTO REVERSE" }, color = Color(0xFFFAF9F6).copy(alpha = 0.78f), fontSize = 10.sp, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val beatLed = isPlaying && sin(phase * 2.0 * PI) > 0.25
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(if (beatLed) shell.accent else Color(0xFF3A3E4A)))
                    Text("MEGA BASS", color = shell.accent, fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

private enum class DotMatrixPattern(val label: String) {
    SPECTRUM("RTA"),
    WAVE("WAVE"),
    RADIAL("RADIAL")
}

private enum class DotMatrixColor(val label: String, val led: Color) {
    ACID("ACID", Color(0xFFC8FF2E)),
    CYAN("CYAN", Color(0xFF66E6FF)),
    AMBER("AMBER", Color(0xFFFFB84D)),
    ROSE("ROSE", Color(0xFFFF7AA8))
}

@Composable
fun BounzeDotMatrixScopeUpgrade(
    telemetry: Any? = null,
    isPlaying: Boolean,
    track: TrackEntity?,
    modifier: Modifier = Modifier
) {
    val titleText = track?.title?.toString().orEmpty().ifBlank { "Now Playing" }
    val coverModel: Any? = track?.artUri
    var pattern by remember { mutableStateOf(DotMatrixPattern.SPECTRUM) }
    var ledColor by remember { mutableStateOf(DotMatrixColor.ACID) }
    var phase by remember { mutableStateOf(0f) }

    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    phase = (phase + ((ns - lastNs) / 1_000_000_000f)) % 3600f
                }
                lastNs = ns
            }
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF080A0D))
            .padding(14.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                ExtraStageCoverArt(
                    model = coverModel,
                    fallbackColor = Color(0xFF1A1E26),
                    modifier = Modifier.size(34.dp).clip(RoundedCornerShape(7.dp)).border(1.dp, ledColor.led.copy(alpha = 0.55f), RoundedCornerShape(7.dp))
                )
                Text(titleText, color = ledColor.led, fontSize = 12.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(ledColor.led.copy(alpha = 0.16f))
                        .border(1.dp, ledColor.led.copy(alpha = 0.6f), RoundedCornerShape(50))
                        .clickable {
                            val all = DotMatrixPattern.values()
                            pattern = all[(pattern.ordinal + 1) % all.size]
                        }
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(pattern.label, color = ledColor.led, fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF171A22))
                        .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(50))
                        .clickable {
                            val all = DotMatrixColor.values()
                            ledColor = all[(ledColor.ordinal + 1) % all.size]
                        }
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(ledColor.label, color = Color(0xFFFAF9F6), fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
                }
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF040608))
                .border(1.5.dp, ledColor.led.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                .padding(10.dp)
        ) {
            val cols = 26
            val rows = 14
            val cellW = size.width / cols
            val cellH = size.height / rows
            val rDot = minOf(cellW, cellH) * 0.34f

            for (c in 0 until cols) {
                val colNorm = c.toFloat() / (cols - 1)
                val barLevel = if (isPlaying) {
                    (0.18f + 0.78f * abs(sin(phase * 5.6f + c * 0.44f)) * (1f - abs(colNorm - 0.5f) * 0.8f)).coerceIn(0.08f, 1f)
                } else 0.08f
                val waveY = 0.5f + (if (isPlaying) 0.38f * sin(colNorm * 10f + phase * 6.8f) else 0f)

                for (r in 0 until rows) {
                    val rowNorm = r.toFloat() / (rows - 1)
                    val cx = (c + 0.5f) * cellW
                    val cy = (r + 0.5f) * cellH
                    val lit = when (pattern) {
                        DotMatrixPattern.SPECTRUM -> (1f - rowNorm) <= barLevel
                        DotMatrixPattern.WAVE -> abs(rowNorm - waveY) <= 0.12f
                        DotMatrixPattern.RADIAL -> {
                            val dist = hypot((colNorm - 0.5f) * 1.8f, rowNorm - 0.5f)
                            val pulse = if (isPlaying) 0.28f + 0.48f * abs(sin(phase * 4.5f - dist * 5.2f)) else 0.16f
                            dist <= pulse
                        }
                    }
                    drawCircle(
                        color = if (lit) ledColor.led else ledColor.led.copy(alpha = 0.10f),
                        radius = if (lit) rDot else rDot * 0.75f,
                        center = Offset(cx, cy)
                    )
                }
            }
        }
    }
}

private enum class RetroD3Theme(val label: String, val gridCol: Color, val polyCol: Color) {
    ACID("ACID", Color(0xFFC8FF2E), Color(0xFF7CD4FF)),
    NEON("NEON", Color(0xFFFF4FD8), Color(0xFF66F0FF)),
    SUNSET("SUNSET", Color(0xFFFF8A3D), Color(0xFFFFD84D)),
    CHROME("CHROME", Color(0xFFD8DEE9), Color(0xFFFFFFFF))
}

@Composable
fun BounzeRetroD3StageUpgrade(
    telemetry: Any? = null,
    isPlaying: Boolean,
    trackTitle: String,
    bpm: Int = 120,
    modifier: Modifier = Modifier
) {
    var theme by remember { mutableStateOf(RetroD3Theme.ACID) }
    var phase by remember { mutableStateOf(0f) }
    var userYaw by remember { mutableStateOf(0f) }
    var userPitch by remember { mutableStateOf(0.35f) }

    LaunchedEffect(isPlaying, bpm) {
        if (!isPlaying) return@LaunchedEffect
        val speed = (bpm.coerceIn(60, 200) / 120f)
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    phase = (phase + ((ns - lastNs) / 1_000_000_000f) * speed) % 3600f
                }
                lastNs = ns
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0A0B14), Color(0xFF141122), Color(0xFF07080D))))
            .pointerInput(Unit) {
                detectDragGestures { _, dragAmount ->
                    userYaw += dragAmount.x * 0.01f
                    userPitch = (userPitch + dragAmount.y * 0.008f).coerceIn(-1.1f, 1.1f)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val horizonY = h * 0.56f
            val vpX = w * 0.5f

            for (i in -6..6) {
                val endX = vpX + i * (w * 0.24f)
                drawLine(theme.gridCol.copy(alpha = 0.24f), Offset(vpX, horizonY), Offset(endX, h), 1.6f)
            }
            val scroll = (phase * 1.4f) % 1f
            for (k in 0..8) {
                val depth = ((k + scroll) / 9f)
                val y = horizonY + (h - horizonY) * (depth * depth)
                drawLine(theme.gridCol.copy(alpha = 0.14f + depth * 0.28f), Offset(0f, y), Offset(w, y), 1.5f)
            }

            val verts = arrayOf(
                floatArrayOf(-1f, -1f, -1f), floatArrayOf(1f, -1f, -1f),
                floatArrayOf(1f, 1f, -1f), floatArrayOf(-1f, 1f, -1f),
                floatArrayOf(-1f, -1f, 1f), floatArrayOf(1f, -1f, 1f),
                floatArrayOf(1f, 1f, 1f), floatArrayOf(-1f, 1f, 1f)
            )
            val edges = arrayOf(
                0 to 1, 1 to 2, 2 to 3, 3 to 0,
                4 to 5, 5 to 6, 6 to 7, 7 to 4,
                0 to 4, 1 to 5, 2 to 6, 3 to 7
            )

            val yaw = phase * 1.15f + userYaw
            val pitch = sin(phase * 0.7f) * 0.4f + userPitch
            val pulse = if (isPlaying) 1f + 0.12f * abs(sin(phase * 4.2f)) else 1f
            val scale = minOf(w, h) * 0.22f * pulse
            val cy = h * 0.42f

            val projected = Array(8) { idx ->
                val x0 = verts[idx][0]
                val y0 = verts[idx][1]
                val z0 = verts[idx][2]
                val x1 = x0 * cos(yaw) - z0 * sin(yaw)
                val z1 = x0 * sin(yaw) + z0 * cos(yaw)
                val y2 = y0 * cos(pitch) - z1 * sin(pitch)
                val z2 = y0 * sin(pitch) + z1 * cos(pitch)
                val persp = 3.2f / (3.8f + z2)
                Offset(vpX + x1 * scale * persp, cy + y2 * scale * persp)
            }

            edges.forEach { (a, b) ->
                drawLine(theme.polyCol.copy(alpha = 0.26f), projected[a], projected[b], 9f, StrokeCap.Round)
                drawLine(theme.polyCol, projected[a], projected[b], 3f, StrokeCap.Round)
            }
            projected.forEach { pt ->
                drawCircle(theme.gridCol, 4.5f, pt)
            }
        }

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("3D WIREFRAME  $bpm BPM", color = theme.gridCol, fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
                Text(trackTitle.ifBlank { "BOUNZE 3D" }, color = Color(0xFFFAF9F6), fontSize = 13.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0x800B0C10))
                    .border(1.dp, theme.gridCol.copy(alpha = 0.6f), RoundedCornerShape(50))
                    .clickable {
                        val all = RetroD3Theme.values()
                        theme = all[(theme.ordinal + 1) % all.size]
                    }
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(theme.label, color = theme.gridCol, fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
            }
        }
    }
}
