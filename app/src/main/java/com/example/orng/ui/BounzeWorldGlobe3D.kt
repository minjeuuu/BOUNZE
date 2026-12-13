package com.example.orng.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.online.BounzeBroadcastDirectoryEngine
import com.example.orng.online.GlobeCountryPin
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Pure-Vector Neo-Brutalist Country Flag Badge (ZERO emoji glyphs).
 * Draws authentic crisp geometric flag art inside a bold ink-bordered card.
 */
@Composable
fun BounzeNeoBrutalFlagBadge(
    countryCode: String,
    width: Dp = 36.dp,
    height: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    val cc = countryCode.uppercase(Locale.US).take(2)
    Box(
        modifier = modifier
            .size(width, height)
            .clip(RoundedCornerShape(5.dp))
            .background(Color(0xFF111111))
            .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(5.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            when (cc) {
                "PH" -> {
                    drawRect(Color(0xFF0038A8), Offset.Zero, Size(w, h * 0.5f))
                    drawRect(Color(0xFFCE1126), Offset(0f, h * 0.5f), Size(w, h * 0.5f))
                    val tri = Path().apply { moveTo(0f, 0f); lineTo(w * 0.44f, h * 0.5f); lineTo(0f, h); close() }
                    drawPath(tri, Color.White)
                    drawCircle(Color(0xFFFCD116), radius = h * 0.16f, center = Offset(w * 0.16f, h * 0.5f))
                }
                "JP" -> {
                    drawRect(Color.White, Offset.Zero, size)
                    drawCircle(Color(0xFFBC002D), radius = h * 0.30f, center = Offset(w * 0.5f, h * 0.5f))
                }
                "KR" -> {
                    drawRect(Color.White, Offset.Zero, size)
                    drawCircle(Color(0xFFCD2E3A), radius = h * 0.25f, center = Offset(w * 0.5f, h * 0.45f))
                    drawCircle(Color(0xFF0047A0), radius = h * 0.20f, center = Offset(w * 0.5f, h * 0.58f))
                }
                "US" -> {
                    for (i in 0 until 7) {
                        drawRect(
                            color = if (i % 2 == 0) Color(0xFFB22234) else Color.White,
                            topLeft = Offset(0f, i * (h / 7f)),
                            size = Size(w, h / 7f + 0.5f)
                        )
                    }
                    drawRect(Color(0xFF3C3B6E), Offset.Zero, Size(w * 0.44f, h * 0.55f))
                }
                "GB" -> {
                    drawRect(Color(0xFF012169), Offset.Zero, size)
                    drawLine(Color.White, Offset(0f, 0f), Offset(w, h), strokeWidth = h * 0.2f)
                    drawLine(Color.White, Offset(w, 0f), Offset(0f, h), strokeWidth = h * 0.2f)
                    drawRect(Color.White, Offset(w * 0.4f, 0f), Size(w * 0.2f, h))
                    drawRect(Color.White, Offset(0f, h * 0.36f), Size(w, h * 0.28f))
                    drawRect(Color(0xFFC8102E), Offset(w * 0.44f, 0f), Size(w * 0.12f, h))
                    drawRect(Color(0xFFC8102E), Offset(0f, h * 0.42f), Size(w, h * 0.16f))
                }
                "FR" -> {
                    drawRect(Color(0xFF0055A4), Offset.Zero, Size(w / 3f, h))
                    drawRect(Color.White, Offset(w / 3f, 0f), Size(w / 3f, h))
                    drawRect(Color(0xFFEF4135), Offset(2f * w / 3f, 0f), Size(w / 3f, h))
                }
                "IT" -> {
                    drawRect(Color(0xFF009246), Offset.Zero, Size(w / 3f, h))
                    drawRect(Color.White, Offset(w / 3f, 0f), Size(w / 3f, h))
                    drawRect(Color(0xFFCE2B37), Offset(2f * w / 3f, 0f), Size(w / 3f, h))
                }
                "DE" -> {
                    drawRect(Color(0xFF111111), Offset.Zero, Size(w, h / 3f))
                    drawRect(Color(0xFFDD0000), Offset(0f, h / 3f), Size(w, h / 3f))
                    drawRect(Color(0xFFFFCE00), Offset(0f, 2f * h / 3f), Size(w, h / 3f))
                }
                "ES" -> {
                    drawRect(Color(0xFFAA151B), Offset.Zero, Size(w, h * 0.25f))
                    drawRect(Color(0xFFF1BF00), Offset(0f, h * 0.25f), Size(w, h * 0.50f))
                    drawRect(Color(0xFFAA151B), Offset(0f, h * 0.75f), Size(w, h * 0.25f))
                }
                "SE" -> {
                    drawRect(Color(0xFF006AA7), Offset.Zero, size)
                    drawRect(Color(0xFFFECC00), Offset(w * 0.28f, 0f), Size(w * 0.16f, h))
                    drawRect(Color(0xFFFECC00), Offset(0f, h * 0.40f), Size(w, h * 0.20f))
                }
                "FI" -> {
                    drawRect(Color.White, Offset.Zero, size)
                    drawRect(Color(0xFF003580), Offset(w * 0.28f, 0f), Size(w * 0.18f, h))
                    drawRect(Color(0xFF003580), Offset(0f, h * 0.38f), Size(w, h * 0.24f))
                }
                "TW" -> {
                    drawRect(Color(0xFFFE0000), Offset.Zero, size)
                    drawRect(Color(0xFF000095), Offset.Zero, Size(w * 0.5f, h * 0.5f))
                    drawCircle(Color.White, radius = h * 0.14f, center = Offset(w * 0.25f, h * 0.25f))
                }
                "CN" -> {
                    drawRect(Color(0xFFDE2910), Offset.Zero, size)
                    drawCircle(Color(0xFFFFDE00), radius = h * 0.16f, center = Offset(w * 0.20f, h * 0.28f))
                }
                "BR" -> {
                    drawRect(Color(0xFF009C3B), Offset.Zero, size)
                    val dia = Path().apply {
                        moveTo(w * 0.5f, h * 0.12f); lineTo(w * 0.88f, h * 0.5f)
                        lineTo(w * 0.5f, h * 0.88f); lineTo(w * 0.12f, h * 0.5f); close()
                    }
                    drawPath(dia, Color(0xFFFFDF00))
                    drawCircle(Color(0xFF002776), radius = h * 0.20f, center = Offset(w * 0.5f, h * 0.5f))
                }
                "CA" -> {
                    drawRect(Color(0xFFFF0000), Offset.Zero, Size(w * 0.26f, h))
                    drawRect(Color.White, Offset(w * 0.26f, 0f), Size(w * 0.48f, h))
                    drawRect(Color(0xFFFF0000), Offset(w * 0.74f, 0f), Size(w * 0.26f, h))
                    drawCircle(Color(0xFFFF0000), radius = h * 0.18f, center = Offset(w * 0.5f, h * 0.5f))
                }
                "ID", "PL" -> {
                    val top = if (cc == "ID") Color(0xFFCE1126) else Color.White
                    val bot = if (cc == "ID") Color.White else Color(0xFFDC143C)
                    drawRect(top, Offset.Zero, Size(w, h * 0.5f))
                    drawRect(bot, Offset(0f, h * 0.5f), Size(w, h * 0.5f))
                }
                "NL" -> {
                    drawRect(Color(0xFFAE1C28), Offset.Zero, Size(w, h / 3f))
                    drawRect(Color.White, Offset(0f, h / 3f), Size(w, h / 3f))
                    drawRect(Color(0xFF21468B), Offset(0f, 2f * h / 3f), Size(w, h / 3f))
                }
                "MT" -> {
                    drawRect(Color.White, Offset.Zero, Size(w * 0.5f, h))
                    drawRect(Color(0xFFCF142B), Offset(w * 0.5f, 0f), Size(w * 0.5f, h))
                }
                else -> {
                    val palette = listOf(Color(0xFFCCFF00), Color(0xFF7CD4FF), Color(0xFFFF9DE2), Color(0xFFFFD84D))
                    val c = palette[kotlin.math.abs(cc.hashCode()) % palette.size]
                    drawRect(c, Offset.Zero, size)
                }
            }
        }
        if (cc !in setOf("PH", "JP", "KR", "US", "GB", "FR", "IT", "DE", "ES", "SE", "FI", "TW", "CN", "BR", "CA", "ID", "PL", "NL", "MT")) {
            Text(
                text = cc.ifBlank { "GL" },
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 9.sp),
                color = Color(0xFF111111)
            )
        }
    }
}

/**
 * Interactive 60fps 3D Neo-Brutalist World Globe for Live Radio & Live TV:
 * Drag to spin across continents, zoom in/out, and tap any country beacon to load
 * that nation's full Live TV & Live Radio broadcast directory.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BounzeInteractive3DGlobeCard(
    selectedCountryCode: String,
    onSelectCountry: (GlobeCountryPin) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val pins = remember { BounzeBroadcastDirectoryEngine.globePins }

    var yawDeg by remember { mutableFloatStateOf(-120f) }
    var pitchDeg by remember { mutableFloatStateOf(16f) }
    var zoomScale by remember { mutableFloatStateOf(1.0f) }
    var autoSpin by remember { mutableStateOf(true) }

    LaunchedEffect(autoSpin) {
        while (autoSpin) {
            delay(16L)
            yawDeg = (yawDeg + 0.28f) % 360f
        }
    }

    val pulseInf = rememberInfiniteTransition(label = "globePulse")
    val beaconPulse by pulseInf.animateFloat(
        initialValue = 0.7f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Reverse),
        label = "beacon"
    )

    val continents: List<List<Pair<Double, Double>>> = remember {
        listOf(
            // North America
            listOf(62.0 to -164.0, 70.0 to -135.0, 58.0 to -95.0, 48.0 to -56.0, 26.0 to -80.0, 18.0 to -92.0, 14.0 to -88.0, 32.0 to -117.0, 48.0 to -125.0, 58.0 to -138.0),
            // South America
            listOf(10.0 to -75.0, 5.0 to -52.0, -7.0 to -35.0, -23.0 to -43.0, -54.0 to -68.0, -40.0 to -74.0, -5.0 to -81.0),
            // Europe
            listOf(36.0 to -9.0, 44.0 to -2.0, 51.0 to 2.0, 58.0 to 6.0, 70.0 to 24.0, 62.0 to 40.0, 45.0 to 38.0, 40.0 to 24.0, 42.0 to 12.0, 38.0 to 0.0),
            // Africa
            listOf(35.0 to -6.0, 32.0 to 32.0, 12.0 to 50.0, -10.0 to 40.0, -34.0 to 20.0, -18.0 to 12.0, 5.0 to 9.0, 15.0 to -17.0),
            // Asia
            listOf(42.0 to 40.0, 68.0 to 60.0, 72.0 to 135.0, 60.0 to 165.0, 40.0 to 130.0, 22.0 to 114.0, 10.0 to 105.0, 8.0 to 77.0, 24.0 to 66.0, 26.0 to 50.0, 36.0 to 35.0),
            // Japan & Philippines archipelagos
            listOf(44.0 to 145.0, 35.0 to 140.0, 31.0 to 130.0, 36.0 to 136.0),
            listOf(18.5 to 120.5, 14.5 to 121.0, 7.0 to 126.0, 10.0 to 123.0),
            // Australia
            listOf(-12.0 to 131.0, -16.0 to 146.0, -37.0 to 150.0, -35.0 to 115.0, -22.0 to 114.0)
        )
    }

    var projectedPins by remember { mutableStateOf<List<Triple<GlobeCountryPin, Offset, Float>>>(emptyList()) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(tokens.palette.surface)
            .border(2.5.dp, Color(0xFF111111), RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFCCFF00))
                        .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Public, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(20.dp))
                }
                Column {
                    Text(
                        text = "3D WORLD BROADCAST GLOBE",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = tokens.palette.ink
                    )
                    Text(
                        text = "Drag to spin | Tap any beacon to tune country",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                        color = tokens.palette.inkMuted
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(tokens.palette.surface2)
                        .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                        .clickable { zoomScale = (zoomScale - 0.15f).coerceIn(0.8f, 1.5f) },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out", tint = tokens.palette.ink, modifier = Modifier.size(16.dp)) }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(tokens.palette.surface2)
                        .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                        .clickable { zoomScale = (zoomScale + 0.15f).coerceIn(0.8f, 1.5f) },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in", tint = tokens.palette.ink, modifier = Modifier.size(16.dp)) }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0E1324))
                .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { autoSpin = false },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            yawDeg = (yawDeg + dragAmount.x * 0.42f) % 360f
                            pitchDeg = (pitchDeg + dragAmount.y * 0.35f).coerceIn(-68f, 68f)
                        }
                    )
                }
                .pointerInput(projectedPins) {
                    detectTapGestures { tapOffset ->
                        val hit = projectedPins
                            .filter { it.third > 0f }
                            .minByOrNull { hypot((it.second.x - tapOffset.x).toDouble(), (it.second.y - tapOffset.y).toDouble()) }
                        if (hit != null && hypot((hit.second.x - tapOffset.x).toDouble(), (hit.second.y - tapOffset.y).toDouble()) <= 44.0) {
                            autoSpin = false
                            onSelectCountry(hit.first)
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val radius = (minOf(size.width, size.height) * 0.43f) * zoomScale
                val yawRad = yawDeg * PI / 180.0
                val pitchRad = pitchDeg * PI / 180.0

                fun project(latDeg: Double, lonDeg: Double): Triple<Float, Float, Float> {
                    val lat = latDeg * PI / 180.0
                    val lon = lonDeg * PI / 180.0 + yawRad
                    val x0 = cos(lat) * sin(lon)
                    val y0 = sin(lat)
                    val z0 = cos(lat) * cos(lon)

                    val y1 = y0 * cos(pitchRad) - z0 * sin(pitchRad)
                    val z1 = y0 * sin(pitchRad) + z0 * cos(pitchRad)
                    return Triple(
                        (cx + x0 * radius).toFloat(),
                        (cy - y1 * radius).toFloat(),
                        z1.toFloat()
                    )
                }

                // Hard Neo-Brutal offset shadow behind sphere
                drawCircle(Color(0xFF05070E), radius = radius, center = Offset(cx + 8f, cy + 8f))
                // Ocean sphere
                drawCircle(Color(0xFF1D4ED8), radius = radius, center = Offset(cx, cy))

                val sphereClip = Path().apply {
                    addOval(androidx.compose.ui.geometry.Rect(cx - radius, cy - radius, cx + radius, cy + radius))
                }
                clipPath(sphereClip) {
                    // Lat/Lon Graticule Grid
                    for (lat in -60..60 step 30) {
                        val p = Path()
                        var started = false
                        for (lon in -180..180 step 10) {
                            val (x, y, z) = project(lat.toDouble(), lon.toDouble())
                            if (z > 0f) {
                                if (!started) { p.moveTo(x, y); started = true } else p.lineTo(x, y)
                            } else started = false
                        }
                        drawPath(p, Color.White.copy(alpha = 0.16f), style = Stroke(width = 1.2f))
                    }
                    for (lon in -180 until 180 step 30) {
                        val p = Path()
                        var started = false
                        for (lat in -85..85 step 8) {
                            val (x, y, z) = project(lat.toDouble(), lon.toDouble())
                            if (z > 0f) {
                                if (!started) { p.moveTo(x, y); started = true } else p.lineTo(x, y)
                            } else started = false
                        }
                        drawPath(p, Color.White.copy(alpha = 0.16f), style = Stroke(width = 1.2f))
                    }

                    // Continents in bold Neo-Brutal Acid Lime + heavy ink stroke
                    continents.forEach { poly ->
                        val pts = poly.map { (la, lo) -> project(la, lo) }
                        if (pts.any { it.third > 0f }) {
                            val path = Path()
                            pts.forEachIndexed { idx, (x, y, _) ->
                                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            }
                            path.close()
                            drawPath(path, Color(0xFFCCFF00))
                            drawPath(path, Color(0xFF111111), style = Stroke(width = 2.4f))
                        }
                    }

                    // Clickable Country Beacons
                    val nextProj = mutableListOf<Triple<GlobeCountryPin, Offset, Float>>()
                    pins.forEach { pin ->
                        val (x, y, z) = project(pin.latDeg, pin.lonDeg)
                        nextProj.add(Triple(pin, Offset(x, y), z))
                        if (z > 0.05f) {
                            val isSelected = pin.countryCode.equals(selectedCountryCode, true)
                            val dotColor = if (isSelected) Color(0xFFFF4D9E) else Color(pin.accentHex)
                            if (isSelected) {
                                drawCircle(dotColor.copy(alpha = 0.38f), radius = 14f * beaconPulse, center = Offset(x, y))
                            }
                            drawCircle(Color(0xFF111111), radius = if (isSelected) 9.5f else 6.8f, center = Offset(x, y))
                            drawCircle(dotColor, radius = if (isSelected) 6.5f else 4.6f, center = Offset(x, y))
                        }
                    }
                    projectedPins = nextProj
                }

                // Crisp Neo-Brutal sphere outline
                drawCircle(Color(0xFFCCFF00), radius = radius, center = Offset(cx, cy), style = Stroke(width = 3.2f))
            }
        }

        // Quick-Jump Vector Flag Chips
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            pins.take(12).forEach { pin ->
                val active = pin.countryCode.equals(selectedCountryCode, true)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (active) Color(0xFFCCFF00) else tokens.palette.surface2)
                        .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                        .clickable {
                            autoSpin = false
                            yawDeg = (-pin.lonDeg).toFloat()
                            pitchDeg = (pin.latDeg * 0.65).toFloat().coerceIn(-55f, 55f)
                            onSelectCountry(pin)
                        }
                        .padding(horizontal = 7.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    BounzeNeoBrutalFlagBadge(countryCode = pin.countryCode, width = 22.dp, height = 15.dp)
                    Text(
                        text = pin.countryCode,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp
                        ),
                        color = if (active) Color(0xFF111111) else tokens.palette.ink
                    )
                }
            }
        }
    }
}
