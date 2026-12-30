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
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.online.BounzeBroadcastDirectoryEngine
import com.example.orng.online.GlobeCountryPin
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private fun DrawScope.drawStar5(cx: Float, cy: Float, outerR: Float, color: Color) {
    val innerR = outerR * 0.40f
    val path = Path()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outerR else innerR
        val angle = (-90.0 + i * 36.0) * PI / 180.0
        val x = cx + (cos(angle) * r).toFloat()
        val y = cy + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color)
}

/**
 * Complete Pure-Vector Neo-Brutalist World Flag Renderer covering ALL ~245 ISO-3166 alpha-2
 * countries & territories (ZERO emojis, ZERO external assets, crisp 100% vector geometry).
 */
@Composable
fun BounzeNeoBrutalFlagBadge(
    countryCode: String,
    width: Dp = 36.dp,
    height: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val raw = countryCode.uppercase(Locale.US).trim()
    val iso = when {
        raw.isBlank() || raw == "ALL" || raw == "GLOBAL" || raw == "WORLD" || raw == "INT" -> "ALL"
        else -> raw.take(2)
    }
    Box(
        modifier = modifier
            .size(width, height)
            .clip(RoundedCornerShape(6.dp))
            .background(tokens.palette.surface2)
            .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.55f), RoundedCornerShape(6.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            fun hTri(c1: Color, c2: Color, c3: Color) {
                drawRect(c1, Offset.Zero, Size(w, h / 3f + 0.6f))
                drawRect(c2, Offset(0f, h / 3f), Size(w, h / 3f + 0.6f))
                drawRect(c3, Offset(0f, 2f * h / 3f), Size(w, h / 3f + 0.6f))
            }
            fun vTri(c1: Color, c2: Color, c3: Color) {
                drawRect(c1, Offset.Zero, Size(w / 3f + 0.6f, h))
                drawRect(c2, Offset(w / 3f, 0f), Size(w / 3f + 0.6f, h))
                drawRect(c3, Offset(2f * w / 3f, 0f), Size(w / 3f + 0.6f, h))
            }
            fun hBi(top: Color, bot: Color) {
                drawRect(top, Offset.Zero, Size(w, h * 0.5f + 0.6f))
                drawRect(bot, Offset(0f, h * 0.5f), Size(w, h * 0.5f + 0.6f))
            }
            fun vBi(left: Color, right: Color) {
                drawRect(left, Offset.Zero, Size(w * 0.5f + 0.6f, h))
                drawRect(right, Offset(w * 0.5f, 0f), Size(w * 0.5f + 0.6f, h))
            }
            fun nordic(bg: Color, cross: Color, inner: Color? = null) {
                drawRect(bg, Offset.Zero, size)
                drawRect(cross, Offset(w * 0.27f, 0f), Size(w * 0.18f, h))
                drawRect(cross, Offset(0f, h * 0.37f), Size(w, h * 0.26f))
                if (inner != null) {
                    drawRect(inner, Offset(w * 0.31f, 0f), Size(w * 0.10f, h))
                    drawRect(inner, Offset(0f, h * 0.43f), Size(w, h * 0.14f))
                }
            }
            fun unionCanton(bg: Color, emblemColor: Color, multiStars: Boolean = true) {
                drawRect(bg, Offset.Zero, size)
                drawRect(Color(0xFF012169), Offset.Zero, Size(w * 0.48f, h * 0.54f))
                drawLine(Color.White, Offset.Zero, Offset(w * 0.48f, h * 0.54f), h * 0.08f)
                drawLine(Color.White, Offset(w * 0.48f, 0f), Offset(0f, h * 0.54f), h * 0.08f)
                drawRect(Color.White, Offset(w * 0.19f, 0f), Size(w * 0.10f, h * 0.54f))
                drawRect(Color.White, Offset(0f, h * 0.20f), Size(w * 0.48f, h * 0.14f))
                drawRect(Color(0xFFC8102E), Offset(w * 0.215f, 0f), Size(w * 0.05f, h * 0.54f))
                drawRect(Color(0xFFC8102E), Offset(0f, h * 0.235f), Size(w * 0.48f, h * 0.07f))
                if (multiStars) {
                    drawStar5(w * 0.74f, h * 0.28f, h * 0.10f, emblemColor)
                    drawStar5(w * 0.85f, h * 0.52f, h * 0.08f, emblemColor)
                    drawStar5(w * 0.72f, h * 0.76f, h * 0.09f, emblemColor)
                    drawStar5(w * 0.62f, h * 0.54f, h * 0.07f, emblemColor)
                } else {
                    drawCircle(emblemColor, h * 0.16f, Offset(w * 0.74f, h * 0.52f))
                }
            }
            fun chevron(c1: Color, c2: Color, c3: Color, triColor: Color, starColor: Color? = null) {
                hTri(c1, c2, c3)
                val tri = Path().apply { moveTo(0f, 0f); lineTo(w * 0.43f, h * 0.5f); lineTo(0f, h); close() }
                drawPath(tri, triColor)
                if (starColor != null) drawStar5(w * 0.15f, h * 0.5f, h * 0.15f, starColor)
            }
            fun diagSash(topLeftCol: Color, botRightCol: Color, sashCol: Color, trimCol: Color? = null) {
                drawRect(topLeftCol, Offset.Zero, size)
                val lower = Path().apply { moveTo(0f, h); lineTo(w, 0f); lineTo(w, h); close() }
                drawPath(lower, botRightCol)
                if (trimCol != null) drawLine(trimCol, Offset(0f, h), Offset(w, 0f), h * 0.34f)
                drawLine(sashCol, Offset(0f, h), Offset(w, 0f), h * 0.22f)
            }
            fun crescent(cx: Float, cy: Float, r: Float, fg: Color, bg: Color, withStar: Boolean = true) {
                drawCircle(fg, r, Offset(cx, cy))
                drawCircle(bg, r * 0.82f, Offset(cx + r * 0.28f, cy))
                if (withStar) drawStar5(cx + r * 0.92f, cy, r * 0.42f, fg)
            }
            fun stripesCanton(stripeA: Color, stripeB: Color, count: Int, cantonCol: Color, starCol: Color? = null) {
                for (i in 0 until count) {
                    drawRect(if (i % 2 == 0) stripeA else stripeB, Offset(0f, i * h / count), Size(w, h / count + 0.6f))
                }
                drawRect(cantonCol, Offset.Zero, Size(w * 0.46f, h * 0.55f))
                if (starCol != null) drawStar5(w * 0.23f, h * 0.275f, h * 0.16f, starCol)
            }

            when (iso) {
                "ALL" -> {
                    drawRect(Color(0xFF141622), Offset.Zero, size)
                    drawCircle(Color(0xFFCCFF00), h * 0.36f, Offset(w * 0.5f, h * 0.5f), style = Stroke(2.2f))
                    drawLine(Color(0xFF7CD4FF), Offset(w * 0.22f, h * 0.5f), Offset(w * 0.78f, h * 0.5f), 1.8f)
                    drawLine(Color(0xFF7CD4FF), Offset(w * 0.5f, h * 0.14f), Offset(w * 0.5f, h * 0.86f), 1.8f)
                }

                // === EAST & SOUTHEAST ASIA ===
                "PH" -> {
                    hBi(Color(0xFF0038A8), Color(0xFFCE1126))
                    val tri = Path().apply { moveTo(0f, 0f); lineTo(w * 0.45f, h * 0.5f); lineTo(0f, h); close() }
                    drawPath(tri, Color.White)
                    val sx = w * 0.16f
                    val sy = h * 0.5f
                    val sunR = h * 0.105f
                    for (ray in 0 until 8) {
                        val a = ray * PI / 4.0
                        drawLine(
                            color = Color(0xFFFCD116),
                            start = Offset(sx, sy),
                            end = Offset(sx + (cos(a) * sunR * 2.05f).toFloat(), sy + (sin(a) * sunR * 2.05f).toFloat()),
                            strokeWidth = (h * 0.045f).coerceAtLeast(1.1f)
                        )
                    }
                    drawCircle(Color(0xFFFCD116), sunR, Offset(sx, sy))
                    drawStar5(w * 0.065f, h * 0.17f, h * 0.065f, Color(0xFFFCD116))
                    drawStar5(w * 0.065f, h * 0.83f, h * 0.065f, Color(0xFFFCD116))
                    drawStar5(w * 0.355f, h * 0.50f, h * 0.065f, Color(0xFFFCD116))
                }
                "JP" -> { drawRect(Color.White, Offset.Zero, size); drawCircle(Color(0xFFBC002D), h * 0.30f, Offset(w * 0.5f, h * 0.5f)) }
                "KR" -> {
                    drawRect(Color.White, Offset.Zero, size)
                    val cx = w * 0.5f
                    val cy = h * 0.5f
                    val r = h * 0.25f
                    drawArc(Color(0xFFCD2E3A), 180f, 180f, true, Offset(cx - r, cy - r), Size(r * 2f, r * 2f))
                    drawArc(Color(0xFF0047A0), 0f, 180f, true, Offset(cx - r, cy - r), Size(r * 2f, r * 2f))
                    drawCircle(Color(0xFFCD2E3A), r * 0.5f, Offset(cx - r * 0.5f, cy))
                    drawCircle(Color(0xFF0047A0), r * 0.5f, Offset(cx + r * 0.5f, cy))
                    val barW = (h * 0.055f).coerceAtLeast(1.0f)
                    listOf(
                        Pair(Offset(w * 0.15f, h * 0.22f), Offset(w * 0.25f, h * 0.12f)),
                        Pair(Offset(w * 0.18f, h * 0.28f), Offset(w * 0.28f, h * 0.18f)),
                        Pair(Offset(w * 0.75f, h * 0.12f), Offset(w * 0.85f, h * 0.22f)),
                        Pair(Offset(w * 0.72f, h * 0.18f), Offset(w * 0.82f, h * 0.28f)),
                        Pair(Offset(w * 0.15f, h * 0.78f), Offset(w * 0.25f, h * 0.88f)),
                        Pair(Offset(w * 0.18f, h * 0.72f), Offset(w * 0.28f, h * 0.82f)),
                        Pair(Offset(w * 0.75f, h * 0.88f), Offset(w * 0.85f, h * 0.78f)),
                        Pair(Offset(w * 0.72f, h * 0.82f), Offset(w * 0.82f, h * 0.72f)),
                    ).forEach { (p1, p2) ->
                        drawLine(Color(0xFF111111), p1, p2, barW)
                    }
                }
                "TW" -> {
                    drawRect(Color(0xFFFE0000), Offset.Zero, size)
                    drawRect(Color(0xFF000095), Offset.Zero, Size(w * 0.5f, h * 0.52f))
                    drawCircle(Color.White, h * 0.14f, Offset(w * 0.25f, h * 0.26f))
                }
                "CN" -> {
                    drawRect(Color(0xFFDE2910), Offset.Zero, size)
                    drawStar5(w * 0.20f, h * 0.30f, h * 0.17f, Color(0xFFFFDE00))
                    drawStar5(w * 0.36f, h * 0.18f, h * 0.06f, Color(0xFFFFDE00))
                    drawStar5(w * 0.41f, h * 0.31f, h * 0.06f, Color(0xFFFFDE00))
                    drawStar5(w * 0.39f, h * 0.45f, h * 0.06f, Color(0xFFFFDE00))
                    drawStar5(w * 0.33f, h * 0.54f, h * 0.06f, Color(0xFFFFDE00))
                }
                "HK" -> { drawRect(Color(0xFFDE2910), Offset.Zero, size); drawStar5(w * 0.5f, h * 0.5f, h * 0.28f, Color.White) }
                "MO" -> { drawRect(Color(0xFF00785E), Offset.Zero, size); drawCircle(Color.White, h * 0.22f, Offset(w * 0.5f, h * 0.58f)); drawStar5(w * 0.5f, h * 0.24f, h * 0.10f, Color(0xFFFFDE00)) }
                "SG" -> { hBi(Color(0xFFEF3340), Color.White); crescent(w * 0.24f, h * 0.26f, h * 0.14f, Color.White, Color(0xFFEF3340), true) }
                "ID", "MC" -> hBi(Color(0xFFCE1126), Color.White)
                "MY" -> {
                    stripesCanton(Color(0xFFCC0001), Color.White, 7, Color(0xFF010066), null)
                    crescent(w * 0.20f, h * 0.28f, h * 0.14f, Color(0xFFFFCC00), Color(0xFF010066), true)
                }
                "TH" -> {
                    drawRect(Color(0xFFA51931), Offset.Zero, size)
                    drawRect(Color.White, Offset(0f, h * 0.17f), Size(w, h * 0.66f))
                    drawRect(Color(0xFF2D2A4A), Offset(0f, h * 0.33f), Size(w, h * 0.34f))
                }
                "VN" -> { drawRect(Color(0xFFDA251D), Offset.Zero, size); drawStar5(w * 0.5f, h * 0.5f, h * 0.28f, Color(0xFFFFFF00)) }
                "KH" -> {
                    drawRect(Color(0xFF032EA1), Offset.Zero, size)
                    drawRect(Color(0xFFE00025), Offset(0f, h * 0.25f), Size(w, h * 0.50f))
                    drawRect(Color.White, Offset(w * 0.34f, h * 0.38f), Size(w * 0.32f, h * 0.26f))
                }
                "LA" -> { drawRect(Color(0xFFCE1126), Offset.Zero, size); drawRect(Color(0xFF002868), Offset(0f, h * 0.25f), Size(w, h * 0.50f)); drawCircle(Color.White, h * 0.18f, Offset(w * 0.5f, h * 0.5f)) }
                "MM" -> { hTri(Color(0xFFFECB00), Color(0xFF34B233), Color(0xFFEA2839)); drawStar5(w * 0.5f, h * 0.5f, h * 0.26f, Color.White) }
                "BN" -> {
                    drawRect(Color(0xFFF7E017), Offset.Zero, size)
                    drawLine(Color.White, Offset(0f, h * 0.18f), Offset(w, h * 0.66f), h * 0.20f)
                    drawLine(Color(0xFF111111), Offset(0f, h * 0.36f), Offset(w, h * 0.84f), h * 0.20f)
                    drawCircle(Color(0xFFCF1126), h * 0.14f, Offset(w * 0.5f, h * 0.5f))
                }
                "TL" -> {
                    drawRect(Color(0xFFDC241F), Offset.Zero, size)
                    val yTri = Path().apply { moveTo(0f, 0f); lineTo(w * 0.50f, h * 0.5f); lineTo(0f, h); close() }
                    val bTri = Path().apply { moveTo(0f, 0f); lineTo(w * 0.34f, h * 0.5f); lineTo(0f, h); close() }
                    drawPath(yTri, Color(0xFFFFC726))
                    drawPath(bTri, Color(0xFF111111))
                    drawStar5(w * 0.12f, h * 0.5f, h * 0.13f, Color.White)
                }
                "KP" -> { drawRect(Color(0xFF024FA2), Offset.Zero, size); drawRect(Color.White, Offset(0f, h * 0.18f), Size(w, h * 0.64f)); drawRect(Color(0xFFED1C27), Offset(0f, h * 0.22f), Size(w, h * 0.56f)); drawCircle(Color.White, h * 0.18f, Offset(w * 0.34f, h * 0.5f)); drawStar5(w * 0.34f, h * 0.5f, h * 0.13f, Color(0xFFED1C27)) }
                "MN" -> { vTri(Color(0xFFDA2032), Color(0xFF0066B3), Color(0xFFDA2032)); drawCircle(Color(0xFFFFD900), h * 0.15f, Offset(w * 0.17f, h * 0.5f)) }

                // === SOUTH & CENTRAL ASIA ===
                "IN" -> { hTri(Color(0xFFFF9933), Color.White, Color(0xFF138808)); drawCircle(Color(0xFF000080), h * 0.13f, Offset(w * 0.5f, h * 0.5f), style = Stroke(1.8f)) }
                "PK" -> { drawRect(Color(0xFF01411C), Offset.Zero, size); drawRect(Color.White, Offset.Zero, Size(w * 0.26f, h)); crescent(w * 0.60f, h * 0.5f, h * 0.22f, Color.White, Color(0xFF01411C), true) }
                "BD" -> { drawRect(Color(0xFF006A4E), Offset.Zero, size); drawCircle(Color(0xFFF42A41), h * 0.28f, Offset(w * 0.45f, h * 0.5f)) }
                "LK" -> { drawRect(Color(0xFFFFBE29), Offset.Zero, size); drawRect(Color(0xFF00534E), Offset(w * 0.05f, h * 0.10f), Size(w * 0.15f, h * 0.80f)); drawRect(Color(0xFFEB7400), Offset(w * 0.20f, h * 0.10f), Size(w * 0.15f, h * 0.80f)); drawRect(Color(0xFF8D153A), Offset(w * 0.40f, h * 0.10f), Size(w * 0.55f, h * 0.80f)) }
                "NP" -> { drawRect(Color(0xFF003893), Offset.Zero, size); drawRect(Color(0xFFDC143C), Offset(w * 0.08f, h * 0.08f), Size(w * 0.84f, h * 0.84f)); drawCircle(Color.White, h * 0.16f, Offset(w * 0.36f, h * 0.65f)) }
                "BT" -> { diagSash(Color(0xFFFFD520), Color(0xFFFF4E12), Color.White); drawCircle(Color.White, h * 0.15f, Offset(w * 0.5f, h * 0.5f)) }
                "MV" -> { drawRect(Color(0xFFD21034), Offset.Zero, size); drawRect(Color(0xFF007E3A), Offset(w * 0.16f, h * 0.20f), Size(w * 0.68f, h * 0.60f)); crescent(w * 0.52f, h * 0.5f, h * 0.18f, Color.White, Color(0xFF007E3A), false) }
                "KZ" -> { drawRect(Color(0xFF00AFCA), Offset.Zero, size); drawCircle(Color(0xFFFEC50C), h * 0.20f, Offset(w * 0.52f, h * 0.46f)); drawRect(Color(0xFFFEC50C), Offset(w * 0.06f, h * 0.12f), Size(w * 0.08f, h * 0.76f)) }
                "UZ" -> { hTri(Color(0xFF0099B5), Color.White, Color(0xFF1EB53A)); drawRect(Color(0xFFCE1126), Offset(0f, h * 0.32f), Size(w, h * 0.04f)); drawRect(Color(0xFFCE1126), Offset(0f, h * 0.65f), Size(w, h * 0.04f)) }
                "KG" -> { drawRect(Color(0xFFE8112D), Offset.Zero, size); drawCircle(Color(0xFFFFEF00), h * 0.24f, Offset(w * 0.5f, h * 0.5f)) }
                "TJ" -> { hTri(Color(0xFFCC0000), Color.White, Color(0xFF006600)); drawCircle(Color(0xFFF8C300), h * 0.12f, Offset(w * 0.5f, h * 0.5f)) }
                "TM" -> { drawRect(Color(0xFF00843D), Offset.Zero, size); drawRect(Color(0xFFD22630), Offset(w * 0.14f, 0f), Size(w * 0.16f, h)); crescent(w * 0.45f, h * 0.28f, h * 0.14f, Color.White, Color(0xFF00843D), false) }
                "AF" -> vTri(Color(0xFF111111), Color(0xFFBF0000), Color(0xFF009900))

                // === AMERICAS & CARIBBEAN ===
                "US", "UM" -> {
                    stripesCanton(Color(0xFFB22234), Color.White, 7, Color(0xFF3C3B6E), null)
                    for (r in 0..2) for (c in 0..2) drawCircle(Color.White, 1.3f, Offset(w * (0.09f + c * 0.13f), h * (0.12f + r * 0.15f)))
                }
                "CA" -> {
                    drawRect(Color(0xFFD80621), Offset.Zero, Size(w * 0.25f, h))
                    drawRect(Color.White, Offset(w * 0.25f, 0f), Size(w * 0.50f, h))
                    drawRect(Color(0xFFD80621), Offset(w * 0.75f, 0f), Size(w * 0.25f, h))
                    val leaf = Path().apply {
                        moveTo(w * 0.50f, h * 0.14f)
                        lineTo(w * 0.54f, h * 0.30f)
                        lineTo(w * 0.62f, h * 0.26f)
                        lineTo(w * 0.59f, h * 0.42f)
                        lineTo(w * 0.68f, h * 0.40f)
                        lineTo(w * 0.62f, h * 0.56f)
                        lineTo(w * 0.65f, h * 0.62f)
                        lineTo(w * 0.52f, h * 0.64f)
                        lineTo(w * 0.52f, h * 0.84f)
                        lineTo(w * 0.48f, h * 0.84f)
                        lineTo(w * 0.48f, h * 0.64f)
                        lineTo(w * 0.35f, h * 0.62f)
                        lineTo(w * 0.38f, h * 0.56f)
                        lineTo(w * 0.32f, h * 0.40f)
                        lineTo(w * 0.41f, h * 0.42f)
                        lineTo(w * 0.38f, h * 0.26f)
                        lineTo(w * 0.46f, h * 0.30f)
                        close()
                    }
                    drawPath(leaf, Color(0xFFD80621))
                }
                "MX" -> { vTri(Color(0xFF006847), Color.White, Color(0xFFCE1126)); drawCircle(Color(0xFF8B5A2B), h * 0.14f, Offset(w * 0.5f, h * 0.5f)) }
                "GL" -> {
                    hBi(Color.White, Color(0xFFD00C33))
                    val topHalf = Path().apply { addArc(Rect(w * 0.22f, h * 0.22f, w * 0.58f, h * 0.78f), 180f, 180f); close() }
                    val botHalf = Path().apply { addArc(Rect(w * 0.22f, h * 0.22f, w * 0.58f, h * 0.78f), 0f, 180f); close() }
                    drawPath(topHalf, Color(0xFFD00C33))
                    drawPath(botHalf, Color.White)
                }
                "BR" -> {
                    drawRect(Color(0xFF009C3B), Offset.Zero, size)
                    val dia = Path().apply { moveTo(w * 0.5f, h * 0.11f); lineTo(w * 0.89f, h * 0.5f); lineTo(w * 0.5f, h * 0.89f); lineTo(w * 0.11f, h * 0.5f); close() }
                    drawPath(dia, Color(0xFFFFDF00))
                    drawCircle(Color(0xFF002776), h * 0.21f, Offset(w * 0.5f, h * 0.5f))
                    drawArc(Color.White, 195f, 150f, false, Offset(w * 0.35f, h * 0.42f), Size(w * 0.30f, h * 0.26f), style = Stroke(width = (h * 0.055f).coerceAtLeast(1.1f)))
                }
                "AR" -> { hTri(Color(0xFF74ACDF), Color.White, Color(0xFF74ACDF)); drawCircle(Color(0xFFF6B40E), h * 0.14f, Offset(w * 0.5f, h * 0.5f)) }
                "CO" -> { drawRect(Color(0xFFFCD116), Offset.Zero, Size(w, h * 0.5f)); drawRect(Color(0xFF003893), Offset(0f, h * 0.5f), Size(w, h * 0.25f)); drawRect(Color(0xFFCE1126), Offset(0f, h * 0.75f), Size(w, h * 0.25f)) }
                "VE" -> { hTri(Color(0xFFFCE300), Color(0xFF0033A0), Color(0xFFEF3340)); drawStar5(w * 0.5f, h * 0.5f, h * 0.10f, Color.White) }
                "EC" -> { drawRect(Color(0xFFFFDD00), Offset.Zero, Size(w, h * 0.5f)); drawRect(Color(0xFF034EA2), Offset(0f, h * 0.5f), Size(w, h * 0.25f)); drawRect(Color(0xFFED1C24), Offset(0f, h * 0.75f), Size(w, h * 0.25f)); drawCircle(Color(0xFF8B5A2B), h * 0.12f, Offset(w * 0.5f, h * 0.5f)) }
                "CL" -> { hBi(Color.White, Color(0xFFD52B1E)); drawRect(Color(0xFF0039A6), Offset.Zero, Size(w * 0.36f, h * 0.5f)); drawStar5(w * 0.18f, h * 0.25f, h * 0.13f, Color.White) }
                "PE" -> vTri(Color(0xFFD91023), Color.White, Color(0xFFD91023))
                "BO" -> hTri(Color(0xFFD52B1E), Color(0xFFF9E300), Color(0xFF007934))
                "PY" -> { hTri(Color(0xFFD52B1E), Color.White, Color(0xFF0038A8)); drawCircle(Color(0xFFF9E300), h * 0.11f, Offset(w * 0.5f, h * 0.5f)) }
                "UY" -> { stripesCanton(Color.White, Color(0xFF0038A8), 5, Color.White, null); drawCircle(Color(0xFFFCD116), h * 0.15f, Offset(w * 0.20f, h * 0.27f)) }
                "GY" -> {
                    drawRect(Color(0xFF009E49), Offset.Zero, size)
                    val yTri = Path().apply { moveTo(0f, 0f); lineTo(w, h * 0.5f); lineTo(0f, h); close() }
                    val rTri = Path().apply { moveTo(0f, 0f); lineTo(w * 0.48f, h * 0.5f); lineTo(0f, h); close() }
                    drawPath(yTri, Color(0xFFFCD116))
                    drawPath(rTri, Color(0xFFCE1126))
                }
                "SR" -> { drawRect(Color(0xFF377E3F), Offset.Zero, size); drawRect(Color.White, Offset(0f, h * 0.20f), Size(w, h * 0.60f)); drawRect(Color(0xFFB40A2D), Offset(0f, h * 0.28f), Size(w, h * 0.44f)); drawStar5(w * 0.5f, h * 0.5f, h * 0.18f, Color(0xFFECC81D)) }
                "CU", "PR" -> {
                    val stripe = if (iso == "CU") Color(0xFF002A8F) else Color(0xFFED0000)
                    val triC = if (iso == "CU") Color(0xFFCF142B) else Color(0xFF0050F0)
                    for (i in 0 until 5) drawRect(if (i % 2 == 0) stripe else Color.White, Offset(0f, i * h / 5f), Size(w, h / 5f + 0.6f))
                    val tri = Path().apply { moveTo(0f, 0f); lineTo(w * 0.44f, h * 0.5f); lineTo(0f, h); close() }
                    drawPath(tri, triC)
                    drawStar5(w * 0.15f, h * 0.5f, h * 0.14f, Color.White)
                }
                "DO" -> {
                    drawRect(Color(0xFF002D62), Offset.Zero, Size(w * 0.5f, h * 0.5f))
                    drawRect(Color(0xFFCE1126), Offset(w * 0.5f, 0f), Size(w * 0.5f, h * 0.5f))
                    drawRect(Color(0xFFCE1126), Offset(0f, h * 0.5f), Size(w * 0.5f, h * 0.5f))
                    drawRect(Color(0xFF002D62), Offset(w * 0.5f, h * 0.5f), Size(w * 0.5f, h * 0.5f))
                    drawRect(Color.White, Offset(w * 0.43f, 0f), Size(w * 0.14f, h))
                    drawRect(Color.White, Offset(0f, h * 0.40f), Size(w, h * 0.20f))
                }
                "HT" -> { hBi(Color(0xFF00209F), Color(0xFFD21034)); drawRect(Color.White, Offset(w * 0.40f, h * 0.36f), Size(w * 0.20f, h * 0.28f)) }
                "JM" -> {
                    drawRect(Color(0xFF009B3A), Offset.Zero, size)
                    val lTri = Path().apply { moveTo(0f, 0f); lineTo(w * 0.46f, h * 0.5f); lineTo(0f, h); close() }
                    val rTri = Path().apply { moveTo(w, 0f); lineTo(w * 0.54f, h * 0.5f); lineTo(w, h); close() }
                    drawPath(lTri, Color(0xFF111111))
                    drawPath(rTri, Color(0xFF111111))
                    drawLine(Color(0xFFFED100), Offset.Zero, Offset(w, h), h * 0.18f)
                    drawLine(Color(0xFFFED100), Offset(w, 0f), Offset(0f, h), h * 0.18f)
                }
                "BS" -> chevron(Color(0xFF00778B), Color(0xFFFFC72C), Color(0xFF00778B), Color(0xFF111111))
                "BB" -> { vTri(Color(0xFF00267F), Color(0xFFFFC726), Color(0xFF00267F)); drawCircle(Color(0xFF111111), h * 0.14f, Offset(w * 0.5f, h * 0.5f)) }
                "TT" -> { drawRect(Color(0xFFDA1A35), Offset.Zero, size); drawLine(Color.White, Offset.Zero, Offset(w, h), h * 0.30f); drawLine(Color(0xFF111111), Offset.Zero, Offset(w, h), h * 0.18f) }
                "BZ" -> { drawRect(Color(0xFF171696), Offset.Zero, size); drawRect(Color(0xFFD90F19), Offset.Zero, Size(w, h * 0.14f)); drawRect(Color(0xFFD90F19), Offset(0f, h * 0.86f), Size(w, h * 0.14f)); drawCircle(Color.White, h * 0.24f, Offset(w * 0.5f, h * 0.5f)) }
                "CR" -> { drawRect(Color(0xFF002B7F), Offset.Zero, size); drawRect(Color.White, Offset(0f, h * 0.18f), Size(w, h * 0.64f)); drawRect(Color(0xFFCE1126), Offset(0f, h * 0.34f), Size(w, h * 0.32f)) }
                "PA" -> { drawRect(Color.White, Offset.Zero, size); drawRect(Color(0xFFD21034), Offset(w * 0.5f, 0f), Size(w * 0.5f, h * 0.5f)); drawRect(Color(0xFF005293), Offset(0f, h * 0.5f), Size(w * 0.5f, h * 0.5f)); drawStar5(w * 0.25f, h * 0.25f, h * 0.11f, Color(0xFF005293)); drawStar5(w * 0.75f, h * 0.75f, h * 0.11f, Color(0xFFD21034)) }
                "GT" -> vTri(Color(0xFF4997D0), Color.White, Color(0xFF4997D0))
                "HN" -> { hTri(Color(0xFF00BCE4), Color.White, Color(0xFF00BCE4)); drawStar5(w * 0.5f, h * 0.5f, h * 0.10f, Color(0xFF00BCE4)) }
                "SV", "NI" -> { hTri(Color(0xFF0073CF), Color.White, Color(0xFF0073CF)); drawCircle(Color(0xFFD4AF37), h * 0.11f, Offset(w * 0.5f, h * 0.5f)) }
                "AG" -> { drawRect(Color(0xFFCE1126), Offset.Zero, size); val t = Path().apply { moveTo(0f, 0f); lineTo(w, 0f); lineTo(w * 0.5f, h); close() }; drawPath(t, Color(0xFF111111)); drawRect(Color(0xFF0072C6), Offset(w * 0.22f, h * 0.44f), Size(w * 0.56f, h * 0.22f)) }
                "DM" -> { drawRect(Color(0xFF006B3F), Offset.Zero, size); drawRect(Color(0xFFFCD116), Offset(w * 0.44f, 0f), Size(w * 0.12f, h)); drawRect(Color(0xFFFCD116), Offset(0f, h * 0.42f), Size(w, h * 0.16f)); drawCircle(Color(0xFFD41C30), h * 0.20f, Offset(w * 0.5f, h * 0.5f)) }
                "GD" -> { drawRect(Color(0xFFCE1126), Offset.Zero, size); drawRect(Color(0xFFFCD116), Offset(w * 0.12f, h * 0.14f), Size(w * 0.76f, h * 0.72f)); drawCircle(Color(0xFF007A5E), h * 0.18f, Offset(w * 0.5f, h * 0.5f)) }
                "KN" -> { diagSash(Color(0xFF009E49), Color(0xFFCE1126), Color(0xFF111111), Color(0xFFFCD116)); drawStar5(w * 0.34f, h * 0.66f, h * 0.10f, Color.White); drawStar5(w * 0.66f, h * 0.34f, h * 0.10f, Color.White) }
                "LC" -> { drawRect(Color(0xFF66CCFF), Offset.Zero, size); val b = Path().apply { moveTo(w * 0.5f, h * 0.14f); lineTo(w * 0.72f, h * 0.86f); lineTo(w * 0.28f, h * 0.86f); close() }; val y = Path().apply { moveTo(w * 0.5f, h * 0.46f); lineTo(w * 0.72f, h * 0.86f); lineTo(w * 0.28f, h * 0.86f); close() }; drawPath(b, Color(0xFF111111)); drawPath(y, Color(0xFFFCD116)) }
                "VC" -> { vTri(Color(0xFF0072C6), Color(0xFFFCD116), Color(0xFF009E60)); drawCircle(Color(0xFF009E60), h * 0.13f, Offset(w * 0.5f, h * 0.5f)) }
                "AW" -> { drawRect(Color(0xFF4189DD), Offset.Zero, size); drawRect(Color(0xFFF9D616), Offset(0f, h * 0.66f), Size(w, h * 0.10f)); drawStar5(w * 0.20f, h * 0.26f, h * 0.14f, Color(0xFFD21034)) }
                "CW" -> { drawRect(Color(0xFF002B7F), Offset.Zero, size); drawRect(Color(0xFFF9E814), Offset(0f, h * 0.64f), Size(w, h * 0.14f)); drawStar5(w * 0.24f, h * 0.28f, h * 0.13f, Color.White) }
                "SX" -> chevron(Color(0xFFE0162B), Color(0xFFE0162B), Color(0xFF003DA5), Color.White, Color(0xFFFCD116))
                "BQ" -> diagSash(Color(0xFFFCD116), Color(0xFF012A87), Color.White)
                "VI" -> { drawRect(Color.White, Offset.Zero, size); drawCircle(Color(0xFFFCD116), h * 0.24f, Offset(w * 0.5f, h * 0.5f)) }
                "BM" -> unionCanton(Color(0xFFCF142B), Color.White, false)
                "KY", "VG", "TC", "FK", "AI", "MS", "SH", "PN", "IO", "GS" -> unionCanton(Color(0xFF012169), Color(0xFFFCD116), false)

                // === EUROPE ===
                "GB" -> {
                    drawRect(Color(0xFF012169), Offset.Zero, size)
                    drawLine(Color.White, Offset.Zero, Offset(w, h), h * 0.22f)
                    drawLine(Color.White, Offset(w, 0f), Offset(0f, h), h * 0.22f)
                    drawLine(Color(0xFFC8102E), Offset.Zero, Offset(w, h), h * 0.10f)
                    drawLine(Color(0xFFC8102E), Offset(w, 0f), Offset(0f, h), h * 0.10f)
                    drawRect(Color.White, Offset(w * 0.40f, 0f), Size(w * 0.20f, h))
                    drawRect(Color.White, Offset(0f, h * 0.36f), Size(w, h * 0.28f))
                    drawRect(Color(0xFFC8102E), Offset(w * 0.44f, 0f), Size(w * 0.12f, h))
                    drawRect(Color(0xFFC8102E), Offset(0f, h * 0.42f), Size(w, h * 0.16f))
                }
                "FR", "GF", "GP", "MQ", "RE", "YT", "PM", "BL", "MF", "WF", "TF" -> vTri(Color(0xFF0055A4), Color.White, Color(0xFFEF4135))
                "IT" -> vTri(Color(0xFF009246), Color.White, Color(0xFFCE2B37))
                "IE" -> vTri(Color(0xFF169B62), Color.White, Color(0xFFFF883E))
                "BE" -> vTri(Color(0xFF111111), Color(0xFFFDDA24), Color(0xFFEF3340))
                "RO", "MD", "AD", "TD" -> vTri(Color(0xFF002B7F), Color(0xFFFCD116), Color(0xFFCE1126))
                "DE" -> hTri(Color(0xFF111111), Color(0xFFDD0000), Color(0xFFFFCE00))
                "ES" -> { drawRect(Color(0xFFAA151B), Offset.Zero, Size(w, h * 0.25f)); drawRect(Color(0xFFF1BF00), Offset(0f, h * 0.25f), Size(w, h * 0.50f)); drawRect(Color(0xFFAA151B), Offset(0f, h * 0.75f), Size(w, h * 0.25f)) }
                "PT" -> { drawRect(Color(0xFF006600), Offset.Zero, Size(w * 0.40f, h)); drawRect(Color(0xFFFF0000), Offset(w * 0.40f, 0f), Size(w * 0.60f, h)); drawCircle(Color(0xFFFFCC00), h * 0.20f, Offset(w * 0.40f, h * 0.5f)) }
                "NL" -> hTri(Color(0xFFAE1C28), Color.White, Color(0xFF21468B))
                "LU" -> hTri(Color(0xFFED2939), Color.White, Color(0xFF00A1DE))
                "RU" -> hTri(Color.White, Color(0xFF0039A6), Color(0xFFD52B1E))
                "UA" -> hBi(Color(0xFF0057B7), Color(0xFFFFDD00))
                "PL" -> hBi(Color.White, Color(0xFFDC143C))
                "CZ" -> { hBi(Color.White, Color(0xFFD7141A)); val tri = Path().apply { moveTo(0f, 0f); lineTo(w * 0.45f, h * 0.5f); lineTo(0f, h); close() }; drawPath(tri, Color(0xFF11457E)) }
                "SK", "SI", "HR", "RS" -> { hTri(Color.White, Color(0xFF0B4EA2), Color(0xFFEE1C25)); drawCircle(Color(0xFFFCD116), h * 0.11f, Offset(w * 0.34f, h * 0.5f)) }
                "AT" -> hTri(Color(0xFFED2939), Color.White, Color(0xFFED2939))
                "LV" -> hTri(Color(0xFF9E3039), Color.White, Color(0xFF9E3039))
                "HU" -> hTri(Color(0xFFCD2A3E), Color.White, Color(0xFF436F4D))
                "BG" -> hTri(Color.White, Color(0xFF00966E), Color(0xFFD62612))
                "LT" -> hTri(Color(0xFFFDB913), Color(0xFF006A44), Color(0xFFC1272D))
                "EE" -> hTri(Color(0xFF0072CE), Color(0xFF111111), Color.White)
                "SE" -> nordic(Color(0xFF006AA7), Color(0xFFFECC00))
                "FI" -> nordic(Color.White, Color(0xFF003580))
                "DK" -> nordic(Color(0xFFC8102E), Color.White)
                "NO", "SJ", "BV" -> nordic(Color(0xFFBA0C2F), Color.White, Color(0xFF00205B))
                "IS" -> nordic(Color(0xFF02529C), Color.White, Color(0xFFDC1E35))
                "FO" -> nordic(Color.White, Color(0xFF0065BD), Color(0xFFED2939))
                "AX" -> nordic(Color(0xFF0053A5), Color(0xFFFFCE00), Color(0xFFD21034))
                "CH" -> { drawRect(Color(0xFFFF0000), Offset.Zero, size); drawRect(Color.White, Offset(w * 0.42f, h * 0.18f), Size(w * 0.16f, h * 0.64f)); drawRect(Color.White, Offset(w * 0.28f, h * 0.38f), Size(w * 0.44f, h * 0.24f)) }
                "GR" -> {
                    stripesCanton(Color(0xFF0D5EAF), Color.White, 5, Color(0xFF0D5EAF), null)
                    drawRect(Color.White, Offset(w * 0.18f, 0f), Size(w * 0.08f, h * 0.55f))
                    drawRect(Color.White, Offset(0f, h * 0.22f), Size(w * 0.46f, h * 0.12f))
                }
                "MT" -> { vBi(Color.White, Color(0xFFCF142B)); drawCircle(Color(0xFFCCCCCC), h * 0.11f, Offset(w * 0.18f, h * 0.24f)) }
                "VA" -> vBi(Color(0xFFFFE000), Color.White)
                "SM" -> hBi(Color.White, Color(0xFF5EB6E4))
                "LI" -> hBi(Color(0xFF002B7F), Color(0xFFCE1126))
                "CY" -> { drawRect(Color.White, Offset.Zero, size); drawCircle(Color(0xFFD57800), h * 0.22f, Offset(w * 0.5f, h * 0.48f)) }
                "AL" -> { drawRect(Color(0xFFE41E20), Offset.Zero, size); drawCircle(Color(0xFF111111), h * 0.22f, Offset(w * 0.5f, h * 0.5f)) }
                "XK" -> { drawRect(Color(0xFF244AA5), Offset.Zero, size); drawCircle(Color(0xFFD0A650), h * 0.20f, Offset(w * 0.5f, h * 0.56f)); drawStar5(w * 0.5f, h * 0.22f, h * 0.09f, Color.White) }
                "ME" -> { drawRect(Color(0xFFC40308), Offset.Zero, size); drawRect(Color(0xFFD4AF37), Offset.Zero, size, style = Stroke(3f)); drawCircle(Color(0xFFD4AF37), h * 0.20f, Offset(w * 0.5f, h * 0.5f)) }
                "MK" -> { drawRect(Color(0xFFD20000), Offset.Zero, size); drawLine(Color(0xFFFFE600), Offset.Zero, Offset(w, h), 2.5f); drawLine(Color(0xFFFFE600), Offset(w, 0f), Offset(0f, h), 2.5f); drawCircle(Color(0xFFFFE600), h * 0.24f, Offset(w * 0.5f, h * 0.5f)) }
                "BA" -> { drawRect(Color(0xFF002395), Offset.Zero, size); val t = Path().apply { moveTo(w * 0.26f, 0f); lineTo(w * 0.80f, 0f); lineTo(w * 0.80f, h); close() }; drawPath(t, Color(0xFFFECB00)) }
                "BY" -> { drawRect(Color(0xFFCF101A), Offset.Zero, Size(w, h * 0.67f)); drawRect(Color(0xFF007C30), Offset(0f, h * 0.67f), Size(w, h * 0.33f)); drawRect(Color.White, Offset.Zero, Size(w * 0.14f, h)) }
                "GE" -> { drawRect(Color.White, Offset.Zero, size); drawRect(Color(0xFFFF0000), Offset(w * 0.43f, 0f), Size(w * 0.14f, h)); drawRect(Color(0xFFFF0000), Offset(0f, h * 0.38f), Size(w, h * 0.24f)) }
                "AM" -> hTri(Color(0xFFD90012), Color(0xFF0033A0), Color(0xFFF2A800))
                "AZ" -> { hTri(Color(0xFF00B5E2), Color(0xFFEF3340), Color(0xFF509E2F)); crescent(w * 0.48f, h * 0.5f, h * 0.12f, Color.White, Color(0xFFEF3340), true) }
                "GI" -> { drawRect(Color.White, Offset.Zero, Size(w, h * 0.68f)); drawRect(Color(0xFFDA000C), Offset(0f, h * 0.68f), Size(w, h * 0.32f)); drawRect(Color(0xFFDA000C), Offset(w * 0.36f, h * 0.24f), Size(w * 0.28f, h * 0.44f)) }
                "IM" -> { drawRect(Color(0xFFCF142B), Offset.Zero, size); drawCircle(Color(0xFFFFD84D), h * 0.22f, Offset(w * 0.5f, h * 0.5f)) }
                "JE" -> { drawRect(Color.White, Offset.Zero, size); drawLine(Color(0xFFCF142B), Offset.Zero, Offset(w, h), h * 0.18f); drawLine(Color(0xFFCF142B), Offset(w, 0f), Offset(0f, h), h * 0.18f) }
                "GG" -> { drawRect(Color.White, Offset.Zero, size); drawRect(Color(0xFFE8112D), Offset(w * 0.42f, 0f), Size(w * 0.16f, h)); drawRect(Color(0xFFE8112D), Offset(0f, h * 0.38f), Size(w, h * 0.24f)); drawRect(Color(0xFFF9DD16), Offset(w * 0.46f, h * 0.12f), Size(w * 0.08f, h * 0.76f)) }

                // === OCEANIA & PACIFIC ===
                "AU", "CC", "CX", "HM", "NF" -> unionCanton(Color(0xFF00008B), Color.White, true)
                "NZ", "CK", "NU", "TK" -> unionCanton(Color(0xFF00247D), Color(0xFFCC142B), true)
                "FJ" -> unionCanton(Color(0xFF68BFE5), Color(0xFFFFD100), false)
                "TV" -> unionCanton(Color(0xFF009CDE), Color(0xFFFFCE00), true)
                "PG" -> { drawRect(Color(0xFF111111), Offset.Zero, size); val t = Path().apply { moveTo(0f, 0f); lineTo(w, 0f); lineTo(w, h); close() }; drawPath(t, Color(0xFFCE1126)); drawStar5(w * 0.74f, h * 0.34f, h * 0.17f, Color(0xFFFCD116)) }
                "WS" -> { drawRect(Color(0xFFCE1126), Offset.Zero, size); drawRect(Color(0xFF002B7F), Offset.Zero, Size(w * 0.48f, h * 0.52f)); drawStar5(w * 0.24f, h * 0.26f, h * 0.12f, Color.White) }
                "TO" -> { drawRect(Color(0xFFC10000), Offset.Zero, size); drawRect(Color.White, Offset.Zero, Size(w * 0.46f, h * 0.50f)); drawRect(Color(0xFFC10000), Offset(w * 0.19f, h * 0.08f), Size(w * 0.08f, h * 0.34f)); drawRect(Color(0xFFC10000), Offset(w * 0.09f, h * 0.20f), Size(w * 0.28f, h * 0.10f)) }
                "SB" -> { diagSash(Color(0xFF0051BA), Color(0xFF215B33), Color(0xFFFCD116)); drawStar5(w * 0.22f, h * 0.24f, h * 0.11f, Color.White) }
                "VU" -> chevron(Color(0xFFD21034), Color(0xFF111111), Color(0xFF009543), Color(0xFF111111), Color(0xFFFDCE12))
                "PW" -> { drawRect(Color(0xFF0085CA), Offset.Zero, size); drawCircle(Color(0xFFFFD100), h * 0.28f, Offset(w * 0.44f, h * 0.5f)) }
                "FM" -> { drawRect(Color(0xFF75B2DD), Offset.Zero, size); drawStar5(w * 0.5f, h * 0.22f, h * 0.10f, Color.White); drawStar5(w * 0.5f, h * 0.78f, h * 0.10f, Color.White); drawStar5(w * 0.26f, h * 0.5f, h * 0.10f, Color.White); drawStar5(w * 0.74f, h * 0.5f, h * 0.10f, Color.White) }
                "MH" -> { diagSash(Color(0xFF003893), Color(0xFF003893), Color(0xFFDD7500), Color.White); drawStar5(w * 0.22f, h * 0.32f, h * 0.16f, Color.White) }
                "KI" -> { hBi(Color(0xFFCE1126), Color(0xFF003F87)); drawCircle(Color(0xFFFCD116), h * 0.22f, Offset(w * 0.5f, h * 0.46f)) }
                "NR" -> { drawRect(Color(0xFF002B7F), Offset.Zero, size); drawRect(Color(0xFFFFC61E), Offset(0f, h * 0.45f), Size(w, h * 0.10f)); drawStar5(w * 0.24f, h * 0.72f, h * 0.14f, Color.White) }
                "GU" -> { drawRect(Color(0xFF002B7F), Offset.Zero, size); drawRect(Color(0xFFCE1126), Offset.Zero, size, style = Stroke(3.5f)); drawCircle(Color(0xFF7CD4FF), h * 0.24f, Offset(w * 0.5f, h * 0.5f)) }
                "AS" -> { drawRect(Color(0xFF00205B), Offset.Zero, size); val t = Path().apply { moveTo(w, 0f); lineTo(0f, h * 0.5f); lineTo(w, h); close() }; drawPath(t, Color.White); drawLine(Color(0xFFBD1021), Offset(w, 0f), Offset(0f, h * 0.5f), 2.5f); drawLine(Color(0xFFBD1021), Offset(0f, h * 0.5f), Offset(w, h), 2.5f) }
                "MP" -> { drawRect(Color(0xFF0072CE), Offset.Zero, size); drawStar5(w * 0.5f, h * 0.5f, h * 0.24f, Color.White) }
                "PF" -> { hTri(Color(0xFFCE1126), Color.White, Color(0xFFCE1126)); drawCircle(Color(0xFFFFD84D), h * 0.16f, Offset(w * 0.5f, h * 0.5f)) }
                "NC" -> { hTri(Color(0xFF0035AD), Color(0xFFED4135), Color(0xFF009543)); drawCircle(Color(0xFFFAE600), h * 0.24f, Offset(w * 0.36f, h * 0.5f)) }

                // === MIDDLE EAST & NORTH AFRICA ===
                "TR" -> { drawRect(Color(0xFFE30A17), Offset.Zero, size); crescent(w * 0.42f, h * 0.5f, h * 0.24f, Color.White, Color(0xFFE30A17), true) }
                "IL" -> { drawRect(Color.White, Offset.Zero, size); drawRect(Color(0xFF0038B8), Offset(0f, h * 0.14f), Size(w, h * 0.14f)); drawRect(Color(0xFF0038B8), Offset(0f, h * 0.72f), Size(w, h * 0.14f)); drawCircle(Color(0xFF0038B8), h * 0.14f, Offset(w * 0.5f, h * 0.5f), style = Stroke(2f)) }
                "SA" -> { drawRect(Color(0xFF006C35), Offset.Zero, size); drawRect(Color.White, Offset(w * 0.22f, h * 0.44f), Size(w * 0.56f, h * 0.12f)) }
                "AE" -> { hTri(Color(0xFF00732F), Color.White, Color(0xFF111111)); drawRect(Color(0xFFFF0000), Offset.Zero, Size(w * 0.26f, h)) }
                "KW" -> chevron(Color(0xFF007A3D), Color.White, Color(0xFFCE1126), Color(0xFF111111))
                "JO", "PS", "EH" -> chevron(Color(0xFF111111), Color.White, Color(0xFF007A3D), Color(0xFFCE1126), if (iso == "JO") Color.White else null)
                "SD" -> chevron(Color(0xFFD21034), Color.White, Color(0xFF111111), Color(0xFF007229))
                "QA" -> { drawRect(Color(0xFF8D1B3D), Offset.Zero, size); drawRect(Color.White, Offset.Zero, Size(w * 0.30f, h)) }
                "BH" -> { drawRect(Color(0xFFCE1126), Offset.Zero, size); drawRect(Color.White, Offset.Zero, Size(w * 0.30f, h)) }
                "OM" -> { hTri(Color.White, Color(0xFFDB161B), Color(0xFF008000)); drawRect(Color(0xFFDB161B), Offset.Zero, Size(w * 0.28f, h)) }
                "LB" -> { hTri(Color(0xFFEE161F), Color.White, Color(0xFFEE161F)); drawCircle(Color(0xFF00A651), h * 0.16f, Offset(w * 0.5f, h * 0.5f)) }
                "EG", "IQ", "SY", "YE" -> { hTri(Color(0xFFCE1126), Color.White, Color(0xFF111111)); drawCircle(Color(0xFFC09300), h * 0.11f, Offset(w * 0.5f, h * 0.5f)) }
                "IR" -> { hTri(Color(0xFF239F40), Color.White, Color(0xFFDA0000)); drawCircle(Color(0xFFDA0000), h * 0.12f, Offset(w * 0.5f, h * 0.5f)) }
                "LY" -> { hTri(Color(0xFFE70013), Color(0xFF111111), Color(0xFF239E46)); crescent(w * 0.48f, h * 0.5f, h * 0.14f, Color.White, Color(0xFF111111), true) }
                "MA" -> { drawRect(Color(0xFFC1272D), Offset.Zero, size); drawStar5(w * 0.5f, h * 0.5f, h * 0.22f, Color(0xFF006233)) }
                "DZ" -> { vBi(Color(0xFF006233), Color.White); crescent(w * 0.50f, h * 0.5f, h * 0.22f, Color(0xFFD21034), Color.White, true) }
                "TN" -> { drawRect(Color(0xFFE70013), Offset.Zero, size); drawCircle(Color.White, h * 0.26f, Offset(w * 0.5f, h * 0.5f)); crescent(w * 0.50f, h * 0.5f, h * 0.16f, Color(0xFFE70013), Color.White, true) }
                "MR" -> { drawRect(Color(0xFF00A95C), Offset.Zero, size); drawRect(Color(0xFFD01C1F), Offset.Zero, Size(w, h * 0.16f)); drawRect(Color(0xFFD01C1F), Offset(0f, h * 0.84f), Size(w, h * 0.16f)); drawCircle(Color(0xFFFFD700), h * 0.20f, Offset(w * 0.5f, h * 0.52f)); drawCircle(Color(0xFF00A95C), h * 0.16f, Offset(w * 0.5f, h * 0.44f)) }

                // === SUB-SAHARAN AFRICA ===
                "ZA" -> chevron(Color(0xFFE03C31), Color(0xFF007749), Color(0xFF001489), Color(0xFF111111), Color(0xFFFFB81C))
                "SS" -> chevron(Color(0xFF111111), Color(0xFFDA121A), Color(0xFF078930), Color(0xFF0F47AF), Color(0xFFFCDD09))
                "NG" -> vTri(Color(0xFF008751), Color.White, Color(0xFF008751))
                "CI" -> vTri(Color(0xFFF77F00), Color.White, Color(0xFF009E60))
                "SN", "CM", "ML", "GN" -> {
                    val left = if (iso == "GN") Color(0xFFCE1126) else Color(0xFF00853F)
                    val right = if (iso == "GN") Color(0xFF009460) else Color(0xFFE31B23)
                    vTri(left, Color(0xFFFDEF42), right)
                    if (iso == "SN") drawStar5(w * 0.5f, h * 0.5f, h * 0.15f, Color(0xFF00853F))
                    if (iso == "CM") drawStar5(w * 0.5f, h * 0.5f, h * 0.15f, Color(0xFFFDEF42))
                }
                "GH" -> { hTri(Color(0xFFCE1126), Color(0xFFFCD116), Color(0xFF006B3F)); drawStar5(w * 0.5f, h * 0.5f, h * 0.15f, Color(0xFF111111)) }
                "ET" -> { hTri(Color(0xFF078930), Color(0xFFFCDD09), Color(0xFFDA121A)); drawCircle(Color(0xFF0F47AF), h * 0.18f, Offset(w * 0.5f, h * 0.5f)) }
                "KE" -> { hTri(Color(0xFF111111), Color(0xFFBB0000), Color(0xFF006600)); drawCircle(Color.White, h * 0.15f, Offset(w * 0.5f, h * 0.5f)) }
                "TZ" -> diagSash(Color(0xFF1EB53A), Color(0xFF00A3DD), Color(0xFF111111), Color(0xFFFCD116))
                "NA" -> { diagSash(Color(0xFF003580), Color(0xFF009543), Color(0xFFD21034), Color.White); drawCircle(Color(0xFFFFCE00), h * 0.14f, Offset(w * 0.22f, h * 0.26f)) }
                "CD" -> { diagSash(Color(0xFF007FFF), Color(0xFF007FFF), Color(0xFFCE1021), Color(0xFFF7D618)); drawStar5(w * 0.20f, h * 0.26f, h * 0.15f, Color(0xFFF7D618)) }
                "CG" -> diagSash(Color(0xFF009543), Color(0xFFDC241F), Color(0xFFFBDE4A))
                "UG" -> { hTri(Color(0xFF111111), Color(0xFFFCDC04), Color(0xFFD90000)); drawCircle(Color.White, h * 0.16f, Offset(w * 0.5f, h * 0.5f)) }
                "AO" -> { hBi(Color(0xFFCC092F), Color(0xFF111111)); drawCircle(Color(0xFFFFCB00), h * 0.16f, Offset(w * 0.5f, h * 0.5f)) }
                "BW" -> { drawRect(Color(0xFF75AADB), Offset.Zero, size); drawRect(Color.White, Offset(0f, h * 0.34f), Size(w, h * 0.32f)); drawRect(Color(0xFF111111), Offset(0f, h * 0.40f), Size(w, h * 0.20f)) }
                "MG" -> { drawRect(Color.White, Offset.Zero, Size(w * 0.34f, h)); drawRect(Color(0xFFFC3D32), Offset(w * 0.34f, 0f), Size(w * 0.66f, h * 0.5f)); drawRect(Color(0xFF007E3A), Offset(w * 0.34f, h * 0.5f), Size(w * 0.66f, h * 0.5f)) }
                "MU" -> { drawRect(Color(0xFFEA2839), Offset.Zero, Size(w, h * 0.25f)); drawRect(Color(0xFF1A206D), Offset(0f, h * 0.25f), Size(w, h * 0.25f)); drawRect(Color(0xFFFFD500), Offset(0f, h * 0.50f), Size(w, h * 0.25f)); drawRect(Color(0xFF00A551), Offset(0f, h * 0.75f), Size(w, h * 0.25f)) }
                "RW" -> { drawRect(Color(0xFF00A1DE), Offset.Zero, Size(w, h * 0.50f)); drawRect(Color(0xFFFAD201), Offset(0f, h * 0.50f), Size(w, h * 0.25f)); drawRect(Color(0xFF20603D), Offset(0f, h * 0.75f), Size(w, h * 0.25f)); drawCircle(Color(0xFFE5BE01), h * 0.13f, Offset(w * 0.78f, h * 0.24f)) }
                "BI" -> { drawRect(Color(0xFFCE1126), Offset.Zero, size); drawLine(Color.White, Offset.Zero, Offset(w, h), h * 0.18f); drawLine(Color.White, Offset(w, 0f), Offset(0f, h), h * 0.18f); drawCircle(Color.White, h * 0.24f, Offset(w * 0.5f, h * 0.5f)); drawStar5(w * 0.5f, h * 0.5f, h * 0.12f, Color(0xFF1EB53A)) }
                "ZM" -> { drawRect(Color(0xFF198A00), Offset.Zero, size); drawRect(Color(0xFFDE2010), Offset(w * 0.66f, h * 0.48f), Size(w * 0.11f, h * 0.52f)); drawRect(Color(0xFF111111), Offset(w * 0.77f, h * 0.48f), Size(w * 0.11f, h * 0.52f)); drawRect(Color(0xFFEF7D00), Offset(w * 0.88f, h * 0.48f), Size(w * 0.12f, h * 0.52f)) }
                "ZW" -> chevron(Color(0xFF006400), Color(0xFFFFD200), Color(0xFFD40000), Color.White, Color(0xFFD40000))
                "MZ" -> chevron(Color(0xFF007168), Color(0xFF111111), Color(0xFFFCE100), Color(0xFFD21034), Color(0xFFFCE100))
                "MW" -> { hTri(Color(0xFF111111), Color(0xFFCE1126), Color(0xFF339E35)); drawCircle(Color(0xFFCE1126), h * 0.14f, Offset(w * 0.5f, h * 0.26f)) }
                "SO" -> { drawRect(Color(0xFF4189DD), Offset.Zero, size); drawStar5(w * 0.5f, h * 0.5f, h * 0.26f, Color.White) }
                "DJ" -> chevron(Color(0xFF6AB2E7), Color(0xFF6AB2E7), Color(0xFF12AD2B), Color.White, Color(0xFFD7141A))
                "ER" -> { drawRect(Color(0xFF12AD2B), Offset.Zero, Size(w, h * 0.5f)); drawRect(Color(0xFF4189DD), Offset(0f, h * 0.5f), Size(w, h * 0.5f)); val t = Path().apply { moveTo(0f, 0f); lineTo(w, h * 0.5f); lineTo(0f, h); close() }; drawPath(t, Color(0xFFEA0437)); drawCircle(Color(0xFFFFC726), h * 0.14f, Offset(w * 0.24f, h * 0.5f)) }
                "LR" -> stripesCanton(Color(0xFFBF0A30), Color.White, 7, Color(0xFF002868), Color.White)
                "TG" -> stripesCanton(Color(0xFF006A4E), Color(0xFFFFCE00), 5, Color(0xFFD21034), Color.White)
                "BJ" -> { drawRect(Color(0xFF008751), Offset.Zero, Size(w * 0.40f, h)); drawRect(Color(0xFFFCD116), Offset(w * 0.40f, 0f), Size(w * 0.60f, h * 0.5f)); drawRect(Color(0xFFE8112D), Offset(w * 0.40f, h * 0.5f), Size(w * 0.60f, h * 0.5f)) }
                "BF" -> { hBi(Color(0xFFEF2B2D), Color(0xFF009E49)); drawStar5(w * 0.5f, h * 0.5f, h * 0.20f, Color(0xFFFCD116)) }
                "NE" -> { hTri(Color(0xFFE05206), Color.White, Color(0xFF0DB02B)); drawCircle(Color(0xFFE05206), h * 0.14f, Offset(w * 0.5f, h * 0.5f)) }
                "SL" -> hTri(Color(0xFF1EB53A), Color.White, Color(0xFF0072C6))
                "GA" -> hTri(Color(0xFF009E60), Color(0xFFFCD116), Color(0xFF3A75C4))
                "GM" -> { hTri(Color(0xFFCE1126), Color(0xFF0C1C8C), Color(0xFF3A7728)) }
                "GW" -> { drawRect(Color(0xFFCE1126), Offset.Zero, Size(w * 0.36f, h)); drawRect(Color(0xFFFCD116), Offset(w * 0.36f, 0f), Size(w * 0.64f, h * 0.5f)); drawRect(Color(0xFF009E49), Offset(w * 0.36f, h * 0.5f), Size(w * 0.64f, h * 0.5f)); drawStar5(w * 0.18f, h * 0.5f, h * 0.15f, Color(0xFF111111)) }
                "CV" -> { drawRect(Color(0xFF003893), Offset.Zero, size); drawRect(Color.White, Offset(0f, h * 0.56f), Size(w, h * 0.18f)); drawRect(Color(0xFFCF2027), Offset(0f, h * 0.62f), Size(w, h * 0.06f)); drawCircle(Color(0xFFF7D116), h * 0.16f, Offset(w * 0.38f, h * 0.64f), style = Stroke(2f)) }
                "CF" -> { drawRect(Color(0xFF003082), Offset.Zero, Size(w, h * 0.25f)); drawRect(Color.White, Offset(0f, h * 0.25f), Size(w, h * 0.25f)); drawRect(Color(0xFF289728), Offset(0f, h * 0.50f), Size(w, h * 0.25f)); drawRect(Color(0xFFFFCE00), Offset(0f, h * 0.75f), Size(w, h * 0.25f)); drawRect(Color(0xFFD21034), Offset(w * 0.42f, 0f), Size(w * 0.16f, h)) }
                "GQ" -> chevron(Color(0xFF3E9A00), Color.White, Color(0xFFE32118), Color(0xFF0073CE))
                "KM" -> chevron(Color(0xFFFFC61E), Color.White, Color(0xFF3A75C4), Color(0xFF3D8E33), Color.White)
                "ST" -> chevron(Color(0xFF12AD2B), Color(0xFFFFCE00), Color(0xFF12AD2B), Color(0xFFD21034))
                "SC" -> {
                    drawRect(Color(0xFF003D88), Offset.Zero, size)
                    val p2 = Path().apply { moveTo(0f, h); lineTo(w * 0.45f, 0f); lineTo(w, 0f); lineTo(w, h); close() }
                    val p3 = Path().apply { moveTo(0f, h); lineTo(w, 0f); lineTo(w, h); close() }
                    val p4 = Path().apply { moveTo(0f, h); lineTo(w, h * 0.55f); lineTo(w, h); close() }
                    drawPath(p2, Color(0xFFFCD856))
                    drawPath(p3, Color(0xFFD62828))
                    drawPath(p4, Color(0xFF007A3D))
                }
                "LS" -> { hTri(Color(0xFF00209F), Color.White, Color(0xFF009543)); drawCircle(Color(0xFF111111), h * 0.12f, Offset(w * 0.5f, h * 0.5f)) }
                "SZ" -> { drawRect(Color(0xFF3E5EB9), Offset.Zero, size); drawRect(Color(0xFFFFD900), Offset(0f, h * 0.20f), Size(w, h * 0.60f)); drawRect(Color(0xFFB10C0C), Offset(0f, h * 0.26f), Size(w, h * 0.48f)); drawCircle(Color.White, h * 0.15f, Offset(w * 0.5f, h * 0.5f)) }
                "AQ" -> { drawRect(Color(0xFF1B2F4A), Offset.Zero, size); drawCircle(Color.White, h * 0.26f, Offset(w * 0.5f, h * 0.5f)) }

                else -> {
                    val hash = kotlin.math.abs(iso.hashCode())
                    val swatches = listOf(
                        Color(0xFF0055A4), Color(0xFFCE1126), Color(0xFF008751),
                        Color(0xFFFCD116), Color(0xFF7CD4FF), Color(0xFFFF9DE2), Color(0xFFCCFF00)
                    )
                    val c1 = swatches[hash % swatches.size]
                    val c3 = swatches[(hash / 3 + 2) % swatches.size]
                    if (hash % 2 == 0) hTri(c1, Color.White, c3) else vTri(c1, Color.White, c3)
                    drawStar5(w * 0.5f, h * 0.5f, h * 0.16f, Color(0xFF111111))
                }
            }
        }
    }
}

/**
 * Interactive 60fps 3D World Globe + 2D Flat Broadcast Atlas for Live Radio & Live TV:
 * - 22 realistic multi-point continental & island landmass polygons
 * - 156+ interactive country beacons across all continents
 * - Live 3D Globe / 2D World Map toggle, zoom (0.75x to 2.2x), auto-spin, and built-in country search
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
    var velYaw by remember { mutableFloatStateOf(0f) }
    var velPitch by remember { mutableFloatStateOf(0f) }
    var zoomScale by remember { mutableFloatStateOf(1.06f) }
    var atlasPanX by remember { mutableFloatStateOf(0f) }
    var atlasPanY by remember { mutableFloatStateOf(0f) }
    var autoSpin by remember { mutableStateOf(true) }
    var flatAtlasMode by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var tappedCluster by remember { mutableStateOf<List<GlobeCountryPin>>(emptyList()) }

    val selectedPin = remember(selectedCountryCode, pins) {
        pins.firstOrNull { it.countryCode.equals(selectedCountryCode, true) }
    }

    LaunchedEffect(autoSpin, flatAtlasMode) {
        while (!flatAtlasMode) {
            delay(16L)
            if (autoSpin) {
                yawDeg = (yawDeg + 0.22f) % 360f
            } else if (abs(velYaw) > 0.01f || abs(velPitch) > 0.01f) {
                yawDeg = (yawDeg + velYaw) % 360f
                pitchDeg = (pitchDeg + velPitch).coerceIn(-78f, 78f)
                velYaw *= 0.91f
                velPitch *= 0.91f
            }
        }
    }

    val starfield = remember {
        List(72) { idx ->
            val sx = ((idx * 173 + 37) % 1000) / 1000f
            val sy = ((idx * 317 + 91) % 1000) / 1000f
            val r = if (idx % 5 == 0) 2.2f else if (idx % 3 == 0) 1.5f else 1.0f
            val a = if (idx % 4 == 0) 0.55f else 0.28f
            Triple(Offset(sx, sy), r, a)
        }
    }

    val pulseInf = rememberInfiniteTransition(label = "globePulse")
    val beaconPulse by pulseInf.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.55f,
        animationSpec = infiniteRepeatable(tween(1050, easing = LinearEasing), RepeatMode.Reverse),
        label = "beacon"
    )
    val planeFlightT by pulseInf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(8600, easing = LinearEasing), RepeatMode.Restart),
        label = "planeFlight"
    )

    // 38 high-detail multi-point continents, peninsulas & archipelagos (latDeg to lonDeg)
    val landmasses: List<List<Pair<Double, Double>>> = remember {
        listOf(
            // North & Central America (Alaska, Hudson Bay, Labrador, Florida, Yucatan, Baja)
            listOf(
                71.0 to -156.0, 69.5 to -136.0, 68.5 to -114.0, 64.0 to -94.0, 58.0 to -94.0,
                53.0 to -81.0, 62.0 to -77.5, 59.0 to -64.0, 52.0 to -55.5, 46.5 to -60.5,
                43.5 to -66.0, 41.0 to -70.0, 39.0 to -74.5, 35.0 to -75.5, 30.5 to -81.5,
                25.2 to -80.2, 26.0 to -82.0, 30.0 to -84.0, 29.0 to -90.0, 26.0 to -97.2,
                21.0 to -97.2, 18.5 to -94.0, 21.3 to -87.0, 17.5 to -88.2, 15.8 to -84.0,
                11.0 to -83.5, 9.0 to -78.0, 8.2 to -81.5, 11.0 to -85.8, 14.5 to -92.3,
                16.2 to -98.0, 20.5 to -105.5, 24.5 to -108.0, 31.2 to -114.0, 23.0 to -110.0,
                28.0 to -114.5, 32.5 to -117.2, 34.5 to -120.6, 38.0 to -123.0, 42.0 to -124.5,
                48.4 to -124.7, 54.5 to -130.5, 59.5 to -140.0, 60.5 to -151.0, 55.0 to -162.0,
                60.0 to -166.0, 65.5 to -168.0, 69.0 to -164.0
            ),
            // Baffin Island & Canadian Arctic Archipelago
            listOf(73.0 to -84.0, 70.5 to -69.0, 63.0 to -65.0, 65.0 to -76.0, 69.5 to -82.0),
            listOf(73.2 to -116.0, 72.5 to -102.0, 68.5 to -104.0, 69.5 to -117.0),
            listOf(51.5 to -55.5, 47.5 to -52.8, 46.8 to -55.8, 49.0 to -59.0), // Newfoundland
            // Greenland
            listOf(
                83.2 to -34.0, 81.0 to -16.0, 75.0 to -19.0, 68.5 to -27.0, 60.2 to -43.5,
                64.5 to -52.0, 72.0 to -56.0, 77.5 to -70.0, 81.5 to -58.0
            ),
            // Caribbean: Cuba, Hispaniola, Jamaica, Puerto Rico
            listOf(23.1 to -84.9, 22.8 to -79.0, 20.3 to -74.2, 19.8 to -77.5, 21.9 to -83.5),
            listOf(19.9 to -73.4, 19.6 to -69.2, 18.2 to -68.4, 17.6 to -71.5, 18.3 to -74.4),
            listOf(18.5 to -78.3, 18.4 to -76.2, 17.7 to -76.5, 17.9 to -78.1),
            listOf(18.5 to -67.2, 18.4 to -65.6, 17.9 to -65.8, 18.0 to -67.1),
            // South America
            listOf(
                11.8 to -72.0, 10.6 to -62.5, 7.5 to -58.5, 4.5 to -51.5, 0.0 to -49.5,
                -5.2 to -35.2, -10.0 to -36.0, -15.5 to -39.0, -22.9 to -42.0, -25.5 to -48.5,
                -33.5 to -53.2, -35.2 to -57.5, -39.0 to -62.0, -43.0 to -65.0, -49.0 to -67.5,
                -54.8 to -67.0, -55.5 to -70.0, -51.0 to -75.0, -44.0 to -74.5, -36.5 to -73.0,
                -24.0 to -70.6, -18.0 to -71.2, -12.0 to -77.2, -5.0 to -81.3, 1.0 to -80.0,
                5.5 to -77.5, 9.5 to -75.8
            ),
            // Iceland
            listOf(66.4 to -22.8, 66.2 to -14.5, 64.0 to -14.2, 63.4 to -19.0, 64.2 to -22.8),
            // Great Britain & Ireland
            listOf(58.6 to -5.1, 57.7 to -1.8, 55.6 to -1.6, 52.8 to 1.7, 51.1 to 1.4, 50.1 to -5.6, 52.0 to -5.0, 54.6 to -3.6, 56.5 to -5.8),
            listOf(55.3 to -7.4, 54.6 to -5.5, 52.2 to -6.3, 51.5 to -9.8, 53.6 to -10.1),
            // Scandinavia (Norway, Sweden, Finland)
            listOf(
                71.1 to 25.8, 70.0 to 31.0, 65.8 to 24.5, 60.2 to 29.0, 60.0 to 21.0,
                63.5 to 21.0, 65.5 to 22.0, 60.0 to 18.8, 55.4 to 13.0, 58.0 to 11.4,
                58.0 to 7.0, 62.0 to 5.0, 65.0 to 11.5, 68.5 to 15.0, 70.2 to 19.5
            ),
            // Mainland Europe (Iberia, France, Central, Balkans, Greece, Crimea)
            listOf(
                36.0 to -5.6, 37.0 to -9.0, 43.3 to -9.3, 43.4 to -1.7, 47.8 to -4.6,
                49.6 to -1.8, 51.1 to 2.2, 53.6 to 6.5, 54.4 to 10.2, 54.6 to 18.5,
                57.5 to 21.5, 59.8 to 28.5, 56.0 to 38.0, 47.2 to 39.0, 45.2 to 36.6,
                44.5 to 33.5, 46.4 to 30.8, 41.2 to 29.0, 40.5 to 24.0, 38.0 to 23.8,
                36.6 to 22.5, 39.5 to 20.0, 42.5 to 18.5, 45.5 to 13.5, 44.3 to 8.8,
                43.2 to 5.4, 42.4 to 3.2, 39.5 to -0.3, 36.7 to -2.2
            ),
            // Italy Peninsula, Sicily & Sardinia
            listOf(45.6 to 10.5, 44.4 to 12.6, 41.8 to 16.2, 40.1 to 18.5, 38.0 to 15.7, 39.8 to 15.8, 41.9 to 12.2, 44.4 to 8.9),
            listOf(38.2 to 15.6, 37.0 to 15.3, 36.7 to 14.0, 37.8 to 12.4, 38.1 to 13.5),
            listOf(41.2 to 9.4, 39.2 to 9.6, 39.0 to 8.4, 41.0 to 8.3),
            // Africa (Full Coastline + Horn + Cape)
            listOf(
                35.8 to -5.5, 36.8 to 3.0, 37.2 to 10.5, 33.5 to 11.2, 32.8 to 15.0,
                31.2 to 20.0, 31.6 to 25.5, 31.3 to 32.5, 27.8 to 34.0, 21.5 to 37.0,
                15.0 to 40.5, 11.8 to 43.5, 11.8 to 51.3, 5.0 to 48.5, -1.5 to 41.5,
                -10.5 to 40.5, -16.5 to 40.0, -25.8 to 32.8, -33.0 to 28.0, -34.8 to 20.0,
                -33.5 to 18.0, -26.0 to 15.0, -17.5 to 11.8, -6.0 to 12.2, 1.0 to 9.4,
                4.3 to 9.2, 6.3 to 3.4, 4.8 to -2.0, 4.5 to -7.6, 8.5 to -13.3,
                14.7 to -17.5, 21.0 to -17.0, 27.8 to -13.2, 33.5 to -7.6
            ),
            // Madagascar
            listOf(-12.0 to 49.3, -15.5 to 50.4, -20.0 to 48.8, -25.4 to 47.0, -25.1 to 44.0, -19.5 to 44.3, -15.5 to 46.2),
            // Arabia, Anatolia & Levant
            listOf(
                41.2 to 28.8, 41.5 to 41.5, 37.0 to 44.5, 30.0 to 48.5, 26.0 to 50.5,
                25.5 to 56.4, 22.5 to 59.8, 16.8 to 54.0, 12.6 to 43.5, 21.5 to 39.2,
                28.0 to 34.8, 31.5 to 34.4, 36.2 to 36.0, 36.5 to 29.0, 38.5 to 26.5
            ),
            // Mainland Eurasia, Siberia, Kamchatka, China, Indochina & India
            listOf(
                41.5 to 41.5, 47.0 to 40.0, 56.0 to 45.0, 67.5 to 42.0, 69.5 to 60.0,
                73.0 to 80.0, 77.2 to 104.0, 73.5 to 125.0, 70.5 to 152.0, 66.5 to 179.0,
                61.0 to 172.0, 51.0 to 156.8, 59.5 to 150.0, 54.0 to 139.0, 43.0 to 135.0,
                40.0 to 124.2, 38.8 to 118.0, 35.5 to 120.0, 31.2 to 122.0, 24.5 to 118.5,
                21.5 to 111.0, 20.8 to 106.8, 16.0 to 108.5, 10.5 to 107.0, 9.0 to 105.0,
                13.5 to 100.5, 6.0 to 103.5, 1.3 to 103.8, 5.5 to 100.2, 16.5 to 97.5,
                22.2 to 91.5, 21.5 to 87.5, 16.0 to 81.0, 8.1 to 77.5, 15.0 to 74.0,
                22.5 to 69.0, 25.2 to 66.5, 25.5 to 57.5, 30.0 to 48.5
            ),
            // Sri Lanka
            listOf(9.8 to 80.2, 7.5 to 81.8, 6.0 to 80.6, 7.2 to 79.8),
            // Korean Peninsula
            listOf(40.5 to 124.4, 42.2 to 130.4, 37.8 to 129.0, 35.1 to 129.1, 34.6 to 126.2, 37.5 to 126.4),
            // Japan: Hokkaido, Honshu, Kyushu/Shikoku
            listOf(45.4 to 141.9, 43.3 to 145.6, 41.8 to 141.0, 43.2 to 140.4),
            listOf(41.4 to 141.3, 38.2 to 141.5, 35.4 to 140.8, 34.4 to 136.8, 34.2 to 131.0, 35.6 to 133.5, 37.5 to 137.0, 40.5 to 140.0),
            listOf(33.8 to 130.8, 31.2 to 131.0, 31.4 to 130.1, 33.4 to 129.6),
            // Taiwan
            listOf(25.3 to 121.6, 23.8 to 121.6, 21.9 to 120.8, 23.4 to 120.1, 25.1 to 121.2),
            // Philippines: Luzon, Visayas, Mindanao
            listOf(18.6 to 120.8, 18.4 to 122.3, 15.2 to 121.6, 12.8 to 124.1, 13.3 to 122.0, 14.5 to 120.2, 16.5 to 120.3),
            listOf(11.8 to 122.0, 11.5 to 125.4, 9.6 to 125.0, 9.5 to 122.2),
            listOf(9.8 to 125.6, 7.2 to 126.5, 5.6 to 125.4, 6.8 to 122.0, 8.6 to 123.3),
            // Sumatra, Java, Borneo, Sulawesi, New Guinea
            listOf(5.8 to 95.3, 3.2 to 99.6, -1.0 to 104.2, -5.9 to 105.9, -4.5 to 102.5, 1.5 to 97.8),
            listOf(-6.1 to 105.8, -6.8 to 111.5, -8.5 to 114.5, -8.2 to 108.5, -7.0 to 106.2),
            listOf(7.0 to 117.2, 4.2 to 118.8, 1.0 to 118.5, -3.5 to 116.0, -3.2 to 111.0, 1.8 to 109.2, 5.0 to 114.8),
            listOf(1.6 to 125.0, -1.5 to 123.5, -5.2 to 122.5, -5.5 to 119.5, -0.5 to 119.8, 1.2 to 121.5),
            listOf(-0.8 to 131.2, -2.5 to 140.5, -6.5 to 147.8, -10.4 to 150.6, -9.2 to 146.5, -8.5 to 138.0, -4.5 to 134.0),
            // Australia & Tasmania
            listOf(
                -11.8 to 131.0, -12.4 to 136.8, -15.5 to 136.5, -16.8 to 141.0, -10.8 to 142.5,
                -19.0 to 146.8, -25.0 to 153.2, -33.5 to 151.6, -37.8 to 150.0, -38.8 to 144.0,
                -35.5 to 137.0, -32.0 to 132.5, -35.0 to 117.5, -31.8 to 115.6, -22.2 to 113.8,
                -18.0 to 122.2, -14.2 to 126.5
            ),
            listOf(-40.8 to 145.0, -41.2 to 148.2, -43.5 to 146.8, -42.5 to 145.2),
            // New Zealand: North Island & South Island
            listOf(-34.5 to 172.8, -37.7 to 178.5, -41.5 to 175.3, -39.2 to 173.8, -36.5 to 174.2),
            listOf(-40.6 to 172.6, -42.5 to 173.8, -46.6 to 168.4, -45.8 to 166.5, -42.5 to 171.2),
            // Antarctica Rim
            listOf(
                -65.0 to -60.0, -70.0 to -10.0, -68.0 to 40.0, -67.0 to 90.0,
                -66.5 to 140.0, -73.0 to 175.0, -74.0 to -130.0, -72.0 to -85.0
            )
        )
    }

    var projectedPins by remember { mutableStateOf<List<Triple<GlobeCountryPin, Offset, Float>>>(emptyList()) }

    val searchMatches = remember(searchQuery, pins) {
        val q = searchQuery.trim()
        if (q.isBlank()) emptyList()
        else pins.filter {
            it.countryName.contains(q, true) || it.countryCode.contains(q, true)
        }
    }

    fun focusAndSelectPin(pin: GlobeCountryPin) {
        autoSpin = false
        velYaw = 0f
        velPitch = 0f
        tappedCluster = emptyList()
        yawDeg = (-pin.lonDeg).toFloat()
        pitchDeg = (pin.latDeg * 0.65).toFloat().coerceIn(-68f, 68f)
        onSelectCountry(pin)
    }

    fun jumpToRegion(targetLat: Float, targetLon: Float) {
        autoSpin = false
        velYaw = 0f
        velPitch = 0f
        flatAtlasMode = false
        yawDeg = -targetLon
        pitchDeg = (targetLat * 0.65f).coerceIn(-65f, 65f)
        zoomScale = 1.25f
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(tokens.palette.surface),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header + 3D Globe / 2D Atlas Mode Toggle + Zoom / Spin controls (padded cleanly)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp),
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
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(tokens.palette.accent)
                        .border(1.5.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (flatAtlasMode) Icons.Rounded.Map else Icons.Rounded.Public,
                        contentDescription = null,
                        tint = tokens.palette.onAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = if (flatAtlasMode) "World Broadcast Atlas" else "3D Broadcast Globe",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = tokens.palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                    Text(
                        text = "${pins.size} nations · Pinch to zoom or tap beacon",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(tokens.palette.accent)
                        .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(8.dp))
                        .clickable {
                            flatAtlasMode = !flatAtlasMode
                            zoomScale = if (flatAtlasMode) 1.0f else 1.06f
                            atlasPanX = 0f
                            atlasPanY = 0f
                            tappedCluster = emptyList()
                        }
                        .padding(horizontal = 9.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (flatAtlasMode) "3D" else "2D",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = tokens.palette.onAccent
                    )
                }
                if (!flatAtlasMode) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (autoSpin) tokens.palette.accent else tokens.palette.surface2)
                            .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(8.dp))
                            .clickable { autoSpin = !autoSpin },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (autoSpin) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Auto-spin",
                            tint = if (autoSpin) tokens.palette.onAccent else tokens.palette.ink,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(tokens.palette.surface2)
                        .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(8.dp))
                        .clickable {
                            zoomScale = (zoomScale - 0.30f).coerceIn(0.85f, 4.5f)
                            if (zoomScale <= 1.05f) { atlasPanX = 0f; atlasPanY = 0f }
                        },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out", tint = tokens.palette.ink, modifier = Modifier.size(15.dp)) }
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(tokens.palette.surface2)
                        .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(8.dp))
                        .clickable { zoomScale = (zoomScale + 0.30f).coerceIn(0.85f, 4.5f) },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in", tint = tokens.palette.ink, modifier = Modifier.size(15.dp)) }
            }
        }

        // Quick Continent Jump Strip (padded cleanly)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            listOf(
                Triple("Americas", 16f, -84f),
                Triple("Europe", 49f, 14f),
                Triple("Africa", 2f, 20f),
                Triple("Asia", 32f, 102f),
                Triple("Pacific", -20f, 145f)
            ).forEach { (label, lat, lon) ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(tokens.palette.surface2)
                        .border(1.2.dp, tokens.palette.borderColor.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                        .clickable { jumpToRegion(lat, lon) }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.bodyFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        ),
                        color = tokens.palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }
            }
        }

        // TRUE EDGE-TO-EDGE Full-Bleed 3D Globe OR Pannable/Zoomable 2D World Atlas | ALL 247 countries clickable!
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(436.dp)
                .background(Color(0xFF070C18))
                .border(2.5.dp, Color(0xFF111111))
                .pointerInput(flatAtlasMode) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        autoSpin = false
                        if (zoom != 1f) {
                            zoomScale = (zoomScale * zoom).coerceIn(0.85f, 4.5f)
                        }
                        if (flatAtlasMode) {
                            val maxPanX = (size.width * (zoomScale - 1f) * 0.58f).coerceAtLeast(0f)
                            val maxPanY = (size.height * (zoomScale - 1f) * 0.58f).coerceAtLeast(0f)
                            atlasPanX = (atlasPanX + pan.x).coerceIn(-maxPanX, maxPanX)
                            atlasPanY = (atlasPanY + pan.y).coerceIn(-maxPanY, maxPanY)
                        } else {
                            val sensX = 0.38f / zoomScale.coerceAtLeast(1f)
                            val sensY = 0.32f / zoomScale.coerceAtLeast(1f)
                            val dx = pan.x * sensX
                            val dy = pan.y * sensY
                            yawDeg = (yawDeg + dx) % 360f
                            pitchDeg = (pitchDeg + dy).coerceIn(-78f, 78f)
                            velYaw = dx * 0.45f
                            velPitch = dy * 0.45f
                        }
                    }
                }
                .pointerInput(projectedPins) {
                    detectTapGestures { tapOffset ->
                        val visible = projectedPins
                            .filter { it.third > 0f }
                            .map { it to hypot((it.second.x - tapOffset.x).toDouble(), (it.second.y - tapOffset.y).toDouble()) }
                            .sortedBy { it.second }
                        val nearest = visible.firstOrNull()
                        if (nearest != null && nearest.second <= 48.0) {
                            val nearby = visible.filter { it.second <= 26.0 }.map { it.first.first }.take(10)
                            if (nearby.size > 1) {
                                autoSpin = false
                                tappedCluster = nearby
                            } else {
                                focusAndSelectPin(nearest.first.first)
                            }
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val cx = w * 0.5f
                val cy = h * 0.5f

                // Deep space backdrop & subtle starfield
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF101D3A), Color(0xFF070C18)),
                        center = Offset(cx, cy),
                        radius = maxOf(w, h) * 0.75f
                    ),
                    topLeft = Offset.Zero,
                    size = size
                )
                starfield.forEach { (pt, r, a) ->
                    drawCircle(Color.White.copy(alpha = a), radius = r, center = Offset(pt.x * w, pt.y * h))
                }

                if (flatAtlasMode) {
                    fun mapX(lon: Double): Float = cx + (((lon + 180.0) / 360.0 * w).toFloat() - cx) * zoomScale + atlasPanX
                    fun mapY(lat: Double): Float = cy + (((90.0 - lat) / 180.0 * h).toFloat() - cy) * zoomScale + atlasPanY

                    drawRect(Color(0xFF0A1E3D), Offset.Zero, size)
                    for (lat in -60..60 step 30) {
                        val y = mapY(lat.toDouble())
                        drawLine(Color.White.copy(alpha = 0.10f), Offset(0f, y), Offset(w, y), 1.0f)
                    }
                    // Tropics & Polar circles
                    listOf(23.5, -23.5, 66.5, -66.5).forEach { specialLat ->
                        val y = mapY(specialLat)
                        drawLine(Color(0xFF38BDF8).copy(alpha = 0.14f), Offset(0f, y), Offset(w, y), 0.9f)
                    }
                    for (lon in -150..150 step 30) {
                        val x = mapX(lon.toDouble())
                        drawLine(Color.White.copy(alpha = 0.10f), Offset(x, 0f), Offset(x, h), 1.0f)
                    }
                    drawLine(Color(0xFF6EE7B7).copy(alpha = 0.25f), Offset(0f, mapY(0.0)), Offset(w, mapY(0.0)), 1.3f)
                    drawLine(Color(0xFFFDE68A).copy(alpha = 0.20f), Offset(mapX(0.0), 0f), Offset(mapX(0.0), h), 1.1f)

                    landmasses.forEachIndexed { polyIdx, poly ->
                        val path = Path()
                        poly.forEachIndexed { idx, (la, lo) ->
                            val x = mapX(lo)
                            val y = mapY(la)
                            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        path.close()
                        val isAntarctica = polyIdx == landmasses.lastIndex
                        drawPath(path, if (isAntarctica) Color(0xFFDCECFB) else Color(0xFF287266))
                        drawPath(path, if (isAntarctica) Color(0xFF93C5FD) else Color(0xFF6EE7B7).copy(alpha = 0.72f), style = Stroke(width = 1.3f))
                    }

                    val nextProj = mutableListOf<Triple<GlobeCountryPin, Offset, Float>>()
                    pins.forEach { pin ->
                        val x = mapX(pin.lonDeg)
                        val y = mapY(pin.latDeg)
                        if (x in -16f..(w + 16f) && y in -16f..(h + 16f)) {
                            nextProj.add(Triple(pin, Offset(x, y), 1f))
                            val isSel = pin.countryCode.equals(selectedCountryCode, true)
                            val dotCol = if (isSel) Color(0xFFF59E0B) else Color(0xFF38BDF8)
                            if (isSel) {
                                drawCircle(dotCol.copy(alpha = 0.42f), radius = 14f * beaconPulse, center = Offset(x, y))
                            }
                            drawCircle(Color(0xFF06101F), radius = if (isSel) 7.4f else 4.0f, center = Offset(x, y))
                            drawCircle(dotCol, radius = if (isSel) 4.8f else 2.6f, center = Offset(x, y))
                        }
                    }
                    projectedPins = nextProj
                } else {
                    // Edge-to-Edge 3D Orthographic Editorial Broadcast Globe
                    val radius = (minOf(w, h) * 0.465f) * zoomScale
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

                    // Soft Atmospheric Fresnel Limb Glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF38BDF8).copy(alpha = 0.28f), Color(0xFF0EA5E9).copy(alpha = 0.08f), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = radius * 1.18f
                        ),
                        radius = radius * 1.18f,
                        center = Offset(cx, cy)
                    )
                    // Deep ocean gradient with crisp realistic daylight specular
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF1D4ED8), Color(0xFF0F2D6B), Color(0xFF071633)),
                            center = Offset(cx - radius * 0.30f, cy - radius * 0.30f),
                            radius = radius * 1.48f
                        ),
                        radius = radius,
                        center = Offset(cx, cy)
                    )

                    val sphereClip = Path().apply {
                        addOval(Rect(cx - radius, cy - radius, cx + radius, cy + radius))
                    }
                    clipPath(sphereClip) {
                        for (lat in -60..60 step 30) {
                            val path = Path()
                            var started = false
                            for (lon in -180..180 step 8) {
                                val (x, y, z) = project(lat.toDouble(), lon.toDouble())
                                if (z > 0f) {
                                    if (!started) { path.moveTo(x, y); started = true } else path.lineTo(x, y)
                                } else started = false
                            }
                            drawPath(
                                path,
                                color = if (lat == 0) Color(0xFF6EE7B7).copy(alpha = 0.26f) else Color.White.copy(alpha = 0.12f),
                                style = Stroke(width = if (lat == 0) 1.4f else 0.9f)
                            )
                        }
                        listOf(23.5, -23.5).forEach { tropic ->
                            val path = Path()
                            var started = false
                            for (lon in -180..180 step 10) {
                                val (x, y, z) = project(tropic, lon.toDouble())
                                if (z > 0f) {
                                    if (!started) { path.moveTo(x, y); started = true } else path.lineTo(x, y)
                                } else started = false
                            }
                            drawPath(path, Color(0xFF38BDF8).copy(alpha = 0.14f), style = Stroke(width = 0.9f))
                        }
                        for (lon in -180 until 180 step 30) {
                            val path = Path()
                            var started = false
                            for (lat in -85..85 step 7) {
                                val (x, y, z) = project(lat.toDouble(), lon.toDouble())
                                if (z > 0f) {
                                    if (!started) { path.moveTo(x, y); started = true } else path.lineTo(x, y)
                                } else started = false
                            }
                            drawPath(
                                path,
                                color = if (lon == 0) Color(0xFFFDE68A).copy(alpha = 0.22f) else Color.White.copy(alpha = 0.11f),
                                style = Stroke(width = if (lon == 0) 1.2f else 0.9f)
                            )
                        }

                        landmasses.forEachIndexed { polyIdx, poly ->
                            val pts = poly.map { (la, lo) -> project(la, lo) }
                            if (pts.any { it.third > 0f }) {
                                val path = Path()
                                pts.forEachIndexed { idx, (x, y, _) ->
                                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                }
                                path.close()
                                val isAntarctica = polyIdx == landmasses.lastIndex
                                drawPath(path, if (isAntarctica) Color(0xFFDCECFB) else Color(0xFF287266))
                                drawPath(path, if (isAntarctica) Color(0xFF93C5FD) else Color(0xFF6EE7B7).copy(alpha = 0.78f), style = Stroke(width = 1.5f))
                            }
                        }

                        // Orbital hemisphere terminator shading for crisp 3D sphere depth
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.Transparent, Color.Transparent, Color(0x66020612)),
                                center = Offset(cx - radius * 0.22f, cy - radius * 0.22f),
                                radius = radius * 1.06f
                            ),
                            radius = radius,
                            center = Offset(cx, cy)
                        )

                        val nextProj = mutableListOf<Triple<GlobeCountryPin, Offset, Float>>()
                        pins.forEach { pin ->
                            val (x, y, z) = project(pin.latDeg, pin.lonDeg)
                            nextProj.add(Triple(pin, Offset(x, y), z))
                            if (z > 0.06f) {
                                val isSel = pin.countryCode.equals(selectedCountryCode, true)
                                val dotCol = if (isSel) Color(0xFFF59E0B) else Color(0xFF38BDF8)
                                val depthScale = (0.78f + z * 0.28f).coerceIn(0.75f, 1.08f)
                                if (isSel) {
                                    drawCircle(dotCol.copy(alpha = 0.42f), radius = 16f * beaconPulse, center = Offset(x, y))
                                }
                                drawCircle(Color(0xFF040A16), radius = (if (isSel) 8.6f else 4.8f) * depthScale, center = Offset(x, y))
                                drawCircle(dotCol, radius = (if (isSel) 5.6f else 3.1f) * depthScale, center = Offset(x, y))
                            }
                        }
                        projectedPins = nextProj

                        // Animated Transcontinental Broadcast Plane + Curved Glowing Contrail Arc!
                        val flightT = planeFlightT
                        val destLat = (selectedPin?.latDeg ?: 14.6).toFloat()
                        val destLon = (selectedPin?.lonDeg ?: 121.0).toFloat()
                        val origLat = ((destLat + 34f).coerceIn(-58f, 62f))
                        val origLon = ((destLon - 68f + 540f) % 360f) - 180f
                        val arcSteps = 22
                        var prevPt: Offset? = null
                        for (s in 0..arcSteps) {
                            val u = s.toFloat() / arcSteps.toFloat()
                            val latI = (origLat + (destLat - origLat) * u + sin(u * PI).toFloat() * 14f).toDouble()
                            val lonI = (origLon + (destLon - origLon) * u).toDouble()
                            val (ax, ay, az) = project(latI, lonI)
                            if (az > 0.04f) {
                                val pt = Offset(ax, ay)
                                if (prevPt != null && u <= flightT) {
                                    drawLine(
                                        color = Color(0xFFCCFF00).copy(alpha = (0.20f + 0.65f * (u / flightT.coerceAtLeast(0.05f))).coerceIn(0.15f, 0.85f)),
                                        start = prevPt,
                                        end = pt,
                                        strokeWidth = 2.2f,
                                        cap = StrokeCap.Round
                                    )
                                }
                                prevPt = pt
                            } else {
                                prevPt = null
                            }
                        }
                        val planeLat = (origLat + (destLat - origLat) * flightT + sin(flightT * PI).toFloat() * 14f).toDouble()
                        val planeLon = (origLon + (destLon - origLon) * flightT).toDouble()
                        val nextT = (flightT + 0.03f).coerceAtMost(1f)
                        val nextLat = (origLat + (destLat - origLat) * nextT + sin(nextT * PI).toFloat() * 14f).toDouble()
                        val nextLon = (origLon + (destLon - origLon) * nextT).toDouble()
                        val (px, py, pz) = project(planeLat, planeLon)
                        val (nx, ny, _) = project(nextLat, nextLon)
                        if (pz > 0.05f) {
                            val headingRad = kotlin.math.atan2((ny - py).toDouble(), (nx - px).toDouble())
                            val headingDeg = Math.toDegrees(headingRad).toFloat() + 90f
                            val pSz = 9.5f * (0.85f + pz * 0.25f)
                            drawCircle(Color(0xFFCCFF00).copy(alpha = 0.28f), radius = pSz * 1.65f, center = Offset(px, py))
                            rotate(degrees = headingDeg, pivot = Offset(px, py)) {
                                val planePath = Path().apply {
                                    moveTo(px, py - pSz)
                                    lineTo(px + pSz * 0.22f, py - pSz * 0.22f)
                                    lineTo(px + pSz * 0.92f, py + pSz * 0.16f)
                                    lineTo(px + pSz * 0.92f, py + pSz * 0.36f)
                                    lineTo(px + pSz * 0.20f, py + pSz * 0.18f)
                                    lineTo(px + pSz * 0.16f, py + pSz * 0.68f)
                                    lineTo(px + pSz * 0.44f, py + pSz * 0.88f)
                                    lineTo(px + pSz * 0.44f, py + pSz)
                                    lineTo(px, py + pSz * 0.84f)
                                    lineTo(px - pSz * 0.44f, py + pSz)
                                    lineTo(px - pSz * 0.44f, py + pSz * 0.88f)
                                    lineTo(px - pSz * 0.16f, py + pSz * 0.68f)
                                    lineTo(px - pSz * 0.20f, py + pSz * 0.18f)
                                    lineTo(px - pSz * 0.92f, py + pSz * 0.36f)
                                    lineTo(px - pSz * 0.92f, py + pSz * 0.16f)
                                    lineTo(px - pSz * 0.22f, py - pSz * 0.22f)
                                    close()
                                }
                                drawPath(planePath, color = Color(0xFF06101F), style = Stroke(width = 2.4f))
                                drawPath(planePath, color = Color.White)
                            }
                        }
                    }

                    drawCircle(Color(0xFF7DD3FC).copy(alpha = 0.65f), radius = radius, center = Offset(cx, cy), style = Stroke(width = 2.0f))
                }
            }

            // Top-right Reset / Recenter Selected Nation button
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xDD0B1324))
                    .border(1.2.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(10.dp))
                    .clickable {
                        if (selectedPin != null) {
                            focusAndSelectPin(selectedPin)
                            zoomScale = 1.35f
                        } else {
                            zoomScale = 1.06f
                            atlasPanX = 0f
                            atlasPanY = 0f
                            autoSpin = true
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MyLocation,
                    contentDescription = "Center globe",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }

            // Live Selected Nation Telemetry Badge
            if (selectedPin != null) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xDD0B1324))
                        .border(1.2.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BounzeNeoBrutalFlagBadge(countryCode = selectedPin.countryCode, width = 28.dp, height = 19.dp)
                    Column {
                        Text(
                            text = "${selectedPin.countryName} (${selectedPin.countryCode})",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                        Text(
                            text = String.format(Locale.US, "%+.1f°, %+.1f° · %.1fx", selectedPin.latDeg, selectedPin.lonDeg, zoomScale),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.sp),
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                }
            }
        }

        // Built-in Live Country Search across ALL 247 nations
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.palette.surface2)
                .border(1.3.dp, tokens.palette.borderColor.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                .padding(horizontal = 11.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(16.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = "Search all ${pins.size} countries or tap directly on globe...",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.palette.ink
                    ),
                    cursorBrush = SolidColor(tokens.palette.accent),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (searchQuery.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Clear",
                    tint = tokens.palette.ink,
                    modifier = Modifier.size(16.dp).clickable { searchQuery = "" }
                )
            }
        }

        // Precision Disambiguation Strip
        val shownPins = if (searchQuery.isNotBlank()) searchMatches else tappedCluster
        if (shownPins.isNotEmpty()) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (searchQuery.isNotBlank()) "Matching Countries (${shownPins.size})" else "Select Country in Region",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    ),
                    color = tokens.palette.inkMuted
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    shownPins.take(24).forEach { pin ->
                        val active = pin.countryCode.equals(selectedCountryCode, true)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) tokens.palette.accent else tokens.palette.surface2)
                                .border(1.3.dp, tokens.palette.borderColor.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                .clickable { focusAndSelectPin(pin) }
                                .padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            BounzeNeoBrutalFlagBadge(countryCode = pin.countryCode, width = 22.dp, height = 15.dp)
                            Text(
                                text = "${pin.countryName} (${pin.countryCode})",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                ),
                                color = if (active) tokens.palette.onAccent else tokens.palette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
    }
}
