package com.example.orng.ui.studio

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.DashPathEffect as AndroidDashPathEffect
import android.graphics.LinearGradient as AndroidLinearGradient
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.RadialGradient as AndroidRadialGradient
import android.graphics.Rect as AndroidRect
import android.graphics.RectF as AndroidRectF
import android.graphics.Shader as AndroidShader
import android.graphics.SweepGradient as AndroidSweepGradient
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.R
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Six unmistakable museum-grade Bounzeback '26 sharable poster formats.
 */
enum class BounzebackPosterStyle(
    val code: String,
    val title: String,
    val subtitle: String,
    val badgeLabel: String,
    val icon: ImageVector,
) {
    FESTIVAL_LINEUP(
        code = "festival_lineup",
        title = "Festival Lineup",
        subtitle = "BOUNZE! FEST '26 Tour Poster",
        badgeLabel = "STAGE",
        icon = Icons.Rounded.Star,
    ),
    VIP_ALL_ACCESS_PASS(
        code = "vip_pass",
        title = "VIP All-Access",
        subtitle = "Backstage Lanyard Credential",
        badgeLabel = "VIP",
        icon = Icons.Rounded.Headphones,
    ),
    VINYL_PRESSING_SHEET(
        code = "vinyl_pressing",
        title = "Vinyl Pressing",
        subtitle = "Master Lacquer #2026 Log",
        badgeLabel = "12\" LP",
        icon = Icons.Rounded.Album,
    ),
    SONIC_AURA_COVER(
        code = "sonic_aura",
        title = "Sonic Aura",
        subtitle = "Editorial Magazine Cover",
        badgeLabel = "ISSUE",
        icon = Icons.Rounded.AutoAwesome,
    ),
    SWISS_MUSIC_ALMANAC(
        code = "swiss_almanac",
        title = "Swiss Almanac",
        subtitle = "International Typographic Grid",
        badgeLabel = "GRID",
        icon = Icons.Rounded.GridView,
    ),
    POLAROID_MEMORY_STACK(
        code = "polaroid_stack",
        title = "Polaroid Stack",
        subtitle = "SX-70 Studio Desk Collage",
        badgeLabel = "SX-70",
        icon = Icons.Rounded.MusicNote,
    ),
}

/**
 * High-DPI export canvas aspect ratios.
 */
enum class BounzebackPosterAspect(
    val label: String,
    val dimensionsLabel: String,
    val widthPx: Int,
    val heightPx: Int,
) {
    STORY_9_16(
        label = "9:16 STORY",
        dimensionsLabel = "1080×1920",
        widthPx = 1080,
        heightPx = 1920,
    ),
    POST_4_5(
        label = "4:5 POST",
        dimensionsLabel = "1080×1350",
        widthPx = 1080,
        heightPx = 1350,
    );

    val ratio: Float get() = widthPx.toFloat() / heightPx.toFloat()
}

/**
 * Curated high-contrast studio poster colorways.
 */
enum class BounzebackColorway(
    val label: String,
    val shortCode: String,
    val backdrop: Color,
    val paper: Color,
    val paperAlt: Color,
    val ink: Color,
    val inkMuted: Color,
    val accent: Color,
    val accent2: Color,
    val accent3: Color,
    val onAccent: Color,
    val border: Color,
    val stamp: Color,
    val isDark: Boolean,
) {
    STUDIO_OBSIDIAN(
        label = "STUDIO OBSIDIAN",
        shortCode = "OBSIDIAN",
        backdrop = Color(0xFF07090F),
        paper = Color(0xFF10131D),
        paperAlt = Color(0xFF191F2E),
        ink = Color(0xFFF8FAFC),
        inkMuted = Color(0xFFA0AEC0),
        accent = Color(0xFFD9FF38),
        accent2 = Color(0xFF38BDF8),
        accent3 = Color(0xFFA78BFA),
        onAccent = Color(0xFF0A0C10),
        border = Color(0xFF2D3748),
        stamp = Color(0xFFFF5A5F),
        isDark = true,
    ),
    FESTIVAL_ACID(
        label = "FESTIVAL ACID",
        shortCode = "ACID",
        backdrop = Color(0xFF0E1109),
        paper = Color(0xFFF1F5DF),
        paperAlt = Color(0xFFE4ECBD),
        ink = Color(0xFF10120B),
        inkMuted = Color(0xFF475038),
        accent = Color(0xFFCCFF00),
        accent2 = Color(0xFFFF3E6C),
        accent3 = Color(0xFF1E90FF),
        onAccent = Color(0xFF0E1109),
        border = Color(0xFF10120B),
        stamp = Color(0xFFFF2E63),
        isDark = false,
    ),
    EDITORIAL_CREAM(
        label = "EDITORIAL CREAM",
        shortCode = "CREAM",
        backdrop = Color(0xFFECE5D8),
        paper = Color(0xFFF8F4EB),
        paperAlt = Color(0xFFEEE8DA),
        ink = Color(0xFF151412),
        inkMuted = Color(0xFF5B554D),
        accent = Color(0xFFE03A2D),
        accent2 = Color(0xFF1D4ED8),
        accent3 = Color(0xFFD97706),
        onAccent = Color(0xFFFFFBF7),
        border = Color(0xFF151412),
        stamp = Color(0xFFD92B2B),
        isDark = false,
    ),
    CYBER_ROSE(
        label = "CYBER ROSE",
        shortCode = "ROSE",
        backdrop = Color(0xFF0D0614),
        paper = Color(0xFF170B24),
        paperAlt = Color(0xFF241338),
        ink = Color(0xFFFDF2F8),
        inkMuted = Color(0xFFC4A5D9),
        accent = Color(0xFFFF4DA6),
        accent2 = Color(0xFF22D3EE),
        accent3 = Color(0xFFFDE047),
        onAccent = Color(0xFF16071F),
        border = Color(0xFF4D2A73),
        stamp = Color(0xFF22D3EE),
        isDark = true,
    ),
    COBALT_ARCHIVE(
        label = "COBALT ARCHIVE",
        shortCode = "COBALT",
        backdrop = Color(0xFF06163E),
        paper = Color(0xFF0B2466),
        paperAlt = Color(0xFF123285),
        ink = Color(0xFFF8FAFC),
        inkMuted = Color(0xFFA8C5F8),
        accent = Color(0xFFFFD60A),
        accent2 = Color(0xFF60D9FA),
        accent3 = Color(0xFFFF6B6B),
        onAccent = Color(0xFF071538),
        border = Color(0xFF3E6AE1),
        stamp = Color(0xFFFFD60A),
        isDark = true,
    ),
}

enum class BounzebackPrintFinish(
    val label: String,
    val grainAlpha: Float,
) {
    CLEAN("CLEAN", 0.0f),
    STUDIO("STUDIO", 0.35f),
    VINTAGE("VINTAGE", 0.72f),
}

data class BounzebackPosterConfig(
    val style: BounzebackPosterStyle = BounzebackPosterStyle.FESTIVAL_LINEUP,
    val aspect: BounzebackPosterAspect = BounzebackPosterAspect.STORY_9_16,
    val colorway: BounzebackColorway = BounzebackColorway.STUDIO_OBSIDIAN,
    val showListenerName: Boolean = true,
    val showHourlyGraph: Boolean = true,
    val showLosslessAndBpm: Boolean = true,
    val printFinish: BounzebackPrintFinish = BounzebackPrintFinish.STUDIO,
)

// =================================================================================================
// DATA FORMATTING, COLOR MATH & ASYNC COVER ART HELPERS
// =================================================================================================

internal fun formatBounzebackNumber(value: Long): String =
    NumberFormat.getNumberInstance(Locale.US).format(value.coerceAtLeast(0L))

internal fun formatBounzebackNumber(value: Int): String =
    NumberFormat.getNumberInstance(Locale.US).format(value.coerceAtLeast(0))

internal fun splitTrackTitleArtist(raw: String): Pair<String, String> {
    val separators = listOf(" — ", " - ", " – ", " • ")
    for (sep in separators) {
        val idx = raw.indexOf(sep)
        if (idx > 0 && idx + sep.length < raw.length) {
            return raw.substring(0, idx).trim() to raw.substring(idx + sep.length).trim()
        }
    }
    return raw.trim() to "BOUNZE! Archive"
}

internal fun resolveSafeTracks(
    summary: BounzeBounzeback26AnalyticsEngine.Bounzeback26Summary,
): List<Pair<String, Int>> {
    if (summary.topTracks.isNotEmpty()) return summary.topTracks.take(5)
    return listOf(
        "Midnight Frequency - ${summary.topArtistName}" to max(summary.topArtistPlays, 24),
        "Velvet Echoes - ${summary.topArtistName}" to 19,
        "Neon Horizon - Studio Ensemble" to 15,
        "Golden Cassette - Late Night Club" to 12,
        "Encore Signal - BOUNZE! Session" to 9,
    )
}

internal fun resolveSafeGenres(
    summary: BounzeBounzeback26AnalyticsEngine.Bounzeback26Summary,
): List<Pair<String, Int>> {
    if (summary.topGenres.isNotEmpty()) return summary.topGenres.take(5)
    return listOf(
        "Indie Pop" to 42,
        "Synthwave" to 28,
        "Alt R&B" to 18,
        "Electronic" to 12,
    )
}

internal fun normalizeHourly24(raw: List<Int>): List<Float> {
    val base = if (raw.size == 24) raw else List(24) { idx -> raw.getOrElse(idx) { 0 } }
    val peak = base.maxOrNull() ?: 0
    if (peak <= 0) {
        // Subtle aesthetic listening curve fallback when no hourly timestamps exist yet
        val fallback = listOf(
            2, 1, 1, 0, 0, 1, 2, 4, 6, 8, 7, 6,
            7, 8, 9, 10, 12, 14, 15, 17, 19, 20, 14, 8
        )
        return fallback.map { it / 20f }
    }
    return base.map { (it.toFloat() / peak.toFloat()).coerceIn(0.05f, 1f) }
}

internal fun computePeakHourIndex(raw: List<Int>): Int {
    val base = if (raw.size == 24) raw else List(24) { idx -> raw.getOrElse(idx) { 0 } }
    val maxVal = base.maxOrNull() ?: 0
    if (maxVal <= 0) return 21
    return base.indices.maxByOrNull { base[it] } ?: 21
}

internal fun buildPosterSerial(
    summary: BounzeBounzeback26AnalyticsEngine.Bounzeback26Summary,
    style: BounzebackPosterStyle,
): String {
    val seed = abs(
        (summary.listenerName.hashCode() * 31) xor
            (summary.topArtistName.hashCode() * 17) xor
            (summary.totalPlays * 131) xor
            style.ordinal
    )
    val a = (seed % 9000 + 1000)
    val b = ((seed / 7) % 900 + 100)
    val tag = style.badgeLabel.filter { it.isLetterOrDigit() }.take(4)
    return "BZ26-$tag-$a-$b"
}

private fun contrastInkFor(background: Color): Color =
    if (background.luminance() > 0.45f) Color(0xFF0E1015) else Color(0xFFF8FAFC)

private fun blendColor(a: Color, b: Color, ratio: Float): Color {
    val t = ratio.coerceIn(0f, 1f)
    return Color(
        red = a.red * (1f - t) + b.red * t,
        green = a.green * (1f - t) + b.green * t,
        blue = a.blue * (1f - t) + b.blue * t,
        alpha = a.alpha * (1f - t) + b.alpha * t,
    )
}

internal fun auraColorFromSummary(
    summary: BounzeBounzeback26AnalyticsEngine.Bounzeback26Summary,
): Color {
    val raw = summary.auraAccentHex
    return if (raw != 0L) Color(raw) else Color(0xFF38BDF8)
}

/**
 * Loads up to 4 cover art thumbnails into software-backed ARGB_8888 Bitmaps suitable for
 * both Jetpack Compose preview (ImageBitmap) and High-DPI Android Canvas PNG export.
 */
internal suspend fun loadCoverBitmapsForPoster(
    context: Context,
    urls: List<String>,
    maxCount: Int = 4,
): List<Bitmap> = withContext(Dispatchers.IO) {
    if (urls.isEmpty()) return@withContext emptyList()
    val loader = ImageLoader(context)
    val distinctUrls = urls.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(maxCount)
    val results = mutableListOf<Bitmap>()
    for (url in distinctUrls) {
        val loaded = runCatching {
            val request = ImageRequest.Builder(context)
                .data(url)
                .size(512)
                .allowHardware(false)
                .build()
            val result = loader.execute(request)
            if (result is SuccessResult) {
                val bmp = (result.drawable as? BitmapDrawable)?.bitmap
                bmp?.copy(Bitmap.Config.ARGB_8888, false)
            } else {
                null
            }
        }.getOrNull()
        if (loaded != null) results.add(loaded)
    }
    results
}

// =================================================================================================
// MAIN STUDIO COMPOSABLE — INTERACTIVE BOUNZEBACK '26 SHAREABLE POSTERS WORKBENCH
// =================================================================================================

@Composable
fun BounzeBounzebackSharePosterStudio(
    summary: BounzeBounzeback26AnalyticsEngine.Bounzeback26Summary,
    topArtistCoverUrls: List<String> = emptyList(),
    onShowToast: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val palette = tokens.palette
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var config by remember { mutableStateOf(BounzebackPosterConfig()) }
    var isSaving by remember { mutableStateOf(false) }
    var isSharing by remember { mutableStateOf(false) }
    var isFullscreenPreview by remember { mutableStateOf(false) }

    // Subtle physical card tilt controlled by finger drag on the poster stage
    var rawTiltX by remember { mutableFloatStateOf(0f) }
    var rawTiltY by remember { mutableFloatStateOf(0f) }
    val animatedTiltX by animateFloatAsState(
        targetValue = rawTiltX,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f),
        label = "posterTiltX",
    )
    val animatedTiltY by animateFloatAsState(
        targetValue = rawTiltY,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f),
        label = "posterTiltY",
    )

    // Load artist/album cover bitmaps once for both live preview & high-DPI export
    var coverBitmaps by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    val coverImageBitmaps = remember(coverBitmaps) {
        coverBitmaps.map { it.asImageBitmap() }
    }
    LaunchedEffect(topArtistCoverUrls) {
        coverBitmaps = loadCoverBitmapsForPoster(context, topArtistCoverUrls, maxCount = 4)
    }

    // Continuous smooth ambient motion phase for live poster details (vinyl spin, foil shimmer, aura pulse)
    val infinite = rememberInfiniteTransition(label = "posterLiveMotion")
    val vinylAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "vinylSpin",
    )
    val shimmerPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "holoShimmer",
    )
    val auraPulse by infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "auraBreath",
    )

    val studioBg = if (palette.isDark) Color(0xFF0A0C12) else Color(0xFFF3EFE6)
    val studioCard = if (palette.isDark) Color(0xFF141824) else Color(0xFFFFFDF9)
    val studioCardAlt = if (palette.isDark) Color(0xFF1C2233) else Color(0xFFEBE5D8)
    val studioInk = if (palette.isDark) Color(0xFFF8FAFC) else Color(0xFF121318)
    val studioMuted = if (palette.isDark) Color(0xFF94A3B8) else Color(0xFF565B69)
    val studioBorder = if (palette.isDark) Color(0xFF283147) else Color(0xFF16181F)
    val studioAccent = config.colorway.accent
    val studioOnAccent = contrastInkFor(studioAccent)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(studioBg),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // ── TOP STUDIO HEADER BAR ───────────────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(studioAccent)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "PRINT LAB '26",
                                color = studioOnAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = tokens.monoFont,
                                letterSpacing = 0.8.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = config.aspect.dimensionsLabel + " PNG",
                            color = studioMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = tokens.monoFont,
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "BOUNZEBACK SHARE STUDIO",
                        color = studioInk,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = tokens.displayFont,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Randomize style + colorway combo button
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(studioCard)
                            .border(1.5.dp, studioBorder, RoundedCornerShape(11.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                val styles = BounzebackPosterStyle.entries
                                val ways = BounzebackColorway.entries
                                val nextStyle = styles[(config.style.ordinal + 1) % styles.size]
                                val nextWay = ways[(config.colorway.ordinal + 2) % ways.size]
                                config = config.copy(style = nextStyle, colorway = nextWay)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Remix Poster Style",
                            tint = studioInk,
                            modifier = Modifier.size(19.dp),
                        )
                    }

                    // Close studio button
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(studioCard)
                            .border(1.5.dp, studioBorder, RoundedCornerShape(11.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onClose()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close Share Studio",
                            tint = studioInk,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // ── SCROLLABLE STUDIO WORKSPACE (PREVIEW STAGE + CUSTOMIZER) ────────────────────
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                // 1. LIVE INTERACTIVE POSTER STAGE
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    config.colorway.accent.copy(alpha = 0.14f),
                                    if (palette.isDark) Color(0xFF0E111B) else Color(0xFFE7E0D3),
                                ),
                            ),
                        )
                        .border(1.5.dp, studioBorder.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
                        .padding(vertical = 16.dp, horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        // Subtle top stage info strip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${config.style.ordinal + 1}/6 • ${config.style.title.uppercase(Locale.US)}",
                                color = studioInk,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = tokens.monoFont,
                            )
                            Text(
                                text = "DRAG TO TILT • TAP TO INSPECT",
                                color = studioMuted,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = tokens.monoFont,
                            )
                        }

                        // Physical poster preview frame
                        val previewHeight = if (config.aspect == BounzebackPosterAspect.STORY_9_16) 436.dp else 388.dp
                        Box(
                            modifier = Modifier
                                .height(previewHeight)
                                .aspectRatio(config.aspect.ratio)
                                .graphicsLayer {
                                    rotationX = animatedTiltX
                                    rotationY = animatedTiltY
                                    cameraDistance = 14f * density
                                }
                                .shadow(
                                    elevation = 20.dp,
                                    shape = RoundedCornerShape(16.dp),
                                    ambientColor = Color.Black.copy(alpha = 0.55f),
                                    spotColor = config.colorway.accent.copy(alpha = 0.35f),
                                )
                                .clip(RoundedCornerShape(16.dp))
                                .border(
                                    width = 1.5.dp,
                                    color = config.colorway.border.copy(alpha = 0.9f),
                                    shape = RoundedCornerShape(16.dp),
                                )
                                .pointerInput(config.style) {
                                    var totalDragX = 0f
                                    detectDragGestures(
                                        onDragStart = { totalDragX = 0f },
                                        onDragEnd = {
                                            if (abs(totalDragX) > 120f) {
                                                val styles = BounzebackPosterStyle.entries
                                                val delta = if (totalDragX < 0f) 1 else -1
                                                val next = (config.style.ordinal + delta + styles.size) % styles.size
                                                config = config.copy(style = styles[next])
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            rawTiltX = 0f
                                            rawTiltY = 0f
                                        },
                                        onDragCancel = {
                                            rawTiltX = 0f
                                            rawTiltY = 0f
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            totalDragX += dragAmount.x
                                            rawTiltY = (rawTiltY + dragAmount.x * 0.06f).coerceIn(-9f, 9f)
                                            rawTiltX = (rawTiltX - dragAmount.y * 0.06f).coerceIn(-7f, 7f)
                                        },
                                    )
                                }
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    isFullscreenPreview = true
                                },
                        ) {
                            AnimatedContent(
                                targetState = config.style,
                                transitionSpec = {
                                    fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                                },
                                label = "livePosterStyleTransition",
                            ) { activeStyle ->
                                LiveBounzebackPosterCanvas(
                                    summary = summary,
                                    config = config.copy(style = activeStyle),
                                    coverImages = coverImageBitmaps,
                                    vinylAngle = vinylAngle,
                                    shimmerPhase = shimmerPhase,
                                    auraPulse = auraPulse,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Quick prev/next dot indicators under preview
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BounzebackPosterStyle.entries.forEach { st ->
                                val selected = st == config.style
                                Box(
                                    modifier = Modifier
                                        .height(6.dp)
                                        .width(if (selected) 22.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) studioAccent else studioMuted.copy(alpha = 0.35f))
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            config = config.copy(style = st)
                                        },
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 2. INTERACTIVE 6-STYLE SWITCHER CAROUSEL
                StudioSectionHeader(
                    title = "POSTER FORMATS",
                    subtitle = "6 Bespoke Editorial Templates",
                    ink = studioInk,
                    muted = studioMuted,
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(BounzebackPosterStyle.entries) { _, styleItem ->
                        PosterStyleCarouselCard(
                            style = styleItem,
                            colorway = config.colorway,
                            selected = config.style == styleItem,
                            cardBg = studioCard,
                            ink = studioInk,
                            muted = studioMuted,
                            border = studioBorder,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                config = config.copy(style = styleItem)
                            },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 3. ASPECT RATIO TOGGLE (9:16 STORY vs 4:5 POST)
                StudioSectionHeader(
                    title = "CANVAS RATIO",
                    subtitle = "Print-Sharp 1080px PNG Output",
                    ink = studioInk,
                    muted = studioMuted,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BounzebackPosterAspect.entries.forEach { aspectOption ->
                        val active = config.aspect == aspectOption
                        val bgColor = if (active) studioAccent else studioCard
                        val fgColor = if (active) studioOnAccent else studioInk
                        val subColor = if (active) studioOnAccent.copy(alpha = 0.78f) else studioMuted
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(bgColor)
                                .border(
                                    width = if (active) 2.dp else 1.2.dp,
                                    color = if (active) studioInk else studioBorder,
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    config = config.copy(aspect = aspectOption)
                                }
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            // Aspect miniature wireframe indicator
                            Box(
                                modifier = Modifier
                                    .width(if (aspectOption == BounzebackPosterAspect.STORY_9_16) 15.dp else 18.dp)
                                    .height(if (aspectOption == BounzebackPosterAspect.STORY_9_16) 25.dp else 22.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .border(1.8.dp, fgColor, RoundedCornerShape(3.dp)),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = aspectOption.label,
                                    color = fgColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = tokens.monoFont,
                                )
                                Text(
                                    text = aspectOption.dimensionsLabel,
                                    color = subColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = tokens.monoFont,
                                )
                            }
                            if (active) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = fgColor,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 4. COLORWAY THEME SELECTOR (5 CURATED PRINT COLORWAYS)
                StudioSectionHeader(
                    title = "COLORWAY PALETTE",
                    subtitle = config.colorway.label,
                    ink = studioInk,
                    muted = studioMuted,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BounzebackColorway.entries.forEach { way ->
                        val active = config.colorway == way
                        Column(
                            modifier = Modifier
                                .width(114.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) studioCardAlt else studioCard)
                                .border(
                                    width = if (active) 2.2.dp else 1.2.dp,
                                    color = if (active) way.accent else studioBorder,
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    config = config.copy(colorway = way)
                                }
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            // Tri-color print ink swatch bar
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(24.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .border(1.dp, way.border.copy(alpha = 0.6f), RoundedCornerShape(7.dp)),
                            ) {
                                Box(modifier = Modifier.weight(1.2f).fillMaxHeight().background(way.paper))
                                Box(modifier = Modifier.weight(1f).fillMaxHeight().background(way.accent))
                                Box(modifier = Modifier.weight(0.8f).fillMaxHeight().background(way.accent2))
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = way.shortCode,
                                    color = studioInk,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = tokens.monoFont,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (active) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(way.accent),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = contrastInkFor(way.accent),
                                            modifier = Modifier.size(11.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 5. MODULAR POSTER DATA TOGGLES + PAPER FINISH
                StudioSectionHeader(
                    title = "POSTER LAYERS & FINISH",
                    subtitle = "Customize Telemetry & Texture",
                    ink = studioInk,
                    muted = studioMuted,
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(studioCard)
                        .border(1.2.dp, studioBorder, RoundedCornerShape(18.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    StudioToggleRow(
                        icon = Icons.Rounded.Headphones,
                        title = "Show Listener Name",
                        subtitle = summary.listenerName,
                        checked = config.showListenerName,
                        accent = studioAccent,
                        onAccent = studioOnAccent,
                        ink = studioInk,
                        muted = studioMuted,
                        onCheckedChange = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            config = config.copy(showListenerName = it)
                        },
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(studioBorder.copy(alpha = 0.45f)),
                    )
                    StudioToggleRow(
                        icon = Icons.Rounded.Equalizer,
                        title = "Show 24h Activity Graph",
                        subtitle = "Peak activity: ${summary.peakHourLabel}",
                        checked = config.showHourlyGraph,
                        accent = studioAccent,
                        onAccent = studioOnAccent,
                        ink = studioInk,
                        muted = studioMuted,
                        onCheckedChange = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            config = config.copy(showHourlyGraph = it)
                        },
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(studioBorder.copy(alpha = 0.45f)),
                    )
                    StudioToggleRow(
                        icon = Icons.Rounded.Speed,
                        title = "Show Lossless & BPM Specs",
                        subtitle = "${summary.losslessPercent}% lossless • ${summary.averageBpm} BPM avg",
                        checked = config.showLosslessAndBpm,
                        accent = studioAccent,
                        onAccent = studioOnAccent,
                        ink = studioInk,
                        muted = studioMuted,
                        onCheckedChange = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            config = config.copy(showLosslessAndBpm = it)
                        },
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(studioBorder.copy(alpha = 0.45f)),
                    )
                    // Paper Grain / Print Texture Selector
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = studioAccent,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Print Paper Grain",
                                color = studioInk,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            BounzebackPrintFinish.entries.forEach { fin ->
                                val active = config.printFinish == fin
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (active) studioAccent else studioCardAlt)
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            config = config.copy(printFinish = fin)
                                        }
                                        .padding(horizontal = 9.dp, vertical = 5.dp),
                                ) {
                                    Text(
                                        text = fin.label,
                                        color = if (active) studioOnAccent else studioMuted,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        fontFamily = tokens.monoFont,
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))
            }

            // ── STICKY BOTTOM EXPORT ACTION DOCK ────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(studioCard)
                    .border(width = 1.dp, color = studioBorder.copy(alpha = 0.7f))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // SAVE HD PNG BUTTON
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(studioCardAlt)
                        .border(1.6.dp, studioBorder, RoundedCornerShape(14.dp))
                        .clickable(enabled = !isSaving && !isSharing) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            scope.launch {
                                isSaving = true
                                try {
                                    val result = withContext(Dispatchers.Default) {
                                        val bmp = renderBounzebackPosterBitmap(
                                            context = context,
                                            summary = summary,
                                            config = config,
                                            coverBitmaps = coverBitmaps,
                                        )
                                        try {
                                            saveBounzebackPosterToGallery(context, bmp, config)
                                        } finally {
                                            bmp.recycle()
                                        }
                                    }
                                    result.onSuccess { savedName ->
                                        onShowToast("Saved HD PNG to Pictures/BOUNZE/$savedName")
                                    }.onFailure { err ->
                                        onShowToast("Save failed: ${err.message ?: "storage unavailable"}")
                                    }
                                } finally {
                                    isSaving = false
                                }
                            }
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.2.dp,
                            color = studioInk,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = "Save HD PNG",
                            tint = studioInk,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isSaving) "RENDERING..." else "SAVE HD PNG",
                        color = studioInk,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = tokens.monoFont,
                    )
                }

                // SHARE POSTER BUTTON (PRIMARY CTA)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(studioAccent)
                        .border(1.8.dp, studioInk, RoundedCornerShape(14.dp))
                        .clickable(enabled = !isSaving && !isSharing) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            scope.launch {
                                isSharing = true
                                try {
                                    val result = withContext(Dispatchers.Default) {
                                        val bmp = renderBounzebackPosterBitmap(
                                            context = context,
                                            summary = summary,
                                            config = config,
                                            coverBitmaps = coverBitmaps,
                                        )
                                        try {
                                            shareBounzebackPoster(context, bmp, summary, config)
                                        } finally {
                                            bmp.recycle()
                                        }
                                    }
                                    result.onSuccess {
                                        onShowToast("Opening share sheet (${config.aspect.dimensionsLabel})")
                                    }.onFailure { err ->
                                        onShowToast("Share failed: ${err.message ?: "unable to launch sheet"}")
                                    }
                                } finally {
                                    isSharing = false
                                }
                            }
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    if (isSharing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.2.dp,
                            color = studioOnAccent,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Share Poster",
                            tint = studioOnAccent,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isSharing) "PREPARING..." else "SHARE POSTER",
                        color = studioOnAccent,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = tokens.monoFont,
                    )
                }
            }
        }

        // ── FULLSCREEN LIGHTBOX INSPECTION OVERLAY ──────────────────────────────────────────
        AnimatedVisibility(
            visible = isFullscreenPreview,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(160)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.92f))
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .clickable { isFullscreenPreview = false }
                    .padding(18.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${config.style.title.uppercase(Locale.US)} • ${config.aspect.dimensionsLabel}",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = tokens.monoFont,
                        )
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f))
                                .clickable { isFullscreenPreview = false },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close Inspection",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(config.aspect.ratio, matchHeightConstraintsFirst = true)
                            .clip(RoundedCornerShape(18.dp))
                            .border(1.5.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(18.dp)),
                    ) {
                        LiveBounzebackPosterCanvas(
                            summary = summary,
                            config = config,
                            coverImages = coverImageBitmaps,
                            vinylAngle = vinylAngle,
                            shimmerPhase = shimmerPhase,
                            auraPulse = auraPulse,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "TAP ANYWHERE TO RETURN TO STUDIO",
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = tokens.monoFont,
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioSectionHeader(
    title: String,
    subtitle: String,
    ink: Color,
    muted: Color,
) {
    val tokens = LocalOrngTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(
            text = title,
            color = ink,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Black,
            fontFamily = tokens.monoFont,
            letterSpacing = 0.9.sp,
        )
        Text(
            text = subtitle,
            color = muted,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
        )
    }
}

@Composable
private fun StudioToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    onAccent: Color,
    ink: Color,
    muted: Color,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) accent else muted,
                modifier = Modifier.size(18.dp),
            )
            Column {
                Text(
                    text = title,
                    color = ink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = subtitle,
                    color = muted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = onAccent,
                checkedTrackColor = accent,
                uncheckedThumbColor = muted,
                uncheckedTrackColor = muted.copy(alpha = 0.22f),
            ),
        )
    }
}

/**
 * Tactile mini-preview card for each of the 6 poster templates in the horizontal switcher carousel.
 * Renders a bespoke schematic silhouette of each template using Compose Canvas.
 */
@Composable
private fun PosterStyleCarouselCard(
    style: BounzebackPosterStyle,
    colorway: BounzebackColorway,
    selected: Boolean,
    cardBg: Color,
    ink: Color,
    muted: Color,
    border: Color,
    onClick: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    Column(
        modifier = Modifier
            .width(124.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) colorway.paperAlt else cardBg)
            .border(
                width = if (selected) 2.2.dp else 1.2.dp,
                color = if (selected) colorway.accent else border,
                shape = RoundedCornerShape(16.dp),
            )
            .clickable(onClick = onClick)
            .padding(9.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        // Miniature iconic vector thumbnail of the template silhouette
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colorway.paper)
                .border(1.dp, colorway.border.copy(alpha = 0.6f), RoundedCornerShape(10.dp)),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                when (style) {
                    BounzebackPosterStyle.FESTIVAL_LINEUP -> {
                        drawRect(colorway.accent, Offset(6f, 6f), Size(w - 12f, 12f))
                        drawLine(colorway.ink, Offset(12f, 26f), Offset(w - 12f, 26f), strokeWidth = 5f, cap = StrokeCap.Round)
                        drawLine(colorway.inkMuted, Offset(18f, 36f), Offset(w - 18f, 36f), strokeWidth = 3f, cap = StrokeCap.Round)
                        drawLine(colorway.inkMuted, Offset(22f, 44f), Offset(w - 22f, 44f), strokeWidth = 2.5f, cap = StrokeCap.Round)
                        drawLine(
                            colorway.accent2,
                            Offset(6f, h - 14f),
                            Offset(w - 6f, h - 14f),
                            strokeWidth = 1.5f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f)),
                        )
                        drawRect(colorway.accent2, Offset(10f, h - 10f), Size(w - 20f, 5f))
                    }
                    BounzebackPosterStyle.VIP_ALL_ACCESS_PASS -> {
                        // Lanyard strap + metal grommet + holo diagonal band
                        drawRect(colorway.accent2, Offset(w * 0.42f, 0f), Size(w * 0.16f, 12f))
                        drawRoundRect(
                            colorway.paperAlt,
                            Offset(w * 0.16f, 10f),
                            Size(w * 0.68f, h - 14f),
                            CornerRadius(8f, 8f),
                        )
                        drawRoundRect(
                            colorway.ink,
                            Offset(w * 0.39f, 14f),
                            Size(w * 0.22f, 5f),
                            CornerRadius(3f, 3f),
                        )
                        drawLine(
                            brush = Brush.linearGradient(listOf(colorway.accent, colorway.accent2, colorway.accent3)),
                            start = Offset(w * 0.16f, h * 0.72f),
                            end = Offset(w * 0.84f, h * 0.34f),
                            strokeWidth = 9f,
                        )
                        drawRect(colorway.ink, Offset(w * 0.24f, h - 12f), Size(w * 0.52f, 4f))
                    }
                    BounzebackPosterStyle.VINYL_PRESSING_SHEET -> {
                        val cx = w * 0.36f
                        val cy = h * 0.52f
                        val r = h * 0.38f
                        drawCircle(Color(0xFF0A0A0E), r, Offset(cx, cy))
                        drawCircle(colorway.ink.copy(alpha = 0.28f), r * 0.72f, Offset(cx, cy), style = Stroke(1.2f))
                        drawCircle(colorway.accent, r * 0.34f, Offset(cx, cy))
                        drawCircle(colorway.paper, r * 0.09f, Offset(cx, cy))
                        // Cue sheet lines on right
                        for (i in 0 until 5) {
                            val y = 14f + i * 10f
                            drawLine(colorway.ink.copy(alpha = 0.75f), Offset(w * 0.64f, y), Offset(w - 8f, y), 2.5f)
                        }
                    }
                    BounzebackPosterStyle.SONIC_AURA_COVER -> {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(colorway.accent, colorway.accent2.copy(alpha = 0.45f), Color.Transparent),
                                center = Offset(w * 0.5f, h * 0.52f),
                                radius = h * 0.48f,
                            ),
                            radius = h * 0.48f,
                            center = Offset(w * 0.5f, h * 0.52f),
                        )
                        drawCircle(colorway.ink.copy(alpha = 0.75f), h * 0.26f, Offset(w * 0.5f, h * 0.52f), style = Stroke(1.5f))
                        drawLine(colorway.ink, Offset(14f, 10f), Offset(w - 14f, 10f), 4f)
                    }
                    BounzebackPosterStyle.SWISS_MUSIC_ALMANAC -> {
                        drawRect(colorway.accent, Offset(6f, 6f), Size(w * 0.38f, h * 0.36f))
                        drawLine(colorway.ink, Offset(w * 0.48f, 10f), Offset(w - 8f, 10f), 3.5f)
                        drawLine(colorway.inkMuted, Offset(w * 0.48f, 18f), Offset(w - 14f, 18f), 2.5f)
                        val barHeights = listOf(0.4f, 0.7f, 0.5f, 0.95f, 0.6f, 0.8f, 0.35f)
                        barHeights.forEachIndexed { i, bh ->
                            val bx = 8f + i * ((w - 16f) / barHeights.size)
                            val bhPx = (h * 0.42f) * bh
                            drawRect(
                                color = if (i == 3) colorway.accent else colorway.ink.copy(alpha = 0.7f),
                                topLeft = Offset(bx, h - 6f - bhPx),
                                size = Size(6f, bhPx),
                            )
                        }
                    }
                    BounzebackPosterStyle.POLAROID_MEMORY_STACK -> {
                        rotate(-8f, Offset(w * 0.35f, h * 0.52f)) {
                            drawRect(Color.White, Offset(w * 0.12f, 10f), Size(w * 0.42f, h - 18f))
                            drawRect(colorway.accent2, Offset(w * 0.16f, 14f), Size(w * 0.34f, h - 32f))
                        }
                        rotate(7f, Offset(w * 0.65f, h * 0.54f)) {
                            drawRect(Color.White, Offset(w * 0.44f, 12f), Size(w * 0.42f, h - 18f))
                            drawRect(colorway.accent, Offset(w * 0.48f, 16f), Size(w * 0.34f, h - 32f))
                        }
                    }
                }
            }

            // Tiny corner badge
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(colorway.accent)
                    .padding(horizontal = 4.dp, vertical = 1.dp),
            ) {
                Text(
                    text = style.badgeLabel,
                    color = contrastInkFor(colorway.accent),
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = tokens.monoFont,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = style.title,
                color = if (selected) colorway.ink else ink,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
            Text(
                text = style.subtitle,
                color = if (selected) colorway.inkMuted else muted,
                fontSize = 9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
        }
    }
}

// =================================================================================================
// LIVE INTERACTIVE COMPOSE POSTER RENDERERS (6 BESPOKE MUSEUM-GRADE TEMPLATES)
// =================================================================================================

@Composable
private fun LiveBounzebackPosterCanvas(
    summary: BounzeBounzeback26AnalyticsEngine.Bounzeback26Summary,
    config: BounzebackPosterConfig,
    coverImages: List<ImageBitmap>,
    vinylAngle: Float,
    shimmerPhase: Float,
    auraPulse: Float,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.clipToBounds()) {
        when (config.style) {
            BounzebackPosterStyle.FESTIVAL_LINEUP -> LiveFestivalLineupPoster(
                summary = summary,
                config = config,
                coverImages = coverImages,
                modifier = Modifier.fillMaxSize(),
            )
            BounzebackPosterStyle.VIP_ALL_ACCESS_PASS -> LiveVipAllAccessPassPoster(
                summary = summary,
                config = config,
                coverImages = coverImages,
                shimmerPhase = shimmerPhase,
                modifier = Modifier.fillMaxSize(),
            )
            BounzebackPosterStyle.VINYL_PRESSING_SHEET -> LiveVinylPressingSheetPoster(
                summary = summary,
                config = config,
                coverImages = coverImages,
                vinylAngle = vinylAngle,
                modifier = Modifier.fillMaxSize(),
            )
            BounzebackPosterStyle.SONIC_AURA_COVER -> LiveSonicAuraCoverPoster(
                summary = summary,
                config = config,
                coverImages = coverImages,
                auraPulse = auraPulse,
                modifier = Modifier.fillMaxSize(),
            )
            BounzebackPosterStyle.SWISS_MUSIC_ALMANAC -> LiveSwissMusicAlmanacPoster(
                summary = summary,
                config = config,
                coverImages = coverImages,
                modifier = Modifier.fillMaxSize(),
            )
            BounzebackPosterStyle.POLAROID_MEMORY_STACK -> LivePolaroidMemoryStackPoster(
                summary = summary,
                config = config,
                coverImages = coverImages,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Tactile print grain / halftone finish overlay
        if (config.printFinish.grainAlpha > 0f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawComposePaperGrain(
                    alpha = config.printFinish.grainAlpha,
                    tint = if (config.colorway.isDark) Color.White else Color.Black,
                )
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 1. FESTIVAL LINEUP — "BOUNZE! FEST '26" ICONIC TOUR POSTER
// -------------------------------------------------------------------------------------------------

@Composable
private fun LiveFestivalLineupPoster(
    summary: BounzeBounzeback26AnalyticsEngine.Bounzeback26Summary,
    config: BounzebackPosterConfig,
    coverImages: List<ImageBitmap>,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val cw = config.colorway
    val compact = config.aspect == BounzebackPosterAspect.POST_4_5
    val tracks = remember(summary) { resolveSafeTracks(summary) }
    val genres = remember(summary) { resolveSafeGenres(summary) }
    val hourly = remember(summary) { normalizeHourly24(summary.hourlyActivity24) }
    val peakHourIdx = remember(summary) { computePeakHourIndex(summary.hourlyActivity24) }
    val serial = remember(summary, config.style) { buildPosterSerial(summary, config.style) }

    Box(
        modifier = modifier.background(cw.paper),
    ) {
        val pad = if (compact) 10.dp else 12.dp

        // Distressed poster outer double-frame, corner rivets, sunburst rays & halftone background
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@Canvas

            // Subtle warm radial spotlight behind headliner
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        cw.accent.copy(alpha = if (cw.isDark) 0.14f else 0.18f),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.5f, h * 0.28f),
                    radius = w * 0.78f,
                ),
            )

            // Sunburst rays radiating softly from header center
            val rayOrigin = Offset(w * 0.5f, h * 0.14f)
            val rayCount = 16
            for (i in 0 until rayCount) {
                val angle = (i.toFloat() / rayCount) * 2f * PI.toFloat()
                val ex = rayOrigin.x + cos(angle) * w * 1.1f
                val ey = rayOrigin.y + sin(angle) * w * 1.1f
                drawLine(
                    color = cw.ink.copy(alpha = 0.045f),
                    start = rayOrigin,
                    end = Offset(ex, ey),
                    strokeWidth = 2.2f,
                )
            }

            // Distressed outer double poster rule
            val m1 = 10f
            val m2 = 17f
            drawRect(
                color = cw.border,
                topLeft = Offset(m1, m1),
                size = Size(w - m1 * 2f, h - m1 * 2f),
                style = Stroke(width = 3f),
            )
            drawRect(
                color = cw.accent.copy(alpha = 0.75f),
                topLeft = Offset(m2, m2),
                size = Size(w - m2 * 2f, h - m2 * 2f),
                style = Stroke(
                    width = 1.4f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 5f, 3f, 5f)),
                ),
            )

            // 4 brass poster corner rivets
            val rivetPts = listOf(
                Offset(m2 + 8f, m2 + 8f),
                Offset(w - m2 - 8f, m2 + 8f),
                Offset(m2 + 8f, h - m2 - 8f),
                Offset(w - m2 - 8f, h - m2 - 8f),
            )
            rivetPts.forEach { pt ->
                drawCircle(cw.accent, 3.8f, pt)
                drawCircle(cw.border, 3.8f, pt, style = Stroke(1.1f))
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top edition marquee ribbon
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(cw.ink)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "EDITION XXVI • ANNUAL SOUND FEST",
                    color = cw.paper,
                    fontSize = if (compact) 6.5.sp else 7.2.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = tokens.monoFont,
                    letterSpacing = 0.6.sp,
                )
                Text(
                    text = "2026",
                    color = cw.accent,
                    fontSize = if (compact) 7.sp else 7.8.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = tokens.monoFont,
                )
            }

            Spacer(modifier = Modifier.height(if (compact) 5.dp else 7.dp))

            // Festival Crest + Starburst Stamps flanking title
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                ComposeStarburstSeal(
                    topText = if (config.showLosslessAndBpm) "${summary.losslessPercent}%" else "LIVE",
                    bottomText = if (config.showLosslessAndBpm) "LOSSLESS" else "2026",
                    fillColor = cw.accent,
                    inkColor = cw.onAccent,
                    modifier = Modifier.size(if (compact) 34.dp else 40.dp),
                )

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "BOUNZE! FEST '26",
                        color = cw.ink,
                        fontSize = if (compact) 17.sp else 20.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = tokens.displayFont,
                        letterSpacing = (-0.5).sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "OFFICIAL LISTENING LINEUP • ${formatBounzebackNumber(summary.totalPlays)} SETS",
                        color = cw.inkMuted,
                        fontSize = if (compact) 6.5.sp else 7.2.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = tokens.monoFont,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }

                ComposeStarburstSeal(
                    topText = if (config.showLosslessAndBpm) "${summary.averageBpm}" else "${summary.uniqueArtists}",
                    bottomText = if (config.showLosslessAndBpm) "AVG BPM" else "ACTS",
                    fillColor = cw.accent2,
                    inkColor = contrastInkFor(cw.accent2),
                    modifier = Modifier.size(if (compact) 34.dp else 40.dp),
                )
            }

            Spacer(modifier = Modifier.height(if (compact) 5.dp else 8.dp))

            // MAIN STAGE HEADLINER BILLING BLOCK
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(cw.accent)
                    .border(1.5.dp, cw.border, RoundedCornerShape(8.dp))
                    .padding(horizontal = 9.dp, vertical = if (compact) 6.dp else 9.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ComposeCoverArtMedallion(
                        bitmap = coverImages.firstOrNull(),
                        label = summary.topArtistName,
                        accent = cw.accent2,
                        bg = cw.paper,
                        border = cw.onAccent,
                        isCircular = true,
                        modifier = Modifier.size(if (compact) 36.dp else 44.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "★ MAIN STAGE HEADLINER • ${summary.topArtistSharePercent}% SHARE",
                            color = cw.onAccent.copy(alpha = 0.8f),
                            fontSize = if (compact) 6.3.sp else 7.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = tokens.monoFont,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = summary.topArtistName.uppercase(Locale.US),
                            color = cw.onAccent,
                            fontSize = if (compact) 14.5.sp else 17.5.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = tokens.displayFont,
                            lineHeight = if (compact) 16.sp else 19.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${formatBounzebackNumber(summary.topArtistPlays)} PLAYS • ${summary.archetypeTitle}",
                            color = cw.onAccent.copy(alpha = 0.82f),
                            fontSize = if (compact) 6.5.sp else 7.3.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = tokens.monoFont,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (compact) 5.dp else 8.dp))

            // STAGE B — TOP ANTHEMS LINEUP
            Text(
                text = "— STAGE B • TOP ANTHEMS —",
                color = cw.accent2,
                fontSize = if (compact) 7.sp else 7.8.sp,
                fontWeight = FontWeight.Black,
                fontFamily = tokens.monoFont,
                letterSpacing = 1.sp,
            )
            Spacer(modifier = Modifier.height(3.dp))

            val displayTracks = if (compact) tracks.take(4) else tracks.take(5)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (compact) 2.5.dp else 4.dp),
            ) {
                displayTracks.forEachIndexed { idx, (rawTrack, plays) ->
                    val (tTitle, tArtist) = splitTrackTitleArtist(rawTrack)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(cw.paperAlt.copy(alpha = 0.72f))
                            .padding(horizontal = 6.dp, vertical = if (compact) 2.5.dp else 3.5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "0${idx + 1}",
                            color = cw.accent,
                            fontSize = if (compact) 7.sp else 8.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = tokens.monoFont,
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "${tTitle.uppercase(Locale.US)} • $tArtist",
                            color = cw.ink,
                            fontSize = if (compact) 7.4.sp else 8.4.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                            softWrap = false,
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${plays}×",
                            color = cw.inkMuted,
                            fontSize = if (compact) 6.8.sp else 7.6.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = tokens.monoFont,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (compact) 5.dp else 7.dp))

            // LATE NIGHT TENT — GENRE BILLING PILLS
            Text(
                text = "LATE NIGHT TENT • GENRE STAGES",
                color = cw.inkMuted,
                fontSize = if (compact) 6.3.sp else 7.sp,
                fontWeight = FontWeight.Black,
                fontFamily = tokens.monoFont,
                letterSpacing = 0.7.sp,
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            ) {
                genres.take(4).forEachIndexed { idx, (genreName, _) ->
                    val pillBg = if (idx == 0) cw.accent2 else cw.paperAlt
                    val pillInk = if (idx == 0) contrastInkFor(cw.accent2) else cw.ink
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(pillBg)
                            .border(0.8.dp, cw.border.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 5.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = genreName.uppercase(Locale.US).take(11),
                            color = pillInk,
                            fontSize = if (compact) 6.2.sp else 6.8.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = tokens.monoFont,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // OPTIONAL 24H SOUNDCHECK ENERGY STRIP
            if (config.showHourlyGraph) {
                Spacer(modifier = Modifier.height(if (compact) 4.dp else 7.dp))
                ComposeMiniHourlyStrip(
                    hourly = hourly,
                    peakIdx = peakHourIdx,
                    barColor = cw.ink.copy(alpha = 0.65f),
                    peakColor = cw.accent,
                    labelColor = cw.inkMuted,
                    height = if (compact) 18.dp else 26.dp,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            // PERFORATED TICKET TEAR-OFF LINE
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp),
            ) {
                val y = size.height / 2f
                drawLine(
                    color = cw.border,
                    start = Offset(8f, y),
                    end = Offset(size.width - 8f, y),
                    strokeWidth = 1.6f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f)),
                )
                drawCircle(cw.backdrop, 5f, Offset(0f, y))
                drawCircle(cw.backdrop, 5f, Offset(size.width, y))
            }

            // COLLECTIBLE TICKET STUB FOOTER
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(cw.paperAlt)
                    .border(1.dp, cw.border, RoundedCornerShape(6.dp))
                    .padding(horizontal = 7.dp, vertical = if (compact) 4.dp else 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ATTENDANCE: ${formatBounzebackNumber(summary.totalMinutes)} MIN",
                        color = cw.ink,
                        fontSize = if (compact) 7.sp else 7.8.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = tokens.monoFont,
                    )
                    Text(
                        text = "HEADLINE SET TIME: ${summary.peakHourLabel}",
                        color = cw.accent2,
                        fontSize = if (compact) 6.4.sp else 7.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = tokens.monoFont,
                    )
                    if (config.showListenerName) {
                        Text(
                            text = "PASS HOLDER: ${summary.listenerName.uppercase(Locale.US)}",
                            color = cw.inkMuted,
                            fontSize = if (compact) 6.sp else 6.6.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = tokens.monoFont,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                ComposeVectorBarcode(
                    seed = serial,
                    barColor = cw.ink,
                    modifier = Modifier
                        .width(if (compact) 54.dp else 64.dp)
                        .height(if (compact) 22.dp else 28.dp),
                )
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 2. VIP ALL-ACCESS PASS — BACKSTAGE LANYARD CREDENTIAL WITH HOLOGRAPHIC FOIL
// -------------------------------------------------------------------------------------------------

@Composable
private fun LiveVipAllAccessPassPoster(
    summary: BounzeBounzeback26AnalyticsEngine.Bounzeback26Summary,
    config: BounzebackPosterConfig,
    coverImages: List<ImageBitmap>,
    shimmerPhase: Float,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val cw = config.colorway
    val compact = config.aspect == BounzebackPosterAspect.POST_4_5
    val hourly = remember(summary) { normalizeHourly24(summary.hourlyActivity24) }
    val peakIdx = remember(summary) { computePeakHourIndex(summary.hourlyActivity24) }
    val serial = remember(summary, config.style) { buildPosterSerial(summary, config.style) }

    Box(
        modifier = modifier.background(
            Brush.verticalGradient(
                listOf(cw.backdrop, blendColor(cw.backdrop, cw.paper, 0.35f)),
            ),
        ),
    ) {
        // Woven nylon lanyard strap + metallic swivel clasp behind the laminated pass card
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val strapW = w * 0.14f
            val leftX = (w - strapW) * 0.5f

            // Subtle ambient studio grid on backdrop
            val step = w / 12f
            var gx = step
            while (gx < w) {
                drawLine(cw.ink.copy(alpha = 0.04f), Offset(gx, 0f), Offset(gx, h), 1f)
                gx += step
            }
            var gy = step
            while (gy < h) {
                drawLine(cw.ink.copy(alpha = 0.04f), Offset(0f, gy), Offset(w, gy), 1f)
                gy += step
            }

            // Woven lanyard ribbon extending from top edge to clasp
            val lanyardH = h * (if (compact) 0.105f else 0.115f)
            drawRect(
                brush = Brush.horizontalGradient(
                    listOf(cw.accent2.copy(alpha = 0.85f), cw.accent, cw.accent2.copy(alpha = 0.85f)),
                ),
                topLeft = Offset(leftX, 0f),
                size = Size(strapW, lanyardH),
            )
            // Diagonal weave stitch marks on nylon strap
            for (y in 4 until lanyardH.toInt() step 7) {
                drawLine(
                    color = cw.onAccent.copy(alpha = 0.25f),
                    start = Offset(leftX, y.toFloat()),
                    end = Offset(leftX + strapW, y.toFloat() + 4f),
                    strokeWidth = 1.2f,
                )
            }
            // Brushed aluminum swivel clip joining lanyard to pass slot
            val clipW = strapW * 0.72f
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFE2E8F0), Color(0xFF64748B), Color(0xFFCBD5E1))),
                topLeft = Offset((w - clipW) * 0.5f, lanyardH - 8f),
                size = Size(clipW, 20f),
                cornerRadius = CornerRadius(4f, 4f),
            )
        }

        // Physical laminated PVC VIP Pass Card
        val topCardMargin = if (compact) 28.dp else 38.dp
        val sideCardMargin = if (compact) 16.dp else 14.dp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = sideCardMargin,
                    end = sideCardMargin,
                    top = topCardMargin,
                    bottom = if (compact) 12.dp else 16.dp,
                )
                .shadow(16.dp, RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
                .background(cw.paper)
                .border(2.dp, cw.border, RoundedCornerShape(16.dp)),
        ) {
            // Metallic punch-hole grommet, shimmering holographic diagonal foil stripe & guilloché waves
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Diagonal iridescent holographic security foil stripe
                val foilShift = (shimmerPhase - 0.5f) * w * 0.14f
                val foilPath = Path().apply {
                    moveTo(-w * 0.1f + foilShift, h * 0.42f)
                    lineTo(w * 1.1f + foilShift, h * 0.18f)
                    lineTo(w * 1.1f + foilShift, h * 0.30f)
                    lineTo(-w * 0.1f + foilShift, h * 0.54f)
                    close()
                }
                drawPath(
                    path = foilPath,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            cw.accent.copy(alpha = 0.28f),
                            cw.accent2.copy(alpha = 0.36f),
                            cw.accent3.copy(alpha = 0.34f),
                            Color.White.copy(alpha = 0.32f),
                            cw.accent.copy(alpha = 0.25f),
                        ),
                        start = Offset(0f, h * 0.45f),
                        end = Offset(w, h * 0.20f),
                    ),
                )

                // Micro guilloché security waves across lower pass
                for (waveIdx in 0 until 4) {
                    val wavePath = Path()
                    val baseY = h * (0.64f + waveIdx * 0.022f)
                    var x = 0f
                    while (x <= w) {
                        val y = baseY + sin(x * 0.055f + waveIdx * 0.9f) * 5f
                        if (x == 0f) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
                        x += 6f
                    }
                    drawPath(
                        path = wavePath,
                        color = cw.accent2.copy(alpha = 0.14f),
                        style = Stroke(width = 1f),
                    )
                }

                // Brushed-metal oval lanyard grommet at top center of pass
                val slotW = w * 0.24f
                val slotH = 12f
                val slotLeft = (w - slotW) * 0.5f
                val slotTop = 10f
                drawRoundRect(
                    brush = Brush.linearGradient(listOf(Color(0xFFF1F5F9), Color(0xFF475569), Color(0xFFE2E8F0))),
                    topLeft = Offset(slotLeft - 3.5f, slotTop - 3.5f),
                    size = Size(slotW + 7f, slotH + 7f),
                    cornerRadius = CornerRadius(10f, 10f),
                )
                drawRoundRect(
                    color = cw.backdrop,
                    topLeft = Offset(slotLeft, slotTop),
                    size = Size(slotW, slotH),
                    cornerRadius = CornerRadius(7f, 7f),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 11.dp, end = 11.dp, top = 22.dp, bottom = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // VIP Header Plaque
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(cw.accent)
                        .padding(horizontal = 9.dp, vertical = if (compact) 5.dp else 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "ALL ACCESS",
                            color = cw.onAccent,
                            fontSize = if (compact) 15.sp else 18.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = tokens.displayFont,
                            letterSpacing = 0.5.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "BOUNZEBACK '26 • BACKSTAGE",
                            color = cw.onAccent.copy(alpha = 0.78f),
                            fontSize = if (compact) 6.3.sp else 7.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = tokens.monoFont,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(cw.onAccent)
                            .padding(horizontal = 7.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "VIP '26",
                            color = cw.accent,
                            fontSize = if (compact) 9.sp else 10.5.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = tokens.monoFont,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(if (compact) 7.dp else 10.dp))

                // Holder Photo Medallion + Name + Archetype Badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    ComposeCoverArtMedallion(
                        bitmap = coverImages.firstOrNull(),
                        label = summary.listenerName,
                        accent = cw.accent2,
                        bg = cw.paperAlt,
                        border = cw.accent,
                        isCircular = false,
                        modifier = Modifier.size(if (compact) 50.dp else 60.dp),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = "CREDENTIAL HOLDER",
                            color = cw.inkMuted,
                            fontSize = 6.5.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = tokens.monoFont,
                        )
                        Text(
                            text = if (config.showListenerName) {
                                summary.listenerName.uppercase(Locale.US)
                            } else {
                                "VIP LISTENER #2026"
                            },
                            color = cw.ink,
                            fontSize = if (compact) 12.5.sp else 14.5.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = tokens.displayFont,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(cw.accent2)
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = summary.archetypeTitle,
                                color = contrastInkFor(cw.accent2),
                                fontSize = if (compact) 6.5.sp else 7.2.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = tokens.monoFont,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(if (compact) 6.dp else 9.dp))

                // Top Artist Clearance Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(7.dp))
                        .background(cw.paperAlt)
                        .border(1.dp, cw.border.copy(alpha = 0.65f), RoundedCornerShape(7.dp))
                        .padding(horizontal = 8.dp, vertical = if (compact) 5.dp else 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "HEADLINER ESCORT • ${summary.topArtistSharePercent}% SHARE",
                            color = cw.inkMuted,
                            fontSize = 6.2.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = tokens.monoFont,
                        )
                        Text(
                            text = summary.topArtistName,
                            color = cw.ink,
                            fontSize = if (compact) 11.sp else 12.5.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                    }
                    Text(
                        text = "${formatBounzebackNumber(summary.topArtistPlays)} PLAYS",
                        color = cw.accent,
                        fontSize = if (compact) 7.5.sp else 8.2.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = tokens.monoFont,
                    )
                }

                Spacer(modifier = Modifier.height(if (compact) 6.dp else 9.dp))

                // 3-Column Credentials Matrix (Minutes, Lossless %, Avg BPM)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    VipCredentialCell(
                        label = "MINUTES",
                        value = formatBounzebackNumber(summary.totalMinutes),
                        accent = cw.accent,
                        bg = cw.paperAlt,
                        ink = cw.ink,
                        muted = cw.inkMuted,
                        border = cw.border,
                        compact = compact,
                        modifier = Modifier.weight(1f),
                    )
                    VipCredentialCell(
                        label = if (config.showLosslessAndBpm) "LOSSLESS" else "PLAYS",
                        value = if (config.showLosslessAndBpm) "${summary.losslessPercent}%" else formatBounzebackNumber(summary.totalPlays),
                        accent = cw.accent2,
                        bg = cw.paperAlt,
                        ink = cw.ink,
                        muted = cw.inkMuted,
                        border = cw.border,
                        compact = compact,
                        modifier = Modifier.weight(1f),
                    )
                    VipCredentialCell(
                        label = if (config.showLosslessAndBpm) "AVG BPM" else "ARTISTS",
                        value = if (config.showLosslessAndBpm) "${summary.averageBpm}" else "${summary.uniqueArtists}",
                        accent = cw.accent3,
                        bg = cw.paperAlt,
                        ink = cw.ink,
                        muted = cw.inkMuted,
                        border = cw.border,
                        compact = compact,
                        modifier = Modifier.weight(1f),
                    )
                }

                // 24-Hour Mini Activity Pulse Strip
                if (config.showHourlyGraph) {
                    Spacer(modifier = Modifier.height(if (compact) 6.dp else 9.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(7.dp))
                            .background(cw.paperAlt)
                            .border(1.dp, cw.border.copy(alpha = 0.5f), RoundedCornerShape(7.dp))
                            .padding(horizontal = 7.dp, vertical = if (compact) 4.dp else 6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "24H ACCESS PULSE",
                                color = cw.inkMuted,
                                fontSize = 6.2.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = tokens.monoFont,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "PEAK ${summary.peakHourLabel}",
                                color = cw.accent,
                                fontSize = 6.2.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = tokens.monoFont,
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        ComposeMiniHourlyStrip(
                            hourly = hourly,
                            peakIdx = peakIdx,
                            barColor = cw.accent2.copy(alpha = 0.78f),
                            peakColor = cw.accent,
                            labelColor = cw.inkMuted,
                            height = if (compact) 20.dp else 28.dp,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // Crisp Vector Barcode Security Footer
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0xFFFAF9F6))
                        .border(1.dp, Color(0xFF141418), RoundedCornerShape(7.dp))
                        .padding(horizontal = 8.dp, vertical = if (compact) 5.dp else 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ComposeVectorBarcode(
                        seed = serial,
                        barColor = Color(0xFF0E1015),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (compact) 22.dp else 30.dp),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = serial,
                            color = Color(0xFF121318),
                            fontSize = 6.5.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = tokens.monoFont,
                        )
                        Text(
                            text = "ZONE A • VERIFIED",
                            color = Color(0xFF475569),
                            fontSize = 6.2.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = tokens.monoFont,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VipCredentialCell(
    label: String,
    value: String,
    accent: Color,
    bg: Color,
    ink: Color,
    muted: Color,
    border: Color,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(bg)
            .border(1.dp, border.copy(alpha = 0.6f), RoundedCornerShape(7.dp))
            .padding(horizontal = 6.dp, vertical = if (compact) 5.dp else 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .width(16.dp)
                .height(2.dp)
                .clip(CircleShape)
                .background(accent),
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            color = ink,
            fontSize = if (compact) 11.sp else 12.5.sp,
            fontWeight = FontWeight.Black,
            fontFamily = tokens.monoFont,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = label,
            color = muted,
            fontSize = 6.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = tokens.monoFont,
        )
    }
}

// -------------------------------------------------------------------------------------------------
// 3. VINYL PRESSING SHEET — STUDIO MASTERING PLANT LOG ("MASTER LACQUER #2026")
// -------------------------------------------------------------------------------------------------

@Composable
private fun LiveVinylPressingSheetPoster(
    summary: BounzeBounzeback26AnalyticsEngine.Bounzeback26Summary,
    config: BounzebackPosterConfig,
    coverImages: List<ImageBitmap>,
    vinylAngle: Float,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val cw = config.colorway
    val compact = config.aspect == BounzebackPosterAspect.POST_4_5
    val tracks = remember(summary) { resolveSafeTracks(summary) }
    val hourly = remember(summary) { normalizeHourly24(summary.hourlyActivity24) }
    val peakIdx = remember(summary) { computePeakHourIndex(summary.hourlyActivity24) }

    Box(
        modifier = modifier.background(cw.paper),
    ) {
        // Binder holes on left margin + studio ledger framing lines
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Left archival binder margin rule
            val marginX = 20f
            drawLine(
                color = cw.stamp.copy(alpha = 0.4f),
                start = Offset(marginX, 0f),
                end = Offset(marginX, h),
                strokeWidth = 1.4f,
            )
            // 3 punched archival binder holes
            listOf(0.18f, 0.50f, 0.82f).forEach { frac ->
                drawCircle(cw.backdrop, 5.2f, Offset(10f, h * frac))
                drawCircle(cw.border.copy(alpha = 0.7f), 5.2f, Offset(10f, h * frac), style = Stroke(1f))
            }
            // Subtle technical horizontal ledger rules
            var ly = 36f
            while (ly < h) {
                drawLine(cw.ink.copy(alpha = 0.04f), Offset(marginX, ly), Offset(w, ly), 1f)
                ly += 24f
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 15.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
        ) {
            // Mastering Plant Header Block
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.2.dp, cw.border)
                    .background(cw.paperAlt)
                    .padding(horizontal = 7.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "BOUNZE! MASTERING PLANT • LOG",
                        color = cw.inkMuted,
                        fontSize = 6.2.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = tokens.monoFont,
                    )
                    Text(
                        text = "MASTER LACQUER #2026",
                        color = cw.ink,
                        fontSize = if (compact) 12.sp else 14.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = tokens.displayFont,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "33⅓ RPM • 12\"",
                        color = cw.accent,
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = tokens.monoFont,
                    )
                    Text(
                        text = "180G STEREO",
                        color = cw.inkMuted,
                        fontSize = 6.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = tokens.monoFont,
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (compact) 6.dp else 9.dp))

            // OVERSIZED SPINNING 12" VINYL DISC + LEAD ARTIST METADATA
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                // Live spinning vinyl disc drawn with concentric grooves & specular sheen
                Box(
                    modifier = Modifier.size(if (compact) 94.dp else 116.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val r = size.minDimension * 0.49f
                        val c = Offset(size.width * 0.5f, size.height * 0.5f)
                        // Outer vinyl disc shadow + deep pitch black body
                        drawCircle(Color.Black.copy(alpha = 0.4f), r, c + Offset(2.5f, 3.5f))
                        drawCircle(Color(0xFF0A0B0E), r, c)

                        // Micro concentric grooves
                        for (g in 1..22) {
                            val gr = r * (0.40f + (g / 22f) * 0.57f)
                            val grooveAlpha = if (g % 5 == 0) 0.22f else 0.08f
                            drawCircle(
                                color = Color.White.copy(alpha = grooveAlpha),
                                radius = gr,
                                center = c,
                                style = Stroke(width = if (g % 5 == 0) 1.2f else 0.7f),
                            )
                        }

                        // Dual conical vinyl sheen reflections
                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.16f),
                                    Color.Transparent,
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.14f),
                                    Color.Transparent,
                                ),
                                center = c,
                            ),
                            radius = r * 0.96f,
                            center = c,
                        )

                        // Rotating center label
                        rotate(vinylAngle, pivot = c) {
                            val labelR = r * 0.37f
                            drawCircle(cw.accent, labelR, c)
                            drawCircle(cw.onAccent.copy(alpha = 0.4f), labelR * 0.82f, c, style = Stroke(1.2f))
                            // Cover thumbnail clipped inside center label if available
                            val cover = coverImages.firstOrNull()
                            if (cover != null) {
                                val labelPath = Path().apply {
                                    addOval(
                                        androidx.compose.ui.geometry.Rect(
                                            c.x - labelR * 0.78f,
                                            c.y - labelR * 0.78f,
                                            c.x + labelR * 0.78f,
                                            c.y + labelR * 0.78f,
                                        ),
                                    )
                                }
                                clipPath(labelPath) {
                                    drawImage(
                                        image = cover,
                                        dstOffset = IntOffset((c.x - labelR * 0.78f).roundToInt(), (c.y - labelR * 0.78f).roundToInt()),
                                        dstSize = IntSize((labelR * 1.56f).roundToInt(), (labelR * 1.56f).roundToInt()),
                                    )
                                }
                            } else {
                                // Label arc marker lines
                                drawArc(
                                    color = cw.onAccent,
                                    startAngle = -35f,
                                    sweepAngle = 70f,
                                    useCenter = false,
                                    topLeft = Offset(c.x - labelR * 0.65f, c.y - labelR * 0.65f),
                                    size = Size(labelR * 1.3f, labelR * 1.3f),
                                    style = Stroke(2.2f, cap = StrokeCap.Round),
                                )
                            }
                            // Center spindle hole
                            drawCircle(cw.paper, r * 0.075f, c)
                            drawCircle(Color(0xFF141418), r * 0.075f, c, style = Stroke(1.2f))
                        }
                    }
                }

                // Pressing Catalog Metadata beside vinyl
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = "PRIMARY CUT ARTIST",
                        color = cw.inkMuted,
                        fontSize = 6.2.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = tokens.monoFont,
                    )
                    Text(
                        text = summary.topArtistName.uppercase(Locale.US),
                        color = cw.ink,
                        fontSize = if (compact) 12.sp else 14.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = tokens.displayFont,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(cw.accent)
                            .padding(horizontal = 5.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = "${formatBounzebackNumber(summary.totalMinutes)} MIN TOTAL CUT",
                            color = cw.onAccent,
                            fontSize = 6.8.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = tokens.monoFont,
                        )
                    }
                    Text(
                        text = "ARCHETYPE: ${summary.archetypeTitle}",
                        color = cw.inkMuted,
                        fontSize = 6.4.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = tokens.monoFont,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (compact) 6.dp else 9.dp))

            // SIDE A — TOP 5 TRACKS CUE SHEET
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.1.dp, cw.border)
                    .background(cw.paperAlt.copy(alpha = 0.7f))
                    .padding(horizontal = 7.dp, vertical = if (compact) 4.dp else 6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "SIDE A • TOP TRACKS CUE SHEET",
                        color = cw.ink,
                        fontSize = 6.8.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = tokens.monoFont,
                    )
                    Text(
                        text = "SPINS",
                        color = cw.inkMuted,
                        fontSize = 6.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = tokens.monoFont,
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                val cueTracks = if (compact) tracks.take(4) else tracks.take(5)
                cueTracks.forEachIndexed { idx, (raw, plays) ->
                    val (tTitle, tArtist) = splitTrackTitleArtist(raw)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = if (compact) 1.5.dp else 2.2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "A${idx + 1}",
                            color = cw.accent2,
                            fontSize = 7.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = tokens.monoFont,
                            modifier = Modifier.width(18.dp),
                        )
                        Text(
                            text = "$tTitle — $tArtist",
                            color = cw.ink,
                            fontSize = if (compact) 7.sp else 7.8.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                            softWrap = false,
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${plays}x",
                            color = cw.accent,
                            fontSize = 7.2.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = tokens.monoFont,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (compact) 5.dp else 8.dp))

            // SIDE B — SONIC DNA LEDGER + EMBOSSED PRESSING APPROVAL STAMP
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .border(1.1.dp, cw.border)
                        .background(cw.paperAlt.copy(alpha = 0.7f))
                        .padding(horizontal = 7.dp, vertical = 5.dp),
                    verticalArrangement = Arrangement.spacedBy(2.5.dp),
                ) {
                    Text(
                        text = "SIDE B • SONIC DNA",
                        color = cw.ink,
                        fontSize = 6.8.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = tokens.monoFont,
                    )
                    if (config.showLosslessAndBpm) {
                        VinylSpecRow("AVG TEMPO", "${summary.averageBpm} BPM", cw.inkMuted, cw.ink)
                        VinylSpecRow("LOSSLESS", "${summary.losslessPercent}% MASTER", cw.inkMuted, cw.accent)
                    } else {
                        VinylSpecRow("TOTAL PLAYS", formatBounzebackNumber(summary.totalPlays), cw.inkMuted, cw.ink)
                        VinylSpecRow("TOP SHARE", "${summary.topArtistSharePercent}%", cw.inkMuted, cw.accent)
                    }
                    VinylSpecRow("PEAK CUT", summary.peakHourLabel, cw.inkMuted, cw.accent2)
                    VinylSpecRow("ARTISTS", "${summary.uniqueArtists} CATALOGED", cw.inkMuted, cw.ink)
                }

                // Embossed circular QC pressing approval stamp
                Box(
                    modifier = Modifier
                        .size(if (compact) 58.dp else 68.dp)
                        .rotate(-11f),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val r = size.minDimension * 0.47f
                        val c = Offset(size.width * 0.5f, size.height * 0.5f)
                        drawCircle(cw.stamp.copy(alpha = 0.12f), r, c)
                        drawCircle(cw.stamp, r, c, style = Stroke(2.2f))
                        drawCircle(
                            cw.stamp,
                            r * 0.82f,
                            c,
                            style = Stroke(1.1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 3f))),
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "APPROVED",
                            color = cw.stamp,
                            fontSize = if (compact) 6.5.sp else 7.4.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = tokens.monoFont,
                        )
                        Text(
                            text = "PRESS #26",
                            color = cw.stamp,
                            fontSize = if (compact) 6.sp else 6.8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = tokens.monoFont,
                        )
                        Text(
                            text = "★ QC OK ★",
                            color = cw.stamp,
                            fontSize = 5.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = tokens.monoFont,
                        )
                    }
                }
            }

            if (config.showHourlyGraph) {
                Spacer(modifier = Modifier.height(if (compact) 5.dp else 7.dp))
                ComposeMiniHourlyStrip(
                    hourly = hourly,
                    peakIdx = peakIdx,
                    barColor = cw.ink.copy(alpha = 0.6f),
                    peakColor = cw.stamp,
                    labelColor = cw.inkMuted,
                    height = if (compact) 16.dp else 22.dp,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            // Engineer Sign-Off Footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = if (config.showListenerName) {
                        "ENGINEER: ${summary.listenerName.uppercase(Locale.US)}"
                    } else {
                        "MASTERING ENGINEER: BOUNZE! LAB"
                    },
                    color = cw.inkMuted,
                    fontSize = 6.4.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = tokens.monoFont,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                    softWrap = false,
                )
                Text(
                    text = "CAT. BZ-26-LP",
                    color = cw.ink,
                    fontSize = 6.6.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = tokens.monoFont,
                )
            }
        }
    }
}

@Composable
private fun VinylSpecRow(
    key: String,
    value: String,
    keyColor: Color,
    valueColor: Color,
) {
    val tokens = LocalOrngTokens.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = key,
            color = keyColor,
            fontSize = 6.2.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = tokens.monoFont,
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = 6.5.sp,
            fontWeight = FontWeight.Black,
            fontFamily = tokens.monoFont,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// -------------------------------------------------------------------------------------------------
// 4. SONIC AURA COVER — EDITORIAL MAGAZINE ISSUE WITH RADIAL MULTI-ORB AURA & 24H POLAR RING
// -------------------------------------------------------------------------------------------------

@Composable
private fun LiveSonicAuraCoverPoster(
    summary: BounzeBounzeback26AnalyticsEngine.Bounzeback26Summary,
    config: BounzebackPosterConfig,
    coverImages: List<ImageBitmap>,
    auraPulse: Float,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val cw = config.colorway
    val compact = config.aspect == BounzebackPosterAspect.POST_4_5
    val auraPrimary = remember(summary.auraAccentHex) { auraColorFromSummary(summary) }
    val auraSecondary = remember(auraPrimary, cw) { blendColor(auraPrimary, cw.accent2, 0.55f) }
    val auraTertiary = remember(auraPrimary, cw) { blendColor(auraPrimary, cw.accent3, 0.6f) }
    val hourly = remember(summary) { normalizeHourly24(summary.hourlyActivity24) }
    val peakIdx = remember(summary) { computePeakHourIndex(summary.hourlyActivity24) }
    val serial = remember(summary, config.style) { buildPosterSerial(summary, config.style) }

    Box(
        modifier = modifier.background(cw.paper),
    ) {
        // Multi-orb lush atmospheric ambient aura behind magazine cover
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@Canvas
            val cx = w * 0.5f
            val cy = h * (if (compact) 0.42f else 0.41f)

            // Primary breathing orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        auraPrimary.copy(alpha = if (cw.isDark) 0.52f else 0.44f),
                        auraSecondary.copy(alpha = 0.22f),
                        Color.Transparent,
                    ),
                    center = Offset(cx - w * 0.12f, cy - h * 0.04f),
                    radius = w * 0.62f * auraPulse,
                ),
                radius = w * 0.62f * auraPulse,
                center = Offset(cx - w * 0.12f, cy - h * 0.04f),
            )
            // Secondary counter-orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        auraSecondary.copy(alpha = if (cw.isDark) 0.46f else 0.36f),
                        auraTertiary.copy(alpha = 0.18f),
                        Color.Transparent,
                    ),
                    center = Offset(cx + w * 0.18f, cy + h * 0.05f),
                    radius = w * 0.50f * (2f - auraPulse),
                ),
                radius = w * 0.50f * (2f - auraPulse),
                center = Offset(cx + w * 0.18f, cy + h * 0.05f),
            )
            // Tertiary halo orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        auraTertiary.copy(alpha = 0.35f),
                        Color.Transparent,
                    ),
                    center = Offset(cx, cy - h * 0.12f),
                    radius = w * 0.38f,
                ),
                radius = w * 0.38f,
                center = Offset(cx, cy - h * 0.12f),
            )

            // Editorial fine magazine margin frame
            drawRect(
                color = cw.ink.copy(alpha = 0.22f),
                topLeft = Offset(11f, 11f),
                size = Size(w - 22f, h - 22f),
                style = Stroke(1f),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Magazine Issue Top Metadata Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "ISSUE NO. 26 • ANNUAL SONIC REPORT",
                    color = cw.inkMuted,
                    fontSize = 6.2.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = tokens.monoFont,
                )
                Text(
                    text = if (config.showLosslessAndBpm) "${summary.losslessPercent}% HI-RES" else "2026 ED.",
                    color = auraPrimary,
                    fontSize = 6.5.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = tokens.monoFont,
                )
            }

            // Iconic Tracked Magazine Masthead
            Text(
                text = "BOUNZE!",
                color = cw.ink,
                fontSize = if (compact) 28.sp else 34.sp,
                fontWeight = FontWeight.Black,
                fontFamily = tokens.displayFont,
                letterSpacing = 3.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.2.dp)
                    .background(cw.ink.copy(alpha = 0.65f)),
            )

            Spacer(modifier = Modifier.height(if (compact) 4.dp else 8.dp))

            // 24-HOUR POLAR SONIC AURA ENERGY RING + INNER COVER MEDALLION
            Box(
                modifier = Modifier.size(if (compact) 136.dp else 174.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    val baseR = size.minDimension * 0.28f
                    val maxExtraR = size.minDimension * 0.19f

                    // Subtle orbital guide circles
                    drawCircle(cw.ink.copy(alpha = 0.14f), baseR + maxExtraR * 0.35f, Offset(cx, cy), style = Stroke(0.9f))
                    drawCircle(cw.ink.copy(alpha = 0.12f), baseR + maxExtraR * 0.85f, Offset(cx, cy), style = Stroke(0.9f))

                    if (config.showHourlyGraph) {
                        // Closed smooth polar energy polygon
                        val auraPath = Path()
                        for (i in 0 until 24) {
                            val angle = (-PI / 2.0 + (i.toDouble() / 24.0) * 2.0 * PI).toFloat()
                            val r = baseR + hourly[i] * maxExtraR * (0.94f + (auraPulse - 0.88f) * 0.25f)
                            val px = cx + cos(angle) * r
                            val py = cy + sin(angle) * r
                            if (i == 0) auraPath.moveTo(px, py) else auraPath.lineTo(px, py)
                        }
                        auraPath.close()
                        drawPath(
                            path = auraPath,
                            brush = Brush.radialGradient(
                                colors = listOf(auraPrimary.copy(alpha = 0.42f), auraSecondary.copy(alpha = 0.16f)),
                                center = Offset(cx, cy),
                                radius = baseR + maxExtraR,
                            ),
                        )
                        drawPath(
                            path = auraPath,
                            color = auraPrimary,
                            style = Stroke(width = 2f, join = StrokeJoin.Round),
                        )

                        // 24 radial energy spokes
                        for (i in 0 until 24) {
                            val angle = (-PI / 2.0 + (i.toDouble() / 24.0) * 2.0 * PI).toFloat()
                            val innerX = cx + cos(angle) * (baseR * 0.92f)
                            val innerY = cy + sin(angle) * (baseR * 0.92f)
                            val outerR = baseR + hourly[i] * maxExtraR
                            val outerX = cx + cos(angle) * outerR
                            val outerY = cy + sin(angle) * outerR
                            val isPeak = i == peakIdx
                            drawLine(
                                color = if (isPeak) cw.accent else cw.ink.copy(alpha = 0.55f),
                                start = Offset(innerX, innerY),
                                end = Offset(outerX, outerY),
                                strokeWidth = if (isPeak) 3.2f else 1.5f,
                                cap = StrokeCap.Round,
                            )
                            if (isPeak) {
                                drawCircle(cw.accent, 4f, Offset(outerX, outerY))
                            }
                        }
                    } else {
                        // Concentric glowing frequency rings when 24h graph is toggled off
                        listOf(0.55f, 0.76f, 0.95f).forEachIndexed { idx, frac ->
                            drawCircle(
                                color = if (idx == 0) auraPrimary else auraSecondary.copy(alpha = 0.5f),
                                radius = (baseR + maxExtraR) * frac,
                                center = Offset(cx, cy),
                                style = Stroke(width = if (idx == 0) 2.2f else 1.2f),
                            )
                        }
                    }
                }

                // Inner glowing cover medallion
                ComposeCoverArtMedallion(
                    bitmap = coverImages.firstOrNull(),
                    label = summary.archetypeTitle,
                    accent = auraPrimary,
                    bg = cw.paperAlt,
                    border = auraPrimary,
                    isCircular = true,
                    modifier = Modifier.size(if (compact) 58.dp else 72.dp),
                )
            }

            Spacer(modifier = Modifier.height(if (compact) 4.dp else 8.dp))

            // Oversized Archetype Cover Headline + Narrative Description
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(auraPrimary)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Text(
                    text = "SONIC AURA • PEAK ${summary.peakHourLabel}",
                    color = contrastInkFor(auraPrimary),
                    fontSize = 6.3.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = tokens.monoFont,
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = summary.archetypeTitle,
                color = cw.ink,
                fontSize = if (compact) 15.5.sp else 19.sp,
                fontWeight = FontWeight.Black,
                fontFamily = tokens.displayFont,
                textAlign = TextAlign.Center,
                lineHeight = if (compact) 17.sp else 21.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(3.dp))

            Text(
                text = summary.archetypeDesc,
                color = cw.inkMuted,
                fontSize = if (compact) 7.4.sp else 8.4.sp,
                fontStyle = FontStyle.Italic,
                textAlign = TextAlign.Center,
                lineHeight = if (compact) 9.5.sp else 11.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 6.dp),
            )

            Spacer(modifier = Modifier.weight(1f))

            // Clean Hairline-Divided Editorial Stat Pillars
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(cw.ink.copy(alpha = 0.45f)),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = if (compact) 5.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                EditorialStatPillar(
                    value = formatBounzebackNumber(summary.totalMinutes),
                    label = "MINUTES",
                    ink = cw.ink,
                    muted = cw.inkMuted,
                    compact = compact,
                    modifier = Modifier.weight(1f),
                )
                Box(modifier = Modifier.width(1.dp).height(24.dp).background(cw.ink.copy(alpha = 0.25f)))
                EditorialStatPillar(
                    value = summary.topArtistName.take(12).uppercase(Locale.US),
                    label = "COVER STAR",
                    ink = auraPrimary,
                    muted = cw.inkMuted,
                    compact = compact,
                    modifier = Modifier.weight(1.25f),
                )
                Box(modifier = Modifier.width(1.dp).height(24.dp).background(cw.ink.copy(alpha = 0.25f)))
                EditorialStatPillar(
                    value = if (config.showLosslessAndBpm) "${summary.averageBpm} BPM" else "${summary.uniqueArtists}",
                    label = if (config.showLosslessAndBpm) "${summary.losslessPercent}% LOSSLESS" else "ARTISTS",
                    ink = cw.ink,
                    muted = cw.inkMuted,
                    compact = compact,
                    modifier = Modifier.weight(1f),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(cw.ink.copy(alpha = 0.45f)),
            )

            Spacer(modifier = Modifier.height(5.dp))

            // Magazine Footer with Listener Edition Line + Corner Mini-Barcode
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (config.showListenerName) {
                            "SUBSCRIBER EDITION: ${summary.listenerName.uppercase(Locale.US)}"
                        } else {
                            "COLLECTOR EDITION • BOUNZEBACK '26"
                        },
                        color = cw.ink,
                        fontSize = 6.3.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = tokens.monoFont,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                    Text(
                        text = "${formatBounzebackNumber(summary.totalPlays)} PLAYS • ${summary.uniqueArtists} ARTISTS",
                        color = cw.inkMuted,
                        fontSize = 6.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = tokens.monoFont,
                    )
                }
                ComposeVectorBarcode(
                    seed = serial,
                    barColor = cw.ink,
                    modifier = Modifier
                        .width(48.dp)
                        .height(18.dp),
                )
            }
        }
    }
}

@Composable
private fun EditorialStatPillar(
    value: String,
    label: String,
    ink: Color,
    muted: Color,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    Column(
        modifier = modifier.padding(horizontal = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            color = ink,
            fontSize = if (compact) 9.5.sp else 11.sp,
            fontWeight = FontWeight.Black,
            fontFamily = tokens.displayFont,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
        )
        Text(
            text = label,
            color = muted,
            fontSize = 5.8.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = tokens.monoFont,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// -------------------------------------------------------------------------------------------------
// 5. SWISS MUSIC ALMANAC — JOSEF MÜLLER-BROCKMANN INTERNATIONAL TYPOGRAPHIC INFOGRAPHIC GRID
// -------------------------------------------------------------------------------------------------

@Composable
private fun LiveSwissMusicAlmanacPoster(
    summary: BounzeBounzeback26AnalyticsEngine.Bounzeback26Summary,
    config: BounzebackPosterConfig,
    coverImages: List<ImageBitmap>,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val cw = config.colorway
    val compact = config.aspect == BounzebackPosterAspect.POST_4_5
    val tracks = remember(summary) { resolveSafeTracks(summary) }
    val genres = remember(summary) { resolveSafeGenres(summary) }
    val hourly = remember(summary) { normalizeHourly24(summary.hourlyActivity24) }
    val peakIdx = remember(summary) { computePeakHourIndex(summary.hourlyActivity24) }
    val serial = remember(summary, config.style) { buildPosterSerial(summary, config.style) }

    Box(
        modifier = modifier.background(cw.paper),
    ) {
        // Swiss print-shop registration crop marks, grid lines & color calibration dots
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val m = 12f
            val len = 10f
            val markColor = cw.ink.copy(alpha = 0.55f)

            // 4 corner crop registration marks
            drawLine(markColor, Offset(m, m), Offset(m + len, m), 1.3f)
            drawLine(markColor, Offset(m, m), Offset(m, m + len), 1.3f)
            drawLine(markColor, Offset(w - m, m), Offset(w - m - len, m), 1.3f)
            drawLine(markColor, Offset(w - m, m), Offset(w - m, m + len), 1.3f)
            drawLine(markColor, Offset(m, h - m), Offset(m + len, h - m), 1.3f)
            drawLine(markColor, Offset(m, h - m), Offset(m, h - m - len), 1.3f)
            drawLine(markColor, Offset(w - m, h - m), Offset(w - m - len, h - m), 1.3f)
            drawLine(markColor, Offset(w - m, h - m), Offset(w - m, h - m - len), 1.3f)

            // Subtle Swiss modular vertical column guides (4-column grid)
            for (col in 1..3) {
                val x = w * (col / 4f)
                drawLine(cw.ink.copy(alpha = 0.055f), Offset(x, m), Offset(x, h - m), 0.9f)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 11.dp),
        ) {
            // Top Swiss Catalog Header + Bold Geometric Accent Block
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1.3f)) {
                    Text(
                        text = "SWISS ALMANAC",
                        color = cw.ink,
                        fontSize = if (compact) 15.5.sp else 18.5.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = tokens.displayFont,
                        letterSpacing = (-0.6).sp,
                        lineHeight = if (compact) 16.sp else 19.sp,
                    )
                    Text(
                        text = "INDEX 2026 / ${summary.archetypeTitle}",
                        color = cw.inkMuted,
                        fontSize = 6.2.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = tokens.monoFont,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }

                // Red/Accent Swiss numeral block
                Box(
                    modifier = Modifier
                        .background(cw.accent)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "'26",
                        color = cw.onAccent,
                        fontSize = if (compact) 15.sp else 18.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = tokens.displayFont,
                    )
                }
            }

            Spacer(modifier = Modifier.height(5.dp))
            Box(modifier = Modifier.fillMaxWidth().height(1.8.dp).background(cw.ink))
            Spacer(modifier = Modifier.height(5.dp))

            // Swiss Modular Hero KPI Grid (3 exact typographic modules)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SwissKpiModule(
                    number = formatBounzebackNumber(summary.totalMinutes),
                    unit = "MINUTES",
                    accentBar = cw.accent,
                    ink = cw.ink,
                    muted = cw.inkMuted,
                    compact = compact,
                    modifier = Modifier.weight(1.15f),
                )
                SwissKpiModule(
                    number = formatBounzebackNumber(summary.totalPlays),
                    unit = "PLAYS",
                    accentBar = cw.accent2,
                    ink = cw.ink,
                    muted = cw.inkMuted,
                    compact = compact,
                    modifier = Modifier.weight(0.95f),
                )
                SwissKpiModule(
                    number = "${summary.uniqueArtists}",
                    unit = "ARTISTS",
                    accentBar = cw.accent3,
                    ink = cw.ink,
                    muted = cw.inkMuted,
                    compact = compact,
                    modifier = Modifier.weight(0.85f),
                )
            }

            Spacer(modifier = Modifier.height(5.dp))
            Box(modifier = Modifier.fillMaxWidth().height(0.9.dp).background(cw.border.copy(alpha = 0.65f)))
            Spacer(modifier = Modifier.height(5.dp))

            // 24-HOUR SWISS ARCHITECTURAL HISTOGRAM
            if (config.showHourlyGraph) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "FIG. 01 — 24H LISTENING FREQUENCY",
                        color = cw.ink,
                        fontSize = 6.4.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = tokens.monoFont,
                    )
                    Text(
                        text = "PEAK: ${summary.peakHourLabel}",
                        color = cw.accent,
                        fontSize = 6.4.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = tokens.monoFont,
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (compact) 34.dp else 48.dp),
                ) {
                    val w = size.width
                    val h = size.height
                    // 3 horizontal Swiss reference hairlines
                    listOf(0.25f, 0.55f, 0.85f).forEach { frac ->
                        drawLine(cw.ink.copy(alpha = 0.12f), Offset(0f, h * frac), Offset(w, h * frac), 0.8f)
                    }
                    val slotW = w / 24f
                    val barW = (slotW * 0.68f).coerceAtLeast(2f)
                    hourly.forEachIndexed { idx, norm ->
                        val bh = (norm * (h - 4f)).coerceAtLeast(2.5f)
                        val x = idx * slotW + (slotW - barW) * 0.5f
                        drawRect(
                            color = if (idx == peakIdx) cw.accent else cw.ink.copy(alpha = 0.82f),
                            topLeft = Offset(x, h - bh),
                            size = Size(barW, bh),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    listOf("00", "06", "12", "18", "23").forEach { tick ->
                        Text(
                            text = tick,
                            color = cw.inkMuted,
                            fontSize = 5.8.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = tokens.monoFont,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(5.dp))
                Box(modifier = Modifier.fillMaxWidth().height(0.9.dp).background(cw.border.copy(alpha = 0.65f)))
                Spacer(modifier = Modifier.height(5.dp))
            }

            // FIG. 02 — TOP 5 TRACKS RANKED SWISS TABLE
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "FIG. 02 — RANKED TRACKS",
                    color = cw.ink,
                    fontSize = 6.4.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = tokens.monoFont,
                )
                Text(
                    text = "#1 ARTIST: ${summary.topArtistName.take(14).uppercase(Locale.US)}",
                    color = cw.accent2,
                    fontSize = 6.2.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = tokens.monoFont,
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            val tableTracks = if (compact) tracks.take(4) else tracks.take(5)
            val maxTrackPlays = (tableTracks.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
            Column(verticalArrangement = Arrangement.spacedBy(if (compact) 2.5.dp else 3.5.dp)) {
                tableTracks.forEachIndexed { idx, (raw, plays) ->
                    val (tTitle, tArtist) = splitTrackTitleArtist(raw)
                    val ratio = (plays.toFloat() / maxTrackPlays.toFloat()).coerceIn(0.12f, 1f)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "0${idx + 1}",
                            color = if (idx == 0) cw.accent else cw.inkMuted,
                            fontSize = 6.8.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = tokens.monoFont,
                            modifier = Modifier.width(16.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tTitle,
                                color = cw.ink,
                                fontSize = if (compact) 7.sp else 7.8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                            Text(
                                text = tArtist,
                                color = cw.inkMuted,
                                fontSize = 5.8.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        // Inline Swiss micro-bar
                        Box(
                            modifier = Modifier
                                .width(34.dp)
                                .height(4.dp)
                                .background(cw.ink.copy(alpha = 0.12f)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(ratio)
                                    .background(if (idx == 0) cw.accent else cw.accent2),
                            )
                        }
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "$plays",
                            color = cw.ink,
                            fontSize = 6.8.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = tokens.monoFont,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(22.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(5.dp))
            Box(modifier = Modifier.fillMaxWidth().height(0.9.dp).background(cw.border.copy(alpha = 0.65f)))
            Spacer(modifier = Modifier.height(5.dp))

            // FIG. 03 — TOP GENRES HORIZONTAL BARS
            Text(
                text = "FIG. 03 — GENRE DISTRIBUTION",
                color = cw.ink,
                fontSize = 6.4.sp,
                fontWeight = FontWeight.Black,
                fontFamily = tokens.monoFont,
            )
            Spacer(modifier = Modifier.height(3.dp))
            val displayGenres = genres.take(if (compact) 3 else 4)
            val totalGenreCount = displayGenres.sumOf { it.second }.coerceAtLeast(1)
            Column(verticalArrangement = Arrangement.spacedBy(if (compact) 2.5.dp else 3.5.dp)) {
                displayGenres.forEachIndexed { idx, (genreName, cnt) ->
                    val pct = ((cnt * 100f) / totalGenreCount).roundToInt().coerceIn(5, 100)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = genreName.uppercase(Locale.US).take(12),
                            color = cw.ink,
                            fontSize = 6.3.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = tokens.monoFont,
                            maxLines = 1,
                            modifier = Modifier.width(64.dp),
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .background(cw.ink.copy(alpha = 0.1f)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth((pct / 100f).coerceIn(0.08f, 1f))
                                    .background(
                                        when (idx) {
                                            0 -> cw.accent
                                            1 -> cw.accent2
                                            else -> cw.ink.copy(alpha = 0.72f)
                                        },
                                    ),
                            )
                        }
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "$pct%",
                            color = cw.inkMuted,
                            fontSize = 6.2.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = tokens.monoFont,
                            modifier = Modifier.width(24.dp),
                            textAlign = TextAlign.End,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Swiss Colophon & Calibration Strip Footer
            Box(modifier = Modifier.fillMaxWidth().height(1.5.dp).background(cw.ink))
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = buildString {
                            if (config.showListenerName) append(summary.listenerName.uppercase(Locale.US))
                            else append("BOUNZE! ARCHIVE")
                            if (config.showLosslessAndBpm) {
                                append(" • ${summary.losslessPercent}% HI-RES • ${summary.averageBpm} BPM")
                            }
                        },
                        color = cw.ink,
                        fontSize = 6.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = tokens.monoFont,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                    Text(
                        text = serial,
                        color = cw.inkMuted,
                        fontSize = 5.8.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = tokens.monoFont,
                    )
                }
                // Swiss 4-dot print calibration targets
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    listOf(cw.accent, cw.accent2, cw.accent3, cw.ink).forEach { dot ->
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(dot))
                    }
                }
            }
        }
    }
}

@Composable
private fun SwissKpiModule(
    number: String,
    unit: String,
    accentBar: Color,
    ink: Color,
    muted: Color,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    Column(modifier = modifier) {
        Box(modifier = Modifier.width(20.dp).height(2.5.dp).background(accentBar))
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = number,
            color = ink,
            fontSize = if (compact) 13.5.sp else 16.sp,
            fontWeight = FontWeight.Black,
            fontFamily = tokens.displayFont,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
        )
        Text(
            text = unit,
            color = muted,
            fontSize = 6.sp,
            fontWeight = FontWeight.Black,
            fontFamily = tokens.monoFont,
        )
    }
}

// -------------------------------------------------------------------------------------------------
// 6. POLAROID MEMORY STACK — STUDIO DESK SX-70 COLLAGE WITH MASKING TAPE & ARCHIVE STAMP
// -------------------------------------------------------------------------------------------------

@Composable
private fun LivePolaroidMemoryStackPoster(
    summary: BounzeBounzeback26AnalyticsEngine.Bounzeback26Summary,
    config: BounzebackPosterConfig,
    coverImages: List<ImageBitmap>,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val cw = config.colorway
    val compact = config.aspect == BounzebackPosterAspect.POST_4_5
    val tracks = remember(summary) { resolveSafeTracks(summary) }
    val topTrack = remember(tracks) { splitTrackTitleArtist(tracks.first().first) }
    val topTrackPlays = tracks.first().second
    val hourly = remember(summary) { normalizeHourly24(summary.hourlyActivity24) }
    val peakIdx = remember(summary) { computePeakHourIndex(summary.hourlyActivity24) }
    val aura = remember(summary.auraAccentHex) { auraColorFromSummary(summary) }

    Box(
        modifier = modifier.background(cw.backdrop),
    ) {
        // Tactile drafting cutting-mat desk surface with subtle grid & ambient desk vignette
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@Canvas
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(blendColor(cw.backdrop, cw.paper, 0.45f), cw.backdrop),
                    center = Offset(w * 0.5f, h * 0.48f),
                    radius = max(w, h) * 0.72f,
                ),
            )
            val step = w / 10f
            var x = step
            while (x < w) {
                drawLine(cw.ink.copy(alpha = 0.06f), Offset(x, 0f), Offset(x, h), 0.9f)
                x += step
            }
            var y = step
            while (y < h) {
                drawLine(cw.ink.copy(alpha = 0.06f), Offset(0f, y), Offset(w, y), 0.9f)
                y += step
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Embossed Label-Maker Tape Strip Header
            Box(
                modifier = Modifier
                    .rotate(-1.2f)
                    .shadow(4.dp, RoundedCornerShape(3.dp))
                    .background(Color(0xFF14151A))
                    .border(1.dp, Color.White.copy(alpha = 0.2f))
                    .padding(horizontal = 10.dp, vertical = 3.5.dp),
            ) {
                Text(
                    text = if (config.showListenerName) {
                        "BOUNZEBACK '26 • ${summary.listenerName.uppercase(Locale.US).take(16)}"
                    } else {
                        "BOUNZEBACK '26 • STUDIO DESK ARCHIVE"
                    },
                    color = Color(0xFFF8FAFC),
                    fontSize = if (compact) 7.2.sp else 8.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = tokens.monoFont,
                    letterSpacing = 1.sp,
                )
            }

            Spacer(modifier = Modifier.height(if (compact) 6.dp else 10.dp))

            // 2×2 OVERLAPPING TILTED SX-70 POLAROID STACK
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                val cardW = if (compact) 118.dp else 124.dp
                val cardH = if (compact) 128.dp else 150.dp

                // Polaroid 1 (Top-Left): TOP ARTIST
                Sx70PolaroidFrame(
                    rotation = -5.5f,
                    tapeColor = cw.accent.copy(alpha = 0.78f),
                    title = "#1 ON REPEAT",
                    caption = summary.topArtistName,
                    subCaption = "${formatBounzebackNumber(summary.topArtistPlays)} plays • ${summary.topArtistSharePercent}%",
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = 2.dp, y = 2.dp)
                        .width(cardW)
                        .height(cardH),
                ) {
                    ComposeCoverArtMedallion(
                        bitmap = coverImages.getOrNull(0),
                        label = summary.topArtistName,
                        accent = cw.accent,
                        bg = Color(0xFF161925),
                        border = Color.Transparent,
                        isCircular = false,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // Polaroid 2 (Top-Right): TOP TRACK
                Sx70PolaroidFrame(
                    rotation = 5.0f,
                    tapeColor = cw.accent2.copy(alpha = 0.78f),
                    title = "ANTHEM OF '26",
                    caption = topTrack.first,
                    subCaption = "${topTrack.second} • ${topTrackPlays}×",
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-2).dp, y = if (compact) 10.dp else 16.dp)
                        .width(cardW)
                        .height(cardH),
                ) {
                    val secondCover = coverImages.getOrNull(1)
                    if (secondCover != null) {
                        Image(
                            bitmap = secondCover,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        // Stylized studio cassette graphic inside SX-70 photo
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(listOf(Color(0xFF1A1428), cw.accent2.copy(alpha = 0.65f))),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp),
                                )
                                Text(
                                    text = "#01 TRACK",
                                    color = Color.White,
                                    fontSize = 7.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = tokens.monoFont,
                                )
                            }
                        }
                    }
                }

                // Polaroid 3 (Bottom-Left): LISTENING MINUTES + 24H PULSE PRINT
                Sx70PolaroidFrame(
                    rotation = 3.8f,
                    tapeColor = cw.accent3.copy(alpha = 0.78f),
                    title = "TIME IN SOUND",
                    caption = "${formatBounzebackNumber(summary.totalMinutes)} MIN",
                    subCaption = "${formatBounzebackNumber(summary.totalPlays)} plays • ${summary.peakHourLabel}",
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = 4.dp, y = if (compact) (-4).dp else (-10).dp)
                        .width(cardW)
                        .height(cardH),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF10131C))
                            .padding(6.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = formatBounzebackNumber(summary.totalMinutes),
                            color = cw.accent,
                            fontSize = if (compact) 16.sp else 18.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = tokens.displayFont,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (config.showHourlyGraph) {
                            ComposeMiniHourlyStrip(
                                hourly = hourly,
                                peakIdx = peakIdx,
                                barColor = Color.White.copy(alpha = 0.65f),
                                peakColor = cw.accent,
                                labelColor = Color.White.copy(alpha = 0.55f),
                                height = if (compact) 24.dp else 32.dp,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            Text(
                                text = "${summary.uniqueArtists} ARTISTS\nEXPLORED",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 7.5.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = tokens.monoFont,
                            )
                        }
                    }
                }

                // Polaroid 4 (Bottom-Right): LISTENER ARCHETYPE AURA PRINT
                Sx70PolaroidFrame(
                    rotation = -4.2f,
                    tapeColor = cw.stamp.copy(alpha = 0.75f),
                    title = "SONIC IDENTITY",
                    caption = summary.archetypeTitle,
                    subCaption = if (config.showLosslessAndBpm) {
                        "${summary.averageBpm} BPM • ${summary.losslessPercent}% hi-res"
                    } else {
                        "${summary.uniqueArtists} artists • 2026"
                    },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = (-3).dp, y = 0.dp)
                        .width(cardW)
                        .height(cardH),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(aura, blendColor(aura, Color(0xFF0E101A), 0.75f)),
                                ),
                            )
                            .padding(6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = contrastInkFor(aura),
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = summary.archetypeTitle,
                                color = contrastInkFor(aura),
                                fontSize = 7.2.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = tokens.displayFont,
                                textAlign = TextAlign.Center,
                                lineHeight = 8.5.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Red/Accent Tilted "2026 ARCHIVE" Rubber Ink Stamp floating over center seam
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .rotate(-9f)
                        .border(2.dp, cw.stamp, RoundedCornerShape(4.dp))
                        .background(cw.backdrop.copy(alpha = 0.78f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = "2026 ARCHIVE ★",
                        color = cw.stamp,
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = tokens.monoFont,
                        letterSpacing = 0.9.sp,
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Bottom desk colophon line
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "SX-70 INSTANT PRINT COLLAGE",
                    color = cw.inkMuted,
                    fontSize = 6.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = tokens.monoFont,
                )
                Text(
                    text = "BOUNZE! STUDIO",
                    color = cw.accent,
                    fontSize = 6.5.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = tokens.monoFont,
                )
            }
        }
    }
}

@Composable
private fun Sx70PolaroidFrame(
    rotation: Float,
    tapeColor: Color,
    title: String,
    caption: String,
    subCaption: String,
    modifier: Modifier = Modifier,
    photoContent: @Composable () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    Box(
        modifier = modifier.rotate(rotation),
    ) {
        // Thick glossy white SX-70 frame with generous bottom caption chin
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 5.dp)
                .shadow(9.dp, RoundedCornerShape(3.dp))
                .background(Color(0xFFFAF8F3), RoundedCornerShape(3.dp))
                .border(0.8.dp, Color(0xFFD6D0C4), RoundedCornerShape(3.dp))
                .padding(start = 5.dp, end = 5.dp, top = 5.dp, bottom = 6.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color(0xFF14161E))
                    .border(0.6.dp, Color.Black.copy(alpha = 0.18f)),
            ) {
                photoContent()
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                color = Color(0xFF6B7280),
                fontSize = 5.5.sp,
                fontWeight = FontWeight.Black,
                fontFamily = tokens.monoFont,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = caption,
                color = Color(0xFF141418),
                fontSize = 7.8.sp,
                fontWeight = FontWeight.Black,
                fontStyle = FontStyle.Italic,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
            Text(
                text = subCaption,
                color = Color(0xFF4B5563),
                fontSize = 5.8.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
        }

        // Translucent masking tape strip pinning top edge
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .width(30.dp)
                .height(10.dp)
                .rotate(-3f)
                .background(tapeColor),
        )
    }
}

// =================================================================================================
// SHARED COMPOSE CANVAS VECTOR PRIMITIVES (LIVE PREVIEW)
// =================================================================================================

@Composable
private fun ComposeStarburstSeal(
    topText: String,
    bottomText: String,
    fillColor: Color,
    inkColor: Color,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val spikes = 14
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val outerR = size.minDimension * 0.49f
            val innerR = size.minDimension * 0.37f
            val path = Path()
            for (i in 0 until spikes * 2) {
                val r = if (i % 2 == 0) outerR else innerR
                val angle = (i.toFloat() / (spikes * 2)) * 2f * PI.toFloat() - PI.toFloat() / 2f
                val x = cx + cos(angle) * r
                val y = cy + sin(angle) * r
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, color = fillColor)
            drawPath(path, color = inkColor.copy(alpha = 0.3f), style = Stroke(1f))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = topText,
                color = inkColor,
                fontSize = 7.5.sp,
                fontWeight = FontWeight.Black,
                fontFamily = tokens.monoFont,
                lineHeight = 8.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = bottomText,
                color = inkColor,
                fontSize = 5.sp,
                fontWeight = FontWeight.Black,
                fontFamily = tokens.monoFont,
                lineHeight = 5.5.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ComposeCoverArtMedallion(
    bitmap: ImageBitmap?,
    label: String,
    accent: Color,
    bg: Color,
    border: Color,
    isCircular: Boolean,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val shape = if (isCircular) CircleShape else RoundedCornerShape(8.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(1.4.dp, border, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            // Bespoke geometric monogram + soundwave fallback art
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width * 0.5f, size.height * 0.5f)
                val r = size.minDimension * 0.45f
                drawRect(
                    brush = Brush.linearGradient(
                        listOf(blendColor(bg, accent, 0.35f), bg),
                    ),
                )
                drawCircle(accent.copy(alpha = 0.25f), r, c, style = Stroke(2f))
                drawCircle(accent.copy(alpha = 0.5f), r * 0.68f, c, style = Stroke(1.4f))
            }
            val initials = label.trim()
                .split(" ")
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString("") { it.first().uppercaseChar().toString() }
                .ifBlank { "BZ" }
            Text(
                text = initials,
                color = accent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
                fontFamily = tokens.displayFont,
            )
        }
    }
}

@Composable
private fun ComposeMiniHourlyStrip(
    hourly: List<Float>,
    peakIdx: Int,
    barColor: Color,
    peakColor: Color,
    labelColor: Color,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.height(height)) {
        val w = size.width
        val h = size.height
        val count = hourly.size.coerceAtLeast(1)
        val slot = w / count
        val barW = (slot * 0.62f).coerceAtLeast(1.8f)
        // Baseline rule
        drawLine(labelColor.copy(alpha = 0.28f), Offset(0f, h - 1f), Offset(w, h - 1f), 1f)
        hourly.forEachIndexed { idx, norm ->
            val bh = (norm * (h - 3f)).coerceAtLeast(2f)
            val x = idx * slot + (slot - barW) * 0.5f
            drawRoundRect(
                color = if (idx == peakIdx) peakColor else barColor,
                topLeft = Offset(x, h - 1f - bh),
                size = Size(barW, bh),
                cornerRadius = CornerRadius(1.5f, 1.5f),
            )
        }
    }
}

@Composable
private fun ComposeVectorBarcode(
    seed: String,
    barColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val bars = 46
        val hash = seed.hashCode().toLong() * 2654435761L
        val unit = w / (bars * 1.45f)
        var x = 0f
        for (i in 0 until bars) {
            val bits = ((hash ushr (i % 32)) xor (i.toLong() * 29L + 7L)) and 7L
            val barW = when {
                i == 0 || i == 1 || i == bars - 1 || i == bars - 2 -> unit * 1.1f
                bits <= 2L -> unit * 0.7f
                bits <= 5L -> unit * 1.35f
                else -> unit * 1.9f
            }
            val gap = if (bits and 1L == 0L) unit * 0.65f else unit * 1.05f
            if (x + barW <= w) {
                drawRect(barColor, Offset(x, 0f), Size(barW, h))
            }
            x += barW + gap
            if (x >= w) break
        }
    }
}

private fun DrawScope.drawComposePaperGrain(
    alpha: Float,
    tint: Color,
) {
    val cols = 28
    val rows = 44
    val dx = size.width / cols
    val dy = size.height / rows
    var seed = 0x517CC1B7L
    for (r in 0 until rows) {
        for (c in 0 until cols) {
            seed = seed * 6364136223846793005L + 1442695040888963407L
            val v = ((seed ushr 33) and 0xFFL).toInt()
            if (v > 185) {
                val px = c * dx + ((v and 7) / 7f) * dx
                val py = r * dy + (((v shr 3) and 7) / 7f) * dy
                drawCircle(
                    color = tint.copy(alpha = alpha * 0.085f),
                    radius = if (v > 235) 1.3f else 0.75f,
                    center = Offset(px, py),
                )
            }
        }
    }
}

// =================================================================================================
// HIGH-DPI ANDROID CANVAS PNG RENDERER (1080×1920 STORY / 1080×1350 POST)
// =================================================================================================

internal data class PosterTypefaces(
    val display: Typeface,
    val condensed: Typeface,
    val body: Typeface,
    val bodyBold: Typeface,
    val bodyItalic: Typeface,
    val mono: Typeface,
)

private fun loadPosterTypefaces(context: Context?): PosterTypefaces {
    fun load(resId: Int, fallback: Typeface): Typeface {
        if (context == null) return fallback
        return runCatching { ResourcesCompat.getFont(context, resId) }.getOrNull() ?: fallback
    }
    val sansBold = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    val sansNorm = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    val sansItalic = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD_ITALIC)
    val monoBold = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    return PosterTypefaces(
        display = load(R.font.archivo_black, sansBold),
        condensed = load(R.font.bebas_neue, sansBold),
        body = load(R.font.space_grotesk, sansNorm),
        bodyBold = Typeface.create(load(R.font.space_grotesk, sansBold), Typeface.BOLD),
        bodyItalic = Typeface.create(load(R.font.bricolage_grotesque, sansItalic), Typeface.BOLD_ITALIC),
        mono = load(R.font.jetbrains_mono, monoBold),
    )
}

/**
 * Renders a museum-grade 1080×1920 or 1080×1350 ARGB_8888 Bitmap for any of the 6 Bounzeback '26
 * poster templates with gradients, vector barcodes, vinyl grooves, polaroid frames, 24h charts,
 * crisp typography, and album art thumbnails.
 */
fun renderBounzebackPosterBitmap(
    context: Context?,
    summary: BounzeBounzeback26AnalyticsEngine.Bounzeback26Summary,
    config: BounzebackPosterConfig = BounzebackPosterConfig(),
    coverBitmaps: List<Bitmap> = emptyList(),
): Bitmap {
    val w = config.aspect.widthPx
    val h = config.aspect.heightPx
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    val tf = loadPosterTypefaces(context)

    when (config.style) {
        BounzebackPosterStyle.FESTIVAL_LINEUP -> renderFestivalLineupBitmap(
            canvas, w.toFloat(), h.toFloat(), summary, config, tf, coverBitmaps
        )
        BounzebackPosterStyle.VIP_ALL_ACCESS_PASS -> renderVipAllAccessPassBitmap(
            canvas, w.toFloat(), h.toFloat(), summary, config, tf, coverBitmaps
        )
        BounzebackPosterStyle.VINYL_PRESSING_SHEET -> renderVinylPressingSheetBitmap(
            canvas, w.toFloat(), h.toFloat(), summary, config, tf, coverBitmaps
        )
        BounzebackPosterStyle.SONIC_AURA_COVER -> renderSonicAuraCoverBitmap(
            canvas, w.toFloat(), h.toFloat(), summary, config, tf, coverBitmaps
        )
        BounzebackPosterStyle.SWISS_MUSIC_ALMANAC -> renderSwissMusicAlmanacBitmap(
            canvas, w.toFloat(), h.toFloat(), summary, config, tf, coverBitmaps
        )
        BounzebackPosterStyle.POLAROID_MEMORY_STACK -> renderPolaroidMemoryStackBitmap(
            canvas, w.toFloat(), h.toFloat(), summary, config, tf, coverBitmaps
        )
    }

    if (config.printFinish.grainAlpha > 0f) {
        drawCanvasPaperGrain(
            canvas = canvas,
            w = w.toFloat(),
            h = h.toFloat(),
            alpha = config.printFinish.grainAlpha,
            isDark = config.colorway.isDark,
        )
    }
    return bitmap
}

// -------------------------------------------------------------------------------------------------
// SHARED HIGH-DPI ANDROID CANVAS PRIMITIVES
// -------------------------------------------------------------------------------------------------

private fun paintFill(color: Color, alphaMul: Float = 1f): AndroidPaint =
    AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        this.color = color.copy(alpha = (color.alpha * alphaMul).coerceIn(0f, 1f)).toArgb()
        style = AndroidPaint.Style.FILL
    }

private fun paintStroke(color: Color, strokeWidth: Float, alphaMul: Float = 1f): AndroidPaint =
    AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        this.color = color.copy(alpha = (color.alpha * alphaMul).coerceIn(0f, 1f)).toArgb()
        style = AndroidPaint.Style.STROKE
        this.strokeWidth = strokeWidth
        strokeCap = AndroidPaint.Cap.ROUND
        strokeJoin = AndroidPaint.Join.ROUND
    }

private fun paintText(
    color: Color,
    sizePx: Float,
    typeface: Typeface,
    align: AndroidPaint.Align = AndroidPaint.Align.LEFT,
    letterSpacing: Float = 0f,
): AndroidPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
    this.color = color.toArgb()
    textSize = sizePx
    this.typeface = typeface
    textAlign = align
    this.letterSpacing = letterSpacing
}

private fun fitTextSize(
    paint: AndroidPaint,
    text: String,
    maxWidth: Float,
    startSize: Float,
    minSize: Float = 18f,
): Float {
    var sz = startSize
    paint.textSize = sz
    while (sz > minSize && paint.measureText(text) > maxWidth) {
        sz -= 2f
        paint.textSize = sz
    }
    return sz
}

private fun ellipsizeText(paint: AndroidPaint, text: String, maxWidth: Float): String {
    if (paint.measureText(text) <= maxWidth) return text
    val ellipsis = "…"
    var end = text.length
    while (end > 1 && paint.measureText(text.substring(0, end) + ellipsis) > maxWidth) {
        end--
    }
    return text.substring(0, end).trimEnd() + ellipsis
}

private fun drawWrappedStaticText(
    canvas: AndroidCanvas,
    text: String,
    x: Float,
    y: Float,
    maxWidth: Int,
    maxLines: Int,
    color: Color,
    textSize: Float,
    typeface: Typeface,
    alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
    lineSpacingMult: Float = 1.08f,
): Float {
    val tp = TextPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        this.color = color.toArgb()
        this.textSize = textSize
        this.typeface = typeface
    }
    val layout = StaticLayout.Builder.obtain(text, 0, text.length, tp, maxWidth.coerceAtLeast(32))
        .setAlignment(alignment)
        .setMaxLines(maxLines)
        .setLineSpacing(0f, lineSpacingMult)
        .setEllipsize(android.text.TextUtils.TruncateAt.END)
        .build()
    canvas.save()
    canvas.translate(x, y)
    layout.draw(canvas)
    canvas.restore()
    return layout.height.toFloat()
}

private fun drawCanvasCoverArtOrFallback(
    canvas: AndroidCanvas,
    rect: AndroidRectF,
    bitmap: Bitmap?,
    label: String,
    accent: Color,
    bg: Color,
    border: Color,
    tf: PosterTypefaces,
    isCircular: Boolean,
    cornerRadius: Float = 24f,
    borderWidth: Float = 5f,
) {
    val clip = AndroidPath().apply {
        if (isCircular) {
            addOval(rect, AndroidPath.Direction.CW)
        } else {
            addRoundRect(rect, cornerRadius, cornerRadius, AndroidPath.Direction.CW)
        }
    }
    canvas.save()
    canvas.clipPath(clip)

    if (bitmap != null && !bitmap.isRecycled) {
        val bw = bitmap.width.toFloat().coerceAtLeast(1f)
        val bh = bitmap.height.toFloat().coerceAtLeast(1f)
        val scale = max(rect.width() / bw, rect.height() / bh)
        val drawW = bw * scale
        val drawH = bh * scale
        val left = rect.centerX() - drawW * 0.5f
        val top = rect.centerY() - drawH * 0.5f
        val dst = AndroidRectF(left, top, left + drawW, top + drawH)
        canvas.drawBitmap(
            bitmap,
            AndroidRect(0, 0, bitmap.width, bitmap.height),
            dst,
            AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG or AndroidPaint.FILTER_BITMAP_FLAG),
        )
    } else {
        val grad = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            shader = AndroidLinearGradient(
                rect.left, rect.top, rect.right, rect.bottom,
                blendColor(bg, accent, 0.42f).toArgb(),
                bg.toArgb(),
                AndroidShader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(rect, grad)
        val rad = min(rect.width(), rect.height()) * 0.42f
        canvas.drawCircle(rect.centerX(), rect.centerY(), rad, paintStroke(accent, 4f, 0.35f))
        canvas.drawCircle(rect.centerX(), rect.centerY(), rad * 0.68f, paintStroke(accent, 2.8f, 0.6f))
        val initials = label.trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "BZ" }
        val p = paintText(accent, min(rect.width(), rect.height()) * 0.34f, tf.display, AndroidPaint.Align.CENTER)
        val fm = p.fontMetrics
        val baseline = rect.centerY() - (fm.ascent + fm.descent) * 0.5f
        canvas.drawText(initials, rect.centerX(), baseline, p)
    }
    canvas.restore()

    if (borderWidth > 0f && border.alpha > 0f) {
        if (isCircular) {
            canvas.drawOval(rect, paintStroke(border, borderWidth))
        } else {
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, paintStroke(border, borderWidth))
        }
    }
}

private fun drawCanvasStarburstSeal(
    canvas: AndroidCanvas,
    cx: Float,
    cy: Float,
    outerR: Float,
    topText: String,
    bottomText: String,
    fillColor: Color,
    inkColor: Color,
    tf: PosterTypefaces,
) {
    val spikes = 16
    val innerR = outerR * 0.78f
    val path = AndroidPath()
    for (i in 0 until spikes * 2) {
        val r = if (i % 2 == 0) outerR else innerR
        val angle = (i.toFloat() / (spikes * 2)) * 2f * PI.toFloat() - PI.toFloat() / 2f
        val x = cx + cos(angle) * r
        val y = cy + sin(angle) * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    canvas.drawPath(path, paintFill(fillColor))
    canvas.drawPath(path, paintStroke(inkColor, 3f, 0.32f))

    val topP = paintText(inkColor, outerR * 0.42f, tf.mono, AndroidPaint.Align.CENTER)
    fitTextSize(topP, topText, outerR * 1.35f, outerR * 0.42f, 18f)
    canvas.drawText(topText, cx, cy - outerR * 0.04f, topP)

    val botP = paintText(inkColor, outerR * 0.24f, tf.mono, AndroidPaint.Align.CENTER)
    fitTextSize(botP, bottomText, outerR * 1.3f, outerR * 0.24f, 14f)
    canvas.drawText(bottomText, cx, cy + outerR * 0.34f, botP)
}

private fun drawCanvasVectorBarcode(
    canvas: AndroidCanvas,
    rect: AndroidRectF,
    seed: String,
    barColor: Color,
) {
    val p = paintFill(barColor)
    val bars = 56
    val hash = seed.hashCode().toLong() * 2654435761L
    val unit = rect.width() / (bars * 1.48f)
    var x = rect.left
    for (i in 0 until bars) {
        val bits = ((hash ushr (i % 32)) xor (i.toLong() * 31L + 13L)) and 7L
        val bw = when {
            i == 0 || i == 1 || i == bars - 1 || i == bars - 2 -> unit * 1.15f
            bits <= 2L -> unit * 0.72f
            bits <= 5L -> unit * 1.38f
            else -> unit * 2.0f
        }
        val gap = if (bits and 1L == 0L) unit * 0.62f else unit * 1.05f
        if (x + bw <= rect.right) {
            canvas.drawRect(x, rect.top, x + bw, rect.bottom, p)
        }
        x += bw + gap
        if (x >= rect.right) break
    }
}

private fun drawCanvasHourlyBars(
    canvas: AndroidCanvas,
    rect: AndroidRectF,
    hourly: List<Float>,
    peakIdx: Int,
    barColor: Color,
    peakColor: Color,
    axisColor: Color,
    tf: PosterTypefaces,
    showAxisLabels: Boolean = true,
) {
    val chartBottom = if (showAxisLabels) rect.bottom - 28f else rect.bottom
    val chartH = (chartBottom - rect.top).coerceAtLeast(24f)

    // Reference rules
    val ruleP = paintStroke(axisColor, 1.5f, 0.20f)
    canvas.drawLine(rect.left, rect.top + chartH * 0.25f, rect.right, rect.top + chartH * 0.25f, ruleP)
    canvas.drawLine(rect.left, rect.top + chartH * 0.62f, rect.right, rect.top + chartH * 0.62f, ruleP)
    canvas.drawLine(rect.left, chartBottom, rect.right, chartBottom, paintStroke(axisColor, 2.5f, 0.45f))

    val slot = rect.width() / 24f
    val barW = (slot * 0.64f).coerceAtLeast(6f)
    val normalP = paintFill(barColor)
    val peakP = paintFill(peakColor)
    hourly.forEachIndexed { idx, norm ->
        val bh = (norm * (chartH - 6f)).coerceAtLeast(8f)
        val x = rect.left + idx * slot + (slot - barW) * 0.5f
        canvas.drawRoundRect(
            AndroidRectF(x, chartBottom - bh, x + barW, chartBottom),
            4f, 4f,
            if (idx == peakIdx) peakP else normalP,
        )
    }

    if (showAxisLabels) {
        val tickP = paintText(axisColor, 19f, tf.mono, AndroidPaint.Align.CENTER)
        val ticks = listOf(0 to "00H", 6 to "06H", 12 to "12H", 18 to "18H", 23 to "23H")
        ticks.forEach { (hour, label) ->
            val tx = rect.left + hour * slot + slot * 0.5f
            canvas.drawText(label, tx.coerceIn(rect.left + 22f, rect.right - 22f), rect.bottom - 4f, tickP)
        }
    }
}

private fun drawCanvasPaperGrain(
    canvas: AndroidCanvas,
    w: Float,
    h: Float,
    alpha: Float,
    isDark: Boolean,
) {
    val dotPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = (if (isDark) Color.White else Color.Black).copy(alpha = alpha * 0.085f).toArgb()
        style = AndroidPaint.Style.FILL
    }
    var seed = 0x7A49B21FL
    val count = (2600 * alpha).roundToInt().coerceIn(400, 3200)
    for (i in 0 until count) {
        seed = seed * 6364136223846793005L + 1442695040888963407L
        val x = (((seed ushr 33) and 0xFFFFL).toFloat() / 65535f) * w
        seed = seed * 6364136223846793005L + 1442695040888963407L
        val y = (((seed ushr 33) and 0xFFFFL).toFloat() / 65535f) * h
        val r = if ((seed and 3L) == 0L) 2.2f else 1.2f
        canvas.drawCircle(x, y, r, dotPaint)
    }
}

// -------------------------------------------------------------------------------------------------
// HIGH-DPI RENDERER 1: FESTIVAL LINEUP ("BOUNZE! FEST '26")
// -------------------------------------------------------------------------------------------------

private fun renderFestivalLineupBitmap(
    canvas: AndroidCanvas,
    w: Float,
    h: Float,
    summary: BounzeBounzeback26AnalyticsEngine.Bounzeback26Summary,
    config: BounzebackPosterConfig,
    tf: PosterTypefaces,
    coverBitmaps: List<Bitmap>,
) {
    val cw = config.colorway
    val compact = config.aspect == BounzebackPosterAspect.POST_4_5
    val tracks = resolveSafeTracks(summary)
    val genres = resolveSafeGenres(summary)
    val hourly = normalizeHourly24(summary.hourlyActivity24)
    val peakIdx = computePeakHourIndex(summary.hourlyActivity24)
    val serial = buildPosterSerial(summary, config.style)

    // Paper background + radial spotlight
    canvas.drawColor(cw.paper.toArgb())
    val spotPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        shader = AndroidRadialGradient(
            w * 0.5f, h * 0.28f, w * 0.85f,
            cw.accent.copy(alpha = if (cw.isDark) 0.16f else 0.20f).toArgb(),
            Color.Transparent.toArgb(),
            AndroidShader.TileMode.CLAMP,
        )
    }
    canvas.drawRect(0f, 0f, w, h, spotPaint)

    // Subtle starburst background rays from header
    val rayP = paintStroke(cw.ink, 4f, 0.045f)
    val rayCx = w * 0.5f
    val rayCy = h * 0.14f
    for (i in 0 until 20) {
        val a = (i / 20f) * 2f * PI.toFloat()
        canvas.drawLine(rayCx, rayCy, rayCx + cos(a) * w * 1.2f, rayCy + sin(a) * w * 1.2f, rayP)
    }

    // Distressed double border + corner brass rivets
    val m1 = 36f
    val m2 = 54f
    canvas.drawRect(m1, m1, w - m1, h - m1, paintStroke(cw.border, 8f))
    val dashBorder = paintStroke(cw.accent, 3.5f, 0.85f).apply {
        pathEffect = AndroidDashPathEffect(floatArrayOf(28f, 12f, 8f, 12f), 0f)
    }
    canvas.drawRect(m2, m2, w - m2, h - m2, dashBorder)
    listOf(
        Pair(m2 + 22f, m2 + 22f),
        Pair(w - m2 - 22f, m2 + 22f),
        Pair(m2 + 22f, h - m2 - 22f),
        Pair(w - m2 - 22f, h - m2 - 22f),
    ).forEach { (rx, ry) ->
        canvas.drawCircle(rx, ry, 10f, paintFill(cw.accent))
        canvas.drawCircle(rx, ry, 10f, paintStroke(cw.border, 3f))
    }

    val padX = 82f
    val contentW = w - padX * 2f
    var cursorY = if (compact) 84f else 98f

    // Top marquee ribbon
    val ribbonH = 54f
    val ribbonRect = AndroidRectF(padX, cursorY, w - padX, cursorY + ribbonH)
    canvas.drawRoundRect(ribbonRect, 12f, 12f, paintFill(cw.ink))
    canvas.drawText(
        "EDITION XXVI  •  LIVE IN YOUR HEADPHONES",
        padX + 24f,
        cursorY + 36f,
        paintText(cw.paper, 23f, tf.mono),
    )
    canvas.drawText(
        "2026",
        w - padX - 24f,
        cursorY + 36f,
        paintText(cw.accent, 25f, tf.mono, AndroidPaint.Align.RIGHT),
    )
    cursorY += ribbonH + (if (compact) 34f else 48f)

    // Festival Crest flanked by 2 starburst stamps
    val sealR = if (compact) 68f else 76f
    drawCanvasStarburstSeal(
        canvas = canvas,
        cx = padX + sealR,
        cy = cursorY + sealR * 0.72f,
        outerR = sealR,
        topText = if (config.showLosslessAndBpm) "${summary.losslessPercent}%" else "LIVE",
        bottomText = if (config.showLosslessAndBpm) "LOSSLESS" else "FEST '26",
        fillColor = cw.accent,
        inkColor = cw.onAccent,
        tf = tf,
    )
    drawCanvasStarburstSeal(
        canvas = canvas,
        cx = w - padX - sealR,
        cy = cursorY + sealR * 0.72f,
        outerR = sealR,
        topText = if (config.showLosslessAndBpm) "${summary.averageBpm}" else "${summary.uniqueArtists}",
        bottomText = if (config.showLosslessAndBpm) "AVG BPM" else "ARTISTS",
        fillColor = cw.accent2,
        inkColor = contrastInkFor(cw.accent2),
        tf = tf,
    )

    val crestP = paintText(cw.ink, 76f, tf.display, AndroidPaint.Align.CENTER)
    fitTextSize(crestP, "BOUNZE! FEST '26", contentW - sealR * 4.3f, 74f, 44f)
    canvas.drawText("BOUNZE! FEST '26", w * 0.5f, cursorY + 62f, crestP)
    val subCrestP = paintText(cw.inkMuted, 22f, tf.mono, AndroidPaint.Align.CENTER)
    canvas.drawText(
        "ANNUAL TOUR BILLING  •  ${formatBounzebackNumber(summary.totalPlays)} SETS",
        w * 0.5f,
        cursorY + 104f,
        subCrestP,
    )
    cursorY += (if (compact) 142f else 172f)

    // MAIN STAGE HEADLINER BILLING PLAQUE
    val headH = if (compact) 216f else 264f
    val headRect = AndroidRectF(padX, cursorY, w - padX, cursorY + headH)
    // Hard offset shadow
    canvas.drawRoundRect(
        AndroidRectF(headRect.left + 12f, headRect.top + 12f, headRect.right + 12f, headRect.bottom + 12f),
        26f, 26f,
        paintFill(cw.border, 0.85f),
    )
    canvas.drawRoundRect(headRect, 26f, 26f, paintFill(cw.accent))
    canvas.drawRoundRect(headRect, 26f, 26f, paintStroke(cw.border, 6f))

    val medalSize = if (compact) 146f else 174f
    val medalRect = AndroidRectF(
        headRect.left + 28f,
        headRect.centerY() - medalSize * 0.5f,
        headRect.left + 28f + medalSize,
        headRect.centerY() + medalSize * 0.5f,
    )
    drawCanvasCoverArtOrFallback(
        canvas = canvas,
        rect = medalRect,
        bitmap = coverBitmaps.firstOrNull(),
        label = summary.topArtistName,
        accent = cw.accent2,
        bg = cw.paper,
        border = cw.onAccent,
        tf = tf,
        isCircular = true,
        borderWidth = 6f,
    )

    val textLeft = medalRect.right + 28f
    val textAvailW = headRect.right - textLeft - 26f
    canvas.drawText(
        "★ MAIN STAGE HEADLINER • ${summary.topArtistSharePercent}% SHARE",
        textLeft,
        headRect.top + 54f,
        paintText(cw.onAccent.copy(alpha = 0.82f), 22f, tf.mono),
    )
    val headlinerP = paintText(cw.onAccent, 64f, tf.display)
    fitTextSize(headlinerP, summary.topArtistName.uppercase(Locale.US), textAvailW, 64f, 34f)
    val headlinerLabel = ellipsizeText(headlinerP, summary.topArtistName.uppercase(Locale.US), textAvailW)
    canvas.drawText(headlinerLabel, textLeft, headRect.centerY() + 24f, headlinerP)

    val metaHeadP = paintText(cw.onAccent.copy(alpha = 0.85f), 23f, tf.mono)
    canvas.drawText(
        ellipsizeText(metaHeadP, "${formatBounzebackNumber(summary.topArtistPlays)} PLAYS • ${summary.archetypeTitle}", textAvailW),
        textLeft,
        headRect.bottom - 34f,
        metaHeadP,
    )
    cursorY += headH + (if (compact) 34f else 48f)

    // STAGE B — TOP 5 ANTHEMS
    canvas.drawText(
        "— STAGE B  •  TOP ANTHEMS OF 2026 —",
        w * 0.5f,
        cursorY,
        paintText(cw.accent2, 26f, tf.mono, AndroidPaint.Align.CENTER, letterSpacing = 0.08f),
    )
    cursorY += 22f

    val trackCount = if (compact) 4 else 5
    val rowH = if (compact) 62f else 74f
    val rowGap = if (compact) 11f else 15f
    tracks.take(trackCount).forEachIndexed { idx, (raw, plays) ->
        val (tTitle, tArtist) = splitTrackTitleArtist(raw)
        val rowRect = AndroidRectF(padX, cursorY, w - padX, cursorY + rowH)
        canvas.drawRoundRect(rowRect, 14f, 14f, paintFill(cw.paperAlt, 0.88f))
        canvas.drawRoundRect(rowRect, 14f, 14f, paintStroke(cw.border, 2.2f, 0.45f))

        val rankP = paintText(cw.accent, 27f, tf.mono)
        canvas.drawText("0${idx + 1}", rowRect.left + 22f, rowRect.centerY() + 10f, rankP)

        val playsStr = "${plays}×"
        val playsP = paintText(cw.inkMuted, 25f, tf.mono, AndroidPaint.Align.RIGHT)
        canvas.drawText(playsStr, rowRect.right - 22f, rowRect.centerY() + 9f, playsP)

        val titleP = paintText(cw.ink, if (compact) 25f else 28f, tf.bodyBold)
        val lineStr = "${tTitle.uppercase(Locale.US)}  •  $tArtist"
        canvas.drawText(
            ellipsizeText(titleP, lineStr, rowRect.width() - 190f),
            rowRect.left + 78f,
            rowRect.centerY() + 10f,
            titleP,
        )
        cursorY += rowH + rowGap
    }

    cursorY += (if (compact) 14f else 24f)

    // LATE NIGHT TENT — GENRE PILLS
    canvas.drawText(
        "LATE NIGHT TENT  •  GENRE STAGES",
        w * 0.5f,
        cursorY,
        paintText(cw.inkMuted, 22f, tf.mono, AndroidPaint.Align.CENTER, letterSpacing = 0.06f),
    )
    cursorY += 18f

    val genrePills = genres.take(4)
    val pillGap = 14f
    val pillW = (contentW - pillGap * (genrePills.size - 1)) / genrePills.size.coerceAtLeast(1)
    val pillH = 54f
    genrePills.forEachIndexed { idx, (genreName, _) ->
        val px = padX + idx * (pillW + pillGap)
        val pRect = AndroidRectF(px, cursorY, px + pillW, cursorY + pillH)
        val pBg = if (idx == 0) cw.accent2 else cw.paperAlt
        val pInk = if (idx == 0) contrastInkFor(cw.accent2) else cw.ink
        canvas.drawRoundRect(pRect, 12f, 12f, paintFill(pBg))
        canvas.drawRoundRect(pRect, 12f, 12f, paintStroke(cw.border, 2.5f))
        val gp = paintText(pInk, 21f, tf.mono, AndroidPaint.Align.CENTER)
        fitTextSize(gp, genreName.uppercase(Locale.US), pillW - 18f, 21f, 15f)
        canvas.drawText(ellipsizeText(gp, genreName.uppercase(Locale.US), pillW - 18f), pRect.centerX(), pRect.centerY() + 8f, gp)
    }
    cursorY += pillH + (if (compact) 20f else 32f)

    // Optional 24h Crowd Energy Strip (only when there's vertical space above ticket stub)
    val stubH = if (compact) 172f else 218f
    val stubTop = h - 78f - stubH
    if (config.showHourlyGraph && stubTop - cursorY > 110f) {
        val chartH = min(130f, stubTop - cursorY - 46f)
        drawCanvasHourlyBars(
            canvas = canvas,
            rect = AndroidRectF(padX, cursorY, w - padX, cursorY + chartH),
            hourly = hourly,
            peakIdx = peakIdx,
            barColor = cw.ink.copy(alpha = 0.65f),
            peakColor = cw.accent,
            axisColor = cw.inkMuted,
            tf = tf,
            showAxisLabels = !compact,
        )
    }

    // PERFORATED TICKET TEAR LINE + COLLECTIBLE TICKET STUB FOOTER
    val tearY = stubTop - 22f
    val tearPaint = paintStroke(cw.border, 4f).apply {
        pathEffect = AndroidDashPathEffect(floatArrayOf(16f, 12f), 0f)
    }
    canvas.drawLine(m1 + 12f, tearY, w - m1 - 12f, tearY, tearPaint)
    canvas.drawCircle(m1, tearY, 18f, paintFill(cw.backdrop))
    canvas.drawCircle(w - m1, tearY, 18f, paintFill(cw.backdrop))

    val stubRect = AndroidRectF(padX, stubTop, w - padX, stubTop + stubH)
    canvas.drawRoundRect(stubRect, 20f, 20f, paintFill(cw.paperAlt))
    canvas.drawRoundRect(stubRect, 20f, 20f, paintStroke(cw.border, 4f))

    val stubLeft = stubRect.left + 28f
    canvas.drawText(
        "ATTENDANCE: ${formatBounzebackNumber(summary.totalMinutes)} MIN",
        stubLeft,
        stubRect.top + 52f,
        paintText(cw.ink, 28f, tf.mono),
    )
    canvas.drawText(
        "HEADLINE SET TIME: ${summary.peakHourLabel}  •  ${summary.uniqueArtists} ARTISTS",
        stubLeft,
        stubRect.top + 96f,
        paintText(cw.accent2, 23f, tf.mono),
    )
    if (config.showListenerName) {
        val holdP = paintText(cw.inkMuted, 22f, tf.mono)
        canvas.drawText(
            ellipsizeText(holdP, "TICKET HOLDER: ${summary.listenerName.uppercase(Locale.US)}", stubRect.width() - 310f),
            stubLeft,
            stubRect.top + 138f,
            holdP,
        )
    }
    if (!compact) {
        canvas.drawText(
            "SERIAL $serial",
            stubLeft,
            stubRect.bottom - 24f,
            paintText(cw.inkMuted, 19f, tf.mono),
        )
    }

    val bcW = 230f
    val bcRect = AndroidRectF(stubRect.right - bcW - 26f, stubRect.top + 30f, stubRect.right - 26f, stubRect.bottom - 30f)
    drawCanvasVectorBarcode(canvas, bcRect, serial, cw.ink)
}

// -------------------------------------------------------------------------------------------------
// HIGH-DPI RENDERER 2: VIP ALL-ACCESS PASS (LANYARD + GROMMET + HOLOGRAPHIC FOIL + BARCODE)
// -------------------------------------------------------------------------------------------------

private fun renderVipAllAccessPassBitmap(
    canvas: AndroidCanvas,
    w: Float,
    h: Float,
    summary: BounzeBounzeback26AnalyticsEngine.Bounzeback26Summary,
    config: BounzebackPosterConfig,
    tf: PosterTypefaces,
    coverBitmaps: List<Bitmap>,
) {
    val cw = config.colorway
    val compact = config.aspect == BounzebackPosterAspect.POST_4_5
    val hourly = normalizeHourly24(summary.hourlyActivity24)
    val peakIdx = computePeakHourIndex(summary.hourlyActivity24)
    val serial = buildPosterSerial(summary, config.style)

    // Studio backdrop gradient + faint drafting grid
    val bgPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        shader = AndroidLinearGradient(
            0f, 0f, 0f, h,
            cw.backdrop.toArgb(),
            blendColor(cw.backdrop, cw.paper, 0.35f).toArgb(),
            AndroidShader.TileMode.CLAMP,
        )
    }
    canvas.drawRect(0f, 0f, w, h, bgPaint)

    val gridP = paintStroke(cw.ink, 1.5f, 0.045f)
    var gx = 72f
    while (gx < w) { canvas.drawLine(gx, 0f, gx, h, gridP); gx += 72f }
    var gy = 72f
    while (gy < h) { canvas.drawLine(0f, gy, w, gy, gridP); gy += 72f }

    // Woven Nylon Lanyard Strap extending from top edge
    val strapW = 148f
    val strapLeft = (w - strapW) * 0.5f
    val cardTop = if (compact) 128f else 210f
    val strapPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        shader = AndroidLinearGradient(
            strapLeft, 0f, strapLeft + strapW, 0f,
            intArrayOf(cw.accent2.toArgb(), cw.accent.toArgb(), cw.accent2.toArgb()),
            floatArrayOf(0f, 0.5f, 1f),
            AndroidShader.TileMode.CLAMP,
        )
    }
    canvas.drawRect(strapLeft, 0f, strapLeft + strapW, cardTop + 20f, strapPaint)
    // Woven diagonal nylon ribs
    val stitchP = paintStroke(cw.onAccent, 3f, 0.22f)
    var sy = 12f
    while (sy < cardTop) {
        canvas.drawLine(strapLeft, sy, strapLeft + strapW, sy + 18f, stitchP)
        sy += 24f
    }

    // Laminated VIP Pass Card body
    val cardPadX = 84f
    val cardBottom = h - (if (compact) 68f else 96f)
    val cardRect = AndroidRectF(cardPadX, cardTop, w - cardPadX, cardBottom)
    val cardR = 46f

    // Physical card drop shadow
    canvas.drawRoundRect(
        AndroidRectF(cardRect.left + 16f, cardRect.top + 22f, cardRect.right + 16f, cardRect.bottom + 22f),
        cardR, cardR,
        paintFill(Color.Black, 0.45f),
    )
    canvas.drawRoundRect(cardRect, cardR, cardR, paintFill(cw.paper))

    // Clip interior of laminated pass for holographic foil stripe & guilloché lines
    val cardClip = AndroidPath().apply { addRoundRect(cardRect, cardR, cardR, AndroidPath.Direction.CW) }
    canvas.save()
    canvas.clipPath(cardClip)

    // Diagonal shimmering holographic iridescent foil stripe
    val foilPath = AndroidPath().apply {
        moveTo(cardRect.left - 80f, cardRect.top + cardRect.height() * 0.45f)
        lineTo(cardRect.right + 80f, cardRect.top + cardRect.height() * 0.16f)
        lineTo(cardRect.right + 80f, cardRect.top + cardRect.height() * 0.29f)
        lineTo(cardRect.left - 80f, cardRect.top + cardRect.height() * 0.58f)
        close()
    }
    val foilPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        shader = AndroidLinearGradient(
            cardRect.left, cardRect.top + cardRect.height() * 0.50f,
            cardRect.right, cardRect.top + cardRect.height() * 0.18f,
            intArrayOf(
                cw.accent.copy(alpha = 0.26f).toArgb(),
                cw.accent2.copy(alpha = 0.34f).toArgb(),
                Color.White.copy(alpha = 0.32f).toArgb(),
                cw.accent3.copy(alpha = 0.32f).toArgb(),
                cw.accent.copy(alpha = 0.24f).toArgb(),
            ),
            null,
            AndroidShader.TileMode.CLAMP,
        )
    }
    canvas.drawPath(foilPath, foilPaint)

    // Guilloché security micro-waves
    for (wi in 0 until 5) {
        val wp = AndroidPath()
        val baseY = cardRect.top + cardRect.height() * (0.62f + wi * 0.02f)
        var wx = cardRect.left
        while (wx <= cardRect.right) {
            val wy = baseY + sin(wx * 0.018f + wi * 0.85f) * 16f
            if (wx == cardRect.left) wp.moveTo(wx, wy) else wp.lineTo(wx, wy)
            wx += 14f
        }
        canvas.drawPath(wp, paintStroke(cw.accent2, 2.2f, 0.14f))
    }
    canvas.restore()

    // Outer metallic pass bevel stroke
    canvas.drawRoundRect(cardRect, cardR, cardR, paintStroke(cw.border, 7f))

    // Brushed aluminum swivel clip + metallic oval lanyard grommet at top center
    val slotW = 204f
    val slotH = 42f
    val slotRect = AndroidRectF(w * 0.5f - slotW * 0.5f, cardRect.top + 38f, w * 0.5f + slotW * 0.5f, cardRect.top + 38f + slotH)
    val metalPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        shader = AndroidLinearGradient(
            slotRect.left, slotRect.top, slotRect.right, slotRect.bottom,
            intArrayOf(0xFFF8FAFC.toInt(), 0xFF64748B.toInt(), 0xFFE2E8F0.toInt()),
            floatArrayOf(0f, 0.5f, 1f),
            AndroidShader.TileMode.CLAMP,
        )
    }
    canvas.drawRoundRect(
        AndroidRectF(slotRect.left - 12f, slotRect.top - 12f, slotRect.right + 12f, slotRect.bottom + 12f),
        28f, 28f,
        metalPaint,
    )
    canvas.drawRoundRect(slotRect, 20f, 20f, paintFill(cw.backdrop))
    // Lanyard metal clamp tongue reaching into grommet
    val clampW = 94f
    canvas.drawRoundRect(
        AndroidRectF(w * 0.5f - clampW * 0.5f, cardRect.top - 22f, w * 0.5f + clampW * 0.5f, slotRect.centerY() + 4f),
        14f, 14f,
        metalPaint,
    )

    val inLeft = cardRect.left + 44f
    val inRight = cardRect.right - 44f
    val inW = inRight - inLeft
    var cy = slotRect.bottom + (if (compact) 34f else 48f)

    // Bold "ALL ACCESS" VIP Header Plaque
    val headerH = if (compact) 136f else 164f
    val headerRect = AndroidRectF(inLeft, cy, inRight, cy + headerH)
    canvas.drawRoundRect(headerRect, 26f, 26f, paintFill(cw.accent))
    canvas.drawText("ALL ACCESS", inLeft + 30f, cy + (if (compact) 76f else 90f), paintText(cw.onAccent, if (compact) 68f else 78f, tf.display))
    canvas.drawText("BOUNZEBACK '26  •  BACKSTAGE CREDENTIAL", inLeft + 32f, cy + headerH - 26f, paintText(cw.onAccent.copy(alpha = 0.8f), 22f, tf.mono))

    val badgeRect = AndroidRectF(inRight - 196f, cy + 28f, inRight - 26f, cy + headerH - 28f)
    canvas.drawRoundRect(badgeRect, 18f, 18f, paintFill(cw.onAccent))
    canvas.drawText("VIP '26", badgeRect.centerX(), badgeRect.centerY() + 14f, paintText(cw.accent, 36f, tf.mono, AndroidPaint.Align.CENTER))
    cy += headerH + (if (compact) 34f else 48f)

    // Pass Holder Portrait + Listener Name + Archetype Badge
    val portSize = if (compact) 172f else 206f
    val portRect = AndroidRectF(inLeft, cy, inLeft + portSize, cy + portSize)
    drawCanvasCoverArtOrFallback(
        canvas = canvas,
        rect = portRect,
        bitmap = coverBitmaps.firstOrNull(),
        label = summary.listenerName,
        accent = cw.accent2,
        bg = cw.paperAlt,
        border = cw.accent,
        tf = tf,
        isCircular = false,
        cornerRadius = 26f,
        borderWidth = 6f,
    )

    val infoX = portRect.right + 32f
    val infoW = inRight - infoX
    canvas.drawText("CREDENTIAL HOLDER", infoX, cy + 32f, paintText(cw.inkMuted, 22f, tf.mono))
    val holderName = if (config.showListenerName) summary.listenerName.uppercase(Locale.US) else "VIP LISTENER #2026"
    val holderP = paintText(cw.ink, 52f, tf.display)
    fitTextSize(holderP, holderName, infoW, 52f, 30f)
    canvas.drawText(ellipsizeText(holderP, holderName, infoW), infoX, cy + 96f, holderP)

    // Archetype badge pill
    val archText = summary.archetypeTitle
    val archP = paintText(contrastInkFor(cw.accent2), 25f, tf.mono)
    fitTextSize(archP, archText, infoW - 36f, 25f, 18f)
    val archW = min(infoW, archP.measureText(archText) + 42f)
    val archRect = AndroidRectF(infoX, cy + 120f, infoX + archW, cy + 174f)
    canvas.drawRoundRect(archRect, 14f, 14f, paintFill(cw.accent2))
    canvas.drawText(ellipsizeText(archP, archText, archW - 24f), infoX + 20f, archRect.centerY() + 9f, archP)
    cy += portSize + (if (compact) 28f else 42f)

    // Headliner Escort Strip
    val artistStripH = if (compact) 104f else 124f
    val artistRect = AndroidRectF(inLeft, cy, inRight, cy + artistStripH)
    canvas.drawRoundRect(artistRect, 20f, 20f, paintFill(cw.paperAlt))
    canvas.drawRoundRect(artistRect, 20f, 20f, paintStroke(cw.border, 3f))
    canvas.drawText(
        "HEADLINER ESCORT  •  ${summary.topArtistSharePercent}% SHARE",
        inLeft + 26f,
        cy + 40f,
        paintText(cw.inkMuted, 21f, tf.mono),
    )
    val topArtP = paintText(cw.ink, 40f, tf.display)
    canvas.drawText(
        ellipsizeText(topArtP, summary.topArtistName, inW - 240f),
        inLeft + 26f,
        cy + artistStripH - 28f,
        topArtP,
    )
    canvas.drawText(
        "${formatBounzebackNumber(summary.topArtistPlays)} PLAYS",
        inRight - 26f,
        cy + artistStripH - 32f,
        paintText(cw.accent, 26f, tf.mono, AndroidPaint.Align.RIGHT),
    )
    cy += artistStripH + (if (compact) 26f else 38f)

    // 3-Column Credentials Matrix
    val cellGap = 18f
    val cellW = (inW - cellGap * 2f) / 3f
    val cellH = if (compact) 130f else 156f
    val cells = listOf(
        Triple("MINUTES", formatBounzebackNumber(summary.totalMinutes), cw.accent),
        Triple(
            if (config.showLosslessAndBpm) "LOSSLESS" else "PLAYS",
            if (config.showLosslessAndBpm) "${summary.losslessPercent}%" else formatBounzebackNumber(summary.totalPlays),
            cw.accent2,
        ),
        Triple(
            if (config.showLosslessAndBpm) "AVG BPM" else "ARTISTS",
            if (config.showLosslessAndBpm) "${summary.averageBpm}" else "${summary.uniqueArtists}",
            cw.accent3,
        ),
    )
    cells.forEachIndexed { idx, (label, value, col) ->
        val cx0 = inLeft + idx * (cellW + cellGap)
        val cRect = AndroidRectF(cx0, cy, cx0 + cellW, cy + cellH)
        canvas.drawRoundRect(cRect, 20f, 20f, paintFill(cw.paperAlt))
        canvas.drawRoundRect(cRect, 20f, 20f, paintStroke(cw.border, 3f))
        canvas.drawRoundRect(AndroidRectF(cRect.centerX() - 34f, cy + 20f, cRect.centerX() + 34f, cy + 28f), 4f, 4f, paintFill(col))

        val valP = paintText(cw.ink, 44f, tf.mono, AndroidPaint.Align.CENTER)
        fitTextSize(valP, value, cellW - 24f, 44f, 26f)
        canvas.drawText(value, cRect.centerX(), cy + cellH * 0.62f, valP)
        canvas.drawText(label, cRect.centerX(), cy + cellH - 22f, paintText(cw.inkMuted, 20f, tf.mono, AndroidPaint.Align.CENTER))
    }
    cy += cellH + (if (compact) 24f else 38f)

    // Crisp Vector Barcode Security Footer anchored at bottom of card
    val bcPanelH = if (compact) 144f else 178f
    val bcPanelRect = AndroidRectF(inLeft, cardRect.bottom - 40f - bcPanelH, inRight, cardRect.bottom - 40f)

    // 24-Hour Mini Activity Pulse Strip between stats and barcode
    if (config.showHourlyGraph && bcPanelRect.top - cy > 110f) {
        val pulseRect = AndroidRectF(inLeft, cy, inRight, bcPanelRect.top - 28f)
        canvas.drawRoundRect(pulseRect, 20f, 20f, paintFill(cw.paperAlt))
        canvas.drawRoundRect(pulseRect, 20f, 20f, paintStroke(cw.border, 2.5f))
        canvas.drawText("24H ACCESS PULSE", pulseRect.left + 24f, pulseRect.top + 38f, paintText(cw.inkMuted, 21f, tf.mono))
        canvas.drawText("PEAK ${summary.peakHourLabel}", pulseRect.right - 24f, pulseRect.top + 38f, paintText(cw.accent, 21f, tf.mono, AndroidPaint.Align.RIGHT))
        drawCanvasHourlyBars(
            canvas = canvas,
            rect = AndroidRectF(pulseRect.left + 24f, pulseRect.top + 54f, pulseRect.right - 24f, pulseRect.bottom - 14f),
            hourly = hourly,
            peakIdx = peakIdx,
            barColor = cw.accent2.copy(alpha = 0.82f),
            peakColor = cw.accent,
            axisColor = cw.inkMuted,
            tf = tf,
            showAxisLabels = pulseRect.height() > 135f,
        )
    }

    // Crisp white thermal barcode block
    canvas.drawRoundRect(bcPanelRect, 20f, 20f, paintFill(Color(0xFFFAF9F6)))
    canvas.drawRoundRect(bcPanelRect, 20f, 20f, paintStroke(Color(0xFF141418), 4f))
    drawCanvasVectorBarcode(
        canvas = canvas,
        rect = AndroidRectF(bcPanelRect.left + 28f, bcPanelRect.top + 20f, bcPanelRect.right - 28f, bcPanelRect.bottom - 46f),
        seed = serial,
        barColor = Color(0xFF0E1015),
    )
    canvas.drawText(serial, bcPanelRect.left + 28f, bcPanelRect.bottom - 16f, paintText(Color(0xFF111318), 22f, tf.mono))
    canvas.drawText("ZONE A • NON-TRANSFERABLE", bcPanelRect.right - 28f, bcPanelRect.bottom - 16f, paintText(Color(0xFF475569), 20f, tf.mono, AndroidPaint.Align.RIGHT))
}

// -------------------------------------------------------------------------------------------------
// HIGH-DPI RENDERER 3: VINYL PRESSING SHEET ("MASTER LACQUER #2026")
// -------------------------------------------------------------------------------------------------

private fun renderVinylPressingSheetBitmap(
    canvas: AndroidCanvas,
    w: Float,
    h: Float,
    summary: BounzeBounzeback26AnalyticsEngine.Bounzeback26Summary,
    config: BounzebackPosterConfig,
    tf: PosterTypefaces,
    coverBitmaps: List<Bitmap>,
) {
    val cw = config.colorway
    val compact = config.aspect == BounzebackPosterAspect.POST_4_5
    val tracks = resolveSafeTracks(summary)
    val hourly = normalizeHourly24(summary.hourlyActivity24)
    val peakIdx = computePeakHourIndex(summary.hourlyActivity24)

    canvas.drawColor(cw.paper.toArgb())

    // Archival studio binder left margin rule & 3 punched holes
    val marginX = 78f
    canvas.drawLine(marginX, 0f, marginX, h, paintStroke(cw.stamp, 3.5f, 0.45f))
    listOf(0.18f, 0.50f, 0.82f).forEach { frac ->
        canvas.drawCircle(39f, h * frac, 18f, paintFill(cw.backdrop))
        canvas.drawCircle(39f, h * frac, 18f, paintStroke(cw.border, 3f, 0.7f))
    }
    // Faint horizontal engineering ledger rules
    val ruleP = paintStroke(cw.ink, 1.5f, 0.045f)
    var ry = 80f
    while (ry < h) { canvas.drawLine(marginX, ry, w, ry, ruleP); ry += 64f }

    val left = 104f
    val right = w - 58f
    val contentW = right - left
    var cy = if (compact) 58f else 76f

    // Mastering Plant Header Block
    val hdrH = 128f
    val hdrRect = AndroidRectF(left, cy, right, cy + hdrH)
    canvas.drawRect(hdrRect, paintFill(cw.paperAlt))
    canvas.drawRect(hdrRect, paintStroke(cw.border, 4.5f))
    canvas.drawText("BOUNZE! MASTERING PLANT  •  TEST PRESSING LOG", left + 26f, cy + 40f, paintText(cw.inkMuted, 21f, tf.mono))
    canvas.drawText("MASTER LACQUER #2026", left + 26f, cy + 98f, paintText(cw.ink, 48f, tf.display))
    canvas.drawText("33⅓ RPM • 12\"", right - 26f, cy + 54f, paintText(cw.accent, 26f, tf.mono, AndroidPaint.Align.RIGHT))
    canvas.drawText("180G AUDIOPHILE", right - 26f, cy + 94f, paintText(cw.inkMuted, 21f, tf.mono, AndroidPaint.Align.RIGHT))
    cy += hdrH + (if (compact) 34f else 48f)

    // OVERSIZED 12" VINYL DISC + LEAD ARTIST CATALOG INFO
    val vinylR = if (compact) 174f else 224f
    val vcx = left + vinylR + 8f
    val vcy = cy + vinylR

    // Vinyl drop shadow & glossy black lacquer body
    canvas.drawCircle(vcx + 12f, vcy + 14f, vinylR, paintFill(Color.Black, 0.42f))
    canvas.drawCircle(vcx, vcy, vinylR, paintFill(Color(0xFF0A0B0E)))
    canvas.drawCircle(vcx, vcy, vinylR, paintStroke(Color(0xFF272A34), 4f))

    // 40 realistic concentric micro-grooves + track band breaks
    for (g in 1..40) {
        val gr = vinylR * (0.39f + (g / 40f) * 0.58f)
        val isTrackBreak = g % 8 == 0
        val gp = paintStroke(Color.White, if (isTrackBreak) 2.6f else 1.2f, if (isTrackBreak) 0.22f else 0.08f)
        canvas.drawCircle(vcx, vcy, gr, gp)
    }

    // Dual conical specular sheen reflection
    val sheenPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        shader = AndroidSweepGradient(
            vcx, vcy,
            intArrayOf(
                0x00FFFFFF,
                0x2BFFFFFF,
                0x00FFFFFF,
                0x00FFFFFF,
                0x26FFFFFF,
                0x00FFFFFF,
            ),
            floatArrayOf(0f, 0.14f, 0.30f, 0.52f, 0.66f, 1f),
        )
    }
    canvas.drawCircle(vcx, vcy, vinylR * 0.96f, sheenPaint)

    // Center printed label with cover art or custom mastering label
    val labelR = vinylR * 0.37f
    canvas.drawCircle(vcx, vcy, labelR, paintFill(cw.accent))
    val labelRect = AndroidRectF(vcx - labelR * 0.84f, vcy - labelR * 0.84f, vcx + labelR * 0.84f, vcy + labelR * 0.84f)
    if (coverBitmaps.isNotEmpty()) {
        drawCanvasCoverArtOrFallback(
            canvas, labelRect, coverBitmaps.first(), summary.topArtistName, cw.accent, cw.paper, cw.onAccent, tf, true, borderWidth = 4f
        )
    } else {
        canvas.drawCircle(vcx, vcy, labelR * 0.84f, paintStroke(cw.onAccent, 3f, 0.45f))
        canvas.drawText("SIDE A", vcx, vcy - labelR * 0.36f, paintText(cw.onAccent, 20f, tf.mono, AndroidPaint.Align.CENTER))
        canvas.drawText("2026", vcx, vcy + labelR * 0.52f, paintText(cw.onAccent, 24f, tf.display, AndroidPaint.Align.CENTER))
    }
    // Center spindle hole
    canvas.drawCircle(vcx, vcy, vinylR * 0.068f, paintFill(cw.paper))
    canvas.drawCircle(vcx, vcy, vinylR * 0.068f, paintStroke(Color(0xFF141418), 3f))

    // Primary Cut Artist Metadata right of vinyl
    val metaX = vcx + vinylR + 34f
    val metaW = right - metaX
    canvas.drawText("PRIMARY CUT ARTIST", metaX, cy + 44f, paintText(cw.inkMuted, 22f, tf.mono))
    val artH = drawWrappedStaticText(
        canvas = canvas,
        text = summary.topArtistName.uppercase(Locale.US),
        x = metaX,
        y = cy + 62f,
        maxWidth = metaW.toInt(),
        maxLines = 2,
        color = cw.ink,
        textSize = if (compact) 46f else 54f,
        typeface = tf.display,
    )
    val pillY = cy + 80f + artH
    val runtimeRect = AndroidRectF(metaX, pillY, right, pillY + 56f)
    canvas.drawRoundRect(runtimeRect, 12f, 12f, paintFill(cw.accent))
    val runP = paintText(cw.onAccent, 24f, tf.mono)
    fitTextSize(runP, "${formatBounzebackNumber(summary.totalMinutes)} MIN TOTAL CUT", metaW - 30f, 24f, 18f)
    canvas.drawText("${formatBounzebackNumber(summary.totalMinutes)} MIN TOTAL CUT", metaX + 18f, runtimeRect.centerY() + 9f, runP)

    val archLineP = paintText(cw.inkMuted, 22f, tf.mono)
    canvas.drawText(
        ellipsizeText(archLineP, "ARCHETYPE: ${summary.archetypeTitle}", metaW),
        metaX,
        runtimeRect.bottom + 42f,
        archLineP,
    )
    canvas.drawText(
        "TOP ARTIST SHARE: ${summary.topArtistSharePercent}% (${summary.topArtistPlays}×)",
        metaX,
        runtimeRect.bottom + 78f,
        paintText(cw.accent2, 22f, tf.mono),
    )

    cy += vinylR * 2f + (if (compact) 32f else 46f)

    // SIDE A — TOP 5 TRACKS CUE SHEET LEDGER
    val cueCount = if (compact) 4 else 5
    val cueRowH = if (compact) 52f else 66f
    val sideAH = 66f + cueCount * cueRowH + 18f
    val sideARect = AndroidRectF(left, cy, right, cy + sideAH)
    canvas.drawRect(sideARect, paintFill(cw.paperAlt, 0.85f))
    canvas.drawRect(sideARect, paintStroke(cw.border, 4f))

    canvas.drawRect(AndroidRectF(left, cy, right, cy + 52f), paintFill(cw.ink))
    canvas.drawText("SIDE A  •  TOP TRACKS MASTER CUE SHEET", left + 22f, cy + 34f, paintText(cw.paper, 22f, tf.mono))
    canvas.drawText("SPINS", right - 22f, cy + 34f, paintText(cw.accent, 22f, tf.mono, AndroidPaint.Align.RIGHT))

    var rowY = cy + 58f
    tracks.take(cueCount).forEachIndexed { idx, (raw, plays) ->
        val (tTitle, tArtist) = splitTrackTitleArtist(raw)
        val midY = rowY + cueRowH * 0.62f
        canvas.drawText("A${idx + 1}", left + 24f, midY, paintText(cw.accent2, 26f, tf.mono))
        val trP = paintText(cw.ink, 26f, tf.bodyBold)
        canvas.drawText(ellipsizeText(trP, "$tTitle — $tArtist", contentW - 220f), left + 86f, midY, trP)
        canvas.drawText("${plays}×", right - 24f, midY, paintText(cw.accent, 26f, tf.mono, AndroidPaint.Align.RIGHT))
        if (idx < cueCount - 1) {
            canvas.drawLine(left + 18f, rowY + cueRowH, right - 18f, rowY + cueRowH, paintStroke(cw.border, 1.5f, 0.35f))
        }
        rowY += cueRowH
    }
    cy += sideAH + (if (compact) 26f else 36f)

    // SIDE B — SONIC DNA LEDGER + EMBOSSED CIRCULAR APPROVAL STAMP
    val stampR = if (compact) 104f else 124f
    val sideBRect = AndroidRectF(left, cy, right - stampR * 2f - 28f, cy + (if (compact) 226f else 264f))
    canvas.drawRect(sideBRect, paintFill(cw.paperAlt, 0.85f))
    canvas.drawRect(sideBRect, paintStroke(cw.border, 4f))
    canvas.drawRect(AndroidRectF(sideBRect.left, sideBRect.top, sideBRect.right, sideBRect.top + 48f), paintFill(cw.ink))
    canvas.drawText("SIDE B  •  SONIC DNA", sideBRect.left + 20f, sideBRect.top + 32f, paintText(cw.paper, 22f, tf.mono))

    val specs = listOf(
        Pair(if (config.showLosslessAndBpm) "AVG TEMPO" else "TOTAL PLAYS", if (config.showLosslessAndBpm) "${summary.averageBpm} BPM" else formatBounzebackNumber(summary.totalPlays)),
        Pair(if (config.showLosslessAndBpm) "LOSSLESS CUT" else "TOP SHARE", if (config.showLosslessAndBpm) "${summary.losslessPercent}% MASTER" else "${summary.topArtistSharePercent}%"),
        Pair("PEAK CUT HOUR", summary.peakHourLabel),
        Pair("CATALOG ARTISTS", "${summary.uniqueArtists} ARTISTS"),
    )
    var specY = sideBRect.top + 90f
    val specStep = (sideBRect.height() - 62f) / specs.size
    specs.forEach { (k, v) ->
        canvas.drawText(k, sideBRect.left + 20f, specY, paintText(cw.inkMuted, 21f, tf.mono))
        canvas.drawText(v, sideBRect.right - 20f, specY, paintText(cw.ink, 23f, tf.mono, AndroidPaint.Align.RIGHT))
        specY += specStep
    }

    // Embossed circular pressing approval rubber stamp
    val scx = right - stampR - 6f
    val scy = sideBRect.centerY()
    canvas.save()
    canvas.rotate(-12f, scx, scy)
    canvas.drawCircle(scx, scy, stampR, paintFill(cw.stamp, 0.12f))
    canvas.drawCircle(scx, scy, stampR, paintStroke(cw.stamp, 6f))
    val innerStampP = paintStroke(cw.stamp, 3f).apply {
        pathEffect = AndroidDashPathEffect(floatArrayOf(12f, 8f), 0f)
    }
    canvas.drawCircle(scx, scy, stampR * 0.82f, innerStampP)
    canvas.drawText("APPROVED", scx, scy - 18f, paintText(cw.stamp, 30f, tf.mono, AndroidPaint.Align.CENTER))
    canvas.drawText("PRESS #2026", scx, scy + 20f, paintText(cw.stamp, 24f, tf.mono, AndroidPaint.Align.CENTER))
    canvas.drawText("★ QC PASSED ★", scx, scy + 54f, paintText(cw.stamp, 18f, tf.mono, AndroidPaint.Align.CENTER))
    canvas.restore()

    cy = sideBRect.bottom + 26f

    // Optional 24h Lathe Groove Modulation Strip
    val footerY = h - 54f
    if (config.showHourlyGraph && footerY - cy > 110f) {
        drawCanvasHourlyBars(
            canvas = canvas,
            rect = AndroidRectF(left, cy, right, min(footerY - 34f, cy + 148f)),
            hourly = hourly,
            peakIdx = peakIdx,
            barColor = cw.ink.copy(alpha = 0.68f),
            peakColor = cw.stamp,
            axisColor = cw.inkMuted,
            tf = tf,
            showAxisLabels = !compact,
        )
    }

    // Engineer Sign-off Footer
    canvas.drawLine(left, footerY - 36f, right, footerY - 36f, paintStroke(cw.border, 3f))
    val engLabel = if (config.showListenerName) "MASTERING ENGINEER: ${summary.listenerName.uppercase(Locale.US)}" else "MASTERING ENGINEER: BOUNZE! STUDIO LAB"
    canvas.drawText(ellipsizeText(paintText(cw.inkMuted, 22f, tf.mono), engLabel, contentW - 220f), left, footerY, paintText(cw.inkMuted, 22f, tf.mono))
    canvas.drawText("CAT. BZ-26-LP", right, footerY, paintText(cw.ink, 24f, tf.mono, AndroidPaint.Align.RIGHT))
}

// -------------------------------------------------------------------------------------------------
// HIGH-DPI RENDERER 4: SONIC AURA COVER (EDITORIAL MAGAZINE WITH MULTI-ORB AURA & 24H POLAR RING)
// -------------------------------------------------------------------------------------------------

private fun renderSonicAuraCoverBitmap(
    canvas: AndroidCanvas,
    w: Float,
    h: Float,
    summary: BounzeBounzeback26AnalyticsEngine.Bounzeback26Summary,
    config: BounzebackPosterConfig,
    tf: PosterTypefaces,
    coverBitmaps: List<Bitmap>,
) {
    val cw = config.colorway
    val compact = config.aspect == BounzebackPosterAspect.POST_4_5
    val auraPrimary = auraColorFromSummary(summary)
    val auraSecondary = blendColor(auraPrimary, cw.accent2, 0.55f)
    val auraTertiary = blendColor(auraPrimary, cw.accent3, 0.60f)
    val hourly = normalizeHourly24(summary.hourlyActivity24)
    val peakIdx = computePeakHourIndex(summary.hourlyActivity24)
    val serial = buildPosterSerial(summary, config.style)

    canvas.drawColor(cw.paper.toArgb())

    // Multi-orb lush radial atmospheric aura behind cover
    val auraCx = w * 0.5f
    val auraCy = h * (if (compact) 0.43f else 0.42f)

    fun drawAuraOrb(cx: Float, cy: Float, radius: Float, inner: Color, mid: Color) {
        val p = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            shader = AndroidRadialGradient(
                cx, cy, radius,
                intArrayOf(inner.toArgb(), mid.toArgb(), Color.Transparent.toArgb()),
                floatArrayOf(0f, 0.48f, 1f),
                AndroidShader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(cx, cy, radius, p)
    }

    drawAuraOrb(
        auraCx - 120f, auraCy - 70f, w * 0.62f,
        auraPrimary.copy(alpha = if (cw.isDark) 0.52f else 0.42f),
        auraSecondary.copy(alpha = 0.22f),
    )
    drawAuraOrb(
        auraCx + 155f, auraCy + 90f, w * 0.52f,
        auraSecondary.copy(alpha = if (cw.isDark) 0.44f else 0.34f),
        auraTertiary.copy(alpha = 0.16f),
    )
    drawAuraOrb(
        auraCx, auraCy - 190f, w * 0.40f,
        auraTertiary.copy(alpha = 0.34f),
        auraPrimary.copy(alpha = 0.08f),
    )

    // Fine editorial magazine outer margin rule
    canvas.drawRect(36f, 36f, w - 36f, h - 36f, paintStroke(cw.ink, 2.5f, 0.26f))

    val padX = 68f
    val contentW = w - padX * 2f
    var cy = if (compact) 78f else 92f

    // Issue metadata top strip
    canvas.drawText("ISSUE NO. 26  •  ANNUAL SONIC REPORT", padX, cy, paintText(cw.inkMuted, 22f, tf.mono))
    canvas.drawText(
        if (config.showLosslessAndBpm) "${summary.losslessPercent}% LOSSLESS ED." else "COLLECTOR ISSUE",
        w - padX,
        cy,
        paintText(auraPrimary, 22f, tf.mono, AndroidPaint.Align.RIGHT),
    )

    // Monumental Magazine Masthead ("BOUNZE!")
    val mastP = paintText(cw.ink, if (compact) 128f else 156f, tf.display, AndroidPaint.Align.CENTER, letterSpacing = 0.14f)
    fitTextSize(mastP, "BOUNZE!", contentW, if (compact) 128f else 156f, 86f)
    cy += (if (compact) 118f else 146f)
    canvas.drawText("BOUNZE!", w * 0.5f, cy, mastP)
    cy += 20f
    canvas.drawLine(padX, cy, w - padX, cy, paintStroke(cw.ink, 3.5f, 0.72f))

    // 24-HOUR POLAR SONIC AURA RING + INNER COVER MEDALLION
    val ringCenterY = cy + (if (compact) 232f else 334f)
    val baseR = if (compact) 118f else 166f
    val maxExtraR = if (compact) 82f else 124f

    // Orbital guide rings + cardinal hour markers (00, 06, 12, 18)
    canvas.drawCircle(w * 0.5f, ringCenterY, baseR + maxExtraR * 0.36f, paintStroke(cw.ink, 2f, 0.16f))
    canvas.drawCircle(w * 0.5f, ringCenterY, baseR + maxExtraR * 0.88f, paintStroke(cw.ink, 2f, 0.14f))

    if (config.showHourlyGraph) {
        val polyPath = AndroidPath()
        for (i in 0 until 24) {
            val angle = (-PI / 2.0 + (i.toDouble() / 24.0) * 2.0 * PI).toFloat()
            val r = baseR + hourly[i] * maxExtraR
            val px = w * 0.5f + cos(angle) * r
            val py = ringCenterY + sin(angle) * r
            if (i == 0) polyPath.moveTo(px, py) else polyPath.lineTo(px, py)
        }
        polyPath.close()

        val polyFill = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            shader = AndroidRadialGradient(
                w * 0.5f, ringCenterY, baseR + maxExtraR,
                auraPrimary.copy(alpha = 0.44f).toArgb(),
                auraSecondary.copy(alpha = 0.14f).toArgb(),
                AndroidShader.TileMode.CLAMP,
            )
        }
        canvas.drawPath(polyPath, polyFill)
        canvas.drawPath(polyPath, paintStroke(auraPrimary, 5f))

        // 24 radial energy spokes + peak node dot
        for (i in 0 until 24) {
            val angle = (-PI / 2.0 + (i.toDouble() / 24.0) * 2.0 * PI).toFloat()
            val ix = w * 0.5f + cos(angle) * (baseR * 0.94f)
            val iy = ringCenterY + sin(angle) * (baseR * 0.94f)
            val ox = w * 0.5f + cos(angle) * (baseR + hourly[i] * maxExtraR)
            val oy = ringCenterY + sin(angle) * (baseR + hourly[i] * maxExtraR)
            val isPeak = i == peakIdx
            canvas.drawLine(
                ix, iy, ox, oy,
                paintStroke(if (isPeak) cw.accent else cw.ink, if (isPeak) 8f else 3.5f, if (isPeak) 1f else 0.55f),
            )
            if (isPeak) {
                canvas.drawCircle(ox, oy, 11f, paintFill(cw.accent))
                canvas.drawCircle(ox, oy, 11f, paintStroke(cw.paper, 3f))
            }
        }

        // Cardinal clock markers around polar ring
        val cardP = paintText(cw.inkMuted, 21f, tf.mono, AndroidPaint.Align.CENTER)
        val markerR = baseR + maxExtraR + 30f
        canvas.drawText("00H", w * 0.5f, ringCenterY - markerR + 8f, cardP)
        canvas.drawText("12H", w * 0.5f, ringCenterY + markerR + 14f, cardP)
        canvas.drawText("06H", w * 0.5f + markerR + 14f, ringCenterY + 8f, cardP)
        canvas.drawText("18H", w * 0.5f - markerR - 14f, ringCenterY + 8f, cardP)
    } else {
        listOf(0.58f, 0.78f, 0.98f).forEachIndexed { idx, frac ->
            canvas.drawCircle(
                w * 0.5f, ringCenterY, (baseR + maxExtraR) * frac,
                paintStroke(if (idx == 0) auraPrimary else auraSecondary, if (idx == 0) 5f else 3f, if (idx == 0) 0.9f else 0.5f),
            )
        }
    }

    // Inner circular cover art / aura emblem medallion
    val medR = baseR * 0.82f
    drawCanvasCoverArtOrFallback(
        canvas = canvas,
        rect = AndroidRectF(w * 0.5f - medR, ringCenterY - medR, w * 0.5f + medR, ringCenterY + medR),
        bitmap = coverBitmaps.firstOrNull(),
        label = summary.archetypeTitle,
        accent = auraPrimary,
        bg = cw.paperAlt,
        border = auraPrimary,
        tf = tf,
        isCircular = true,
        borderWidth = 7f,
    )

    // Oversized Archetype Cover Headline + Narrative Deck
    var textY = ringCenterY + baseR + maxExtraR + (if (compact) 46f else 78f)
    val badgeLabel = "SONIC AURA  •  PEAK ${summary.peakHourLabel}"
    val badgeP = paintText(contrastInkFor(auraPrimary), 23f, tf.mono, AndroidPaint.Align.CENTER)
    val badgeW = badgeP.measureText(badgeLabel) + 56f
    val badgeRect = AndroidRectF(w * 0.5f - badgeW * 0.5f, textY, w * 0.5f + badgeW * 0.5f, textY + 46f)
    canvas.drawRoundRect(badgeRect, 23f, 23f, paintFill(auraPrimary))
    canvas.drawText(badgeLabel, w * 0.5f, badgeRect.centerY() + 8f, badgeP)
    textY = badgeRect.bottom + (if (compact) 20f else 30f)

    val titleH = drawWrappedStaticText(
        canvas = canvas,
        text = summary.archetypeTitle,
        x = padX,
        y = textY,
        maxWidth = contentW.toInt(),
        maxLines = 2,
        color = cw.ink,
        textSize = if (compact) 64f else 82f,
        typeface = tf.display,
        alignment = Layout.Alignment.ALIGN_CENTER,
        lineSpacingMult = 1.04f,
    )
    textY += titleH + 16f

    drawWrappedStaticText(
        canvas = canvas,
        text = summary.archetypeDesc,
        x = padX + 36f,
        y = textY,
        maxWidth = (contentW - 72f).toInt(),
        maxLines = 2,
        color = cw.inkMuted,
        textSize = if (compact) 28f else 33f,
        typeface = tf.bodyItalic,
        alignment = Layout.Alignment.ALIGN_CENTER,
        lineSpacingMult = 1.18f,
    )

    // Clean Hairline-Divided Editorial Stat Pillars anchored above footer
    val footerTop = h - 142f
    val pillarBottom = footerTop - 32f
    val pillarTop = pillarBottom - (if (compact) 114f else 138f)

    canvas.drawLine(padX, pillarTop, w - padX, pillarTop, paintStroke(cw.ink, 2.8f, 0.55f))
    canvas.drawLine(padX, pillarBottom, w - padX, pillarBottom, paintStroke(cw.ink, 2.8f, 0.55f))

    val col1W = contentW * 0.31f
    val col2W = contentW * 0.38f
    val col3W = contentW * 0.31f
    val div1X = padX + col1W
    val div2X = div1X + col2W
    canvas.drawLine(div1X, pillarTop + 20f, div1X, pillarBottom - 20f, paintStroke(cw.ink, 2f, 0.30f))
    canvas.drawLine(div2X, pillarTop + 20f, div2X, pillarBottom - 20f, paintStroke(cw.ink, 2f, 0.30f))

    fun drawPillar(cx: Float, maxW: Float, value: String, label: String, valColor: Color) {
        val vp = paintText(valColor, if (compact) 38f else 46f, tf.display, AndroidPaint.Align.CENTER)
        fitTextSize(vp, value, maxW - 22f, if (compact) 38f else 46f, 22f)
        canvas.drawText(ellipsizeText(vp, value, maxW - 22f), cx, pillarTop + (pillarBottom - pillarTop) * 0.52f, vp)
        canvas.drawText(label, cx, pillarBottom - 22f, paintText(cw.inkMuted, 20f, tf.mono, AndroidPaint.Align.CENTER))
    }

    drawPillar(padX + col1W * 0.5f, col1W, formatBounzebackNumber(summary.totalMinutes), "MINUTES", cw.ink)
    drawPillar(div1X + col2W * 0.5f, col2W, summary.topArtistName.uppercase(Locale.US), "COVER ARTIST", auraPrimary)
    drawPillar(
        div2X + col3W * 0.5f,
        col3W,
        if (config.showLosslessAndBpm) "${summary.averageBpm} BPM" else "${summary.uniqueArtists}",
        if (config.showLosslessAndBpm) "${summary.losslessPercent}% LOSSLESS" else "ARTISTS",
        cw.ink,
    )

    // Subscriber Footer + Corner Mini-Barcode
    val subLine = if (config.showListenerName) {
        "SUBSCRIBER EDITION: ${summary.listenerName.uppercase(Locale.US)}"
    } else {
        "COLLECTOR EDITION  •  BOUNZEBACK '26"
    }
    canvas.drawText(
        ellipsizeText(paintText(cw.ink, 24f, tf.mono), subLine, contentW - 250f),
        padX,
        footerTop + 30f,
        paintText(cw.ink, 24f, tf.mono),
    )
    canvas.drawText(
        "${formatBounzebackNumber(summary.totalPlays)} PLAYS  •  ${summary.uniqueArtists} ARTISTS  •  $serial",
        padX,
        footerTop + 68f,
        paintText(cw.inkMuted, 20f, tf.mono),
    )
    drawCanvasVectorBarcode(
        canvas = canvas,
        rect = AndroidRectF(w - padX - 210f, footerTop + 4f, w - padX, footerTop + 72f),
        seed = serial,
        barColor = cw.ink,
    )
}

// -------------------------------------------------------------------------------------------------
// HIGH-DPI RENDERER 5: SWISS MUSIC ALMANAC (JOSEF MÜLLER-BROCKMANN INTERNATIONAL GRID POSTER)
// -------------------------------------------------------------------------------------------------

private fun renderSwissMusicAlmanacBitmap(
    canvas: AndroidCanvas,
    w: Float,
    h: Float,
    summary: BounzeBounzeback26AnalyticsEngine.Bounzeback26Summary,
    config: BounzebackPosterConfig,
    tf: PosterTypefaces,
    coverBitmaps: List<Bitmap>,
) {
    val cw = config.colorway
    val compact = config.aspect == BounzebackPosterAspect.POST_4_5
    val tracks = resolveSafeTracks(summary)
    val genres = resolveSafeGenres(summary)
    val hourly = normalizeHourly24(summary.hourlyActivity24)
    val peakIdx = computePeakHourIndex(summary.hourlyActivity24)
    val serial = buildPosterSerial(summary, config.style)

    canvas.drawColor(cw.paper.toArgb())

    // Swiss Print-Shop Corner Registration Crop Marks + 4-Column Modular Hairline Grid
    val cropM = 36f
    val cropLen = 36f
    val cropP = paintStroke(cw.ink, 3f, 0.55f)
    // Top-left
    canvas.drawLine(cropM, cropM, cropM + cropLen, cropM, cropP)
    canvas.drawLine(cropM, cropM, cropM, cropM + cropLen, cropP)
    // Top-right
    canvas.drawLine(w - cropM, cropM, w - cropM - cropLen, cropM, cropP)
    canvas.drawLine(w - cropM, cropM, w - cropM, cropM + cropLen, cropP)
    // Bottom-left
    canvas.drawLine(cropM, h - cropM, cropM + cropLen, h - cropM, cropP)
    canvas.drawLine(cropM, h - cropM, cropM, h - cropM - cropLen, cropP)
    // Bottom-right
    canvas.drawLine(w - cropM, h - cropM, w - cropM - cropLen, h - cropM, cropP)
    canvas.drawLine(w - cropM, h - cropM, w - cropM, h - cropM - cropLen, cropP)

    val padX = 68f
    val contentW = w - padX * 2f
    for (col in 1..3) {
        val gx = padX + contentW * (col / 4f)
        canvas.drawLine(gx, cropM + 20f, gx, h - cropM - 20f, paintStroke(cw.ink, 1.5f, 0.06f))
    }

    var cy = if (compact) 74f else 92f

    // Top Swiss Masthead + Bold Geometric Year Slab
    val slabW = 196f
    val slabH = if (compact) 114f else 138f
    val slabRect = AndroidRectF(w - padX - slabW, cy, w - padX, cy + slabH)
    canvas.drawRect(slabRect, paintFill(cw.accent))
    canvas.drawText("'26", slabRect.centerX(), slabRect.centerY() + 30f, paintText(cw.onAccent, 82f, tf.display, AndroidPaint.Align.CENTER))

    canvas.drawText("SWISS ALMANAC", padX, cy + 68f, paintText(cw.ink, if (compact) 68f else 78f, tf.display))
    val subP = paintText(cw.inkMuted, 23f, tf.mono)
    canvas.drawText(
        ellipsizeText(subP, "SYSTEMATIC LISTENING INDEX  /  ${summary.archetypeTitle}", contentW - slabW - 26f),
        padX,
        cy + 112f,
        subP,
    )
    cy += slabH + 22f
    canvas.drawLine(padX, cy, w - padX, cy, paintStroke(cw.ink, 6f))
    cy += 26f

    // Modular Hero KPI Row (3 crisp columns with accent bars)
    val kpiW = contentW / 3f
    val kpis = listOf(
        Triple(formatBounzebackNumber(summary.totalMinutes), "MINUTES", cw.accent),
        Triple(formatBounzebackNumber(summary.totalPlays), "TOTAL PLAYS", cw.accent2),
        Triple("${summary.uniqueArtists}", "UNIQUE ARTISTS", cw.accent3),
    )
    kpis.forEachIndexed { idx, (num, unit, barCol) ->
        val x0 = padX + idx * kpiW
        canvas.drawRect(x0, cy, x0 + 78f, cy + 9f, paintFill(barCol))
        val numP = paintText(cw.ink, if (compact) 56f else 68f, tf.display)
        fitTextSize(numP, num, kpiW - 24f, if (compact) 56f else 68f, 32f)
        canvas.drawText(num, x0, cy + (if (compact) 74f else 88f), numP)
        canvas.drawText(unit, x0, cy + (if (compact) 104f else 120f), paintText(cw.inkMuted, 21f, tf.mono))
    }
    cy += (if (compact) 124f else 148f)
    canvas.drawLine(padX, cy, w - padX, cy, paintStroke(cw.border, 2.5f, 0.7f))
    cy += (if (compact) 28f else 36f)

    // FIG. 01 — 24-HOUR BAR CHART
    if (config.showHourlyGraph) {
        canvas.drawText("FIG. 01 — 24-HOUR LISTENING FREQUENCY", padX, cy, paintText(cw.ink, 23f, tf.mono))
        canvas.drawText("PEAK: ${summary.peakHourLabel}", w - padX, cy, paintText(cw.accent, 23f, tf.mono, AndroidPaint.Align.RIGHT))
        cy += 18f
        val chartH = if (compact) 168f else 248f
        drawCanvasHourlyBars(
            canvas = canvas,
            rect = AndroidRectF(padX, cy, w - padX, cy + chartH),
            hourly = hourly,
            peakIdx = peakIdx,
            barColor = cw.ink.copy(alpha = 0.84f),
            peakColor = cw.accent,
            axisColor = cw.inkMuted,
            tf = tf,
            showAxisLabels = true,
        )
        cy += chartH + 24f
        canvas.drawLine(padX, cy, w - padX, cy, paintStroke(cw.border, 2.5f, 0.7f))
        cy += (if (compact) 28f else 36f)
    }

    // FIG. 02 — TOP 5 TRACKS RANKED TABLE
    canvas.drawText("FIG. 02 — TOP TRACKS RANKED TABLE", padX, cy, paintText(cw.ink, 23f, tf.mono))
    canvas.drawText(
        "#1 ARTIST: ${summary.topArtistName.take(18).uppercase(Locale.US)}",
        w - padX,
        cy,
        paintText(cw.accent2, 22f, tf.mono, AndroidPaint.Align.RIGHT),
    )
    cy += 22f

    val tableTracks = tracks.take(if (compact) 4 else 5)
    val maxPlays = (tableTracks.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
    val trRowH = if (compact) 58f else 74f
    tableTracks.forEachIndexed { idx, (raw, plays) ->
        val (tTitle, tArtist) = splitTrackTitleArtist(raw)
        val ratio = (plays.toFloat() / maxPlays.toFloat()).coerceIn(0.10f, 1f)
        val midY = cy + trRowH * 0.48f

        canvas.drawText("0${idx + 1}", padX, midY + 4f, paintText(if (idx == 0) cw.accent else cw.inkMuted, 26f, tf.mono))
        val ttP = paintText(cw.ink, 26f, tf.bodyBold)
        canvas.drawText(ellipsizeText(ttP, tTitle, contentW - 330f), padX + 64f, midY, ttP)
        val taP = paintText(cw.inkMuted, 20f, tf.body)
        canvas.drawText(ellipsizeText(taP, tArtist, contentW - 330f), padX + 64f, midY + 25f, taP)

        // Proportional Swiss inline bar
        val barRight = w - padX - 96f
        val barLeft = barRight - 150f
        canvas.drawRect(barLeft, midY - 6f, barRight, midY + 10f, paintFill(cw.ink, 0.12f))
        canvas.drawRect(barLeft, midY - 6f, barLeft + 150f * ratio, midY + 10f, paintFill(if (idx == 0) cw.accent else cw.accent2))

        canvas.drawText("$plays", w - padX, midY + 8f, paintText(cw.ink, 26f, tf.mono, AndroidPaint.Align.RIGHT))
        canvas.drawLine(padX, cy + trRowH, w - padX, cy + trRowH, paintStroke(cw.ink, 1.2f, 0.14f))
        cy += trRowH
    }
    cy += (if (compact) 24f else 34f)

    // FIG. 03 — TOP GENRES HORIZONTAL BARS
    val footerTop = h - 128f
    if (footerTop - cy > 130f) {
        canvas.drawText("FIG. 03 — TOP GENRES DISTRIBUTION", padX, cy, paintText(cw.ink, 23f, tf.mono))
        cy += 22f
        val showGenres = genres.take(if (compact) 3 else 4)
        val totalG = showGenres.sumOf { it.second }.coerceAtLeast(1)
        val gRowH = if (compact) 42f else 54f
        showGenres.forEachIndexed { idx, (gName, cnt) ->
            val pct = ((cnt * 100f) / totalG).roundToInt().coerceIn(5, 100)
            val midY = cy + gRowH * 0.56f
            val gp = paintText(cw.ink, 22f, tf.mono)
            canvas.drawText(ellipsizeText(gp, gName.uppercase(Locale.US), 230f), padX, midY, gp)

            val bLeft = padX + 248f
            val bRight = w - padX - 90f
            val bW = (bRight - bLeft).coerceAtLeast(80f)
            canvas.drawRect(bLeft, midY - 18f, bRight, midY + 4f, paintFill(cw.ink, 0.10f))
            val barColor = when (idx) {
                0 -> cw.accent
                1 -> cw.accent2
                else -> cw.ink.copy(alpha = 0.74f)
            }
            canvas.drawRect(bLeft, midY - 18f, bLeft + bW * (pct / 100f), midY + 4f, paintFill(barColor))
            canvas.drawText("$pct%", w - padX, midY, paintText(cw.inkMuted, 22f, tf.mono, AndroidPaint.Align.RIGHT))
            cy += gRowH
        }
    }

    // Swiss Colophon Footer + Calibration Targets
    canvas.drawLine(padX, footerTop, w - padX, footerTop, paintStroke(cw.ink, 5f))
    val colophon = buildString {
        append(if (config.showListenerName) summary.listenerName.uppercase(Locale.US) else "BOUNZE! ARCHIVE")
        if (config.showLosslessAndBpm) {
            append("  •  ${summary.losslessPercent}% LOSSLESS  •  ${summary.averageBpm} BPM")
        }
    }
    canvas.drawText(
        ellipsizeText(paintText(cw.ink, 23f, tf.mono), colophon, contentW - 180f),
        padX,
        footerTop + 42f,
        paintText(cw.ink, 23f, tf.mono),
    )
    canvas.drawText("CAT. $serial  •  BOUNZEBACK '26", padX, footerTop + 76f, paintText(cw.inkMuted, 20f, tf.mono))

    // 4-color registration calibration dots
    val dots = listOf(cw.accent, cw.accent2, cw.accent3, cw.ink)
    dots.forEachIndexed { i, col ->
        val dx = w - padX - (3 - i) * 34f - 12f
        val dy = footerTop + 54f
        canvas.drawCircle(dx, dy, 12f, paintFill(col))
    }
}

// -------------------------------------------------------------------------------------------------
// HIGH-DPI RENDERER 6: POLAROID MEMORY STACK (STUDIO DESK SX-70 COLLAGE + ARCHIVE STAMP)
// -------------------------------------------------------------------------------------------------

private fun renderPolaroidMemoryStackBitmap(
    canvas: AndroidCanvas,
    w: Float,
    h: Float,
    summary: BounzeBounzeback26AnalyticsEngine.Bounzeback26Summary,
    config: BounzebackPosterConfig,
    tf: PosterTypefaces,
    coverBitmaps: List<Bitmap>,
) {
    val cw = config.colorway
    val compact = config.aspect == BounzebackPosterAspect.POST_4_5
    val tracks = resolveSafeTracks(summary)
    val topTrack = splitTrackTitleArtist(tracks.first().first)
    val topTrackPlays = tracks.first().second
    val hourly = normalizeHourly24(summary.hourlyActivity24)
    val peakIdx = computePeakHourIndex(summary.hourlyActivity24)
    val aura = auraColorFromSummary(summary)

    // Studio cutting-mat desk surface with ambient radial lamp glow
    val deskPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        shader = AndroidRadialGradient(
            w * 0.5f, h * 0.48f, max(w, h) * 0.72f,
            blendColor(cw.backdrop, cw.paper, 0.45f).toArgb(),
            cw.backdrop.toArgb(),
            AndroidShader.TileMode.CLAMP,
        )
    }
    canvas.drawRect(0f, 0f, w, h, deskPaint)

    val matGridP = paintStroke(cw.ink, 1.8f, 0.065f)
    var gx = 90f
    while (gx < w) { canvas.drawLine(gx, 0f, gx, h, matGridP); gx += 90f }
    var gy = 90f
    while (gy < h) { canvas.drawLine(0f, gy, w, gy, matGridP); gy += 90f }

    // Embossed Label-Maker Tape Strip Header
    val labelText = if (config.showListenerName) {
        "BOUNZEBACK '26  •  ${summary.listenerName.uppercase(Locale.US).take(18)}"
    } else {
        "BOUNZEBACK '26  •  STUDIO DESK ARCHIVE"
    }
    val labelP = paintText(Color(0xFFF8FAFC), 27f, tf.mono, AndroidPaint.Align.CENTER, letterSpacing = 0.1f)
    val labelW = min(w - 120f, labelP.measureText(labelText) + 84f)
    val labelTop = if (compact) 46f else 74f
    val labelRect = AndroidRectF(w * 0.5f - labelW * 0.5f, labelTop, w * 0.5f + labelW * 0.5f, labelTop + 66f)
    canvas.save()
    canvas.rotate(-1.3f, labelRect.centerX(), labelRect.centerY())
    canvas.drawRoundRect(
        AndroidRectF(labelRect.left + 8f, labelRect.top + 10f, labelRect.right + 8f, labelRect.bottom + 10f),
        10f, 10f,
        paintFill(Color.Black, 0.45f),
    )
    canvas.drawRoundRect(labelRect, 8f, 8f, paintFill(Color(0xFF13151C)))
    canvas.drawRoundRect(labelRect, 8f, 8f, paintStroke(Color.White, 2.5f, 0.22f))
    canvas.drawText(ellipsizeText(labelP, labelText, labelW - 44f), labelRect.centerX(), labelRect.centerY() + 10f, labelP)
    canvas.restore()

    // Helper to draw a museum-grade SX-70 Polaroid print with masking tape & handwritten chin
    fun drawPolaroidCard(
        cx: Float,
        cy: Float,
        cardW: Float,
        cardH: Float,
        angleDeg: Float,
        tapeColor: Color,
        tag: String,
        headline: String,
        subLine: String,
        drawPhoto: (AndroidRectF) -> Unit,
    ) {
        val rect = AndroidRectF(cx - cardW * 0.5f, cy - cardH * 0.5f, cx + cardW * 0.5f, cy + cardH * 0.5f)
        canvas.save()
        canvas.rotate(angleDeg, cx, cy)

        // Realistic drop shadow on studio desk
        canvas.drawRoundRect(
            AndroidRectF(rect.left + 16f, rect.top + 22f, rect.right + 16f, rect.bottom + 22f),
            10f, 10f,
            paintFill(Color.Black, 0.42f),
        )
        // Thick glossy off-white SX-70 frame
        canvas.drawRoundRect(rect, 8f, 8f, paintFill(Color(0xFFFAF8F3)))
        canvas.drawRoundRect(rect, 8f, 8f, paintStroke(Color(0xFFD4CEC2), 3f))

        // Inner glossy photo aperture
        val pad = 26f
        val chinH = cardH * 0.255f
        val photoRect = AndroidRectF(rect.left + pad, rect.top + pad, rect.right - pad, rect.bottom - chinH)
        canvas.save()
        canvas.clipRect(photoRect)
        drawPhoto(photoRect)
        canvas.restore()
        canvas.drawRect(photoRect, paintStroke(Color.Black, 2.5f, 0.18f))

        // Handwritten-style marker annotations in wide bottom Polaroid chin
        val chinLeft = rect.left + pad
        val chinW = rect.width() - pad * 2f
        canvas.drawText(tag, chinLeft, photoRect.bottom + 34f, paintText(Color(0xFF6B7280), 20f, tf.mono))
        val headP = paintText(Color(0xFF141418), 31f, tf.bodyItalic)
        fitTextSize(headP, headline, chinW, 31f, 22f)
        canvas.drawText(ellipsizeText(headP, headline, chinW), chinLeft, photoRect.bottom + 72f, headP)
        val subP = paintText(Color(0xFF4B5563), 21f, tf.bodyBold)
        canvas.drawText(ellipsizeText(subP, subLine, chinW), chinLeft, photoRect.bottom + 104f, subP)

        // Translucent masking tape strip pinning top edge
        val tapeW = 132f
        val tapeH = 42f
        val tapeRect = AndroidRectF(cx - tapeW * 0.5f, rect.top - 18f, cx + tapeW * 0.5f, rect.top - 18f + tapeH)
        canvas.save()
        canvas.rotate(-3.5f, tapeRect.centerX(), tapeRect.centerY())
        canvas.drawRect(tapeRect, paintFill(tapeColor, 0.82f))
        canvas.restore()

        canvas.restore()
    }

    val cardW = if (compact) 456f else 468f
    val cardH = if (compact) 510f else 648f
    val topRowY = if (compact) 410f else 528f
    val botRowY = if (compact) 945f else 1310f
    val leftColX = 292f
    val rightColX = w - 292f

    // POLAROID 1 (Top-Left): TOP ARTIST
    drawPolaroidCard(
        cx = leftColX,
        cy = topRowY,
        cardW = cardW,
        cardH = cardH,
        angleDeg = -5.5f,
        tapeColor = cw.accent,
        tag = "#1 ON REPEAT",
        headline = summary.topArtistName,
        subLine = "${formatBounzebackNumber(summary.topArtistPlays)} plays • ${summary.topArtistSharePercent}% share",
    ) { photoRect ->
        drawCanvasCoverArtOrFallback(
            canvas = canvas,
            rect = photoRect,
            bitmap = coverBitmaps.getOrNull(0),
            label = summary.topArtistName,
            accent = cw.accent,
            bg = Color(0xFF151926),
            border = Color.Transparent,
            tf = tf,
            isCircular = false,
            cornerRadius = 0f,
            borderWidth = 0f,
        )
    }

    // POLAROID 2 (Top-Right): TOP TRACK
    drawPolaroidCard(
        cx = rightColX,
        cy = topRowY + (if (compact) 28f else 52f),
        cardW = cardW,
        cardH = cardH,
        angleDeg = 4.8f,
        tapeColor = cw.accent2,
        tag = "ANTHEM OF '26",
        headline = topTrack.first,
        subLine = "${topTrack.second} • ${topTrackPlays}×",
    ) { photoRect ->
        val art2 = coverBitmaps.getOrNull(1)
        if (art2 != null && !art2.isRecycled) {
            drawCanvasCoverArtOrFallback(
                canvas, photoRect, art2, topTrack.first, cw.accent2, Color(0xFF191326), Color.Transparent, tf, false, 0f, 0f
            )
        } else {
            val gP = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                shader = AndroidLinearGradient(
                    photoRect.left, photoRect.top, photoRect.right, photoRect.bottom,
                    Color(0xFF1A1428).toArgb(),
                    blendColor(Color(0xFF1A1428), cw.accent2, 0.65f).toArgb(),
                    AndroidShader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(photoRect, gP)
            canvas.drawCircle(photoRect.centerX(), photoRect.centerY() - 18f, 84f, paintStroke(Color.White, 5f, 0.35f))
            canvas.drawText("TRACK #01", photoRect.centerX(), photoRect.centerY() - 4f, paintText(Color.White, 34f, tf.display, AndroidPaint.Align.CENTER))
            canvas.drawText("${topTrackPlays} SPINS", photoRect.centerX(), photoRect.centerY() + 42f, paintText(cw.accent, 26f, tf.mono, AndroidPaint.Align.CENTER))
        }
    }

    // POLAROID 3 (Bottom-Left): LISTENING MINUTES + 24H PULSE WAVE
    drawPolaroidCard(
        cx = leftColX + 10f,
        cy = botRowY,
        cardW = cardW,
        cardH = cardH,
        angleDeg = 3.6f,
        tapeColor = cw.accent3,
        tag = "TIME IN SOUND",
        headline = "${formatBounzebackNumber(summary.totalMinutes)} MIN",
        subLine = "${formatBounzebackNumber(summary.totalPlays)} plays • peak ${summary.peakHourLabel}",
    ) { photoRect ->
        canvas.drawRect(photoRect, paintFill(Color(0xFF0E121B)))
        val bigMinP = paintText(cw.accent, 68f, tf.display)
        fitTextSize(bigMinP, formatBounzebackNumber(summary.totalMinutes), photoRect.width() - 44f, 68f, 38f)
        canvas.drawText(formatBounzebackNumber(summary.totalMinutes), photoRect.left + 24f, photoRect.top + 88f, bigMinP)
        canvas.drawText("MINUTES IN 2026", photoRect.left + 26f, photoRect.top + 124f, paintText(Color.White.copy(alpha = 0.7f), 22f, tf.mono))
        if (config.showHourlyGraph) {
            drawCanvasHourlyBars(
                canvas = canvas,
                rect = AndroidRectF(photoRect.left + 20f, photoRect.top + 150f, photoRect.right - 20f, photoRect.bottom - 18f),
                hourly = hourly,
                peakIdx = peakIdx,
                barColor = Color.White.copy(alpha = 0.62f),
                peakColor = cw.accent,
                axisColor = Color.White.copy(alpha = 0.5f),
                tf = tf,
                showAxisLabels = false,
            )
        } else {
            canvas.drawText("${summary.uniqueArtists} ARTISTS", photoRect.left + 26f, photoRect.bottom - 52f, paintText(cw.accent2, 34f, tf.display))
        }
    }

    // POLAROID 4 (Bottom-Right): LISTENER ARCHETYPE AURA PRINT
    drawPolaroidCard(
        cx = rightColX - 8f,
        cy = botRowY + (if (compact) 16f else 38f),
        cardW = cardW,
        cardH = cardH,
        angleDeg = -4.2f,
        tapeColor = cw.stamp,
        tag = "SONIC IDENTITY",
        headline = summary.archetypeTitle,
        subLine = if (config.showLosslessAndBpm) {
            "${summary.averageBpm} BPM • ${summary.losslessPercent}% lossless"
        } else {
            "${summary.uniqueArtists} artists • 2026"
        },
    ) { photoRect ->
        val auraGrad = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            shader = AndroidRadialGradient(
                photoRect.centerX(), photoRect.centerY(), photoRect.width() * 0.7f,
                aura.toArgb(),
                blendColor(aura, Color(0xFF0D101B), 0.78f).toArgb(),
                AndroidShader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(photoRect, auraGrad)
        val fg = contrastInkFor(aura)
        canvas.drawCircle(photoRect.centerX(), photoRect.centerY(), photoRect.width() * 0.36f, paintStroke(fg, 4f, 0.35f))
        drawWrappedStaticText(
            canvas = canvas,
            text = summary.archetypeTitle,
            x = photoRect.left + 24f,
            y = photoRect.centerY() - 56f,
            maxWidth = (photoRect.width() - 48f).toInt(),
            maxLines = 3,
            color = fg,
            textSize = 36f,
            typeface = tf.display,
            alignment = Layout.Alignment.ALIGN_CENTER,
        )
    }

    // Center-floating Tilted "2026 ARCHIVE ★" Rubber Ink Stamp
    val stW = 344f
    val stH = 74f
    val stRect = AndroidRectF(w * 0.5f - stW * 0.5f, h * 0.50f - stH * 0.5f, w * 0.5f + stW * 0.5f, h * 0.50f + stH * 0.5f)
    canvas.save()
    canvas.rotate(-9f, stRect.centerX(), stRect.centerY())
    canvas.drawRoundRect(stRect, 14f, 14f, paintFill(cw.backdrop, 0.86f))
    canvas.drawRoundRect(stRect, 14f, 14f, paintStroke(cw.stamp, 7f))
    canvas.drawText("2026 ARCHIVE ★", stRect.centerX(), stRect.centerY() + 12f, paintText(cw.stamp, 32f, tf.mono, AndroidPaint.Align.CENTER))
    canvas.restore()

    // Studio Desk Bottom Colophon
    canvas.drawText("SX-70 INSTANT PRINT COLLAGE  •  1080PX ARCHIVE", 58f, h - 40f, paintText(cw.inkMuted, 22f, tf.mono))
    canvas.drawText("BOUNZE! STUDIO", w - 58f, h - 40f, paintText(cw.accent, 24f, tf.mono, AndroidPaint.Align.RIGHT))
}

// =================================================================================================
// HD PNG GALLERY SAVER (MEDIASTORE API 29+ PICTURES/BOUNZE + LEGACY FALLBACK) & FILEPROVIDER SHARE
// =================================================================================================

/**
 * Saves the rendered 1080px PNG to `Pictures/BOUNZE` using `MediaStore` on Android 10+ (API 29+)
 * or `Environment.DIRECTORY_PICTURES/BOUNZE` with MediaScanner on API 26–28.
 */
suspend fun saveBounzebackPosterToGallery(
    context: Context,
    bitmap: Bitmap,
    config: BounzebackPosterConfig,
): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
        val fileName = "BOUNZEBACK26_${config.style.code}_${config.aspect.widthPx}x${config.aspect.heightPx}_${System.currentTimeMillis()}.png"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/BOUNZE")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Could not create MediaStore gallery entry")
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                        error("PNG compression failed")
                    }
                } ?: error("Could not open gallery output stream")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            } catch (t: Throwable) {
                resolver.delete(uri, null, null)
                throw t
            }
            fileName
        } else {
            @Suppress("DEPRECATION")
            val publicPictures = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
            val targetDir = File(publicPictures, "BOUNZE").let { dir ->
                if (dir.exists() || dir.mkdirs()) dir
                else File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir, "BOUNZE").apply { mkdirs() }
            }
            val outFile = File(targetDir, fileName)
            FileOutputStream(outFile).use { fos ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)) {
                    error("PNG compression failed")
                }
            }
            MediaScannerConnection.scanFile(context, arrayOf(outFile.absolutePath), arrayOf("image/png"), null)
            fileName
        }
    }
}

/**
 * Exports the rendered 1080px PNG to app cache and launches an Android `Intent.ACTION_SEND` chooser
 * backed by `FileProvider` (`${context.packageName}.fileprovider`).
 */
suspend fun shareBounzebackPoster(
    context: Context,
    bitmap: Bitmap,
    summary: BounzeBounzeback26AnalyticsEngine.Bounzeback26Summary,
    config: BounzebackPosterConfig,
): Result<Unit> = withContext(Dispatchers.IO) {
    runCatching {
        val shareDir = File(context.cacheDir, "bounzeback_shares").apply { mkdirs() }
        // Clean stale cached share exports older than 24h to keep cache lean
        shareDir.listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > 86_400_000L }?.forEach {
            runCatching { it.delete() }
        }
        val outFile = File(shareDir, "bounzeback26_${config.style.code}_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { fos ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)) {
                error("PNG encoding failed")
            }
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile,
        )
        val caption = buildString {
            append("My BOUNZEBACK '26 — ${summary.archetypeTitle}! ")
            append("${formatBounzebackNumber(summary.totalMinutes)} minutes listened, ")
            append("#1 artist: ${summary.topArtistName}.")
        }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, "Share BOUNZEBACK '26 Poster").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        withContext(Dispatchers.Main) {
            context.startActivity(chooser)
        }
    }
}
