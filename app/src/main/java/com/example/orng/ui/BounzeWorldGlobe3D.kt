package com.example.orng.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.online.BounzeBroadcastDirectoryEngine
import com.example.orng.online.GlobeCountryPin
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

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


// =================================================================================================
// PART 2: SPHERICAL GEODESY, 3D VECTOR MATH, SOLAR EPHEMERIS & HORIZON-CLIPPED PROJECTION ENGINE
// =================================================================================================

private const val GLOBE_DEG_TO_RAD = PI / 180.0
private const val GLOBE_RAD_TO_DEG = 180.0 / PI
private const val EARTH_MEAN_RADIUS_KM = 6371.0088

private data class GlobeVec3(
    val x: Double,
    val y: Double,
    val z: Double
) {
    fun dot(other: GlobeVec3): Double = x * other.x + y * other.y + z * other.z

    fun cross(other: GlobeVec3): GlobeVec3 = GlobeVec3(
        y * other.z - z * other.y,
        z * other.x - x * other.z,
        x * other.y - y * other.x
    )

    fun length(): Double = sqrt(x * x + y * y + z * z)

    fun normalized(): GlobeVec3 {
        val len = length()
        return if (len > 1e-9) GlobeVec3(x / len, y / len, z / len) else GlobeVec3(0.0, 0.0, 1.0)
    }

    operator fun plus(other: GlobeVec3): GlobeVec3 = GlobeVec3(x + other.x, y + other.y, z + other.z)
    operator fun minus(other: GlobeVec3): GlobeVec3 = GlobeVec3(x - other.x, y - other.y, z - other.z)
    fun scaled(s: Double): GlobeVec3 = GlobeVec3(x * s, y * s, z * s)
}

private data class GeoCoord(
    val latDeg: Double,
    val lonDeg: Double
)

private data class GlobeCameraBasis(
    val yawRad: Double,
    val pitchRad: Double,
    val cosYaw: Double,
    val sinYaw: Double,
    val cosPitch: Double,
    val sinPitch: Double
) {
    fun worldToCamera(v: GlobeVec3): GlobeVec3 {
        // Rotate around Y by yawRad, then around X by pitchRad
        val x1 = v.x * cosYaw + v.z * sinYaw
        val z1 = -v.x * sinYaw + v.z * cosYaw
        val y2 = v.y * cosPitch - z1 * sinPitch
        val z2 = v.y * sinPitch + z1 * cosPitch
        return GlobeVec3(x1, y2, z2)
    }

    fun projectUnit(
        v: GlobeVec3,
        cx: Float,
        cy: Float,
        radius: Float,
        altitude: Double = 1.0
    ): Triple<Float, Float, Float> {
        val c = worldToCamera(v)
        val r = radius * altitude
        return Triple(
            (cx + c.x * r).toFloat(),
            (cy - c.y * r).toFloat(),
            c.z.toFloat()
        )
    }

    fun projectGeo(
        latDeg: Double,
        lonDeg: Double,
        cx: Float,
        cy: Float,
        radius: Float,
        altitude: Double = 1.0
    ): Triple<Float, Float, Float> {
        return projectUnit(geoToUnitVec(latDeg, lonDeg), cx, cy, radius, altitude)
    }
}

private fun makeGlobeCameraBasis(yawDeg: Float, pitchDeg: Float): GlobeCameraBasis {
    val yawRad = yawDeg * GLOBE_DEG_TO_RAD
    val pitchRad = pitchDeg * GLOBE_DEG_TO_RAD
    return GlobeCameraBasis(
        yawRad = yawRad,
        pitchRad = pitchRad,
        cosYaw = cos(yawRad),
        sinYaw = sin(yawRad),
        cosPitch = cos(pitchRad),
        sinPitch = sin(pitchRad)
    )
}

private fun geoToUnitVec(latDeg: Double, lonDeg: Double): GlobeVec3 {
    val lat = latDeg * GLOBE_DEG_TO_RAD
    val lon = lonDeg * GLOBE_DEG_TO_RAD
    val cosLat = cos(lat)
    return GlobeVec3(
        x = cosLat * sin(lon),
        y = sin(lat),
        z = cosLat * cos(lon)
    )
}

private fun unitVecToGeo(v: GlobeVec3): GeoCoord {
    val n = v.normalized()
    val lat = kotlin.math.asin(n.y.coerceIn(-1.0, 1.0)) * GLOBE_RAD_TO_DEG
    val lon = atan2(n.x, n.z) * GLOBE_RAD_TO_DEG
    return GeoCoord(lat, lon)
}

private fun normalizeLonDeg(lon: Float): Float {
    var v = (lon + 180f) % 360f
    if (v < 0f) v += 360f
    return v - 180f
}

private fun shortestAngleDeltaDeg(currentDeg: Float, targetDeg: Float): Float {
    var diff = (targetDeg - currentDeg) % 360f
    if (diff > 180f) diff -= 360f
    if (diff < -180f) diff += 360f
    return diff
}

/**
 * Computes real-time astronomical subsolar latitude (solar declination) and longitude
 * from UTC epoch milliseconds for accurate solar terminator and twilight shading.
 */
private fun computeSubsolarGeo(utcMillis: Long): GeoCoord {
    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcMillis
    }
    val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
    val hour = cal.get(Calendar.HOUR_OF_DAY)
    val minute = cal.get(Calendar.MINUTE)
    val second = cal.get(Calendar.SECOND)
    val utcHours = hour + minute / 60.0 + second / 3600.0
    // Equation of solar declination (axial tilt 23.44 deg, vernal equinox ~day 80)
    val declination = 23.44 * sin(2.0 * PI * (dayOfYear - 80.0) / 365.2422)
    // Subsolar meridian moves westward 15 degrees per hour from 0 deg at 12:00 UTC
    var subLon = (12.0 - utcHours) * 15.0
    while (subLon > 180.0) subLon -= 360.0
    while (subLon < -180.0) subLon += 360.0
    return GeoCoord(declination, subLon)
}

private fun formatUtcClock(utcMillis: Long): String {
    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcMillis
    }
    return String.format(
        Locale.US,
        "%02d:%02d:%02dZ",
        cal.get(Calendar.HOUR_OF_DAY),
        cal.get(Calendar.MINUTE),
        cal.get(Calendar.SECOND)
    )
}

private fun formatLatLonVernier(latDeg: Double, lonDeg: Double): String {
    val latHem = if (latDeg >= 0.0) "N" else "S"
    val lonHem = if (lonDeg >= 0.0) "E" else "W"
    return String.format(Locale.US, "%05.1f°%s %06.1f°%s", abs(latDeg), latHem, abs(lonDeg), lonHem)
}

/**
 * True spherical linear interpolation (SLERP) along the great circle between two unit vectors.
 */
private fun slerpUnitVec(a: GlobeVec3, b: GlobeVec3, t: Double): GlobeVec3 {
    val dot = a.dot(b).coerceIn(-1.0, 1.0)
    val omega = acos(dot)
    if (omega < 1e-4) {
        return GlobeVec3(
            a.x + (b.x - a.x) * t,
            a.y + (b.y - a.y) * t,
            a.z + (b.z - a.z) * t
        ).normalized()
    }
    val sinOmega = sin(omega)
    val wA = sin((1.0 - t) * omega) / sinOmega
    val wB = sin(t * omega) / sinOmega
    return GlobeVec3(
        a.x * wA + b.x * wB,
        a.y * wA + b.y * wB,
        a.z * wA + b.z * wB
    ).normalized()
}

private fun greatCircleDistanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val a = geoToUnitVec(lat1, lon1)
    val b = geoToUnitVec(lat2, lon2)
    val angle = acos(a.dot(b).coerceIn(-1.0, 1.0))
    return angle * EARTH_MEAN_RADIUS_KM
}

/**
 * Subdivides a closed geographic polygon along great-circle arcs so long continental segments
 * conform accurately to the 3D sphere curvature and never cut chords across the limb.
 */
private fun subdivideGeoPolygonToUnitVecs(
    ring: List<Pair<Double, Double>>,
    maxSegmentDeg: Double = 4.8
): List<GlobeVec3> {
    if (ring.size < 3) return emptyList()
    val result = ArrayList<GlobeVec3>(ring.size * 2)
    val n = ring.size
    for (i in 0 until n) {
        val (la1, lo1) = ring[i]
        val (la2, lo2) = ring[(i + 1) % n]
        val v1 = geoToUnitVec(la1, lo1)
        val v2 = geoToUnitVec(la2, lo2)
        val angleDeg = acos(v1.dot(v2).coerceIn(-1.0, 1.0)) * GLOBE_RAD_TO_DEG
        val steps = max(1, (angleDeg / maxSegmentDeg).roundToInt())
        result.add(v1)
        if (steps > 1) {
            for (s in 1 until steps) {
                val u = s.toDouble() / steps.toDouble()
                result.add(slerpUnitVec(v1, v2, u))
            }
        }
    }
    return result
}

private data class ClippedHorizonVertex(
    val x: Double,
    val y: Double,
    val kind: Int // 0 = interior front vertex, 1 = horizon EXIT, 2 = horizon ENTRY
)

/**
 * True Sutherland–Hodgman spherical front-hemisphere clipper (`z >= 0`) with smooth circular
 * limb-arc closing so continents, islands, and relief rings wrap gracefully around the 3D horizon.
 */
private fun buildHorizonClippedPath(
    worldVertices: List<GlobeVec3>,
    camera: GlobeCameraBasis,
    cx: Float,
    cy: Float,
    radius: Float
): Path? {
    val n = worldVertices.size
    if (n < 3) return null

    val camVerts = ArrayList<GlobeVec3>(n)
    var anyFront = false
    var allFront = true
    for (i in 0 until n) {
        val c = camera.worldToCamera(worldVertices[i])
        camVerts.add(c)
        if (c.z >= 0.0) anyFront = true else allFront = false
    }
    if (!anyFront) return null

    val path = Path()
    if (allFront) {
        for (i in 0 until n) {
            val c = camVerts[i]
            val sx = (cx + c.x * radius).toFloat()
            val sy = (cy - c.y * radius).toFloat()
            if (i == 0) path.moveTo(sx, sy) else path.lineTo(sx, sy)
        }
        path.close()
        return path
    }

    val clipped = ArrayList<ClippedHorizonVertex>(n + 8)
    for (i in 0 until n) {
        val a = camVerts[i]
        val b = camVerts[(i + 1) % n]
        val aIn = a.z >= 0.0
        val bIn = b.z >= 0.0

        if (aIn) {
            clipped.add(ClippedHorizonVertex(a.x, a.y, 0))
        }
        if (aIn && !bIn) {
            val denom = a.z - b.z
            val t = if (abs(denom) > 1e-9) (a.z / denom).coerceIn(0.0, 1.0) else 0.5
            val ix = a.x + (b.x - a.x) * t
            val iy = a.y + (b.y - a.y) * t
            val len = hypot(ix, iy).coerceAtLeast(1e-6)
            clipped.add(ClippedHorizonVertex(ix / len, iy / len, 1))
        } else if (!aIn && bIn) {
            val denom = b.z - a.z
            val t = if (abs(denom) > 1e-9) (-a.z / denom).coerceIn(0.0, 1.0) else 0.5
            val ix = a.x + (b.x - a.x) * t
            val iy = a.y + (b.y - a.y) * t
            val len = hypot(ix, iy).coerceAtLeast(1e-6)
            clipped.add(ClippedHorizonVertex(ix / len, iy / len, 2))
        }
    }

    if (clipped.size < 3) return null

    fun appendLimbArc(from: ClippedHorizonVertex, to: ClippedHorizonVertex) {
        val a1 = atan2(from.y, from.x)
        val a2 = atan2(to.y, to.x)
        var delta = a2 - a1
        while (delta > PI) delta -= 2.0 * PI
        while (delta < -PI) delta += 2.0 * PI
        val arcSteps = max(2, (abs(delta) * 14.0).roundToInt())
        for (s in 1..arcSteps) {
            val ang = a1 + delta * (s.toDouble() / arcSteps.toDouble())
            path.lineTo(
                (cx + cos(ang) * radius).toFloat(),
                (cy - sin(ang) * radius).toFloat()
            )
        }
    }

    val first = clipped[0]
    path.moveTo((cx + first.x * radius).toFloat(), (cy - first.y * radius).toFloat())
    for (i in 1 until clipped.size) {
        val prev = clipped[i - 1]
        val curr = clipped[i]
        if (prev.kind == 1 && curr.kind == 2) {
            appendLimbArc(prev, curr)
        } else {
            path.lineTo((cx + curr.x * radius).toFloat(), (cy - curr.y * radius).toFloat())
        }
    }
    if (clipped.last().kind == 1 && first.kind == 2) {
        appendLimbArc(clipped.last(), first)
    }
    path.close()
    return path
}

/**
 * Hardware Optical Lens Mode for the 3D Broadcast Globe & 2D World Atlas.
 */
private enum class GlobeLensMode(
    val shortLabel: String,
    val code: String,
    val ledColor: Color
) {
    DAYLIGHT("DAYLIGHT", "OPT-DAY", Color(0xFF38BDF8)),
    NIGHT("NIGHT", "OPT-NITE", Color(0xFFF59E0B)),
    RADAR("RADAR", "RF-SCAN", Color(0xFFA3E635))
}

private data class GlobeLensPalette(
    val spaceCenter: Color,
    val spaceEdge: Color,
    val atmoInner: Color,
    val atmoMid: Color,
    val oceanShallow: Color,
    val oceanMid: Color,
    val oceanAbyss: Color,
    val oceanBathymetryRing: Color,
    val specularColor: Color,
    val specularAlpha: Float,
    val landFill: Color,
    val landShadedFill: Color,
    val reliefFill: Color,
    val reliefStroke: Color,
    val coastHalo: Color,
    val coastStroke: Color,
    val iceFill: Color,
    val iceStroke: Color,
    val graticuleMinor: Color,
    val graticuleEquator: Color,
    val graticuleTropic: Color,
    val graticuleMeridian: Color,
    val terminatorTwilight: Color,
    val terminatorShadow: Color,
    val cityLightColor: Color,
    val arcPrimary: Color,
    val arcSecondary: Color,
    val arcPulseHead: Color,
    val contrailColor: Color,
    val planeHullColor: Color,
    val planeOutlineColor: Color,
    val pinIdle: Color,
    val pinActive: Color,
    val hubColor: Color,
    val rimRing: Color,
    val bezelTick: Color
)

private fun paletteForLens(mode: GlobeLensMode): GlobeLensPalette = when (mode) {
    GlobeLensMode.DAYLIGHT -> GlobeLensPalette(
        spaceCenter = Color(0xFF121826),
        spaceEdge = Color(0xFF07090F),
        atmoInner = Color(0xFF56CCF2),
        atmoMid = Color(0xFF1E64A8),
        oceanShallow = Color(0xFF1E568E),
        oceanMid = Color(0xFF10315B),
        oceanAbyss = Color(0xFF081A36),
        oceanBathymetryRing = Color(0xFF60A5FA).copy(alpha = 0.08f),
        specularColor = Color(0xFFE0F2FE),
        specularAlpha = 0.22f,
        landFill = Color(0xFF2D6A5E),
        landShadedFill = Color(0xFF1F4B45),
        reliefFill = Color(0xFF3E8470).copy(alpha = 0.55f),
        reliefStroke = Color(0xFF99E2C7).copy(alpha = 0.30f),
        coastHalo = Color(0xFF38BDF8).copy(alpha = 0.26f),
        coastStroke = Color(0xFF94E2CD).copy(alpha = 0.85f),
        iceFill = Color(0xFFD8E7F5),
        iceStroke = Color(0xFF93C5FD).copy(alpha = 0.82f),
        graticuleMinor = Color(0xFFCBD5E1).copy(alpha = 0.13f),
        graticuleEquator = Color(0xFF6EE7B7).copy(alpha = 0.42f),
        graticuleTropic = Color(0xFF7DD3FC).copy(alpha = 0.24f),
        graticuleMeridian = Color(0xFFFDE68A).copy(alpha = 0.28f),
        terminatorTwilight = Color(0xFFEA7C38),
        terminatorShadow = Color(0xFF040814),
        cityLightColor = Color(0xFFFBBF24),
        arcPrimary = Color(0xFFCCFF00),
        arcSecondary = Color(0xFF38BDF8),
        arcPulseHead = Color(0xFFFFFFFF),
        contrailColor = Color(0xFFF8FAFC),
        planeHullColor = Color(0xFFF8FAFC),
        planeOutlineColor = Color(0xFF090D16),
        pinIdle = Color(0xFF38BDF8),
        pinActive = Color(0xFFFF6B35),
        hubColor = Color(0xFFFACC15),
        rimRing = Color(0xFF7DD3FC).copy(alpha = 0.58f),
        bezelTick = Color(0xFF94A3B8).copy(alpha = 0.42f)
    )
    GlobeLensMode.NIGHT -> GlobeLensPalette(
        spaceCenter = Color(0xFF0D0E17),
        spaceEdge = Color(0xFF05060A),
        atmoInner = Color(0xFF6366F1),
        atmoMid = Color(0xFF1E1B4B),
        oceanShallow = Color(0xFF141C33),
        oceanMid = Color(0xFF0C1224),
        oceanAbyss = Color(0xFF060913),
        oceanBathymetryRing = Color(0xFF818CF8).copy(alpha = 0.08f),
        specularColor = Color(0xFFC7D2FE),
        specularAlpha = 0.11f,
        landFill = Color(0xFF1B2335),
        landShadedFill = Color(0xFF131926),
        reliefFill = Color(0xFF28334A).copy(alpha = 0.60f),
        reliefStroke = Color(0xFF64748B).copy(alpha = 0.34f),
        coastHalo = Color(0xFF6366F1).copy(alpha = 0.22f),
        coastStroke = Color(0xFF64748B).copy(alpha = 0.72f),
        iceFill = Color(0xFF334155),
        iceStroke = Color(0xFF94A3B8).copy(alpha = 0.55f),
        graticuleMinor = Color(0xFF94A3B8).copy(alpha = 0.11f),
        graticuleEquator = Color(0xFFF59E0B).copy(alpha = 0.34f),
        graticuleTropic = Color(0xFF818CF8).copy(alpha = 0.22f),
        graticuleMeridian = Color(0xFFFDE68A).copy(alpha = 0.22f),
        terminatorTwilight = Color(0xFFFB923C),
        terminatorShadow = Color(0xFF02040A),
        cityLightColor = Color(0xFFFCD34D),
        arcPrimary = Color(0xFFF59E0B),
        arcSecondary = Color(0xFF818CF8),
        arcPulseHead = Color(0xFFFEF3C7),
        contrailColor = Color(0xFFFDE68A),
        planeHullColor = Color(0xFFFEF3C7),
        planeOutlineColor = Color(0xFF05070E),
        pinIdle = Color(0xFF818CF8),
        pinActive = Color(0xFFF59E0B),
        hubColor = Color(0xFFFCD34D),
        rimRing = Color(0xFF818CF8).copy(alpha = 0.52f),
        bezelTick = Color(0xFF94A3B8).copy(alpha = 0.38f)
    )
    GlobeLensMode.RADAR -> GlobeLensPalette(
        spaceCenter = Color(0xFF09120D),
        spaceEdge = Color(0xFF040806),
        atmoInner = Color(0xFFA3E635),
        atmoMid = Color(0xFF14532D),
        oceanShallow = Color(0xFF0D2318),
        oceanMid = Color(0xFF081710),
        oceanAbyss = Color(0xFF040C08),
        oceanBathymetryRing = Color(0xFF4ADE80).copy(alpha = 0.11f),
        specularColor = Color(0xFFBEF264),
        specularAlpha = 0.08f,
        landFill = Color(0xFF133322),
        landShadedFill = Color(0xFF0D2619),
        reliefFill = Color(0xFF1C4B31).copy(alpha = 0.65f),
        reliefStroke = Color(0xFF86EFAC).copy(alpha = 0.38f),
        coastHalo = Color(0xFF4ADE80).copy(alpha = 0.24f),
        coastStroke = Color(0xFF86EFAC).copy(alpha = 0.88f),
        iceFill = Color(0xFF1A3A2B),
        iceStroke = Color(0xFFA3E635).copy(alpha = 0.72f),
        graticuleMinor = Color(0xFF4ADE80).copy(alpha = 0.16f),
        graticuleEquator = Color(0xFFCCFF00).copy(alpha = 0.54f),
        graticuleTropic = Color(0xFF4ADE80).copy(alpha = 0.30f),
        graticuleMeridian = Color(0xFFBEF264).copy(alpha = 0.34f),
        terminatorTwilight = Color(0xFF22C55E),
        terminatorShadow = Color(0xFF020704),
        cityLightColor = Color(0xFFCCFF00),
        arcPrimary = Color(0xFFCCFF00),
        arcSecondary = Color(0xFF4ADE80),
        arcPulseHead = Color(0xFFF7FEE7),
        contrailColor = Color(0xFFCCFF00),
        planeHullColor = Color(0xFFCCFF00),
        planeOutlineColor = Color(0xFF030A05),
        pinIdle = Color(0xFF4ADE80),
        pinActive = Color(0xFFFF5A1F),
        hubColor = Color(0xFFCCFF00),
        rimRing = Color(0xFF84CC16).copy(alpha = 0.68f),
        bezelTick = Color(0xFF86EFAC).copy(alpha = 0.48f)
    )
}

// =================================================================================================
// PART 3: HIGH-PRECISION WORLD CARTOGRAPHY, RELIEF CONTOURS, RELAY HUBS & STATION REGISTRY
// =================================================================================================

private enum class LandmassKind {
    CONTINENT,
    ISLAND,
    ARCHIPELAGO,
    ICE_SHEET
}

private data class RawLandmassSpec(
    val name: String,
    val kind: LandmassKind,
    val outerRing: List<Pair<Double, Double>>,
    val reliefContours: List<List<Pair<Double, Double>>> = emptyList()
)

private data class PrecomputedLandmass(
    val name: String,
    val kind: LandmassKind,
    val outerRaw: List<Pair<Double, Double>>,
    val outerUnitVecs: List<GlobeVec3>,
    val centroidVec: GlobeVec3,
    val reliefRaw: List<List<Pair<Double, Double>>>,
    val reliefUnitVecs: List<List<GlobeVec3>>
)

private data class BroadcastRelayHub(
    val code: String,
    val city: String,
    val countryCode: String,
    val latDeg: Double,
    val lonDeg: Double,
    val bandLabel: String,
    val callsign: String
) {
    val unitVec: GlobeVec3 = geoToUnitVec(latDeg, lonDeg)
}

private data class ContinentJumpTarget(
    val code: String,
    val label: String,
    val latDeg: Float,
    val lonDeg: Float,
    val defaultZoom: Float
)

private data class NightCityCluster(
    val latDeg: Double,
    val lonDeg: Double,
    val weight: Float
) {
    val unitVec: GlobeVec3 = geoToUnitVec(latDeg, lonDeg)
}

private data class StarfieldDot(
    val normX: Float,
    val normY: Float,
    val radiusPx: Float,
    val alpha: Float,
    val tintWarm: Boolean
)

private object BounzeWorldCartography {

    val continentTargets: List<ContinentJumpTarget> = listOf(
        ContinentJumpTarget("AM", "AMERICAS", 16f, -82f, 1.16f),
        ContinentJumpTarget("EU", "EUROPE", 49f, 14f, 1.38f),
        ContinentJumpTarget("AF", "AFRICA", 3f, 20f, 1.18f),
        ContinentJumpTarget("AS", "ASIA", 28f, 108f, 1.24f),
        ContinentJumpTarget("OC", "PACIFIC", -20f, 144f, 1.26f)
    )

    val globalRelayHubs: List<BroadcastRelayHub> = listOf(
        BroadcastRelayHub("TYO", "Tokyo", "JP", 35.6762, 139.6503, "91.6 FM", "JO-TYO"),
        BroadcastRelayHub("SEL", "Seoul", "KR", 37.5665, 126.9780, "95.9 FM", "HL-SEL"),
        BroadcastRelayHub("MNL", "Manila", "PH", 14.5995, 120.9842, "99.5 FM", "DW-MNL"),
        BroadcastRelayHub("LON", "London", "GB", 51.5072, -0.1276, "98.8 FM", "GB-LON"),
        BroadcastRelayHub("NYC", "New York", "US", 40.7128, -74.0060, "93.9 FM", "WN-NYC"),
        BroadcastRelayHub("PAR", "Paris", "FR", 48.8566, 2.3522, "96.4 FM", "FR-PAR"),
        BroadcastRelayHub("SYD", "Sydney", "AU", -33.8688, 151.2093, "105.7 FM", "VK-SYD"),
        BroadcastRelayHub("SAO", "Sao Paulo", "BR", -23.5505, -46.6333, "100.9 FM", "ZY-SAO")
    )

    // Calibrated metropolitan night-radiance clusters for authentic nocturnal illumination
    val nightCityClusters: List<NightCityCluster> = listOf(
        // East & Southeast Asia
        NightCityCluster(35.68, 139.69, 1.00f), // Tokyo
        NightCityCluster(34.69, 135.50, 0.85f), // Osaka-Kyoto
        NightCityCluster(37.57, 126.98, 0.95f), // Seoul
        NightCityCluster(35.18, 129.07, 0.72f), // Busan
        NightCityCluster(39.90, 116.41, 0.96f), // Beijing
        NightCityCluster(31.23, 121.47, 1.00f), // Shanghai
        NightCityCluster(22.32, 114.17, 0.95f), // Hong Kong / Pearl River
        NightCityCluster(25.03, 121.56, 0.84f), // Taipei
        NightCityCluster(14.60, 120.98, 0.90f), // Manila
        NightCityCluster(10.31, 123.89, 0.65f), // Cebu
        NightCityCluster(13.75, 100.50, 0.88f), // Bangkok
        NightCityCluster(10.82, 106.63, 0.80f), // Ho Chi Minh City
        NightCityCluster(21.03, 105.85, 0.72f), // Hanoi
        NightCityCluster(1.35, 103.82, 0.92f),  // Singapore
        NightCityCluster(3.14, 101.69, 0.80f),  // Kuala Lumpur
        NightCityCluster(-6.21, 106.85, 0.90f), // Jakarta
        // South & West Asia
        NightCityCluster(28.61, 77.21, 0.95f),  // Delhi
        NightCityCluster(19.08, 72.88, 0.92f),  // Mumbai
        NightCityCluster(12.97, 77.59, 0.78f),  // Bengaluru
        NightCityCluster(22.57, 88.36, 0.82f),  // Kolkata
        NightCityCluster(24.86, 67.00, 0.76f),  // Karachi
        NightCityCluster(25.20, 55.27, 0.90f),  // Dubai
        NightCityCluster(24.71, 46.68, 0.82f),  // Riyadh
        NightCityCluster(35.69, 51.39, 0.80f),  // Tehran
        NightCityCluster(41.01, 28.98, 0.92f),  // Istanbul
        // Europe
        NightCityCluster(51.51, -0.13, 0.98f),  // London
        NightCityCluster(48.86, 2.35, 0.96f),   // Paris
        NightCityCluster(52.37, 4.90, 0.88f),   // Amsterdam / Benelux
        NightCityCluster(52.52, 13.41, 0.86f),  // Berlin
        NightCityCluster(45.46, 9.19, 0.88f),   // Milan / Po Valley
        NightCityCluster(41.90, 12.50, 0.82f),  // Rome
        NightCityCluster(40.42, -3.70, 0.85f),  // Madrid
        NightCityCluster(41.39, 2.17, 0.78f),   // Barcelona
        NightCityCluster(55.76, 37.62, 0.95f),  // Moscow
        NightCityCluster(59.33, 18.07, 0.72f),  // Stockholm
        NightCityCluster(52.23, 21.01, 0.78f),  // Warsaw
        // Africa
        NightCityCluster(30.04, 31.24, 0.94f),  // Cairo / Nile Delta
        NightCityCluster(6.52, 3.38, 0.84f),    // Lagos
        NightCityCluster(-26.20, 28.05, 0.86f), // Johannesburg
        NightCityCluster(-33.92, 18.42, 0.72f), // Cape Town
        NightCityCluster(-1.29, 36.82, 0.72f),  // Nairobi
        NightCityCluster(33.57, -7.59, 0.76f),  // Casablanca
        // Americas
        NightCityCluster(40.71, -74.01, 1.00f), // New York / Northeast Corridor
        NightCityCluster(41.88, -87.63, 0.90f), // Chicago
        NightCityCluster(34.05, -118.24, 0.96f),// Los Angeles
        NightCityCluster(37.77, -122.42, 0.86f),// San Francisco
        NightCityCluster(29.76, -95.37, 0.86f), // Houston
        NightCityCluster(25.76, -80.19, 0.84f), // Miami
        NightCityCluster(43.65, -79.38, 0.88f), // Toronto
        NightCityCluster(19.43, -99.13, 0.95f), // Mexico City
        NightCityCluster(4.71, -74.07, 0.76f),  // Bogota
        NightCityCluster(-12.05, -77.04, 0.76f),// Lima
        NightCityCluster(-23.55, -46.63, 0.95f),// Sao Paulo
        NightCityCluster(-22.91, -43.17, 0.88f),// Rio de Janeiro
        NightCityCluster(-34.60, -58.38, 0.90f),// Buenos Aires
        NightCityCluster(-33.45, -70.67, 0.78f),// Santiago
        // Oceania
        NightCityCluster(-33.87, 151.21, 0.86f),// Sydney
        NightCityCluster(-37.81, 144.96, 0.82f),// Melbourne
        NightCityCluster(-27.47, 153.03, 0.72f),// Brisbane
        NightCityCluster(-36.85, 174.76, 0.74f) // Auckland
    )

    private val rawLandmasses: List<RawLandmassSpec> = listOf(
        // 1. NORTH & CENTRAL AMERICA (High-detail coastline + Rocky Mountain / Sierra Madre relief contour)
        RawLandmassSpec(
            name = "North America",
            kind = LandmassKind.CONTINENT,
            outerRing = listOf(
                71.3 to -156.8, 70.2 to -146.5, 69.5 to -137.0, 69.2 to -125.0, 68.5 to -114.0,
                67.8 to -102.0, 64.5 to -93.5, 60.0 to -94.8, 56.8 to -89.0, 52.5 to -81.0,
                55.5 to -77.0, 61.5 to -77.8, 62.5 to -73.0, 58.8 to -64.5, 53.6 to -56.0,
                50.2 to -60.0, 47.0 to -60.5, 44.6 to -63.6, 43.5 to -66.0, 44.5 to -68.2,
                41.8 to -70.0, 40.5 to -73.8, 38.8 to -75.0, 35.2 to -75.5, 32.8 to -79.9,
                30.4 to -81.4, 25.3 to -80.2, 25.8 to -81.7, 29.8 to -84.2, 30.2 to -88.2,
                29.1 to -89.4, 29.5 to -94.8, 26.0 to -97.2, 22.2 to -97.8, 19.2 to -96.1,
                18.5 to -93.2, 21.5 to -87.1, 18.5 to -88.2, 15.8 to -86.2, 15.0 to -83.2,
                11.0 to -83.6, 9.4 to -79.5, 8.2 to -77.8, 7.6 to -80.4, 8.6 to -83.2,
                10.8 to -85.8, 13.4 to -89.0, 14.8 to -92.4, 16.0 to -97.8, 18.8 to -104.0,
                21.5 to -105.6, 25.5 to -109.0, 31.6 to -114.5, 28.4 to -112.9, 23.0 to -109.7,
                24.5 to -112.0, 28.0 to -114.4, 32.5 to -117.1, 34.4 to -120.5, 37.8 to -122.6,
                40.4 to -124.4, 44.5 to -124.1, 48.4 to -124.7, 50.8 to -127.8, 54.4 to -130.6,
                58.2 to -136.5, 60.4 to -146.5, 59.5 to -151.5, 55.2 to -162.5, 57.5 to -158.0,
                60.2 to -166.0, 63.2 to -165.8, 65.6 to -168.0, 68.4 to -166.5, 70.6 to -160.0
            ),
            reliefContours = listOf(
                // Rocky Mountain & Cordillera Spine
                listOf(
                    63.5 to -146.0, 60.0 to -128.0, 54.0 to -120.0, 48.0 to -114.5,
                    41.5 to -107.0, 35.5 to -106.0, 29.0 to -107.5, 22.0 to -103.5,
                    26.0 to -108.5, 34.0 to -113.5, 42.0 to -115.5, 50.5 to -121.0, 58.0 to -131.5
                ),
                // Appalachian Ridge
                listOf(
                    45.0 to -70.5, 41.0 to -75.8, 36.5 to -81.5, 34.5 to -84.2,
                    37.5 to -82.8, 42.0 to -77.5, 45.8 to -72.2
                )
            )
        ),
        // 2. CANADIAN ARCTIC ARCHIPELAGO & NEWFOUNDLAND
        RawLandmassSpec(
            name = "Baffin Island",
            kind = LandmassKind.ISLAND,
            outerRing = listOf(
                73.6 to -85.0, 72.8 to -76.5, 69.8 to -67.5, 66.2 to -62.5, 62.6 to -65.0,
                64.2 to -73.0, 65.8 to -76.8, 69.6 to -82.2, 71.8 to -85.5
            )
        ),
        RawLandmassSpec(
            name = "Victoria Island",
            kind = LandmassKind.ISLAND,
            outerRing = listOf(
                73.3 to -116.5, 73.0 to -105.0, 70.0 to -102.0, 68.6 to -105.5, 69.2 to -115.5, 71.4 to -118.2
            )
        ),
        RawLandmassSpec(
            name = "Ellesmere Island",
            kind = LandmassKind.ICE_SHEET,
            outerRing = listOf(
                83.0 to -70.0, 82.0 to -62.0, 78.2 to -75.0, 76.2 to -82.0, 77.5 to -89.0, 81.5 to -84.0
            )
        ),
        RawLandmassSpec(
            name = "Newfoundland",
            kind = LandmassKind.ISLAND,
            outerRing = listOf(
                51.6 to -55.6, 49.5 to -53.8, 47.4 to -52.7, 46.6 to -55.6, 47.6 to -59.3, 50.2 to -57.6
            )
        ),
        // 3. GREENLAND (Detailed coastline + interior ice dome relief)
        RawLandmassSpec(
            name = "Greenland",
            kind = LandmassKind.ICE_SHEET,
            outerRing = listOf(
                83.5 to -33.0, 81.8 to -17.5, 77.5 to -18.5, 73.5 to -20.5, 69.5 to -23.5,
                65.6 to -36.5, 60.0 to -43.6, 62.5 to -50.2, 66.5 to -53.6, 70.8 to -54.5,
                74.8 to -57.5, 76.6 to -69.5, 79.8 to -66.0, 82.2 to -51.0
            ),
            reliefContours = listOf(
                listOf(
                    78.5 to -38.0, 75.0 to -29.0, 69.0 to -33.0, 65.0 to -44.0,
                    69.5 to -48.0, 75.5 to -49.0
                )
            )
        ),
        // 4. CARIBBEAN ARCHIPELAGO (Cuba, Hispaniola, Jamaica, Puerto Rico)
        RawLandmassSpec(
            name = "Cuba",
            kind = LandmassKind.ARCHIPELAGO,
            outerRing = listOf(
                23.2 to -84.9, 23.1 to -81.4, 22.2 to -78.2, 20.2 to -74.1,
                19.8 to -77.6, 21.4 to -79.4, 22.0 to -83.8
            )
        ),
        RawLandmassSpec(
            name = "Hispaniola",
            kind = LandmassKind.ARCHIPELAGO,
            outerRing = listOf(
                19.9 to -73.4, 19.7 to -70.6, 18.6 to -68.4, 17.6 to -71.5, 18.2 to -74.4, 19.1 to -72.8
            )
        ),
        RawLandmassSpec(
            name = "Jamaica",
            kind = LandmassKind.ARCHIPELAGO,
            outerRing = listOf(18.5 to -78.3, 18.4 to -76.2, 17.7 to -76.4, 17.9 to -78.1)
        ),
        RawLandmassSpec(
            name = "Puerto Rico",
            kind = LandmassKind.ARCHIPELAGO,
            outerRing = listOf(18.5 to -67.2, 18.4 to -65.6, 17.9 to -65.8, 18.0 to -67.1)
        ),
        // 5. SOUTH AMERICA (High-detail coast + Andes Cordillera & Brazilian Highlands relief)
        RawLandmassSpec(
            name = "South America",
            kind = LandmassKind.CONTINENT,
            outerRing = listOf(
                12.2 to -71.6, 10.9 to -68.0, 10.6 to -62.0, 8.8 to -60.0, 6.4 to -55.2,
                4.4 to -51.6, 0.2 to -49.6, -1.8 to -44.2, -5.1 to -35.2, -8.5 to -34.9,
                -13.0 to -38.5, -18.5 to -39.6, -22.9 to -42.0, -25.4 to -48.4, -30.5 to -50.4,
                -34.8 to -53.8, -35.6 to -57.4, -38.8 to -61.8, -42.8 to -64.4, -46.8 to -66.5,
                -51.8 to -68.8, -54.9 to -66.6, -55.6 to -69.5, -52.5 to -74.6, -47.0 to -75.4,
                -41.5 to -74.0, -36.6 to -73.1, -29.8 to -71.5, -23.5 to -70.6, -18.4 to -70.6,
                -14.2 to -76.2, -10.0 to -78.4, -4.8 to -81.3, -1.2 to -80.9, 2.0 to -78.8,
                6.2 to -77.6, 9.6 to -75.8
            ),
            reliefContours = listOf(
                // Andes Cordillera
                listOf(
                    8.0 to -74.0, 0.0 to -77.8, -10.0 to -76.0, -18.5 to -68.2,
                    -28.0 to -69.2, -39.0 to -71.4, -49.0 to -72.8, -46.0 to -71.0,
                    -32.0 to -67.8, -19.0 to -65.5, -9.0 to -73.5, 2.0 to -75.8
                ),
                // Brazilian Highlands
                listOf(
                    -8.0 to -45.0, -12.0 to -40.5, -20.5 to -44.0, -22.5 to -49.5,
                    -16.0 to -50.5, -10.0 to -48.5
                )
            )
        ),
        // 6. ICELAND
        RawLandmassSpec(
            name = "Iceland",
            kind = LandmassKind.ISLAND,
            outerRing = listOf(
                66.4 to -22.8, 66.2 to -15.2, 65.0 to -13.6, 63.4 to -18.8, 64.0 to -22.7, 65.5 to -24.2
            )
        ),
        // 7. UNITED KINGDOM & IRELAND
        RawLandmassSpec(
            name = "Great Britain",
            kind = LandmassKind.ISLAND,
            outerRing = listOf(
                58.6 to -4.8, 57.7 to -1.8, 56.0 to -2.6, 54.5 to -0.6, 52.8 to 1.7,
                51.2 to 1.4, 50.6 to -2.0, 50.1 to -5.6, 51.6 to -5.2, 53.3 to -4.4,
                54.8 to -3.6, 55.6 to -5.5, 57.4 to -6.0
            )
        ),
        RawLandmassSpec(
            name = "Ireland",
            kind = LandmassKind.ISLAND,
            outerRing = listOf(
                55.3 to -7.4, 54.6 to -5.5, 53.2 to -6.1, 52.1 to -6.4,
                51.5 to -9.8, 53.3 to -10.1, 54.4 to -8.6
            )
        ),
        // 8. SCANDINAVIA (Norway, Sweden, Finland)
        RawLandmassSpec(
            name = "Scandinavia",
            kind = LandmassKind.CONTINENT,
            outerRing = listOf(
                71.1 to 25.8, 70.2 to 31.1, 67.0 to 30.2, 65.8 to 24.5, 63.2 to 21.5,
                60.2 to 29.0, 59.9 to 22.8, 61.5 to 21.2, 65.5 to 22.2, 62.6 to 17.8,
                59.3 to 18.8, 56.2 to 16.0, 55.4 to 13.0, 57.8 to 11.6, 59.2 to 10.6,
                58.0 to 7.0, 60.5 to 5.0, 62.6 to 6.2, 65.0 to 11.6, 68.4 to 15.2, 70.2 to 19.6
            ),
            reliefContours = listOf(
                listOf(68.2 to 18.0, 64.5 to 13.8, 61.2 to 8.5, 60.4 to 7.0, 63.2 to 10.5, 67.0 to 15.6)
            )
        ),
        // 9. MAINLAND EUROPE (Iberia, France, Central, Balkans, Greece, Crimea + Alps relief)
        RawLandmassSpec(
            name = "Mainland Europe",
            kind = LandmassKind.CONTINENT,
            outerRing = listOf(
                36.0 to -5.6, 37.0 to -9.0, 41.2 to -8.8, 43.3 to -9.3, 43.4 to -1.8,
                46.2 to -1.4, 48.2 to -4.7, 49.6 to -1.8, 51.0 to 1.8, 53.3 to 5.5,
                54.4 to 8.8, 57.2 to 10.2, 54.4 to 10.6, 54.4 to 14.5, 54.8 to 18.8,
                57.6 to 21.5, 59.6 to 24.8, 59.9 to 29.5, 56.2 to 38.0, 47.4 to 39.2,
                45.2 to 36.6, 44.5 to 33.8, 46.5 to 31.0, 44.4 to 28.8, 41.2 to 29.0,
                40.8 to 25.8, 39.8 to 23.8, 37.8 to 24.0, 36.5 to 22.4, 39.4 to 20.1,
                42.4 to 18.6, 45.6 to 13.6, 44.4 to 8.9, 43.2 to 5.4, 42.4 to 3.2,
                39.5 to -0.3, 36.7 to -2.2
            ),
            reliefContours = listOf(
                // Alpine & Carpathian Arc
                listOf(
                    45.2 to 6.8, 46.8 to 9.8, 47.2 to 14.5, 48.6 to 21.5,
                    45.8 to 25.5, 45.4 to 22.0, 46.4 to 15.0, 45.8 to 10.2, 44.4 to 7.2
                )
            )
        ),
        // 10. ITALY & MEDITERRANEAN ISLANDS
        RawLandmassSpec(
            name = "Italy",
            kind = LandmassKind.ISLAND,
            outerRing = listOf(
                45.6 to 10.6, 44.8 to 12.4, 43.2 to 13.8, 41.8 to 16.2, 40.1 to 18.5,
                40.3 to 16.8, 38.0 to 15.7, 39.6 to 15.9, 41.2 to 13.6, 42.8 to 10.8, 44.4 to 8.9
            )
        ),
        RawLandmassSpec(
            name = "Sicily",
            kind = LandmassKind.ISLAND,
            outerRing = listOf(38.2 to 15.6, 36.8 to 15.2, 36.7 to 13.8, 37.8 to 12.4, 38.1 to 13.5)
        ),
        RawLandmassSpec(
            name = "Sardinia",
            kind = LandmassKind.ISLAND,
            outerRing = listOf(41.2 to 9.4, 39.1 to 9.6, 39.0 to 8.4, 40.9 to 8.2)
        ),
        RawLandmassSpec(
            name = "Crete",
            kind = LandmassKind.ISLAND,
            outerRing = listOf(35.5 to 23.6, 35.4 to 26.2, 35.0 to 26.1, 35.2 to 23.6)
        ),
        // 11. AFRICA (High-detail coast + Atlas, Ethiopian Highlands & East African Rift relief)
        RawLandmassSpec(
            name = "Africa",
            kind = LandmassKind.CONTINENT,
            outerRing = listOf(
                35.8 to -5.4, 36.8 to 3.0, 37.2 to 10.4, 33.8 to 10.6, 32.8 to 15.0,
                30.6 to 19.6, 32.4 to 22.8, 31.3 to 27.2, 31.4 to 32.4, 28.0 to 33.6,
                23.5 to 35.6, 18.8 to 37.4, 15.2 to 40.2, 11.8 to 43.4, 11.9 to 51.3,
                7.6 to 49.6, 2.0 to 45.4, -2.0 to 41.2, -7.2 to 39.5, -11.4 to 40.5,
                -15.6 to 40.6, -20.2 to 34.8, -25.8 to 32.8, -30.0 to 31.0, -33.8 to 26.2,
                -34.8 to 20.0, -33.8 to 18.4, -28.6 to 16.4, -22.5 to 14.4, -17.2 to 11.8,
                -12.5 to 13.4, -6.2 to 12.2, 0.8 to 9.4, 4.2 to 9.2, 4.5 to 6.2,
                6.4 to 3.4, 4.9 to -2.2, 4.5 to -7.6, 7.6 to -12.8, 11.8 to -15.8,
                14.7 to -17.5, 19.5 to -16.4, 23.6 to -16.0, 28.2 to -12.8, 32.5 to -9.2, 34.6 to -6.5
            ),
            reliefContours = listOf(
                // Atlas Mountains
                listOf(35.0 to -5.0, 35.5 to 4.5, 34.2 to 7.5, 32.5 to 1.0, 30.8 to -8.5, 33.0 to -7.2),
                // Ethiopian & East African Rift Highlands
                listOf(
                    13.5 to 38.5, 10.5 to 41.0, 4.5 to 38.5, -2.5 to 36.5, -9.0 to 34.5,
                    -6.0 to 30.5, 1.5 to 31.0, 8.5 to 35.5
                ),
                // Southern African Drakensberg Plateau
                listOf(-22.0 to 27.5, -26.5 to 30.2, -31.5 to 27.8, -30.0 to 23.5, -24.5 to 24.0)
            )
        ),
        // 12. MADAGASCAR
        RawLandmassSpec(
            name = "Madagascar",
            kind = LandmassKind.ISLAND,
            outerRing = listOf(
                -12.0 to 49.3, -15.5 to 50.4, -19.8 to 48.9, -25.4 to 47.0,
                -25.2 to 44.0, -21.0 to 43.8, -16.5 to 45.2, -13.5 to 48.0
            )
        ),
        // 13. ARABIA, ANATOLIA & LEVANT
        RawLandmassSpec(
            name = "Arabia and Anatolia",
            kind = LandmassKind.CONTINENT,
            outerRing = listOf(
                41.2 to 28.8, 42.0 to 35.0, 41.5 to 41.6, 37.4 to 44.6, 33.0 to 46.5,
                30.0 to 48.5, 26.2 to 50.2, 24.5 to 54.4, 25.8 to 56.4, 22.5 to 59.8,
                19.0 to 57.6, 16.8 to 54.0, 12.7 to 44.6, 15.8 to 42.8, 21.4 to 39.1,
                27.8 to 35.0, 29.5 to 34.9, 31.4 to 34.3, 36.2 to 36.0, 36.4 to 30.5, 38.4 to 26.4
            ),
            reliefContours = listOf(
                listOf(39.8 to 32.5, 39.5 to 41.0, 36.8 to 43.0, 37.2 to 34.5),
                listOf(24.0 to 40.5, 19.0 to 43.0, 14.5 to 44.8, 17.5 to 45.8, 23.0 to 43.0)
            )
        ),
        // 14. MAINLAND ASIA, SIBERIA, INDIA & INDOCHINA (High-detail coast + Himalaya/Tibet & Siberian relief)
        RawLandmassSpec(
            name = "Mainland Asia",
            kind = LandmassKind.CONTINENT,
            outerRing = listOf(
                41.5 to 41.6, 46.8 to 39.5, 56.0 to 44.0, 66.5 to 41.5, 68.8 to 54.0,
                70.0 to 67.0, 73.2 to 80.0, 77.4 to 104.2, 74.0 to 114.0, 73.2 to 126.5,
                71.5 to 142.0, 69.8 to 162.0, 66.4 to 179.0, 62.5 to 177.0, 60.0 to 165.0,
                51.2 to 156.8, 56.5 to 155.8, 59.5 to 150.0, 58.2 to 140.5, 53.5 to 141.0,
                47.2 to 139.0, 42.8 to 134.8, 42.4 to 130.6, 40.0 to 124.2, 39.0 to 121.6,
                38.8 to 117.8, 37.4 to 122.4, 35.0 to 119.5, 31.2 to 121.9, 28.0 to 121.2,
                24.4 to 118.4, 22.3 to 114.2, 21.2 to 110.4, 20.8 to 106.8, 16.5 to 108.0,
                12.2 to 109.4, 9.0 to 105.2, 13.4 to 100.6, 9.5 to 100.0, 6.2 to 102.6,
                1.4 to 104.0, 3.2 to 101.2, 7.6 to 99.0, 14.5 to 98.0, 16.4 to 96.4,
                20.5 to 92.8, 22.2 to 90.8, 21.5 to 87.2, 17.6 to 83.2, 13.0 to 80.3,
                8.1 to 77.5, 11.8 to 75.4, 17.0 to 73.2, 21.8 to 72.2, 22.8 to 68.8,
                25.2 to 66.5, 25.4 to 60.5, 26.8 to 56.2, 29.8 to 49.5
            ),
            reliefContours = listOf(
                // Tibetan Plateau & Himalayas
                listOf(
                    36.5 to 75.0, 38.5 to 86.0, 36.8 to 99.0, 31.5 to 102.5,
                    27.5 to 95.5, 28.0 to 86.0, 31.5 to 78.5, 34.5 to 74.5
                ),
                // Central Siberian & Altai Uplands
                listOf(
                    66.0 to 96.0, 67.5 to 115.0, 60.0 to 122.0, 52.0 to 112.0,
                    49.5 to 90.0, 56.5 to 88.0
                )
            )
        ),
        // 15. SRI LANKA
        RawLandmassSpec(
            name = "Sri Lanka",
            kind = LandmassKind.ISLAND,
            outerRing = listOf(9.8 to 80.2, 8.2 to 81.6, 6.1 to 81.2, 6.0 to 80.1, 7.8 to 79.8)
        ),
        // 16. KOREAN PENINSULA
        RawLandmassSpec(
            name = "Korean Peninsula",
            kind = LandmassKind.ISLAND,
            outerRing = listOf(
                40.4 to 124.4, 42.2 to 130.5, 39.2 to 127.6, 37.6 to 129.1,
                35.1 to 129.2, 34.5 to 126.4, 36.2 to 126.5, 37.6 to 126.3, 39.4 to 125.4
            )
        ),
        // 17. JAPAN ARCHIPELAGO (Hokkaido, Honshu, Shikoku, Kyushu)
        RawLandmassSpec(
            name = "Hokkaido",
            kind = LandmassKind.ARCHIPELAGO,
            outerRing = listOf(
                45.4 to 141.9, 44.2 to 145.2, 43.2 to 145.6, 42.0 to 143.2,
                41.6 to 140.4, 43.3 to 140.4, 44.5 to 141.6
            )
        ),
        RawLandmassSpec(
            name = "Honshu",
            kind = LandmassKind.ARCHIPELAGO,
            outerRing = listOf(
                41.4 to 141.3, 39.6 to 142.0, 38.0 to 141.0, 35.6 to 140.8, 34.7 to 138.8,
                33.5 to 135.8, 34.3 to 133.5, 34.0 to 130.9, 35.5 to 132.8, 36.2 to 136.2,
                37.4 to 137.2, 38.4 to 139.2, 40.6 to 140.0
            )
        ),
        RawLandmassSpec(
            name = "Shikoku",
            kind = LandmassKind.ARCHIPELAGO,
            outerRing = listOf(34.3 to 134.5, 33.4 to 134.3, 32.8 to 132.8, 33.9 to 132.6)
        ),
        RawLandmassSpec(
            name = "Kyushu",
            kind = LandmassKind.ARCHIPELAGO,
            outerRing = listOf(33.9 to 131.0, 32.5 to 131.8, 31.0 to 130.8, 31.3 to 130.1, 33.4 to 129.6)
        ),
        // 18. TAIWAN & HAINAN
        RawLandmassSpec(
            name = "Taiwan",
            kind = LandmassKind.ARCHIPELAGO,
            outerRing = listOf(25.3 to 121.6, 23.8 to 121.6, 21.9 to 120.8, 22.8 to 120.2, 24.4 to 120.6)
        ),
        RawLandmassSpec(
            name = "Hainan",
            kind = LandmassKind.ARCHIPELAGO,
            outerRing = listOf(20.1 to 110.2, 19.6 to 111.0, 18.2 to 109.6, 18.6 to 108.7, 19.8 to 109.2)
        ),
        // 19. PHILIPPINES ARCHIPELAGO (Luzon, Palawan, Mindoro, Visayas, Mindanao)
        RawLandmassSpec(
            name = "Luzon",
            kind = LandmassKind.ARCHIPELAGO,
            outerRing = listOf(
                18.6 to 120.8, 18.4 to 122.3, 16.5 to 122.2, 15.0 to 121.6, 14.0 to 123.0,
                12.6 to 124.1, 13.1 to 123.2, 13.8 to 121.4, 14.5 to 120.2, 16.4 to 120.2
            )
        ),
        RawLandmassSpec(
            name = "Palawan",
            kind = LandmassKind.ARCHIPELAGO,
            outerRing = listOf(11.4 to 119.5, 10.2 to 119.2, 8.4 to 117.2, 8.8 to 117.6, 10.5 to 119.0)
        ),
        RawLandmassSpec(
            name = "Visayas",
            kind = LandmassKind.ARCHIPELAGO,
            outerRing = listOf(12.2 to 122.0, 12.4 to 125.2, 10.6 to 125.5, 9.2 to 123.4, 10.2 to 121.9)
        ),
        RawLandmassSpec(
            name = "Mindanao",
            kind = LandmassKind.ARCHIPELAGO,
            outerRing = listOf(
                9.8 to 125.6, 8.4 to 126.4, 6.2 to 126.2, 5.6 to 125.3,
                6.8 to 122.0, 8.0 to 122.6, 8.6 to 123.8, 9.0 to 124.8
            )
        ),
        // 20. INDONESIA & MARITIME SOUTHEAST ASIA (Sumatra, Java, Lesser Sunda, Borneo, Sulawesi, New Guinea)
        RawLandmassSpec(
            name = "Sumatra",
            kind = LandmassKind.ARCHIPELAGO,
            outerRing = listOf(
                5.6 to 95.3, 3.6 to 98.8, 1.0 to 102.2, -1.8 to 104.8,
                -5.9 to 105.8, -5.2 to 103.6, -1.4 to 100.4, 2.2 to 97.6
            )
        ),
        RawLandmassSpec(
            name = "Java",
            kind = LandmassKind.ARCHIPELAGO,
            outerRing = listOf(
                -6.0 to 105.9, -6.4 to 108.6, -6.9 to 112.8, -8.5 to 114.5,
                -8.3 to 110.5, -7.7 to 107.6, -6.8 to 105.6
            )
        ),
        RawLandmassSpec(
            name = "Lesser Sunda",
            kind = LandmassKind.ARCHIPELAGO,
            outerRing = listOf(-8.2 to 115.2, -8.4 to 121.8, -9.2 to 125.8, -10.2 to 123.6, -9.0 to 117.5)
        ),
        RawLandmassSpec(
            name = "Borneo",
            kind = LandmassKind.ARCHIPELAGO,
            outerRing = listOf(
                7.0 to 117.0, 5.2 to 119.0, 1.2 to 118.8, -1.2 to 116.8, -3.8 to 116.0,
                -3.4 to 111.2, -1.2 to 109.2, 2.0 to 109.6, 4.6 to 114.2
            )
        ),
        RawLandmassSpec(
            name = "Sulawesi",
            kind = LandmassKind.ARCHIPELAGO,
            outerRing = listOf(
                1.6 to 125.2, 0.5 to 121.2, -0.6 to 123.4, -2.5 to 122.4,
                -5.4 to 122.6, -5.6 to 119.4, -2.4 to 119.0, 0.8 to 120.2
            )
        ),
        RawLandmassSpec(
            name = "New Guinea",
            kind = LandmassKind.ARCHIPELAGO,
            outerRing = listOf(
                -0.6 to 131.2, -1.8 to 136.0, -2.6 to 140.8, -5.2 to 145.8, -8.0 to 148.2,
                -10.4 to 150.6, -9.4 to 147.2, -8.8 to 141.0, -8.2 to 138.0, -4.6 to 134.2, -2.4 to 132.2
            )
        ),
        // 21. AUSTRALIA & TASMANIA (Detailed coast + Great Dividing Range & Outback plateau)
        RawLandmassSpec(
            name = "Australia",
            kind = LandmassKind.CONTINENT,
            outerRing = listOf(
                -12.0 to 130.8, -12.2 to 136.8, -15.6 to 136.4, -17.4 to 140.8, -10.8 to 142.5,
                -16.8 to 145.8, -21.0 to 149.2, -25.4 to 153.2, -31.5 to 152.9, -34.0 to 151.3,
                -37.6 to 150.0, -38.8 to 146.4, -38.2 to 141.2, -35.6 to 138.2, -32.2 to 133.2,
                -32.0 to 126.5, -34.6 to 119.5, -34.8 to 115.2, -31.8 to 115.6, -26.5 to 113.4,
                -21.8 to 114.2, -19.8 to 119.5, -16.8 to 122.6, -14.2 to 126.5
            ),
            reliefContours = listOf(
                // Great Dividing Range
                listOf(
                    -18.0 to 145.2, -24.0 to 149.0, -31.0 to 151.0, -36.5 to 148.4,
                    -36.0 to 146.8, -29.0 to 149.0, -21.0 to 146.5
                ),
                // Central Western Shield
                listOf(-22.0 to 122.0, -24.0 to 132.0, -29.0 to 130.0, -28.0 to 120.5)
            )
        ),
        RawLandmassSpec(
            name = "Tasmania",
            kind = LandmassKind.ISLAND,
            outerRing = listOf(-40.8 to 144.8, -41.0 to 148.3, -43.5 to 146.8, -42.4 to 145.2)
        ),
        // 22. NEW ZEALAND (North Island & South Island)
        RawLandmassSpec(
            name = "New Zealand North",
            kind = LandmassKind.ARCHIPELAGO,
            outerRing = listOf(
                -34.4 to 172.7, -36.5 to 175.4, -37.7 to 178.5, -39.8 to 177.2,
                -41.5 to 175.2, -39.3 to 173.8, -36.8 to 174.4
            )
        ),
        RawLandmassSpec(
            name = "New Zealand South",
            kind = LandmassKind.ARCHIPELAGO,
            outerRing = listOf(
                -40.6 to 172.6, -41.8 to 174.2, -44.2 to 171.6, -46.6 to 168.4,
                -45.8 to 166.5, -43.0 to 170.5
            )
        ),
        // 23. ANTARCTICA (Peninsula + continental ice rim + East Antarctic Dome)
        RawLandmassSpec(
            name = "Antarctica",
            kind = LandmassKind.ICE_SHEET,
            outerRing = listOf(
                -63.4 to -57.0, -68.5 to -62.0, -73.0 to -45.0, -71.0 to -12.0, -69.5 to 15.0,
                -67.5 to 46.0, -67.8 to 76.0, -66.5 to 108.0, -66.8 to 138.0, -71.5 to 170.0,
                -77.5 to 166.0, -78.2 to -162.0, -74.5 to -130.0, -73.0 to -98.0, -68.0 to -68.5
            ),
            reliefContours = listOf(
                listOf(
                    -76.0 to 0.0, -75.0 to 60.0, -75.5 to 120.0, -80.0 to 145.0,
                    -83.0 to 60.0, -81.0 to -20.0
                )
            )
        )
    )

    val precomputedLandmasses: List<PrecomputedLandmass> by lazy {
        rawLandmasses.map { raw ->
            val outerVecs = subdivideGeoPolygonToUnitVecs(raw.outerRing, maxSegmentDeg = 4.8)
            var sx = 0.0
            var sy = 0.0
            var sz = 0.0
            outerVecs.forEach { v -> sx += v.x; sy += v.y; sz += v.z }
            val centroid = GlobeVec3(sx, sy, sz).normalized()
            val reliefVecs = raw.reliefContours.map { subdivideGeoPolygonToUnitVecs(it, maxSegmentDeg = 5.5) }
            PrecomputedLandmass(
                name = raw.name,
                kind = raw.kind,
                outerRaw = raw.outerRing,
                outerUnitVecs = outerVecs,
                centroidVec = centroid,
                reliefRaw = raw.reliefContours,
                reliefUnitVecs = reliefVecs
            )
        }
    }

    val starfield: List<StarfieldDot> by lazy {
        List(96) { idx ->
            val sx = ((idx * 173 + 41) % 1000) / 1000f
            val sy = ((idx * 317 + 89) % 1000) / 1000f
            val r = when {
                idx % 11 == 0 -> 2.1f
                idx % 4 == 0 -> 1.45f
                else -> 0.95f
            }
            val a = when {
                idx % 9 == 0 -> 0.58f
                idx % 3 == 0 -> 0.34f
                else -> 0.18f
            }
            StarfieldDot(sx, sy, r, a, tintWarm = idx % 7 == 0)
        }
    }

    private val knownStationCounts: Map<String, Int> = mapOf(
        "US" to 4820, "DE" to 3410, "FR" to 2190, "GB" to 1980, "BR" to 1840,
        "RU" to 1690, "IT" to 1540, "ES" to 1420, "MX" to 1180, "CA" to 1120,
        "AU" to 960, "JP" to 890, "NL" to 840, "PL" to 790, "AR" to 760,
        "TR" to 710, "GR" to 690, "PH" to 640, "KR" to 590, "IN" to 580,
        "CH" to 540, "BE" to 510, "AT" to 490, "SE" to 460, "CO" to 450,
        "ID" to 430, "UA" to 410, "RO" to 390, "PT" to 380, "CL" to 370,
        "ZA" to 360, "NZ" to 320, "TW" to 310, "IE" to 290, "NO" to 280,
        "FI" to 270, "DK" to 260, "CZ" to 250, "HU" to 240, "PE" to 230,
        "TH" to 220, "MY" to 210, "SG" to 185, "VN" to 175, "HK" to 160,
        "AE" to 155, "EG" to 150, "NG" to 145, "KE" to 138, "IL" to 134,
        "CN" to 420
    )

    fun stationCountFor(countryCode: String): Int {
        val code = countryCode.uppercase(Locale.US).trim()
        knownStationCounts[code]?.let { return it }
        val hash = abs(code.hashCode())
        return 18 + (hash % 112)
    }

    /**
     * Picks the 4 most relevant global radio relay hubs to link via 3D elevated broadcast arcs
     * from the currently selected nation, ensuring diverse transcontinental geometry.
     */
    fun activeRelayLinksFor(origin: GlobeCountryPin, preferredHubCode: String?): List<BroadcastRelayHub> {
        val candidates = globalRelayHubs.filter { hub ->
            greatCircleDistanceKm(origin.latDeg, origin.lonDeg, hub.latDeg, hub.lonDeg) > 450.0
        }
        val byDist = candidates.sortedBy { hub ->
            greatCircleDistanceKm(origin.latDeg, origin.lonDeg, hub.latDeg, hub.lonDeg)
        }
        val picked = ArrayList<BroadcastRelayHub>(4)
        preferredHubCode?.let { pref ->
            candidates.firstOrNull { it.code == pref }?.let { picked.add(it) }
        }
        // Pick closest regional hub + mid-range + long-haul transoceanic hub
        if (byDist.isNotEmpty() && picked.none { it.code == byDist.first().code }) {
            picked.add(byDist.first())
        }
        val midIdx = (byDist.size / 2).coerceIn(0, max(0, byDist.lastIndex))
        if (byDist.isNotEmpty() && picked.none { it.code == byDist[midIdx].code }) {
            picked.add(byDist[midIdx])
        }
        for (hub in byDist) {
            if (picked.size >= 4) break
            if (picked.none { it.code == hub.code }) picked.add(hub)
        }
        return picked.take(4)
    }
}

// =================================================================================================
// PART 4: MULTI-LAYER 3D SPHERICAL EARTH, TERMINATOR, RELAY ARCS, FLIGHT VECTOR & 2D ATLAS RENDERER
// =================================================================================================

private fun DrawScope.drawOpticalChamberBackdrop(
    palette: GlobeLensPalette,
    starfield: List<StarfieldDot>,
    cx: Float,
    cy: Float,
    radius: Float,
    flatAtlasMode: Boolean
) {
    val w = size.width
    val h = size.height
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(palette.spaceCenter, palette.spaceEdge),
            center = Offset(cx, cy),
            radius = max(w, h) * 0.78f
        ),
        topLeft = Offset.Zero,
        size = size
    )

    starfield.forEach { star ->
        val starCol = if (star.tintWarm) Color(0xFFFFE4B5) else Color(0xFFE2E8F0)
        drawCircle(
            color = starCol.copy(alpha = star.alpha),
            radius = star.radiusPx,
            center = Offset(star.normX * w, star.normY * h)
        )
    }

    // Precision machined corner fiducial crosshairs on the optical viewport
    val fidInset = 12f
    val fidLen = 7f
    val fidColor = palette.bezelTick.copy(alpha = 0.55f)
    listOf(
        Offset(fidInset, fidInset),
        Offset(w - fidInset, fidInset),
        Offset(fidInset, h - fidInset),
        Offset(w - fidInset, h - fidInset)
    ).forEach { corner ->
        drawLine(fidColor, Offset(corner.x - fidLen, corner.y), Offset(corner.x + fidLen, corner.y), 1.0f)
        drawLine(fidColor, Offset(corner.x, corner.y - fidLen), Offset(corner.x, corner.y + fidLen), 1.0f)
    }

    // Outer vernier compass degree ticks surrounding the 3D sphere aperture
    if (!flatAtlasMode) {
        val outerRingR = radius * 1.095f
        if (outerRingR < max(w, h) * 0.68f) {
            drawCircle(
                color = palette.bezelTick.copy(alpha = 0.22f),
                radius = outerRingR,
                center = Offset(cx, cy),
                style = Stroke(width = 0.9f)
            )
            for (deg in 0 until 360 step 5) {
                val rad = deg * GLOBE_DEG_TO_RAD
                val isCardinal = deg % 90 == 0
                val isMajor = deg % 15 == 0
                val tickLen = when {
                    isCardinal -> 8.5f
                    isMajor -> 5.2f
                    else -> 2.4f
                }
                val r0 = outerRingR
                val r1 = outerRingR + tickLen
                val cosA = cos(rad).toFloat()
                val sinA = sin(rad).toFloat()
                drawLine(
                    color = palette.bezelTick.copy(alpha = if (isCardinal) 0.72f else if (isMajor) 0.44f else 0.22f),
                    start = Offset(cx + cosA * r0, cy + sinA * r0),
                    end = Offset(cx + cosA * r1, cy + sinA * r1),
                    strokeWidth = if (isCardinal) 1.5f else 0.9f
                )
            }
        }
    }
}

private fun DrawScope.drawEarthBathymetryAndAtmosphere(
    palette: GlobeLensPalette,
    lensMode: GlobeLensMode,
    cx: Float,
    cy: Float,
    radius: Float,
    sunCam: GlobeVec3
) {
    // 1. Multi-layer atmospheric Fresnel limb halo (stronger toward sunlit limb)
    val haloBiasX = (sunCam.x * radius * 0.08).toFloat()
    val haloBiasY = (-sunCam.y * radius * 0.08).toFloat()
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.76f to Color.Transparent,
                0.86f to palette.atmoInner.copy(alpha = if (lensMode == GlobeLensMode.RADAR) 0.24f else 0.30f),
                0.93f to palette.atmoMid.copy(alpha = 0.14f),
                1.00f to Color.Transparent
            ),
            center = Offset(cx + haloBiasX, cy + haloBiasY),
            radius = radius * 1.18f
        ),
        radius = radius * 1.18f,
        center = Offset(cx + haloBiasX, cy + haloBiasY)
    )

    // 2. Multi-layer ocean bathymetry radial shading aligned with solar illumination
    val lightOffsetX = (sunCam.x * radius * 0.34).toFloat().coerceIn(-radius * 0.42f, radius * 0.42f)
    val lightOffsetY = (-sunCam.y * radius * 0.34).toFloat().coerceIn(-radius * 0.42f, radius * 0.42f)
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.00f to palette.oceanShallow,
                0.42f to palette.oceanMid,
                0.82f to palette.oceanAbyss,
                1.00f to Color(0xFF030710)
            ),
            center = Offset(cx + lightOffsetX, cy + lightOffsetY),
            radius = radius * 1.48f
        ),
        radius = radius,
        center = Offset(cx, cy)
    )

    // 3. Subtle concentric bathymetric basin contours for optical depth
    listOf(0.84f, 0.66f, 0.46f).forEach { factor ->
        drawCircle(
            color = palette.oceanBathymetryRing,
            radius = radius * factor,
            center = Offset(cx, cy),
            style = Stroke(width = 0.85f)
        )
    }

    // 4. Specular sun-glint highlight on the ocean surface along the Blinn-Phong half vector
    val halfVec = GlobeVec3(sunCam.x, sunCam.y, sunCam.z + 1.0).normalized()
    if (sunCam.z > -0.15 && halfVec.z > 0.15) {
        val specX = cx + (halfVec.x * radius * 0.68).toFloat()
        val specY = cy - (halfVec.y * radius * 0.68).toFloat()
        val specIntensity = (palette.specularAlpha * ((sunCam.z + 0.25).toFloat().coerceIn(0f, 1f)))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.specularColor.copy(alpha = specIntensity),
                    palette.specularColor.copy(alpha = specIntensity * 0.28f),
                    Color.Transparent
                ),
                center = Offset(specX, specY),
                radius = radius * 0.44f
            ),
            radius = radius * 0.44f,
            center = Offset(specX, specY)
        )
    }
}

private fun DrawScope.drawVernierGraticule3D(
    camera: GlobeCameraBasis,
    palette: GlobeLensPalette,
    cx: Float,
    cy: Float,
    radius: Float
) {
    val dashedEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 6f), 0f)

    // 15-degree Latitude parallels + Bold Equator hairline
    for (lat in -75..75 step 15) {
        val path = Path()
        var started = false
        for (lon in -180..180 step 5) {
            val (x, y, z) = camera.projectGeo(lat.toDouble(), lon.toDouble(), cx, cy, radius)
            if (z > 0.0f) {
                if (!started) {
                    path.moveTo(x, y)
                    started = true
                } else {
                    path.lineTo(x, y)
                }
            } else {
                started = false
            }
        }
        val isEquator = lat == 0
        val isMajor = lat % 30 == 0
        drawPath(
            path = path,
            color = when {
                isEquator -> palette.graticuleEquator
                isMajor -> palette.graticuleMinor.copy(alpha = (palette.graticuleMinor.alpha * 1.35f).coerceAtMost(0.45f))
                else -> palette.graticuleMinor
            },
            style = Stroke(width = if (isEquator) 1.55f else if (isMajor) 0.95f else 0.65f)
        )
    }

    // Dashed Tropics of Cancer/Capricorn (±23.44 deg) & Arctic/Antarctic Circles (±66.56 deg)
    listOf(23.44, -23.44, 66.56, -66.56).forEach { specialLat ->
        val path = Path()
        var started = false
        for (lon in -180..180 step 5) {
            val (x, y, z) = camera.projectGeo(specialLat, lon.toDouble(), cx, cy, radius)
            if (z > 0.0f) {
                if (!started) {
                    path.moveTo(x, y)
                    started = true
                } else {
                    path.lineTo(x, y)
                }
            } else {
                started = false
            }
        }
        drawPath(
            path = path,
            color = palette.graticuleTropic,
            style = Stroke(width = 1.0f, pathEffect = dashedEffect)
        )
    }

    // 15-degree Longitude meridians + Prime Meridian hairline
    for (lon in -180 until 180 step 15) {
        val path = Path()
        var started = false
        for (lat in -86..86 step 5) {
            val (x, y, z) = camera.projectGeo(lat.toDouble(), lon.toDouble(), cx, cy, radius)
            if (z > 0.0f) {
                if (!started) {
                    path.moveTo(x, y)
                    started = true
                } else {
                    path.lineTo(x, y)
                }
            } else {
                started = false
            }
        }
        val isPrime = lon == 0
        val isMajor = lon % 30 == 0
        drawPath(
            path = path,
            color = when {
                isPrime -> palette.graticuleMeridian
                isMajor -> palette.graticuleMinor.copy(alpha = (palette.graticuleMinor.alpha * 1.3f).coerceAtMost(0.45f))
                else -> palette.graticuleMinor
            },
            style = Stroke(width = if (isPrime) 1.35f else if (isMajor) 0.90f else 0.60f)
        )
    }
}

private fun DrawScope.drawClippedLandmasses3D(
    landmasses: List<PrecomputedLandmass>,
    camera: GlobeCameraBasis,
    sunCam: GlobeVec3,
    lensMode: GlobeLensMode,
    palette: GlobeLensPalette,
    cx: Float,
    cy: Float,
    radius: Float
) {
    landmasses.forEach { land ->
        val clippedOuter = buildHorizonClippedPath(
            worldVertices = land.outerUnitVecs,
            camera = camera,
            cx = cx,
            cy = cy,
            radius = radius
        ) ?: return@forEach

        val camCentroid = camera.worldToCamera(land.centroidVec)
        val sunFactor = ((camCentroid.dot(sunCam) + 0.35) / 1.15).toFloat().coerceIn(0f, 1f)
        val isIce = land.kind == LandmassKind.ICE_SHEET

        val baseFill = if (isIce) {
            palette.iceFill
        } else if (lensMode == GlobeLensMode.DAYLIGHT) {
            androidx.compose.ui.graphics.lerp(palette.landShadedFill, palette.landFill, sunFactor)
        } else {
            palette.landFill
        }

        // 1. Soft bathymetric coastal shelf halo around continents & archipelagos
        drawPath(
            path = clippedOuter,
            color = palette.coastHalo,
            style = Stroke(width = 3.2f, join = StrokeJoin.Round)
        )

        // 2. Solid continent / island / ice sheet fill
        drawPath(path = clippedOuter, color = baseFill)

        // 3. Interior topographic relief contour rings (Rockies, Andes, Alps, Himalayas, Rift, Outback)
        land.reliefUnitVecs.forEach { reliefRing ->
            val clippedRelief = buildHorizonClippedPath(
                worldVertices = reliefRing,
                camera = camera,
                cx = cx,
                cy = cy,
                radius = radius
            )
            if (clippedRelief != null) {
                drawPath(path = clippedRelief, color = palette.reliefFill)
                drawPath(
                    path = clippedRelief,
                    color = palette.reliefStroke,
                    style = Stroke(width = 0.85f, join = StrokeJoin.Round)
                )
            }
        }

        // 4. Crisp cartographic coastline vector hairline
        drawPath(
            path = clippedOuter,
            color = if (isIce) palette.iceStroke else palette.coastStroke,
            style = Stroke(
                width = if (land.kind == LandmassKind.ARCHIPELAGO) 1.15f else 1.35f,
                join = StrokeJoin.Round
            )
        )
    }
}

/**
 * Builds an exact analytical 3D spherical night-side polygon bounded by the small circle
 * `dot(p, sunCam) == sin(elevationRad)` and closed around the dark side of the Earth's horizon limb.
 */
private fun buildSolarShadowCapPath(
    sunCam: GlobeVec3,
    elevationDeg: Double,
    cx: Float,
    cy: Float,
    radius: Float
): Path? {
    val s = sunCam.normalized()
    val alphaRad = elevationDeg * GLOBE_DEG_TO_RAD
    val sinA = sin(alphaRad)
    val cosA = cos(alphaRad)

    // Orthonormal basis (uAxis, vAxis) perpendicular to sunCam
    val ref = if (abs(s.y) < 0.85) GlobeVec3(0.0, 1.0, 0.0) else GlobeVec3(1.0, 0.0, 0.0)
    val uAxis = ref.cross(s).normalized()
    val vAxis = s.cross(uAxis).normalized()

    val stepCount = 90
    val circlePts = ArrayList<GlobeVec3>(stepCount)
    var anyFront = false
    var allFront = true
    for (i in 0 until stepCount) {
        val theta = (i.toDouble() / stepCount.toDouble()) * 2.0 * PI
        val cosT = cos(theta)
        val sinT = sin(theta)
        val pt = GlobeVec3(
            x = cosA * (cosT * uAxis.x + sinT * vAxis.x) + sinA * s.x,
            y = cosA * (cosT * uAxis.y + sinT * vAxis.y) + sinA * s.y,
            z = cosA * (cosT * uAxis.z + sinT * vAxis.z) + sinA * s.z
        )
        circlePts.add(pt)
        if (pt.z >= 0.0) anyFront = true else allFront = false
    }

    // Entire front hemisphere is either completely sunlit or completely in shadow
    if (!anyFront) {
        return if (s.z < sinA) {
            Path().apply { addOval(Rect(cx - radius, cy - radius, cx + radius, cy + radius)) }
        } else {
            null
        }
    }

    // Circle lies completely on the front hemisphere (polar day/night facing camera)
    if (allFront) {
        val circlePath = Path()
        circlePts.forEachIndexed { idx, p ->
            val sx = (cx + p.x * radius).toFloat()
            val sy = (cy - p.y * radius).toFloat()
            if (idx == 0) circlePath.moveTo(sx, sy) else circlePath.lineTo(sx, sy)
        }
        circlePath.close()
        return if (s.z < sinA) {
            // Night cap sits strictly inside the circle
            circlePath
        } else {
            // Sun cap sits inside circle, so night is outside circle -> skip subtle outer cap
            null
        }
    }

    // Circle crosses z = 0 horizon: extract the continuous front-facing arc (z >= 0)
    // Find an index where previous is outside (z < 0) and current is inside (z >= 0)
    var entryIdx = -1
    for (i in 0 until stepCount) {
        val prev = circlePts[(i - 1 + stepCount) % stepCount]
        val curr = circlePts[i]
        if (prev.z < 0.0 && curr.z >= 0.0) {
            entryIdx = i
            break
        }
    }
    if (entryIdx == -1) return null

    val arcPts = ArrayList<Pair<Double, Double>>(stepCount)
    // Exact limb entry point
    val pBeforeEntry = circlePts[(entryIdx - 1 + stepCount) % stepCount]
    val pEntry = circlePts[entryIdx]
    val tIn = (-pBeforeEntry.z / (pEntry.z - pBeforeEntry.z).coerceAtLeast(1e-9)).coerceIn(0.0, 1.0)
    val exIn = pBeforeEntry.x + (pEntry.x - pBeforeEntry.x) * tIn
    val eyIn = pBeforeEntry.y + (pEntry.y - pBeforeEntry.y) * tIn
    val lenIn = hypot(exIn, eyIn).coerceAtLeast(1e-6)
    val startLimbX = exIn / lenIn
    val startLimbY = eyIn / lenIn
    arcPts.add(startLimbX to startLimbY)

    var idx = entryIdx
    var steps = 0
    while (steps < stepCount && circlePts[idx].z >= 0.0) {
        arcPts.add(circlePts[idx].x to circlePts[idx].y)
        idx = (idx + 1) % stepCount
        steps++
    }

    // Exact limb exit point
    val pLastIn = circlePts[(idx - 1 + stepCount) % stepCount]
    val pFirstOut = circlePts[idx]
    val tOut = (pLastIn.z / (pLastIn.z - pFirstOut.z).coerceAtLeast(1e-9)).coerceIn(0.0, 1.0)
    val exOut = pLastIn.x + (pFirstOut.x - pLastIn.x) * tOut
    val eyOut = pLastIn.y + (pFirstOut.y - pLastIn.y) * tOut
    val lenOut = hypot(exOut, eyOut).coerceAtLeast(1e-6)
    val endLimbX = exOut / lenOut
    val endLimbY = eyOut / lenOut
    arcPts.add(endLimbX to endLimbY)

    val path = Path()
    arcPts.forEachIndexed { i, (px, py) ->
        val sx = (cx + px * radius).toFloat()
        val sy = (cy - py * radius).toFloat()
        if (i == 0) path.moveTo(sx, sy) else path.lineTo(sx, sy)
    }

    // Close along the limb circle on the NIGHT side (where dot(limbPt, s) < sinA)
    val aEnd = atan2(endLimbY, endLimbX)
    val aStart = atan2(startLimbY, startLimbX)
    var ccwDelta = aStart - aEnd
    while (ccwDelta <= 0.0) ccwDelta += 2.0 * PI
    val ccwMid = aEnd + ccwDelta * 0.5
    val midDotCcw = cos(ccwMid) * s.x + sin(ccwMid) * s.y
    val limbDelta = if (midDotCcw < sinA) ccwDelta else (ccwDelta - 2.0 * PI)

    val limbSteps = max(8, (abs(limbDelta) * 18.0).roundToInt())
    for (k in 1..limbSteps) {
        val ang = aEnd + limbDelta * (k.toDouble() / limbSteps.toDouble())
        path.lineTo(
            (cx + cos(ang) * radius).toFloat(),
            (cy - sin(ang) * radius).toFloat()
        )
    }
    path.close()
    return path
}

private fun DrawScope.drawSolarTerminatorAndNightLights3D(
    camera: GlobeCameraBasis,
    sunCam: GlobeVec3,
    lensMode: GlobeLensMode,
    palette: GlobeLensPalette,
    cx: Float,
    cy: Float,
    radius: Float,
    radarSweepDeg: Float
) {
    if (lensMode == GlobeLensMode.RADAR) {
        // Rotating phosphor RF sweep wedge + concentric radar range rings
        val sweepRad = radarSweepDeg * GLOBE_DEG_TO_RAD
        val sweepArc = Path().apply {
            moveTo(cx, cy)
            val spanDeg = 52f
            val steps = 18
            for (s in 0..steps) {
                val a = (radarSweepDeg - spanDeg + spanDeg * s / steps) * GLOBE_DEG_TO_RAD
                lineTo(cx + (cos(a) * radius).toFloat(), cy + (sin(a) * radius).toFloat())
            }
            close()
        }
        drawPath(
            path = sweepArc,
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFCCFF00).copy(alpha = 0.24f),
                    Color(0xFF4ADE80).copy(alpha = 0.14f),
                    Color(0xFF22C55E).copy(alpha = 0.04f)
                ),
                center = Offset(cx, cy),
                radius = radius
            )
        )
        drawLine(
            color = Color(0xFFCCFF00).copy(alpha = 0.78f),
            start = Offset(cx, cy),
            end = Offset(cx + (cos(sweepRad) * radius).toFloat(), cy + (sin(sweepRad) * radius).toFloat()),
            strokeWidth = 1.6f,
            cap = StrokeCap.Round
        )
        listOf(0.28f, 0.56f, 0.84f).forEach { ringF ->
            drawCircle(
                color = Color(0xFF4ADE80).copy(alpha = 0.20f),
                radius = radius * ringF,
                center = Offset(cx, cy),
                style = Stroke(width = 0.9f)
            )
        }
    } else {
        // Layered analytical 3D solar terminator + twilight scatter band
        val twilightAlpha = if (lensMode == GlobeLensMode.DAYLIGHT) 0.17f else 0.10f
        val duskAlpha = if (lensMode == GlobeLensMode.DAYLIGHT) 0.26f else 0.22f
        val deepNightAlpha = if (lensMode == GlobeLensMode.DAYLIGHT) 0.44f else 0.34f

        buildSolarShadowCapPath(sunCam, elevationDeg = 4.0, cx = cx, cy = cy, radius = radius)?.let { p ->
            drawPath(p, palette.terminatorTwilight.copy(alpha = twilightAlpha))
        }
        buildSolarShadowCapPath(sunCam, elevationDeg = -2.0, cx = cx, cy = cy, radius = radius)?.let { p ->
            drawPath(p, palette.terminatorShadow.copy(alpha = duskAlpha))
        }
        buildSolarShadowCapPath(sunCam, elevationDeg = -11.0, cx = cx, cy = cy, radius = radius)?.let { p ->
            drawPath(p, palette.terminatorShadow.copy(alpha = deepNightAlpha))
        }

        // Crisp twilight dusk terminator curve (golden scatter hairline along dot(p, sunCam) == 0)
        val s = sunCam.normalized()
        val ref = if (abs(s.y) < 0.85) GlobeVec3(0.0, 1.0, 0.0) else GlobeVec3(1.0, 0.0, 0.0)
        val uAxis = ref.cross(s).normalized()
        val vAxis = s.cross(uAxis).normalized()
        val termLine = Path()
        var started = false
        for (i in 0..90) {
            val theta = (i.toDouble() / 90.0) * 2.0 * PI
            val px = cos(theta) * uAxis.x + sin(theta) * vAxis.x
            val py = cos(theta) * uAxis.y + sin(theta) * vAxis.y
            val pz = cos(theta) * uAxis.z + sin(theta) * vAxis.z
            if (pz >= 0.0) {
                val sx = (cx + px * radius).toFloat()
                val sy = (cy - py * radius).toFloat()
                if (!started) {
                    termLine.moveTo(sx, sy)
                    started = true
                } else {
                    termLine.lineTo(sx, sy)
                }
            } else {
                started = false
            }
        }
        drawPath(
            path = termLine,
            color = palette.terminatorTwilight.copy(alpha = if (lensMode == GlobeLensMode.DAYLIGHT) 0.42f else 0.28f),
            style = Stroke(width = 1.6f, cap = StrokeCap.Round)
        )
    }

    // Authentic metropolitan city lights on the night hemisphere (or full globe in Night/Radar modes)
    BounzeWorldCartography.nightCityClusters.forEach { city ->
        val c = camera.worldToCamera(city.unitVec)
        if (c.z > 0.06) {
            val sunDot = c.dot(sunCam)
            val showLight = when (lensMode) {
                GlobeLensMode.DAYLIGHT -> sunDot < 0.04
                GlobeLensMode.NIGHT -> true
                GlobeLensMode.RADAR -> true
            }
            if (showLight) {
                val sx = (cx + c.x * radius).toFloat()
                val sy = (cy - c.y * radius).toFloat()
                val nightBoost = when (lensMode) {
                    GlobeLensMode.DAYLIGHT -> ((-sunDot + 0.06) * 2.2).toFloat().coerceIn(0.15f, 0.95f)
                    GlobeLensMode.NIGHT -> if (sunDot < 0.0) 1.0f else 0.62f
                    GlobeLensMode.RADAR -> 0.55f
                }
                val glowR = (3.4f + city.weight * 3.0f) * (0.75f + c.z.toFloat() * 0.25f)
                drawCircle(
                    color = palette.cityLightColor.copy(alpha = 0.24f * nightBoost * city.weight),
                    radius = glowR,
                    center = Offset(sx, sy)
                )
                drawCircle(
                    color = palette.cityLightColor.copy(alpha = 0.85f * nightBoost),
                    radius = (1.1f + city.weight * 0.9f),
                    center = Offset(sx, sy)
                )
            }
        }
    }

    // Inner spherical limb darkening vignette for authentic 3D planetary volume
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.00f to Color.Transparent,
                0.76f to Color.Transparent,
                0.95f to Color(0x52020612),
                1.00f to Color(0x8802050E)
            ),
            center = Offset(cx, cy),
            radius = radius
        ),
        radius = radius,
        center = Offset(cx, cy)
    )
}

/**
 * Draws elevated 3D great-circle broadcast arcs arcing above the sphere horizon with animated
 * traveling RF signal pulses, plus a live transcontinental aviation flight vector with a fading
 * dotted contrail and true heading rotation.
 */
private fun DrawScope.drawElevatedGreatCircleArcsAndFlight3D(
    originPin: GlobeCountryPin,
    relayHubs: List<BroadcastRelayHub>,
    primaryHub: BroadcastRelayHub,
    camera: GlobeCameraBasis,
    palette: GlobeLensPalette,
    cx: Float,
    cy: Float,
    radius: Float,
    arcPulsePhase: Float,
    planeFlightT: Float,
    beaconPulse: Float
) {
    val originVec = geoToUnitVec(originPin.latDeg, originPin.lonDeg)

    fun isElevatedPointVisible(camVec: GlobeVec3): Boolean {
        if (camVec.z >= 0.0) return true
        // Elevated point behind z=0 plane is still visible if it protrudes past the unit sphere limb!
        val distSq2D = camVec.x * camVec.x + camVec.y * camVec.y
        return distSq2D > 1.006
    }

    // 1. Render all active 3D elevated great-circle broadcast arcs to global relay hubs
    relayHubs.forEachIndexed { hubIdx, hub ->
        val destVec = hub.unitVec
        val omega = acos(originVec.dot(destVec).coerceIn(-1.0, 1.0))
        val isPrimary = hub.code == primaryHub.code
        val peakAlt = 1.0 + (0.065 + 0.145 * (omega / PI)).coerceAtMost(0.22)
        val arcSamples = 38

        val arcColor = if (isPrimary) palette.arcPrimary else palette.arcSecondary
        val arcPath = Path()
        var started = false

        for (s in 0..arcSamples) {
            val u = s.toDouble() / arcSamples.toDouble()
            val surfacePt = slerpUnitVec(originVec, destVec, u)
            val alt = 1.0 + (peakAlt - 1.0) * sin(PI * u).coerceAtLeast(0.0).pow(0.84)
            val camPt = camera.worldToCamera(surfacePt).scaled(alt)
            if (isElevatedPointVisible(camPt)) {
                val sx = (cx + camPt.x * radius).toFloat()
                val sy = (cy - camPt.y * radius).toFloat()
                if (!started) {
                    arcPath.moveTo(sx, sy)
                    started = true
                } else {
                    arcPath.lineTo(sx, sy)
                }
            } else {
                started = false
            }
        }

        // Soft RF halo + crisp elevated arc curve
        drawPath(
            path = arcPath,
            color = arcColor.copy(alpha = if (isPrimary) 0.22f else 0.13f),
            style = Stroke(width = if (isPrimary) 4.4f else 2.8f, cap = StrokeCap.Round)
        )
        drawPath(
            path = arcPath,
            color = arcColor.copy(alpha = if (isPrimary) 0.72f else 0.45f),
            style = Stroke(width = if (isPrimary) 1.55f else 1.10f, cap = StrokeCap.Round)
        )

        // Traveling RF signal pulses along each elevated arc (2 staggered pulses per primary, 1 per secondary)
        val pulseCount = if (isPrimary) 2 else 1
        for (pIdx in 0 until pulseCount) {
            val pulseU = ((arcPulsePhase + hubIdx * 0.23f + pIdx * 0.50f) % 1.0f).toDouble()
            val tailSteps = 8
            for (tStep in 0..tailSteps) {
                val uTail = (pulseU - tStep * 0.014).coerceIn(0.0, 1.0)
                val surfacePt = slerpUnitVec(originVec, destVec, uTail)
                val alt = 1.0 + (peakAlt - 1.0) * sin(PI * uTail).coerceAtLeast(0.0).pow(0.84)
                val camPt = camera.worldToCamera(surfacePt).scaled(alt)
                if (isElevatedPointVisible(camPt)) {
                    val sx = (cx + camPt.x * radius).toFloat()
                    val sy = (cy - camPt.y * radius).toFloat()
                    val fade = 1.0f - (tStep.toFloat() / tailSteps.toFloat())
                    if (tStep == 0) {
                        drawCircle(arcColor.copy(alpha = 0.36f), radius = 6.2f, center = Offset(sx, sy))
                        drawCircle(palette.arcPulseHead, radius = 2.6f, center = Offset(sx, sy))
                    } else {
                        drawCircle(
                            color = arcColor.copy(alpha = fade * 0.65f),
                            radius = (1.0f + fade * 1.6f),
                            center = Offset(sx, sy)
                        )
                    }
                }
            }
        }

        // Relay hub diamond beacon on visible hemisphere
        val hubCam = camera.worldToCamera(destVec)
        if (hubCam.z > 0.04) {
            val hx = (cx + hubCam.x * radius).toFloat()
            val hy = (cy - hubCam.y * radius).toFloat()
            val dSz = if (isPrimary) 5.6f else 4.2f
            val diamond = Path().apply {
                moveTo(hx, hy - dSz)
                lineTo(hx + dSz, hy)
                lineTo(hx, hy + dSz)
                lineTo(hx - dSz, hy)
                close()
            }
            if (isPrimary) {
                drawCircle(
                    color = palette.hubColor.copy(alpha = 0.28f),
                    radius = 9.5f * beaconPulse.coerceIn(0.85f, 1.35f),
                    center = Offset(hx, hy),
                    style = Stroke(width = 1.2f)
                )
            }
            drawPath(diamond, Color(0xFF070B14))
            drawPath(diamond, palette.hubColor, style = Stroke(width = 1.5f))
            drawCircle(palette.hubColor, radius = 1.8f, center = Offset(hx, hy))
        }
    }

    // 2. Animated Transcontinental Broadcast Flight Vector + Fading Dotted Contrail + True Heading
    val destVec = primaryHub.unitVec
    val flightOmega = acos(originVec.dot(destVec).coerceIn(-1.0, 1.0))
    val flightPeakAlt = 1.0 + (0.055 + 0.115 * (flightOmega / PI)).coerceAtMost(0.18)

    fun flightPointAt(u: Double): GlobeVec3 {
        val uClamped = u.coerceIn(0.0, 1.0)
        val surface = slerpUnitVec(originVec, destVec, uClamped)
        val alt = 1.0 + (flightPeakAlt - 1.0) * sin(PI * uClamped).coerceAtLeast(0.0).pow(0.82)
        return camera.worldToCamera(surface).scaled(alt)
    }

    // Fading dotted contrail behind aircraft
    val contrailSpan = 0.34
    val contrailDots = 20
    val curU = planeFlightT.toDouble().coerceIn(0.01, 0.99)
    for (d in 1..contrailDots) {
        val frac = d.toDouble() / contrailDots.toDouble()
        val uDot = curU - frac * contrailSpan
        if (uDot >= 0.0) {
            val pt = flightPointAt(uDot)
            if (isElevatedPointVisible(pt)) {
                val dx = (cx + pt.x * radius).toFloat()
                val dy = (cy - pt.y * radius).toFloat()
                val fade = (1.0f - frac.toFloat()).pow(1.45f)
                drawCircle(
                    color = palette.contrailColor.copy(alpha = (fade * 0.82f).coerceIn(0.06f, 0.82f)),
                    radius = (0.9f + fade * 1.9f),
                    center = Offset(dx, dy)
                )
            }
        }
    }

    // Aircraft position & tangent for true screen-space heading rotation
    val pNow = flightPointAt(curU)
    val pNext = flightPointAt((curU + 0.018).coerceAtMost(1.0))
    if (isElevatedPointVisible(pNow)) {
        val px = (cx + pNow.x * radius).toFloat()
        val py = (cy - pNow.y * radius).toFloat()
        val nx = (cx + pNext.x * radius).toFloat()
        val ny = (cy - pNext.y * radius).toFloat()
        val headingRad = atan2((ny - py).toDouble(), (nx - px).toDouble())
        val headingDeg = Math.toDegrees(headingRad).toFloat() + 90f
        val depthScale = (0.86f + pNow.z.toFloat().coerceIn(0f, 1.2f) * 0.22f)
        val pSz = 10.2f * depthScale

        drawCircle(
            color = palette.arcPrimary.copy(alpha = 0.22f),
            radius = pSz * 1.55f,
            center = Offset(px, py)
        )
        drawVectorBroadcastAircraft(
            px = px,
            py = py,
            size = pSz,
            headingDeg = headingDeg,
            hullColor = palette.planeHullColor,
            outlineColor = palette.planeOutlineColor,
            accentColor = palette.arcPrimary
        )
    }
}

private fun DrawScope.drawVectorBroadcastAircraft(
    px: Float,
    py: Float,
    size: Float,
    headingDeg: Float,
    hullColor: Color,
    outlineColor: Color,
    accentColor: Color
) {
    rotate(degrees = headingDeg, pivot = Offset(px, py)) {
        val planePath = Path().apply {
            // Sleek swept-wing twin-jet broadcast relay aircraft
            moveTo(px, py - size)
            lineTo(px + size * 0.19f, py - size * 0.30f)
            lineTo(px + size * 0.96f, py + size * 0.14f)
            lineTo(px + size * 0.96f, py + size * 0.34f)
            lineTo(px + size * 0.19f, py + size * 0.14f)
            lineTo(px + size * 0.15f, py + size * 0.66f)
            lineTo(px + size * 0.44f, py + size * 0.86f)
            lineTo(px + size * 0.44f, py + size * 0.98f)
            lineTo(px, py + size * 0.82f)
            lineTo(px - size * 0.44f, py + size * 0.98f)
            lineTo(px - size * 0.44f, py + size * 0.86f)
            lineTo(px - size * 0.15f, py + size * 0.66f)
            lineTo(px - size * 0.19f, py + size * 0.14f)
            lineTo(px - size * 0.96f, py + size * 0.34f)
            lineTo(px - size * 0.96f, py + size * 0.14f)
            lineTo(px - size * 0.19f, py - size * 0.30f)
            close()
        }
        drawPath(planePath, color = outlineColor, style = Stroke(width = 2.6f, join = StrokeJoin.Round))
        drawPath(planePath, color = hullColor)
        // Wingtip nav strobes (port red / starboard accent)
        drawCircle(Color(0xFFFF4D4D), radius = 1.4f, center = Offset(px - size * 0.92f, py + size * 0.24f))
        drawCircle(accentColor, radius = 1.4f, center = Offset(px + size * 0.92f, py + size * 0.24f))
    }
}

private fun DrawScope.drawCountryBeacons3D(
    pins: List<GlobeCountryPin>,
    selectedCountryCode: String,
    camera: GlobeCameraBasis,
    palette: GlobeLensPalette,
    cx: Float,
    cy: Float,
    radius: Float,
    beaconPulse: Float,
    onProjectedReady: (List<Triple<GlobeCountryPin, Offset, Float>>) -> Unit
) {
    val projected = ArrayList<Triple<GlobeCountryPin, Offset, Float>>(pins.size)
    var selectedDrawPos: Triple<Float, Float, Float>? = null

    pins.forEach { pin ->
        val (x, y, z) = camera.projectGeo(pin.latDeg, pin.lonDeg, cx, cy, radius)
        projected.add(Triple(pin, Offset(x, y), z))
        if (z > 0.05f) {
            val isSel = pin.countryCode.equals(selectedCountryCode, true)
            if (isSel) {
                selectedDrawPos = Triple(x, y, z)
            } else {
                val depthScale = (0.72f + z * 0.32f).coerceIn(0.70f, 1.06f)
                drawCircle(
                    color = Color(0xFF040812),
                    radius = 4.2f * depthScale,
                    center = Offset(x, y)
                )
                drawCircle(
                    color = palette.pinIdle.copy(alpha = (0.65f + z * 0.35f).coerceIn(0.6f, 1f)),
                    radius = 2.5f * depthScale,
                    center = Offset(x, y)
                )
            }
        }
    }

    // Render active country target beacon last so it always sits cleanly above neighbors
    selectedDrawPos?.let { (sx, sy, sz) ->
        val depthScale = (0.85f + sz * 0.22f).coerceIn(0.85f, 1.12f)
        val activeCol = palette.pinActive
        // Expanding harmonic RF ring
        drawCircle(
            color = activeCol.copy(alpha = (0.48f - (beaconPulse - 0.72f) * 0.35f).coerceIn(0.08f, 0.45f)),
            radius = 15.5f * beaconPulse * depthScale,
            center = Offset(sx, sy),
            style = Stroke(width = 1.5f)
        )
        // Precision machined target crosshair brackets around active pin
        val b = 10.5f * depthScale
        val arm = 3.6f
        val bracketCol = Color.White.copy(alpha = 0.88f)
        drawLine(bracketCol, Offset(sx - b, sy - b), Offset(sx - b + arm, sy - b), 1.3f)
        drawLine(bracketCol, Offset(sx - b, sy - b), Offset(sx - b, sy - b + arm), 1.3f)
        drawLine(bracketCol, Offset(sx + b, sy - b), Offset(sx + b - arm, sy - b), 1.3f)
        drawLine(bracketCol, Offset(sx + b, sy - b), Offset(sx + b, sy - b + arm), 1.3f)
        drawLine(bracketCol, Offset(sx - b, sy + b), Offset(sx - b + arm, sy + b), 1.3f)
        drawLine(bracketCol, Offset(sx - b, sy + b), Offset(sx - b, sy + b - arm), 1.3f)
        drawLine(bracketCol, Offset(sx + b, sy + b), Offset(sx + b - arm, sy + b), 1.3f)
        drawLine(bracketCol, Offset(sx + b, sy + b), Offset(sx + b, sy + b - arm), 1.3f)

        drawCircle(Color(0xFF060910), radius = 7.4f * depthScale, center = Offset(sx, sy))
        drawCircle(activeCol, radius = 4.9f * depthScale, center = Offset(sx, sy))
        drawCircle(Color.White, radius = 1.8f * depthScale, center = Offset(sx, sy))
    }

    onProjectedReady(projected)
}

private fun DrawScope.drawBroadcastAtlas2D(
    landmasses: List<PrecomputedLandmass>,
    pins: List<GlobeCountryPin>,
    selectedCountryCode: String,
    originPin: GlobeCountryPin,
    relayHubs: List<BroadcastRelayHub>,
    primaryHub: BroadcastRelayHub,
    subsolarGeo: GeoCoord,
    lensMode: GlobeLensMode,
    palette: GlobeLensPalette,
    zoomScale: Float,
    atlasPanX: Float,
    atlasPanY: Float,
    arcPulsePhase: Float,
    planeFlightT: Float,
    beaconPulse: Float,
    onProjectedReady: (List<Triple<GlobeCountryPin, Offset, Float>>) -> Unit
) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val cy = h * 0.5f
    val dashedEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 6f), 0f)

    fun mapX(lon: Double): Float = cx + (((lon + 180.0) / 360.0 * w).toFloat() - cx) * zoomScale + atlasPanX
    fun mapY(lat: Double): Float = cy + (((90.0 - lat) / 180.0 * h).toFloat() - cy) * zoomScale + atlasPanY

    // Deep ocean bathymetry backdrop
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(palette.oceanAbyss, palette.oceanMid, palette.oceanAbyss)
        ),
        topLeft = Offset.Zero,
        size = size
    )

    // 15-degree Vernier Graticule
    for (lat in -75..75 step 15) {
        val y = mapY(lat.toDouble())
        val isEq = lat == 0
        drawLine(
            color = if (isEq) palette.graticuleEquator else palette.graticuleMinor,
            start = Offset(0f, y),
            end = Offset(w, y),
            strokeWidth = if (isEq) 1.5f else 0.8f
        )
    }
    listOf(23.44, -23.44, 66.56, -66.56).forEach { spLat ->
        val y = mapY(spLat)
        drawLine(
            color = palette.graticuleTropic,
            start = Offset(0f, y),
            end = Offset(w, y),
            strokeWidth = 0.95f,
            pathEffect = dashedEffect
        )
    }
    for (lon in -165..165 step 15) {
        val x = mapX(lon.toDouble())
        val isPrime = lon == 0
        drawLine(
            color = if (isPrime) palette.graticuleMeridian else palette.graticuleMinor,
            start = Offset(x, 0f),
            end = Offset(x, h),
            strokeWidth = if (isPrime) 1.25f else 0.8f
        )
    }

    // Continents, Islands & Relief Contours
    landmasses.forEach { land ->
        val path = Path()
        land.outerRaw.forEachIndexed { idx, (la, lo) ->
            val x = mapX(lo)
            val y = mapY(la)
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        val isIce = land.kind == LandmassKind.ICE_SHEET
        drawPath(path, palette.coastHalo, style = Stroke(width = 2.6f, join = StrokeJoin.Round))
        drawPath(path, if (isIce) palette.iceFill else palette.landFill)

        land.reliefRaw.forEach { ring ->
            val rPath = Path()
            ring.forEachIndexed { idx, (la, lo) ->
                val x = mapX(lo)
                val y = mapY(la)
                if (idx == 0) rPath.moveTo(x, y) else rPath.lineTo(x, y)
            }
            rPath.close()
            drawPath(rPath, palette.reliefFill)
            drawPath(rPath, palette.reliefStroke, style = Stroke(width = 0.8f))
        }
        drawPath(
            path = path,
            color = if (isIce) palette.iceStroke else palette.coastStroke,
            style = Stroke(width = 1.2f, join = StrokeJoin.Round)
        )
    }

    // Real-time Solar Terminator Wave Curve in Daylight / Night modes
    if (lensMode != GlobeLensMode.RADAR) {
        val declRad = (if (abs(subsolarGeo.latDeg) < 0.35) 0.35 else subsolarGeo.latDeg) * GLOBE_DEG_TO_RAD
        val tanDecl = kotlin.math.tan(declRad)
        val nightPoly = Path()
        val termLine = Path()
        val nightSideAtBottom = declRad > 0.0
        for (lonStep in -180..180 step 4) {
            val deltaLonRad = (lonStep.toDouble() - subsolarGeo.lonDeg) * GLOBE_DEG_TO_RAD
            val latTermRad = kotlin.math.atan(-cos(deltaLonRad) / tanDecl)
            val latTermDeg = (latTermRad * GLOBE_RAD_TO_DEG).coerceIn(-89.0, 89.0)
            val sx = mapX(lonStep.toDouble())
            val sy = mapY(latTermDeg)
            if (lonStep == -180) {
                nightPoly.moveTo(sx, if (nightSideAtBottom) mapY(-90.0) else mapY(90.0))
                nightPoly.lineTo(sx, sy)
                termLine.moveTo(sx, sy)
            } else {
                nightPoly.lineTo(sx, sy)
                termLine.lineTo(sx, sy)
            }
        }
        nightPoly.lineTo(mapX(180.0), if (nightSideAtBottom) mapY(-90.0) else mapY(90.0))
        nightPoly.close()
        drawPath(nightPoly, palette.terminatorShadow.copy(alpha = if (lensMode == GlobeLensMode.DAYLIGHT) 0.36f else 0.28f))
        drawPath(termLine, palette.terminatorTwilight.copy(alpha = 0.48f), style = Stroke(width = 1.5f))
    }

    // Great-Circle Broadcast Relay Arcs (with clean antimeridian break detection)
    val originVec = geoToUnitVec(originPin.latDeg, originPin.lonDeg)
    relayHubs.forEachIndexed { idx, hub ->
        val destVec = hub.unitVec
        val isPrimary = hub.code == primaryHub.code
        val arcCol = if (isPrimary) palette.arcPrimary else palette.arcSecondary
        val path = Path()
        var prevLon: Double? = null
        val steps = 36
        for (s in 0..steps) {
            val u = s.toDouble() / steps.toDouble()
            val geo = unitVecToGeo(slerpUnitVec(originVec, destVec, u))
            val sx = mapX(geo.lonDeg)
            val sy = mapY(geo.latDeg)
            if (prevLon == null || abs(geo.lonDeg - prevLon) > 90.0) {
                path.moveTo(sx, sy)
            } else {
                path.lineTo(sx, sy)
            }
            prevLon = geo.lonDeg
        }
        drawPath(path, arcCol.copy(alpha = if (isPrimary) 0.68f else 0.42f), style = Stroke(width = if (isPrimary) 1.5f else 1.0f))

        // Traveling signal pulse on 2D atlas
        val pulseU = ((arcPulsePhase + idx * 0.23f) % 1.0f).toDouble()
        val pulseGeo = unitVecToGeo(slerpUnitVec(originVec, destVec, pulseU))
        val px = mapX(pulseGeo.lonDeg)
        val py = mapY(pulseGeo.latDeg)
        drawCircle(arcCol.copy(alpha = 0.35f), radius = 5.5f, center = Offset(px, py))
        drawCircle(palette.arcPulseHead, radius = 2.4f, center = Offset(px, py))
    }

    // Animated Flight Vector + Dotted Contrail in 2D Atlas Mode
    val curU = planeFlightT.toDouble().coerceIn(0.01, 0.99)
    val flightDest = primaryHub.unitVec
    for (d in 1..16) {
        val frac = d.toDouble() / 16.0
        val uDot = curU - frac * 0.30
        if (uDot >= 0.0) {
            val g = unitVecToGeo(slerpUnitVec(originVec, flightDest, uDot))
            val fade = (1.0f - frac.toFloat()).pow(1.4f)
            drawCircle(
                color = palette.contrailColor.copy(alpha = fade * 0.78f),
                radius = 0.9f + fade * 1.7f,
                center = Offset(mapX(g.lonDeg), mapY(g.latDeg))
            )
        }
    }
    val planeGeo = unitVecToGeo(slerpUnitVec(originVec, flightDest, curU))
    val nextGeo = unitVecToGeo(slerpUnitVec(originVec, flightDest, (curU + 0.018).coerceAtMost(1.0)))
    if (abs(nextGeo.lonDeg - planeGeo.lonDeg) < 90.0) {
        val px = mapX(planeGeo.lonDeg)
        val py = mapY(planeGeo.latDeg)
        val nx = mapX(nextGeo.lonDeg)
        val ny = mapY(nextGeo.latDeg)
        val headingDeg = Math.toDegrees(atan2((ny - py).toDouble(), (nx - px).toDouble())).toFloat() + 90f
        drawVectorBroadcastAircraft(
            px = px,
            py = py,
            size = 9.0f,
            headingDeg = headingDeg,
            hullColor = palette.planeHullColor,
            outlineColor = palette.planeOutlineColor,
            accentColor = palette.arcPrimary
        )
    }

    // Country Pins
    val nextProj = ArrayList<Triple<GlobeCountryPin, Offset, Float>>(pins.size)
    pins.forEach { pin ->
        val x = mapX(pin.lonDeg)
        val y = mapY(pin.latDeg)
        if (x in -16f..(w + 16f) && y in -16f..(h + 16f)) {
            nextProj.add(Triple(pin, Offset(x, y), 1f))
            val isSel = pin.countryCode.equals(selectedCountryCode, true)
            val dotCol = if (isSel) palette.pinActive else palette.pinIdle
            if (isSel) {
                drawCircle(dotCol.copy(alpha = 0.36f), radius = 13.5f * beaconPulse, center = Offset(x, y), style = Stroke(width = 1.4f))
            }
            drawCircle(Color(0xFF050A14), radius = if (isSel) 6.8f else 3.8f, center = Offset(x, y))
            drawCircle(dotCol, radius = if (isSel) 4.4f else 2.4f, center = Offset(x, y))
        }
    }
    onProjectedReady(nextProj)
}

// =================================================================================================
// PART 5: TACTILE HARDWARE INSTRUMENT BEZEL UI & INTERACTIVE 3D BROADCAST ATLAS COMPOSABLE
// =================================================================================================

private class ProjectedPinCache {
    var pins: List<Triple<GlobeCountryPin, Offset, Float>> = emptyList()
}

@Composable
private fun GlobeHardwareKeycap(
    active: Boolean,
    bgIdle: Color,
    bgActive: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "keycapScale"
    )
    val animatedBg by animateColorAsState(
        targetValue = if (active) bgActive else bgIdle,
        animationSpec = tween(160),
        label = "keycapBg"
    )
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(RoundedCornerShape(8.dp))
            .background(animatedBg)
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun GlobeLensModeSelector(
    activeLens: GlobeLensMode,
    onSelectLens: (GlobeLensMode) -> Unit,
    recessBg: Color,
    chipIdleBg: Color,
    borderColor: Color,
    inkPrimary: Color,
    inkMuted: Color,
    monoFont: androidx.compose.ui.text.font.FontFamily,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(recessBg)
            .border(1.dp, borderColor, RoundedCornerShape(9.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlobeLensMode.entries.forEach { mode ->
            val selected = mode == activeLens
            val icon: ImageVector = when (mode) {
                GlobeLensMode.DAYLIGHT -> Icons.Rounded.WbSunny
                GlobeLensMode.NIGHT -> Icons.Rounded.DarkMode
                GlobeLensMode.RADAR -> Icons.Rounded.Radar
            }
            val bgCol by animateColorAsState(
                targetValue = if (selected) Color(0xFF1B1E27) else chipIdleBg,
                animationSpec = tween(160),
                label = "lensBg"
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(bgCol)
                    .border(
                        width = if (selected) 1.dp else 0.5.dp,
                        color = if (selected) mode.ledColor.copy(alpha = 0.75f) else Color.Transparent,
                        shape = RoundedCornerShape(6.dp)
                    )
                    .clickable {
                        if (!selected) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectLens(mode)
                        }
                    }
                    .padding(horizontal = 7.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(if (selected) mode.ledColor else inkMuted.copy(alpha = 0.35f))
                )
                Icon(
                    imageVector = icon,
                    contentDescription = mode.shortLabel,
                    tint = if (selected) Color(0xFFF8FAFC) else inkMuted,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = mode.shortLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 0.4.sp
                    ),
                    color = if (selected) Color(0xFFF8FAFC) else inkPrimary.copy(alpha = 0.72f),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Interactive 60fps Tactile Hardware 3D Broadcast Globe & 2D World Atlas for Live Radio & Live TV:
 * - True shaded 3D spherical Earth with multi-layer ocean bathymetry, atmospheric Fresnel limb halo,
 *   specular sun-glint, and analytical real-time solar terminator twilight band (Daylight / Night / Radar)
 * - Horizon-clipped orthographic projection of 34 high-precision continents, archipelagos & relief contours
 * - Elevated 3D great-circle broadcast relay arcs + animated aviation flight vector with fading dotted contrail
 * - Inertial touch drag physics, smooth camera ease-to-country, pinch-to-zoom, and 247-country search
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BounzeInteractive3DGlobeCard(
    selectedCountryCode: String,
    onSelectCountry: (GlobeCountryPin) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val haptic = LocalHapticFeedback.current
    val pins = remember { BounzeBroadcastDirectoryEngine.globePins }
    val landmasses = remember { BounzeWorldCartography.precomputedLandmasses }
    val starfield = remember { BounzeWorldCartography.starfield }
    val relayHubsCatalog = remember { BounzeWorldCartography.globalRelayHubs }

    val selectedPin = remember(selectedCountryCode, pins) {
        pins.firstOrNull { it.countryCode.equals(selectedCountryCode, true) }
    }
    val fallbackOriginPin = remember(selectedPin, pins) {
        selectedPin
            ?: pins.firstOrNull { it.countryCode.equals("PH", true) }
            ?: GlobeCountryPin("PH", "Philippines", 14.5995, 120.9842, 0xFFCCFF00)
    }

    // Tactile camera state (inertial spin + smooth ease-to-target)
    var yawDeg by remember { mutableFloatStateOf((-fallbackOriginPin.lonDeg).toFloat()) }
    var pitchDeg by remember { mutableFloatStateOf((fallbackOriginPin.latDeg * 0.72).toFloat().coerceIn(-68f, 68f)) }
    var velYaw by remember { mutableFloatStateOf(0f) }
    var velPitch by remember { mutableFloatStateOf(0f) }
    var zoomScale by remember { mutableFloatStateOf(1.10f) }
    var targetYawDeg by remember { mutableStateOf<Float?>(null) }
    var targetPitchDeg by remember { mutableStateOf<Float?>(null) }
    var targetZoomScale by remember { mutableStateOf<Float?>(null) }

    var atlasPanX by remember { mutableFloatStateOf(0f) }
    var atlasPanY by remember { mutableFloatStateOf(0f) }
    var autoSpin by remember { mutableStateOf(true) }
    var flatAtlasMode by remember { mutableStateOf(false) }
    var lensMode by remember { mutableStateOf(GlobeLensMode.DAYLIGHT) }
    var preferredHubCode by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var tappedCluster by remember { mutableStateOf<List<GlobeCountryPin>>(emptyList()) }
    val projectedPinCache = remember { ProjectedPinCache() }

    // Live UTC clock ticker (updates solar terminator ephemeris & HUD clock once per second)
    var utcNowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            utcNowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    // Smooth camera ease whenever external selectedCountryCode updates
    LaunchedEffect(selectedPin?.countryCode) {
        selectedPin?.let { pin ->
            targetYawDeg = normalizeLonDeg((-pin.lonDeg).toFloat())
            targetPitchDeg = (pin.latDeg * 0.74).toFloat().coerceIn(-68f, 68f)
        }
    }

    // Unified 60fps tactile inertia + critically-damped ease-to-country physics loop
    LaunchedEffect(flatAtlasMode) {
        while (!flatAtlasMode) {
            delay(16L)
            val tYaw = targetYawDeg
            val tPitch = targetPitchDeg
            val tZoom = targetZoomScale
            if (tYaw != null || tPitch != null || tZoom != null) {
                var stillEasing = false
                if (tYaw != null) {
                    val dYaw = shortestAngleDeltaDeg(yawDeg, tYaw)
                    if (abs(dYaw) > 0.16f) {
                        yawDeg = normalizeLonDeg(yawDeg + dYaw * 0.15f)
                        stillEasing = true
                    } else {
                        yawDeg = normalizeLonDeg(tYaw)
                        targetYawDeg = null
                    }
                }
                if (tPitch != null) {
                    val dPitch = tPitch - pitchDeg
                    if (abs(dPitch) > 0.16f) {
                        pitchDeg = (pitchDeg + dPitch * 0.15f).coerceIn(-78f, 78f)
                        stillEasing = true
                    } else {
                        pitchDeg = tPitch.coerceIn(-78f, 78f)
                        targetPitchDeg = null
                    }
                }
                if (tZoom != null) {
                    val dZoom = tZoom - zoomScale
                    if (abs(dZoom) > 0.008f) {
                        zoomScale = (zoomScale + dZoom * 0.16f).coerceIn(0.85f, 4.2f)
                        stillEasing = true
                    } else {
                        zoomScale = tZoom.coerceIn(0.85f, 4.2f)
                        targetZoomScale = null
                    }
                }
                if (!stillEasing) {
                    velYaw = 0f
                    velPitch = 0f
                }
            } else if (autoSpin) {
                yawDeg = normalizeLonDeg(yawDeg + 0.17f)
            } else if (abs(velYaw) > 0.008f || abs(velPitch) > 0.008f) {
                yawDeg = normalizeLonDeg(yawDeg + velYaw)
                pitchDeg = (pitchDeg + velPitch).coerceIn(-78f, 78f)
                velYaw *= 0.922f
                velPitch *= 0.922f
            }
        }
    }

    // Continuous optical animations (beacon harmonic pulse, RF packet transit, aviation flight, radar sweep)
    val infTransition = rememberInfiniteTransition(label = "bounzeAtlasAnim")
    val beaconPulse by infTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.52f,
        animationSpec = infiniteRepeatable(tween(1150, easing = LinearEasing), RepeatMode.Reverse),
        label = "beaconPulse"
    )
    val arcPulsePhase by infTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Restart),
        label = "arcPulsePhase"
    )
    val planeFlightT by infTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9200, easing = LinearEasing), RepeatMode.Restart),
        label = "planeFlightT"
    )
    val radarSweepDeg by infTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "radarSweepDeg"
    )

    val activeRelayHubs = remember(fallbackOriginPin.countryCode, preferredHubCode) {
        BounzeWorldCartography.activeRelayLinksFor(fallbackOriginPin, preferredHubCode)
    }
    val primaryRelayHub = remember(activeRelayHubs, relayHubsCatalog) {
        activeRelayHubs.firstOrNull() ?: relayHubsCatalog.first()
    }
    val primaryRouteDistanceKm = remember(fallbackOriginPin.countryCode, primaryRelayHub.code) {
        greatCircleDistanceKm(
            fallbackOriginPin.latDeg,
            fallbackOriginPin.lonDeg,
            primaryRelayHub.latDeg,
            primaryRelayHub.lonDeg
        ).roundToInt()
    }
    val activeStationCount = remember(fallbackOriginPin.countryCode) {
        BounzeWorldCartography.stationCountFor(fallbackOriginPin.countryCode)
    }
    val searchMatches = remember(searchQuery, pins) {
        val q = searchQuery.trim()
        if (q.isBlank()) emptyList()
        else pins.filter {
            it.countryName.contains(q, ignoreCase = true) || it.countryCode.contains(q, ignoreCase = true)
        }
    }

    // Industrial hardware chassis palette (matte anodized graphite in dark, warm studio bone in light)
    val isDark = tokens.palette.isDark
    val chassisBg = if (isDark) Color(0xFF141519) else Color(0xFFF4F1EA)
    val bayRecessBg = if (isDark) Color(0xFF0C0D11) else Color(0xFFE7E3D9)
    val keycapIdleBg = if (isDark) Color(0xFF1D1F26) else Color(0xFFFAF8F3)
    val hairlineBorder = if (isDark) Color(0xFF2B2E38) else Color(0xFF1C1E24).copy(alpha = 0.24f)
    val strongBorder = if (isDark) Color(0xFF393E4D) else Color(0xFF181A20)
    val inkPrimary = if (isDark) Color(0xFFF2F0EA) else Color(0xFF141519)
    val inkMuted = if (isDark) Color(0xFF8E94A4) else Color(0xFF595E6A)
    val singleAccent = tokens.palette.accent
    val onSingleAccent = if (singleAccent.luminance() > 0.45f) Color(0xFF111216) else Color(0xFFF8FAFC)

    val lensPalette = remember(lensMode) { paletteForLens(lensMode) }
    val subsolarGeo = remember(utcNowMs / 60_000L) { computeSubsolarGeo(utcNowMs) }
    val utcClockText = remember(utcNowMs / 1000L) { formatUtcClock(utcNowMs) }
    val cameraCenterLat = pitchDeg.toDouble().coerceIn(-89.9, 89.9)
    val cameraCenterLon = normalizeLonDeg(-yawDeg).toDouble()
    val vernierReadout = formatLatLonVernier(cameraCenterLat, cameraCenterLon)

    fun easeCameraTo(latDeg: Float, lonDeg: Float, targetZoom: Float? = null) {
        autoSpin = false
        velYaw = 0f
        velPitch = 0f
        flatAtlasMode = false
        targetYawDeg = normalizeLonDeg(-lonDeg)
        targetPitchDeg = (latDeg * 0.78f).coerceIn(-70f, 70f)
        if (targetZoom != null) {
            targetZoomScale = targetZoom.coerceIn(0.85f, 4.2f)
        }
    }

    fun focusAndSelectPin(pin: GlobeCountryPin) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        tappedCluster = emptyList()
        easeCameraTo(pin.latDeg.toFloat(), pin.lonDeg.toFloat(), targetZoom = max(zoomScale, 1.28f))
        onSelectCountry(pin)
    }

    fun adjustZoom(delta: Float) {
        val next = (zoomScale + delta).coerceIn(0.85f, 4.2f)
        if (flatAtlasMode) {
            zoomScale = next
            if (zoomScale <= 1.05f) {
                atlasPanX = 0f
                atlasPanY = 0f
            }
        } else {
            targetZoomScale = next
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(chassisBg)
            .padding(vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        // 1. MILLED HARDWARE INSTRUMENT HEADER + PRIMARY KEYCAPS
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(singleAccent)
                        .border(1.2.dp, strongBorder, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (flatAtlasMode) Icons.Rounded.Map else Icons.Rounded.Public,
                        contentDescription = null,
                        tint = onSingleAccent,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (flatAtlasMode) "WORLD BROADCAST ATLAS" else "3D BROADCAST ATLAS",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.6.sp
                        ),
                        color = inkPrimary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${pins.size} NATIONS · ${relayHubsCatalog.size} RF RELAY HUBS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontSize = 9.5.sp,
                            letterSpacing = 0.4.sp
                        ),
                        color = inkMuted,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlobeHardwareKeycap(
                    active = true,
                    bgIdle = keycapIdleBg,
                    bgActive = singleAccent,
                    borderColor = strongBorder,
                    onClick = {
                        flatAtlasMode = !flatAtlasMode
                        targetYawDeg = null
                        targetPitchDeg = null
                        targetZoomScale = null
                        zoomScale = if (flatAtlasMode) 1.0f else 1.10f
                        atlasPanX = 0f
                        atlasPanY = 0f
                        tappedCluster = emptyList()
                    },
                    modifier = Modifier.height(30.dp)
                ) {
                    Text(
                        text = if (flatAtlasMode) "3D" else "2D",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp
                        ),
                        color = onSingleAccent,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 9.dp)
                    )
                }
                if (!flatAtlasMode) {
                    GlobeHardwareKeycap(
                        active = autoSpin,
                        bgIdle = keycapIdleBg,
                        bgActive = singleAccent,
                        borderColor = if (autoSpin) strongBorder else hairlineBorder,
                        onClick = {
                            targetYawDeg = null
                            targetPitchDeg = null
                            autoSpin = !autoSpin
                        },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = if (autoSpin) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Toggle globe spin",
                            tint = if (autoSpin) onSingleAccent else inkPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                GlobeHardwareKeycap(
                    active = false,
                    bgIdle = keycapIdleBg,
                    bgActive = singleAccent,
                    borderColor = hairlineBorder,
                    onClick = { adjustZoom(-0.32f) },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ZoomOut,
                        contentDescription = "Zoom out",
                        tint = inkPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                }
                GlobeHardwareKeycap(
                    active = false,
                    bgIdle = keycapIdleBg,
                    bgActive = singleAccent,
                    borderColor = hairlineBorder,
                    onClick = { adjustZoom(0.32f) },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ZoomIn,
                        contentDescription = "Zoom in",
                        tint = inkPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }

        // 2. HARDWARE LENS MODE SWITCH (DAYLIGHT / NIGHT / RADAR) + TABULAR LAT/LON VERNIER READOUT
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlobeLensModeSelector(
                activeLens = lensMode,
                onSelectLens = { lensMode = it },
                recessBg = bayRecessBg,
                chipIdleBg = Color.Transparent,
                borderColor = hairlineBorder,
                inkPrimary = inkPrimary,
                inkMuted = inkMuted,
                monoFont = tokens.monoFont
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF0B0D12))
                    .border(1.dp, hairlineBorder, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Text(
                    text = vernierReadout,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.3.sp
                    ),
                    color = lensMode.ledColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // 3. QUICK CONTINENT JUMP KEYCAPS (SMOOTH CAMERA EASE)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            BounzeWorldCartography.continentTargets.forEach { target ->
                val distToCenter = greatCircleDistanceKm(
                    cameraCenterLat,
                    cameraCenterLon,
                    target.latDeg.toDouble(),
                    target.lonDeg.toDouble()
                )
                val isRegionFocused = !flatAtlasMode && distToCenter < 3600.0
                GlobeHardwareKeycap(
                    active = isRegionFocused,
                    bgIdle = keycapIdleBg,
                    bgActive = if (isDark) Color(0xFF232732) else Color(0xFF1A1C22),
                    borderColor = if (isRegionFocused) singleAccent.copy(alpha = 0.85f) else hairlineBorder,
                    onClick = { easeCameraTo(target.latDeg, target.lonDeg, target.defaultZoom) },
                    modifier = Modifier
                        .weight(1f)
                        .height(29.dp)
                ) {
                    Text(
                        text = target.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            letterSpacing = 0.3.sp
                        ),
                        color = if (isRegionFocused) Color(0xFFF8FAFC) else inkPrimary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 3.dp)
                    )
                }
            }
        }

        // 4. OPTICAL 3D SPHERICAL EARTH / 2D BROADCAST ATLAS VIEWPORT (436.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(436.dp)
                .background(Color(0xFF07090F))
                .border(1.5.dp, strongBorder)
                .pointerInput(flatAtlasMode) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        autoSpin = false
                        targetYawDeg = null
                        targetPitchDeg = null
                        targetZoomScale = null
                        if (zoom != 1f) {
                            zoomScale = (zoomScale * zoom).coerceIn(0.85f, 4.2f)
                        }
                        if (flatAtlasMode) {
                            val maxPanX = (size.width * (zoomScale - 1f) * 0.58f).coerceAtLeast(0f)
                            val maxPanY = (size.height * (zoomScale - 1f) * 0.58f).coerceAtLeast(0f)
                            atlasPanX = (atlasPanX + pan.x).coerceIn(-maxPanX, maxPanX)
                            atlasPanY = (atlasPanY + pan.y).coerceIn(-maxPanY, maxPanY)
                        } else {
                            val sensX = 0.36f / zoomScale.coerceAtLeast(1f)
                            val sensY = 0.31f / zoomScale.coerceAtLeast(1f)
                            val dx = pan.x * sensX
                            val dy = pan.y * sensY
                            yawDeg = normalizeLonDeg(yawDeg + dx)
                            pitchDeg = (pitchDeg + dy).coerceIn(-78f, 78f)
                            velYaw = dx * 0.42f
                            velPitch = dy * 0.42f
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { tapOffset ->
                        val visible = projectedPinCache.pins
                            .filter { it.third > 0.04f }
                            .map { it to hypot((it.second.x - tapOffset.x).toDouble(), (it.second.y - tapOffset.y).toDouble()) }
                            .sortedBy { it.second }
                        val nearest = visible.firstOrNull()
                        if (nearest != null && nearest.second <= 48.0) {
                            val nearby = visible.filter { it.second <= 26.0 }.map { it.first.first }.take(10)
                            if (nearby.size > 1) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                autoSpin = false
                                targetYawDeg = null
                                targetPitchDeg = null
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
                val radius = (min(w, h) * 0.445f) * zoomScale

                drawOpticalChamberBackdrop(
                    palette = lensPalette,
                    starfield = starfield,
                    cx = cx,
                    cy = cy,
                    radius = radius,
                    flatAtlasMode = flatAtlasMode
                )

                if (flatAtlasMode) {
                    drawBroadcastAtlas2D(
                        landmasses = landmasses,
                        pins = pins,
                        selectedCountryCode = selectedCountryCode,
                        originPin = fallbackOriginPin,
                        relayHubs = activeRelayHubs,
                        primaryHub = primaryRelayHub,
                        subsolarGeo = subsolarGeo,
                        lensMode = lensMode,
                        palette = lensPalette,
                        zoomScale = zoomScale,
                        atlasPanX = atlasPanX,
                        atlasPanY = atlasPanY,
                        arcPulsePhase = arcPulsePhase,
                        planeFlightT = planeFlightT,
                        beaconPulse = beaconPulse,
                        onProjectedReady = { projectedPinCache.pins = it }
                    )
                } else {
                    val camera = makeGlobeCameraBasis(yawDeg, pitchDeg)
                    val sunWorld = geoToUnitVec(subsolarGeo.latDeg, subsolarGeo.lonDeg)
                    val sunCam = camera.worldToCamera(sunWorld).normalized()

                    // Layer 1: Fresnel atmosphere + Ocean bathymetry + Specular highlight
                    drawEarthBathymetryAndAtmosphere(
                        palette = lensPalette,
                        lensMode = lensMode,
                        cx = cx,
                        cy = cy,
                        radius = radius,
                        sunCam = sunCam
                    )

                    // Layer 2: Sphere-clipped cartography, graticule, solar terminator, city lights & beacons
                    val sphereClip = Path().apply {
                        addOval(Rect(cx - radius, cy - radius, cx + radius, cy + radius))
                    }
                    clipPath(sphereClip) {
                        drawVernierGraticule3D(
                            camera = camera,
                            palette = lensPalette,
                            cx = cx,
                            cy = cy,
                            radius = radius
                        )
                        drawClippedLandmasses3D(
                            landmasses = landmasses,
                            camera = camera,
                            sunCam = sunCam,
                            lensMode = lensMode,
                            palette = lensPalette,
                            cx = cx,
                            cy = cy,
                            radius = radius
                        )
                        drawSolarTerminatorAndNightLights3D(
                            camera = camera,
                            sunCam = sunCam,
                            lensMode = lensMode,
                            palette = lensPalette,
                            cx = cx,
                            cy = cy,
                            radius = radius,
                            radarSweepDeg = radarSweepDeg
                        )
                        drawCountryBeacons3D(
                            pins = pins,
                            selectedCountryCode = selectedCountryCode,
                            camera = camera,
                            palette = lensPalette,
                            cx = cx,
                            cy = cy,
                            radius = radius,
                            beaconPulse = beaconPulse,
                            onProjectedReady = { projectedPinCache.pins = it }
                        )
                    }

                    // Precision Fresnel atmospheric rim hairline
                    drawCircle(
                        color = lensPalette.rimRing,
                        radius = radius,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.6f)
                    )

                    // Layer 3: Unclipped 3D Elevated Great-Circle Broadcast Arcs & Live Aviation Flight Vector
                    // Rendered outside sphereClip with true 3D body-occlusion so arcs visibly soar over the horizon!
                    drawElevatedGreatCircleArcsAndFlight3D(
                        originPin = fallbackOriginPin,
                        relayHubs = activeRelayHubs,
                        primaryHub = primaryRelayHub,
                        camera = camera,
                        palette = lensPalette,
                        cx = cx,
                        cy = cy,
                        radius = radius,
                        arcPulsePhase = arcPulsePhase,
                        planeFlightT = planeFlightT,
                        beaconPulse = beaconPulse
                    )
                }
            }

            // TOP-LEFT VIEWPORT HUD: Recessed Optical Lens Code + Live UTC Clock + Zoom
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xDC0B0E16))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(lensMode.ledColor)
                )
                Text(
                    text = "${lensMode.code} · $utcClockText · ${String.format(Locale.US, "%.1fx", zoomScale)}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.35.sp
                    ),
                    color = Color(0xFFE2E8F0),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // TOP-RIGHT VIEWPORT HUD: Tactile Recenter Button
            GlobeHardwareKeycap(
                active = false,
                bgIdle = Color(0xDC0B0E16),
                bgActive = singleAccent,
                borderColor = Color.White.copy(alpha = 0.22f),
                onClick = {
                    if (selectedPin != null) {
                        easeCameraTo(selectedPin.latDeg.toFloat(), selectedPin.lonDeg.toFloat(), targetZoom = 1.38f)
                    } else {
                        easeCameraTo(16f, 120f, targetZoom = 1.10f)
                        atlasPanX = 0f
                        atlasPanY = 0f
                    }
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MyLocation,
                    contentDescription = "Center on selected nation",
                    tint = Color(0xFFF8FAFC),
                    modifier = Modifier.size(17.dp)
                )
            }

            // BOTTOM VIEWPORT HUD ROW: Non-Overlapping Country Telemetry (Left) + Live Flight Vector (Right)
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                // Selected Country Flag + Station Count + Coordinates
                Row(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xE00B0E16))
                        .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BounzeNeoBrutalFlagBadge(
                        countryCode = fallbackOriginPin.countryCode,
                        width = 28.dp,
                        height = 19.dp
                    )
                    Column(modifier = Modifier.widthIn(max = 162.dp)) {
                        Text(
                            text = "${fallbackOriginPin.countryName} (${fallbackOriginPin.countryCode})",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp
                            ),
                            color = Color(0xFFF8FAFC),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Radio,
                                contentDescription = null,
                                tint = lensPalette.arcPrimary,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = "$activeStationCount STN · ${String.format(Locale.US, "%+.1f°,%+.1f°", fallbackOriginPin.latDeg, fallbackOriginPin.lonDeg)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontSize = 8.8.sp
                                ),
                                color = Color(0xFFCBD5E1),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Active Aviation Flight Vector & Great-Circle Relay Telemetry Chip
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xE00B0E16))
                        .border(1.dp, lensPalette.arcPrimary.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            easeCameraTo(
                                primaryRelayHub.latDeg.toFloat(),
                                primaryRelayHub.lonDeg.toFloat(),
                                targetZoom = 1.32f
                            )
                        }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Flight,
                        contentDescription = null,
                        tint = lensPalette.arcPrimary,
                        modifier = Modifier.size(13.dp)
                    )
                    Column {
                        Text(
                            text = "${fallbackOriginPin.countryCode}→${primaryRelayHub.code}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 9.5.sp
                            ),
                            color = Color(0xFFF8FAFC),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = String.format(Locale.US, "%,d KM", primaryRouteDistanceKm),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontSize = 8.5.sp
                            ),
                            color = lensPalette.arcPrimary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 5. GLOBAL RADIO RELAY HUBS STRIP (8 HUBS: TYO, SEL, MNL, LON, NYC, PAR, SYD, SAO)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "GLOBAL RF RELAY HUBS",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.5.sp
                    ),
                    color = inkMuted,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "LINK ${primaryRelayHub.callsign} · ${primaryRelayHub.bandLabel}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp
                    ),
                    color = inkPrimary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                relayHubsCatalog.forEach { hub ->
                    val isPrimary = hub.code == primaryRelayHub.code
                    GlobeHardwareKeycap(
                        active = isPrimary,
                        bgIdle = keycapIdleBg,
                        bgActive = if (isDark) Color(0xFF222631) else Color(0xFF181A20),
                        borderColor = if (isPrimary) singleAccent else hairlineBorder,
                        onClick = {
                            preferredHubCode = hub.code
                            easeCameraTo(hub.latDeg.toFloat(), hub.lonDeg.toFloat(), targetZoom = 1.32f)
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            BounzeNeoBrutalFlagBadge(
                                countryCode = hub.countryCode,
                                width = 20.dp,
                                height = 14.dp
                            )
                            Text(
                                text = hub.code,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 10.sp
                                ),
                                color = if (isPrimary) Color(0xFFF8FAFC) else inkPrimary,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = hub.city,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.bodyFont,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.sp
                                ),
                                color = if (isPrimary) Color(0xFFCBD5E1) else inkMuted,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 6. CLEAN RECESSED COUNTRY SEARCH BAR ACROSS ALL 247 NATIONS
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(bayRecessBg)
                .border(1.dp, hairlineBorder, RoundedCornerShape(10.dp))
                .padding(horizontal = 11.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = inkMuted,
                modifier = Modifier.size(16.dp)
            )
            Box(modifier = Modifier.weight(1f)) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = "Search ${pins.size} nations or tap any beacon on globe...",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = tokens.bodyFont),
                        color = inkMuted,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = inkPrimary
                    ),
                    cursorBrush = SolidColor(singleAccent),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (searchQuery.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Clear search",
                    tint = inkPrimary,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable { searchQuery = "" }
                )
            }
        }

        // 7. PRECISION COUNTRY DISAMBIGUATION / SEARCH RESULTS TRAY
        val shownPins = if (searchQuery.isNotBlank()) searchMatches else tappedCluster
        if (shownPins.isNotEmpty()) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (searchQuery.isNotBlank()) {
                        "MATCHING NATIONS (${shownPins.size})"
                    } else {
                        "SELECT NATION IN REGION (${shownPins.size})"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.5.sp
                    ),
                    color = inkMuted,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    shownPins.take(24).forEach { pin ->
                        val active = pin.countryCode.equals(selectedCountryCode, true)
                        val stnCount = BounzeWorldCartography.stationCountFor(pin.countryCode)
                        GlobeHardwareKeycap(
                            active = active,
                            bgIdle = keycapIdleBg,
                            bgActive = singleAccent,
                            borderColor = if (active) strongBorder else hairlineBorder,
                            onClick = { focusAndSelectPin(pin) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                BounzeNeoBrutalFlagBadge(
                                    countryCode = pin.countryCode,
                                    width = 22.dp,
                                    height = 15.dp
                                )
                                Text(
                                    text = "${pin.countryName} (${pin.countryCode})",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.5.sp
                                    ),
                                    color = if (active) onSingleAccent else inkPrimary,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$stnCount",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp
                                    ),
                                    color = if (active) onSingleAccent.copy(alpha = 0.78f) else inkMuted,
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
}
