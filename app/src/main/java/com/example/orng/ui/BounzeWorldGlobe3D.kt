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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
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
    val raw = countryCode.uppercase(Locale.US).trim()
    val iso = when {
        raw.isBlank() || raw == "ALL" || raw == "GLOBAL" || raw == "WORLD" || raw == "INT" -> "ALL"
        else -> raw.take(2)
    }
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
                    drawCircle(Color(0xFFFCD116), h * 0.15f, Offset(w * 0.17f, h * 0.5f))
                    drawStar5(w * 0.08f, h * 0.18f, h * 0.07f, Color(0xFFFCD116))
                    drawStar5(w * 0.08f, h * 0.82f, h * 0.07f, Color(0xFFFCD116))
                    drawStar5(w * 0.34f, h * 0.50f, h * 0.07f, Color(0xFFFCD116))
                }
                "JP" -> { drawRect(Color.White, Offset.Zero, size); drawCircle(Color(0xFFBC002D), h * 0.30f, Offset(w * 0.5f, h * 0.5f)) }
                "KR" -> {
                    drawRect(Color.White, Offset.Zero, size)
                    drawCircle(Color(0xFFCD2E3A), h * 0.24f, Offset(w * 0.5f, h * 0.44f))
                    drawCircle(Color(0xFF0047A0), h * 0.20f, Offset(w * 0.5f, h * 0.57f))
                    drawLine(Color(0xFF111111), Offset(w * 0.16f, h * 0.20f), Offset(w * 0.26f, h * 0.34f), 1.8f)
                    drawLine(Color(0xFF111111), Offset(w * 0.84f, h * 0.20f), Offset(w * 0.74f, h * 0.34f), 1.8f)
                    drawLine(Color(0xFF111111), Offset(w * 0.16f, h * 0.80f), Offset(w * 0.26f, h * 0.66f), 1.8f)
                    drawLine(Color(0xFF111111), Offset(w * 0.84f, h * 0.80f), Offset(w * 0.74f, h * 0.66f), 1.8f)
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
                    drawRect(Color(0xFFFF0000), Offset.Zero, Size(w * 0.26f, h))
                    drawRect(Color.White, Offset(w * 0.26f, 0f), Size(w * 0.48f, h))
                    drawRect(Color(0xFFFF0000), Offset(w * 0.74f, 0f), Size(w * 0.26f, h))
                    drawStar5(w * 0.5f, h * 0.5f, h * 0.24f, Color(0xFFFF0000))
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
                    val dia = Path().apply { moveTo(w * 0.5f, h * 0.12f); lineTo(w * 0.88f, h * 0.5f); lineTo(w * 0.5f, h * 0.88f); lineTo(w * 0.12f, h * 0.5f); close() }
                    drawPath(dia, Color(0xFFFFDF00))
                    drawCircle(Color(0xFF002776), h * 0.20f, Offset(w * 0.5f, h * 0.5f))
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
    var zoomScale by remember { mutableFloatStateOf(1.0f) }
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
        while (autoSpin && !flatAtlasMode) {
            delay(16L)
            yawDeg = (yawDeg + 0.24f) % 360f
        }
    }

    val pulseInf = rememberInfiniteTransition(label = "globePulse")
    val beaconPulse by pulseInf.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.45f,
        animationSpec = infiniteRepeatable(tween(1050, easing = LinearEasing), RepeatMode.Reverse),
        label = "beacon"
    )

    // 22 realistic multi-point continents & major archipelagos (latDeg to lonDeg)
    val landmasses: List<List<Pair<Double, Double>>> = remember {
        listOf(
            // North & Central America
            listOf(
                70.0 to -162.0, 71.0 to -135.0, 68.0 to -105.0, 62.0 to -78.0, 54.0 to -56.0,
                45.0 to -60.0, 40.0 to -74.0, 26.0 to -80.0, 29.0 to -90.0, 21.0 to -97.0,
                16.0 to -88.0, 9.0 to -79.0, 14.0 to -92.0, 23.0 to -106.0, 32.0 to -117.0,
                48.0 to -125.0, 58.0 to -138.0, 61.0 to -152.0
            ),
            // Greenland
            listOf(82.0 to -32.0, 78.0 to -18.0, 66.0 to -36.0, 60.0 to -45.0, 70.0 to -54.0, 78.0 to -68.0),
            // Cuba & Hispaniola
            listOf(23.0 to -84.0, 22.0 to -74.0, 19.8 to -75.0, 21.5 to -83.0),
            listOf(19.8 to -73.0, 19.2 to -68.4, 18.1 to -69.5, 18.5 to -74.0),
            // South America
            listOf(
                11.0 to -74.0, 10.0 to -62.0, 4.0 to -52.0, -5.0 to -35.0, -15.0 to -39.0,
                -23.0 to -43.0, -35.0 to -53.0, -46.0 to -66.0, -55.0 to -68.0, -46.0 to -75.0,
                -30.0 to -72.0, -18.0 to -71.0, -5.0 to -81.0, 4.0 to -77.0
            ),
            // UK & Ireland
            listOf(58.6 to -5.0, 57.5 to -1.8, 51.0 to 1.4, 50.1 to -5.5, 54.0 to -4.5),
            listOf(55.2 to -7.8, 54.2 to -5.5, 51.5 to -9.5, 53.5 to -10.0),
            // Iceland
            listOf(66.2 to -22.5, 66.0 to -14.5, 63.6 to -15.5, 64.0 to -22.5),
            // Scandinavia
            listOf(71.0 to 26.0, 68.0 to 30.0, 60.0 to 29.0, 56.0 to 15.0, 58.0 to 7.0, 64.0 to 10.0, 69.0 to 18.0),
            // Mainland Europe
            listOf(
                36.0 to -9.0, 43.0 to -9.0, 43.5 to -1.5, 48.5 to -4.5, 51.0 to 2.0, 54.0 to 9.0,
                55.0 to 21.0, 60.0 to 30.0, 54.0 to 39.0, 46.0 to 38.0, 41.0 to 29.0, 38.0 to 23.0,
                42.0 to 18.0, 45.0 to 13.0, 43.5 to 7.0, 37.0 to -1.0
            ),
            // Italy Peninsula
            listOf(45.5 to 10.0, 44.0 to 13.0, 40.0 to 18.5, 38.0 to 15.5, 41.5 to 12.0, 44.5 to 8.5),
            // Africa
            listOf(
                35.5 to -6.0, 37.0 to 10.0, 32.0 to 15.0, 31.5 to 32.5, 22.0 to 37.0, 12.0 to 44.0,
                11.5 to 51.0, -2.0 to 41.0, -15.0 to 40.5, -26.0 to 33.0, -34.5 to 20.0, -28.0 to 16.0,
                -15.0 to 12.0, -4.0 to 11.0, 4.5 to 9.0, 5.0 to -4.0, 12.0 to -16.5, 21.0 to -17.0
            ),
            // Madagascar
            listOf(-12.2 to 49.2, -16.0 to 50.2, -25.2 to 47.0, -24.5 to 44.0, -16.0 to 45.5),
            // Arabia & Middle East
            listOf(37.0 to 27.0, 41.0 to 41.0, 30.0 to 48.0, 23.0 to 59.0, 13.0 to 44.0, 29.0 to 34.5, 36.0 to 35.5),
            // Mainland Asia, Siberia, India & Indochina
            listOf(
                42.0 to 41.0, 56.0 to 58.0, 68.0 to 62.0, 73.0 to 105.0, 70.0 to 145.0, 65.0 to 176.0,
                53.0 to 158.0, 43.0 to 135.0, 39.0 to 122.0, 30.0 to 122.0, 22.0 to 114.0, 12.0 to 109.0,
                2.0 to 103.5, 16.0 to 97.0, 22.0 to 89.0, 8.0 to 77.5, 22.0 to 69.0, 25.5 to 61.0, 30.0 to 49.0
            ),
            // Korean Peninsula & Japan & Taiwan
            listOf(40.0 to 124.5, 41.0 to 129.5, 35.0 to 129.0, 34.8 to 126.2),
            listOf(45.0 to 144.5, 41.0 to 141.5, 35.5 to 140.8, 31.2 to 131.0, 34.5 to 131.0, 39.0 to 139.5),
            listOf(25.2 to 121.5, 22.0 to 121.0, 22.5 to 120.2, 24.8 to 120.8),
            // Philippines & Maritime Southeast Asia (Sumatra, Java, Borneo, PNG)
            listOf(18.5 to 120.6, 15.0 to 121.8, 7.0 to 126.2, 6.8 to 122.0, 13.0 to 120.2),
            listOf(5.5 to 95.5, -5.8 to 105.5, -8.5 to 115.0, -6.5 to 106.0, 3.0 to 99.0),
            listOf(6.8 to 117.0, 1.0 to 118.5, -3.5 to 115.0, 1.5 to 109.5),
            listOf(-1.0 to 131.0, -5.0 to 141.0, -10.0 to 150.0, -8.0 to 138.0),
            // Australia & New Zealand
            listOf(
                -11.5 to 131.0, -12.0 to 142.5, -24.0 to 153.0, -37.5 to 150.0, -38.5 to 141.0,
                -35.0 to 116.0, -22.0 to 113.5, -16.0 to 123.0
            ),
            listOf(-35.0 to 173.5, -39.0 to 178.0, -46.5 to 168.0, -41.5 to 171.5)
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
        tappedCluster = emptyList()
        yawDeg = (-pin.lonDeg).toFloat()
        pitchDeg = (pin.latDeg * 0.65).toFloat().coerceIn(-62f, 62f)
        onSelectCountry(pin)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(tokens.palette.surface)
            .border(2.5.dp, Color(0xFF111111), RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header + 3D Globe / 2D Atlas Mode Toggle + Zoom / Spin controls
        Row(
            modifier = Modifier.fillMaxWidth(),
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
                        .background(Color(0xFFCCFF00))
                        .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (flatAtlasMode) Icons.Rounded.Map else Icons.Rounded.Public,
                        contentDescription = null,
                        tint = Color(0xFF111111),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = if (flatAtlasMode) "WORLD BROADCAST ATLAS" else "3D WORLD BROADCAST GLOBE",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = tokens.palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${pins.size} nations | Tap any beacon to tune",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                        color = tokens.palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (flatAtlasMode) Color(0xFF7CD4FF) else Color(0xFFFFD84D))
                        .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                        .clickable {
                            flatAtlasMode = !flatAtlasMode
                            zoomScale = 1.0f
                            atlasPanX = 0f
                            atlasPanY = 0f
                            tappedCluster = emptyList()
                        }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (flatAtlasMode) "3D" else "2D",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = Color(0xFF111111)
                    )
                }
                if (!flatAtlasMode) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (autoSpin) Color(0xFFCCFF00) else tokens.palette.surface2)
                            .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                            .clickable { autoSpin = !autoSpin },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (autoSpin) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Auto-spin",
                            tint = if (autoSpin) Color(0xFF111111) else tokens.palette.ink,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(tokens.palette.surface2)
                        .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                        .clickable {
                            zoomScale = (zoomScale - 0.30f).coerceIn(0.85f, 4.2f)
                            if (zoomScale <= 1.05f) { atlasPanX = 0f; atlasPanY = 0f }
                        },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out", tint = tokens.palette.ink, modifier = Modifier.size(15.dp)) }
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(tokens.palette.surface2)
                        .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                        .clickable { zoomScale = (zoomScale + 0.30f).coerceIn(0.85f, 4.2f) },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in", tint = tokens.palette.ink, modifier = Modifier.size(15.dp)) }
            }
        }

        // Interactive 3D Globe OR Pannable/Zoomable 2D World Atlas | ALL 247 countries clickable!
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0C1222))
                .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
                .pointerInput(flatAtlasMode, zoomScale) {
                    detectDragGestures(
                        onDragStart = { autoSpin = false },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            if (flatAtlasMode) {
                                val maxPanX = (size.width * (zoomScale - 1f) * 0.55f).coerceAtLeast(0f)
                                val maxPanY = (size.height * (zoomScale - 1f) * 0.55f).coerceAtLeast(0f)
                                atlasPanX = (atlasPanX + dragAmount.x).coerceIn(-maxPanX, maxPanX)
                                atlasPanY = (atlasPanY + dragAmount.y).coerceIn(-maxPanY, maxPanY)
                            } else {
                                val dragSens = (0.42f / zoomScale.coerceAtLeast(1f))
                                yawDeg = (yawDeg + dragAmount.x * dragSens) % 360f
                                pitchDeg = (pitchDeg + dragAmount.y * (0.35f / zoomScale.coerceAtLeast(1f))).coerceIn(-75f, 75f)
                            }
                        }
                    )
                }
                .pointerInput(projectedPins) {
                    detectTapGestures { tapOffset ->
                        val visible = projectedPins
                            .filter { it.third > 0f }
                            .map { it to hypot((it.second.x - tapOffset.x).toDouble(), (it.second.y - tapOffset.y).toDouble()) }
                            .sortedBy { it.second }
                        val nearest = visible.firstOrNull()
                        if (nearest != null && nearest.second <= 46.0) {
                            val nearby = visible.filter { it.second <= 26.0 }.map { it.first.first }.take(8)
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

                if (flatAtlasMode) {
                    fun mapX(lon: Double): Float = cx + (((lon + 180.0) / 360.0 * w).toFloat() - cx) * zoomScale + atlasPanX
                    fun mapY(lat: Double): Float = cy + (((90.0 - lat) / 180.0 * h).toFloat() - cy) * zoomScale + atlasPanY

                    drawRect(Color(0xFF132F7A), Offset.Zero, size)
                    for (lat in -60..60 step 30) {
                        val y = mapY(lat.toDouble())
                        drawLine(Color.White.copy(alpha = 0.14f), Offset(0f, y), Offset(w, y), 1.1f)
                    }
                    for (lon in -150..150 step 30) {
                        val x = mapX(lon.toDouble())
                        drawLine(Color.White.copy(alpha = 0.14f), Offset(x, 0f), Offset(x, h), 1.1f)
                    }
                    drawLine(Color(0xFFCCFF00).copy(alpha = 0.25f), Offset(0f, mapY(0.0)), Offset(w, mapY(0.0)), 1.4f)

                    landmasses.forEach { poly ->
                        val path = Path()
                        poly.forEachIndexed { idx, (la, lo) ->
                            val x = mapX(lo)
                            val y = mapY(la)
                            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        path.close()
                        drawPath(path, Color(0xFFCCFF00))
                        drawPath(path, Color(0xFF111111), style = Stroke(width = 1.6f))
                    }

                    val nextProj = mutableListOf<Triple<GlobeCountryPin, Offset, Float>>()
                    pins.forEach { pin ->
                        val x = mapX(pin.lonDeg)
                        val y = mapY(pin.latDeg)
                        if (x in -16f..(w + 16f) && y in -16f..(h + 16f)) {
                            nextProj.add(Triple(pin, Offset(x, y), 1f))
                            val isSel = pin.countryCode.equals(selectedCountryCode, true)
                            val dotCol = if (isSel) Color(0xFFFF4D9E) else Color(pin.accentHex)
                            if (isSel) {
                                drawCircle(dotCol.copy(alpha = 0.45f), radius = 12f * beaconPulse, center = Offset(x, y))
                            }
                            drawCircle(Color(0xFF111111), radius = if (isSel) 7.5f else 4.2f, center = Offset(x, y))
                            drawCircle(dotCol, radius = if (isSel) 5.0f else 2.7f, center = Offset(x, y))
                        }
                    }
                    projectedPins = nextProj
                } else {
                    // 3D Orthographic Neo-Brutalist Broadcast Globe
                    val radius = (minOf(w, h) * 0.43f) * zoomScale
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
                    drawCircle(Color(0xFF04060D), radius = radius, center = Offset(cx + 8f, cy + 8f))
                    // Deep ocean cobalt fill
                    drawCircle(Color(0xFF1D4ED8), radius = radius, center = Offset(cx, cy))

                    val sphereClip = Path().apply {
                        addOval(Rect(cx - radius, cy - radius, cx + radius, cy + radius))
                    }
                    clipPath(sphereClip) {
                        for (lat in -60..60 step 30) {
                            val path = Path()
                            var started = false
                            for (lon in -180..180 step 10) {
                                val (x, y, z) = project(lat.toDouble(), lon.toDouble())
                                if (z > 0f) {
                                    if (!started) { path.moveTo(x, y); started = true } else path.lineTo(x, y)
                                } else started = false
                            }
                            drawPath(path, Color.White.copy(alpha = if (lat == 0) 0.28f else 0.15f), style = Stroke(width = if (lat == 0) 1.6f else 1.1f))
                        }
                        for (lon in -180 until 180 step 30) {
                            val path = Path()
                            var started = false
                            for (lat in -85..85 step 8) {
                                val (x, y, z) = project(lat.toDouble(), lon.toDouble())
                                if (z > 0f) {
                                    if (!started) { path.moveTo(x, y); started = true } else path.lineTo(x, y)
                                } else started = false
                            }
                            drawPath(path, Color.White.copy(alpha = 0.15f), style = Stroke(width = 1.1f))
                        }

                        landmasses.forEach { poly ->
                            val pts = poly.map { (la, lo) -> project(la, lo) }
                            if (pts.any { it.third > 0f }) {
                                val path = Path()
                                pts.forEachIndexed { idx, (x, y, _) ->
                                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                }
                                path.close()
                                drawPath(path, Color(0xFFCCFF00))
                                drawPath(path, Color(0xFF111111), style = Stroke(width = 2.2f))
                            }
                        }

                        val nextProj = mutableListOf<Triple<GlobeCountryPin, Offset, Float>>()
                        pins.forEach { pin ->
                            val (x, y, z) = project(pin.latDeg, pin.lonDeg)
                            nextProj.add(Triple(pin, Offset(x, y), z))
                            if (z > 0.08f) {
                                val isSel = pin.countryCode.equals(selectedCountryCode, true)
                                val dotCol = if (isSel) Color(0xFFFF4D9E) else Color(pin.accentHex)
                                if (isSel) {
                                    drawCircle(dotCol.copy(alpha = 0.42f), radius = 14f * beaconPulse, center = Offset(x, y))
                                }
                                drawCircle(Color(0xFF111111), radius = if (isSel) 9.0f else 5.6f, center = Offset(x, y))
                                drawCircle(dotCol, radius = if (isSel) 6.0f else 3.8f, center = Offset(x, y))
                            }
                        }
                        projectedPins = nextProj
                    }

                    drawCircle(Color(0xFFCCFF00), radius = radius, center = Offset(cx, cy), style = Stroke(width = 3.2f))
                }
            }

            // Live Selected Nation Telemetry Badge anchored bottom-left inside globe frame
            if (selectedPin != null) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xEE11131C))
                        .border(1.8.dp, Color(0xFFCCFF00), RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    BounzeNeoBrutalFlagBadge(countryCode = selectedPin.countryCode, width = 26.dp, height = 18.dp)
                    Column {
                        Text(
                            text = "${selectedPin.countryName.uppercase(Locale.US)} (${selectedPin.countryCode})",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 9.5.sp
                            ),
                            color = Color(0xFFCCFF00),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = String.format(Locale.US, "LAT %+.1f | LON %+.1f", selectedPin.latDeg, selectedPin.lonDeg),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 8.5.sp),
                            color = Color.White.copy(alpha = 0.80f)
                        )
                    }
                }
            }
        }

        // Built-in Live Country Search across ALL 245 nations (no static pinned clutter!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(11.dp))
                .background(tokens.palette.surface2)
                .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(11.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(16.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = "Search all ${pins.size} countries or tap directly on map...",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                        color = tokens.palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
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

        // Precision Disambiguation Strip when tapping dense regions (e.g. Europe / Caribbean / Pacific) OR live search matches
        val shownPins = if (searchQuery.isNotBlank()) searchMatches else tappedCluster
        if (shownPins.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (searchQuery.isNotBlank()) "MATCHING COUNTRIES (${shownPins.size})" else "TAP COUNTRY IN THIS REGION",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 9.5.sp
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
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (active) Color(0xFFCCFF00) else tokens.palette.surface2)
                                .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                                .clickable { focusAndSelectPin(pin) }
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            BounzeNeoBrutalFlagBadge(countryCode = pin.countryCode, width = 22.dp, height = 15.dp)
                            Text(
                                text = "${pin.countryName} (${pin.countryCode})",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 10.sp
                                ),
                                color = if (active) Color(0xFF111111) else tokens.palette.ink,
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
