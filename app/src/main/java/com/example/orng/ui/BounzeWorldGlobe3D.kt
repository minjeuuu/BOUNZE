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
    val cc = countryCode.uppercase(Locale.US).trim().take(3)
    val iso = if (cc == "ALL" || cc == "GL" || cc.isBlank()) "ALL" else cc.take(2)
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
                drawRect(c1, Offset.Zero, Size(w, h / 3f + 0.5f))
                drawRect(c2, Offset(0f, h / 3f), Size(w, h / 3f + 0.5f))
                drawRect(c3, Offset(0f, 2f * h / 3f), Size(w, h / 3f + 0.5f))
            }
            fun vTri(c1: Color, c2: Color, c3: Color) {
                drawRect(c1, Offset.Zero, Size(w / 3f + 0.5f, h))
                drawRect(c2, Offset(w / 3f, 0f), Size(w / 3f + 0.5f, h))
                drawRect(c3, Offset(2f * w / 3f, 0f), Size(w / 3f + 0.5f, h))
            }
            fun hBi(top: Color, bot: Color) {
                drawRect(top, Offset.Zero, Size(w, h * 0.5f + 0.5f))
                drawRect(bot, Offset(0f, h * 0.5f), Size(w, h * 0.5f + 0.5f))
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
            fun unionCanton(bg: Color, starColor: Color) {
                drawRect(bg, Offset.Zero, size)
                drawRect(Color(0xFF012169), Offset.Zero, Size(w * 0.48f, h * 0.52f))
                drawRect(Color.White, Offset(w * 0.20f, 0f), Size(w * 0.08f, h * 0.52f))
                drawRect(Color.White, Offset(0f, h * 0.20f), Size(w * 0.48f, h * 0.12f))
                drawRect(Color(0xFFC8102E), Offset(w * 0.22f, 0f), Size(w * 0.04f, h * 0.52f))
                drawRect(Color(0xFFC8102E), Offset(0f, h * 0.23f), Size(w * 0.48f, h * 0.06f))
                drawCircle(starColor, h * 0.09f, Offset(w * 0.74f, h * 0.30f))
                drawCircle(starColor, h * 0.07f, Offset(w * 0.84f, h * 0.55f))
                drawCircle(starColor, h * 0.08f, Offset(w * 0.72f, h * 0.76f))
            }
            fun chevron(c1: Color, c2: Color, c3: Color, triColor: Color, dot: Color? = null) {
                hTri(c1, c2, c3)
                val tri = Path().apply { moveTo(0f, 0f); lineTo(w * 0.42f, h * 0.5f); lineTo(0f, h); close() }
                drawPath(tri, triColor)
                if (dot != null) drawCircle(dot, h * 0.11f, Offset(w * 0.15f, h * 0.5f))
            }

            when (iso) {
                "ALL" -> {
                    drawRect(Color(0xFF141622), Offset.Zero, size)
                    drawCircle(Color(0xFFCCFF00), h * 0.36f, Offset(w * 0.5f, h * 0.5f), style = Stroke(2.2f))
                    drawLine(Color(0xFF7CD4FF), Offset(w * 0.22f, h * 0.5f), Offset(w * 0.78f, h * 0.5f), 1.8f)
                    drawLine(Color(0xFF7CD4FF), Offset(w * 0.5f, h * 0.14f), Offset(w * 0.5f, h * 0.86f), 1.8f)
                }
                // Southeast & East Asia
                "PH" -> {
                    hBi(Color(0xFF0038A8), Color(0xFFCE1126))
                    val tri = Path().apply { moveTo(0f, 0f); lineTo(w * 0.44f, h * 0.5f); lineTo(0f, h); close() }
                    drawPath(tri, Color.White)
                    drawCircle(Color(0xFFFCD116), h * 0.16f, Offset(w * 0.16f, h * 0.5f))
                }
                "JP" -> { drawRect(Color.White, Offset.Zero, size); drawCircle(Color(0xFFBC002D), h * 0.30f, Offset(w * 0.5f, h * 0.5f)) }
                "KR" -> {
                    drawRect(Color.White, Offset.Zero, size)
                    drawCircle(Color(0xFFCD2E3A), h * 0.25f, Offset(w * 0.5f, h * 0.44f))
                    drawCircle(Color(0xFF0047A0), h * 0.20f, Offset(w * 0.5f, h * 0.58f))
                }
                "TW" -> {
                    drawRect(Color(0xFFFE0000), Offset.Zero, size)
                    drawRect(Color(0xFF000095), Offset.Zero, Size(w * 0.5f, h * 0.52f))
                    drawCircle(Color.White, h * 0.14f, Offset(w * 0.25f, h * 0.26f))
                }
                "CN" -> {
                    drawRect(Color(0xFFDE2910), Offset.Zero, size)
                    drawCircle(Color(0xFFFFDE00), h * 0.15f, Offset(w * 0.20f, h * 0.28f))
                    drawCircle(Color(0xFFFFDE00), h * 0.06f, Offset(w * 0.36f, h * 0.20f))
                    drawCircle(Color(0xFFFFDE00), h * 0.06f, Offset(w * 0.39f, h * 0.36f))
                }
                "HK" -> { drawRect(Color(0xFFDE2910), Offset.Zero, size); drawCircle(Color.White, h * 0.24f, Offset(w * 0.5f, h * 0.5f)) }
                "MO" -> { drawRect(Color(0xFF00785E), Offset.Zero, size); drawCircle(Color.White, h * 0.22f, Offset(w * 0.5f, h * 0.56f)); drawCircle(Color(0xFFFFDE00), h * 0.08f, Offset(w * 0.5f, h * 0.26f)) }
                "SG" -> { hBi(Color(0xFFEF3340), Color.White); drawCircle(Color.White, h * 0.15f, Offset(w * 0.24f, h * 0.26f)); drawCircle(Color(0xFFEF3340), h * 0.12f, Offset(w * 0.28f, h * 0.26f)) }
                "ID", "MC" -> hBi(Color(0xFFCE1126), Color.White)
                "MY" -> {
                    for (i in 0 until 7) drawRect(if (i % 2 == 0) Color(0xFFCC0001) else Color.White, Offset(0f, i * h / 7f), Size(w, h / 7f + 0.5f))
                    drawRect(Color(0xFF010066), Offset.Zero, Size(w * 0.48f, h * 0.55f))
                    drawCircle(Color(0xFFFFCC00), h * 0.14f, Offset(w * 0.24f, h * 0.28f))
                }
                "TH" -> {
                    drawRect(Color(0xFFA51931), Offset.Zero, Size(w, h))
                    drawRect(Color.White, Offset(0f, h * 0.17f), Size(w, h * 0.66f))
                    drawRect(Color(0xFF2D2A4A), Offset(0f, h * 0.33f), Size(w, h * 0.34f))
                }
                "VN" -> { drawRect(Color(0xFFDA251D), Offset.Zero, size); drawCircle(Color(0xFFFFFF00), h * 0.22f, Offset(w * 0.5f, h * 0.5f)) }
                "KH" -> {
                    drawRect(Color(0xFF032EA1), Offset.Zero, Size(w, h))
                    drawRect(Color(0xFFE00025), Offset(0f, h * 0.25f), Size(w, h * 0.50f))
                    drawRect(Color.White, Offset(w * 0.34f, h * 0.38f), Size(w * 0.32f, h * 0.26f))
                }
                "LA" -> {
                    drawRect(Color(0xFFCE1126), Offset.Zero, size)
                    drawRect(Color(0xFF002868), Offset(0f, h * 0.25f), Size(w, h * 0.50f))
                    drawCircle(Color.White, h * 0.18f, Offset(w * 0.5f, h * 0.5f))
                }
                "MM" -> { hTri(Color(0xFFFECB00), Color(0xFF34B233), Color(0xFFEA2839)); drawCircle(Color.White, h * 0.18f, Offset(w * 0.5f, h * 0.5f)) }
                "BN" -> { drawRect(Color(0xFFF7E017), Offset.Zero, size); drawLine(Color.White, Offset(0f, h * 0.2f), Offset(w, h * 0.7f), h * 0.20f); drawLine(Color(0xFF111111), Offset(0f, h * 0.4f), Offset(w, h * 0.9f), h * 0.20f) }
                "KP" -> { drawRect(Color(0xFF024FA2), Offset.Zero, size); drawRect(Color(0xFFED1C27), Offset(0f, h * 0.22f), Size(w, h * 0.56f)); drawCircle(Color.White, h * 0.18f, Offset(w * 0.34f, h * 0.5f)) }
                "MN" -> { vTri(Color(0xFFDA2032), Color(0xFF0066B3), Color(0xFFDA2032)); drawCircle(Color(0xFFFFD900), h * 0.16f, Offset(w * 0.17f, h * 0.5f)) }
                // South & Central Asia
                "IN" -> { hTri(Color(0xFFFF9933), Color.White, Color(0xFF138808)); drawCircle(Color(0xFF000080), h * 0.13f, Offset(w * 0.5f, h * 0.5f)) }
                "PK" -> { drawRect(Color(0xFF01411C), Offset.Zero, size); drawRect(Color.White, Offset.Zero, Size(w * 0.26f, h)); drawCircle(Color.White, h * 0.20f, Offset(w * 0.62f, h * 0.5f)); drawCircle(Color(0xFF01411C), h * 0.16f, Offset(w * 0.67f, h * 0.46f)) }
                "BD" -> { drawRect(Color(0xFF006A4E), Offset.Zero, size); drawCircle(Color(0xFFF42A41), h * 0.28f, Offset(w * 0.45f, h * 0.5f)) }
                "LK" -> { drawRect(Color(0xFFFFBE29), Offset.Zero, size); drawRect(Color(0xFF00534E), Offset(w * 0.05f, h * 0.10f), Size(w * 0.15f, h * 0.80f)); drawRect(Color(0xFFEB7400), Offset(w * 0.20f, h * 0.10f), Size(w * 0.15f, h * 0.80f)); drawRect(Color(0xFF8D153A), Offset(w * 0.40f, h * 0.10f), Size(w * 0.55f, h * 0.80f)) }
                "NP" -> { drawRect(Color(0xFF003893), Offset.Zero, size); drawRect(Color(0xFFDC143C), Offset(w * 0.08f, h * 0.08f), Size(w * 0.84f, h * 0.84f)); drawCircle(Color.White, h * 0.18f, Offset(w * 0.36f, h * 0.62f)) }
                "KZ" -> { drawRect(Color(0xFF00AFCA), Offset.Zero, size); drawCircle(Color(0xFFFEC50C), h * 0.20f, Offset(w * 0.5f, h * 0.46f)) }
                "UZ" -> { hTri(Color(0xFF0099B5), Color.White, Color(0xFF1EB53A)) }
                "KG" -> { drawRect(Color(0xFFE8112D), Offset.Zero, size); drawCircle(Color(0xFFFFEF00), h * 0.24f, Offset(w * 0.5f, h * 0.5f)) }
                "TJ" -> { hTri(Color(0xFFCC0000), Color.White, Color(0xFF006600)); drawCircle(Color(0xFFF8C300), h * 0.12f, Offset(w * 0.5f, h * 0.5f)) }
                "AF" -> vTri(Color(0xFF111111), Color(0xFFBF0000), Color(0xFF009900))
                // Americas
                "US" -> {
                    for (i in 0 until 7) drawRect(if (i % 2 == 0) Color(0xFFB22234) else Color.White, Offset(0f, i * h / 7f), Size(w, h / 7f + 0.5f))
                    drawRect(Color(0xFF3C3B6E), Offset.Zero, Size(w * 0.44f, h * 0.55f))
                }
                "CA" -> {
                    drawRect(Color(0xFFFF0000), Offset.Zero, Size(w * 0.26f, h))
                    drawRect(Color.White, Offset(w * 0.26f, 0f), Size(w * 0.48f, h))
                    drawRect(Color(0xFFFF0000), Offset(w * 0.74f, 0f), Size(w * 0.26f, h))
                    drawCircle(Color(0xFFFF0000), h * 0.18f, Offset(w * 0.5f, h * 0.5f))
                }
                "MX" -> { vTri(Color(0xFF006847), Color.White, Color(0xFFCE1126)); drawCircle(Color(0xFF8B5A2B), h * 0.14f, Offset(w * 0.5f, h * 0.5f)) }
                "BR" -> {
                    drawRect(Color(0xFF009C3B), Offset.Zero, size)
                    val dia = Path().apply { moveTo(w * 0.5f, h * 0.12f); lineTo(w * 0.88f, h * 0.5f); lineTo(w * 0.5f, h * 0.88f); lineTo(w * 0.12f, h * 0.5f); close() }
                    drawPath(dia, Color(0xFFFFDF00))
                    drawCircle(Color(0xFF002776), h * 0.20f, Offset(w * 0.5f, h * 0.5f))
                }
                "AR" -> { hTri(Color(0xFF74ACDF), Color.White, Color(0xFF74ACDF)); drawCircle(Color(0xFFF6B40E), h * 0.14f, Offset(w * 0.5f, h * 0.5f)) }
                "CO" -> { drawRect(Color(0xFFFCD116), Offset.Zero, Size(w, h * 0.5f)); drawRect(Color(0xFF003893), Offset(0f, h * 0.5f), Size(w, h * 0.25f)); drawRect(Color(0xFFCE1126), Offset(0f, h * 0.75f), Size(w, h * 0.25f)) }
                "VE" -> { hTri(Color(0xFFFCE300), Color(0xFF0033A0), Color(0xFFEF3340)); drawCircle(Color.White, h * 0.08f, Offset(w * 0.5f, h * 0.5f)) }
                "EC" -> { drawRect(Color(0xFFFFDD00), Offset.Zero, Size(w, h * 0.5f)); drawRect(Color(0xFF034EA2), Offset(0f, h * 0.5f), Size(w, h * 0.25f)); drawRect(Color(0xFFED1C24), Offset(0f, h * 0.75f), Size(w, h * 0.25f)) }
                "CL" -> { hBi(Color.White, Color(0xFFD52B1E)); drawRect(Color(0xFF0039A6), Offset.Zero, Size(w * 0.36f, h * 0.5f)); drawCircle(Color.White, h * 0.11f, Offset(w * 0.18f, h * 0.25f)) }
                "PE" -> vTri(Color(0xFFD91023), Color.White, Color(0xFFD91023))
                "BO" -> hTri(Color(0xFFD52B1E), Color(0xFFF9E300), Color(0xFF007934))
                "PY" -> { hTri(Color(0xFFD52B1E), Color.White, Color(0xFF0038A8)); drawCircle(Color(0xFFF9E300), h * 0.11f, Offset(w * 0.5f, h * 0.5f)) }
                "UY" -> { for (i in 0 until 5) drawRect(if (i % 2 == 0) Color.White else Color(0xFF0038A8), Offset(0f, i * h / 5f), Size(w, h / 5f + 0.5f)); drawRect(Color.White, Offset.Zero, Size(w * 0.38f, h * 0.52f)); drawCircle(Color(0xFFFCD116), h * 0.14f, Offset(w * 0.19f, h * 0.26f)) }
                "CU", "PR" -> {
                    val stripe = if (iso == "CU") Color(0xFF002A8F) else Color(0xFFED0000)
                    val triC = if (iso == "CU") Color(0xFFCF142B) else Color(0xFF0050F0)
                    for (i in 0 until 5) drawRect(if (i % 2 == 0) stripe else Color.White, Offset(0f, i * h / 5f), Size(w, h / 5f + 0.5f))
                    val tri = Path().apply { moveTo(0f, 0f); lineTo(w * 0.44f, h * 0.5f); lineTo(0f, h); close() }
                    drawPath(tri, triC)
                    drawCircle(Color.White, h * 0.11f, Offset(w * 0.15f, h * 0.5f))
                }
                "DO" -> {
                    drawRect(Color(0xFF002D62), Offset.Zero, Size(w * 0.5f, h * 0.5f))
                    drawRect(Color(0xFFCE1126), Offset(w * 0.5f, 0f), Size(w * 0.5f, h * 0.5f))
                    drawRect(Color(0xFFCE1126), Offset(0f, h * 0.5f), Size(w * 0.5f, h * 0.5f))
                    drawRect(Color(0xFF002D62), Offset(w * 0.5f, h * 0.5f), Size(w * 0.5f, h * 0.5f))
                    drawRect(Color.White, Offset(w * 0.43f, 0f), Size(w * 0.14f, h))
                    drawRect(Color.White, Offset(0f, h * 0.40f), Size(w, h * 0.20f))
                }
                "JM" -> {
                    drawRect(Color(0xFF009B3A), Offset.Zero, size)
                    drawLine(Color(0xFFFED100), Offset(0f, 0f), Offset(w, h), h * 0.22f)
                    drawLine(Color(0xFFFED100), Offset(w, 0f), Offset(0f, h), h * 0.22f)
                }
                "CR" -> {
                    drawRect(Color(0xFF002B7F), Offset.Zero, size)
                    drawRect(Color.White, Offset(0f, h * 0.18f), Size(w, h * 0.64f))
                    drawRect(Color(0xFFCE1126), Offset(0f, h * 0.34f), Size(w, h * 0.32f))
                }
                "PA" -> {
                    drawRect(Color.White, Offset.Zero, size)
                    drawRect(Color(0xFFD21034), Offset(w * 0.5f, 0f), Size(w * 0.5f, h * 0.5f))
                    drawRect(Color(0xFF005293), Offset(0f, h * 0.5f), Size(w * 0.5f, h * 0.5f))
                }
                "GT" -> vTri(Color(0xFF4997D0), Color.White, Color(0xFF4997D0))
                "HN", "SV", "NI" -> hTri(Color(0xFF0073CF), Color.White, Color(0xFF0073CF))
                // Europe
                "GB" -> {
                    drawRect(Color(0xFF012169), Offset.Zero, size)
                    drawLine(Color.White, Offset(0f, 0f), Offset(w, h), h * 0.20f)
                    drawLine(Color.White, Offset(w, 0f), Offset(0f, h), h * 0.20f)
                    drawRect(Color.White, Offset(w * 0.40f, 0f), Size(w * 0.20f, h))
                    drawRect(Color.White, Offset(0f, h * 0.36f), Size(w, h * 0.28f))
                    drawRect(Color(0xFFC8102E), Offset(w * 0.44f, 0f), Size(w * 0.12f, h))
                    drawRect(Color(0xFFC8102E), Offset(0f, h * 0.42f), Size(w, h * 0.16f))
                }
                "FR" -> vTri(Color(0xFF0055A4), Color.White, Color(0xFFEF4135))
                "IT" -> vTri(Color(0xFF009246), Color.White, Color(0xFFCE2B37))
                "IE" -> vTri(Color(0xFF169B62), Color.White, Color(0xFFFF883E))
                "BE" -> vTri(Color(0xFF111111), Color(0xFFFDDA24), Color(0xFFEF3340))
                "RO", "MD", "AD" -> vTri(Color(0xFF002B7F), Color(0xFFFCD116), Color(0xFFCE1126))
                "DE" -> hTri(Color(0xFF111111), Color(0xFFDD0000), Color(0xFFFFCE00))
                "ES" -> {
                    drawRect(Color(0xFFAA151B), Offset.Zero, Size(w, h * 0.25f))
                    drawRect(Color(0xFFF1BF00), Offset(0f, h * 0.25f), Size(w, h * 0.50f))
                    drawRect(Color(0xFFAA151B), Offset(0f, h * 0.75f), Size(w, h * 0.25f))
                }
                "PT" -> {
                    drawRect(Color(0xFF006600), Offset.Zero, Size(w * 0.40f, h))
                    drawRect(Color(0xFFFF0000), Offset(w * 0.40f, 0f), Size(w * 0.60f, h))
                    drawCircle(Color(0xFFFFCC00), h * 0.20f, Offset(w * 0.40f, h * 0.5f))
                }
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
                "NO" -> nordic(Color(0xFFBA0C2F), Color.White, Color(0xFF00205B))
                "IS" -> nordic(Color(0xFF02529C), Color.White, Color(0xFFDC1E35))
                "CH" -> {
                    drawRect(Color(0xFFFF0000), Offset.Zero, size)
                    drawRect(Color.White, Offset(w * 0.42f, h * 0.18f), Size(w * 0.16f, h * 0.64f))
                    drawRect(Color.White, Offset(w * 0.28f, h * 0.38f), Size(w * 0.44f, h * 0.24f))
                }
                "GR" -> {
                    for (i in 0 until 5) drawRect(if (i % 2 == 0) Color(0xFF0D5EAF) else Color.White, Offset(0f, i * h / 5f), Size(w, h / 5f + 0.5f))
                    drawRect(Color(0xFF0D5EAF), Offset.Zero, Size(w * 0.40f, h * 0.56f))
                    drawRect(Color.White, Offset(w * 0.16f, 0f), Size(w * 0.08f, h * 0.56f))
                    drawRect(Color.White, Offset(0f, h * 0.22f), Size(w * 0.40f, h * 0.12f))
                }
                "MT" -> { drawRect(Color.White, Offset.Zero, Size(w * 0.5f, h)); drawRect(Color(0xFFCF142B), Offset(w * 0.5f, 0f), Size(w * 0.5f, h)) }
                "VA" -> { drawRect(Color(0xFFFFE000), Offset.Zero, Size(w * 0.5f, h)); drawRect(Color.White, Offset(w * 0.5f, 0f), Size(w * 0.5f, h)) }
                "SM" -> hBi(Color.White, Color(0xFF5EB6E4))
                "LI" -> hBi(Color(0xFF002B7F), Color(0xFFCE1126))
                "CY" -> { drawRect(Color.White, Offset.Zero, size); drawCircle(Color(0xFFD57800), h * 0.22f, Offset(w * 0.5f, h * 0.48f)) }
                "AL" -> { drawRect(Color(0xFFE41E20), Offset.Zero, size); drawCircle(Color(0xFF111111), h * 0.22f, Offset(w * 0.5f, h * 0.5f)) }
                "ME" -> { drawRect(Color(0xFFC40308), Offset.Zero, size); drawCircle(Color(0xFFD4AF37), h * 0.20f, Offset(w * 0.5f, h * 0.5f)) }
                "MK" -> { drawRect(Color(0xFFD20000), Offset.Zero, size); drawCircle(Color(0xFFFFE600), h * 0.24f, Offset(w * 0.5f, h * 0.5f)) }
                "BA" -> { drawRect(Color(0xFF002395), Offset.Zero, size); val t = Path().apply { moveTo(w * 0.26f, 0f); lineTo(w * 0.80f, 0f); lineTo(w * 0.80f, h); close() }; drawPath(t, Color(0xFFFECB00)) }
                "BY" -> { drawRect(Color(0xFFCF101A), Offset.Zero, Size(w, h * 0.67f)); drawRect(Color(0xFF007C30), Offset(0f, h * 0.67f), Size(w, h * 0.33f)); drawRect(Color.White, Offset.Zero, Size(w * 0.14f, h)) }
                "GE" -> { drawRect(Color.White, Offset.Zero, size); drawRect(Color(0xFFFF0000), Offset(w * 0.43f, 0f), Size(w * 0.14f, h)); drawRect(Color(0xFFFF0000), Offset(0f, h * 0.38f), Size(w, h * 0.24f)) }
                "AM" -> hTri(Color(0xFFD90012), Color(0xFF0033A0), Color(0xFFF2A800))
                "AZ" -> { hTri(Color(0xFF00B5E2), Color(0xFFEF3340), Color(0xFF509E2F)); drawCircle(Color.White, h * 0.12f, Offset(w * 0.5f, h * 0.5f)) }
                // Oceania
                "AU" -> unionCanton(Color(0xFF00008B), Color.White)
                "NZ" -> unionCanton(Color(0xFF00247D), Color(0xFFCC142B))
                "FJ" -> unionCanton(Color(0xFF68BFE5), Color(0xFFFFD100))
                "PG" -> { drawRect(Color(0xFF111111), Offset.Zero, size); val t = Path().apply { moveTo(0f, 0f); lineTo(w, 0f); lineTo(w, h); close() }; drawPath(t, Color(0xFFCE1126)); drawCircle(Color(0xFFFCD116), h * 0.16f, Offset(w * 0.72f, h * 0.34f)) }
                // Middle East & Africa
                "TR" -> { drawRect(Color(0xFFE30A17), Offset.Zero, size); drawCircle(Color.White, h * 0.24f, Offset(w * 0.40f, h * 0.5f)); drawCircle(Color(0xFFE30A17), h * 0.19f, Offset(w * 0.46f, h * 0.5f)); drawCircle(Color.White, h * 0.09f, Offset(w * 0.62f, h * 0.5f)) }
                "IL" -> { drawRect(Color.White, Offset.Zero, size); drawRect(Color(0xFF0038B8), Offset(0f, h * 0.14f), Size(w, h * 0.14f)); drawRect(Color(0xFF0038B8), Offset(0f, h * 0.72f), Size(w, h * 0.14f)); drawCircle(Color(0xFF0038B8), h * 0.14f, Offset(w * 0.5f, h * 0.5f), style = Stroke(2f)) }
                "SA" -> { drawRect(Color(0xFF006C35), Offset.Zero, size); drawRect(Color.White, Offset(w * 0.22f, h * 0.44f), Size(w * 0.56f, h * 0.12f)) }
                "AE" -> { hTri(Color(0xFF00732F), Color.White, Color(0xFF111111)); drawRect(Color(0xFFFF0000), Offset.Zero, Size(w * 0.26f, h)) }
                "KW" -> chevron(Color(0xFF007A3D), Color.White, Color(0xFFCE1126), Color(0xFF111111))
                "JO", "PS" -> chevron(Color(0xFF111111), Color.White, Color(0xFF007A3D), Color(0xFFCE1126))
                "QA" -> { drawRect(Color(0xFF8D1B3D), Offset.Zero, size); drawRect(Color.White, Offset.Zero, Size(w * 0.30f, h)) }
                "BH" -> { drawRect(Color(0xFFCE1126), Offset.Zero, size); drawRect(Color.White, Offset.Zero, Size(w * 0.30f, h)) }
                "OM" -> { hTri(Color.White, Color(0xFFDB161B), Color(0xFF008000)); drawRect(Color(0xFFDB161B), Offset.Zero, Size(w * 0.28f, h)) }
                "LB" -> { hTri(Color(0xFFEE161F), Color.White, Color(0xFFEE161F)); drawCircle(Color(0xFF00A651), h * 0.16f, Offset(w * 0.5f, h * 0.5f)) }
                "EG", "IQ", "SY", "YE" -> { hTri(Color(0xFFCE1126), Color.White, Color(0xFF111111)); drawCircle(Color(0xFFC09300), h * 0.10f, Offset(w * 0.5f, h * 0.5f)) }
                "IR" -> { hTri(Color(0xFF239F40), Color.White, Color(0xFFDA0000)); drawCircle(Color(0xFFDA0000), h * 0.11f, Offset(w * 0.5f, h * 0.5f)) }
                "ZA" -> chevron(Color(0xFFE03C31), Color(0xFF007749), Color(0xFF001489), Color(0xFF111111), Color(0xFFFFB81C))
                "NG" -> vTri(Color(0xFF008751), Color.White, Color(0xFF008751))
                "CI" -> vTri(Color(0xFFF77F00), Color.White, Color(0xFF009E60))
                "SN", "CM", "ML", "GN" -> vTri(Color(0xFF00853F), Color(0xFFFDEF42), Color(0xFFE31B23))
                "GH", "ET" -> { hTri(Color(0xFFCE1126), Color(0xFFFCD116), Color(0xFF006B3F)); drawCircle(Color(0xFF111111), h * 0.12f, Offset(w * 0.5f, h * 0.5f)) }
                "KE" -> { hTri(Color(0xFF111111), Color(0xFFBB0000), Color(0xFF006600)); drawCircle(Color.White, h * 0.15f, Offset(w * 0.5f, h * 0.5f)) }
                "MA" -> { drawRect(Color(0xFFC1272D), Offset.Zero, size); drawCircle(Color(0xFF006233), h * 0.18f, Offset(w * 0.5f, h * 0.5f), style = Stroke(2.2f)) }
                "DZ" -> { drawRect(Color(0xFF006233), Offset.Zero, Size(w * 0.5f, h)); drawRect(Color.White, Offset(w * 0.5f, 0f), Size(w * 0.5f, h)); drawCircle(Color(0xFFD21034), h * 0.18f, Offset(w * 0.5f, h * 0.5f)) }
                "TN" -> { drawRect(Color(0xFFE70013), Offset.Zero, size); drawCircle(Color.White, h * 0.26f, Offset(w * 0.5f, h * 0.5f)); drawCircle(Color(0xFFE70013), h * 0.15f, Offset(w * 0.5f, h * 0.5f)) }
                "TZ" -> { drawRect(Color(0xFF1EB53A), Offset.Zero, size); val t = Path().apply { moveTo(0f, h); lineTo(w, 0f); lineTo(w, h); close() }; drawPath(t, Color(0xFF00A3DD)); drawLine(Color(0xFF111111), Offset(0f, h), Offset(w, 0f), h * 0.24f) }
                "UG" -> { hTri(Color(0xFF111111), Color(0xFFFCDC04), Color(0xFFD90000)); drawCircle(Color.White, h * 0.16f, Offset(w * 0.5f, h * 0.5f)) }
                "AO" -> { hBi(Color(0xFFCC092F), Color(0xFF111111)); drawCircle(Color(0xFFFFCB00), h * 0.15f, Offset(w * 0.5f, h * 0.5f)) }
                "BW" -> { drawRect(Color(0xFF75AADB), Offset.Zero, size); drawRect(Color.White, Offset(0f, h * 0.34f), Size(w, h * 0.32f)); drawRect(Color(0xFF111111), Offset(0f, h * 0.40f), Size(w, h * 0.20f)) }
                "MG" -> { drawRect(Color.White, Offset.Zero, Size(w * 0.34f, h)); drawRect(Color(0xFFFC3D32), Offset(w * 0.34f, 0f), Size(w * 0.66f, h * 0.5f)); drawRect(Color(0xFF007E3A), Offset(w * 0.34f, h * 0.5f), Size(w * 0.66f, h * 0.5f)) }
                "MU" -> { drawRect(Color(0xFFEA2839), Offset.Zero, Size(w, h * 0.25f)); drawRect(Color(0xFF1A206D), Offset(0f, h * 0.25f), Size(w, h * 0.25f)); drawRect(Color(0xFFFFD500), Offset(0f, h * 0.50f), Size(w, h * 0.25f)); drawRect(Color(0xFF00A551), Offset(0f, h * 0.75f), Size(w, h * 0.25f)) }
                else -> {
                    // Deterministic Neo-Brutalist geometric tricolor emblem for any remaining territory code
                    val hash = kotlin.math.abs(iso.hashCode())
                    val swatches = listOf(
                        Color(0xFF0055A4), Color(0xFFCE1126), Color(0xFF008751),
                        Color(0xFFFCD116), Color(0xFF7CD4FF), Color(0xFFFF9DE2), Color(0xFFCCFF00)
                    )
                    val c1 = swatches[hash % swatches.size]
                    val c2 = Color.White
                    val c3 = swatches[(hash / 3 + 2) % swatches.size]
                    if (hash % 2 == 0) hTri(c1, c2, c3) else vTri(c1, c2, c3)
                    drawCircle(Color(0xFF111111), h * 0.14f, Offset(w * 0.5f, h * 0.5f))
                }
            }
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
