package com.example.orng.ui.studio

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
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
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.orng.audio.BounzeSafeBitmap
import com.example.orng.data.TrackEntity
import com.example.orng.lyrics.LrcParser
import com.example.orng.ui.BounzeFullBleedDialog
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

// =========================================================================================
// 1. STUDIO DATA MODELS, TEMPLATES, COLORWAYS & TYPOGRAPHY SYSTEM
// =========================================================================================

enum class LyricShareTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val badgeTag: String,
    val accentHex: Long
) {
    FROSTED_GLASS(
        id = "frosted_glass",
        title = "Frosted Glass",
        subtitle = "Aura Mesh + Editorial Glass",
        badgeTag = "GLASS",
        accentHex = 0xFF7CD4FF
    ),
    VINYL_SLEEVE(
        id = "vinyl_sleeve",
        title = "Vinyl Sleeve",
        subtitle = "33 RPM Wax + Matte Jacket",
        badgeTag = "33 RPM",
        accentHex = 0xFFE8A85A
    ),
    CONCERT_TICKET(
        id = "concert_ticket",
        title = "VIP Ticket",
        subtitle = "Perforated Stub + Foil Crest",
        badgeTag = "ADMIT 1",
        accentHex = 0xFFFFC95C
    ),
    LIQUID_MESH(
        id = "liquid_mesh",
        title = "Liquid Mesh",
        subtitle = "Chromatic Orbs + Luminous Type",
        badgeTag = "AURA",
        accentHex = 0xFFC59BFF
    ),
    SWISS_EDITORIAL(
        id = "swiss_editorial",
        title = "Swiss Press",
        subtitle = "12-Col Grid + Crop Marks",
        badgeTag = "SWISS",
        accentHex = 0xFFFF4D2D
    ),
    POLAROID_PRINT(
        id = "polaroid_print",
        title = "Polaroid 600",
        subtitle = "SX-70 Stock + Gloss Sheen",
        badgeTag = "SX-70",
        accentHex = 0xFFF29D63
    ),
    CASSETTE_JCARD(
        id = "cassette_jcard",
        title = "Cassette J-Card",
        subtitle = "Type IV CrO2 Fold Insert",
        badgeTag = "CrO2",
        accentHex = 0xFFCCFF00
    ),
    OLED_NEON(
        id = "oled_neon",
        title = "OLED Neon",
        subtitle = "Pitch Black + Radiant Halo",
        badgeTag = "OLED",
        accentHex = 0xFF39FF9E
    )
}

enum class LyricShareAspect(
    val id: String,
    val label: String,
    val shortLabel: String,
    val ratio: Float,
    val exportWidth: Int,
    val exportHeight: Int
) {
    STORY_9_16("story_9_16", "9:16 STORY", "9:16", 9f / 16f, 1080, 1920),
    POST_4_5("post_4_5", "4:5 POST", "4:5", 4f / 5f, 1080, 1350),
    SQUARE_1_1("square_1_1", "1:1 SQUARE", "1:1", 1f, 1080, 1080)
}

enum class LyricShareColorway(
    val id: String,
    val label: String,
    val swatchPrimary: Color,
    val swatchSecondary: Color
) {
    ALBUM_AUTO("album_auto", "ALBUM AUTO", Color(0xFF8C72CB), Color(0xFFD0B8F6)),
    MIDNIGHT_INK("midnight_ink", "MIDNIGHT INK", Color(0xFF0E1320), Color(0xFF7CD4FF)),
    EDITORIAL_CREAM("editorial_cream", "EDITORIAL CREAM", Color(0xFFF6F1E5), Color(0xFF1A1917)),
    ACID_VOLT("acid_volt", "ACID VOLT", Color(0xFF111312), Color(0xFFCCFF00)),
    ROSE_QUARTZ("rose_quartz", "ROSE QUARTZ", Color(0xFF281521), Color(0xFFFF88B8)),
    COBALT_PRESS("cobalt_press", "COBALT PRESS", Color(0xFF0F2254), Color(0xFF78B4FF)),
    OBSIDIAN_GOLD("obsidian_gold", "OBSIDIAN GOLD", Color(0xFF12100E), Color(0xFFF5C469))
}

enum class LyricShareTypography(
    val id: String,
    val label: String,
    val sampleGlyph: String
) {
    DISPLAY("display", "DISPLAY", "Aa"),
    SERIF("serif", "SERIF", "Aa"),
    MONO("mono", "MONO", "01"),
    CLEAN("clean", "CLEAN", "Aa")
}

enum class LyricShareAlignment(val id: String, val label: String) {
    LEFT("left", "LEFT"),
    CENTER("center", "CENTER")
}

private enum class StudioControlTab(val label: String) {
    TEMPLATES("STYLE"),
    LYRICS("LYRICS"),
    TWEAK("TWEAK")
}

data class ResolvedSharePalette(
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val cardSurface: Color,
    val cardSurfaceAlt: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val accent: Color,
    val accentAlt: Color,
    val onAccent: Color,
    val border: Color,
    val glow: Color,
    val isDark: Boolean,
    val foilStart: Color,
    val foilMid: Color,
    val foilEnd: Color
)

data class LyricShareRenderState(
    val track: TrackEntity,
    val selectedLines: List<String>,
    val template: LyricShareTemplate = LyricShareTemplate.FROSTED_GLASS,
    val aspect: LyricShareAspect = LyricShareAspect.STORY_9_16,
    val colorway: LyricShareColorway = LyricShareColorway.ALBUM_AUTO,
    val typography: LyricShareTypography = LyricShareTypography.DISPLAY,
    val alignment: LyricShareAlignment = LyricShareAlignment.LEFT,
    val showAlbumArt: Boolean = true,
    val showHiResSpec: Boolean = true,
    val showBounzeStamp: Boolean = true
)

data class ShareableLyricCandidate(
    val index: Int,
    val text: String,
    val timestampLabel: String,
    val sectionLabel: String = ""
)

// =========================================================================================
// 2. COLOR MATH, CONTRAST GUARD & DETERMINISTIC PRINT METADATA HELPERS
// =========================================================================================

private fun parseSafeHexColor(hex: String?, fallback: Color): Color {
    if (hex.isNullOrBlank()) return fallback
    return runCatching {
        val cleaned = if (hex.startsWith("#")) hex else "#$hex"
        Color(AndroidColor.parseColor(cleaned))
    }.getOrDefault(fallback)
}

private fun blendColor(a: Color, b: Color, fraction: Float): Color {
    val t = fraction.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * t,
        green = a.green + (b.green - a.green) * t,
        blue = a.blue + (b.blue - a.blue) * t,
        alpha = a.alpha + (b.alpha - a.alpha) * t
    )
}

private fun shiftBrightness(color: Color, factor: Float): Color {
    return if (factor >= 1f) {
        blendColor(color, Color.White, ((factor - 1f) * 0.65f).coerceIn(0f, 0.85f))
    } else {
        blendColor(color, Color.Black, (1f - factor).coerceIn(0f, 0.92f))
    }
}

private fun contrastRatio(a: Color, b: Color): Float {
    val l1 = max(a.luminance(), b.luminance())
    val l2 = min(a.luminance(), b.luminance())
    return (l1 + 0.05f) / (l2 + 0.05f)
}

private fun ensureReadableInk(preferred: Color, surface: Color, minRatio: Float = 4.6f): Color {
    if (contrastRatio(preferred, surface) >= minRatio) return preferred
    val lightInk = Color(0xFFF7F7FA)
    val darkInk = Color(0xFF101114)
    return if (contrastRatio(lightInk, surface) >= contrastRatio(darkInk, surface)) lightInk else darkInk
}

fun resolveSharePalette(
    colorway: LyricShareColorway,
    track: TrackEntity,
    template: LyricShareTemplate
): ResolvedSharePalette {
    val seed = parseSafeHexColor(track.artSeedColorHex, Color(0xFF8C72CB))
    val seedAccent = parseSafeHexColor(track.artAccentColorHex, Color(0xFF56C2FF))

    val base = when (colorway) {
        LyricShareColorway.ALBUM_AUTO -> {
            val deepBg = blendColor(shiftBrightness(seed, 0.20f), Color(0xFF0A0C12), 0.45f)
            val midBg = blendColor(shiftBrightness(seedAccent, 0.34f), Color(0xFF121622), 0.35f)
            val botBg = blendColor(shiftBrightness(seed, 0.14f), Color(0xFF07080D), 0.55f)
            val cardSurf = blendColor(deepBg, Color(0xFF1A1E2A), 0.48f)
            val accentVivid = if (seedAccent.luminance() < 0.22f) shiftBrightness(seedAccent, 1.55f) else seedAccent
            val accentSecondary = if (seed.luminance() < 0.25f) shiftBrightness(seed, 1.65f) else seed
            val inkMain = ensureReadableInk(Color(0xFFF7F8FC), cardSurf)
            ResolvedSharePalette(
                bgTop = deepBg,
                bgMid = midBg,
                bgBottom = botBg,
                cardSurface = cardSurf,
                cardSurfaceAlt = blendColor(cardSurf, Color.White, 0.07f),
                inkPrimary = inkMain,
                inkSecondary = inkMain.copy(alpha = 0.80f),
                inkMuted = inkMain.copy(alpha = 0.56f),
                accent = accentVivid,
                accentAlt = accentSecondary,
                onAccent = ensureReadableInk(Color(0xFF0D0E12), accentVivid, 4.5f),
                border = Color.White.copy(alpha = 0.20f),
                glow = accentVivid,
                isDark = true,
                foilStart = Color(0xFFFDE7A9),
                foilMid = blendColor(Color(0xFFFFFFFF), accentVivid, 0.28f),
                foilEnd = Color(0xFFD2A451)
            )
        }
        LyricShareColorway.MIDNIGHT_INK -> ResolvedSharePalette(
            bgTop = Color(0xFF090D18),
            bgMid = Color(0xFF131D35),
            bgBottom = Color(0xFF060911),
            cardSurface = Color(0xFF111829),
            cardSurfaceAlt = Color(0xFF1A243C),
            inkPrimary = Color(0xFFF2F6FF),
            inkSecondary = Color(0xFFC9D6EE),
            inkMuted = Color(0xFF8C9BB8),
            accent = Color(0xFF7CD4FF),
            accentAlt = Color(0xFF6B8BFF),
            onAccent = Color(0xFF09111E),
            border = Color(0xFF7CD4FF).copy(alpha = 0.28f),
            glow = Color(0xFF4FB8FF),
            isDark = true,
            foilStart = Color(0xFFD5EEFF),
            foilMid = Color(0xFFFFFFFF),
            foilEnd = Color(0xFF7EA9D6)
        )
        LyricShareColorway.EDITORIAL_CREAM -> ResolvedSharePalette(
            bgTop = Color(0xFFF4EFE3),
            bgMid = Color(0xFFECE4D2),
            bgBottom = Color(0xFFE3D8C2),
            cardSurface = Color(0xFFFAF6EC),
            cardSurfaceAlt = Color(0xFFF0E8D7),
            inkPrimary = Color(0xFF141311),
            inkSecondary = Color(0xFF33302B),
            inkMuted = Color(0xFF6A6358),
            accent = Color(0xFFD94A27),
            accentAlt = Color(0xFF1B4F72),
            onAccent = Color(0xFFFFFBF5),
            border = Color(0xFF181613).copy(alpha = 0.18f),
            glow = Color(0xFFD94A27),
            isDark = false,
            foilStart = Color(0xFFE6C27A),
            foilMid = Color(0xFFFFF1CE),
            foilEnd = Color(0xFFC29545)
        )
        LyricShareColorway.ACID_VOLT -> ResolvedSharePalette(
            bgTop = Color(0xFF0D100D),
            bgMid = Color(0xFF182214),
            bgBottom = Color(0xFF080A08),
            cardSurface = Color(0xFF141813),
            cardSurfaceAlt = Color(0xFF1E241C),
            inkPrimary = Color(0xFFF5F9EE),
            inkSecondary = Color(0xFFD3DFC5),
            inkMuted = Color(0xFF93A384),
            accent = Color(0xFFCCFF00),
            accentAlt = Color(0xFF5CFFB2),
            onAccent = Color(0xFF0E120A),
            border = Color(0xFFCCFF00).copy(alpha = 0.34f),
            glow = Color(0xFFCCFF00),
            isDark = true,
            foilStart = Color(0xFFE6FF80),
            foilMid = Color(0xFFFFFFFF),
            foilEnd = Color(0xFF99CC00)
        )
        LyricShareColorway.ROSE_QUARTZ -> ResolvedSharePalette(
            bgTop = Color(0xFF1E0F1A),
            bgMid = Color(0xFF3A1A30),
            bgBottom = Color(0xFF130810),
            cardSurface = Color(0xFF281422),
            cardSurfaceAlt = Color(0xFF361C2E),
            inkPrimary = Color(0xFFFFF2F7),
            inkSecondary = Color(0xFFF0C6D9),
            inkMuted = Color(0xFFC08CA5),
            accent = Color(0xFFFF82B8),
            accentAlt = Color(0xFFFFC196),
            onAccent = Color(0xFF220A16),
            border = Color(0xFFFF82B8).copy(alpha = 0.30f),
            glow = Color(0xFFFF66A8),
            isDark = true,
            foilStart = Color(0xFFFFD3E5),
            foilMid = Color(0xFFFFF8FA),
            foilEnd = Color(0xFFD987A8)
        )
        LyricShareColorway.COBALT_PRESS -> ResolvedSharePalette(
            bgTop = Color(0xFF0B1A42),
            bgMid = Color(0xFF153075),
            bgBottom = Color(0xFF08122E),
            cardSurface = Color(0xFF102354),
            cardSurfaceAlt = Color(0xFF18306E),
            inkPrimary = Color(0xFFF5F8FF),
            inkSecondary = Color(0xFFCADBFF),
            inkMuted = Color(0xFF8EA9DE),
            accent = Color(0xFFFFD452),
            accentAlt = Color(0xFF66B2FF),
            onAccent = Color(0xFF101933),
            border = Color(0xFF85B8FF).copy(alpha = 0.32f),
            glow = Color(0xFF5AA8FF),
            isDark = true,
            foilStart = Color(0xFFFFE594),
            foilMid = Color(0xFFFFFFFF),
            foilEnd = Color(0xFFD4A237)
        )
        LyricShareColorway.OBSIDIAN_GOLD -> ResolvedSharePalette(
            bgTop = Color(0xFF0D0B09),
            bgMid = Color(0xFF211A12),
            bgBottom = Color(0xFF070605),
            cardSurface = Color(0xFF161310),
            cardSurfaceAlt = Color(0xFF221D17),
            inkPrimary = Color(0xFFFFF8EB),
            inkSecondary = Color(0xFFE6D6B8),
            inkMuted = Color(0xFFA89779),
            accent = Color(0xFFF5C469),
            accentAlt = Color(0xFFFFE1A3),
            onAccent = Color(0xFF17120A),
            border = Color(0xFFF5C469).copy(alpha = 0.34f),
            glow = Color(0xFFE8B04A),
            isDark = true,
            foilStart = Color(0xFFFFE4A3),
            foilMid = Color(0xFFFFF8E2),
            foilEnd = Color(0xFFB88428)
        )
    }

    // Template-specific physical stock overrides while respecting the chosen colorway accent!
    return when (template) {
        LyricShareTemplate.OLED_NEON -> base.copy(
            bgTop = Color(0xFF05060A),
            bgMid = Color(0xFF05060A),
            bgBottom = Color(0xFF05060A),
            cardSurface = Color(0xFF080A10),
            cardSurfaceAlt = Color(0xFF0F131E),
            inkPrimary = Color(0xFFF7FAFF),
            inkSecondary = Color(0xFFD0DCF0),
            inkMuted = Color(0xFF8B99B5),
            accent = if (base.accent.luminance() < 0.28f) shiftBrightness(base.accent, 1.65f) else base.accent,
            glow = if (base.glow.luminance() < 0.25f) shiftBrightness(base.glow, 1.65f) else base.glow,
            isDark = true
        )
        LyricShareTemplate.SWISS_EDITORIAL -> {
            if (colorway == LyricShareColorway.EDITORIAL_CREAM || colorway == LyricShareColorway.ALBUM_AUTO) {
                val paper = Color(0xFFF5F1E8)
                val swissAccent = if (colorway == LyricShareColorway.EDITORIAL_CREAM) Color(0xFFE03A24) else {
                    if (base.accent.luminance() > 0.65f) shiftBrightness(base.accent, 0.55f) else base.accent
                }
                base.copy(
                    bgTop = paper,
                    bgMid = Color(0xFFEFEAE0),
                    bgBottom = Color(0xFFE9E2D4),
                    cardSurface = Color(0xFFFAF7F0),
                    cardSurfaceAlt = Color(0xFFEDE7DA),
                    inkPrimary = Color(0xFF111110),
                    inkSecondary = Color(0xFF2D2C29),
                    inkMuted = Color(0xFF66625B),
                    accent = swissAccent,
                    onAccent = ensureReadableInk(Color.White, swissAccent),
                    border = Color(0xFF111110).copy(alpha = 0.22f),
                    isDark = false
                )
            } else base
        }
        else -> base
    }
}

private fun formatTimestampMmSs(ms: Long): String {
    if (ms <= 0L) return "--:--"
    val totalSec = ms / 1000L
    val m = totalSec / 60L
    val s = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", m, s)
}

internal fun extractShareableLyricCandidates(
    rawLyrics: String,
    track: TrackEntity
): List<ShareableLyricCandidate> {
    val parsed = runCatching { LrcParser.parse(rawLyrics) }.getOrNull()
    val fromParsed = parsed?.lines
        ?.filter { !it.isInstrumental && it.text.isNotBlank() }
        ?.mapIndexed { idx, line ->
            val cleaned = line.text
                .split(" ||| ")
                .firstOrNull()
                ?.trim()
                .orEmpty()
            ShareableLyricCandidate(
                index = idx,
                text = cleaned,
                timestampLabel = if (parsed.isSynced) formatTimestampMmSs(line.timestampMs) else String.format(Locale.US, "%02d", idx + 1),
                sectionLabel = line.sectionLabel
            )
        }
        ?.filter { it.text.isNotBlank() }
        .orEmpty()

    if (fromParsed.isNotEmpty()) return fromParsed

    val rawSplit = rawLyrics
        .lines()
        .map { it.replace(Regex("^\\[[^\\]]+]\\s*"), "").trim() }
        .filter { it.isNotBlank() && !it.startsWith("[") }
        .mapIndexed { idx, text ->
            ShareableLyricCandidate(
                index = idx,
                text = text,
                timestampLabel = String.format(Locale.US, "%02d", idx + 1)
            )
        }

    if (rawSplit.isNotEmpty()) return rawSplit

    // Graceful studio fallback when a track has no embedded/online lyrics yet
    val fallbackLines = listOf(
        "Turn the volume up until the room starts glowing,",
        "Every bassline echoes through the midnight air.",
        "\"${track.title.ifBlank { "Untitled Track" }}\" — ${track.artist.ifBlank { "Unknown Artist" }}",
        "Pressed in full fidelity · ${formatHiResSpec(track)}"
    )
    return fallbackLines.mapIndexed { idx, text ->
        ShareableLyricCandidate(
            index = idx,
            text = text,
            timestampLabel = String.format(Locale.US, "%02d", idx + 1)
        )
    }
}

internal fun detectChorusSelectionIndices(candidates: List<ShareableLyricCandidate>): List<Int> {
    if (candidates.isEmpty()) return emptyList()
    if (candidates.size <= 4) return candidates.indices.toList()

    // 1. Check explicit section labels first (e.g. "Chorus", "Hook")
    val chorusLabeled = candidates.indexOfFirst {
        it.sectionLabel.contains("chorus", ignoreCase = true) ||
            it.sectionLabel.contains("hook", ignoreCase = true)
    }
    if (chorusLabeled >= 0) {
        return (chorusLabeled until min(candidates.size, chorusLabeled + 4)).toList()
    }

    // 2. Detect repeated hook lines (strongest indicator of a chorus)
    val freq = mutableMapOf<String, MutableList<Int>>()
    candidates.forEachIndexed { idx, cand ->
        val norm = cand.text.lowercase(Locale.US).replace(Regex("[^a-z0-9 ]"), "").trim()
        if (norm.length >= 8) {
            freq.getOrPut(norm) { mutableListOf() }.add(idx)
        }
    }
    val bestRepeatStart = freq.values
        .filter { it.size >= 2 }
        .maxByOrNull { it.size }
        ?.firstOrNull()

    if (bestRepeatStart != null) {
        return (bestRepeatStart until min(candidates.size, bestRepeatStart + 4)).toList()
    }

    // 3. Fallback to golden-ratio mid-song hook window (~32% in)
    val start = (candidates.size * 0.30f).roundToInt().coerceIn(0, max(0, candidates.size - 4))
    return (start until min(candidates.size, start + 4)).toList()
}

internal fun formatHiResSpec(track: TrackEntity): String {
    val codec = track.codec.ifBlank { "FLAC" }.uppercase(Locale.US)
    val bits = if (track.bitDepth > 0) "${track.bitDepth}-BIT" else "24-BIT"
    val khz = if (track.sampleRateHz > 0) {
        val k = track.sampleRateHz / 1000f
        if (k % 1f == 0f) "${k.toInt()}kHz" else String.format(Locale.US, "%.1fkHz", k)
    } else "48kHz"
    return "$codec · $bits · $khz"
}

internal fun formatDurationShort(ms: Long): String {
    if (ms <= 0L) return "03:42"
    val totalSec = ms / 1000L
    return String.format(Locale.US, "%02d:%02d", totalSec / 60L, totalSec % 60L)
}

internal fun deriveCatalogCode(track: TrackEntity): String {
    val hash = abs((track.id + track.title + track.artist).hashCode())
    val num = (hash % 899) + 100
    val side = if (track.trackNumber % 2 == 1) "A" else "B"
    return "BNZ-$num-$side"
}

internal fun deriveTicketSectionRowSeat(track: TrackEntity): Triple<String, String, String> {
    val sections = listOf("VIP-A", "FLR-1", "BOX-7", "PIT-A", "STD-3")
    val hash = abs((track.id + track.title).hashCode())
    val sec = sections[hash % sections.size]
    val rowChar = ('A'.code + ((track.trackNumber.coerceAtLeast(1) - 1) % 14)).toChar()
    val seatNum = ((track.bpm.coerceIn(60, 190) % 42) + 1).toString().padStart(2, '0')
    return Triple(sec, "ROW $rowChar", "SEAT $seatNum")
}

internal fun deriveBarcodeModules(track: TrackEntity, count: Int = 44): List<Float> {
    var seed = abs((track.id + track.title + track.isrc + track.bpm).hashCode()).toLong()
    if (seed == 0L) seed = 48151623L
    val modules = ArrayList<Float>(count)
    for (i in 0 until count) {
        seed = (seed * 1664525L + 1013904223L) and 0x7FFFFFFFL
        val w = when {
            i == 0 || i == 1 || i == count - 1 || i == count - 2 -> 1.6f
            (seed % 5L) == 0L -> 2.4f
            (seed % 3L) == 0L -> 1.5f
            else -> 0.85f
        }
        modules.add(w)
    }
    return modules
}

internal fun derivePolaroidDateStamp(track: TrackEntity): String {
    if (track.releaseDate.isNotBlank() && track.releaseDate.length >= 4) {
        return track.releaseDate.take(10).replace("-", " '")
    }
    val year = if (track.year in 1950..2035) track.year else 2026
    val day = ((abs(track.title.hashCode()) % 28) + 1).toString().padStart(2, '0')
    val month = ((abs(track.artist.hashCode()) % 12) + 1).toString().padStart(2, '0')
    return "'${(year % 100).toString().padStart(2, '0')} $month $day"
}

private fun composeFontFor(typography: LyricShareTypography): FontFamily = when (typography) {
    LyricShareTypography.DISPLAY -> FontFamily.SansSerif
    LyricShareTypography.SERIF -> FontFamily.Serif
    LyricShareTypography.MONO -> FontFamily.Monospace
    LyricShareTypography.CLEAN -> FontFamily.SansSerif
}

private fun composeWeightFor(typography: LyricShareTypography): FontWeight = when (typography) {
    LyricShareTypography.DISPLAY -> FontWeight.Black
    LyricShareTypography.SERIF -> FontWeight.Bold
    LyricShareTypography.MONO -> FontWeight.Bold
    LyricShareTypography.CLEAN -> FontWeight.SemiBold
}

// =========================================================================================
// 3. PUBLIC COMPOSABLE ENTRY POINT: BOUNZE PHOTOREAL LYRIC SHARE STUDIO DIALOG
// =========================================================================================

@Composable
fun BounzePhotorealLyricShareDialog(
    track: TrackEntity,
    rawLyrics: String,
    initialHighlightLine: String = "",
    onToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val palette = tokens.palette
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    val candidates = remember(rawLyrics, track.id) {
        extractShareableLyricCandidates(rawLyrics, track)
    }

    val selectedIndices = remember(rawLyrics, track.id, initialHighlightLine) {
        val list = mutableStateListOf<Int>()
        val trimmedInit = initialHighlightLine.trim()
        if (trimmedInit.isNotEmpty()) {
            val matchIdx = candidates.indexOfFirst {
                it.text.equals(trimmedInit, ignoreCase = true) ||
                    it.text.contains(trimmedInit, ignoreCase = true)
            }
            if (matchIdx >= 0) {
                val start = max(0, matchIdx)
                val end = min(candidates.size, start + 3)
                for (i in start until end) list.add(i)
            }
        }
        if (list.isEmpty()) {
            val chorus = detectChorusSelectionIndices(candidates)
            list.addAll(chorus.take(4))
        }
        list
    }

    var selectedTemplate by remember { mutableStateOf(LyricShareTemplate.FROSTED_GLASS) }
    var selectedAspect by remember { mutableStateOf(LyricShareAspect.STORY_9_16) }
    var selectedColorway by remember { mutableStateOf(LyricShareColorway.ALBUM_AUTO) }
    var selectedTypography by remember { mutableStateOf(LyricShareTypography.DISPLAY) }
    var selectedAlignment by remember { mutableStateOf(LyricShareAlignment.LEFT) }
    var showAlbumArt by remember { mutableStateOf(true) }
    var showHiResSpec by remember { mutableStateOf(true) }
    var showBounzeStamp by remember { mutableStateOf(true) }
    var activePortraitTab by remember { mutableStateOf(StudioControlTab.TEMPLATES) }
    var isExporting by remember { mutableStateOf(false) }
    var exportingActionLabel by remember { mutableStateOf("") }

    // Interactive tactile card tilt when dragging the live preview stage
    var rawDragTilt by remember { mutableFloatStateOf(0f) }
    val animatedTilt by animateFloatAsState(
        targetValue = rawDragTilt,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "cardTilt"
    )

    val orderedSelectedLines = remember(selectedIndices.toList(), candidates) {
        val resolved = selectedIndices
            .distinct()
            .sorted()
            .mapNotNull { idx -> candidates.getOrNull(idx)?.text }
            .filter { it.isNotBlank() }
        if (resolved.isNotEmpty()) resolved else listOf(
            candidates.firstOrNull()?.text ?: track.title.ifBlank { "BOUNZE! Studio" }
        )
    }

    val renderState = remember(
        track,
        orderedSelectedLines,
        selectedTemplate,
        selectedAspect,
        selectedColorway,
        selectedTypography,
        selectedAlignment,
        showAlbumArt,
        showHiResSpec,
        showBounzeStamp
    ) {
        LyricShareRenderState(
            track = track,
            selectedLines = orderedSelectedLines,
            template = selectedTemplate,
            aspect = selectedAspect,
            colorway = selectedColorway,
            typography = selectedTypography,
            alignment = selectedAlignment,
            showAlbumArt = showAlbumArt,
            showHiResSpec = showHiResSpec,
            showBounzeStamp = showBounzeStamp
        )
    }

    val resolvedCardPalette = remember(selectedColorway, track, selectedTemplate) {
        resolveSharePalette(selectedColorway, track, selectedTemplate)
    }

    fun performHaptic(type: Int = HapticFeedbackConstants.CLOCK_TICK) {
        runCatching { view.performHapticFeedback(type) }
    }

    fun toggleLineSelection(idx: Int) {
        if (selectedIndices.contains(idx)) {
            if (selectedIndices.size > 1) {
                selectedIndices.remove(idx)
                performHaptic()
            } else {
                onToast("Keep at least 1 lyric line selected")
            }
        } else {
            if (selectedIndices.size >= 6) {
                onToast("Maximum 6 lines per studio card")
            } else {
                selectedIndices.add(idx)
                performHaptic()
            }
        }
    }

    fun randomizeStudioLook() {
        performHaptic(HapticFeedbackConstants.CONTEXT_CLICK)
        val templates = LyricShareTemplate.entries
        val colorways = LyricShareColorway.entries
        val typos = LyricShareTypography.entries
        val nextT = templates[(templates.indexOf(selectedTemplate) + 1 + (System.nanoTime().toInt() and 3)) % templates.size]
        val nextC = colorways[(colorways.indexOf(selectedColorway) + 1 + ((System.nanoTime() shr 4).toInt() and 2)) % colorways.size]
        val nextF = typos[(typos.indexOf(selectedTypography) + 1) % typos.size]
        selectedTemplate = nextT
        selectedColorway = nextC
        selectedTypography = nextF
    }

    fun triggerExport(mode: String) {
        if (isExporting) return
        performHaptic(HapticFeedbackConstants.CONTEXT_CLICK)
        isExporting = true
        exportingActionLabel = when (mode) {
            "save" -> "Rendering 1080p PNG..."
            "story" -> "Preparing Story..."
            else -> "Preparing Share..."
        }
        scope.launch {
            val resultMsg = withContext(Dispatchers.IO) {
                val bmp = runCatching {
                    renderLyricShareCardBitmap(context, renderState)
                }.getOrNull() ?: return@withContext "Failed to render lyric card"

                try {
                    when (mode) {
                        "save" -> {
                            val saved = saveLyricCardToGallery(context, bmp, track)
                            saved.fold(
                                onSuccess = { name -> "Saved $name to Pictures/BOUNZE" },
                                onFailure = { err -> "Save failed: ${err.localizedMessage ?: "Storage error"}" }
                            )
                        }
                        "share" -> {
                            val uriRes = writeLyricCardToCacheUri(context, bmp, track)
                            uriRes.fold(
                                onSuccess = { uri ->
                                    withContext(Dispatchers.Main) {
                                        launchStandardImageShare(context, uri, track)
                                    }
                                    "Opening share sheet..."
                                },
                                onFailure = { err -> "Share failed: ${err.localizedMessage ?: "Cache error"}" }
                            )
                        }
                        "story" -> {
                            val uriRes = writeLyricCardToCacheUri(context, bmp, track)
                            uriRes.fold(
                                onSuccess = { uri ->
                                    val openedIg = withContext(Dispatchers.Main) {
                                        launchInstagramStoryShare(context, uri, track)
                                    }
                                    if (openedIg) {
                                        "Opening Instagram Story..."
                                    } else {
                                        withContext(Dispatchers.Main) {
                                            launchStandardImageShare(context, uri, track)
                                        }
                                        "Instagram not detected — opened Share Sheet"
                                    }
                                },
                                onFailure = { err -> "Story export failed: ${err.localizedMessage ?: "Cache error"}" }
                            )
                        }
                        else -> "Done"
                    }
                } finally {
                    if (!bmp.isRecycled) bmp.recycle()
                }
            }
            isExporting = false
            exportingActionLabel = ""
            onToast(resultMsg)
        }
    }

    val studioBg = if (palette.isDark) Color(0xFF0A0B0F) else Color(0xFFF3EFE6)
    val studioSurface = if (palette.isDark) Color(0xFF14161E) else Color(0xFFFFFCF6)
    val studioSurface2 = if (palette.isDark) Color(0xFF1D202C) else Color(0xFFECE6D9)
    val studioInk = ensureReadableInk(palette.ink, studioBg, 5.0f)
    val studioInkMuted = studioInk.copy(alpha = 0.62f)
    val studioBorder = if (palette.isDark) Color.White.copy(alpha = 0.11f) else Color.Black.copy(alpha = 0.12f)
    val studioAccent = palette.accent

    BounzeFullBleedDialog(
        onDismissRequest = onDismiss,
        lightStatusBarIcons = !palette.isDark,
        dismissOnClickOutside = false
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(studioBg)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // ---- TOP STUDIO HEADER BAR ----
                StudioTopHeaderBar(
                    track = track,
                    template = selectedTemplate,
                    aspect = selectedAspect,
                    studioSurface = studioSurface,
                    studioInk = studioInk,
                    studioInkMuted = studioInkMuted,
                    studioBorder = studioBorder,
                    studioAccent = studioAccent,
                    onRandomize = ::randomizeStudioLook,
                    onDismiss = onDismiss
                )

                // ---- RESPONSIVE BODY: 2-PANE TABLET/LANDSCAPE vs PORTRAIT ----
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val isWideTwoPane = maxWidth >= 700.dp

                    if (isWideTwoPane) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            // LEFT PANE: Live Preview Stage + Aspect Ratio Switcher
                            Column(
                                modifier = Modifier
                                    .weight(0.48f)
                                    .fillMaxHeight(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                AspectRatioPillRow(
                                    selected = selectedAspect,
                                    surface = studioSurface,
                                    ink = studioInk,
                                    accent = studioAccent,
                                    border = studioBorder,
                                    onSelect = {
                                        performHaptic()
                                        selectedAspect = it
                                    }
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    InteractivePreviewStage(
                                        state = renderState,
                                        resolvedPalette = resolvedCardPalette,
                                        tiltDegrees = animatedTilt,
                                        onDragDelta = { dx ->
                                            rawDragTilt = (rawDragTilt + dx * 0.06f).coerceIn(-10f, 10f)
                                        },
                                        onDragEnd = { rawDragTilt = 0f },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Text(
                                    text = "${selectedAspect.exportWidth} × ${selectedAspect.exportHeight} px · High-DPI PNG · Drag card to inspect",
                                    color = studioInkMuted,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    softWrap = false,
                                )
                            }

                            // RIGHT PANE: Full Scrollable Studio Controls + Lyric Picker
                            Column(
                                modifier = Modifier
                                    .weight(0.52f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(studioSurface)
                                    .border(1.dp, studioBorder, RoundedCornerShape(20.dp))
                                    .verticalScroll(rememberScrollState())
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                TemplatePickerSection(
                                    selected = selectedTemplate,
                                    surface = studioSurface2,
                                    ink = studioInk,
                                    muted = studioInkMuted,
                                    accent = studioAccent,
                                    border = studioBorder,
                                    onSelect = {
                                        performHaptic()
                                        selectedTemplate = it
                                    }
                                )

                                ColorwayPickerSection(
                                    selected = selectedColorway,
                                    track = track,
                                    surface = studioSurface2,
                                    ink = studioInk,
                                    muted = studioInkMuted,
                                    accent = studioAccent,
                                    border = studioBorder,
                                    onSelect = {
                                        performHaptic()
                                        selectedColorway = it
                                    }
                                )

                                TypographyAndTogglesSection(
                                    typography = selectedTypography,
                                    alignment = selectedAlignment,
                                    showAlbumArt = showAlbumArt,
                                    showHiResSpec = showHiResSpec,
                                    showBounzeStamp = showBounzeStamp,
                                    surface = studioSurface2,
                                    ink = studioInk,
                                    muted = studioInkMuted,
                                    accent = studioAccent,
                                    border = studioBorder,
                                    onTypography = { performHaptic(); selectedTypography = it },
                                    onAlignment = { performHaptic(); selectedAlignment = it },
                                    onToggleArt = { performHaptic(); showAlbumArt = !showAlbumArt },
                                    onToggleSpec = { performHaptic(); showHiResSpec = !showHiResSpec },
                                    onToggleStamp = { performHaptic(); showBounzeStamp = !showBounzeStamp }
                                )

                                LyricLineSelectorSection(
                                    candidates = candidates,
                                    selectedIndices = selectedIndices,
                                    surface = studioSurface2,
                                    ink = studioInk,
                                    muted = studioInkMuted,
                                    accent = studioAccent,
                                    border = studioBorder,
                                    maxListHeight = 250.dp,
                                    onToggleLine = ::toggleLineSelection,
                                    onSelectChorus = {
                                        performHaptic(HapticFeedbackConstants.CONTEXT_CLICK)
                                        selectedIndices.clear()
                                        selectedIndices.addAll(detectChorusSelectionIndices(candidates).take(4))
                                        onToast("Selected chorus lines")
                                    },
                                    onSelectNext4 = {
                                        performHaptic()
                                        val last = selectedIndices.maxOrNull() ?: -1
                                        val nextStart = if (last + 1 >= candidates.size) 0 else last + 1
                                        selectedIndices.clear()
                                        for (i in nextStart until min(candidates.size, nextStart + 4)) {
                                            selectedIndices.add(i)
                                        }
                                    },
                                    onClearToFirst = {
                                        performHaptic()
                                        selectedIndices.clear()
                                        if (candidates.isNotEmpty()) selectedIndices.add(0)
                                    }
                                )
                            }
                        }
                    } else {
                        // PORTRAIT LAYOUT: Generous Live Stage + Compact Tabbed Studio Drawer
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Top Aspect Selector + Preview Stage
                            Box(
                                modifier = Modifier
                                    .weight(0.54f)
                                    .fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    AspectRatioPillRow(
                                        selected = selectedAspect,
                                        surface = studioSurface,
                                        ink = studioInk,
                                        accent = studioAccent,
                                        border = studioBorder,
                                        onSelect = {
                                            performHaptic()
                                            selectedAspect = it
                                        }
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        InteractivePreviewStage(
                                            state = renderState,
                                            resolvedPalette = resolvedCardPalette,
                                            tiltDegrees = animatedTilt,
                                            onDragDelta = { dx ->
                                                rawDragTilt = (rawDragTilt + dx * 0.06f).coerceIn(-10f, 10f)
                                            },
                                            onDragEnd = { rawDragTilt = 0f },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            }

                            // Studio Drawer Tabs + Content
                            Column(
                                modifier = Modifier
                                    .weight(0.46f)
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(studioSurface)
                                    .border(1.dp, studioBorder, RoundedCornerShape(18.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                // Tab Pill Strip
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(studioSurface2)
                                        .padding(3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    StudioControlTab.entries.forEach { tab ->
                                        val isActive = tab == activePortraitTab
                                        val tabBg by animateColorAsState(
                                            targetValue = if (isActive) studioAccent else Color.Transparent,
                                            animationSpec = tween(180),
                                            label = "tabBg"
                                        )
                                        val tabInk = if (isActive) {
                                            ensureReadableInk(Color(0xFF101114), studioAccent, 4.5f)
                                        } else studioInkMuted
                                        val countSuffix = if (tab == StudioControlTab.LYRICS) {
                                            " (${selectedIndices.size})"
                                        } else ""

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(tabBg)
                                                .clickable {
                                                    performHaptic()
                                                    activePortraitTab = tab
                                                }
                                                .padding(vertical = 7.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${tab.label}$countSuffix",
                                                color = tabInk,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = 0.6.sp,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(10.dp))

                                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    when (activePortraitTab) {
                                        StudioControlTab.TEMPLATES -> {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .verticalScroll(rememberScrollState()),
                                                verticalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                TemplatePickerSection(
                                                    selected = selectedTemplate,
                                                    surface = studioSurface2,
                                                    ink = studioInk,
                                                    muted = studioInkMuted,
                                                    accent = studioAccent,
                                                    border = studioBorder,
                                                    onSelect = {
                                                        performHaptic()
                                                        selectedTemplate = it
                                                    }
                                                )
                                                ColorwayPickerSection(
                                                    selected = selectedColorway,
                                                    track = track,
                                                    surface = studioSurface2,
                                                    ink = studioInk,
                                                    muted = studioInkMuted,
                                                    accent = studioAccent,
                                                    border = studioBorder,
                                                    onSelect = {
                                                        performHaptic()
                                                        selectedColorway = it
                                                    }
                                                )
                                            }
                                        }
                                        StudioControlTab.LYRICS -> {
                                            LyricLineSelectorSection(
                                                candidates = candidates,
                                                selectedIndices = selectedIndices,
                                                surface = studioSurface2,
                                                ink = studioInk,
                                                muted = studioInkMuted,
                                                accent = studioAccent,
                                                border = studioBorder,
                                                maxListHeight = 999.dp,
                                                fillAvailable = true,
                                                onToggleLine = ::toggleLineSelection,
                                                onSelectChorus = {
                                                    performHaptic(HapticFeedbackConstants.CONTEXT_CLICK)
                                                    selectedIndices.clear()
                                                    selectedIndices.addAll(detectChorusSelectionIndices(candidates).take(4))
                                                    onToast("Selected chorus lines")
                                                },
                                                onSelectNext4 = {
                                                    performHaptic()
                                                    val last = selectedIndices.maxOrNull() ?: -1
                                                    val nextStart = if (last + 1 >= candidates.size) 0 else last + 1
                                                    selectedIndices.clear()
                                                    for (i in nextStart until min(candidates.size, nextStart + 4)) {
                                                        selectedIndices.add(i)
                                                    }
                                                },
                                                onClearToFirst = {
                                                    performHaptic()
                                                    selectedIndices.clear()
                                                    if (candidates.isNotEmpty()) selectedIndices.add(0)
                                                }
                                            )
                                        }
                                        StudioControlTab.TWEAK -> {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .verticalScroll(rememberScrollState()),
                                                verticalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                TypographyAndTogglesSection(
                                                    typography = selectedTypography,
                                                    alignment = selectedAlignment,
                                                    showAlbumArt = showAlbumArt,
                                                    showHiResSpec = showHiResSpec,
                                                    showBounzeStamp = showBounzeStamp,
                                                    surface = studioSurface2,
                                                    ink = studioInk,
                                                    muted = studioInkMuted,
                                                    accent = studioAccent,
                                                    border = studioBorder,
                                                    onTypography = { performHaptic(); selectedTypography = it },
                                                    onAlignment = { performHaptic(); selectedAlignment = it },
                                                    onToggleArt = { performHaptic(); showAlbumArt = !showAlbumArt },
                                                    onToggleSpec = { performHaptic(); showHiResSpec = !showHiResSpec },
                                                    onToggleStamp = { performHaptic(); showBounzeStamp = !showBounzeStamp }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ---- BOTTOM 3-BUTTON EXPORT ACTION BAR ----
                StudioExportActionBar(
                    isExporting = isExporting,
                    exportingLabel = exportingActionLabel,
                    studioSurface = studioSurface,
                    studioSurface2 = studioSurface2,
                    studioInk = studioInk,
                    studioBorder = studioBorder,
                    studioAccent = studioAccent,
                    onSavePng = { triggerExport("save") },
                    onShareImage = { triggerExport("share") },
                    onInstagramStory = { triggerExport("story") }
                )
            }
        }
    }
}

// =========================================================================================
// 4. STUDIO CHROME & INTERACTIVE CONTROL WIDGETS
// =========================================================================================

@Composable
private fun StudioTopHeaderBar(
    track: TrackEntity,
    template: LyricShareTemplate,
    aspect: LyricShareAspect,
    studioSurface: Color,
    studioInk: Color,
    studioInkMuted: Color,
    studioBorder: Color,
    studioAccent: Color,
    onRandomize: () -> Unit,
    onDismiss: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(studioAccent.copy(alpha = 0.16f))
                    .border(1.dp, studioAccent.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = studioAccent,
                    modifier = Modifier.size(19.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "LYRIC SHARE STUDIO",
                        color = studioInk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.9.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(template.accentHex).copy(alpha = 0.18f))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "${template.badgeTag} · ${aspect.shortLabel}",
                            color = ensureReadableInk(Color(template.accentHex), studioSurface, 3.2f),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
                Text(
                    text = "${track.title.ifBlank { "Untitled" }} — ${track.artist.ifBlank { "Unknown Artist" }}",
                    color = studioInkMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(studioSurface)
                    .border(1.dp, studioBorder, CircleShape)
                    .clickable(onClick = onRandomize),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "Randomize style",
                    tint = studioAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(studioSurface)
                    .border(1.dp, studioBorder, CircleShape)
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close studio",
                    tint = studioInk,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun AspectRatioPillRow(
    selected: LyricShareAspect,
    surface: Color,
    ink: Color,
    accent: Color,
    border: Color,
    onSelect: (LyricShareAspect) -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(surface)
            .border(1.dp, border, RoundedCornerShape(999.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        LyricShareAspect.entries.forEach { aspect ->
            val isActive = aspect == selected
            val bg = if (isActive) accent else Color.Transparent
            val textInk = if (isActive) ensureReadableInk(Color(0xFF101114), accent, 4.5f) else ink.copy(alpha = 0.72f)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(bg)
                    .clickable { onSelect(aspect) }
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = aspect.label,
                    color = textInk,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}

@Composable
private fun InteractivePreviewStage(
    state: LyricShareRenderState,
    resolvedPalette: ResolvedSharePalette,
    tiltDegrees: Float,
    onDragDelta: (Float) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier.pointerInput(Unit) {
            detectHorizontalDragGestures(
                onDragEnd = onDragEnd,
                onDragCancel = onDragEnd,
                onHorizontalDrag = { _, dragAmount -> onDragDelta(dragAmount) }
            )
        },
        contentAlignment = Alignment.Center
    ) {
        val availW = maxWidth.value.coerceAtLeast(120f)
        val availH = maxHeight.value.coerceAtLeast(120f)
        val containerRatio = availW / availH

        AnimatedContent(
            targetState = Pair(state.template, state.aspect),
            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
            label = "templateTransition"
        ) { (template, aspect) ->
            val cardW = if (containerRatio > aspect.ratio) (availH * aspect.ratio).dp else availW.dp
            val cardH = if (containerRatio > aspect.ratio) availH.dp else (availW / aspect.ratio).dp

            Box(
                modifier = Modifier
                    .width(cardW)
                    .height(cardH)
                    .graphicsLayer {
                        rotationY = tiltDegrees
                        cameraDistance = 14f * density
                    }
                    .shadow(
                        elevation = 22.dp,
                        shape = RoundedCornerShape(18.dp),
                        ambientColor = resolvedPalette.glow.copy(alpha = 0.35f),
                        spotColor = resolvedPalette.glow.copy(alpha = 0.45f)
                    )
                    .clip(RoundedCornerShape(18.dp))
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(18.dp)
                    )
            ) {
                LyricShareLiveCardPreview(
                    state = state.copy(template = template, aspect = aspect),
                    palette = resolvedPalette
                )
            }
        }
    }
}

@Composable
private fun TemplatePickerSection(
    selected: LyricShareTemplate,
    surface: Color,
    ink: Color,
    muted: Color,
    accent: Color,
    border: Color,
    onSelect: (LyricShareTemplate) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "TEMPLATES (8)",
                color = muted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 1.sp
            )
            Text(
                text = selected.subtitle,
                color = ink.copy(alpha = 0.78f),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
        }
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(end = 6.dp)
        ) {
            items(LyricShareTemplate.entries) { tmpl ->
                val isSelected = tmpl == selected
                val tmplAccent = Color(tmpl.accentHex)
                val borderColor = if (isSelected) tmplAccent else border
                val cardBg = if (isSelected) tmplAccent.copy(alpha = 0.14f) else surface

                Column(
                    modifier = Modifier
                        .width(106.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(cardBg)
                        .border(if (isSelected) 1.6.dp else 1.dp, borderColor, RoundedCornerShape(13.dp))
                        .clickable { onSelect(tmpl) }
                        .padding(9.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TemplateMiniIconGlyph(template = tmpl, accent = tmplAccent, ink = ink)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(tmplAccent.copy(alpha = if (isSelected) 0.92f else 0.20f))
                                .padding(horizontal = 5.dp, vertical = 1.5.dp)
                        ) {
                            Text(
                                text = tmpl.badgeTag,
                                color = if (isSelected) {
                                    ensureReadableInk(Color(0xFF0E0F12), tmplAccent, 4.5f)
                                } else {
                                    ensureReadableInk(tmplAccent, surface, 3.2f)
                                },
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                    Text(
                        text = tmpl.title,
                        color = ink,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Black else FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun TemplateMiniIconGlyph(
    template: LyricShareTemplate,
    accent: Color,
    ink: Color
) {
    val icon = when (template) {
        LyricShareTemplate.FROSTED_GLASS -> Icons.Rounded.AutoAwesome
        LyricShareTemplate.VINYL_SLEEVE -> Icons.Rounded.Album
        LyricShareTemplate.CONCERT_TICKET -> Icons.Rounded.ConfirmationNumber
        LyricShareTemplate.LIQUID_MESH -> Icons.Rounded.GraphicEq
        LyricShareTemplate.SWISS_EDITORIAL -> Icons.Rounded.GridView
        LyricShareTemplate.POLAROID_PRINT -> Icons.Rounded.PhotoCamera
        LyricShareTemplate.CASSETTE_JCARD -> Icons.Rounded.Radio
        LyricShareTemplate.OLED_NEON -> Icons.Rounded.Star
    }
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(accent.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(14.dp)
        )
    }
}

@Composable
private fun ColorwayPickerSection(
    selected: LyricShareColorway,
    track: TrackEntity,
    surface: Color,
    ink: Color,
    muted: Color,
    accent: Color,
    border: Color,
    onSelect: (LyricShareColorway) -> Unit
) {
    val autoSeed = remember(track.artSeedColorHex) {
        parseSafeHexColor(track.artSeedColorHex, Color(0xFF8C72CB))
    }
    val autoAccent = remember(track.artAccentColorHex) {
        parseSafeHexColor(track.artAccentColorHex, Color(0xFF7CD4FF))
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "COLORWAY PALETTE",
            color = muted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 1.sp
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            contentPadding = PaddingValues(end = 6.dp)
        ) {
            items(LyricShareColorway.entries) { cw ->
                val isSelected = cw == selected
                val s1 = if (cw == LyricShareColorway.ALBUM_AUTO) autoSeed else cw.swatchPrimary
                val s2 = if (cw == LyricShareColorway.ALBUM_AUTO) autoAccent else cw.swatchSecondary
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (isSelected) accent.copy(alpha = 0.16f) else surface)
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) accent else border,
                            shape = RoundedCornerShape(999.dp)
                        )
                        .clickable { onSelect(cw) }
                        .padding(start = 6.dp, end = 11.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Canvas(modifier = Modifier.size(18.dp)) {
                        drawCircle(color = s1, radius = size.minDimension / 2f)
                        drawArc(
                            color = s2,
                            startAngle = -45f,
                            sweepAngle = 180f,
                            useCenter = true
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.35f),
                            radius = size.minDimension / 2f - 0.8f,
                            style = Stroke(width = 1.2f)
                        )
                    }
                    Text(
                        text = cw.label,
                        color = ink,
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Black else FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

@Composable
private fun TypographyAndTogglesSection(
    typography: LyricShareTypography,
    alignment: LyricShareAlignment,
    showAlbumArt: Boolean,
    showHiResSpec: Boolean,
    showBounzeStamp: Boolean,
    surface: Color,
    ink: Color,
    muted: Color,
    accent: Color,
    border: Color,
    onTypography: (LyricShareTypography) -> Unit,
    onAlignment: (LyricShareAlignment) -> Unit,
    onToggleArt: () -> Unit,
    onToggleSpec: () -> Unit,
    onToggleStamp: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Typography selector
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "TYPOGRAPHY & ALIGNMENT",
                color = muted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 1.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LyricShareTypography.entries.forEach { typo ->
                    val isSelected = typo == typography
                    val bg = if (isSelected) accent else surface
                    val txtColor = if (isSelected) ensureReadableInk(Color(0xFF101114), accent, 4.5f) else ink
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(bg)
                            .border(1.dp, if (isSelected) accent else border, RoundedCornerShape(10.dp))
                            .clickable { onTypography(typo) }
                            .padding(vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = typo.sampleGlyph,
                            color = txtColor,
                            fontSize = 14.sp,
                            fontFamily = composeFontFor(typo),
                            fontWeight = composeWeightFor(typo)
                        )
                        Text(
                            text = typo.label,
                            color = txtColor.copy(alpha = 0.85f),
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LyricShareAlignment.entries.forEach { align ->
                    val isSelected = align == alignment
                    val bg = if (isSelected) accent.copy(alpha = 0.18f) else surface
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(bg)
                            .border(1.dp, if (isSelected) accent else border, RoundedCornerShape(9.dp))
                            .clickable { onAlignment(align) }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "ALIGN ${align.label}",
                            color = if (isSelected) ensureReadableInk(accent, surface, 3.2f) else ink.copy(alpha = 0.78f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // Studio layer toggles
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "CARD LAYERS",
                color = muted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 1.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StudioTogglePill(
                    label = "Album Art",
                    checked = showAlbumArt,
                    surface = surface,
                    ink = ink,
                    accent = accent,
                    border = border,
                    onClick = onToggleArt,
                    modifier = Modifier.weight(1f)
                )
                StudioTogglePill(
                    label = "Hi-Res Spec",
                    checked = showHiResSpec,
                    surface = surface,
                    ink = ink,
                    accent = accent,
                    border = border,
                    onClick = onToggleSpec,
                    modifier = Modifier.weight(1f)
                )
                StudioTogglePill(
                    label = "BOUNZE!",
                    checked = showBounzeStamp,
                    surface = surface,
                    ink = ink,
                    accent = accent,
                    border = border,
                    onClick = onToggleStamp,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun StudioTogglePill(
    label: String,
    checked: Boolean,
    surface: Color,
    ink: Color,
    accent: Color,
    border: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (checked) accent.copy(alpha = 0.16f) else surface)
            .border(1.dp, if (checked) accent else border, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (checked) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = ensureReadableInk(accent, surface, 3.0f),
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text = label,
            color = if (checked) ink else ink.copy(alpha = 0.65f),
            fontSize = 10.sp,
            fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
        )
    }
}

@Composable
private fun LyricLineSelectorSection(
    candidates: List<ShareableLyricCandidate>,
    selectedIndices: List<Int>,
    surface: Color,
    ink: Color,
    muted: Color,
    accent: Color,
    border: Color,
    maxListHeight: Dp,
    fillAvailable: Boolean = false,
    onToggleLine: (Int) -> Unit,
    onSelectChorus: () -> Unit,
    onSelectNext4: () -> Unit,
    onClearToFirst: () -> Unit
) {
    Column(
        modifier = if (fillAvailable) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SELECT 1–6 LINES (${selectedIndices.size}/6)",
                color = muted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 0.8.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                QuickActionChip("Chorus", accent, ink, surface, border, onSelectChorus)
                QuickActionChip("Next 4", accent, ink, surface, border, onSelectNext4)
                QuickActionChip("Reset", accent, ink, surface, border, onClearToFirst)
            }
        }

        val listModifier = if (fillAvailable) {
            Modifier.weight(1f).fillMaxWidth()
        } else {
            Modifier.fillMaxWidth().heightIn(max = maxListHeight)
        }

        LazyColumn(
            modifier = listModifier,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            itemsIndexed(candidates, key = { idx, item -> "${idx}_${item.text.hashCode()}" }) { idx, cand ->
                val orderPos = selectedIndices.sorted().indexOf(idx)
                val isSelected = orderPos >= 0
                val rowBg = if (isSelected) accent.copy(alpha = 0.16f) else surface
                val rowBorder = if (isSelected) accent else border

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(rowBg)
                        .border(if (isSelected) 1.3.dp else 1.dp, rowBorder, RoundedCornerShape(10.dp))
                        .clickable { onToggleLine(idx) }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) accent else ink.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isSelected) "${orderPos + 1}" else cand.timestampLabel.take(2),
                            color = if (isSelected) ensureReadableInk(Color(0xFF101114), accent, 4.5f) else muted,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Text(
                        text = cand.text,
                        color = if (isSelected) ink else ink.copy(alpha = 0.78f),
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = cand.timestampLabel,
                        color = muted,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionChip(
    label: String,
    accent: Color,
    ink: Color,
    surface: Color,
    border: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(surface)
            .border(1.dp, border, RoundedCornerShape(7.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            color = ink,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
private fun StudioExportActionBar(
    isExporting: Boolean,
    exportingLabel: String,
    studioSurface: Color,
    studioSurface2: Color,
    studioInk: Color,
    studioBorder: Color,
    studioAccent: Color,
    onSavePng: () -> Unit,
    onShareImage: () -> Unit,
    onInstagramStory: () -> Unit
) {
    Surface(
        color = studioSurface,
        border = BorderStroke(1.dp, studioBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        if (isExporting) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(
                    color = studioAccent,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = exportingLabel.ifBlank { "Rendering studio PNG..." },
                    color = studioInk,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. Save PNG (Gallery)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(studioSurface2)
                        .border(1.dp, studioBorder, RoundedCornerShape(12.dp))
                        .clickable(onClick = onSavePng)
                        .padding(vertical = 11.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = studioInk,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "Save PNG",
                        color = studioInk,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // 2. Share Image
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(studioAccent)
                        .clickable(onClick = onShareImage)
                        .padding(vertical = 11.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    val onAcc = ensureReadableInk(Color(0xFF0E0F12), studioAccent, 4.5f)
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        tint = onAcc,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "Share",
                        color = onAcc,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // 3. Instagram Story
                Row(
                    modifier = Modifier
                        .weight(1.12f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xFFFD5949),
                                    Color(0xFFD6249F),
                                    Color(0xFF285AEB)
                                )
                            )
                        )
                        .clickable(onClick = onInstagramStory)
                        .padding(vertical = 11.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoCamera,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "IG Story",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

// =========================================================================================
// 5. LIVE COMPOSE PREVIEW STAGE: 8 MUSEUM-GRADE SHAREABLE TEMPLATES
// =========================================================================================

@Composable
fun LyricShareLiveCardPreview(
    state: LyricShareRenderState,
    palette: ResolvedSharePalette,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val scale = (maxWidth.value / 320f).coerceIn(0.45f, 1.85f)
        when (state.template) {
            LyricShareTemplate.FROSTED_GLASS -> FrostedGlassPreview(state, palette, scale)
            LyricShareTemplate.VINYL_SLEEVE -> VinylSleevePreview(state, palette, scale)
            LyricShareTemplate.CONCERT_TICKET -> ConcertTicketPreview(state, palette, scale)
            LyricShareTemplate.LIQUID_MESH -> LiquidMeshPreview(state, palette, scale)
            LyricShareTemplate.SWISS_EDITORIAL -> SwissEditorialPreview(state, palette, scale)
            LyricShareTemplate.POLAROID_PRINT -> PolaroidPrintPreview(state, palette, scale)
            LyricShareTemplate.CASSETTE_JCARD -> CassetteJCardPreview(state, palette, scale)
            LyricShareTemplate.OLED_NEON -> OledNeonPreview(state, palette, scale)
        }
    }
}

@Composable
private fun PreviewAlbumArtworkPlate(
    track: TrackEntity,
    palette: ResolvedSharePalette,
    cornerDp: Dp,
    modifier: Modifier = Modifier,
    borderColor: Color = Color.White.copy(alpha = 0.24f),
    borderWidth: Dp = 1.dp
) {
    val seed = remember(track.artSeedColorHex) {
        parseSafeHexColor(track.artSeedColorHex, palette.accent)
    }
    val acc = remember(track.artAccentColorHex) {
        parseSafeHexColor(track.artAccentColorHex, palette.accentAlt)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerDp))
            .background(
                Brush.linearGradient(
                    colors = listOf(seed, acc, shiftBrightness(seed, 0.35f))
                )
            )
            .border(borderWidth, borderColor, RoundedCornerShape(cornerDp)),
        contentAlignment = Alignment.Center
    ) {
        // Fallback abstract geometric cover art if track has no artwork URI
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(size.width * 0.28f, size.height * 0.26f),
                    radius = size.minDimension * 0.65f
                ),
                radius = size.minDimension * 0.65f,
                center = Offset(size.width * 0.28f, size.height * 0.26f)
            )
            drawCircle(
                color = Color.Black.copy(alpha = 0.22f),
                radius = size.minDimension * 0.34f,
                style = Stroke(width = size.minDimension * 0.03f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.30f),
                radius = size.minDimension * 0.12f
            )
        }

        if (!track.artUri.isNullOrBlank()) {
            AsyncImage(
                model = track.artUri,
                contentDescription = track.album,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

private fun dynamicLyricFontSizeSp(
    lines: List<String>,
    aspect: LyricShareAspect,
    scale: Float,
    baseMultiplier: Float = 1.0f
): Float {
    val totalChars = lines.sumOf { it.length }
    val count = lines.size.coerceAtLeast(1)
    val base = when {
        count == 1 && totalChars <= 34 -> 22.5f
        count <= 2 && totalChars <= 72 -> 18.5f
        count <= 3 && totalChars <= 115 -> 16.0f
        count <= 4 && totalChars <= 165 -> 14.0f
        count <= 5 -> 12.4f
        else -> 11.2f
    }
    val aspectBoost = when (aspect) {
        LyricShareAspect.STORY_9_16 -> 1.04f
        LyricShareAspect.POST_4_5 -> 0.96f
        LyricShareAspect.SQUARE_1_1 -> 0.88f
    }
    return (base * aspectBoost * baseMultiplier * scale).coerceIn(8.5f, 34f)
}

@Composable
private fun PreviewLyricQuoteBlock(
    state: LyricShareRenderState,
    inkPrimary: Color,
    inkSecondary: Color,
    accent: Color,
    scale: Float,
    sizeMultiplier: Float = 1.0f,
    quoteStyle: FontStyle = FontStyle.Normal,
    showLeftBar: Boolean = false,
    modifier: Modifier = Modifier
) {
    val fontFamily = composeFontFor(state.typography)
    val fontWeight = composeWeightFor(state.typography)
    val textAlign = if (state.alignment == LyricShareAlignment.CENTER) TextAlign.Center else TextAlign.Start
    val fontSize = dynamicLyricFontSizeSp(state.selectedLines, state.aspect, scale, sizeMultiplier)
    val lineHeight = fontSize * 1.24f

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = if (state.alignment == LyricShareAlignment.CENTER) Arrangement.Center else Arrangement.Start
    ) {
        if (showLeftBar && state.alignment == LyricShareAlignment.LEFT) {
            Box(
                modifier = Modifier
                    .width((3.2f * scale).dp)
                    .height(((fontSize * state.selectedLines.size * 1.25f).coerceIn(28f, 160f)).dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(accent, accent.copy(alpha = 0.25f))
                        )
                    )
            )
            Spacer(Modifier.width((10f * scale).dp))
        }
        Column(
            modifier = Modifier.weight(1f, fill = true),
            horizontalAlignment = if (state.alignment == LyricShareAlignment.CENTER) Alignment.CenterHorizontally else Alignment.Start,
            verticalArrangement = Arrangement.spacedBy((5.5f * scale).dp)
        ) {
            state.selectedLines.forEachIndexed { idx, line ->
                val isHighlight = idx == 0 || (state.selectedLines.size >= 3 && idx == state.selectedLines.lastIndex)
                Text(
                    text = line,
                    color = if (isHighlight) inkPrimary else inkSecondary,
                    fontSize = fontSize.sp,
                    lineHeight = lineHeight.sp,
                    fontFamily = fontFamily,
                    fontWeight = if (isHighlight) fontWeight else FontWeight.SemiBold,
                    fontStyle = quoteStyle,
                    textAlign = textAlign,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

// -----------------------------------------------------------------------------------------
// TEMPLATE 1: FROSTED GLASS — Ambient aura mesh backdrop + frosted translucent editorial card
// -----------------------------------------------------------------------------------------
@Composable
private fun FrostedGlassPreview(
    state: LyricShareRenderState,
    palette: ResolvedSharePalette,
    scale: Float
) {
    val seed = remember(state.track.artSeedColorHex) {
        parseSafeHexColor(state.track.artSeedColorHex, palette.accent)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Ambient blurred album-art aura mesh backdrop
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(palette.bgTop, palette.bgMid, palette.bgBottom)
                )
            )
            // Luminous overlapping mesh orbs
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.accent.copy(alpha = 0.62f), Color.Transparent),
                    center = Offset(size.width * 0.16f, size.height * 0.18f),
                    radius = size.width * 0.78f
                ),
                radius = size.width * 0.78f,
                center = Offset(size.width * 0.16f, size.height * 0.18f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.accentAlt.copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(size.width * 0.86f, size.height * 0.78f),
                    radius = size.width * 0.82f
                ),
                radius = size.width * 0.82f,
                center = Offset(size.width * 0.86f, size.height * 0.78f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(seed.copy(alpha = 0.42f), Color.Transparent),
                    center = Offset(size.width * 0.72f, size.height * 0.24f),
                    radius = size.width * 0.62f
                ),
                radius = size.width * 0.62f,
                center = Offset(size.width * 0.72f, size.height * 0.24f)
            )
            // Subtle architectural studio micro-dot aura
            val step = (size.width / 16f).coerceAtLeast(14f)
            var y = step
            while (y < size.height) {
                var x = step
                while (x < size.width) {
                    drawCircle(
                        color = Color.White.copy(alpha = if (palette.isDark) 0.045f else 0.09f),
                        radius = 1.0f,
                        center = Offset(x, y)
                    )
                    x += step
                }
                y += step
            }
        }

        // Frosted Editorial Glass Card
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = (18f * scale).dp, vertical = (22f * scale).dp),
            contentAlignment = Alignment.Center
        ) {
            val glassFill = if (palette.isDark) Color.White.copy(alpha = 0.11f) else Color.White.copy(alpha = 0.64f)
            val glassInk = if (palette.isDark) Color(0xFFF9FAFF) else Color(0xFF121318)
            val glassSub = glassInk.copy(alpha = 0.76f)
            val glassMuted = glassInk.copy(alpha = 0.54f)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape((22f * scale).dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                glassFill,
                                palette.cardSurface.copy(alpha = if (palette.isDark) 0.52f else 0.74f),
                                glassFill.copy(alpha = if (palette.isDark) 0.08f else 0.56f)
                            )
                        )
                    )
                    .border(
                        width = (1.2f * scale).dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (palette.isDark) 0.45f else 0.90f),
                                palette.accent.copy(alpha = 0.25f),
                                Color.White.copy(alpha = 0.12f)
                            )
                        ),
                        shape = RoundedCornerShape((22f * scale).dp)
                    )
            ) {
                // Specular diagonal glass refraction sheen
                Canvas(modifier = Modifier.matchParentSize()) {
                    val sheen = Path().apply {
                        moveTo(0f, size.height * 0.24f)
                        lineTo(size.width * 0.42f, 0f)
                        lineTo(size.width * 0.68f, 0f)
                        lineTo(0f, size.height * 0.48f)
                        close()
                    }
                    drawPath(
                        path = sheen,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (palette.isDark) 0.10f else 0.24f),
                                Color.Transparent
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(size.width * 0.5f, size.height * 0.4f)
                        )
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding((18f * scale).dp),
                    verticalArrangement = Arrangement.spacedBy((14f * scale).dp)
                ) {
                    // Album Header Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy((11f * scale).dp)
                    ) {
                        if (state.showAlbumArt) {
                            PreviewAlbumArtworkPlate(
                                track = state.track,
                                palette = palette,
                                cornerDp = (10f * scale).dp,
                                modifier = Modifier.size((44f * scale).dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = state.track.title.ifBlank { "Untitled Track" },
                                color = glassInk,
                                fontSize = (12.5f * scale).sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                            Text(
                                text = state.track.artist.ifBlank { "Unknown Artist" },
                                color = glassSub,
                                fontSize = (10.5f * scale).sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.accent.copy(alpha = 0.20f))
                                .border(0.8.dp, palette.accent.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                                .padding(horizontal = (7f * scale).dp, vertical = (3f * scale).dp)
                        ) {
                            Text(
                                text = "${state.track.bpm.coerceIn(60, 200)} BPM",
                                color = glassInk,
                                fontSize = (8f * scale).sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Hairline frost divider
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.Transparent,
                                        glassInk.copy(alpha = 0.22f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )

                    // Active Lyric Quote Block
                    PreviewLyricQuoteBlock(
                        state = state,
                        inkPrimary = glassInk,
                        inkSecondary = glassSub,
                        accent = palette.accent,
                        scale = scale,
                        showLeftBar = true
                    )

                    // Footer: Hi-Res Audio Spec Pill + BOUNZE! Wordmark
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (state.showHiResSpec) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(glassInk.copy(alpha = 0.08f))
                                    .border(0.8.dp, glassInk.copy(alpha = 0.16f), RoundedCornerShape(999.dp))
                                    .padding(horizontal = (8f * scale).dp, vertical = (3.5f * scale).dp)
                            ) {
                                Text(
                                    text = formatHiResSpec(state.track),
                                    color = glassMuted,
                                    fontSize = (7.8f * scale).sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        } else {
                            Spacer(Modifier.width(1.dp))
                        }

                        if (state.showBounzeStamp) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy((5f * scale).dp)
                            ) {
                                Canvas(modifier = Modifier.size((16f * scale).dp)) {
                                    val w = size.width
                                    val h = size.height
                                    drawRoundRect(
                                        color = palette.accent,
                                        cornerRadius = CornerRadius(w * 0.26f, w * 0.26f)
                                    )
                                    val inkC = Color(0xFF0E1016)
                                    drawRoundRect(inkC, Offset(w * 0.19f, h * 0.36f), Size(w * 0.15f, h * 0.44f), CornerRadius(w * 0.06f, w * 0.06f))
                                    drawRoundRect(inkC, Offset(w * 0.43f, h * 0.20f), Size(w * 0.15f, h * 0.60f), CornerRadius(w * 0.06f, w * 0.06f))
                                    drawRoundRect(inkC, Offset(w * 0.67f, h * 0.30f), Size(w * 0.15f, h * 0.50f), CornerRadius(w * 0.06f, w * 0.06f))
                                }
                                Text(
                                    text = "BOUNZE!",
                                    color = palette.accent,
                                    fontSize = (9.5f * scale).sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = (1.2f * scale).sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                com.example.orng.ui.BounzeMascotCanvas(
                                    mood = com.example.orng.ui.BounzyMood.HAPPY_BOUNCE,
                                    accentColor = palette.accent,
                                    secondaryColor = Color(0xFFFF9DE2),
                                    modifier = Modifier.size((18f * scale).dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------------------
// TEMPLATE 2: VINYL SLEEVE — Spun 33 RPM diffraction vinyl peeking from matte archival sleeve
// -----------------------------------------------------------------------------------------
@Composable
private fun VinylSleevePreview(
    state: LyricShareRenderState,
    palette: ResolvedSharePalette,
    scale: Float
) {
    val sleeveColor = if (palette.isDark) Color(0xFF181615) else Color(0xFFF2EBDC)
    val sleeveInk = ensureReadableInk(palette.inkPrimary, sleeveColor, 5.2f)
    val sleeveMuted = sleeveInk.copy(alpha = 0.58f)
    val labelColor = remember(state.track.artSeedColorHex, palette.accent) {
        parseSafeHexColor(state.track.artSeedColorHex, palette.accent)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Acoustic studio tabletop + oversized 33 RPM spun vinyl record peeking out
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(
                        shiftBrightness(palette.bgTop, 0.85f),
                        palette.bgMid,
                        shiftBrightness(palette.bgBottom, 0.70f)
                    )
                )
            )

            // Subtle spotlight glow behind the vinyl
            val discRadius = size.width * 0.43f
            val discCenter = Offset(size.width * 0.74f, size.height * 0.26f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.accent.copy(alpha = 0.30f), Color.Transparent),
                    center = discCenter,
                    radius = discRadius * 1.45f
                ),
                radius = discRadius * 1.45f,
                center = discCenter
            )

            // Drop shadow under vinyl
            drawCircle(
                color = Color.Black.copy(alpha = 0.52f),
                radius = discRadius,
                center = discCenter + Offset(4f * scale, 10f * scale)
            )

            // Glossy pitch-black PVC vinyl disc base
            drawCircle(
                color = Color(0xFF0A0A0D),
                radius = discRadius,
                center = discCenter
            )

            // Anisotropic vinyl specular diffraction cones (authentic 33 RPM sheen)
            drawCircle(
                brush = Brush.sweepGradient(
                    colorStops = arrayOf(
                        0.00f to Color.White.copy(alpha = 0.04f),
                        0.12f to Color.White.copy(alpha = 0.26f),
                        0.22f to Color.White.copy(alpha = 0.03f),
                        0.48f to Color.White.copy(alpha = 0.02f),
                        0.62f to Color.White.copy(alpha = 0.24f),
                        0.72f to Color.White.copy(alpha = 0.03f),
                        1.00f to Color.White.copy(alpha = 0.04f)
                    ),
                    center = discCenter
                ),
                radius = discRadius * 0.97f,
                center = discCenter
            )

            // 32 concentric micro-grooves + lead-in & run-out bands
            for (g in 1..30) {
                val frac = 0.36f + (g / 30f) * 0.60f
                val isTrackBreak = g == 10 || g == 21
                drawCircle(
                    color = Color.White.copy(alpha = if (isTrackBreak) 0.14f else 0.06f),
                    radius = discRadius * frac,
                    center = discCenter,
                    style = Stroke(width = if (isTrackBreak) 1.6f else 0.7f)
                )
            }

            // Outer chamfered vinyl rim
            drawCircle(
                color = Color.White.copy(alpha = 0.22f),
                radius = discRadius - 1f,
                center = discCenter,
                style = Stroke(width = 1.3f)
            )

            // Center paper pressing label
            drawCircle(
                color = labelColor,
                radius = discRadius * 0.33f,
                center = discCenter
            )
            drawCircle(
                color = Color.Black.copy(alpha = 0.25f),
                radius = discRadius * 0.26f,
                center = discCenter,
                style = Stroke(width = 1.2f)
            )
            drawCircle(
                color = Color(0xFF0A0A0D),
                radius = discRadius * 0.065f,
                center = discCenter
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.45f),
                radius = discRadius * 0.065f,
                center = discCenter,
                style = Stroke(width = 1f)
            )
        }

        // Archival Matte Record Sleeve Jacket
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = (14f * scale).dp,
                    end = (26f * scale).dp,
                    top = (if (state.aspect == LyricShareAspect.STORY_9_16) 76f else 42f).times(scale).dp,
                    bottom = (18f * scale).dp
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .shadow(16.dp, RoundedCornerShape((6f * scale).dp))
                    .clip(RoundedCornerShape((6f * scale).dp))
                    .background(sleeveColor)
                    .border(1.dp, sleeveInk.copy(alpha = 0.18f), RoundedCornerShape((6f * scale).dp))
            ) {
                // Archival sleeve spine crease & paper grain texture
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawLine(
                        color = sleeveInk.copy(alpha = 0.14f),
                        start = Offset(10f * scale, 0f),
                        end = Offset(10f * scale, size.height),
                        strokeWidth = 1.2f * scale
                    )
                    // Subtle record ringwear impression on matte cardboard
                    drawCircle(
                        color = sleeveInk.copy(alpha = 0.045f),
                        radius = size.width * 0.48f,
                        center = Offset(size.width * 0.52f, size.height * 0.48f),
                        style = Stroke(width = 12f * scale)
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = (20f * scale).dp,
                            end = (16f * scale).dp,
                            top = (15f * scale).dp,
                            bottom = (14f * scale).dp
                        ),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Sleeve Top Catalog Stamp & Mini Artwork
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy((3f * scale).dp)
                        ) {
                            Text(
                                text = "STEREO · 33⅓ RPM · ${deriveCatalogCode(state.track)}",
                                color = palette.accent,
                                fontSize = (8f * scale).sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.7.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = state.track.album.ifBlank { state.track.title }.uppercase(Locale.US),
                                color = sleeveInk,
                                fontSize = (11.5f * scale).sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                            Text(
                                text = "${state.track.artist.ifBlank { "Unknown Artist" }} · ${state.track.bpm.coerceIn(60, 200)} BPM",
                                color = sleeveMuted,
                                fontSize = (9f * scale).sp,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                        }
                        if (state.showAlbumArt) {
                            Spacer(Modifier.width((8f * scale).dp))
                            PreviewAlbumArtworkPlate(
                                track = state.track,
                                palette = palette,
                                cornerDp = (4f * scale).dp,
                                borderColor = sleeveInk.copy(alpha = 0.24f),
                                modifier = Modifier.size((46f * scale).dp)
                            )
                        }
                    }

                    // Bold Editorial Lyric Pull-Quote printed on matte sleeve
                    Column(verticalArrangement = Arrangement.spacedBy((8f * scale).dp)) {
                        Box(
                            modifier = Modifier
                                .width((32f * scale).dp)
                                .height((2.4f * scale).dp)
                                .background(palette.accent)
                        )
                        PreviewLyricQuoteBlock(
                            state = state,
                            inkPrimary = sleeveInk,
                            inkSecondary = sleeveInk.copy(alpha = 0.76f),
                            accent = palette.accent,
                            scale = scale,
                            sizeMultiplier = 0.96f
                        )
                    }

                    // Archival Sleeve Footer
                    Column(verticalArrangement = Arrangement.spacedBy((5f * scale).dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(0.8.dp)
                                .background(sleeveInk.copy(alpha = 0.16f))
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (state.showHiResSpec) formatHiResSpec(state.track) else state.track.title,
                                color = sleeveMuted,
                                fontSize = (7.8f * scale).sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                                softWrap = false,
                            )
                            if (state.showBounzeStamp) {
                                Text(
                                    text = "BOUNZE! PRESSING",
                                    color = sleeveInk,
                                    fontSize = (8f * scale).sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.8.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------------------
// TEMPLATE 3: CONCERT TICKET — Perforated VIP stub, tear notches, foil crest, UPC barcode
// -----------------------------------------------------------------------------------------
@Composable
private fun ConcertTicketPreview(
    state: LyricShareRenderState,
    palette: ResolvedSharePalette,
    scale: Float
) {
    val (sec, rowLabel, seatLabel) = remember(state.track.id, state.track.trackNumber, state.track.bpm) {
        deriveTicketSectionRowSeat(state.track)
    }
    val barcode = remember(state.track.id) { deriveBarcodeModules(state.track, 36) }
    val ticketPaper = if (palette.isDark) Color(0xFF171923) else Color(0xFFFDF8EC)
    val ticketInk = ensureReadableInk(palette.inkPrimary, ticketPaper, 5.2f)
    val ticketMuted = ticketInk.copy(alpha = 0.58f)

    Box(modifier = Modifier.fillMaxSize()) {
        // Textured studio mat backdrop
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(palette.bgTop, palette.bgMid, palette.bgBottom)
                )
            )
            // Ambient foil radial highlight
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.foilStart.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.35f),
                    radius = size.width * 0.85f
                ),
                radius = size.width * 0.85f,
                center = Offset(size.width * 0.5f, size.height * 0.35f)
            )
        }

        // Perforated VIP Ticket Container
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = (16f * scale).dp, vertical = (18f * scale).dp)
        ) {
            // Ticket vector geometry with semicircular side tear notches + dashed tear line
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val notchY = h * 0.72f
                val notchR = 12f * scale
                val corner = 14f * scale

                val ticketPath = Path().apply {
                    moveTo(corner, 0f)
                    lineTo(w - corner, 0f)
                    quadraticTo(w, 0f, w, corner)
                    lineTo(w, notchY - notchR)
                    cubicTo(w - notchR * 1.15f, notchY - notchR, w - notchR * 1.15f, notchY + notchR, w, notchY + notchR)
                    lineTo(w, h - corner)
                    quadraticTo(w, h, w - corner, h)
                    lineTo(corner, h)
                    quadraticTo(0f, h, 0f, h - corner)
                    lineTo(0f, notchY + notchR)
                    cubicTo(notchR * 1.15f, notchY + notchR, notchR * 1.15f, notchY - notchR, 0f, notchY - notchR)
                    lineTo(0f, corner)
                    quadraticTo(0f, 0f, corner, 0f)
                    close()
                }

                // Soft elevation shadow
                withTransform({ translate(left = 0f, top = 7f * scale) }) {
                    drawPath(ticketPath, Color.Black.copy(alpha = 0.36f))
                }
                // Ticket stock fill
                drawPath(ticketPath, ticketPaper)

                // Holographic gold/silver top VIP foil band
                clipRect(0f, 0f, w, 9f * scale) {
                    drawPath(
                        path = ticketPath,
                        brush = Brush.horizontalGradient(
                            listOf(palette.foilStart, palette.foilMid, palette.foilEnd, palette.foilMid)
                        )
                    )
                }

                // Crisp border around notched ticket contour
                drawPath(
                    path = ticketPath,
                    color = palette.foilStart.copy(alpha = 0.55f),
                    style = Stroke(width = 1.3f * scale)
                )

                // Dashed tear-off perforation line
                drawLine(
                    color = ticketInk.copy(alpha = 0.32f),
                    start = Offset(notchR + 6f * scale, notchY),
                    end = Offset(w - notchR - 6f * scale, notchY),
                    strokeWidth = 1.4f * scale,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f * scale, 5f * scale), 0f)
                )

                // Holographic foil crest medallion top-right
                val crestCenter = Offset(w - 28f * scale, 34f * scale)
                val crestR = 14f * scale
                drawCircle(
                    brush = Brush.sweepGradient(
                        listOf(palette.foilStart, palette.foilMid, palette.foilEnd, palette.accent, palette.foilStart),
                        center = crestCenter
                    ),
                    radius = crestR,
                    center = crestCenter
                )
                drawCircle(
                    color = ticketPaper.copy(alpha = 0.85f),
                    radius = crestR * 0.62f,
                    center = crestCenter,
                    style = Stroke(width = 1.1f * scale)
                )
                // Starburst rays inside foil seal
                for (i in 0 until 8) {
                    val angle = (i * 45.0) * PI / 180.0
                    drawLine(
                        color = ticketPaper,
                        start = Offset(
                            crestCenter.x + (cos(angle) * crestR * 0.25f).toFloat(),
                            crestCenter.y + (sin(angle) * crestR * 0.25f).toFloat()
                        ),
                        end = Offset(
                            crestCenter.x + (cos(angle) * crestR * 0.82f).toFloat(),
                            crestCenter.y + (sin(angle) * crestR * 0.82f).toFloat()
                        ),
                        strokeWidth = 1.0f * scale
                    )
                }
            }

            // Ticket Content Layers (Upper 72% Main Pass + Lower 28% Barcode Tear Stub)
            Column(modifier = Modifier.fillMaxSize()) {
                // UPPER MAIN TICKET PASS
                Column(
                    modifier = Modifier
                        .weight(0.72f)
                        .fillMaxWidth()
                        .padding(
                            start = (14f * scale).dp,
                            end = (14f * scale).dp,
                            top = (16f * scale).dp,
                            bottom = (10f * scale).dp
                        ),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // VIP Header & Album Cover Stamp
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(end = (26f * scale).dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy((10f * scale).dp)
                    ) {
                        if (state.showAlbumArt) {
                            PreviewAlbumArtworkPlate(
                                track = state.track,
                                palette = palette,
                                cornerDp = (6f * scale).dp,
                                borderColor = palette.foilStart.copy(alpha = 0.65f),
                                modifier = Modifier.size((42f * scale).dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ADMIT ONE · VIP SOUNDCHECK",
                                color = palette.foilEnd,
                                fontSize = (7.5f * scale).sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.9.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = state.track.title.ifBlank { "Untitled" }.uppercase(Locale.US),
                                color = ticketInk,
                                fontSize = (12f * scale).sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                            Text(
                                text = state.track.artist.ifBlank { "Unknown Artist" },
                                color = ticketMuted,
                                fontSize = (9.5f * scale).sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                        }
                    }

                    // Highlighted Lyric Verse Block
                    PreviewLyricQuoteBlock(
                        state = state,
                        inkPrimary = ticketInk,
                        inkSecondary = ticketInk.copy(alpha = 0.78f),
                        accent = palette.accent,
                        scale = scale,
                        sizeMultiplier = 0.90f,
                        showLeftBar = true
                    )

                    // Seat / Row / Section Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape((7f * scale).dp))
                            .background(ticketInk.copy(alpha = 0.06f))
                            .border(0.8.dp, ticketInk.copy(alpha = 0.14f), RoundedCornerShape((7f * scale).dp))
                            .padding(horizontal = (10f * scale).dp, vertical = (5f * scale).dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TicketMetaCell("SECTION", sec, ticketInk, ticketMuted, scale)
                        TicketMetaCell("ROW", rowLabel.removePrefix("ROW "), ticketInk, ticketMuted, scale)
                        TicketMetaCell("SEAT", seatLabel.removePrefix("SEAT "), ticketInk, ticketMuted, scale)
                        TicketMetaCell("TEMPO", "${state.track.bpm.coerceIn(60, 200)}", ticketInk, ticketMuted, scale)
                    }
                }

                // LOWER TEAR-OFF STUB WITH VERTICAL VECTOR UPC BARCODE
                Row(
                    modifier = Modifier
                        .weight(0.28f)
                        .fillMaxWidth()
                        .padding(horizontal = (14f * scale).dp, vertical = (10f * scale).dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy((12f * scale).dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy((3f * scale).dp)
                    ) {
                        Text(
                            text = deriveCatalogCode(state.track),
                            color = ticketInk,
                            fontSize = (9.5f * scale).sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black
                        )
                        if (state.showHiResSpec) {
                            Text(
                                text = formatHiResSpec(state.track),
                                color = ticketMuted,
                                fontSize = (7.5f * scale).sp,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                        }
                        if (state.showBounzeStamp) {
                            Text(
                                text = "BOUNZE! LIVE PASS",
                                color = palette.accent,
                                fontSize = (8f * scale).sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.7.sp
                            )
                        }
                    }

                    // Vector UPC Barcode Strip
                    Canvas(
                        modifier = Modifier
                            .width((88f * scale).dp)
                            .fillMaxHeight()
                            .padding(vertical = (2f * scale).dp)
                    ) {
                        val totalUnits = barcode.sum() + barcode.size * 0.85f
                        val unitW = size.width / totalUnits
                        var cx = 0f
                        barcode.forEachIndexed { idx, wUnit ->
                            val barW = wUnit * unitW
                            val isGuard = idx < 2 || idx >= barcode.size - 2
                            drawRect(
                                color = ticketInk,
                                topLeft = Offset(cx, 0f),
                                size = Size(barW, if (isGuard) size.height else size.height * 0.84f)
                            )
                            cx += barW + unitW * 0.85f
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TicketMetaCell(
    label: String,
    value: String,
    ink: Color,
    muted: Color,
    scale: Float
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            color = muted,
            fontSize = (6.5f * scale).sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = value,
            color = ink,
            fontSize = (9.5f * scale).sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Black
        )
    }
}

// -----------------------------------------------------------------------------------------
// TEMPLATE 4: LIQUID MESH — Flowing chromatic orbs, glowing highlight bar, luminous type
// -----------------------------------------------------------------------------------------
@Composable
private fun LiquidMeshPreview(
    state: LyricShareRenderState,
    palette: ResolvedSharePalette,
    scale: Float
) {
    val seed = remember(state.track.artSeedColorHex) {
        parseSafeHexColor(state.track.artSeedColorHex, palette.accent)
    }
    val textInk = ensureReadableInk(Color(0xFFFFFFFF), palette.bgMid, 4.5f)
    val textSub = textInk.copy(alpha = 0.78f)

    Box(modifier = Modifier.fillMaxSize()) {
        // Multi-orb liquid chromatic mesh canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(palette.bgTop, palette.bgMid, palette.bgBottom),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height)
                )
            )
            // Orb 1 — Top Left Radiant Bloom
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.accent.copy(alpha = 0.78f), palette.accent.copy(alpha = 0.18f), Color.Transparent),
                    center = Offset(size.width * 0.15f, size.height * 0.22f),
                    radius = size.width * 0.88f
                ),
                radius = size.width * 0.88f,
                center = Offset(size.width * 0.15f, size.height * 0.22f)
            )
            // Orb 2 — Mid Right Chromatic Silk
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.accentAlt.copy(alpha = 0.72f), palette.accentAlt.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.44f),
                    radius = size.width * 0.80f
                ),
                radius = size.width * 0.80f,
                center = Offset(size.width * 0.88f, size.height * 0.44f)
            )
            // Orb 3 — Lower Left Deep Seed Aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(seed.copy(alpha = 0.65f), Color.Transparent),
                    center = Offset(size.width * 0.24f, size.height * 0.84f),
                    radius = size.width * 0.78f
                ),
                radius = size.width * 0.78f,
                center = Offset(size.width * 0.24f, size.height * 0.84f)
            )
            // Flowing liquid silk wave ribbon
            val ribbon = Path().apply {
                moveTo(-20f, size.height * 0.62f)
                cubicTo(
                    size.width * 0.28f, size.height * 0.48f,
                    size.width * 0.68f, size.height * 0.74f,
                    size.width + 20f, size.height * 0.56f
                )
            }
            drawPath(
                path = ribbon,
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = 0.24f), Color.Transparent)
                ),
                style = Stroke(width = 2.2f * scale)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding((20f * scale).dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top subtle luminous pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.26f), RoundedCornerShape(999.dp))
                        .padding(horizontal = (9f * scale).dp, vertical = (4f * scale).dp)
                ) {
                    Text(
                        text = if (state.showHiResSpec) formatHiResSpec(state.track) else "LIVE LYRIC",
                        color = textInk,
                        fontSize = (7.5f * scale).sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (state.showBounzeStamp) {
                    Text(
                        text = "BOUNZE!",
                        color = textInk.copy(alpha = 0.90f),
                        fontSize = (9.5f * scale).sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.6.sp
                    )
                }
            }

            // Floating Luminous Lyric Block with Glowing Highlight Bar
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy((12f * scale).dp),
                horizontalAlignment = if (state.alignment == LyricShareAlignment.CENTER) Alignment.CenterHorizontally else Alignment.Start
            ) {
                Box(
                    modifier = Modifier
                        .width((48f * scale).dp)
                        .height((4f * scale).dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.White, palette.accent)
                            )
                        )
                )
                PreviewLyricQuoteBlock(
                    state = state,
                    inkPrimary = textInk,
                    inkSecondary = textSub,
                    accent = palette.accent,
                    scale = scale,
                    sizeMultiplier = 1.05f
                )
            }

            // Translucent Glass Metadata Footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape((16f * scale).dp))
                    .background(Color.Black.copy(alpha = if (palette.isDark) 0.34f else 0.18f))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape((16f * scale).dp))
                    .padding((10f * scale).dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy((10f * scale).dp)
            ) {
                if (state.showAlbumArt) {
                    PreviewAlbumArtworkPlate(
                        track = state.track,
                        palette = palette,
                        cornerDp = (9f * scale).dp,
                        modifier = Modifier.size((38f * scale).dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.track.title.ifBlank { "Untitled" },
                        color = Color.White,
                        fontSize = (11.5f * scale).sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                    Text(
                        text = state.track.artist.ifBlank { "Unknown Artist" },
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = (9.5f * scale).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }
                Text(
                    text = formatDurationShort(state.track.durationMs),
                    color = Color.White.copy(alpha = 0.70f),
                    fontSize = (8.5f * scale).sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// -----------------------------------------------------------------------------------------
// TEMPLATE 5: SWISS EDITORIAL — 12-column hairline grid, crop marks, drop-quote, masthead
// -----------------------------------------------------------------------------------------
@Composable
private fun SwissEditorialPreview(
    state: LyricShareRenderState,
    palette: ResolvedSharePalette,
    scale: Float
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // 12-Column Swiss Architectural Grid + Registration Crop Marks + CMYK Swatch Bar
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(palette.bgTop)
            val margin = 16f * scale
            val innerW = size.width - margin * 2f
            val colW = innerW / 12f
            val gridColor = palette.inkPrimary.copy(alpha = 0.08f)

            for (c in 0..12) {
                val x = margin + c * colW
                drawLine(gridColor, Offset(x, margin), Offset(x, size.height - margin), strokeWidth = 0.8f)
            }
            val rows = 10
            val rowH = (size.height - margin * 2f) / rows
            for (r in 0..rows) {
                val y = margin + r * rowH
                drawLine(gridColor, Offset(margin, y), Offset(size.width - margin, y), strokeWidth = 0.8f)
            }

            // Corner Registration Crop Marks
            val mark = 10f * scale
            val markColor = palette.inkPrimary.copy(alpha = 0.72f)
            val stroke = 1.4f * scale
            // Top-left
            drawLine(markColor, Offset(margin, margin - 4f), Offset(margin, margin - mark), stroke)
            drawLine(markColor, Offset(margin - 4f, margin), Offset(margin - mark, margin), stroke)
            // Top-right
            drawLine(markColor, Offset(size.width - margin, margin - 4f), Offset(size.width - margin, margin - mark), stroke)
            drawLine(markColor, Offset(size.width - margin + 4f, margin), Offset(size.width - margin + mark, margin), stroke)
            // Bottom-left
            drawLine(markColor, Offset(margin, size.height - margin + 4f), Offset(margin, size.height - margin + mark), stroke)
            drawLine(markColor, Offset(margin - 4f, size.height - margin), Offset(margin - mark, size.height - margin), stroke)
            // Bottom-right
            drawLine(markColor, Offset(size.width - margin, size.height - margin + 4f), Offset(size.width - margin, size.height - margin + mark), stroke)
            drawLine(markColor, Offset(size.width - margin + 4f, size.height - margin), Offset(size.width - margin + mark, size.height - margin), stroke)

            // Swiss Editorial Top Accent Masthead Rule
            drawRect(
                color = palette.accent,
                topLeft = Offset(margin, margin),
                size = Size(innerW, 4.5f * scale)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding((20f * scale).dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Bold Asymmetric Track/Artist Masthead
            Column(verticalArrangement = Arrangement.spacedBy((6f * scale).dp)) {
                Spacer(Modifier.height((4f * scale).dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "NO. ${state.track.trackNumber.coerceAtLeast(1).toString().padStart(2, '0')} · ${state.track.year.coerceIn(1950, 2035)}",
                            color = palette.accent,
                            fontSize = (8f * scale).sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = state.track.title.ifBlank { "UNTITLED" }.uppercase(Locale.US),
                            color = palette.inkPrimary,
                            fontSize = (15f * scale).sp,
                            fontWeight = FontWeight.Black,
                            lineHeight = (16.5f * scale).sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = state.track.artist.ifBlank { "UNKNOWN ARTIST" }.uppercase(Locale.US),
                            color = palette.inkMuted,
                            fontSize = (9f * scale).sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                    }
                    if (state.showAlbumArt) {
                        Spacer(Modifier.width((10f * scale).dp))
                        PreviewAlbumArtworkPlate(
                            track = state.track,
                            palette = palette,
                            cornerDp = 0.dp,
                            borderColor = palette.inkPrimary,
                            borderWidth = 1.2.dp,
                            modifier = Modifier.size((52f * scale).dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.2.dp)
                        .background(palette.inkPrimary)
                )
            }

            // Giant Editorial Drop-Quote Mark + High-Contrast Lyric Block
            Column(verticalArrangement = Arrangement.spacedBy((4f * scale).dp)) {
                Text(
                    text = "“",
                    color = palette.accent,
                    fontSize = (46f * scale).sp,
                    lineHeight = (36f * scale).sp,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Black
                )
                PreviewLyricQuoteBlock(
                    state = state,
                    inkPrimary = palette.inkPrimary,
                    inkSecondary = palette.inkSecondary,
                    accent = palette.accent,
                    scale = scale,
                    sizeMultiplier = 0.98f
                )
            }

            // Swiss Colophon Footer + Calibration Bars
            Column(verticalArrangement = Arrangement.spacedBy((6f * scale).dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(palette.inkPrimary.copy(alpha = 0.35f))
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (state.showHiResSpec) formatHiResSpec(state.track) else deriveCatalogCode(state.track),
                        color = palette.inkMuted,
                        fontSize = (7.5f * scale).sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy((4f * scale).dp)
                    ) {
                        Box(Modifier.size((7f * scale).dp).background(palette.accent))
                        Box(Modifier.size((7f * scale).dp).background(palette.inkPrimary))
                        if (state.showBounzeStamp) {
                            Text(
                                text = "BOUNZE! PRESS",
                                color = palette.inkPrimary,
                                fontSize = (8f * scale).sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.8.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------------------
// TEMPLATE 6: POLAROID PRINT — SX-70 / 600 cream cotton stock, gloss reflection, date stamp
// -----------------------------------------------------------------------------------------
@Composable
private fun PolaroidPrintPreview(
    state: LyricShareRenderState,
    palette: ResolvedSharePalette,
    scale: Float
) {
    val cottonStock = Color(0xFFF6F2E8)
    val polaroidInk = Color(0xFF1D1B18)
    val polaroidMuted = Color(0xFF5D564B)
    val dateStamp = remember(state.track.id, state.track.year) { derivePolaroidDateStamp(state.track) }

    Box(modifier = Modifier.fillMaxSize()) {
        // Warm tinted studio desk mat backdrop
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(
                        blendColor(palette.bgTop, Color(0xFF2B241E), 0.35f),
                        blendColor(palette.bgMid, Color(0xFF1F1915), 0.35f),
                        blendColor(palette.bgBottom, Color(0xFF15110E), 0.40f)
                    )
                )
            )
            // Soft overhead tungsten desk lamp vignette
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFE5BA).copy(alpha = 0.20f), Color.Transparent),
                    center = Offset(size.width * 0.32f, size.height * 0.22f),
                    radius = size.width * 0.90f
                ),
                radius = size.width * 0.90f,
                center = Offset(size.width * 0.32f, size.height * 0.22f)
            )
        }

        // Authentic SX-70 Instant Polaroid Print Resting on Desk Mat
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = (20f * scale).dp, vertical = (18f * scale).dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .rotate(-1.3f)
                    .shadow(18.dp, RoundedCornerShape((3f * scale).dp))
                    .clip(RoundedCornerShape((3f * scale).dp))
                    .background(cottonStock)
                    .border(0.8.dp, Color(0xFFD8D0BE), RoundedCornerShape((3f * scale).dp))
            ) {
                // Organic cotton-paper speckle fibers
                Canvas(modifier = Modifier.matchParentSize()) {
                    var s = 918273L
                    for (i in 0 until 75) {
                        s = (s * 1664525L + 1013904223L) and 0x7FFFFFFFL
                        val px = (s % 1000L) / 1000f * size.width
                        s = (s * 1664525L + 1013904223L) and 0x7FFFFFFFL
                        val py = (s % 1000L) / 1000f * size.height
                        drawCircle(
                            color = Color(0xFF8C7E68).copy(alpha = 0.08f),
                            radius = (0.7f + (i % 3) * 0.35f) * scale,
                            center = Offset(px, py)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = (12f * scale).dp,
                            end = (12f * scale).dp,
                            top = (12f * scale).dp,
                            bottom = (16f * scale).dp
                        ),
                    verticalArrangement = Arrangement.spacedBy((12f * scale).dp)
                ) {
                    // Square Recessed Emulsion Photo Window with Glossy Diagonal Reflection
                    if (state.showAlbumArt) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(if (state.aspect == LyricShareAspect.SQUARE_1_1) 1.55f else 1.08f)
                                .clip(RoundedCornerShape((2f * scale).dp))
                                .border(1.dp, Color.Black.copy(alpha = 0.25f), RoundedCornerShape((2f * scale).dp))
                        ) {
                            PreviewAlbumArtworkPlate(
                                track = state.track,
                                palette = palette,
                                cornerDp = 0.dp,
                                borderColor = Color.Transparent,
                                modifier = Modifier.fillMaxSize()
                            )
                            // Emulsion gloss sheen + inner recess shadow
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val sheenPath = Path().apply {
                                    moveTo(0f, size.height * 0.20f)
                                    lineTo(size.width * 0.45f, 0f)
                                    lineTo(size.width * 0.72f, 0f)
                                    lineTo(0f, size.height * 0.46f)
                                    close()
                                }
                                drawPath(
                                    path = sheenPath,
                                    brush = Brush.linearGradient(
                                        listOf(Color.White.copy(alpha = 0.26f), Color.Transparent)
                                    )
                                )
                                drawRect(
                                    color = Color.Black.copy(alpha = 0.16f),
                                    style = Stroke(width = 3f * scale)
                                )
                            }
                            // Vintage Amber Quartz Date Stamp
                            Text(
                                text = dateStamp,
                                color = Color(0xFFFF8C3B),
                                fontSize = (9f * scale).sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding((7f * scale).dp)
                            )
                        }
                    }

                    // Classic Thick Polaroid Chin: Handwritten-Feel Lyric Quote + Sign-off
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = (4f * scale).dp),
                        verticalArrangement = Arrangement.spacedBy((8f * scale).dp)
                    ) {
                        PreviewLyricQuoteBlock(
                            state = state.copy(
                                typography = if (state.typography == LyricShareTypography.DISPLAY) {
                                    LyricShareTypography.SERIF
                                } else state.typography
                            ),
                            inkPrimary = polaroidInk,
                            inkSecondary = Color(0xFF3A352E),
                            accent = palette.accent,
                            scale = scale,
                            sizeMultiplier = 0.86f,
                            quoteStyle = FontStyle.Italic
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${state.track.title.ifBlank { "Untitled" }} — ${state.track.artist.ifBlank { "Artist" }}",
                                    color = polaroidInk,
                                    fontSize = (9f * scale).sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    softWrap = false,
                                )
                                if (state.showHiResSpec) {
                                    Text(
                                        text = formatHiResSpec(state.track),
                                        color = polaroidMuted,
                                        fontSize = (7f * scale).sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                            if (state.showBounzeStamp) {
                                Text(
                                    text = "BOUNZE! 600",
                                    color = polaroidMuted,
                                    fontSize = (7.5f * scale).sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------------------
// TEMPLATE 7: CASSETTE J-CARD — Metal CrO2 studio fold insert, dual-spool graphic, ruled lines
// -----------------------------------------------------------------------------------------
@Composable
private fun CassetteJCardPreview(
    state: LyricShareRenderState,
    palette: ResolvedSharePalette,
    scale: Float
) {
    val jCardStock = if (palette.isDark) Color(0xFF17191D) else Color(0xFFF3EFE4)
    val jCardInk = ensureReadableInk(palette.inkPrimary, jCardStock, 5.2f)
    val jCardMuted = jCardInk.copy(alpha = 0.56f)

    Box(modifier = Modifier.fillMaxSize()) {
        // Dark studio console desk background
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(palette.bgTop, palette.bgMid, palette.bgBottom)
                )
            )
        }

        // Cassette J-Card Folded Insert
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = (15f * scale).dp, vertical = (16f * scale).dp)
                .shadow(16.dp, RoundedCornerShape((8f * scale).dp))
                .clip(RoundedCornerShape((8f * scale).dp))
                .background(jCardStock)
                .border(1.2.dp, jCardInk.copy(alpha = 0.24f), RoundedCornerShape((8f * scale).dp))
        ) {
            // Scored Fold Lines + Ruled J-Card Index Lines
            Canvas(modifier = Modifier.matchParentSize()) {
                val fold1Y = size.height * 0.14f
                val fold2Y = size.height * 0.42f

                // Scored crease lines with subtle highlight/shadow pair
                listOf(fold1Y, fold2Y).forEach { fy ->
                    drawLine(
                        color = Color.Black.copy(alpha = 0.26f),
                        start = Offset(0f, fy),
                        end = Offset(size.width, fy),
                        strokeWidth = 1.4f * scale,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f * scale, 4f * scale), 0f)
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.10f),
                        start = Offset(0f, fy + 1.5f * scale),
                        end = Offset(size.width, fy + 1.5f * scale),
                        strokeWidth = 0.8f * scale
                    )
                }

                // Ruled horizontal index lines in the lower lyric writing zone
                val ruleStart = fold2Y + 26f * scale
                val ruleEnd = size.height - 34f * scale
                val ruleStep = 22f * scale
                var ry = ruleStart
                while (ry < ruleEnd) {
                    drawLine(
                        color = jCardInk.copy(alpha = 0.11f),
                        start = Offset(14f * scale, ry),
                        end = Offset(size.width - 14f * scale, ry),
                        strokeWidth = 0.9f
                    )
                    ry += ruleStep
                }
            }

            Column(modifier = Modifier.fillMaxSize()) {
                // PANEL 1 (14%): J-CARD SPINE STRIP — CrO2 TYPE IV & HI-RES SPEC
                Row(
                    modifier = Modifier
                        .weight(0.14f)
                        .fillMaxWidth()
                        .background(palette.accent)
                        .padding(horizontal = (12f * scale).dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val onAcc = palette.onAccent
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy((6f * scale).dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .border(1.dp, onAcc, RoundedCornerShape(3.dp))
                                .padding(horizontal = (4f * scale).dp, vertical = (1f * scale).dp)
                        ) {
                            Text(
                                text = "CrO2",
                                color = onAcc,
                                fontSize = (7.5f * scale).sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Black
                            )
                        }
                        Text(
                            text = "SIDE A · HIGH BIAS 70µs",
                            color = onAcc,
                            fontSize = (8f * scale).sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Text(
                        text = if (state.showHiResSpec) formatHiResSpec(state.track) else "C-90",
                        color = onAcc,
                        fontSize = (7.5f * scale).sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // PANEL 2 (28%): COVER THUMBNAIL + MINI DUAL-SPOOL MAGNETIC TAPE GRAPHIC
                Row(
                    modifier = Modifier
                        .weight(0.28f)
                        .fillMaxWidth()
                        .padding(horizontal = (12f * scale).dp, vertical = (10f * scale).dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy((10f * scale).dp)
                ) {
                    if (state.showAlbumArt) {
                        PreviewAlbumArtworkPlate(
                            track = state.track,
                            palette = palette,
                            cornerDp = (5f * scale).dp,
                            borderColor = jCardInk.copy(alpha = 0.25f),
                            modifier = Modifier.size((54f * scale).dp)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy((5f * scale).dp)
                    ) {
                        Text(
                            text = state.track.title.ifBlank { "Untitled" }.uppercase(Locale.US),
                            color = jCardInk,
                            fontSize = (11.5f * scale).sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                        Text(
                            text = "${state.track.artist.ifBlank { "Unknown" }} · ${deriveCatalogCode(state.track)}",
                            color = jCardMuted,
                            fontSize = (8.5f * scale).sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                        // Mini Dual-Spool Cassette Window Graphic
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height((28f * scale).dp)
                        ) {
                            val winRect = Size(size.width, size.height)
                            drawRoundRect(
                                color = Color(0xFF0E1014),
                                size = winRect,
                                cornerRadius = CornerRadius(6f * scale, 6f * scale)
                            )
                            drawRoundRect(
                                color = jCardInk.copy(alpha = 0.25f),
                                size = winRect,
                                cornerRadius = CornerRadius(6f * scale, 6f * scale),
                                style = Stroke(width = 1f)
                            )
                            val leftHub = Offset(size.width * 0.27f, size.height * 0.5f)
                            val rightHub = Offset(size.width * 0.73f, size.height * 0.5f)
                            val hubR = size.height * 0.34f

                            // Magnetic brown-black tape packs
                            drawCircle(Color(0xFF2B211B), hubR * 1.32f, leftHub)
                            drawCircle(Color(0xFF2B211B), hubR * 1.10f, rightHub)

                            // Spool hubs + 6 gear teeth each
                            listOf(leftHub, rightHub).forEach { hub ->
                                drawCircle(Color(0xFFE7E2D6), hubR, hub)
                                drawCircle(Color(0xFF0E1014), hubR * 0.52f, hub)
                                for (t in 0 until 6) {
                                    val ang = (t * 60.0) * PI / 180.0
                                    drawLine(
                                        color = Color(0xFFE7E2D6),
                                        start = Offset(
                                            hub.x + (cos(ang) * hubR * 0.38f).toFloat(),
                                            hub.y + (sin(ang) * hubR * 0.38f).toFloat()
                                        ),
                                        end = Offset(
                                            hub.x + (cos(ang) * hubR * 0.72f).toFloat(),
                                            hub.y + (sin(ang) * hubR * 0.72f).toFloat()
                                        ),
                                        strokeWidth = 1.4f * scale
                                    )
                                }
                            }
                            // Center tape progress window
                            drawRoundRect(
                                color = palette.accent.copy(alpha = 0.75f),
                                topLeft = Offset(size.width * 0.43f, size.height * 0.34f),
                                size = Size(size.width * 0.14f, size.height * 0.32f),
                                cornerRadius = CornerRadius(3f, 3f)
                            )
                        }
                    }
                }

                // PANEL 3 (58%): RULED J-CARD INDEX LINER LYRIC LINES
                Column(
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxWidth()
                        .padding(horizontal = (14f * scale).dp, vertical = (10f * scale).dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "LINER NOTES · INDEX TRANSCRIPTION",
                        color = palette.accent,
                        fontSize = (7.5f * scale).sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.9.sp
                    )

                    PreviewLyricQuoteBlock(
                        state = state,
                        inkPrimary = jCardInk,
                        inkSecondary = jCardInk.copy(alpha = 0.78f),
                        accent = palette.accent,
                        scale = scale,
                        sizeMultiplier = 0.90f
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "NR [ON] · ${state.track.bpm.coerceIn(60, 200)} BPM · ${formatDurationShort(state.track.durationMs)}",
                            color = jCardMuted,
                            fontSize = (7.5f * scale).sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                        if (state.showBounzeStamp) {
                            Text(
                                text = "BOUNZE! METAL IV",
                                color = jCardInk,
                                fontSize = (8f * scale).sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------------------
// TEMPLATE 8: OLED NEON — Pitch-black #05060A, radial neon aura, crisp neon frame, lossless badge
// -----------------------------------------------------------------------------------------
@Composable
private fun OledNeonPreview(
    state: LyricShareRenderState,
    palette: ResolvedSharePalette,
    scale: Float
) {
    val neon = palette.accent
    val neonSecondary = palette.accentAlt

    Box(modifier = Modifier.fillMaxSize()) {
        // Pitch-Black #05060A OLED Canvas with Radiant Neon Halo & Hairline Corner Brackets
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(Color(0xFF05060A))

            // Primary neon radial bloom
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(neon.copy(alpha = 0.32f), neon.copy(alpha = 0.08f), Color.Transparent),
                    center = Offset(size.width * 0.50f, size.height * 0.42f),
                    radius = size.width * 0.78f
                ),
                radius = size.width * 0.78f,
                center = Offset(size.width * 0.50f, size.height * 0.42f)
            )
            // Secondary chromatic edge aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(neonSecondary.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.85f),
                    radius = size.width * 0.62f
                ),
                radius = size.width * 0.62f,
                center = Offset(size.width * 0.85f, size.height * 0.85f)
            )

            // Subtle OLED micro-scanlines
            var sy = 0f
            while (sy < size.height) {
                drawLine(
                    color = Color.White.copy(alpha = 0.025f),
                    start = Offset(0f, sy),
                    end = Offset(size.width, sy),
                    strokeWidth = 1f
                )
                sy += 6f * scale
            }

            // Outer Hairline Neon Frame + Luminous Corner Brackets
            val pad = 14f * scale
            val frameRect = Size(size.width - pad * 2f, size.height - pad * 2f)
            drawRoundRect(
                color = neon.copy(alpha = 0.36f),
                topLeft = Offset(pad, pad),
                size = frameRect,
                cornerRadius = CornerRadius(14f * scale, 14f * scale),
                style = Stroke(width = 1.2f * scale)
            )
            // Outer glow pass
            drawRoundRect(
                color = neon.copy(alpha = 0.14f),
                topLeft = Offset(pad - 2f * scale, pad - 2f * scale),
                size = Size(frameRect.width + 4f * scale, frameRect.height + 4f * scale),
                cornerRadius = CornerRadius(16f * scale, 16f * scale),
                style = Stroke(width = 3.5f * scale)
            )

            // Crisp neon L-brackets at 4 corners
            val bLen = 18f * scale
            val bOff = pad + 7f * scale
            val bStroke = 2.0f * scale
            // TL
            drawLine(neon, Offset(bOff, bOff), Offset(bOff + bLen, bOff), bStroke)
            drawLine(neon, Offset(bOff, bOff), Offset(bOff, bOff + bLen), bStroke)
            // TR
            drawLine(neon, Offset(size.width - bOff, bOff), Offset(size.width - bOff - bLen, bOff), bStroke)
            drawLine(neon, Offset(size.width - bOff, bOff), Offset(size.width - bOff, bOff + bLen), bStroke)
            // BL
            drawLine(neon, Offset(bOff, size.height - bOff), Offset(bOff + bLen, size.height - bOff), bStroke)
            drawLine(neon, Offset(bOff, size.height - bOff), Offset(bOff, size.height - bOff - bLen), bStroke)
            // BR
            drawLine(neon, Offset(size.width - bOff, size.height - bOff), Offset(size.width - bOff - bLen, size.height - bOff), bStroke)
            drawLine(neon, Offset(size.width - bOff, size.height - bOff), Offset(size.width - bOff, size.height - bOff - bLen), bStroke)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding((28f * scale).dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Neon Hi-Res Lossless Badge & Spectrum Dot
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.showHiResSpec) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(neon.copy(alpha = 0.14f))
                            .border(1.dp, neon.copy(alpha = 0.72f), RoundedCornerShape(999.dp))
                            .padding(horizontal = (9f * scale).dp, vertical = (4f * scale).dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy((5f * scale).dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size((5.5f * scale).dp)
                                .clip(CircleShape)
                                .background(neon)
                        )
                        Text(
                            text = "HI-RES · ${formatHiResSpec(state.track)}",
                            color = neon,
                            fontSize = (7.2f * scale).sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black
                        )
                    }
                } else {
                    Spacer(Modifier.width(1.dp))
                }
                Text(
                    text = "${state.track.bpm.coerceIn(60, 200)} BPM",
                    color = Color.White.copy(alpha = 0.56f),
                    fontSize = (8f * scale).sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }

            // Center Luminous Neon Lyrics
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy((12f * scale).dp),
                horizontalAlignment = if (state.alignment == LyricShareAlignment.CENTER) Alignment.CenterHorizontally else Alignment.Start
            ) {
                PreviewLyricQuoteBlock(
                    state = state,
                    inkPrimary = Color(0xFFFFFFFF),
                    inkSecondary = Color(0xFFD5E2F5),
                    accent = neon,
                    scale = scale,
                    sizeMultiplier = 1.02f
                )
                // Glowing neon underline pulse
                Box(
                    modifier = Modifier
                        .width((64f * scale).dp)
                        .height((2.8f * scale).dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(listOf(neon, neonSecondary, Color.Transparent))
                        )
                )
            }

            // Bottom Track Info + Album Art with Neon Rim + BOUNZE!
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy((10f * scale).dp)
            ) {
                if (state.showAlbumArt) {
                    PreviewAlbumArtworkPlate(
                        track = state.track,
                        palette = palette,
                        cornerDp = (9f * scale).dp,
                        borderColor = neon.copy(alpha = 0.78f),
                        borderWidth = 1.4.dp,
                        modifier = Modifier.size((42f * scale).dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.track.title.ifBlank { "Untitled" },
                        color = Color.White,
                        fontSize = (12f * scale).sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                    Text(
                        text = state.track.artist.ifBlank { "Unknown Artist" },
                        color = Color.White.copy(alpha = 0.68f),
                        fontSize = (9.5f * scale).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }
                if (state.showBounzeStamp) {
                    Text(
                        text = "BOUNZE!",
                        color = neon,
                        fontSize = (10f * scale).sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.5.sp
                    )
                }
            }
        }
    }
}

// =========================================================================================
// 6. PIXEL-ACCURATE HIGH-DPI ANDROID CANVAS PNG EXPORTER (1080px MASTER RENDERER)
// =========================================================================================

private data class StudioTypefaceBundle(
    val display: Typeface,
    val serif: Typeface,
    val serifItalic: Typeface,
    val mono: Typeface,
    val clean: Typeface,
    val cleanRegular: Typeface
) {
    fun forSelection(selection: LyricShareTypography): Typeface = when (selection) {
        LyricShareTypography.DISPLAY -> display
        LyricShareTypography.SERIF -> serif
        LyricShareTypography.MONO -> mono
        LyricShareTypography.CLEAN -> clean
    }
}

private fun loadFontResSafe(context: Context, resId: Int, fallback: Typeface): Typeface {
    return runCatching {
        ResourcesCompat.getFont(context, resId) ?: fallback
    }.getOrDefault(fallback)
}

private fun loadStudioTypefaces(context: Context): StudioTypefaceBundle {
    val sansBold = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    val monoBold = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    val serifBold = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    val serifItalic = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
    return StudioTypefaceBundle(
        display = loadFontResSafe(context, R.font.archivo_black, sansBold),
        serif = serifBold,
        serifItalic = serifItalic,
        mono = loadFontResSafe(context, R.font.jetbrains_mono, monoBold),
        clean = loadFontResSafe(context, R.font.space_grotesk, sansBold),
        cleanRegular = loadFontResSafe(context, R.font.dm_sans, Typeface.SANS_SERIF)
    )
}

private fun loadAlbumArtworkSafely(
    context: Context,
    artUri: String?,
    maxPx: Int = 900
): Bitmap? {
    if (artUri.isNullOrBlank()) return null
    val trimmed = artUri.trim()
    return runCatching {
        when {
            trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true) -> {
                val conn = (URL(trimmed).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 6000
                    readTimeout = 8000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "BOUNZE-Studio/1.3")
                }
                try {
                    if (conn.responseCode in 200..299) {
                        conn.inputStream.use { stream ->
                            BounzeSafeBitmap.decodeStream(stream, maxPx)
                        }
                    } else null
                } finally {
                    conn.disconnect()
                }
            }
            trimmed.startsWith("content://", ignoreCase = true) -> {
                context.contentResolver.openInputStream(Uri.parse(trimmed))?.use { stream ->
                    BounzeSafeBitmap.decodeStream(stream, maxPx)
                }
            }
            trimmed.startsWith("file://", ignoreCase = true) -> {
                val path = Uri.parse(trimmed).path
                BounzeSafeBitmap.decodeFile(path, maxPx)
            }
            else -> {
                val f = File(trimmed)
                if (f.exists()) BounzeSafeBitmap.decodeFile(f.absolutePath, maxPx) else null
            }
        }
    }.getOrNull()
}

private fun withAlphaArgb(argb: Int, alphaFraction: Float): Int {
    val a = (alphaFraction.coerceIn(0f, 1f) * 255f).roundToInt()
    return (a shl 24) or (argb and 0x00FFFFFF)
}

private fun drawAlbumCoverRounded(
    canvas: AndroidCanvas,
    rect: AndroidRectF,
    cornerRadius: Float,
    artwork: Bitmap?,
    track: TrackEntity,
    palette: ResolvedSharePalette,
    borderColorArgb: Int = withAlphaArgb(AndroidColor.WHITE, 0.28f),
    borderStrokePx: Float = 3f
) {
    val clipPath = AndroidPath().apply {
        addRoundRect(rect, cornerRadius, cornerRadius, AndroidPath.Direction.CW)
    }
    canvas.save()
    canvas.clipPath(clipPath)

    if (artwork != null && !artwork.isRecycled && artwork.width > 0 && artwork.height > 0) {
        // Center-crop source rect
        val srcRatio = artwork.width.toFloat() / artwork.height.toFloat()
        val dstRatio = rect.width() / rect.height()
        val srcRect = if (srcRatio > dstRatio) {
            val cropW = (artwork.height * dstRatio).roundToInt().coerceAtLeast(1)
            val left = ((artwork.width - cropW) / 2).coerceAtLeast(0)
            AndroidRect(left, 0, left + cropW, artwork.height)
        } else {
            val cropH = (artwork.width / dstRatio).roundToInt().coerceAtLeast(1)
            val top = ((artwork.height - cropH) / 2).coerceAtLeast(0)
            AndroidRect(0, top, artwork.width, top + cropH)
        }
        val bmpPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG or AndroidPaint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(artwork, srcRect, rect, bmpPaint)
    } else {
        // Procedural geometric album plate fallback
        val seed = parseSafeHexColor(track.artSeedColorHex, palette.accent).toArgb()
        val acc = parseSafeHexColor(track.artAccentColorHex, palette.accentAlt).toArgb()
        val darkSeed = shiftBrightness(Color(seed), 0.32f).toArgb()
        val bgPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            shader = AndroidLinearGradient(
                rect.left, rect.top, rect.right, rect.bottom,
                intArrayOf(seed, acc, darkSeed),
                floatArrayOf(0f, 0.55f, 1f),
                AndroidShader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, bgPaint)

        val orbPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            shader = AndroidRadialGradient(
                rect.left + rect.width() * 0.30f,
                rect.top + rect.height() * 0.28f,
                rect.width() * 0.70f,
                intArrayOf(withAlphaArgb(AndroidColor.WHITE, 0.36f), AndroidColor.TRANSPARENT),
                floatArrayOf(0f, 1f),
                AndroidShader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(
            rect.left + rect.width() * 0.30f,
            rect.top + rect.height() * 0.28f,
            rect.width() * 0.70f,
            orbPaint
        )
        val ringPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.STROKE
            strokeWidth = rect.width() * 0.032f
            color = withAlphaArgb(AndroidColor.BLACK, 0.22f)
        }
        canvas.drawCircle(rect.centerX(), rect.centerY(), rect.width() * 0.34f, ringPaint)
        val dotPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = withAlphaArgb(AndroidColor.WHITE, 0.36f)
        }
        canvas.drawCircle(rect.centerX(), rect.centerY(), rect.width() * 0.12f, dotPaint)
    }

    canvas.restore()

    if (borderStrokePx > 0f && AndroidColor.alpha(borderColorArgb) > 0) {
        val borderPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.STROKE
            strokeWidth = borderStrokePx
            color = borderColorArgb
        }
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, borderPaint)
    }
}

private fun buildStaticLayout(
    text: String,
    paint: TextPaint,
    widthPx: Int,
    alignment: Layout.Alignment,
    lineSpacingMult: Float = 1.18f
): StaticLayout {
    return StaticLayout.Builder
        .obtain(text, 0, text.length, paint, widthPx.coerceAtLeast(60))
        .setAlignment(alignment)
        .setLineSpacing(0f, lineSpacingMult)
        .setIncludePad(false)
        .build()
}

private fun drawWrappedLyricsBlock(
    canvas: AndroidCanvas,
    bounds: AndroidRectF,
    state: LyricShareRenderState,
    typeface: Typeface,
    primaryArgb: Int,
    secondaryArgb: Int,
    accentArgb: Int,
    maxFontPx: Float = 68f,
    minFontPx: Float = 28f,
    showAccentBar: Boolean = false,
    verticalCenter: Boolean = true,
    neonGlowColorArgb: Int? = null
): Float {
    val lines = state.selectedLines.ifEmpty { listOf(state.track.title.ifBlank { "BOUNZE!" }) }
    val barOffset = if (showAccentBar && state.alignment == LyricShareAlignment.LEFT) 30f else 0f
    val textWidth = (bounds.width() - barOffset).roundToInt().coerceAtLeast(120)
    val layoutAlign = if (state.alignment == LyricShareAlignment.CENTER) {
        Layout.Alignment.ALIGN_CENTER
    } else {
        Layout.Alignment.ALIGN_NORMAL
    }

    // Dynamic auto-size loop to guarantee zero overflow or clipping inside bounds
    var fontSize = maxFontPx
    var layouts: List<StaticLayout> = emptyList()
    var lineGap = 18f
    var totalHeight = 0f

    while (fontSize >= minFontPx) {
        lineGap = fontSize * 0.34f
        val tp = TextPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            this.textSize = fontSize
        }
        val built = lines.map { line ->
            buildStaticLayout(line, tp, textWidth, layoutAlign, 1.18f)
        }
        val h = built.sumOf { it.height }.toFloat() + lineGap * (built.size - 1).coerceAtLeast(0)
        layouts = built
        totalHeight = h
        if (h <= bounds.height() * 0.96f || fontSize <= minFontPx) break
        fontSize -= 3f
    }

    val startY = if (verticalCenter) {
        bounds.top + ((bounds.height() - totalHeight) / 2f).coerceAtLeast(0f)
    } else {
        bounds.top
    }

    // Optional luminous left accent quote bar
    if (showAccentBar && state.alignment == LyricShareAlignment.LEFT) {
        val barRect = AndroidRectF(
            bounds.left,
            startY + 4f,
            bounds.left + 10f,
            (startY + totalHeight - 4f).coerceAtLeast(startY + 44f)
        )
        val barPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            shader = AndroidLinearGradient(
                barRect.left, barRect.top, barRect.left, barRect.bottom,
                intArrayOf(accentArgb, withAlphaArgb(accentArgb, 0.22f)),
                floatArrayOf(0f, 1f),
                AndroidShader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(barRect, 5f, 5f, barPaint)
    }

    var cursorY = startY
    lines.forEachIndexed { idx, line ->
        val isHighlight = idx == 0 || (lines.size >= 3 && idx == lines.lastIndex)
        val tp = TextPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            this.textSize = fontSize
            this.color = if (isHighlight) primaryArgb else secondaryArgb
            if (neonGlowColorArgb != null && isHighlight) {
                setShadowLayer(22f, 0f, 0f, withAlphaArgb(neonGlowColorArgb, 0.65f))
            }
        }
        val sl = buildStaticLayout(line, tp, textWidth, layoutAlign, 1.18f)
        canvas.save()
        canvas.translate(bounds.left + barOffset, cursorY)
        sl.draw(canvas)
        canvas.restore()
        cursorY += sl.height + lineGap
    }

    return startY + totalHeight
}

private fun drawTruncatedSingleLine(
    canvas: AndroidCanvas,
    text: String,
    x: Float,
    baselineY: Float,
    maxWidth: Float,
    paint: AndroidPaint
) {
    if (text.isEmpty() || maxWidth <= 10f) return
    val measured = paint.measureText(text)
    if (measured <= maxWidth) {
        canvas.drawText(text, x, baselineY, paint)
        return
    }
    var end = text.length
    while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
        end--
    }
    canvas.drawText(text.substring(0, end) + "…", x, baselineY, paint)
}

private fun drawBadgePillBitmap(
    canvas: AndroidCanvas,
    left: Float,
    top: Float,
    text: String,
    bgArgb: Int,
    borderArgb: Int,
    textArgb: Int,
    textSizePx: Float,
    typeface: Typeface,
    padH: Float = 24f,
    padV: Float = 13f
): Float {
    val tp = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        this.typeface = typeface
        this.textSize = textSizePx
        this.color = textArgb
    }
    val textW = tp.measureText(text)
    val fm = tp.fontMetrics
    val textH = fm.descent - fm.ascent
    val rect = AndroidRectF(left, top, left + textW + padH * 2f, top + textH + padV * 2f)
    val radius = rect.height() / 2f

    val bgPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { color = bgArgb }
    canvas.drawRoundRect(rect, radius, radius, bgPaint)

    if (AndroidColor.alpha(borderArgb) > 0) {
        val borderPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.STROKE
            strokeWidth = 2.2f
            color = borderArgb
        }
        canvas.drawRoundRect(rect, radius, radius, borderPaint)
    }

    val baseline = rect.centerY() - (fm.ascent + fm.descent) / 2f
    canvas.drawText(text, rect.left + padH, baseline, tp)
    return rect.right
}

/**
 * High-DPI 1080px Android Canvas Master Bitmap Renderer for all 8 BOUNZE! Lyric Share Templates.
 * Safe to run on [Dispatchers.IO].
 */
fun renderLyricShareCardBitmap(
    context: Context,
    state: LyricShareRenderState
): Bitmap {
    val w = state.aspect.exportWidth
    val h = state.aspect.exportHeight
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bmp)
    val fonts = loadStudioTypefaces(context)
    val palette = resolveSharePalette(state.colorway, state.track, state.template)
    val artwork = if (state.showAlbumArt) loadAlbumArtworkSafely(context, state.track.artUri, 900) else null

    try {
        when (state.template) {
            LyricShareTemplate.FROSTED_GLASS -> drawFrostedGlassBitmap(canvas, w, h, state, palette, fonts, artwork)
            LyricShareTemplate.VINYL_SLEEVE -> drawVinylSleeveBitmap(canvas, w, h, state, palette, fonts, artwork)
            LyricShareTemplate.CONCERT_TICKET -> drawConcertTicketBitmap(canvas, w, h, state, palette, fonts, artwork)
            LyricShareTemplate.LIQUID_MESH -> drawLiquidMeshBitmap(canvas, w, h, state, palette, fonts, artwork)
            LyricShareTemplate.SWISS_EDITORIAL -> drawSwissEditorialBitmap(canvas, w, h, state, palette, fonts, artwork)
            LyricShareTemplate.POLAROID_PRINT -> drawPolaroidPrintBitmap(canvas, w, h, state, palette, fonts, artwork)
            LyricShareTemplate.CASSETTE_JCARD -> drawCassetteJCardBitmap(canvas, w, h, state, palette, fonts, artwork)
            LyricShareTemplate.OLED_NEON -> drawOledNeonBitmap(canvas, w, h, state, palette, fonts, artwork)
        }
    } finally {
        if (artwork != null && !artwork.isRecycled) {
            artwork.recycle()
        }
    }
    return bmp
}

// -----------------------------------------------------------------------------------------
// BITMAP RENDERER 1: FROSTED GLASS
// -----------------------------------------------------------------------------------------
private fun drawFrostedGlassBitmap(
    canvas: AndroidCanvas,
    w: Int,
    h: Int,
    state: LyricShareRenderState,
    palette: ResolvedSharePalette,
    fonts: StudioTypefaceBundle,
    artwork: Bitmap?
) {
    val wf = w.toFloat()
    val hf = h.toFloat()
    val seedArgb = parseSafeHexColor(state.track.artSeedColorHex, palette.accent).toArgb()

    // 1. Multi-stop gradient aura backdrop
    val bgPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        shader = AndroidLinearGradient(
            0f, 0f, 0f, hf,
            intArrayOf(palette.bgTop.toArgb(), palette.bgMid.toArgb(), palette.bgBottom.toArgb()),
            floatArrayOf(0f, 0.52f, 1f),
            AndroidShader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, wf, hf, bgPaint)

    // 2. Ambient luminous aura mesh orbs
    fun drawOrb(cx: Float, cy: Float, radius: Float, argb: Int, alpha: Float) {
        val p = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            shader = AndroidRadialGradient(
                cx, cy, radius,
                intArrayOf(withAlphaArgb(argb, alpha), withAlphaArgb(argb, alpha * 0.25f), AndroidColor.TRANSPARENT),
                floatArrayOf(0f, 0.55f, 1f),
                AndroidShader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, radius, p)
    }
    drawOrb(wf * 0.16f, hf * 0.18f, wf * 0.82f, palette.accent.toArgb(), 0.65f)
    drawOrb(wf * 0.86f, hf * 0.78f, wf * 0.85f, palette.accentAlt.toArgb(), 0.58f)
    drawOrb(wf * 0.74f, hf * 0.24f, wf * 0.62f, seedArgb, 0.44f)

    // Architectural studio micro-dot mesh
    val dotPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = withAlphaArgb(AndroidColor.WHITE, if (palette.isDark) 0.055f else 0.10f)
    }
    val step = 64f
    var dy = step
    while (dy < hf) {
        var dx = step
        while (dx < wf) {
            canvas.drawCircle(dx, dy, 2.4f, dotPaint)
            dx += step
        }
        dy += step
    }

    // 3. Centered Frosted Editorial Glass Card
    val cardMarginX = 64f
    val cardH = when (state.aspect) {
        LyricShareAspect.STORY_9_16 -> hf * 0.68f
        LyricShareAspect.POST_4_5 -> hf * 0.78f
        LyricShareAspect.SQUARE_1_1 -> hf * 0.84f
    }
    val cardTop = (hf - cardH) / 2f
    val cardRect = AndroidRectF(cardMarginX, cardTop, wf - cardMarginX, cardTop + cardH)
    val cardCorner = 66f

    // Soft glass drop shadow
    val shadowPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = withAlphaArgb(AndroidColor.BLACK, 0.28f)
        setShadowLayer(48f, 0f, 22f, withAlphaArgb(AndroidColor.BLACK, 0.42f))
    }
    canvas.drawRoundRect(cardRect, cardCorner, cardCorner, shadowPaint)

    // Translucent frosted glass fill
    val glassFillTop = if (palette.isDark) withAlphaArgb(AndroidColor.WHITE, 0.14f) else withAlphaArgb(AndroidColor.WHITE, 0.72f)
    val glassFillMid = withAlphaArgb(palette.cardSurface.toArgb(), if (palette.isDark) 0.56f else 0.78f)
    val glassFillBot = if (palette.isDark) withAlphaArgb(AndroidColor.WHITE, 0.08f) else withAlphaArgb(AndroidColor.WHITE, 0.60f)
    val cardPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        shader = AndroidLinearGradient(
            cardRect.left, cardRect.top, cardRect.right, cardRect.bottom,
            intArrayOf(glassFillTop, glassFillMid, glassFillBot),
            floatArrayOf(0f, 0.5f, 1f),
            AndroidShader.TileMode.CLAMP
        )
    }
    canvas.drawRoundRect(cardRect, cardCorner, cardCorner, cardPaint)

    // Diagonal specular glass sheen inside card clip
    canvas.save()
    val clipCard = AndroidPath().apply { addRoundRect(cardRect, cardCorner, cardCorner, AndroidPath.Direction.CW) }
    canvas.clipPath(clipCard)
    val sheenPath = AndroidPath().apply {
        moveTo(cardRect.left, cardRect.top + cardRect.height() * 0.24f)
        lineTo(cardRect.left + cardRect.width() * 0.42f, cardRect.top)
        lineTo(cardRect.left + cardRect.width() * 0.68f, cardRect.top)
        lineTo(cardRect.left, cardRect.top + cardRect.height() * 0.48f)
        close()
    }
    val sheenPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        shader = AndroidLinearGradient(
            cardRect.left, cardRect.top, cardRect.left + cardRect.width() * 0.55f, cardRect.top + cardRect.height() * 0.42f,
            intArrayOf(withAlphaArgb(AndroidColor.WHITE, if (palette.isDark) 0.13f else 0.30f), AndroidColor.TRANSPARENT),
            floatArrayOf(0f, 1f),
            AndroidShader.TileMode.CLAMP
        )
    }
    canvas.drawPath(sheenPath, sheenPaint)
    canvas.restore()

    // Specular hairline glass rim
    val rimPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        strokeWidth = 3.5f
        shader = AndroidLinearGradient(
            cardRect.left, cardRect.top, cardRect.right, cardRect.bottom,
            intArrayOf(
                withAlphaArgb(AndroidColor.WHITE, if (palette.isDark) 0.50f else 0.94f),
                withAlphaArgb(palette.accent.toArgb(), 0.35f),
                withAlphaArgb(AndroidColor.WHITE, 0.14f)
            ),
            floatArrayOf(0f, 0.5f, 1f),
            AndroidShader.TileMode.CLAMP
        )
    }
    canvas.drawRoundRect(cardRect, cardCorner, cardCorner, rimPaint)

    // 4. Card Content
    val pad = 58f
    val glassInk = if (palette.isDark) 0xFFF9FAFF.toInt() else 0xFF121318.toInt()
    val glassSub = withAlphaArgb(glassInk, 0.78f)
    val glassMuted = withAlphaArgb(glassInk, 0.56f)

    // Header Row: Album Art + Track/Artist + BPM Pill
    val headerTop = cardRect.top + pad
    val artSize = 136f
    val textLeft = if (state.showAlbumArt) {
        val artRect = AndroidRectF(cardRect.left + pad, headerTop, cardRect.left + pad + artSize, headerTop + artSize)
        drawAlbumCoverRounded(canvas, artRect, 28f, artwork, state.track, palette)
        artRect.right + 32f
    } else {
        cardRect.left + pad
    }

    val bpmText = "${state.track.bpm.coerceIn(60, 200)} BPM"
    val bpmPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = fonts.mono
        textSize = 24f
    }
    val bpmPillW = bpmPaint.measureText(bpmText) + 46f
    drawBadgePillBitmap(
        canvas = canvas,
        left = cardRect.right - pad - bpmPillW,
        top = headerTop + 40f,
        text = bpmText,
        bgArgb = withAlphaArgb(palette.accent.toArgb(), 0.22f),
        borderArgb = withAlphaArgb(palette.accent.toArgb(), 0.52f),
        textArgb = glassInk,
        textSizePx = 24f,
        typeface = fonts.mono,
        padH = 22f,
        padV = 12f
    )

    val titleMaxW = (cardRect.right - pad - bpmPillW - 20f - textLeft).coerceAtLeast(180f)
    val titlePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = fonts.display
        textSize = 38f
        color = glassInk
    }
    val artistPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = fonts.clean
        textSize = 30f
        color = glassSub
    }
    drawTruncatedSingleLine(canvas, state.track.title.ifBlank { "Untitled Track" }, textLeft, headerTop + 56f, titleMaxW, titlePaint)
    drawTruncatedSingleLine(canvas, state.track.artist.ifBlank { "Unknown Artist" }, textLeft, headerTop + 104f, titleMaxW, artistPaint)

    // Hairline divider
    val divY = headerTop + (if (state.showAlbumArt) artSize else 120f) + 38f
    val divPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = 2.5f
        shader = AndroidLinearGradient(
            cardRect.left + pad, divY, cardRect.right - pad, divY,
            intArrayOf(AndroidColor.TRANSPARENT, withAlphaArgb(glassInk, 0.26f), AndroidColor.TRANSPARENT),
            floatArrayOf(0f, 0.5f, 1f),
            AndroidShader.TileMode.CLAMP
        )
    }
    canvas.drawLine(cardRect.left + pad, divY, cardRect.right - pad, divY, divPaint)

    // Active Lyric Quote Block
    val footerTop = cardRect.bottom - pad - 54f
    val lyricBounds = AndroidRectF(cardRect.left + pad, divY + 34f, cardRect.right - pad, footerTop - 32f)
    drawWrappedLyricsBlock(
        canvas = canvas,
        bounds = lyricBounds,
        state = state,
        typeface = fonts.forSelection(state.typography),
        primaryArgb = glassInk,
        secondaryArgb = glassSub,
        accentArgb = palette.accent.toArgb(),
        maxFontPx = 64f,
        minFontPx = 30f,
        showAccentBar = true
    )

    // Footer: Audio-spec pill + BOUNZE! wordmark
    if (state.showHiResSpec) {
        drawBadgePillBitmap(
            canvas = canvas,
            left = cardRect.left + pad,
            top = footerTop,
            text = formatHiResSpec(state.track),
            bgArgb = withAlphaArgb(glassInk, 0.09f),
            borderArgb = withAlphaArgb(glassInk, 0.20f),
            textArgb = glassMuted,
            textSizePx = 23f,
            typeface = fonts.mono,
            padH = 22f,
            padV = 12f
        )
    }

    if (state.showBounzeStamp) {
        val accentArgb = palette.accent.toArgb()
        val inkArgb = 0xFF0E1016.toInt()
        val mascotSize = 48f
        val mascotRight = cardRect.right - pad
        val mascotLeft = mascotRight - mascotSize
        val mascotTop = footerTop + 2f
        val mBody = RectF(mascotLeft, mascotTop + 8f, mascotRight, mascotTop + mascotSize)
        canvas.drawArc(
            RectF(mascotLeft - 4f, mascotTop - 2f, mascotRight + 4f, mascotTop + 34f),
            180f, 180f, false,
            AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                color = glassInk; style = AndroidPaint.Style.STROKE; strokeWidth = 5f
            }
        )
        canvas.drawRoundRect(mBody, 12f, 12f, AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { color = accentArgb })
        val eyeP = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { color = inkArgb }
        canvas.drawCircle(mascotLeft + 16f, mascotTop + 26f, 3.2f, eyeP)
        canvas.drawCircle(mascotLeft + 32f, mascotTop + 26f, 3.2f, eyeP)
        canvas.drawArc(
            RectF(mascotLeft + 16f, mascotTop + 29f, mascotLeft + 32f, mascotTop + 40f),
            15f, 150f, false,
            AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                color = inkArgb; style = AndroidPaint.Style.STROKE; strokeWidth = 3f
            }
        )

        val brandPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.display
            textSize = 30f
            letterSpacing = 0.08f
            color = accentArgb
            textAlign = AndroidPaint.Align.RIGHT
        }
        val textRight = mascotLeft - 14f
        canvas.drawText("BOUNZE!", textRight, footerTop + 36f, brandPaint)

        // 3-Bar BOUNZE! Icon Emblem directly left of wordmark
        val textW = brandPaint.measureText("BOUNZE!")
        val iconSize = 40f
        val iconRight = textRight - textW - 12f
        val iconRect = RectF(iconRight - iconSize, footerTop + 6f, iconRight, footerTop + 6f + iconSize)
        canvas.drawRoundRect(iconRect, 11f, 11f, AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { color = accentArgb })
        canvas.drawRoundRect(RectF(iconRect.left + 8f, iconRect.top + 14f, iconRect.left + 14f, iconRect.bottom - 8f), 3f, 3f, eyeP)
        canvas.drawRoundRect(RectF(iconRect.left + 17f, iconRect.top + 8f, iconRect.left + 23f, iconRect.bottom - 8f), 3f, 3f, eyeP)
        canvas.drawRoundRect(RectF(iconRect.left + 26f, iconRect.top + 12f, iconRect.left + 32f, iconRect.bottom - 8f), 3f, 3f, eyeP)
    }
}

// -----------------------------------------------------------------------------------------
// BITMAP RENDERER 2: VINYL SLEEVE
// -----------------------------------------------------------------------------------------
private fun drawVinylSleeveBitmap(
    canvas: AndroidCanvas,
    w: Int,
    h: Int,
    state: LyricShareRenderState,
    palette: ResolvedSharePalette,
    fonts: StudioTypefaceBundle,
    artwork: Bitmap?
) {
    val wf = w.toFloat()
    val hf = h.toFloat()

    // 1. Acoustic studio surface backdrop
    val bgPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        shader = AndroidLinearGradient(
            0f, 0f, 0f, hf,
            intArrayOf(
                shiftBrightness(palette.bgTop, 0.85f).toArgb(),
                palette.bgMid.toArgb(),
                shiftBrightness(palette.bgBottom, 0.68f).toArgb()
            ),
            floatArrayOf(0f, 0.5f, 1f),
            AndroidShader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, wf, hf, bgPaint)

    // 2. Oversized 33 RPM Spun Vinyl Record Peeking Behind Sleeve
    val discR = wf * 0.44f
    val discCx = wf * 0.74f
    val discCy = hf * 0.25f

    // Spotlight glow
    val glowPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        shader = AndroidRadialGradient(
            discCx, discCy, discR * 1.45f,
            intArrayOf(withAlphaArgb(palette.accent.toArgb(), 0.34f), AndroidColor.TRANSPARENT),
            floatArrayOf(0f, 1f),
            AndroidShader.TileMode.CLAMP
        )
    }
    canvas.drawCircle(discCx, discCy, discR * 1.45f, glowPaint)

    // Vinyl drop shadow
    val discShadow = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = withAlphaArgb(AndroidColor.BLACK, 0.58f)
    }
    canvas.drawCircle(discCx + 12f, discCy + 28f, discR, discShadow)

    // Pitch-black PVC vinyl disc
    val vinylBase = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { color = 0xFF0A0A0D.toInt() }
    canvas.drawCircle(discCx, discCy, discR, vinylBase)

    // Anisotropic diffraction specular cones
    val diffPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        shader = AndroidSweepGradient(
            discCx, discCy,
            intArrayOf(
                withAlphaArgb(AndroidColor.WHITE, 0.04f),
                withAlphaArgb(AndroidColor.WHITE, 0.28f),
                withAlphaArgb(AndroidColor.WHITE, 0.03f),
                withAlphaArgb(AndroidColor.WHITE, 0.02f),
                withAlphaArgb(AndroidColor.WHITE, 0.25f),
                withAlphaArgb(AndroidColor.WHITE, 0.03f),
                withAlphaArgb(AndroidColor.WHITE, 0.04f)
            ),
            floatArrayOf(0f, 0.12f, 0.22f, 0.48f, 0.62f, 0.72f, 1f)
        )
    }
    canvas.drawCircle(discCx, discCy, discR * 0.97f, diffPaint)

    // 44 concentric micro-grooves + track separator bands
    val groovePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
    }
    for (g in 1..44) {
        val frac = 0.35f + (g / 44f) * 0.61f
        val isBreak = g == 14 || g == 29
        groovePaint.color = withAlphaArgb(AndroidColor.WHITE, if (isBreak) 0.16f else 0.07f)
        groovePaint.strokeWidth = if (isBreak) 3.8f else 1.5f
        canvas.drawCircle(discCx, discCy, discR * frac, groovePaint)
    }

    // Chamfered vinyl outer edge
    groovePaint.color = withAlphaArgb(AndroidColor.WHITE, 0.24f)
    groovePaint.strokeWidth = 3f
    canvas.drawCircle(discCx, discCy, discR - 2f, groovePaint)

    // Center pressing paper label + spindle hole
    val labelColor = parseSafeHexColor(state.track.artSeedColorHex, palette.accent).toArgb()
    val labelPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { color = labelColor }
    canvas.drawCircle(discCx, discCy, discR * 0.33f, labelPaint)
    groovePaint.color = withAlphaArgb(AndroidColor.BLACK, 0.28f)
    groovePaint.strokeWidth = 3f
    canvas.drawCircle(discCx, discCy, discR * 0.26f, groovePaint)
    val spindlePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { color = 0xFF0A0A0D.toInt() }
    canvas.drawCircle(discCx, discCy, discR * 0.065f, spindlePaint)
    groovePaint.color = withAlphaArgb(AndroidColor.WHITE, 0.50f)
    groovePaint.strokeWidth = 2.4f
    canvas.drawCircle(discCx, discCy, discR * 0.065f, groovePaint)

    // 3. Matte Archival Record Sleeve Jacket
    val sleeveColor = if (palette.isDark) Color(0xFF181615) else Color(0xFFF2EBDC)
    val sleeveInk = ensureReadableInk(palette.inkPrimary, sleeveColor, 5.2f).toArgb()
    val sleeveSub = withAlphaArgb(sleeveInk, 0.78f)
    val sleeveMuted = withAlphaArgb(sleeveInk, 0.56f)

    val sleeveTop = when (state.aspect) {
        LyricShareAspect.STORY_9_16 -> hf * 0.20f
        LyricShareAspect.POST_4_5 -> hf * 0.16f
        LyricShareAspect.SQUARE_1_1 -> hf * 0.15f
    }
    val sleeveRect = AndroidRectF(48f, sleeveTop, wf - 90f, hf - 62f)
    val sleeveShadow = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = withAlphaArgb(AndroidColor.BLACK, 0.45f)
        setShadowLayer(44f, 12f, 22f, withAlphaArgb(AndroidColor.BLACK, 0.55f))
    }
    canvas.drawRoundRect(sleeveRect, 20f, 20f, sleeveShadow)

    val sleevePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { color = sleeveColor.toArgb() }
    canvas.drawRoundRect(sleeveRect, 20f, 20f, sleevePaint)

    // Sleeve spine crease + cardboard ringwear impression
    val creasePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = withAlphaArgb(sleeveInk, 0.16f)
        strokeWidth = 3.5f
    }
    canvas.drawLine(sleeveRect.left + 32f, sleeveRect.top, sleeveRect.left + 32f, sleeveRect.bottom, creasePaint)
    val ringwearPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        strokeWidth = 34f
        color = withAlphaArgb(sleeveInk, 0.045f)
    }
    canvas.save()
    canvas.clipRect(sleeveRect)
    canvas.drawCircle(sleeveRect.centerX() + 18f, sleeveRect.centerY(), sleeveRect.width() * 0.48f, ringwearPaint)
    canvas.restore()

    val borderPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        strokeWidth = 2.8f
        color = withAlphaArgb(sleeveInk, 0.22f)
    }
    canvas.drawRoundRect(sleeveRect, 20f, 20f, borderPaint)

    // Sleeve Typography & Content
    val padL = sleeveRect.left + 68f
    val padR = sleeveRect.right - 56f
    val topY = sleeveRect.top + 58f

    val artSize = 152f
    val metaMaxW = if (state.showAlbumArt) {
        val artRect = AndroidRectF(padR - artSize, topY, padR, topY + artSize)
        drawAlbumCoverRounded(canvas, artRect, 12f, artwork, state.track, palette, withAlphaArgb(sleeveInk, 0.28f), 3f)
        artRect.left - 28f - padL
    } else {
        padR - padL
    }

    val catPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = fonts.mono
        textSize = 24f
        color = palette.accent.toArgb()
        letterSpacing = 0.08f
    }
    val albumPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = fonts.display
        textSize = 38f
        color = sleeveInk
    }
    val subPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = fonts.mono
        textSize = 26f
        color = sleeveMuted
    }
    drawTruncatedSingleLine(canvas, "STEREO · 33⅓ RPM · ${deriveCatalogCode(state.track)}", padL, topY + 26f, metaMaxW, catPaint)
    drawTruncatedSingleLine(canvas, state.track.album.ifBlank { state.track.title }.uppercase(Locale.US), padL, topY + 78f, metaMaxW, albumPaint)
    drawTruncatedSingleLine(canvas, "${state.track.artist.ifBlank { "Unknown Artist" }} · ${state.track.bpm.coerceIn(60, 200)} BPM", padL, topY + 124f, metaMaxW, subPaint)

    // Accent editorial bar above lyrics
    val quoteBarY = topY + 196f
    val accPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { color = palette.accent.toArgb() }
    canvas.drawRect(padL, quoteBarY, padL + 108f, quoteBarY + 8f, accPaint)

    val footerY = sleeveRect.bottom - 94f
    val lyricRect = AndroidRectF(padL, quoteBarY + 34f, padR, footerY - 34f)
    drawWrappedLyricsBlock(
        canvas = canvas,
        bounds = lyricRect,
        state = state,
        typeface = fonts.forSelection(state.typography),
        primaryArgb = sleeveInk,
        secondaryArgb = sleeveSub,
        accentArgb = palette.accent.toArgb(),
        maxFontPx = 62f,
        minFontPx = 28f
    )

    // Sleeve Footer Rule + Spec + BOUNZE! PRESSING
    val rulePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = withAlphaArgb(sleeveInk, 0.20f)
        strokeWidth = 2.4f
    }
    canvas.drawLine(padL, footerY, padR, footerY, rulePaint)

    val footSpecPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = fonts.mono
        textSize = 23f
        color = sleeveMuted
    }
    val leftFoot = if (state.showHiResSpec) formatHiResSpec(state.track) else state.track.title
    drawTruncatedSingleLine(canvas, leftFoot, padL, footerY + 46f, (padR - padL) * 0.62f, footSpecPaint)

    if (state.showBounzeStamp) {
        val pressPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.mono
            textSize = 24f
            letterSpacing = 0.08f
            color = sleeveInk
            textAlign = AndroidPaint.Align.RIGHT
        }
        canvas.drawText("BOUNZE! PRESSING", padR, footerY + 46f, pressPaint)
    }
}

// -----------------------------------------------------------------------------------------
// BITMAP RENDERER 3: CONCERT TICKET (Perforated VIP Stub + Foil Crest + Vertical UPC Barcode)
// -----------------------------------------------------------------------------------------
private fun drawConcertTicketBitmap(
    canvas: AndroidCanvas,
    w: Int,
    h: Int,
    state: LyricShareRenderState,
    palette: ResolvedSharePalette,
    fonts: StudioTypefaceBundle,
    artwork: Bitmap?
) {
    val wf = w.toFloat()
    val hf = h.toFloat()
    val (sec, rowLabel, seatLabel) = deriveTicketSectionRowSeat(state.track)
    val barcode = deriveBarcodeModules(state.track, 40)

    // 1. Studio Backdrop
    val bgPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        shader = AndroidLinearGradient(
            0f, 0f, 0f, hf,
            intArrayOf(palette.bgTop.toArgb(), palette.bgMid.toArgb(), palette.bgBottom.toArgb()),
            floatArrayOf(0f, 0.5f, 1f),
            AndroidShader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, wf, hf, bgPaint)

    val foilHalo = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        shader = AndroidRadialGradient(
            wf * 0.5f, hf * 0.35f, wf * 0.85f,
            intArrayOf(withAlphaArgb(palette.foilStart.toArgb(), 0.24f), AndroidColor.TRANSPARENT),
            floatArrayOf(0f, 1f),
            AndroidShader.TileMode.CLAMP
        )
    }
    canvas.drawCircle(wf * 0.5f, hf * 0.35f, wf * 0.85f, foilHalo)

    // 2. Perforated Ticket Contour with Semicircular Side Tear Notches
    val padX = 58f
    val padY = 64f
    val tL = padX
    val tT = padY
    val tR = wf - padX
    val tB = hf - padY
    val tW = tR - tL
    val tH = tB - tT
    val notchY = tT + tH * 0.72f
    val notchR = 40f
    val corner = 44f

    val ticketPath = AndroidPath().apply {
        moveTo(tL + corner, tT)
        lineTo(tR - corner, tT)
        quadTo(tR, tT, tR, tT + corner)
        lineTo(tR, notchY - notchR)
        cubicTo(tR - notchR * 1.15f, notchY - notchR, tR - notchR * 1.15f, notchY + notchR, tR, notchY + notchR)
        lineTo(tR, tB - corner)
        quadTo(tR, tB, tR - corner, tB)
        lineTo(tL + corner, tB)
        quadTo(tL, tB, tL, tB - corner)
        lineTo(tL, notchY + notchR)
        cubicTo(tL + notchR * 1.15f, notchY + notchR, tL + notchR * 1.15f, notchY - notchR, tL, notchY - notchR)
        lineTo(tL, tT + corner)
        quadTo(tL, tT, tL + corner, tT)
        close()
    }

    val ticketPaper = if (palette.isDark) Color(0xFF171923) else Color(0xFFFDF8EC)
    val ticketInk = ensureReadableInk(palette.inkPrimary, ticketPaper, 5.2f).toArgb()
    val ticketSub = withAlphaArgb(ticketInk, 0.78f)
    val ticketMuted = withAlphaArgb(ticketInk, 0.56f)

    // Elevation shadow
    val shadowPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = withAlphaArgb(AndroidColor.BLACK, 0.42f)
        setShadowLayer(42f, 0f, 20f, withAlphaArgb(AndroidColor.BLACK, 0.50f))
    }
    canvas.drawPath(ticketPath, shadowPaint)

    // Paper stock fill
    val stockPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { color = ticketPaper.toArgb() }
    canvas.drawPath(ticketPath, stockPaint)

    // Holographic gold/silver top foil band
    canvas.save()
    canvas.clipPath(ticketPath)
    val foilBandPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        shader = AndroidLinearGradient(
            tL, tT, tR, tT,
            intArrayOf(palette.foilStart.toArgb(), palette.foilMid.toArgb(), palette.foilEnd.toArgb(), palette.foilMid.toArgb()),
            floatArrayOf(0f, 0.35f, 0.72f, 1f),
            AndroidShader.TileMode.CLAMP
        )
    }
    canvas.drawRect(tL, tT, tR, tT + 30f, foilBandPaint)
    canvas.restore()

    // Foil border around ticket contour
    val outlinePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        strokeWidth = 3.5f
        color = withAlphaArgb(palette.foilStart.toArgb(), 0.62f)
    }
    canvas.drawPath(ticketPath, outlinePaint)

    // Dashed tear-off perforation line
    val dashPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        strokeWidth = 4f
        color = withAlphaArgb(ticketInk, 0.34f)
        pathEffect = AndroidDashPathEffect(floatArrayOf(20f, 16f), 0f)
    }
    canvas.drawLine(tL + notchR + 18f, notchY, tR - notchR - 18f, notchY, dashPaint)

    // 3. Holographic Foil Crest Seal (Top Right)
    val crestCx = tR - 92f
    val crestCy = tT + 114f
    val crestR = 46f
    val crestPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        shader = AndroidSweepGradient(
            crestCx, crestCy,
            intArrayOf(
                palette.foilStart.toArgb(),
                palette.foilMid.toArgb(),
                palette.foilEnd.toArgb(),
                palette.accent.toArgb(),
                palette.foilStart.toArgb()
            ),
            null
        )
    }
    canvas.drawCircle(crestCx, crestCy, crestR, crestPaint)
    val crestRing = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        strokeWidth = 3.2f
        color = withAlphaArgb(ticketPaper.toArgb(), 0.88f)
    }
    canvas.drawCircle(crestCx, crestCy, crestR * 0.64f, crestRing)
    for (i in 0 until 8) {
        val ang = (i * 45.0) * PI / 180.0
        canvas.drawLine(
            crestCx + (cos(ang) * crestR * 0.25f).toFloat(),
            crestCy + (sin(ang) * crestR * 0.25f).toFloat(),
            crestCx + (cos(ang) * crestR * 0.84f).toFloat(),
            crestCy + (sin(ang) * crestR * 0.84f).toFloat(),
            crestRing
        )
    }

    // 4. Upper Main Pass Header & Album Cover Stamp
    val innerPad = 52f
    val headTop = tT + 64f
    val artSize = 140f
    val textLeft = if (state.showAlbumArt) {
        val artRect = AndroidRectF(tL + innerPad, headTop, tL + innerPad + artSize, headTop + artSize)
        drawAlbumCoverRounded(canvas, artRect, 18f, artwork, state.track, palette, withAlphaArgb(palette.foilStart.toArgb(), 0.72f), 3.5f)
        artRect.right + 30f
    } else {
        tL + innerPad
    }
    val headMaxW = (crestCx - crestR - 24f - textLeft).coerceAtLeast(180f)
    val vipPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = fonts.mono
        textSize = 23f
        letterSpacing = 0.08f
        color = palette.foilEnd.toArgb()
    }
    val tTitlePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = fonts.display
        textSize = 38f
        color = ticketInk
    }
    val tArtistPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = fonts.clean
        textSize = 29f
        color = ticketMuted
    }
    drawTruncatedSingleLine(canvas, "ADMIT ONE · VIP SOUNDCHECK", textLeft, headTop + 28f, headMaxW, vipPaint)
    drawTruncatedSingleLine(canvas, state.track.title.ifBlank { "Untitled" }.uppercase(Locale.US), textLeft, headTop + 82f, headMaxW, tTitlePaint)
    drawTruncatedSingleLine(canvas, state.track.artist.ifBlank { "Unknown Artist" }, textLeft, headTop + 128f, headMaxW, tArtistPaint)

    // 5. Seat / Row / Section Strip above Tear Line
    val stripH = 104f
    val stripBottom = notchY - 38f
    val stripTop = stripBottom - stripH
    val stripRect = AndroidRectF(tL + innerPad, stripTop, tR - innerPad, stripBottom)
    val stripBg = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { color = withAlphaArgb(ticketInk, 0.06f) }
    val stripBorder = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        strokeWidth = 2.4f
        color = withAlphaArgb(ticketInk, 0.16f)
    }
    canvas.drawRoundRect(stripRect, 20f, 20f, stripBg)
    canvas.drawRoundRect(stripRect, 20f, 20f, stripBorder)

    val cols = listOf(
        "SECTION" to sec,
        "ROW" to rowLabel.removePrefix("ROW "),
        "SEAT" to seatLabel.removePrefix("SEAT "),
        "TEMPO" to "${state.track.bpm.coerceIn(60, 200)}"
    )
    val colW = stripRect.width() / cols.size
    val lblPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = fonts.mono
        textSize = 20f
        color = ticketMuted
        textAlign = AndroidPaint.Align.CENTER
    }
    val valPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = fonts.mono
        textSize = 31f
        color = ticketInk
        textAlign = AndroidPaint.Align.CENTER
    }
    cols.forEachIndexed { i, (l, v) ->
        val cx = stripRect.left + colW * i + colW / 2f
        canvas.drawText(l, cx, stripRect.top + 38f, lblPaint)
        canvas.drawText(v, cx, stripRect.top + 82f, valPaint)
    }

    // 6. Highlighted Lyric Verse Block
    val lyricBounds = AndroidRectF(tL + innerPad, headTop + artSize + 36f, tR - innerPad, stripTop - 32f)
    drawWrappedLyricsBlock(
        canvas = canvas,
        bounds = lyricBounds,
        state = state,
        typeface = fonts.forSelection(state.typography),
        primaryArgb = ticketInk,
        secondaryArgb = ticketSub,
        accentArgb = palette.accent.toArgb(),
        maxFontPx = 56f,
        minFontPx = 28f,
        showAccentBar = true
    )

    // 7. Lower Tear-Off Stub: Serial + Hi-Res Spec + Vertical Vector UPC Barcode
    val stubTop = notchY + 38f
    val stubBottom = tB - 44f
    val stubCenterY = (stubTop + stubBottom) / 2f
    val barcodeW = 310f
    val barcodeRect = AndroidRectF(tR - innerPad - barcodeW, stubTop + 10f, tR - innerPad, stubBottom - 26f)

    // Left stub metadata
    val stubLeft = tL + innerPad
    val stubMaxW = barcodeRect.left - 28f - stubLeft
    val serialPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = fonts.mono
        textSize = 32f
        color = ticketInk
    }
    val specPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = fonts.mono
        textSize = 23f
        color = ticketMuted
    }
    val brandPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = fonts.mono
        textSize = 26f
        letterSpacing = 0.08f
        color = palette.accent.toArgb()
    }
    drawTruncatedSingleLine(canvas, deriveCatalogCode(state.track), stubLeft, stubCenterY - 36f, stubMaxW, serialPaint)
    if (state.showHiResSpec) {
        drawTruncatedSingleLine(canvas, formatHiResSpec(state.track), stubLeft, stubCenterY + 6f, stubMaxW, specPaint)
    }
    if (state.showBounzeStamp) {
        drawTruncatedSingleLine(canvas, "BOUNZE! LIVE PASS", stubLeft, stubCenterY + 50f, stubMaxW, brandPaint)
    }

    // Crisp Vector UPC Barcode
    val barPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { color = ticketInk }
    val totalUnits = barcode.sum() + barcode.size * 0.85f
    val unitW = barcodeRect.width() / totalUnits
    var bx = barcodeRect.left
    barcode.forEachIndexed { idx, units ->
        val bw = units * unitW
        val isGuard = idx < 2 || idx >= barcode.size - 2
        val bh = if (isGuard) barcodeRect.height() else barcodeRect.height() * 0.84f
        canvas.drawRect(bx, barcodeRect.top, bx + bw, barcodeRect.top + bh, barPaint)
        bx += bw + unitW * 0.85f
    }
    val upcNumPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = fonts.mono
        textSize = 18f
        letterSpacing = 0.16f
        color = ticketMuted
        textAlign = AndroidPaint.Align.CENTER
    }
    canvas.drawText("0 84920 ${state.track.bpm.coerceIn(60, 200)} 9", barcodeRect.centerX(), stubBottom + 4f, upcNumPaint)
}

// -----------------------------------------------------------------------------------------
// BITMAP RENDERER 4: LIQUID MESH
// -----------------------------------------------------------------------------------------
private fun drawLiquidMeshBitmap(
    canvas: AndroidCanvas,
    w: Int,
    h: Int,
    state: LyricShareRenderState,
    palette: ResolvedSharePalette,
    fonts: StudioTypefaceBundle,
    artwork: Bitmap?
) {
    val wf = w.toFloat()
    val hf = h.toFloat()
    val seedArgb = parseSafeHexColor(state.track.artSeedColorHex, palette.accent).toArgb()
    val textInk = ensureReadableInk(Color.White, palette.bgMid, 4.5f).toArgb()
    val textSub = withAlphaArgb(textInk, 0.78f)

    // 1. Chromatic Gradient Base
    val bgPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        shader = AndroidLinearGradient(
            0f, 0f, wf, hf,
            intArrayOf(palette.bgTop.toArgb(), palette.bgMid.toArgb(), palette.bgBottom.toArgb()),
            floatArrayOf(0f, 0.5f, 1f),
            AndroidShader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, wf, hf, bgPaint)

    // 2. Flowing Multi-Orb Chromatic Mesh Blooms
    fun drawAuraOrb(cx: Float, cy: Float, r: Float, argb: Int, alpha: Float) {
        val p = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            shader = AndroidRadialGradient(
                cx, cy, r,
                intArrayOf(withAlphaArgb(argb, alpha), withAlphaArgb(argb, alpha * 0.22f), AndroidColor.TRANSPARENT),
                floatArrayOf(0f, 0.55f, 1f),
                AndroidShader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, r, p)
    }
    drawAuraOrb(wf * 0.15f, hf * 0.22f, wf * 0.90f, palette.accent.toArgb(), 0.80f)
    drawAuraOrb(wf * 0.88f, hf * 0.44f, wf * 0.82f, palette.accentAlt.toArgb(), 0.74f)
    drawAuraOrb(wf * 0.24f, hf * 0.84f, wf * 0.80f, seedArgb, 0.66f)

    // Liquid silk specular wave curve
    val wavePath = AndroidPath().apply {
        moveTo(-40f, hf * 0.62f)
        cubicTo(wf * 0.28f, hf * 0.48f, wf * 0.68f, hf * 0.74f, wf + 40f, hf * 0.56f)
    }
    val wavePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        strokeWidth = 6f
        shader = AndroidLinearGradient(
            0f, hf * 0.58f, wf, hf * 0.58f,
            intArrayOf(AndroidColor.TRANSPARENT, withAlphaArgb(AndroidColor.WHITE, 0.28f), AndroidColor.TRANSPARENT),
            floatArrayOf(0f, 0.5f, 1f),
            AndroidShader.TileMode.CLAMP
        )
    }
    canvas.drawPath(wavePath, wavePaint)

    val pad = 68f

    // 3. Top Header Pill + BOUNZE!
    val topPillLabel = if (state.showHiResSpec) formatHiResSpec(state.track) else "LIVE LYRIC"
    drawBadgePillBitmap(
        canvas = canvas,
        left = pad,
        top = pad,
        text = topPillLabel,
        bgArgb = withAlphaArgb(AndroidColor.WHITE, 0.16f),
        borderArgb = withAlphaArgb(AndroidColor.WHITE, 0.30f),
        textArgb = textInk,
        textSizePx = 24f,
        typeface = fonts.mono,
        padH = 26f,
        padV = 14f
    )
    if (state.showBounzeStamp) {
        val brandPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.display
            textSize = 32f
            letterSpacing = 0.12f
            color = withAlphaArgb(textInk, 0.92f)
            textAlign = AndroidPaint.Align.RIGHT
        }
        canvas.drawText("BOUNZE!", wf - pad, pad + 38f, brandPaint)
    }

    // 4. Translucent Glass Metadata Footer
    val footerH = 166f
    val footerRect = AndroidRectF(pad, hf - pad - footerH, wf - pad, hf - pad)
    val footBg = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = withAlphaArgb(AndroidColor.BLACK, if (palette.isDark) 0.36f else 0.22f)
    }
    val footBorder = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        strokeWidth = 2.8f
        color = withAlphaArgb(AndroidColor.WHITE, 0.26f)
    }
    canvas.drawRoundRect(footerRect, 48f, 48f, footBg)
    canvas.drawRoundRect(footerRect, 48f, 48f, footBorder)

    val artSize = 114f
    val fTextLeft = if (state.showAlbumArt) {
        val artRect = AndroidRectF(
            footerRect.left + 26f,
            footerRect.centerY() - artSize / 2f,
            footerRect.left + 26f + artSize,
            footerRect.centerY() + artSize / 2f
        )
        drawAlbumCoverRounded(canvas, artRect, 26f, artwork, state.track, palette)
        artRect.right + 28f
    } else {
        footerRect.left + 34f
    }

    val durText = formatDurationShort(state.track.durationMs)
    val durPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = fonts.mono
        textSize = 26f
        color = withAlphaArgb(AndroidColor.WHITE, 0.74f)
        textAlign = AndroidPaint.Align.RIGHT
    }
    canvas.drawText(durText, footerRect.right - 34f, footerRect.centerY() + 10f, durPaint)
    val fMaxW = (footerRect.right - 140f - fTextLeft).coerceAtLeast(180f)

    val fTitlePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = fonts.display
        textSize = 35f
        color = AndroidColor.WHITE
    }
    val fArtistPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = fonts.clean
        textSize = 28f
        color = withAlphaArgb(AndroidColor.WHITE, 0.80f)
    }
    drawTruncatedSingleLine(canvas, state.track.title.ifBlank { "Untitled" }, fTextLeft, footerRect.centerY() - 8f, fMaxW, fTitlePaint)
    drawTruncatedSingleLine(canvas, state.track.artist.ifBlank { "Unknown Artist" }, fTextLeft, footerRect.centerY() + 34f, fMaxW, fArtistPaint)

    // 5. Floating Luminous Lyrics + Glowing Highlight Bar
    val barW = 160f
    val barX = if (state.alignment == LyricShareAlignment.CENTER) (wf - barW) / 2f else pad
    val lyricAreaTop = pad + 120f
    val lyricAreaBot = footerRect.top - 64f
    val barRect = AndroidRectF(barX, lyricAreaTop + 18f, barX + barW, lyricAreaTop + 30f)
    val barPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        shader = AndroidLinearGradient(
            barRect.left, barRect.top, barRect.right, barRect.top,
            intArrayOf(AndroidColor.WHITE, palette.accent.toArgb()),
            floatArrayOf(0f, 1f),
            AndroidShader.TileMode.CLAMP
        )
        setShadowLayer(18f, 0f, 0f, withAlphaArgb(palette.accent.toArgb(), 0.72f))
    }
    canvas.drawRoundRect(barRect, 6f, 6f, barPaint)

    val lyricBounds = AndroidRectF(pad, barRect.bottom + 36f, wf - pad, lyricAreaBot)
    drawWrappedLyricsBlock(
        canvas = canvas,
        bounds = lyricBounds,
        state = state,
        typeface = fonts.forSelection(state.typography),
        primaryArgb = textInk,
        secondaryArgb = textSub,
        accentArgb = palette.accent.toArgb(),
        maxFontPx = 70f,
        minFontPx = 32f,
        neonGlowColorArgb = palette.accent.toArgb()
    )
}

// -----------------------------------------------------------------------------------------
// BITMAP RENDERER 5: SWISS EDITORIAL (12-Col Grid, Crop Marks, Drop-Quote, Masthead)
// -----------------------------------------------------------------------------------------
private fun drawSwissEditorialBitmap(
    canvas: AndroidCanvas,
    w: Int,
    h: Int,
    state: LyricShareRenderState,
    palette: ResolvedSharePalette,
    fonts: StudioTypefaceBundle,
    artwork: Bitmap?
) {
    val wf = w.toFloat()
    val hf = h.toFloat()
    val ink = palette.inkPrimary.toArgb()
    val subInk = palette.inkSecondary.toArgb()
    val mutedInk = palette.inkMuted.toArgb()
    val acc = palette.accent.toArgb()

    // 1. Archival Swiss Editorial Stock Fill
    canvas.drawColor(palette.bgTop.toArgb())

    // 2. 12-Column Hairline Architectural Grid + Registration Crop Marks
    val margin = 56f
    val innerW = wf - margin * 2f
    val innerH = hf - margin * 2f
    val colW = innerW / 12f
    val gridPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = withAlphaArgb(ink, 0.085f)
        strokeWidth = 2f
    }
    for (c in 0..12) {
        val x = margin + c * colW
        canvas.drawLine(x, margin, x, hf - margin, gridPaint)
    }
    val rowCount = 10
    val rowH = innerH / rowCount
    for (r in 0..rowCount) {
        val y = margin + r * rowH
        canvas.drawLine(margin, y, wf - margin, y, gridPaint)
    }

    // Corner registration crop marks
    val mark = 32f
    val markPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = withAlphaArgb(ink, 0.78f)
        strokeWidth = 3.5f
    }
    // TL
    canvas.drawLine(margin, margin - 10f, margin, margin - mark, markPaint)
    canvas.drawLine(margin - 10f, margin, margin - mark, margin, markPaint)
    // TR
    canvas.drawLine(wf - margin, margin - 10f, wf - margin, margin - mark, markPaint)
    canvas.drawLine(wf - margin + 10f, margin, wf - margin + mark, margin, markPaint)
    // BL
    canvas.drawLine(margin, hf - margin + 10f, margin, hf - margin + mark, markPaint)
    canvas.drawLine(margin - 10f, hf - margin, margin - mark, hf - margin, markPaint)
    // BR
    canvas.drawLine(wf - margin, hf - margin + 10f, wf - margin, hf - margin + mark, markPaint)
    canvas.drawLine(wf - margin + 10f, hf - margin, wf - margin + mark, hf - margin, markPaint)

    // Top Swiss Masthead Accent Rule
    val accPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { color = acc }
    canvas.drawRect(margin, margin, wf - margin, margin + 15f, accPaint)

    // 3. Asymmetric Track / Artist Masthead + Album Cover Plate
    val pad = 72f
    val headTop = margin + 44f
    val artSize = 186f
    val mastMaxW = if (state.showAlbumArt) {
        val artRect = AndroidRectF(wf - pad - artSize, headTop, wf - pad, headTop + artSize)
        drawAlbumCoverRounded(canvas, artRect, 0f, artwork, state.track, palette, ink, 4f)
        artRect.left - 34f - pad
    } else {
        wf - pad * 2f
    }

    val issuePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = fonts.mono
        textSize = 26f
        letterSpacing = 0.08f
        color = acc
    }
    val issueText = "NO. ${state.track.trackNumber.coerceAtLeast(1).toString().padStart(2, '0')} · ${state.track.year.coerceIn(1950, 2035)} · ${state.track.bpm.coerceIn(60, 200)} BPM"
    drawTruncatedSingleLine(canvas, issueText, pad, headTop + 28f, mastMaxW, issuePaint)

    val titlePaint = TextPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = fonts.display
        textSize = 54f
        color = ink
    }
    val titleLayout = buildStaticLayout(
        state.track.title.ifBlank { "UNTITLED" }.uppercase(Locale.US),
        titlePaint,
        mastMaxW.roundToInt(),
        Layout.Alignment.ALIGN_NORMAL,
        1.06f
    )
    canvas.save()
    canvas.translate(pad, headTop + 46f)
    canvas.clipRect(0f, 0f, mastMaxW, 118f)
    titleLayout.draw(canvas)
    canvas.restore()

    val artistPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = fonts.mono
        textSize = 28f
        color = mutedInk
    }
    val artistY = headTop + max(artSize - 8f, titleLayout.height.coerceAtMost(118) + 84f)
    drawTruncatedSingleLine(canvas, state.track.artist.ifBlank { "UNKNOWN ARTIST" }.uppercase(Locale.US), pad, artistY, mastMaxW, artistPaint)

    // Heavy horizontal Swiss rule under masthead
    val mastRuleY = max(headTop + artSize, artistY) + 34f
    val heavyRule = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = ink
        strokeWidth = 4.5f
    }
    canvas.drawLine(pad, mastRuleY, wf - pad, mastRuleY, heavyRule)

    // 4. Giant Editorial Drop-Quote Mark + High-Contrast Lyric Block
    val dropQuotePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = fonts.serif
        textSize = 186f
        color = acc
    }
    val quoteMarkBaseline = mastRuleY + 152f
    canvas.drawText("“", pad - 8f, quoteMarkBaseline, dropQuotePaint)

    val footerRuleY = hf - margin - 96f
    val lyricRect = AndroidRectF(pad, quoteMarkBaseline - 14f, wf - pad, footerRuleY - 40f)
    drawWrappedLyricsBlock(
        canvas = canvas,
        bounds = lyricRect,
        state = state,
        typeface = fonts.forSelection(state.typography),
        primaryArgb = ink,
        secondaryArgb = subInk,
        accentArgb = acc,
        maxFontPx = 66f,
        minFontPx = 30f
    )

    // 5. Swiss Colophon Footer + Calibration Swatch Squares
    val thinRule = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = withAlphaArgb(ink, 0.36f)
        strokeWidth = 2.5f
    }
    canvas.drawLine(pad, footerRuleY, wf - pad, footerRuleY, thinRule)

    val footSpec = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = fonts.mono
        textSize = 24f
        color = mutedInk
    }
    val specLabel = if (state.showHiResSpec) formatHiResSpec(state.track) else deriveCatalogCode(state.track)
    drawTruncatedSingleLine(canvas, specLabel, pad, footerRuleY + 52f, (wf - pad * 2f) * 0.56f, footSpec)

    // Calibration color chips + BOUNZE! PRESS stamp
    val rightEdge = wf - pad
    if (state.showBounzeStamp) {
        val pressPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.mono
            textSize = 26f
            letterSpacing = 0.08f
            color = ink
            textAlign = AndroidPaint.Align.RIGHT
        }
        canvas.drawText("BOUNZE! PRESS", rightEdge, footerRuleY + 52f, pressPaint)
        val stampW = pressPaint.measureText("BOUNZE! PRESS")
        val chipTop = footerRuleY + 30f
        val chipPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG)
        chipPaint.color = ink
        canvas.drawRect(rightEdge - stampW - 42f, chipTop, rightEdge - stampW - 18f, chipTop + 24f, chipPaint)
        chipPaint.color = acc
        canvas.drawRect(rightEdge - stampW - 74f, chipTop, rightEdge - stampW - 50f, chipTop + 24f, chipPaint)
    }
}

// -----------------------------------------------------------------------------------------
// BITMAP RENDERER 6: POLAROID PRINT (SX-70 Cotton Stock, Gloss Sheen, Paper Speckles, Date)
// -----------------------------------------------------------------------------------------
private fun drawPolaroidPrintBitmap(
    canvas: AndroidCanvas,
    w: Int,
    h: Int,
    state: LyricShareRenderState,
    palette: ResolvedSharePalette,
    fonts: StudioTypefaceBundle,
    artwork: Bitmap?
) {
    val wf = w.toFloat()
    val hf = h.toFloat()

    // 1. Warm Tinted Studio Desk Mat Backdrop
    val matTop = blendColor(palette.bgTop, Color(0xFF2B241E), 0.35f).toArgb()
    val matMid = blendColor(palette.bgMid, Color(0xFF1F1915), 0.35f).toArgb()
    val matBot = blendColor(palette.bgBottom, Color(0xFF15110E), 0.40f).toArgb()
    val bgPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        shader = AndroidLinearGradient(
            0f, 0f, 0f, hf,
            intArrayOf(matTop, matMid, matBot),
            floatArrayOf(0f, 0.5f, 1f),
            AndroidShader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, wf, hf, bgPaint)

    // Warm overhead tungsten studio lamp vignette
    val lampPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        shader = AndroidRadialGradient(
            wf * 0.32f, hf * 0.22f, wf * 0.92f,
            intArrayOf(withAlphaArgb(0xFFFFE5BA.toInt(), 0.22f), AndroidColor.TRANSPARENT),
            floatArrayOf(0f, 1f),
            AndroidShader.TileMode.CLAMP
        )
    }
    canvas.drawCircle(wf * 0.32f, hf * 0.22f, wf * 0.92f, lampPaint)

    // 2. Tilted SX-70 / 600 Cream Cotton-Stock Polaroid Frame
    val frameW = wf - 140f
    val frameH = when (state.aspect) {
        LyricShareAspect.STORY_9_16 -> hf * 0.78f
        LyricShareAspect.POST_4_5 -> hf * 0.84f
        LyricShareAspect.SQUARE_1_1 -> hf * 0.86f
    }
    val frameL = (wf - frameW) / 2f
    val frameT = (hf - frameH) / 2f
    val frameRect = AndroidRectF(frameL, frameT, frameL + frameW, frameT + frameH)

    canvas.save()
    canvas.rotate(-1.35f, wf / 2f, hf / 2f)

    // Deep studio desk cast shadow
    val shadowPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = withAlphaArgb(AndroidColor.BLACK, 0.44f)
        setShadowLayer(54f, 10f, 28f, withAlphaArgb(AndroidColor.BLACK, 0.56f))
    }
    canvas.drawRoundRect(frameRect, 12f, 12f, shadowPaint)

    // Cream cotton paper stock fill
    val stockPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { color = 0xFFF6F2E8.toInt() }
    canvas.drawRoundRect(frameRect, 12f, 12f, stockPaint)

    // Organic cotton paper speckles
    val specklePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG)
    var s = 918273L
    for (i in 0 until 210) {
        s = (s * 1664525L + 1013904223L) and 0x7FFFFFFFL
        val px = frameRect.left + (s % 1000L) / 1000f * frameRect.width()
        s = (s * 1664525L + 1013904223L) and 0x7FFFFFFFL
        val py = frameRect.top + (s % 1000L) / 1000f * frameRect.height()
        specklePaint.color = withAlphaArgb(0xFF8C7E68.toInt(), 0.08f)
        canvas.drawCircle(px, py, 1.8f + (i % 3) * 1.1f, specklePaint)
    }

    val frameBorder = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        strokeWidth = 3f
        color = 0xFFD8D0BE.toInt()
    }
    canvas.drawRoundRect(frameRect, 12f, 12f, frameBorder)

    // 3. Recessed Square Emulsion Window with Glossy Diagonal Reflection + Quartz Date Stamp
    val photoPad = 46f
    val photoW = frameRect.width() - photoPad * 2f
    val photoH = if (state.showAlbumArt) {
        when (state.aspect) {
            LyricShareAspect.STORY_9_16 -> photoW * 0.92f
            LyricShareAspect.POST_4_5 -> photoW * 0.64f
            LyricShareAspect.SQUARE_1_1 -> photoW * 0.48f
        }
    } else 0f

    val chinTop = if (state.showAlbumArt) {
        val photoRect = AndroidRectF(
            frameRect.left + photoPad,
            frameRect.top + photoPad,
            frameRect.right - photoPad,
            frameRect.top + photoPad + photoH
        )
        drawAlbumCoverRounded(canvas, photoRect, 6f, artwork, state.track, palette, withAlphaArgb(AndroidColor.BLACK, 0.28f), 4f)

        // Diagonal glossy Mylar emulsion reflection
        canvas.save()
        canvas.clipRect(photoRect)
        val sheenPath = AndroidPath().apply {
            moveTo(photoRect.left, photoRect.top + photoRect.height() * 0.20f)
            lineTo(photoRect.left + photoRect.width() * 0.45f, photoRect.top)
            lineTo(photoRect.left + photoRect.width() * 0.72f, photoRect.top)
            lineTo(photoRect.left, photoRect.top + photoRect.height() * 0.46f)
            close()
        }
        val sheenPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            shader = AndroidLinearGradient(
                photoRect.left, photoRect.top,
                photoRect.left + photoRect.width() * 0.5f, photoRect.top + photoRect.height() * 0.45f,
                intArrayOf(withAlphaArgb(AndroidColor.WHITE, 0.30f), AndroidColor.TRANSPARENT),
                floatArrayOf(0f, 1f),
                AndroidShader.TileMode.CLAMP
            )
        }
        canvas.drawPath(sheenPath, sheenPaint)

        // Inner emulsion bevel shadow
        val recessPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.STROKE
            strokeWidth = 10f
            color = withAlphaArgb(AndroidColor.BLACK, 0.16f)
        }
        canvas.drawRect(photoRect, recessPaint)
        canvas.restore()

        // Vintage Amber Quartz Date Stamp
        val dateStamp = derivePolaroidDateStamp(state.track)
        val datePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.mono
            textSize = 30f
            color = 0xFFFF8C3B.toInt()
            textAlign = AndroidPaint.Align.RIGHT
            setShadowLayer(8f, 0f, 0f, withAlphaArgb(0xFFFF5E00.toInt(), 0.75f))
        }
        canvas.drawText(dateStamp, photoRect.right - 22f, photoRect.bottom - 22f, datePaint)

        photoRect.bottom + 36f
    } else {
        frameRect.top + photoPad + 16f
    }

    // 4. Classic Polaroid Chin: Handwritten-Feel Lyric Quote + Track Attribution
    val polaroidInk = 0xFF1D1B18.toInt()
    val polaroidSub = 0xFF3E3830.toInt()
    val polaroidMuted = 0xFF665E52.toInt()

    val chinFootY = frameRect.bottom - 44f
    val quoteFont = if (state.typography == LyricShareTypography.DISPLAY || state.typography == LyricShareTypography.SERIF) {
        fonts.serifItalic
    } else {
        fonts.forSelection(state.typography)
    }

    val lyricBounds = AndroidRectF(frameRect.left + photoPad + 8f, chinTop, frameRect.right - photoPad - 8f, chinFootY - 66f)
    drawWrappedLyricsBlock(
        canvas = canvas,
        bounds = lyricBounds,
        state = state,
        typeface = quoteFont,
        primaryArgb = polaroidInk,
        secondaryArgb = polaroidSub,
        accentArgb = palette.accent.toArgb(),
        maxFontPx = 54f,
        minFontPx = 28f
    )

    val footLeft = frameRect.left + photoPad + 8f
    val footRight = frameRect.right - photoPad - 8f
    val attrPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = fonts.clean
        textSize = 29f
        color = polaroidInk
    }
    val specPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = fonts.mono
        textSize = 21f
        color = polaroidMuted
    }
    drawTruncatedSingleLine(
        canvas,
        "${state.track.title.ifBlank { "Untitled" }} — ${state.track.artist.ifBlank { "Artist" }}",
        footLeft,
        chinFootY - 24f,
        (footRight - footLeft) * 0.72f,
        attrPaint
    )
    if (state.showHiResSpec) {
        drawTruncatedSingleLine(canvas, formatHiResSpec(state.track), footLeft, chinFootY + 10f, (footRight - footLeft) * 0.68f, specPaint)
    }
    if (state.showBounzeStamp) {
        val stampPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.mono
            textSize = 24f
            color = polaroidMuted
            textAlign = AndroidPaint.Align.RIGHT
        }
        canvas.drawText("BOUNZE! 600", footRight, chinFootY + 4f, stampPaint)
    }

    canvas.restore()
}

// -----------------------------------------------------------------------------------------
// BITMAP RENDERER 7: CASSETTE J-CARD (Metal CrO2 Fold Insert, Dual Spool, Ruled Liner Notes)
// -----------------------------------------------------------------------------------------
private fun drawCassetteJCardBitmap(
    canvas: AndroidCanvas,
    w: Int,
    h: Int,
    state: LyricShareRenderState,
    palette: ResolvedSharePalette,
    fonts: StudioTypefaceBundle,
    artwork: Bitmap?
) {
    val wf = w.toFloat()
    val hf = h.toFloat()

    // 1. Studio Console Desk Background
    val bgPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        shader = AndroidLinearGradient(
            0f, 0f, 0f, hf,
            intArrayOf(palette.bgTop.toArgb(), palette.bgMid.toArgb(), palette.bgBottom.toArgb()),
            floatArrayOf(0f, 0.5f, 1f),
            AndroidShader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, wf, hf, bgPaint)

    // 2. Folded Type IV CrO2 J-Card Insert Container
    val jCardStock = if (palette.isDark) Color(0xFF17191D) else Color(0xFFF3EFE4)
    val jCardInk = ensureReadableInk(palette.inkPrimary, jCardStock, 5.2f).toArgb()
    val jCardSub = withAlphaArgb(jCardInk, 0.78f)
    val jCardMuted = withAlphaArgb(jCardInk, 0.56f)

    val padX = 52f
    val padY = 54f
    val cardRect = AndroidRectF(padX, padY, wf - padX, hf - padY)
    val cardR = 28f

    val shadowPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = withAlphaArgb(AndroidColor.BLACK, 0.45f)
        setShadowLayer(44f, 0f, 20f, withAlphaArgb(AndroidColor.BLACK, 0.52f))
    }
    canvas.drawRoundRect(cardRect, cardR, cardR, shadowPaint)

    val stockPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { color = jCardStock.toArgb() }
    canvas.drawRoundRect(cardRect, cardR, cardR, stockPaint)

    val fold1Y = cardRect.top + cardRect.height() * 0.13f
    val fold2Y = cardRect.top + cardRect.height() * 0.40f

    // Clip top spine accent panel inside J-Card rounded corners
    canvas.save()
    val clipCard = AndroidPath().apply { addRoundRect(cardRect, cardR, cardR, AndroidPath.Direction.CW) }
    canvas.clipPath(clipCard)

    // PANEL 1: J-Card Spine Strip (Side A / CrO2 / High Bias 70µs / Hi-Res Spec)
    val spinePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { color = palette.accent.toArgb() }
    canvas.drawRect(cardRect.left, cardRect.top, cardRect.right, fold1Y, spinePaint)

    val onAcc = palette.onAccent.toArgb()
    val spineCenterY = (cardRect.top + fold1Y) / 2f
    val cro2Rect = AndroidRectF(cardRect.left + 40f, spineCenterY - 26f, cardRect.left + 136f, spineCenterY + 26f)
    val cro2Border = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        strokeWidth = 3.2f
        color = onAcc
    }
    canvas.drawRoundRect(cro2Rect, 8f, 8f, cro2Border)

    val spineBoldPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = fonts.mono
        textSize = 26f
        color = onAcc
    }
    val cro2TextPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = fonts.mono
        textSize = 24f
        color = onAcc
        textAlign = AndroidPaint.Align.CENTER
    }
    canvas.drawText("CrO2", cro2Rect.centerX(), spineCenterY + 9f, cro2TextPaint)
    canvas.drawText("SIDE A · HIGH BIAS 70µs", cro2Rect.right + 22f, spineCenterY + 9f, spineBoldPaint)

    val spineRightPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = fonts.mono
        textSize = 23f
        color = onAcc
        textAlign = AndroidPaint.Align.RIGHT
    }
    val rightSpineText = if (state.showHiResSpec) formatHiResSpec(state.track) else "C-90 METAL"
    canvas.drawText(rightSpineText, cardRect.right - 40f, spineCenterY + 8f, spineRightPaint)

    // Scored Fold Crease Lines (fold1Y & fold2Y)
    val foldDashPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        strokeWidth = 4f
        color = withAlphaArgb(AndroidColor.BLACK, 0.30f)
        pathEffect = AndroidDashPathEffect(floatArrayOf(28f, 12f), 0f)
    }
    val foldHiPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = withAlphaArgb(AndroidColor.WHITE, 0.14f)
        strokeWidth = 2.4f
    }
    listOf(fold1Y, fold2Y).forEach { fy ->
        canvas.drawLine(cardRect.left, fy, cardRect.right, fy, foldDashPaint)
        canvas.drawLine(cardRect.left, fy + 4f, cardRect.right, fy + 4f, foldHiPaint)
    }

    // PANEL 2: Framed Cover Thumbnail + Track Info + Dual-Spool Magnetic Tape Graphic
    val p2Pad = 42f
    val p2CenterY = (fold1Y + fold2Y) / 2f
    val artSize = min(210f, (fold2Y - fold1Y) - 64f)
    val metaLeft = if (state.showAlbumArt) {
        val artRect = AndroidRectF(
            cardRect.left + p2Pad,
            p2CenterY - artSize / 2f,
            cardRect.left + p2Pad + artSize,
            p2CenterY + artSize / 2f
        )
        drawAlbumCoverRounded(canvas, artRect, 14f, artwork, state.track, palette, withAlphaArgb(jCardInk, 0.28f), 3.2f)
        artRect.right + 34f
    } else {
        cardRect.left + p2Pad
    }
    val metaRight = cardRect.right - p2Pad
    val metaW = (metaRight - metaLeft).coerceAtLeast(220f)

    val trackPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = fonts.display
        textSize = 38f
        color = jCardInk
    }
    val artistPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = fonts.mono
        textSize = 26f
        color = jCardMuted
    }
    drawTruncatedSingleLine(canvas, state.track.title.ifBlank { "Untitled" }.uppercase(Locale.US), metaLeft, fold1Y + 72f, metaW, trackPaint)
    drawTruncatedSingleLine(canvas, "${state.track.artist.ifBlank { "Unknown" }} · ${deriveCatalogCode(state.track)}", metaLeft, fold1Y + 114f, metaW, artistPaint)

    // Dual-Spool Magnetic Cassette Window
    val winTop = fold1Y + 140f
    val winBot = (fold2Y - 32f).coerceAtLeast(winTop + 88f)
    val winRect = AndroidRectF(metaLeft, winTop, metaRight, winBot)
    val winBg = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { color = 0xFF0E1014.toInt() }
    val winRim = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        strokeWidth = 2.6f
        color = withAlphaArgb(jCardInk, 0.26f)
    }
    canvas.drawRoundRect(winRect, 18f, 18f, winBg)
    canvas.drawRoundRect(winRect, 18f, 18f, winRim)

    val leftHubX = winRect.left + winRect.width() * 0.25f
    val rightHubX = winRect.left + winRect.width() * 0.75f
    val hubY = winRect.centerY()
    val hubR = (winRect.height() * 0.34f).coerceIn(22f, 44f)

    // Magnetic oxide tape packs
    val tapePackPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { color = 0xFF2D221C.toInt() }
    canvas.drawCircle(leftHubX, hubY, hubR * 1.38f, tapePackPaint)
    canvas.drawCircle(rightHubX, hubY, hubR * 1.12f, tapePackPaint)

    val hubShellPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { color = 0xFFEAE5D9.toInt() }
    val hubCorePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { color = 0xFF0E1014.toInt() }
    val toothPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFEAE5D9.toInt()
        strokeWidth = 4.5f
    }
    listOf(leftHubX, rightHubX).forEach { hx ->
        canvas.drawCircle(hx, hubY, hubR, hubShellPaint)
        canvas.drawCircle(hx, hubY, hubR * 0.52f, hubCorePaint)
        for (t in 0 until 6) {
            val ang = (t * 60.0) * PI / 180.0
            canvas.drawLine(
                hx + (cos(ang) * hubR * 0.36f).toFloat(),
                hubY + (sin(ang) * hubR * 0.36f).toFloat(),
                hx + (cos(ang) * hubR * 0.76f).toFloat(),
                hubY + (sin(ang) * hubR * 0.76f).toFloat(),
                toothPaint
            )
        }
    }
    // Center progress meter bar inside cassette window
    val meterRect = AndroidRectF(
        winRect.centerX() - winRect.width() * 0.085f,
        winRect.centerY() - winRect.height() * 0.16f,
        winRect.centerX() + winRect.width() * 0.085f,
        winRect.centerY() + winRect.height() * 0.16f
    )
    val meterPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { color = withAlphaArgb(palette.accent.toArgb(), 0.80f) }
    canvas.drawRoundRect(meterRect, 8f, 8f, meterPaint)

    // PANEL 3: Ruled Liner Notes Index Lyric Zone
    val linerLabelPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = fonts.mono
        textSize = 24f
        letterSpacing = 0.08f
        color = palette.accent.toArgb()
    }
    canvas.drawText("LINER NOTES · INDEX TRANSCRIPTION", cardRect.left + p2Pad, fold2Y + 62f, linerLabelPaint)

    // Ruled horizontal index lines
    val rulePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = withAlphaArgb(jCardInk, 0.12f)
        strokeWidth = 2.2f
    }
    val ruleStart = fold2Y + 104f
    val ruleEnd = cardRect.bottom - 104f
    var ry = ruleStart
    while (ry < ruleEnd) {
        canvas.drawLine(cardRect.left + p2Pad, ry, cardRect.right - p2Pad, ry, rulePaint)
        ry += 68f
    }

    val lyricBounds = AndroidRectF(cardRect.left + p2Pad, fold2Y + 94f, cardRect.right - p2Pad, cardRect.bottom - 116f)
    drawWrappedLyricsBlock(
        canvas = canvas,
        bounds = lyricBounds,
        state = state,
        typeface = fonts.forSelection(state.typography),
        primaryArgb = jCardInk,
        secondaryArgb = jCardSub,
        accentArgb = palette.accent.toArgb(),
        maxFontPx = 58f,
        minFontPx = 28f
    )

    // Bottom technical footer
    val footY = cardRect.bottom - 44f
    val nrPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = fonts.mono
        textSize = 24f
        color = jCardMuted
    }
    canvas.drawText(
        "NR [ON] · ${state.track.bpm.coerceIn(60, 200)} BPM · ${formatDurationShort(state.track.durationMs)}",
        cardRect.left + p2Pad,
        footY,
        nrPaint
    )
    if (state.showBounzeStamp) {
        val metalPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.mono
            textSize = 26f
            color = jCardInk
            textAlign = AndroidPaint.Align.RIGHT
        }
        canvas.drawText("BOUNZE! METAL IV", cardRect.right - p2Pad, footY, metalPaint)
    }

    canvas.restore()

    // Outer J-Card crisp border
    val cardBorder = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        strokeWidth = 3.5f
        color = withAlphaArgb(jCardInk, 0.28f)
    }
    canvas.drawRoundRect(cardRect, cardR, cardR, cardBorder)
}

// -----------------------------------------------------------------------------------------
// BITMAP RENDERER 8: OLED NEON (Pitch-Black #05060A, Radiant Halo, Neon Frame, Lossless Badge)
// -----------------------------------------------------------------------------------------
private fun drawOledNeonBitmap(
    canvas: AndroidCanvas,
    w: Int,
    h: Int,
    state: LyricShareRenderState,
    palette: ResolvedSharePalette,
    fonts: StudioTypefaceBundle,
    artwork: Bitmap?
) {
    val wf = w.toFloat()
    val hf = h.toFloat()
    val neon = palette.accent.toArgb()
    val neonAlt = palette.accentAlt.toArgb()

    // 1. Pitch-Black True OLED Fill (#05060A)
    canvas.drawColor(0xFF05060A.toInt())

    // 2. Radiant Neon Radial Glow Aura
    val primaryGlow = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        shader = AndroidRadialGradient(
            wf * 0.50f, hf * 0.42f, wf * 0.80f,
            intArrayOf(withAlphaArgb(neon, 0.34f), withAlphaArgb(neon, 0.09f), AndroidColor.TRANSPARENT),
            floatArrayOf(0f, 0.52f, 1f),
            AndroidShader.TileMode.CLAMP
        )
    }
    canvas.drawCircle(wf * 0.50f, hf * 0.42f, wf * 0.80f, primaryGlow)

    val edgeGlow = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        shader = AndroidRadialGradient(
            wf * 0.86f, hf * 0.84f, wf * 0.65f,
            intArrayOf(withAlphaArgb(neonAlt, 0.24f), AndroidColor.TRANSPARENT),
            floatArrayOf(0f, 1f),
            AndroidShader.TileMode.CLAMP
        )
    }
    canvas.drawCircle(wf * 0.86f, hf * 0.84f, wf * 0.65f, edgeGlow)

    // Subtle OLED micro-scanlines
    val scanPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = withAlphaArgb(AndroidColor.WHITE, 0.025f)
        strokeWidth = 2f
    }
    var sy = 0f
    while (sy < hf) {
        canvas.drawLine(0f, sy, wf, sy, scanPaint)
        sy += 16f
    }

    // 3. Crisp Hairline Neon Frame + Outer Bloom + Corner L-Brackets
    val fPad = 48f
    val frameRect = AndroidRectF(fPad, fPad, wf - fPad, hf - fPad)
    val glowFramePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        strokeWidth = 10f
        color = withAlphaArgb(neon, 0.16f)
    }
    canvas.drawRoundRect(frameRect, 44f, 44f, glowFramePaint)

    val crispFramePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        strokeWidth = 3.2f
        color = withAlphaArgb(neon, 0.46f)
    }
    canvas.drawRoundRect(frameRect, 44f, 44f, crispFramePaint)

    val bOff = fPad + 24f
    val bLen = 58f
    val bracketPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = neon
        strokeWidth = 6f
        strokeCap = AndroidPaint.Cap.SQUARE
    }
    // TL
    canvas.drawLine(bOff, bOff, bOff + bLen, bOff, bracketPaint)
    canvas.drawLine(bOff, bOff, bOff, bOff + bLen, bracketPaint)
    // TR
    canvas.drawLine(wf - bOff, bOff, wf - bOff - bLen, bOff, bracketPaint)
    canvas.drawLine(wf - bOff, bOff, wf - bOff, bOff + bLen, bracketPaint)
    // BL
    canvas.drawLine(bOff, hf - bOff, bOff + bLen, hf - bOff, bracketPaint)
    canvas.drawLine(bOff, hf - bOff, bOff, hf - bOff - bLen, bracketPaint)
    // BR
    canvas.drawLine(wf - bOff, hf - bOff, wf - bOff - bLen, hf - bOff, bracketPaint)
    canvas.drawLine(wf - bOff, hf - bOff, wf - bOff, hf - bOff - bLen, bracketPaint)

    // 4. Top Hi-Res Lossless Badge & BPM
    val innerPad = 102f
    if (state.showHiResSpec) {
        drawBadgePillBitmap(
            canvas = canvas,
            left = innerPad,
            top = innerPad,
            text = "● HI-RES · ${formatHiResSpec(state.track)}",
            bgArgb = withAlphaArgb(neon, 0.14f),
            borderArgb = withAlphaArgb(neon, 0.78f),
            textArgb = neon,
            textSizePx = 23f,
            typeface = fonts.mono,
            padH = 26f,
            padV = 14f
        )
    }
    val bpmPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = fonts.mono
        textSize = 26f
        color = withAlphaArgb(AndroidColor.WHITE, 0.56f)
        textAlign = AndroidPaint.Align.RIGHT
    }
    canvas.drawText("${state.track.bpm.coerceIn(60, 200)} BPM", wf - innerPad, innerPad + 36f, bpmPaint)

    // 5. Bottom Track Footer + Neon-Rimmed Album Cover + BOUNZE!
    val artSize = 136f
    val footBottom = hf - innerPad
    val footTop = footBottom - artSize
    val footLeft = if (state.showAlbumArt) {
        val artRect = AndroidRectF(innerPad, footTop, innerPad + artSize, footBottom)
        drawAlbumCoverRounded(canvas, artRect, 26f, artwork, state.track, palette, withAlphaArgb(neon, 0.85f), 4.5f)
        artRect.right + 30f
    } else {
        innerPad
    }
    val rightReserve = if (state.showBounzeStamp) 240f else 20f
    val footMaxW = (wf - innerPad - rightReserve - footLeft).coerceAtLeast(180f)

    val fTitlePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = fonts.display
        textSize = 38f
        color = AndroidColor.WHITE
    }
    val fArtistPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = fonts.clean
        textSize = 30f
        color = withAlphaArgb(AndroidColor.WHITE, 0.70f)
    }
    drawTruncatedSingleLine(canvas, state.track.title.ifBlank { "Untitled" }, footLeft, footTop + 56f, footMaxW, fTitlePaint)
    drawTruncatedSingleLine(canvas, state.track.artist.ifBlank { "Unknown Artist" }, footLeft, footTop + 104f, footMaxW, fArtistPaint)

    if (state.showBounzeStamp) {
        val brandPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.mono
            textSize = 32f
            letterSpacing = 0.12f
            color = neon
            textAlign = AndroidPaint.Align.RIGHT
            setShadowLayer(16f, 0f, 0f, withAlphaArgb(neon, 0.65f))
        }
        canvas.drawText("BOUNZE!", wf - innerPad, footTop + 82f, brandPaint)
    }

    // 6. Center Radiant Neon Lyrics + Glowing Neon Underline Pulse
    val lyricBounds = AndroidRectF(innerPad, innerPad + 120f, wf - innerPad, footTop - 96f)
    val lyricsEndY = drawWrappedLyricsBlock(
        canvas = canvas,
        bounds = lyricBounds,
        state = state,
        typeface = fonts.forSelection(state.typography),
        primaryArgb = AndroidColor.WHITE,
        secondaryArgb = 0xFFD5E2F5.toInt(),
        accentArgb = neon,
        maxFontPx = 68f,
        minFontPx = 30f,
        neonGlowColorArgb = neon
    )

    val pulseW = 210f
    val pulseX = if (state.alignment == LyricShareAlignment.CENTER) (wf - pulseW) / 2f else innerPad
    val pulseY = (lyricsEndY + 26f).coerceAtMost(footTop - 42f)
    val pulseRect = AndroidRectF(pulseX, pulseY, pulseX + pulseW, pulseY + 9f)
    val pulsePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        shader = AndroidLinearGradient(
            pulseRect.left, pulseRect.top, pulseRect.right, pulseRect.top,
            intArrayOf(neon, neonAlt, AndroidColor.TRANSPARENT),
            floatArrayOf(0f, 0.65f, 1f),
            AndroidShader.TileMode.CLAMP
        )
        setShadowLayer(16f, 0f, 0f, withAlphaArgb(neon, 0.78f))
    }
    canvas.drawRoundRect(pulseRect, 4.5f, 4.5f, pulsePaint)
}

// =========================================================================================
// 7. REAL ANDROID GALLERY EXPORT (MediaStore), FILEPROVIDER SHARE & INSTAGRAM STORY INTENT
// =========================================================================================

private fun buildExportFilename(track: TrackEntity): String {
    val cleanTitle = track.title
        .ifBlank { "lyric_card" }
        .lowercase(Locale.US)
        .replace(Regex("[^a-z0-9]+"), "_")
        .trim('_')
        .take(28)
        .ifBlank { "lyric_card" }
    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
    return "BOUNZE_${cleanTitle}_$stamp.png"
}

private fun saveLyricCardToGallery(
    context: Context,
    bitmap: Bitmap,
    track: TrackEntity
): Result<String> = runCatching {
    val filename = buildExportFilename(track)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, filename)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/BOUNZE")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: error("Could not create MediaStore entry")
        try {
            resolver.openOutputStream(uri)?.use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                    error("PNG compression failed")
                }
            } ?: error("Could not open MediaStore stream")

            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } catch (t: Throwable) {
            resolver.delete(uri, null, null)
            throw t
        }
        filename
    } else {
        @Suppress("DEPRECATION")
        val picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
        val bounzeDir = File(picturesDir, "BOUNZE").apply { mkdirs() }
        val outFile = File(bounzeDir, filename)
        FileOutputStream(outFile).use { out ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                error("PNG compression failed")
            }
        }
        val mediaScanIntent = Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE, Uri.fromFile(outFile))
        runCatching { context.sendBroadcast(mediaScanIntent) }
        filename
    }
}

private fun writeLyricCardToCacheUri(
    context: Context,
    bitmap: Bitmap,
    track: TrackEntity
): Result<Uri> = runCatching {
    val shareDir = File(context.cacheDir, "shared_lyric_cards").apply { mkdirs() }
    // Keep cache tidy (retain up to 6 most recent exports)
    shareDir.listFiles()
        ?.sortedByDescending { it.lastModified() }
        ?.drop(6)
        ?.forEach { old -> runCatching { old.delete() } }

    val outFile = File(shareDir, buildExportFilename(track))
    FileOutputStream(outFile).use { out ->
        if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
            error("PNG compression failed")
        }
    }
    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
}

private fun launchStandardImageShare(
    context: Context,
    imageUri: Uri,
    track: TrackEntity
) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, imageUri)
        putExtra(
            Intent.EXTRA_TEXT,
            "\"${track.title.ifBlank { "Track" }}\" — ${track.artist.ifBlank { "Artist" }} · Created with BOUNZE!"
        )
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(sendIntent, "Share BOUNZE! Lyric Card").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(chooser) }
}

private fun launchInstagramStoryShare(
    context: Context,
    imageUri: Uri,
    track: TrackEntity
): Boolean {
    val storyIntent = Intent("com.instagram.share.ADD_TO_STORY").apply {
        setDataAndType(imageUri, "image/png")
        putExtra("source_application", context.packageName)
        putExtra("content_url", "https://bounze.app/track/${track.id}")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val pm = context.packageManager
    val resolved = storyIntent.resolveActivity(pm) != null
    if (!resolved) return false

    return runCatching {
        context.grantUriPermission(
            "com.instagram.android",
            imageUri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION
        )
        context.startActivity(storyIntent)
        true
    }.getOrDefault(false)
}
