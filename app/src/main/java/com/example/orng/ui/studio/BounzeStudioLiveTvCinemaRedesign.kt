package com.example.orng.ui.studio

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.theme.LocalOrngTokens
import com.example.ui.theme.OrngThemeTokens
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

// =================================================================================================
// BOUNZE STUDIO — LIVE TV & FAST BROADCAST CINEMA CONSOLE, SIGNAL SCOPE & EPG GUIDE
// =================================================================================================
// Precision Smart-TV / Broadcast Master Control hardware design system featuring:
//   1. BounzeRedesignedLiveTvCinemaHeader — Dark anodized theater console with pulsing crimson
//      ON-AIR tally lamp, SMPTE calibration bar, live signal/waveform scope, ergonomic CH-/CH+
//      zapper rocker, mute toggle, fullscreen cinema launcher, 1-tap Acoustic Song ID trigger,
//      and expandable broadcast transponder/EPG diagnostics bay.
//   2. BounzeBroadcastSignalMeterCanvas — Multi-layer RF carrier signal LED bars, dual-trace
//      phosphor modulation waveform scope, scanline persistence cursor, stereo audio ladder,
//      and real-time SNR/bitrate telemetry readouts.
//   3. BounzeRedesignedTvChannelCard — High-contrast EPG streaming-guide card with rounded
//      network logo tile (AsyncImage + geometric broadcast transmission tower fallback), live
//      equalizer indicator, UHD/HD/HLS quality pill, category/country metadata, EPG timeline,
//      and spring-animated favorite star control.
//   4. BounzeTvEpgCategoryRibbon — Smooth horizontal EPG filter rail with measured spring-sliding
//      selection pill, auto-centering scroll choreography, category glyphs, and tactile haptics.
// =================================================================================================

// -------------------------------------------------------------------------------------------------
// SECTION 1: CINEMA COLOR ENGINE & WCAG CONTRAST GUARANTEES
// -------------------------------------------------------------------------------------------------

@Immutable
private data class TvCinemaStudioPalette(
    val isDark: Boolean,
    // Anodized dark theater console colors (always deep reference broadcast monitor chassis)
    val consoleOuterBg: Color,
    val consoleInnerBg: Color,
    val consoleBayBg: Color,
    val consoleBezelBorder: Color,
    val consoleBezelHighlight: Color,
    val consoleHardwareKeyBg: Color,
    val consoleHardwareKeyBorder: Color,
    val consoleInkPrimary: Color,
    val consoleInkSecondary: Color,
    val consoleInkMuted: Color,
    val consoleShadow: Color,
    // Adaptive EPG Card & Category Ribbon colors (crisp in BOTH Light and Dark themes)
    val cardSurface: Color,
    val cardSurfaceActive: Color,
    val cardSurfaceSubtle: Color,
    val cardBorder: Color,
    val cardBorderActive: Color,
    val cardShadow: Color,
    val cardInkPrimary: Color,
    val cardInkSecondary: Color,
    val cardInkMuted: Color,
    // Ribbon rail colors
    val ribbonShellBg: Color,
    val ribbonShellBorder: Color,
    val ribbonUnselectedBg: Color,
    val ribbonUnselectedInk: Color,
    val ribbonSelectedBg: Color,
    val ribbonSelectedInk: Color,
    val ribbonSelectedBorder: Color,
    // Theme accents tuned for legibility
    val accent: Color,
    val accentOnDark: Color,
    val accentSecondary: Color,
    val onAccent: Color,
    // Broadcast engineering semantic tones
    val tallyCrimson: Color,
    val tallyCrimsonGlow: Color,
    val tallyStandbyAmber: Color,
    val signalEmerald: Color,
    val signalCyan: Color,
    val signalAmber: Color,
    val signalCoral: Color,
    val uhdGold: Color,
    val hdCyan: Color,
    val hlsViolet: Color,
    val sdSlate: Color,
    val favoriteGold: Color,
    val favoriteGoldSurface: Color
)

private fun tvCinemaContrastRatio(fg: Color, bg: Color): Float {
    val l1 = fg.luminance()
    val l2 = bg.luminance()
    val lighter = max(l1, l2)
    val darker = min(l1, l2)
    return (lighter + 0.05f) / (darker + 0.05f)
}

private fun ensureTvCinemaInk(
    preferred: Color,
    background: Color,
    minContrast: Float = 4.8f
): Color {
    if (tvCinemaContrastRatio(preferred, background) >= minContrast) return preferred
    val lightCandidate = Color(0xFFF6F7FB)
    val darkCandidate = Color(0xFF0E1016)
    return if (tvCinemaContrastRatio(lightCandidate, background) >= tvCinemaContrastRatio(darkCandidate, background)) {
        lightCandidate
    } else {
        darkCandidate
    }
}

private fun ensureTvCinemaMutedInk(
    preferred: Color,
    background: Color,
    minContrast: Float = 3.6f
): Color {
    if (tvCinemaContrastRatio(preferred, background) >= minContrast) return preferred
    val isDarkBg = background.luminance() < 0.38f
    return if (isDarkBg) Color(0xFFB4BED2) else Color(0xFF475064)
}

private fun blendTvCinemaColor(base: Color, tint: Color, amount: Float): Color {
    val t = amount.coerceIn(0f, 1f)
    return Color(
        red = base.red * (1f - t) + tint.red * t,
        green = base.green * (1f - t) + tint.green * t,
        blue = base.blue * (1f - t) + tint.blue * t,
        alpha = base.alpha * (1f - t) + tint.alpha * t
    )
}

private fun liftAccentForDarkMonitor(accent: Color): Color {
    val darkBg = Color(0xFF0B0E14)
    if (tvCinemaContrastRatio(accent, darkBg) >= 4.2f) return accent
    return blendTvCinemaColor(accent, Color(0xFFFFFFFF), 0.42f)
}

@Composable
private fun rememberTvCinemaStudioPalette(tokens: OrngThemeTokens): TvCinemaStudioPalette {
    val p = tokens.palette
    return remember(
        p.isDark,
        p.bg,
        p.surface,
        p.surface2,
        p.ink,
        p.inkMuted,
        p.accent,
        p.accent2,
        p.onAccent,
        p.borderColor
    ) {
        val accentOnDark = liftAccentForDarkMonitor(p.accent)
        val accentSecondaryOnDark = liftAccentForDarkMonitor(p.accent2)

        // Anodized reference broadcast console is consistently rich dark slate-obsidian
        // with subtle theme-tinted metallic reflection so tally lamps & waveform scopes glow.
        val consoleOuter = blendTvCinemaColor(Color(0xFF0C0F16), p.accent, 0.045f)
        val consoleInner = blendTvCinemaColor(Color(0xFF131823), p.accent, 0.035f)
        val consoleBay = Color(0xFF080B10)
        val consoleBezelBorder = if (p.isDark) {
            blendTvCinemaColor(Color(0xFF2B3447), accentOnDark, 0.18f)
        } else {
            Color(0xFF1F2636)
        }
        val consoleBezelHighlight = Color(0xFFFFFFFF).copy(alpha = 0.14f)
        val consoleKeyBg = blendTvCinemaColor(Color(0xFF1A2130), p.accent, 0.05f)
        val consoleKeyBorder = Color(0xFF333F56)

        // Adaptive EPG Card surfaces (high contrast in both light & dark themes)
        val cardSurface = if (p.isDark) {
            blendTvCinemaColor(p.surface, Color(0xFF121621), 0.35f)
        } else {
            blendTvCinemaColor(p.surface, Color(0xFFFFFFFF), 0.45f)
        }
        val cardSurfaceActive = if (p.isDark) {
            blendTvCinemaColor(cardSurface, p.accent, 0.16f)
        } else {
            blendTvCinemaColor(cardSurface, p.accent, 0.09f)
        }
        val cardSurfaceSubtle = if (p.isDark) {
            blendTvCinemaColor(p.surface2, Color(0xFF0E121B), 0.30f)
        } else {
            blendTvCinemaColor(p.surface2, Color(0xFFF3F5FA), 0.40f)
        }
        val cardBorder = if (p.isDark) {
            p.borderColor.copy(alpha = max(p.borderColor.alpha, 0.24f))
        } else {
            blendTvCinemaColor(p.ink, p.surface, 0.80f)
        }
        val cardBorderActive = if (p.isDark) accentOnDark else p.accent
        val cardInkPrimary = ensureTvCinemaInk(p.ink, cardSurface, 5.4f)
        val cardInkSecondary = ensureTvCinemaMutedInk(p.inkMuted, cardSurface, 4.0f)
        val cardInkMuted = ensureTvCinemaMutedInk(p.inkMuted.copy(alpha = 0.86f), cardSurface, 3.4f)

        // Category Ribbon surfaces
        val ribbonShellBg = if (p.isDark) {
            blendTvCinemaColor(Color(0xFF111520), p.surface, 0.35f)
        } else {
            blendTvCinemaColor(p.surface2, Color(0xFFECEFF5), 0.40f)
        }
        val ribbonShellBorder = if (p.isDark) {
            Color(0xFF283145)
        } else {
            blendTvCinemaColor(p.ink, ribbonShellBg, 0.82f)
        }
        val ribbonUnselectedBg = if (p.isDark) {
            Color(0xFF19202F).copy(alpha = 0.72f)
        } else {
            Color(0xFFFFFFFF).copy(alpha = 0.85f)
        }
        val ribbonUnselectedInk = ensureTvCinemaInk(
            if (p.isDark) Color(0xFFD6DEEC) else Color(0xFF1E2433),
            ribbonUnselectedBg,
            5.0f
        )
        val ribbonSelectedBg = if (p.isDark) accentOnDark else p.accent
        val ribbonSelectedInk = ensureTvCinemaInk(p.onAccent, ribbonSelectedBg, 4.8f)
        val ribbonSelectedBorder = blendTvCinemaColor(ribbonSelectedBg, Color.White, 0.28f)

        TvCinemaStudioPalette(
            isDark = p.isDark,
            consoleOuterBg = consoleOuter,
            consoleInnerBg = consoleInner,
            consoleBayBg = consoleBay,
            consoleBezelBorder = consoleBezelBorder,
            consoleBezelHighlight = consoleBezelHighlight,
            consoleHardwareKeyBg = consoleKeyBg,
            consoleHardwareKeyBorder = consoleKeyBorder,
            consoleInkPrimary = Color(0xFFF5F7FC),
            consoleInkSecondary = Color(0xFFC0CADC),
            consoleInkMuted = Color(0xFF8B98B0),
            consoleShadow = if (p.isDark) Color(0xFF020306) else Color(0xFF0F1422).copy(alpha = 0.34f),
            cardSurface = cardSurface,
            cardSurfaceActive = cardSurfaceActive,
            cardSurfaceSubtle = cardSurfaceSubtle,
            cardBorder = cardBorder,
            cardBorderActive = cardBorderActive,
            cardShadow = if (p.isDark) Color(0xFF030408) else Color(0xFF111520).copy(alpha = 0.14f),
            cardInkPrimary = cardInkPrimary,
            cardInkSecondary = cardInkSecondary,
            cardInkMuted = cardInkMuted,
            ribbonShellBg = ribbonShellBg,
            ribbonShellBorder = ribbonShellBorder,
            ribbonUnselectedBg = ribbonUnselectedBg,
            ribbonUnselectedInk = ribbonUnselectedInk,
            ribbonSelectedBg = ribbonSelectedBg,
            ribbonSelectedInk = ribbonSelectedInk,
            ribbonSelectedBorder = ribbonSelectedBorder,
            accent = p.accent,
            accentOnDark = accentOnDark,
            accentSecondary = accentSecondaryOnDark,
            onAccent = ensureTvCinemaInk(p.onAccent, p.accent, 4.6f),
            tallyCrimson = Color(0xFFFF2E4D),
            tallyCrimsonGlow = Color(0xFFFF526B),
            tallyStandbyAmber = Color(0xFFF5A623),
            signalEmerald = Color(0xFF2CE59B),
            signalCyan = Color(0xFF39D5FF),
            signalAmber = Color(0xFFFFC145),
            signalCoral = Color(0xFFFF5B6E),
            uhdGold = Color(0xFFFFCA4F),
            hdCyan = Color(0xFF42DCFF),
            hlsViolet = Color(0xFFB38CFF),
            sdSlate = Color(0xFF93A3BC),
            favoriteGold = Color(0xFFFFC53D),
            favoriteGoldSurface = Color(0xFFFFC53D).copy(alpha = if (p.isDark) 0.18f else 0.22f)
        )
    }
}

// -------------------------------------------------------------------------------------------------
// SECTION 2: QUALITY PROFILE, CHANNEL IDENTITY, COUNTRY RESOLVER & EPG SCHEDULE ENGINE
// -------------------------------------------------------------------------------------------------

private enum class TvQualityTier {
    UHD_4K,
    FULL_HD,
    HD_720,
    HLS_ADAPTIVE,
    STANDARD
}

@Immutable
private data class TvVideoQualityProfile(
    val shortBadge: String,
    val fullSpecLabel: String,
    val codecLabel: String,
    val frameRateLabel: String,
    val audioLayoutLabel: String,
    val targetBitrateMbps: Float,
    val snrBaseDb: Float,
    val signalBarFloor: Float,
    val tier: TvQualityTier
)

private fun parseTvVideoQualityProfile(rawQuality: String): TvVideoQualityProfile {
    val clean = rawQuality.trim().uppercase(Locale.US)
    return when {
        clean.contains("4K") || clean.contains("UHD") || clean.contains("2160") -> TvVideoQualityProfile(
            shortBadge = "4K UHD",
            fullSpecLabel = "3840x2160 HDR10",
            codecLabel = "HEVC H.265 10-bit",
            frameRateLabel = "60 FPS",
            audioLayoutLabel = "5.1 SURROUND",
            targetBitrateMbps = 18.6f,
            snrBaseDb = 36.8f,
            signalBarFloor = 0.86f,
            tier = TvQualityTier.UHD_4K
        )
        clean.contains("1080") || clean.contains("FHD") || clean.contains("FULL HD") -> TvVideoQualityProfile(
            shortBadge = "1080P HD",
            fullSpecLabel = "1920x1080 Progressive",
            codecLabel = "H.264 AVC High",
            frameRateLabel = "60 FPS",
            audioLayoutLabel = "AAC 256k ST",
            targetBitrateMbps = 8.4f,
            snrBaseDb = 34.4f,
            signalBarFloor = 0.78f,
            tier = TvQualityTier.FULL_HD
        )
        clean.contains("720") || clean == "HD" || clean.contains(" HD") || clean.startsWith("HD") -> TvVideoQualityProfile(
            shortBadge = if (clean.contains("720")) "720P HD" else "HD LIVE",
            fullSpecLabel = "1280x720 Broadcast",
            codecLabel = "H.264 Main L4.0",
            frameRateLabel = "50 FPS",
            audioLayoutLabel = "AAC 192k ST",
            targetBitrateMbps = 5.2f,
            snrBaseDb = 32.6f,
            signalBarFloor = 0.72f,
            tier = TvQualityTier.HD_720
        )
        clean.contains("HLS") || clean.contains("FAST") || clean.contains("DASH") || clean.contains("M3U") || clean.contains("LIVE") -> TvVideoQualityProfile(
            shortBadge = when {
                clean.contains("FAST") -> "FAST HD"
                clean.contains("DASH") -> "DASH HD"
                clean.contains("HLS") -> "HLS LIVE"
                else -> "LIVE HD"
            },
            fullSpecLabel = "Adaptive ABR Stream",
            codecLabel = "HLS / MPEG-TS",
            frameRateLabel = "30 FPS",
            audioLayoutLabel = "AAC 160k ST",
            targetBitrateMbps = 4.6f,
            snrBaseDb = 31.8f,
            signalBarFloor = 0.70f,
            tier = TvQualityTier.HLS_ADAPTIVE
        )
        clean.isBlank() -> TvVideoQualityProfile(
            shortBadge = "HLS HD",
            fullSpecLabel = "Adaptive Broadcast",
            codecLabel = "HLS / H.264",
            frameRateLabel = "30 FPS",
            audioLayoutLabel = "STEREO AAC",
            targetBitrateMbps = 4.8f,
            snrBaseDb = 31.5f,
            signalBarFloor = 0.68f,
            tier = TvQualityTier.HLS_ADAPTIVE
        )
        else -> TvVideoQualityProfile(
            shortBadge = clean.take(9),
            fullSpecLabel = "Broadcast Feed",
            codecLabel = "MPEG-4 AVC",
            frameRateLabel = "29.97 FPS",
            audioLayoutLabel = "STEREO 128k",
            targetBitrateMbps = 3.1f,
            snrBaseDb = 29.4f,
            signalBarFloor = 0.60f,
            tier = TvQualityTier.STANDARD
        )
    }
}

@Immutable
private data class TvQualityBadgeStyle(
    val containerColor: Color,
    val contentColor: Color,
    val borderColor: Color
)

private fun resolveTvQualityBadgeStyle(
    tier: TvQualityTier,
    palette: TvCinemaStudioPalette,
    onDarkSurface: Boolean
): TvQualityBadgeStyle {
    val tierBase = when (tier) {
        TvQualityTier.UHD_4K -> palette.uhdGold
        TvQualityTier.FULL_HD -> palette.hdCyan
        TvQualityTier.HD_720 -> palette.signalEmerald
        TvQualityTier.HLS_ADAPTIVE -> palette.hlsViolet
        TvQualityTier.STANDARD -> palette.sdSlate
    }
    return if (onDarkSurface) {
        TvQualityBadgeStyle(
            containerColor = tierBase.copy(alpha = 0.16f),
            contentColor = blendTvCinemaColor(tierBase, Color.White, 0.25f),
            borderColor = tierBase.copy(alpha = 0.52f)
        )
    } else {
        val container = tierBase.copy(alpha = 0.18f)
        val darkened = blendTvCinemaColor(tierBase, Color(0xFF0A0D14), 0.56f)
        TvQualityBadgeStyle(
            containerColor = container,
            contentColor = ensureTvCinemaInk(darkened, palette.cardSurface, 5.0f),
            borderColor = tierBase.copy(alpha = 0.55f)
        )
    }
}

private enum class TvBroadcastCategoryKind {
    ALL,
    MUSIC,
    CONCERTS,
    KPOP_JPOP,
    NEWS,
    SPORTS,
    MOVIES,
    FAVORITES,
    DOCUMENTARY,
    KIDS,
    ENTERTAINMENT,
    CULTURE,
    GENERAL
}

private fun classifyTvCategoryKind(rawCategory: String): TvBroadcastCategoryKind {
    val c = rawCategory.trim().lowercase(Locale.US)
    return when {
        c.isEmpty() || c == "all" || c.contains("worldwide") -> TvBroadcastCategoryKind.ALL
        c.contains("fav") || c.contains("star") || c.contains("saved") -> TvBroadcastCategoryKind.FAVORITES
        c.contains("k-pop") || c.contains("kpop") || c.contains("j-pop") || c.contains("jpop") || c.contains("asia") -> TvBroadcastCategoryKind.KPOP_JPOP
        c.contains("concert") || c.contains("festival") || c.contains("live stage") || c.contains("session") -> TvBroadcastCategoryKind.CONCERTS
        c.contains("music") || c.contains("mtv") || c.contains("radio") || c.contains("chart") || c.contains("audio") -> TvBroadcastCategoryKind.MUSIC
        c.contains("news") || c.contains("weather") || c.contains("business") || c.contains("legislative") -> TvBroadcastCategoryKind.NEWS
        c.contains("sport") || c.contains("motor") || c.contains("outdoor") || c.contains("race") -> TvBroadcastCategoryKind.SPORTS
        c.contains("movie") || c.contains("cinema") || c.contains("film") || c.contains("classic") || c.contains("series") -> TvBroadcastCategoryKind.MOVIES
        c.contains("doc") || c.contains("science") || c.contains("edu") || c.contains("history") -> TvBroadcastCategoryKind.DOCUMENTARY
        c.contains("kid") || c.contains("anim") || c.contains("family") -> TvBroadcastCategoryKind.KIDS
        c.contains("cultur") || c.contains("art") || c.contains("travel") || c.contains("life") -> TvBroadcastCategoryKind.CULTURE
        c.contains("entertain") || c.contains("comedy") || c.contains("show") -> TvBroadcastCategoryKind.ENTERTAINMENT
        else -> TvBroadcastCategoryKind.GENERAL
    }
}

private fun resolveTvCategoryIcon(kind: TvBroadcastCategoryKind): ImageVector = when (kind) {
    TvBroadcastCategoryKind.ALL -> Icons.Rounded.GridView
    TvBroadcastCategoryKind.MUSIC -> Icons.Rounded.MusicNote
    TvBroadcastCategoryKind.CONCERTS -> Icons.Rounded.Headphones
    TvBroadcastCategoryKind.KPOP_JPOP -> Icons.Rounded.AutoAwesome
    TvBroadcastCategoryKind.NEWS -> Icons.Rounded.Public
    TvBroadcastCategoryKind.SPORTS -> Icons.Rounded.Speed
    TvBroadcastCategoryKind.MOVIES -> Icons.Rounded.LiveTv
    TvBroadcastCategoryKind.FAVORITES -> Icons.Rounded.Star
    TvBroadcastCategoryKind.DOCUMENTARY -> Icons.Rounded.Album
    TvBroadcastCategoryKind.KIDS -> Icons.Rounded.Favorite
    TvBroadcastCategoryKind.ENTERTAINMENT -> Icons.Rounded.Tv
    TvBroadcastCategoryKind.CULTURE -> Icons.Rounded.Radio
    TvBroadcastCategoryKind.GENERAL -> Icons.Rounded.LiveTv
}

private fun resolveTvCategoryAccentColor(kind: TvBroadcastCategoryKind, fallback: Color): Color = when (kind) {
    TvBroadcastCategoryKind.ALL -> fallback
    TvBroadcastCategoryKind.MUSIC -> Color(0xFFFF4D8D)
    TvBroadcastCategoryKind.CONCERTS -> Color(0xFFFF7A3D)
    TvBroadcastCategoryKind.KPOP_JPOP -> Color(0xFFC26BFF)
    TvBroadcastCategoryKind.NEWS -> Color(0xFF39C5FF)
    TvBroadcastCategoryKind.SPORTS -> Color(0xFF2CE59B)
    TvBroadcastCategoryKind.MOVIES -> Color(0xFFFFC145)
    TvBroadcastCategoryKind.FAVORITES -> Color(0xFFFFC53D)
    TvBroadcastCategoryKind.DOCUMENTARY -> Color(0xFF4EE0C5)
    TvBroadcastCategoryKind.KIDS -> Color(0xFFFF82B2)
    TvBroadcastCategoryKind.ENTERTAINMENT -> Color(0xFF7B8BFF)
    TvBroadcastCategoryKind.CULTURE -> Color(0xFFE09F5A)
    TvBroadcastCategoryKind.GENERAL -> fallback
}

private fun formatTvCategoryDisplayLabel(rawCategory: String): String {
    val trimmed = rawCategory.trim()
    if (trimmed.isEmpty()) return "ALL"
    val lower = trimmed.lowercase(Locale.US)
    return when (lower) {
        "all" -> "ALL"
        "music" -> "MUSIC TV"
        "concerts" -> "CONCERTS"
        "kpop", "k-pop", "jpop", "k-pop / j-pop" -> "K-POP / J-POP"
        "news" -> "NEWS"
        "sports" -> "SPORTS"
        "movies", "cinema" -> "MOVIES"
        "favorites", "favs" -> "FAVORITES"
        "documentary" -> "DOCS"
        "entertainment" -> "VARIETY"
        "animation" -> "ANIME & TOONS"
        "kids" -> "KIDS"
        "classic" -> "CLASSICS"
        "comedy" -> "COMEDY"
        "culture" -> "CULTURE"
        "science" -> "SCIENCE"
        "travel" -> "TRAVEL"
        "weather" -> "WEATHER"
        else -> trimmed.uppercase(Locale.US)
    }
}

private fun resolveBroadcastCountryName(rawCode: String): Pair<String, String> {
    val code = rawCode.trim().uppercase(Locale.US)
    if (code.isBlank() || code == "ALL" || code == "INT" || code == "WORLD" || code == "WORLDWIDE") {
        return "INTL" to "GLOBAL"
    }
    val map = mapOf(
        "US" to "UNITED STATES",
        "USA" to "UNITED STATES",
        "GB" to "UNITED KINGDOM",
        "UK" to "UNITED KINGDOM",
        "JP" to "JAPAN",
        "KR" to "SOUTH KOREA",
        "CA" to "CANADA",
        "DE" to "GERMANY",
        "FR" to "FRANCE",
        "ES" to "SPAIN",
        "IT" to "ITALY",
        "BR" to "BRAZIL",
        "MX" to "MEXICO",
        "AU" to "AUSTRALIA",
        "IN" to "INDIA",
        "NL" to "NETHERLANDS",
        "SE" to "SWEDEN",
        "NO" to "NORWAY",
        "PL" to "POLAND",
        "TR" to "TURKEY",
        "AR" to "ARGENTINA",
        "CL" to "CHILE",
        "CO" to "COLOMBIA",
        "PH" to "PHILIPPINES",
        "TH" to "THAILAND",
        "ID" to "INDONESIA",
        "SG" to "SINGAPORE",
        "TW" to "TAIWAN",
        "HK" to "HONG KONG",
        "AE" to "UAE",
        "ZA" to "SOUTH AFRICA",
        "NZ" to "NEW ZEALAND",
        "PT" to "PORTUGAL",
        "CH" to "SWITZERLAND",
        "AT" to "AUSTRIA",
        "BE" to "BELGIUM",
        "IE" to "IRELAND",
        "FI" to "FINLAND",
        "DK" to "DENMARK",
        "LIVE" to "LIVE FEED"
    )
    val shortCode = if (code.length <= 4) code else code.take(3)
    val fullName = map[code] ?: code
    return shortCode to fullName
}

@Immutable
private data class TvChannelIdentitySpec(
    val virtualNumber: String,
    val monogram: String,
    val transponderSpec: String,
    val muxSlot: String,
    val towerPrimaryColor: Color,
    val towerSecondaryColor: Color,
    val categoryKind: TvBroadcastCategoryKind,
    val countryShort: String,
    val countryFull: String
)

private val tvNetworkGradientPairs = listOf(
    Color(0xFF1F3B8F) to Color(0xFF0E1B44),
    Color(0xFF7B2459) to Color(0xFF2B0E24),
    Color(0xFF0F5E66) to Color(0xFF082830),
    Color(0xFF8C3B19) to Color(0xFF33140A),
    Color(0xFF472C8A) to Color(0xFF1B103D),
    Color(0xFF1D6644) to Color(0xFF0A2B1D),
    Color(0xFF7D2434) to Color(0xFF2C0B13),
    Color(0xFF25507A) to Color(0xFF0E2136)
)

private fun synthesizeTvChannelIdentity(
    channelName: String,
    category: String,
    country: String
): TvChannelIdentitySpec {
    val seed = abs((channelName.lowercase(Locale.US) + "|" + category.lowercase(Locale.US)).hashCode())
    val chNum = 10 + (seed % 889)
    val formattedNum = String.format(Locale.US, "%03d", chNum)

    val cleanedWords = channelName
        .replace(Regex("[^A-Za-z0-9 ]"), " ")
        .trim()
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }

    val monogram = when {
        cleanedWords.isEmpty() -> "TV"
        cleanedWords.size == 1 -> cleanedWords[0].take(3).uppercase(Locale.US)
        else -> (cleanedWords[0].take(1) + cleanedWords[1].take(1) + (cleanedWords.getOrNull(2)?.take(1) ?: ""))
            .take(3)
            .uppercase(Locale.US)
    }

    val freqGhz = 10.750f + ((seed % 195) * 0.011f)
    val polarization = if (seed % 2 == 0) "H" else "V"
    val transponderSpec = String.format(Locale.US, "%.3f GHz %s", freqGhz, polarization)
    val muxSlot = "MUX-${String.format(Locale.US, "%02d", 1 + (seed % 32))}"

    val gradientPair = tvNetworkGradientPairs[seed % tvNetworkGradientPairs.size]
    val (countryShort, countryFull) = resolveBroadcastCountryName(country)

    return TvChannelIdentitySpec(
        virtualNumber = formattedNum,
        monogram = monogram,
        transponderSpec = transponderSpec,
        muxSlot = muxSlot,
        towerPrimaryColor = gradientPair.first,
        towerSecondaryColor = gradientPair.second,
        categoryKind = classifyTvCategoryKind(category),
        countryShort = countryShort,
        countryFull = countryFull
    )
}

@Immutable
private data class TvEpgProgramSlot(
    val nowTitle: String,
    val nextTitle: String,
    val timeWindowLabel: String,
    val remainingLabel: String,
    val progressFraction: Float
)

private fun synthesizeTvEpgProgramSlot(
    channelName: String,
    categoryKind: TvBroadcastCategoryKind,
    clockMinuteTick: Int
): TvEpgProgramSlot {
    val cal = Calendar.getInstance()
    val hour = cal.get(Calendar.HOUR_OF_DAY)
    val minute = cal.get(Calendar.MINUTE)
    val seed = abs(channelName.hashCode() + hour * 31)

    // Broadcast blocks alternate cleanly between 30-min and 60-min EPG grid slots
    val isHalfHourSlot = (seed % 3 == 0)
    val slotMinutes = if (isHalfHourSlot) 30 else 60
    val elapsedInSlot = if (isHalfHourSlot) (minute % 30) else minute
    val startMin = if (isHalfHourSlot) (if (minute < 30) 0 else 30) else 0
    val endTotalMin = hour * 60 + startMin + slotMinutes
    val endHour = (endTotalMin / 60) % 24
    val endMin = endTotalMin % 60
    val remainingMin = max(1, slotMinutes - elapsedInSlot)
    val progress = ((elapsedInSlot.toFloat() + ((clockMinuteTick % 60) / 60f)) / slotMinutes.toFloat())
        .coerceIn(0.06f, 0.96f)

    val programPool = when (categoryKind) {
        TvBroadcastCategoryKind.MUSIC -> listOf(
            "Global Visual Chart Countdown" to "After-Hours Music Video Mix",
            "Live Studio Video Rotation" to "Indie & Synth Showcase",
            "Non-Stop Hi-Fi Music Videos" to "Classic Vault Video Hour",
            "Prime Time Beats Broadcast" to "Late Night Electronic Visuals"
        )
        TvBroadcastCategoryKind.CONCERTS -> listOf(
            "Main Stage Live Encore" to "Acoustic Unplugged Session",
            "World Tour Arena Broadcast" to "Festival Headliner Replay",
            "Symphonic Live Hall Feed" to "Backstage Soundcheck Special"
        )
        TvBroadcastCategoryKind.KPOP_JPOP -> listOf(
            "Seoul & Tokyo Chart Live" to "Idol Stage Performance Cut",
            "Asia Pop Countdown Broadcast" to "J-Pop & City Pop Visuals",
            "New Wave Music Show Feed" to "Dance Practice & Live Stages"
        )
        TvBroadcastCategoryKind.NEWS -> listOf(
            "International Desk Live Briefing" to "Global Markets & Tech Hour",
            "Breaking Broadcast Bulletin" to "World Correspondent Report",
            "24H Newsroom Live Coverage" to "Evening Analysis & Weather"
        )
        TvBroadcastCategoryKind.SPORTS -> listOf(
            "Matchday Live Studio Feed" to "Post-Game Tactical Replay",
            "Championship Highlights Desk" to "Motorsport & Arena Briefing",
            "Live Pitchside Broadcast" to "Classic Tournament Archive"
        )
        TvBroadcastCategoryKind.MOVIES -> listOf(
            "Widescreen Feature Presentation" to "Director's Cut Late Cinema",
            "Matinee Cinema Showcase" to "Classic Noir & Cult Feature",
            "Prime Cinema Broadcast" to "Behind The Lens Documentary"
        )
        TvBroadcastCategoryKind.DOCUMENTARY -> listOf(
            "Deep Earth & Cosmos Feature" to "Sound & Architecture Chronicles",
            "Modern Engineering Uncovered" to "Wild Horizon Expedition"
        )
        TvBroadcastCategoryKind.KIDS -> listOf(
            "Morning Animation Showcase" to "Family Adventure Double Bill",
            "Creative World Animated Hour" to "Classic Toon Marathon"
        )
        TvBroadcastCategoryKind.CULTURE -> listOf(
            "Design & World Arts Journal" to "Culinary & City Walk Live",
            "Cinema & Music Heritage Hour" to "Global Festivals Spotlight"
        )
        else -> listOf(
            "Live Broadcast Master Feed" to "Primetime Showcase Hour",
            "Continuous FAST Cinema Stream" to "Featured Evening Broadcast",
            "Studio Direct Live Program" to "Up Next: Spotlight Special"
        )
    }
    val chosen = programPool[seed % programPool.size]
    val windowLabel = String.format(
        Locale.US,
        "%02d:%02d – %02d:%02d",
        hour,
        startMin,
        endHour,
        endMin
    )
    return TvEpgProgramSlot(
        nowTitle = chosen.first,
        nextTitle = chosen.second,
        timeWindowLabel = windowLabel,
        remainingLabel = "${remainingMin}m left",
        progressFraction = progress
    )
}

private fun formatLiveSmpteTimecode(frameIndex: Int): String {
    val cal = Calendar.getInstance()
    val hh = cal.get(Calendar.HOUR_OF_DAY)
    val mm = cal.get(Calendar.MINUTE)
    val ss = cal.get(Calendar.SECOND)
    val ff = abs(frameIndex) % 30
    return String.format(Locale.US, "%02d:%02d:%02d:%02d", hh, mm, ss, ff)
}

// -------------------------------------------------------------------------------------------------
// SECTION 3: 60FPS BROADCAST SIGNAL PHYSICS & TELEMETRY STATE ENGINE
// -------------------------------------------------------------------------------------------------

@Stable
private class TvCinemaTelemetryState(
    initialBitrateMbps: Float,
    initialSnrDb: Float
) {
    var phaseSec by mutableFloatStateOf(0f)
    var smpteFrame by mutableIntStateOf(0)
    var zapFlashAlpha by mutableFloatStateOf(0f)
    var currentBitrateMbps by mutableFloatStateOf(initialBitrateMbps)
    var currentSnrDb by mutableFloatStateOf(initialSnrDb)
    var bufferHealth by mutableFloatStateOf(0.92f)
    var latencyMs by mutableIntStateOf(42)
    var leftAudioLevel by mutableFloatStateOf(0.18f)
    var rightAudioLevel by mutableFloatStateOf(0.16f)
    var leftPeakHold by mutableFloatStateOf(0.24f)
    var rightPeakHold by mutableFloatStateOf(0.22f)
    var scanSweepNorm by mutableFloatStateOf(0f)
    var minuteTick by mutableIntStateOf(0)

    // 10 discrete RF carrier bars (0f..1f)
    val rfSignalBars = FloatArray(10) { idx -> 0.35f + idx * 0.055f }
    val rfPeakCaps = FloatArray(10) { idx -> 0.40f + idx * 0.055f }
}

@Composable
private fun rememberTvCinemaTelemetryState(
    channelKey: String,
    isLive: Boolean,
    qualityProfile: TvVideoQualityProfile
): TvCinemaTelemetryState {
    val state = remember {
        TvCinemaTelemetryState(
            initialBitrateMbps = qualityProfile.targetBitrateMbps,
            initialSnrDb = qualityProfile.snrBaseDb
        )
    }

    // Trigger authentic tuner digital-lock flash whenever channel switches
    LaunchedEffect(channelKey) {
        state.zapFlashAlpha = 1.0f
    }

    LaunchedEffect(isLive, qualityProfile.shortBadge, channelKey) {
        var lastNanos = 0L
        var telemetrySampleAccum = 0f
        var frameAccum = 0f
        var secAccum = 0f
        val channelSeed = abs(channelKey.hashCode() % 97) * 0.13f

        while (true) {
            withFrameNanos { nowNanos ->
                val dt = if (lastNanos == 0L) {
                    0.016f
                } else {
                    ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                }
                lastNanos = nowNanos

                val speedFactor = if (isLive) 1.0f else 0.22f
                state.phaseSec += dt * speedFactor
                state.scanSweepNorm = (state.scanSweepNorm + dt * (if (isLive) 0.44f else 0.11f)) % 1.0f

                // Smoothly decay tuner lock-in flash
                if (state.zapFlashAlpha > 0.002f) {
                    state.zapFlashAlpha = (state.zapFlashAlpha - dt * 2.8f).coerceAtLeast(0f)
                }

                // Advance SMPTE frame index at 30fps cadence
                frameAccum += dt * 30f
                if (frameAccum >= 1f) {
                    val advance = floor(frameAccum).toInt()
                    state.smpteFrame = (state.smpteFrame + advance) % 30
                    frameAccum -= advance
                }

                // Update minute tick every second for subtle EPG bar progression
                secAccum += dt
                if (secAccum >= 1f) {
                    state.minuteTick = (state.minuteTick + 1) % 3600
                    secAccum -= 1f
                }

                val t = state.phaseSec
                val floorLevel = qualityProfile.signalBarFloor

                // Update 10 RF carrier bars with harmonic atmospheric scintillation
                for (i in 0 until 10) {
                    val normIdx = i / 9f
                    val target = if (isLive) {
                        val envelope = (floorLevel * (0.62f + 0.38f * normIdx))
                        val waveA = sin(t * (2.4f + i * 0.33f) + channelSeed + i * 0.7f) * 0.11f
                        val waveB = cos(t * (4.1f + i * 0.21f) - i * 0.45f) * 0.06f
                        val lockBoost = (1f - state.zapFlashAlpha * 0.55f)
                        ((envelope + waveA + waveB) * lockBoost).coerceIn(0.14f, 0.98f)
                    } else {
                        (0.12f + 0.06f * sin(t * 1.4f + i * 0.5f)).coerceIn(0.06f, 0.24f)
                    }
                    val smoothed = state.rfSignalBars[i] + (target - state.rfSignalBars[i]) * min(1f, dt * 11f)
                    state.rfSignalBars[i] = smoothed
                    if (smoothed >= state.rfPeakCaps[i]) {
                        state.rfPeakCaps[i] = smoothed
                    } else {
                        state.rfPeakCaps[i] = (state.rfPeakCaps[i] - dt * 0.32f).coerceAtLeast(smoothed)
                    }
                }

                // Stereo broadcast audio meter kinematics
                val targetLeft = if (isLive) {
                    val beat = 0.52f + 0.24f * sin(t * 5.2f + channelSeed) + 0.14f * sin(t * 11.3f) + 0.08f * cos(t * 17.7f)
                    beat.coerceIn(0.18f, 0.96f)
                } else {
                    0.07f + 0.02f * sin(t * 1.8f)
                }
                val targetRight = if (isLive) {
                    val beat = 0.50f + 0.23f * sin(t * 5.0f + channelSeed + 0.42f) + 0.15f * cos(t * 10.7f) + 0.08f * sin(t * 16.1f)
                    beat.coerceIn(0.16f, 0.95f)
                } else {
                    0.06f + 0.02f * cos(t * 1.6f)
                }

                state.leftAudioLevel += (targetLeft - state.leftAudioLevel) * min(1f, dt * 14f)
                state.rightAudioLevel += (targetRight - state.rightAudioLevel) * min(1f, dt * 14f)

                state.leftPeakHold = if (state.leftAudioLevel >= state.leftPeakHold) {
                    state.leftAudioLevel
                } else {
                    (state.leftPeakHold - dt * 0.28f).coerceAtLeast(state.leftAudioLevel)
                }
                state.rightPeakHold = if (state.rightAudioLevel >= state.rightPeakHold) {
                    state.rightAudioLevel
                } else {
                    (state.rightPeakHold - dt * 0.28f).coerceAtLeast(state.rightAudioLevel)
                }

                // Throttled numeric bitrate/SNR telemetry cadence (~4 Hz so digits stay readable)
                telemetrySampleAccum += dt
                if (telemetrySampleAccum >= 0.26f) {
                    telemetrySampleAccum = 0f
                    if (isLive) {
                        val jitter = sin(t * 2.1f + channelSeed) * 0.42f + cos(t * 3.7f) * 0.24f
                        state.currentBitrateMbps = (qualityProfile.targetBitrateMbps + jitter).coerceAtLeast(1.2f)
                        state.currentSnrDb = (qualityProfile.snrBaseDb + sin(t * 1.7f) * 1.1f).coerceIn(22.0f, 41.9f)
                        state.bufferHealth = (0.89f + 0.09f * sin(t * 0.9f + channelSeed)).coerceIn(0.72f, 0.99f)
                        state.latencyMs = (36 + (sin(t * 1.5f) * 9f).roundToInt()).coerceIn(22, 68)
                    } else {
                        state.currentBitrateMbps = 0.0f
                        state.currentSnrDb = 0.0f
                        state.bufferHealth = 0.15f
                        state.latencyMs = 0
                    }
                }
            }
        }
    }

    return state
}


// -------------------------------------------------------------------------------------------------
// SECTION 4: PUBLIC BROADCAST SIGNAL METER & DUAL-TRACE WAVEFORM SCOPE CANVAS
// -------------------------------------------------------------------------------------------------

@Composable
fun BounzeBroadcastSignalMeterCanvas(
    isLive: Boolean,
    qualityLabel: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val qualityProfile = remember(qualityLabel) { parseTvVideoQualityProfile(qualityLabel) }
    val telemetry = rememberTvCinemaTelemetryState(
        channelKey = "scope_${qualityProfile.shortBadge}_$isLive",
        isLive = isLive,
        qualityProfile = qualityProfile
    )

    val luminousAccent = remember(accentColor) { liftAccentForDarkMonitor(accentColor) }
    val secondaryTraceColor = remember(luminousAccent) {
        blendTvCinemaColor(luminousAccent, Color(0xFF42E2FF), 0.45f)
    }

    val liveSignalGreen = Color(0xFF2CE59B)
    val liveSignalCyan = Color(0xFF39D5FF)
    val liveSignalAmber = Color(0xFFFFC145)
    val liveSignalCrimson = Color(0xFFFF3E5B)

    // Pre-allocated Android Paint objects for crisp anti-aliased monospace CRT labels
    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.MONOSPACE
            isFakeBoldText = true
            textAlign = Paint.Align.LEFT
        }
    }
    val rightLabelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.MONOSPACE
            isFakeBoldText = true
            textAlign = Paint.Align.RIGHT
        }
    }

    // Reusable Path objects to minimize per-frame GC pressure inside Canvas draw lambda
    val primaryWavePath = remember { Path() }
    val primaryFillPath = remember { Path() }
    val secondaryWavePath = remember { Path() }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(84.dp)
            .clip(RoundedCornerShape(14.dp))
    ) {
        val w = size.width
        val h = size.height
        if (w <= 4f || h <= 4f) return@Canvas

        val cornerRad = 14.dp.toPx()
        val pad = 7.dp.toPx()
        val phase = telemetry.phaseSec
        val isCompactWidth = w < 230.dp.toPx()

        // 1. Recessed CRT / OLED Broadcast Monitor Housing
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF06090F),
                    Color(0xFF0B111C),
                    Color(0xFF070A11)
                )
            ),
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = CornerRadius(cornerRad, cornerRad)
        )

        // Subtle phosphor ambient under-glow when live
        if (isLive) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        luminousAccent.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.56f, h * 0.54f),
                    radius = max(w, h) * 0.65f
                ),
                radius = max(w, h) * 0.65f,
                center = Offset(w * 0.56f, h * 0.54f)
            )
        }

        // 2. Broadcast Vectorscope Calibration Graticule Grid
        val gridRows = 4
        val gridCols = if (isCompactWidth) 8 else 12
        val gridColor = Color(0xFF3A4D6B).copy(alpha = if (isLive) 0.28f else 0.18f)
        for (r in 1 until gridRows) {
            val y = h * (r / gridRows.toFloat())
            drawLine(
                color = gridColor,
                start = Offset(pad, y),
                end = Offset(w - pad, y),
                strokeWidth = 0.75.dp.toPx(),
                pathEffect = if (r == gridRows / 2) {
                    PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()), 0f)
                } else {
                    null
                }
            )
        }
        for (c in 1 until gridCols) {
            val x = w * (c / gridCols.toFloat())
            drawLine(
                color = gridColor.copy(alpha = gridColor.alpha * 0.75f),
                start = Offset(x, pad),
                end = Offset(x, h - pad),
                strokeWidth = 0.7.dp.toPx()
            )
        }

        // Top telemetry text header height reservation
        val headerBandH = min(h * 0.28f, 20.dp.toPx())
        val contentTop = pad + headerBandH
        val contentBottom = h - pad
        val contentHeight = (contentBottom - contentTop).coerceAtLeast(16f)

        // Layout partition:
        //   [RF Signal Bars 28%]  |  [Dual-Trace Waveform Scope 58%]  |  [L/R Audio Ladder 14%]
        val rfZoneLeft = pad + 2.dp.toPx()
        val rfZoneWidth = (w * (if (isCompactWidth) 0.30f else 0.26f)).coerceAtLeast(52.dp.toPx())
        val audioZoneWidth = if (isCompactWidth) 18.dp.toPx() else 26.dp.toPx()
        val audioZoneLeft = w - pad - audioZoneWidth
        val scopeLeft = rfZoneLeft + rfZoneWidth + 8.dp.toPx()
        val scopeRight = (audioZoneLeft - 8.dp.toPx()).coerceAtLeast(scopeLeft + 24f)
        val scopeWidth = (scopeRight - scopeLeft).coerceAtLeast(20f)

        // Subtle vertical instrument bay dividers
        drawLine(
            color = Color(0xFF2B384F).copy(alpha = 0.55f),
            start = Offset(rfZoneLeft + rfZoneWidth + 4.dp.toPx(), contentTop),
            end = Offset(rfZoneLeft + rfZoneWidth + 4.dp.toPx(), contentBottom),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
            color = Color(0xFF2B384F).copy(alpha = 0.55f),
            start = Offset(audioZoneLeft - 4.dp.toPx(), contentTop),
            end = Offset(audioZoneLeft - 4.dp.toPx(), contentBottom),
            strokeWidth = 1.dp.toPx()
        )

        // 3. LEFT BAY: 10-COLUMN SEGMENTED RF CARRIER SIGNAL BARS
        val barCount = 10
        val barGap = 2.dp.toPx()
        val barWidth = ((rfZoneWidth - barGap * (barCount - 1)) / barCount).coerceAtLeast(2.dp.toPx())
        val segmentCount = 6
        val segGap = 1.5.dp.toPx()
        val segHeight = ((contentHeight - segGap * (segmentCount - 1)) / segmentCount).coerceAtLeast(2.dp.toPx())

        for (i in 0 until barCount) {
            val bx = rfZoneLeft + i * (barWidth + barGap)
            // Progressive broadcast antenna staircase ceiling (taller toward right)
            val maxAllowedSegments = ((i * 0.45f) + 2.4f).roundToInt().coerceIn(2, segmentCount)
            val level = telemetry.rfSignalBars[i]
            val activeSegments = (level * maxAllowedSegments).roundToInt().coerceIn(0, maxAllowedSegments)
            val peakSegIndex = ((telemetry.rfPeakCaps[i] * maxAllowedSegments).roundToInt() - 1)
                .coerceIn(0, maxAllowedSegments - 1)

            for (s in 0 until maxAllowedSegments) {
                val segBottom = contentBottom - s * (segHeight + segGap)
                val segTop = segBottom - segHeight
                val isLit = s < activeSegments
                val isPeakCap = isLive && s == peakSegIndex && peakSegIndex >= activeSegments

                val segColor = when {
                    s >= segmentCount - 1 -> liveSignalCrimson
                    s >= segmentCount - 2 -> liveSignalAmber
                    i >= 6 -> liveSignalCyan
                    else -> liveSignalGreen
                }

                // Unlit recessed LED segment cavity
                drawRoundRect(
                    color = Color(0xFF1A2233).copy(alpha = 0.72f),
                    topLeft = Offset(bx, segTop),
                    size = Size(barWidth, segHeight),
                    cornerRadius = CornerRadius(1.2.dp.toPx(), 1.2.dp.toPx())
                )

                if (isLit) {
                    // Phosphor bloom halo
                    drawRoundRect(
                        color = segColor.copy(alpha = if (isLive) 0.30f else 0.14f),
                        topLeft = Offset(bx - 0.8.dp.toPx(), segTop - 0.6.dp.toPx()),
                        size = Size(barWidth + 1.6.dp.toPx(), segHeight + 1.2.dp.toPx()),
                        cornerRadius = CornerRadius(1.8.dp.toPx(), 1.8.dp.toPx())
                    )
                    // Core illuminated LED segment
                    drawRoundRect(
                        color = if (isLive) segColor else segColor.copy(alpha = 0.42f),
                        topLeft = Offset(bx, segTop),
                        size = Size(barWidth, segHeight),
                        cornerRadius = CornerRadius(1.2.dp.toPx(), 1.2.dp.toPx())
                    )
                    // Top specular micro-highlight
                    drawLine(
                        color = Color.White.copy(alpha = if (isLive) 0.45f else 0.15f),
                        start = Offset(bx + 0.6.dp.toPx(), segTop + 0.6.dp.toPx()),
                        end = Offset(bx + barWidth - 0.6.dp.toPx(), segTop + 0.6.dp.toPx()),
                        strokeWidth = 0.7.dp.toPx()
                    )
                } else if (isPeakCap) {
                    drawRoundRect(
                        color = segColor.copy(alpha = 0.85f),
                        topLeft = Offset(bx, segTop),
                        size = Size(barWidth, segHeight * 0.65f),
                        cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                    )
                }
            }
        }

        // 4. CENTER BAY: DUAL-TRACE BROADCAST MODULATION WAVEFORM OSCILLOSCOPE
        val scopeMidY = contentTop + contentHeight * 0.52f
        val maxAmp = contentHeight * 0.42f
        val samples = 56

        clipRect(
            left = scopeLeft,
            top = contentTop - 2.dp.toPx(),
            right = scopeRight,
            bottom = contentBottom + 2.dp.toPx()
        ) {
            primaryWavePath.reset()
            primaryFillPath.reset()
            secondaryWavePath.reset()

            for (idx in 0..samples) {
                val u = idx / samples.toFloat()
                val x = scopeLeft + u * scopeWidth
                // Taper envelope smoothly at left/right bezel edges
                val window = sin(u * PI).toFloat()

                val primaryY = if (isLive) {
                    val carrier = sin(u * 19.5f - phase * 6.4f) * 0.50f
                    val harmonic2 = sin(u * 37.0f + phase * 9.2f) * 0.28f
                    val harmonic3 = cos(u * 11.2f - phase * 3.8f) * 0.22f
                    val pulseMod = 0.65f + 0.35f * sin(phase * 3.1f + u * 4.5f)
                    scopeMidY - (carrier + harmonic2 + harmonic3) * window * pulseMod * maxAmp
                } else {
                    // Calm standby sync heartbeat blip near center
                    val syncDist = abs(u - 0.5f)
                    val syncBlip = if (syncDist < 0.06f) {
                        sin((u - 0.44f) / 0.12f * (2f * PI.toFloat())) * maxAmp * 0.26f
                    } else {
                        sin(u * 8f + phase * 1.4f) * 1.1.dp.toPx()
                    }
                    scopeMidY - syncBlip
                }

                val secondaryY = if (isLive) {
                    val chromaA = cos(u * 15.0f + phase * 4.8f) * 0.45f
                    val chromaB = sin(u * 29.0f - phase * 7.6f) * 0.30f
                    scopeMidY - (chromaA + chromaB) * window * maxAmp * 0.68f
                } else {
                    scopeMidY + sin(u * 6f - phase) * 0.7.dp.toPx()
                }

                if (idx == 0) {
                    primaryWavePath.moveTo(x, primaryY)
                    primaryFillPath.moveTo(x, scopeMidY)
                    primaryFillPath.lineTo(x, primaryY)
                    secondaryWavePath.moveTo(x, secondaryY)
                } else {
                    primaryWavePath.lineTo(x, primaryY)
                    primaryFillPath.lineTo(x, primaryY)
                    secondaryWavePath.lineTo(x, secondaryY)
                }
            }
            primaryFillPath.lineTo(scopeRight, scopeMidY)
            primaryFillPath.close()

            // Center zero-crossing reference line
            drawLine(
                color = Color(0xFF475B7D).copy(alpha = 0.40f),
                start = Offset(scopeLeft, scopeMidY),
                end = Offset(scopeRight, scopeMidY),
                strokeWidth = 0.8.dp.toPx()
            )

            // Translucent phosphor fill beneath primary wave
            drawPath(
                path = primaryFillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        luminousAccent.copy(alpha = if (isLive) 0.26f else 0.08f),
                        Color.Transparent
                    ),
                    startY = contentTop,
                    endY = contentBottom
                )
            )

            // Secondary quadrature chroma trace
            drawPath(
                path = secondaryWavePath,
                color = secondaryTraceColor.copy(alpha = if (isLive) 0.45f else 0.18f),
                style = Stroke(
                    width = 1.15.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            // Primary phosphor bloom outer stroke
            drawPath(
                path = primaryWavePath,
                color = luminousAccent.copy(alpha = if (isLive) 0.34f else 0.14f),
                style = Stroke(
                    width = 4.2.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            // Primary crisp luminous beam core
            drawPath(
                path = primaryWavePath,
                brush = Brush.horizontalGradient(
                    colors = if (isLive) {
                        listOf(
                            liveSignalCyan,
                            luminousAccent,
                            Color.White.copy(alpha = 0.92f),
                            luminousAccent
                        )
                    } else {
                        listOf(
                            Color(0xFF6B7D9B),
                            Color(0xFF93A5C4),
                            Color(0xFF6B7D9B)
                        )
                    },
                    startX = scopeLeft,
                    endX = scopeRight
                ),
                style = Stroke(
                    width = 1.8.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            // Moving vertical oscilloscope sweep cursor with persistence trail
            val sweepX = scopeLeft + telemetry.scanSweepNorm * scopeWidth
            val trailW = scopeWidth * 0.16f
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        luminousAccent.copy(alpha = if (isLive) 0.22f else 0.08f)
                    ),
                    startX = sweepX - trailW,
                    endX = sweepX
                ),
                topLeft = Offset(sweepX - trailW, contentTop),
                size = Size(trailW, contentHeight)
            )
            drawLine(
                color = if (isLive) Color.White.copy(alpha = 0.65f) else Color(0xFF7B8CA8).copy(alpha = 0.30f),
                start = Offset(sweepX, contentTop),
                end = Offset(sweepX, contentBottom),
                strokeWidth = 1.dp.toPx()
            )
        }

        // 5. RIGHT BAY: STEREO L/R BROADCAST AUDIO PEAK LADDER
        val ladderSegs = 8
        val ladderGap = 1.4.dp.toPx()
        val ladderSegH = ((contentHeight - ladderGap * (ladderSegs - 1)) / ladderSegs).coerceAtLeast(2.dp.toPx())
        val colGap = 2.5.dp.toPx()
        val colW = ((audioZoneWidth - colGap) / 2f).coerceAtLeast(3.dp.toPx())

        val channels = floatArrayOf(telemetry.leftAudioLevel, telemetry.rightAudioLevel)
        val peaks = floatArrayOf(telemetry.leftPeakHold, telemetry.rightPeakHold)

        for (ch in 0..1) {
            val colX = audioZoneLeft + ch * (colW + colGap)
            val litCount = (channels[ch] * ladderSegs).roundToInt().coerceIn(0, ladderSegs)
            val peakIdx = ((peaks[ch] * ladderSegs).roundToInt() - 1).coerceIn(0, ladderSegs - 1)

            for (s in 0 until ladderSegs) {
                val segBottom = contentBottom - s * (ladderSegH + ladderGap)
                val segTop = segBottom - ladderSegH
                val active = s < litCount
                val isPeak = isLive && s == peakIdx && peakIdx >= litCount
                val color = when {
                    s >= ladderSegs - 1 -> liveSignalCrimson
                    s >= ladderSegs - 3 -> liveSignalAmber
                    else -> liveSignalGreen
                }
                drawRoundRect(
                    color = when {
                        active -> if (isLive) color else color.copy(alpha = 0.35f)
                        isPeak -> color.copy(alpha = 0.85f)
                        else -> Color(0xFF1A2233).copy(alpha = 0.72f)
                    },
                    topLeft = Offset(colX, segTop),
                    size = Size(colW, ladderSegH),
                    cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                )
            }
        }

        // 6. TOP INSTRUMENT TELEMETRY HEADER OVERLAYS (nativeCanvas anti-aliased monospace)
        val fontSizePx = 8.6.sp.toPx().coerceAtMost(headerBandH * 0.78f)
        val textBaselineY = pad + headerBandH * 0.66f

        // Status indicator dot next to RF LOCK / STANDBY
        val statusDotColor = if (isLive) liveSignalGreen else Color(0xFFF5A623)
        drawCircle(
            color = statusDotColor.copy(alpha = 0.32f),
            radius = 4.6.dp.toPx(),
            center = Offset(rfZoneLeft + 3.dp.toPx(), textBaselineY - fontSizePx * 0.34f)
        )
        drawCircle(
            color = statusDotColor,
            radius = 2.2.dp.toPx(),
            center = Offset(rfZoneLeft + 3.dp.toPx(), textBaselineY - fontSizePx * 0.34f)
        )

        drawContext.canvas.nativeCanvas.apply {
            labelPaint.textSize = fontSizePx
            labelPaint.color = if (isLive) {
                Color(0xFFE7F0FF).toArgb()
            } else {
                Color(0xFFAAB6CC).toArgb()
            }
            val leftStatusText = if (isLive) {
                "RF LOCK  ${String.format(Locale.US, "%.1f", telemetry.currentSnrDb)} dB"
            } else {
                "RF STANDBY"
            }
            drawText(leftStatusText, rfZoneLeft + 9.dp.toPx(), textBaselineY, labelPaint)

            rightLabelPaint.textSize = fontSizePx
            rightLabelPaint.color = if (isLive) {
                luminousAccent.toArgb()
            } else {
                Color(0xFF8B99B4).toArgb()
            }
            val rightTelemetryText = if (isLive) {
                "${String.format(Locale.US, "%.1f", telemetry.currentBitrateMbps)} Mbps • ${qualityProfile.shortBadge}"
            } else {
                "READY • ${qualityProfile.shortBadge}"
            }
            drawText(rightTelemetryText, w - pad - 2.dp.toPx(), textBaselineY, rightLabelPaint)
        }

        // 7. Subtle Curved Broadcast Monitor Glass Specular Reflection & Outer Bezel Rim
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.08f),
                    Color.Transparent
                ),
                startY = 0f,
                endY = h * 0.36f
            ),
            topLeft = Offset.Zero,
            size = Size(w, h * 0.36f),
            cornerRadius = CornerRadius(cornerRad, cornerRad)
        )

        drawRoundRect(
            color = if (isLive) {
                luminousAccent.copy(alpha = 0.36f)
            } else {
                Color(0xFF33415C).copy(alpha = 0.65f)
            },
            topLeft = Offset(0.75.dp.toPx(), 0.75.dp.toPx()),
            size = Size(w - 1.5.dp.toPx(), h - 1.5.dp.toPx()),
            cornerRadius = CornerRadius(cornerRad, cornerRad),
            style = Stroke(width = 1.25.dp.toPx())
        )
    }
}

// -------------------------------------------------------------------------------------------------
// SECTION 5: BESPOKE BROADCAST VECTOR & CANVAS MICRO-INSTRUMENTS
// -------------------------------------------------------------------------------------------------

/**
 * Physical broadcast studio ON-AIR / LIVE tally light with machined aluminum bezel,
 * recessed dome lens, animated crimson filament bloom, and standby amber state.
 */
@Composable
private fun BroadcastTallyLampCanvas(
    isLive: Boolean,
    crimsonColor: Color,
    standbyAmber: Color,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "tvTallyBeacon")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.42f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 920, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tallyPulse"
    )

    Canvas(modifier = modifier.size(16.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val outerR = min(cx, cy)

        // Outer ambient broadcast halo
        if (isLive) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        crimsonColor.copy(alpha = 0.55f * pulse),
                        crimsonColor.copy(alpha = 0.16f * pulse),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = outerR * 1.45f
                ),
                radius = outerR * 1.45f,
                center = Offset(cx, cy)
            )
        }

        // Brushed dark gunmetal housing ring
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF47546E), Color(0xFF171D2A)),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            ),
            radius = outerR * 0.88f,
            center = Offset(cx, cy)
        )

        // Inner polycarbonate LED dome
        val coreColor = if (isLive) crimsonColor else standbyAmber
        val coreAlpha = if (isLive) (0.78f + 0.22f * pulse) else 0.72f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (isLive) 0.88f * pulse else 0.45f),
                    coreColor.copy(alpha = coreAlpha),
                    blendTvCinemaColor(coreColor, Color.Black, 0.52f)
                ),
                center = Offset(cx - outerR * 0.16f, cy - outerR * 0.16f),
                radius = outerR * 0.70f
            ),
            radius = outerR * 0.62f,
            center = Offset(cx, cy)
        )

        // Specular lens glint
        drawCircle(
            color = Color.White.copy(alpha = 0.75f),
            radius = outerR * 0.17f,
            center = Offset(cx - outerR * 0.22f, cy - outerR * 0.22f)
        )
    }
}

/**
 * Museum-grade geometric broadcast transmission tower artwork rendered as a premium
 * network emblem fallback when a TV channel has no logo URL or image loading fails.
 */
@Composable
private fun BroadcastTowerFallbackCanvas(
    monogram: String,
    primaryColor: Color,
    secondaryColor: Color,
    accentGlow: Color,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "towerSignalWaves")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "towerWavePhase"
    )

    val monogramPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f

        // 1. Rich angled network gradient backdrop
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(primaryColor, secondaryColor),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        )

        // Subtle radar concentric rings in backdrop
        drawCircle(
            color = Color.White.copy(alpha = 0.06f),
            radius = w * 0.44f,
            center = Offset(cx, h * 0.34f),
            style = Stroke(width = 0.9.dp.toPx())
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.045f),
            radius = w * 0.64f,
            center = Offset(cx, h * 0.34f),
            style = Stroke(width = 0.8.dp.toPx())
        )

        // 2. Propagating RF broadcast arcs from tower beacon tip
        val beaconCenter = Offset(cx, h * 0.25f)
        val arcRadii = floatArrayOf(w * 0.16f, w * 0.26f, w * 0.36f)
        for (idx in arcRadii.indices) {
            val animShift = if (isActive) ((wavePhase + idx * 0.33f) % 1f) else (0.35f + idx * 0.22f)
            val r = arcRadii[idx] + if (isActive) (animShift * w * 0.06f) else 0f
            val alpha = if (isActive) {
                (1f - animShift * 0.72f).coerceIn(0.14f, 0.85f)
            } else {
                (0.48f - idx * 0.12f).coerceAtLeast(0.14f)
            }
            val arcColor = if (isActive) accentGlow.copy(alpha = alpha) else Color.White.copy(alpha = alpha)
            val arcRectTopLeft = Offset(beaconCenter.x - r, beaconCenter.y - r)
            val arcSize = Size(r * 2f, r * 2f)

            // Left transmission wave arc
            drawArc(
                color = arcColor,
                startAngle = 148f,
                sweepAngle = 64f,
                useCenter = false,
                topLeft = arcRectTopLeft,
                size = arcSize,
                style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
            )
            // Right transmission wave arc
            drawArc(
                color = arcColor,
                startAngle = -32f,
                sweepAngle = 64f,
                useCenter = false,
                topLeft = arcRectTopLeft,
                size = arcSize,
                style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // 3. Geometric Steel Lattice Broadcast Transmission Tower
        val mastTopY = h * 0.26f
        val mastBaseY = h * 0.74f
        val baseHalfW = w * 0.19f
        val midY1 = mastTopY + (mastBaseY - mastTopY) * 0.36f
        val midY2 = mastTopY + (mastBaseY - mastTopY) * 0.68f
        val midHalfW1 = baseHalfW * 0.42f
        val midHalfW2 = baseHalfW * 0.72f

        val towerStroke = Color.White.copy(alpha = 0.86f)
        val trussStroke = Color.White.copy(alpha = 0.56f)

        // Left & right structural legs
        drawLine(
            color = towerStroke,
            start = Offset(cx, mastTopY),
            end = Offset(cx - baseHalfW, mastBaseY),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = towerStroke,
            start = Offset(cx, mastTopY),
            end = Offset(cx + baseHalfW, mastBaseY),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Horizontal crossbars
        drawLine(
            color = trussStroke,
            start = Offset(cx - midHalfW1, midY1),
            end = Offset(cx + midHalfW1, midY1),
            strokeWidth = 1.1.dp.toPx()
        )
        drawLine(
            color = trussStroke,
            start = Offset(cx - midHalfW2, midY2),
            end = Offset(cx + midHalfW2, midY2),
            strokeWidth = 1.1.dp.toPx()
        )

        // Diagonal lattice X-bracing
        drawLine(
            color = trussStroke,
            start = Offset(cx - midHalfW1, midY1),
            end = Offset(cx + midHalfW2, midY2),
            strokeWidth = 0.95.dp.toPx()
        )
        drawLine(
            color = trussStroke,
            start = Offset(cx + midHalfW1, midY1),
            end = Offset(cx - midHalfW2, midY2),
            strokeWidth = 0.95.dp.toPx()
        )
        drawLine(
            color = trussStroke,
            start = Offset(cx - midHalfW2, midY2),
            end = Offset(cx + baseHalfW, mastBaseY),
            strokeWidth = 0.95.dp.toPx()
        )
        drawLine(
            color = trussStroke,
            start = Offset(cx + midHalfW2, midY2),
            end = Offset(cx - baseHalfW, mastBaseY),
            strokeWidth = 0.95.dp.toPx()
        )

        // Beacon emitter orb at top of tower
        drawCircle(
            color = (if (isActive) accentGlow else Color(0xFFFF526B)).copy(alpha = 0.42f),
            radius = 5.5.dp.toPx(),
            center = beaconCenter
        )
        drawCircle(
            color = Color.White,
            radius = 2.4.dp.toPx(),
            center = beaconCenter
        )

        // 4. Crisp bottom dark gradient + network monogram stamp
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f)),
                startY = h * 0.58f,
                endY = h
            )
        )

        drawContext.canvas.nativeCanvas.apply {
            monogramPaint.textSize = (w * 0.21f).coerceIn(9.sp.toPx(), 14.sp.toPx())
            monogramPaint.color = Color(0xFFF7F9FF).toArgb()
            monogramPaint.letterSpacing = 0.08f
            drawText(monogram, cx, h * 0.91f, monogramPaint)
        }
    }
}

/**
 * Animated 4-bar live broadcast audio equalizer dot cluster shown on active tuned TV channels.
 */
@Composable
private fun LiveChannelEqualizerBadgeCanvas(
    barColor: Color,
    isLive: Boolean = true,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "tvChannelEq")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "eqPhase"
    )

    Canvas(modifier = modifier.size(width = 16.dp, height = 12.dp)) {
        val bars = 4
        val gap = 1.6.dp.toPx()
        val barW = ((size.width - gap * (bars - 1)) / bars).coerceAtLeast(1.8.dp.toPx())
        val offsets = floatArrayOf(0f, 1.35f, 2.75f, 4.10f)
        val freqs = floatArrayOf(1.0f, 1.6f, 1.25f, 1.85f)

        for (i in 0 until bars) {
            val normH = if (isLive) {
                (0.28f + 0.72f * abs(sin(phase * freqs[i] + offsets[i]))).coerceIn(0.22f, 1f)
            } else {
                0.28f
            }
            val barH = size.height * normH
            val x = i * (barW + gap)
            val y = size.height - barH
            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, y),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW * 0.5f, barW * 0.5f)
            )
        }
    }
}

/**
 * Authentic miniature SMPTE HD broadcast color calibration stripe (7 reference bars)
 * used as an iconic 3dp broadcast engineering signature along the Master Control bezel.
 */
@Composable
private fun SmpteColorBarsStripCanvas(
    isLive: Boolean,
    modifier: Modifier = Modifier
) {
    val smpteColors = remember {
        listOf(
            Color(0xFFE6E9F0), // Reference White
            Color(0xFFF5D547), // SMPTE Yellow
            Color(0xFF39D9EB), // SMPTE Cyan
            Color(0xFF35DC7A), // SMPTE Green
            Color(0xFFDF52E8), // SMPTE Magenta
            Color(0xFFFF3A52), // SMPTE Red
            Color(0xFF376BFF)  // SMPTE Blue
        )
    }
    Canvas(modifier = modifier.fillMaxWidth().height(3.dp)) {
        val barW = size.width / smpteColors.size.toFloat()
        val alpha = if (isLive) 0.92f else 0.42f
        smpteColors.forEachIndexed { idx, color ->
            drawRect(
                color = color.copy(alpha = alpha),
                topLeft = Offset(idx * barW, 0f),
                size = Size(barW + 0.5f, size.height)
            )
        }
    }
}

/**
 * Concentric sonar pulse canvas rendered inside the 1-Tap Acoustic Song ID hardware button.
 */
@Composable
private fun AcousticSonarRingCanvas(
    ringColor: Color,
    isPulsingBoost: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "acousticSonar")
    val wave by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isPulsingBoost) 750 else 1650,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "sonarWave"
    )

    Canvas(modifier = modifier.size(26.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = min(cx, cy)

        for (i in 0..1) {
            val p = (wave + i * 0.5f) % 1f
            val r = maxR * (0.36f + 0.64f * p)
            val a = ((1f - p) * (if (isPulsingBoost) 0.85f else 0.48f)).coerceIn(0f, 1f)
            drawCircle(
                color = ringColor.copy(alpha = a),
                radius = r,
                center = Offset(cx, cy),
                style = Stroke(width = if (isPulsingBoost) 1.6.dp.toPx() else 1.15.dp.toPx())
            )
        }
    }
}

/**
 * Precision EPG broadcast timeline track with glowing playhead dot.
 */
@Composable
private fun TvCinemaEpgProgressTrack(
    progress: Float,
    trackColor: Color,
    fillColor: Color,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0.04f, 0.98f),
        animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
        label = "epgProgress"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(5.dp)
    ) {
        val h = size.height
        val barH = 2.6.dp.toPx()
        val barTop = (h - barH) / 2f
        val radius = CornerRadius(barH / 2f, barH / 2f)

        // Recessed guide track
        drawRoundRect(
            color = trackColor,
            topLeft = Offset(0f, barTop),
            size = Size(size.width, barH),
            cornerRadius = radius
        )

        // Active elapsed broadcast fill
        val fillW = (size.width * animatedProgress).coerceAtLeast(barH * 1.4f)
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    fillColor.copy(alpha = if (isActive) 0.72f else 0.55f),
                    fillColor
                ),
                startX = 0f,
                endX = fillW
            ),
            topLeft = Offset(0f, barTop),
            size = Size(fillW, barH),
            cornerRadius = radius
        )

        // Glowing broadcast playhead bead when tuned
        if (isActive) {
            val headX = fillW.coerceIn(3.dp.toPx(), size.width - 3.dp.toPx())
            drawCircle(
                color = fillColor.copy(alpha = 0.36f),
                radius = 4.2.dp.toPx(),
                center = Offset(headX, h / 2f)
            )
            drawCircle(
                color = Color.White,
                radius = 1.9.dp.toPx(),
                center = Offset(headX, h / 2f)
            )
        }
    }
}

/**
 * Brushed dark anodized broadcast rack backdrop drawn behind the Master Control Header,
 * complete with diagonal metallic grain sheen, corner machined hex screws, and subtle
 * channel-zap lock-in flash.
 */
private fun DrawScope.drawAnodizedBroadcastChassis(
    outerBg: Color,
    innerBg: Color,
    bezelBorder: Color,
    bezelHighlight: Color,
    accentGlow: Color,
    zapFlashAlpha: Float,
    isLive: Boolean,
    cornerRadiusPx: Float
) {
    val w = size.width
    val h = size.height

    // Outer deep anodized base gradient
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                blendTvCinemaColor(innerBg, Color.White, 0.04f),
                outerBg,
                Color(0xFF07090F)
            ),
            start = Offset(0f, 0f),
            end = Offset(w, h)
        ),
        topLeft = Offset.Zero,
        size = size,
        cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx)
    )

    // Diagonal metallic brushed-aluminum specular sheen
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.055f),
                Color.Transparent,
                accentGlow.copy(alpha = if (isLive) 0.075f else 0.025f),
                Color.Transparent
            ),
            start = Offset(0f, 0f),
            end = Offset(w * 0.9f, h * 0.85f)
        ),
        topLeft = Offset.Zero,
        size = size,
        cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx)
    )

    // Transient tuner digital-lock shimmer when channel zaps
    if (zapFlashAlpha > 0.01f) {
        drawRoundRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentGlow.copy(alpha = 0.24f * zapFlashAlpha),
                    Color.Transparent
                ),
                center = Offset(w * 0.5f, h * 0.35f),
                radius = max(w, h) * 0.72f
            ),
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx)
        )
    }

    // Subtle machined rack-mount screw rivets in 4 corners
    val screwInset = 11.dp.toPx()
    val screwR = 2.4.dp.toPx()
    val screwOffsets = listOf(
        Offset(screwInset, screwInset + 4.dp.toPx()),
        Offset(w - screwInset, screwInset + 4.dp.toPx()),
        Offset(screwInset, h - screwInset),
        Offset(w - screwInset, h - screwInset)
    )
    for (pt in screwOffsets) {
        drawCircle(
            color = Color(0xFF05070B),
            radius = screwR + 0.8.dp.toPx(),
            center = pt
        )
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF566580), Color(0xFF1F2736)),
                start = Offset(pt.x - screwR, pt.y - screwR),
                end = Offset(pt.x + screwR, pt.y + screwR)
            ),
            radius = screwR,
            center = pt
        )
        drawLine(
            color = Color(0xFF0E131D),
            start = Offset(pt.x - screwR * 0.55f, pt.y),
            end = Offset(pt.x + screwR * 0.55f, pt.y),
            strokeWidth = 0.8.dp.toPx()
        )
    }

    // Inner chamfered top rim highlight
    drawLine(
        color = bezelHighlight,
        start = Offset(cornerRadiusPx, 1.2.dp.toPx()),
        end = Offset(w - cornerRadiusPx, 1.2.dp.toPx()),
        strokeWidth = 1.dp.toPx()
    )

    // Precision outer frame stroke
    drawRoundRect(
        color = if (isLive) {
            blendTvCinemaColor(bezelBorder, accentGlow, 0.25f)
        } else {
            bezelBorder
        },
        topLeft = Offset(0.75.dp.toPx(), 0.75.dp.toPx()),
        size = Size(w - 1.5.dp.toPx(), h - 1.5.dp.toPx()),
        cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
        style = Stroke(width = 1.5.dp.toPx())
    )
}


// -------------------------------------------------------------------------------------------------
// SECTION 6: REUSABLE BROADCAST METADATA PILLS & QUALITY BADGES
// -------------------------------------------------------------------------------------------------

@Composable
private fun TvCinemaQualityPill(
    profile: TvVideoQualityProfile,
    palette: TvCinemaStudioPalette,
    onDarkSurface: Boolean,
    monoFont: FontFamily,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val style = remember(profile.tier, palette, onDarkSurface) {
        resolveTvQualityBadgeStyle(profile.tier, palette, onDarkSurface)
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(7.dp),
        color = style.containerColor,
        border = BorderStroke(1.dp, style.borderColor)
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 6.dp else 8.dp,
                vertical = if (compact) 2.5.dp else 3.5.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 4.5.dp else 5.dp)
                    .clip(CircleShape)
                    .background(style.contentColor)
            )
            Text(
                text = profile.shortBadge,
                color = style.contentColor,
                fontFamily = monoFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (compact) 9.sp else 10.sp,
                letterSpacing = 0.6.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TvCinemaMetadataTag(
    label: String,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    monoFont: FontFamily,
    leadingDotColor: Color? = null,
    leadingIcon: ImageVector? = null,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(7.dp),
        color = containerColor,
        border = BorderStroke(0.9.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 6.dp else 8.dp,
                vertical = if (compact) 2.5.dp else 3.5.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(if (compact) 11.dp else 12.dp)
                )
            } else if (leadingDotColor != null) {
                Box(
                    modifier = Modifier
                        .size(if (compact) 5.dp else 5.5.dp)
                        .clip(CircleShape)
                        .background(leadingDotColor)
                )
            }
            Text(
                text = label,
                color = contentColor,
                fontFamily = monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = if (compact) 9.sp else 10.sp,
                letterSpacing = 0.45.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
        }
    }
}

// -------------------------------------------------------------------------------------------------
// SECTION 7: PUBLIC MASTER CONTROL LIVE TV CINEMA HEADER CONSOLE
// -------------------------------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BounzeRedesignedLiveTvCinemaHeader(
    channelName: String,
    channelGroup: String,
    channelCountry: String,
    channelQuality: String,
    channelCount: Int,
    isLivePlaying: Boolean,
    isMuted: Boolean,
    onPrevChannel: () -> Unit,
    onNextChannel: () -> Unit,
    onToggleMute: () -> Unit,
    onOpenFullscreen: () -> Unit,
    onDetectAudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val palette = rememberTvCinemaStudioPalette(tokens)
    val haptics = LocalHapticFeedback.current

    val effectiveChannelName = channelName.trim().ifBlank { "SELECT A LIVE CHANNEL" }
    val effectiveGroup = formatTvCategoryDisplayLabel(channelGroup.ifBlank { "BROADCAST" })
    val qualityProfile = remember(channelQuality) { parseTvVideoQualityProfile(channelQuality) }
    val identity = remember(effectiveChannelName, channelGroup, channelCountry) {
        synthesizeTvChannelIdentity(
            channelName = effectiveChannelName,
            category = channelGroup,
            country = channelCountry
        )
    }
    val telemetry = rememberTvCinemaTelemetryState(
        channelKey = "$effectiveChannelName|$channelGroup|$channelCountry",
        isLive = isLivePlaying,
        qualityProfile = qualityProfile
    )
    val epgSlot = remember(effectiveChannelName, identity.categoryKind, telemetry.minuteTick / 15) {
        synthesizeTvEpgProgramSlot(
            channelName = effectiveChannelName,
            categoryKind = identity.categoryKind,
            clockMinuteTick = telemetry.minuteTick
        )
    }

    var isEngineeringDrawerOpen by remember { mutableStateOf(false) }
    var isSongIdListeningFlash by remember { mutableStateOf(false) }
    var songIdPulseNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(songIdPulseNonce) {
        if (songIdPulseNonce > 0) {
            isSongIdListeningFlash = true
            delay(2200L)
            isSongIdListeningFlash = false
        }
    }

    val scopeAccent = remember(palette.accentOnDark, identity.categoryKind) {
        blendTvCinemaColor(
            palette.accentOnDark,
            resolveTvCategoryAccentColor(identity.categoryKind, palette.accentOnDark),
            0.35f
        )
    }

    val chassisShape = RoundedCornerShape(22.dp)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (palette.isDark) 14.dp else 10.dp,
                shape = chassisShape,
                ambientColor = palette.consoleShadow,
                spotColor = palette.consoleShadow
            )
            .clip(chassisShape)
            .drawBehind {
                drawAnodizedBroadcastChassis(
                    outerBg = palette.consoleOuterBg,
                    innerBg = palette.consoleInnerBg,
                    bezelBorder = palette.consoleBezelBorder,
                    bezelHighlight = palette.consoleBezelHighlight,
                    accentGlow = scopeAccent,
                    zapFlashAlpha = telemetry.zapFlashAlpha,
                    isLive = isLivePlaying,
                    cornerRadiusPx = 22.dp.toPx()
                )
            }
    ) {
        val isWideTablet = maxWidth >= 620.dp
        val isCompactPhone = maxWidth < 370.dp

        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            // 1. Iconic 3dp SMPTE HD Broadcast Calibration Stripe along top edge
            SmpteColorBarsStripCanvas(
                isLive = isLivePlaying,
                modifier = Modifier.fillMaxWidth()
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (isCompactPhone) 12.dp else 16.dp,
                        vertical = 13.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 2. Top Master Control Telemetry & Tally Status Rail
                TvCinemaMasterStatusRail(
                    isLivePlaying = isLivePlaying,
                    smpteTimecode = formatLiveSmpteTimecode(telemetry.smpteFrame),
                    channelCount = channelCount,
                    qualityProfile = qualityProfile,
                    isDrawerOpen = isEngineeringDrawerOpen,
                    isCompactPhone = isCompactPhone,
                    palette = palette,
                    monoFont = tokens.monoFont,
                    onToggleDrawer = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        isEngineeringDrawerOpen = !isEngineeringDrawerOpen
                    }
                )

                // 3. Responsive Center Console Bay: Channel Marquee + Live Signal Scope
                if (isWideTablet) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TvCinemaChannelTickerBay(
                            channelName = effectiveChannelName,
                            groupLabel = effectiveGroup,
                            identity = identity,
                            qualityProfile = qualityProfile,
                            epgSlot = epgSlot,
                            isLivePlaying = isLivePlaying,
                            isMuted = isMuted,
                            palette = palette,
                            displayFont = tokens.displayFont,
                            bodyFont = tokens.bodyFont,
                            monoFont = tokens.monoFont,
                            accentColor = scopeAccent,
                            modifier = Modifier.weight(1.18f)
                        )
                        BounzeBroadcastSignalMeterCanvas(
                            isLive = isLivePlaying,
                            qualityLabel = qualityProfile.shortBadge,
                            accentColor = scopeAccent,
                            modifier = Modifier
                                .weight(1.0f)
                                .height(104.dp)
                        )
                    }
                } else {
                    TvCinemaChannelTickerBay(
                        channelName = effectiveChannelName,
                        groupLabel = effectiveGroup,
                        identity = identity,
                        qualityProfile = qualityProfile,
                        epgSlot = epgSlot,
                        isLivePlaying = isLivePlaying,
                        isMuted = isMuted,
                        palette = palette,
                        displayFont = tokens.displayFont,
                        bodyFont = tokens.bodyFont,
                        monoFont = tokens.monoFont,
                        accentColor = scopeAccent,
                        modifier = Modifier.fillMaxWidth()
                    )

                    BounzeBroadcastSignalMeterCanvas(
                        isLive = isLivePlaying,
                        qualityLabel = qualityProfile.shortBadge,
                        accentColor = scopeAccent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isCompactPhone) 78.dp else 86.dp)
                    )
                }

                // 4. Tactile Hardware Broadcast Control Deck
                TvCinemaBroadcastControlDeck(
                    isMuted = isMuted,
                    isLivePlaying = isLivePlaying,
                    isSongIdListening = isSongIdListeningFlash,
                    isCompactPhone = isCompactPhone,
                    isWideTablet = isWideTablet,
                    palette = palette,
                    accentColor = scopeAccent,
                    displayFont = tokens.displayFont,
                    monoFont = tokens.monoFont,
                    onPrevChannel = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onPrevChannel()
                    },
                    onNextChannel = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNextChannel()
                    },
                    onToggleMute = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleMute()
                    },
                    onOpenFullscreen = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onOpenFullscreen()
                    },
                    onDetectAudio = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        songIdPulseNonce += 1
                        onDetectAudio()
                    }
                )

                // 5. Expandable Broadcast Engineering & EPG Diagnostics Bay
                AnimatedVisibility(
                    visible = isEngineeringDrawerOpen,
                    enter = expandVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                    exit = shrinkVertically(animationSpec = spring(stiffness = Spring.StiffnessMedium)) + fadeOut()
                ) {
                    TvCinemaEngineeringTelemetryDrawer(
                        identity = identity,
                        qualityProfile = qualityProfile,
                        telemetry = telemetry,
                        epgSlot = epgSlot,
                        isLivePlaying = isLivePlaying,
                        isMuted = isMuted,
                        palette = palette,
                        accentColor = scopeAccent,
                        bodyFont = tokens.bodyFont,
                        monoFont = tokens.monoFont
                    )
                }
            }
        }
    }
}

@Composable
private fun TvCinemaMasterStatusRail(
    isLivePlaying: Boolean,
    smpteTimecode: String,
    channelCount: Int,
    qualityProfile: TvVideoQualityProfile,
    isDrawerOpen: Boolean,
    isCompactPhone: Boolean,
    palette: TvCinemaStudioPalette,
    monoFont: FontFamily,
    onToggleDrawer: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left: Pulsing Crimson LIVE Broadcast Tally Capsule + SMPTE Timecode
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (isLivePlaying) {
                    palette.tallyCrimson.copy(alpha = 0.18f)
                } else {
                    palette.tallyStandbyAmber.copy(alpha = 0.14f)
                },
                border = BorderStroke(
                    1.dp,
                    if (isLivePlaying) {
                        palette.tallyCrimson.copy(alpha = 0.62f)
                    } else {
                        palette.tallyStandbyAmber.copy(alpha = 0.45f)
                    }
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BroadcastTallyLampCanvas(
                        isLive = isLivePlaying,
                        crimsonColor = palette.tallyCrimson,
                        standbyAmber = palette.tallyStandbyAmber,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (isLivePlaying) "LIVE • ON AIR" else "STANDBY",
                        color = if (isLivePlaying) Color(0xFFFFD8DF) else Color(0xFFFFE4B5),
                        fontFamily = monoFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (!isCompactPhone) {
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = palette.consoleBayBg,
                    border = BorderStroke(0.9.dp, Color(0xFF28334A))
                ) {
                    Text(
                        text = smpteTimecode,
                        color = palette.consoleInkSecondary,
                        fontFamily = monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.7.sp,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.5.dp),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Right: Channel Count Pill + Quality Badge + Diagnostics Drawer Button
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (channelCount > 0) {
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = Color(0xFF171E2C),
                    border = BorderStroke(0.9.dp, Color(0xFF2E3B54))
                ) {
                    Text(
                        text = "$channelCount CH",
                        color = palette.consoleInkSecondary,
                        fontFamily = monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.5.sp,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.5.dp),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            TvCinemaQualityPill(
                profile = qualityProfile,
                palette = palette,
                onDarkSurface = true,
                monoFont = monoFont,
                compact = true
            )

            // Expand/Collapse Broadcast Engineering Specs toggle
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onToggleDrawer),
                shape = RoundedCornerShape(8.dp),
                color = if (isDrawerOpen) {
                    palette.accentOnDark.copy(alpha = 0.22f)
                } else {
                    Color(0xFF1A2233)
                },
                border = BorderStroke(
                    1.dp,
                    if (isDrawerOpen) palette.accentOnDark.copy(alpha = 0.65f) else Color(0xFF313F59)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Broadcast telemetry",
                        tint = if (isDrawerOpen) palette.accentOnDark else palette.consoleInkSecondary,
                        modifier = Modifier.size(12.dp)
                    )
                    Icon(
                        imageVector = if (isDrawerOpen) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = if (isDrawerOpen) palette.accentOnDark else palette.consoleInkMuted,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TvCinemaChannelTickerBay(
    channelName: String,
    groupLabel: String,
    identity: TvChannelIdentitySpec,
    qualityProfile: TvVideoQualityProfile,
    epgSlot: TvEpgProgramSlot,
    isLivePlaying: Boolean,
    isMuted: Boolean,
    palette: TvCinemaStudioPalette,
    displayFont: FontFamily,
    bodyFont: FontFamily,
    monoFont: FontFamily,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(15.dp),
        color = palette.consoleBayBg,
        border = BorderStroke(1.dp, Color(0xFF232D42))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Channel Virtual Number Plate + Animated Channel Name Ticker
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Machined glowing virtual channel number badge
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = accentColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.52f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "CH",
                            color = accentColor.copy(alpha = 0.85f),
                            fontFamily = monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 7.5.sp,
                            letterSpacing = 1.sp,
                            lineHeight = 8.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = identity.virtualNumber,
                            color = Color(0xFFF6F9FF),
                            fontFamily = monoFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            letterSpacing = 0.6.sp,
                            lineHeight = 15.sp
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    AnimatedContent(
                        targetState = channelName,
                        transitionSpec = {
                            (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 3 }) togetherWith
                                (fadeOut(tween(150)) + slideOutVertically(tween(150)) { -it / 3 })
                        },
                        label = "cinemaChannelTitleZap"
                    ) { animatedTitle ->
                        Text(
                            text = animatedTitle,
                            color = palette.consoleInkPrimary,
                            fontFamily = displayFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 18.sp,
                            lineHeight = 21.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isLivePlaying) {
                            LiveChannelEqualizerBadgeCanvas(
                                barColor = accentColor,
                                isLive = !isMuted,
                                modifier = Modifier.size(width = 14.dp, height = 10.dp)
                            )
                        }
                        Text(
                            text = if (isLivePlaying) {
                                "NOW: ${epgSlot.nowTitle}"
                            } else {
                                "TUNER READY • TAP CHANNEL TO STREAM"
                            },
                            color = palette.consoleInkSecondary,
                            fontFamily = bodyFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                    }
                }
            }

            // Metadata Pill Cluster: Country, Group, Audio / Mute State
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                TvCinemaMetadataTag(
                    label = identity.countryFull,
                    containerColor = Color(0xFF161D2B),
                    contentColor = Color(0xFFD6E2F7),
                    borderColor = Color(0xFF2D3A54),
                    monoFont = monoFont,
                    leadingIcon = Icons.Rounded.Public,
                    compact = true
                )
                TvCinemaMetadataTag(
                    label = groupLabel,
                    containerColor = Color(0xFF161D2B),
                    contentColor = Color(0xFFE7EEFC),
                    borderColor = Color(0xFF2D3A54),
                    monoFont = monoFont,
                    leadingDotColor = resolveTvCategoryAccentColor(identity.categoryKind, accentColor),
                    compact = true
                )
                if (isMuted) {
                    TvCinemaMetadataTag(
                        label = "AUDIO MUTED",
                        containerColor = palette.signalAmber.copy(alpha = 0.16f),
                        contentColor = Color(0xFFFFDE96),
                        borderColor = palette.signalAmber.copy(alpha = 0.56f),
                        monoFont = monoFont,
                        leadingIcon = Icons.Rounded.VolumeOff,
                        compact = true
                    )
                } else {
                    TvCinemaMetadataTag(
                        label = qualityProfile.audioLayoutLabel,
                        containerColor = Color(0xFF142129),
                        contentColor = Color(0xFF9DEFFF),
                        borderColor = Color(0xFF26495C),
                        monoFont = monoFont,
                        leadingIcon = Icons.Rounded.VolumeUp,
                        compact = true
                    )
                }
            }

            // Micro Live EPG Schedule Progress Rail
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = epgSlot.timeWindowLabel,
                    color = palette.consoleInkMuted,
                    fontFamily = monoFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 9.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                TvCinemaEpgProgressTrack(
                    progress = epgSlot.progressFraction,
                    trackColor = Color(0xFF1F293D),
                    fillColor = accentColor,
                    isActive = isLivePlaying,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = epgSlot.remainingLabel,
                    color = palette.consoleInkSecondary,
                    fontFamily = monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun TvCinemaBroadcastControlDeck(
    isMuted: Boolean,
    isLivePlaying: Boolean,
    isSongIdListening: Boolean,
    isCompactPhone: Boolean,
    isWideTablet: Boolean,
    palette: TvCinemaStudioPalette,
    accentColor: Color,
    displayFont: FontFamily,
    monoFont: FontFamily,
    onPrevChannel: () -> Unit,
    onNextChannel: () -> Unit,
    onToggleMute: () -> Unit,
    onOpenFullscreen: () -> Unit,
    onDetectAudio: () -> Unit
) {
    if (isCompactPhone) {
        // Ultra-ergonomic 2-row tactile hardware layout for narrow phones (< 370dp)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TvCinemaZapperRocker(
                    palette = palette,
                    accentColor = accentColor,
                    monoFont = monoFont,
                    onPrevChannel = onPrevChannel,
                    onNextChannel = onNextChannel,
                    modifier = Modifier.weight(1.35f)
                )
                TvCinemaHardwareActionButton(
                    icon = if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                    label = if (isMuted) "MUTED" else "AUDIO",
                    isHighlighted = isMuted,
                    highlightColor = palette.signalAmber,
                    palette = palette,
                    monoFont = monoFont,
                    onClick = onToggleMute,
                    modifier = Modifier.weight(0.65f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TvCinemaHardwareActionButton(
                    icon = Icons.Rounded.Fullscreen,
                    label = "CINEMA",
                    isHighlighted = isLivePlaying,
                    highlightColor = palette.signalCyan,
                    palette = palette,
                    monoFont = monoFont,
                    onClick = onOpenFullscreen,
                    modifier = Modifier.weight(0.85f)
                )
                TvCinemaSongIdActionButton(
                    isListening = isSongIdListening,
                    accentColor = accentColor,
                    secondaryColor = palette.accentSecondary,
                    displayFont = displayFont,
                    monoFont = monoFont,
                    onClick = onDetectAudio,
                    modifier = Modifier.weight(1.15f)
                )
            }
        }
    } else {
        // Single-row studio broadcast console deck for standard phones & tablets
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (isWideTablet) 10.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TvCinemaZapperRocker(
                palette = palette,
                accentColor = accentColor,
                monoFont = monoFont,
                onPrevChannel = onPrevChannel,
                onNextChannel = onNextChannel,
                modifier = Modifier.weight(if (isWideTablet) 1.15f else 1.25f)
            )

            TvCinemaHardwareActionButton(
                icon = if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                label = if (isMuted) "MUTED" else "MUTE",
                isHighlighted = isMuted,
                highlightColor = palette.signalAmber,
                palette = palette,
                monoFont = monoFont,
                onClick = onToggleMute,
                modifier = Modifier.weight(0.62f)
            )

            TvCinemaHardwareActionButton(
                icon = Icons.Rounded.Fullscreen,
                label = "CINEMA",
                isHighlighted = isLivePlaying,
                highlightColor = palette.signalCyan,
                palette = palette,
                monoFont = monoFont,
                onClick = onOpenFullscreen,
                modifier = Modifier.weight(0.68f)
            )

            TvCinemaSongIdActionButton(
                isListening = isSongIdListening,
                accentColor = accentColor,
                secondaryColor = palette.accentSecondary,
                displayFont = displayFont,
                monoFont = monoFont,
                onClick = onDetectAudio,
                modifier = Modifier.weight(if (isWideTablet) 1.05f else 1.08f)
            )
        }
    }
}

/**
 * Ergonomic brushed-metal CH − / CH + channel zapper rocker switch with tactile
 * press scale, central machined grip ribs, and active side edge flash.
 */
@Composable
private fun TvCinemaZapperRocker(
    palette: TvCinemaStudioPalette,
    accentColor: Color,
    monoFont: FontFamily,
    onPrevChannel: () -> Unit,
    onNextChannel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prevInteraction = remember { MutableInteractionSource() }
    val nextInteraction = remember { MutableInteractionSource() }
    val prevPressed by prevInteraction.collectIsPressedAsState()
    val nextPressed by nextInteraction.collectIsPressedAsState()

    val prevScale by animateFloatAsState(
        targetValue = if (prevPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessHigh),
        label = "zapperPrevScale"
    )
    val nextScale by animateFloatAsState(
        targetValue = if (nextPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessHigh),
        label = "zapperNextScale"
    )

    Surface(
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF141B29),
        border = BorderStroke(1.2.dp, palette.consoleHardwareKeyBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF232D42),
                            Color(0xFF141A27),
                            Color(0xFF0E131E)
                        )
                    )
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Half: CH −
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .scale(prevScale)
                    .clip(RoundedCornerShape(topStart = 13.dp, bottomStart = 13.dp))
                    .background(
                        if (prevPressed) accentColor.copy(alpha = 0.24f) else Color.Transparent
                    )
                    .clickable(
                        interactionSource = prevInteraction,
                        indication = null,
                        onClick = onPrevChannel
                    ),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous channel",
                        tint = if (prevPressed) accentColor else Color(0xFFEAF1FF),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "CH −",
                        color = if (prevPressed) accentColor else Color(0xFFF3F7FF),
                        fontFamily = monoFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.5.sp,
                        letterSpacing = 0.4.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Center Tactile Machined Knurl Divider
            Canvas(
                modifier = Modifier
                    .width(8.dp)
                    .fillMaxHeight()
                    .padding(vertical = 8.dp)
            ) {
                val cx = size.width / 2f
                drawLine(
                    color = Color(0xFF090C12),
                    start = Offset(cx, 0f),
                    end = Offset(cx, size.height),
                    strokeWidth = 1.4.dp.toPx()
                )
                val ribCount = 5
                for (r in 0 until ribCount) {
                    val y = size.height * ((r + 1f) / (ribCount + 1f))
                    drawLine(
                        color = Color(0xFF4B5B78),
                        start = Offset(1.dp.toPx(), y),
                        end = Offset(size.width - 1.dp.toPx(), y),
                        strokeWidth = 1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            // Right Half: CH +
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .scale(nextScale)
                    .clip(RoundedCornerShape(topEnd = 13.dp, bottomEnd = 13.dp))
                    .background(
                        if (nextPressed) accentColor.copy(alpha = 0.24f) else Color.Transparent
                    )
                    .clickable(
                        interactionSource = nextInteraction,
                        indication = null,
                        onClick = onNextChannel
                    ),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "CH +",
                        color = if (nextPressed) accentColor else Color(0xFFF3F7FF),
                        fontFamily = monoFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.5.sp,
                        letterSpacing = 0.4.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next channel",
                        tint = if (nextPressed) accentColor else Color(0xFFEAF1FF),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

/**
 * Tactile anodized broadcast console button (Mute / Fullscreen Cinema) with embedded LED status dot.
 */
@Composable
private fun TvCinemaHardwareActionButton(
    icon: ImageVector,
    label: String,
    isHighlighted: Boolean,
    highlightColor: Color,
    palette: TvCinemaStudioPalette,
    monoFont: FontFamily,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessHigh),
        label = "hwBtnScale"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isHighlighted) highlightColor.copy(alpha = 0.68f) else palette.consoleHardwareKeyBorder,
        animationSpec = tween(220),
        label = "hwBtnBorder"
    )
    val iconColor by animateColorAsState(
        targetValue = if (isHighlighted) highlightColor else Color(0xFFEAF1FF),
        animationSpec = tween(220),
        label = "hwBtnIcon"
    )

    Surface(
        modifier = modifier
            .height(48.dp)
            .scale(scale)
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF151C2B),
        border = BorderStroke(1.2.dp, borderColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = if (isHighlighted) {
                            listOf(
                                highlightColor.copy(alpha = 0.22f),
                                Color(0xFF141B29)
                            )
                        } else {
                            listOf(
                                Color(0xFF222C40),
                                Color(0xFF131926)
                            )
                        }
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            // Tiny status LED dot in top-right corner of keycap
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 6.dp)
                    .size(4.5.dp)
                    .clip(CircleShape)
                    .background(
                        if (isHighlighted) highlightColor else Color(0xFF3E4C66)
                    )
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = label,
                    color = if (isHighlighted) Color(0xFFF9FBFF) else palette.consoleInkSecondary,
                    fontFamily = monoFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 8.5.sp,
                    letterSpacing = 0.6.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Signature 1-Tap Acoustic Song ID trigger button with animated sonar pulse rings
 * and high-contrast luminous gradient surface.
 */
@Composable
private fun TvCinemaSongIdActionButton(
    isListening: Boolean,
    accentColor: Color,
    secondaryColor: Color,
    displayFont: FontFamily,
    monoFont: FontFamily,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessHigh),
        label = "songIdScale"
    )

    val buttonBg = remember(accentColor, secondaryColor, isListening) {
        if (isListening) {
            blendTvCinemaColor(accentColor, Color(0xFF2CE59B), 0.42f)
        } else {
            accentColor
        }
    }
    val contentInk = remember(buttonBg) {
        ensureTvCinemaInk(Color(0xFF0A0D14), buttonBg, 5.2f)
    }

    Surface(
        modifier = modifier
            .height(48.dp)
            .scale(scale)
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        shape = RoundedCornerShape(14.dp),
        color = buttonBg,
        border = BorderStroke(
            1.2.dp,
            Color.White.copy(alpha = if (isListening) 0.68f else 0.34f)
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            buttonBg,
                            blendTvCinemaColor(buttonBg, secondaryColor, 0.35f)
                        )
                    )
                )
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier.size(26.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AcousticSonarRingCanvas(
                        ringColor = contentInk,
                        isPulsingBoost = isListening,
                        modifier = Modifier.fillMaxSize()
                    )
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = "Detect song audio",
                        tint = contentInk,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Column(
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = if (isListening) "SCANNING" else "SONG ID",
                        color = contentInk,
                        fontFamily = displayFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 11.5.sp,
                        letterSpacing = 0.5.sp,
                        lineHeight = 12.5.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (isListening) "ACOUSTIC LOCK" else "1-TAP DETECT",
                        color = contentInk.copy(alpha = 0.80f),
                        fontFamily = monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 7.8.sp,
                        letterSpacing = 0.5.sp,
                        lineHeight = 9.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Expandable broadcast engineering telemetry bay inside the Master Control Header.
 */
@Composable
private fun TvCinemaEngineeringTelemetryDrawer(
    identity: TvChannelIdentitySpec,
    qualityProfile: TvVideoQualityProfile,
    telemetry: TvCinemaTelemetryState,
    epgSlot: TvEpgProgramSlot,
    isLivePlaying: Boolean,
    isMuted: Boolean,
    palette: TvCinemaStudioPalette,
    accentColor: Color,
    bodyFont: FontFamily,
    monoFont: FontFamily
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF0A0E16),
        border = BorderStroke(1.dp, Color(0xFF253147))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MASTER CONTROL TELEMETRY",
                    color = accentColor,
                    fontFamily = monoFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 9.5.sp,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "${identity.muxSlot} • ${identity.transponderSpec}",
                    color = palette.consoleInkMuted,
                    fontFamily = monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp
                )
            }

            // 3-column engineering spec grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TvEngineeringMetricCell(
                    label = "VIDEO CODEC",
                    value = qualityProfile.codecLabel,
                    subValue = "${qualityProfile.fullSpecLabel} • ${qualityProfile.frameRateLabel}",
                    monoFont = monoFont,
                    palette = palette,
                    modifier = Modifier.weight(1f)
                )
                TvEngineeringMetricCell(
                    label = "STREAM HEALTH",
                    value = if (isLivePlaying) {
                        "${(telemetry.bufferHealth * 100).roundToInt()}% LOCK"
                    } else {
                        "IDLE"
                    },
                    subValue = if (isLivePlaying) {
                        "LATENCY ${telemetry.latencyMs}ms"
                    } else {
                        "AWAITING FEED"
                    },
                    monoFont = monoFont,
                    palette = palette,
                    valueColor = if (isLivePlaying) palette.signalEmerald else palette.consoleInkMuted,
                    modifier = Modifier.weight(0.85f)
                )
            }

            // Up Next EPG Forecast Strip
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF121826),
                border = BorderStroke(0.9.dp, Color(0xFF243047))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "UP NEXT ON CH ${identity.virtualNumber}",
                            color = palette.consoleInkMuted,
                            fontFamily = monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.5.sp,
                            letterSpacing = 0.8.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = epgSlot.nextTitle,
                            color = palette.consoleInkPrimary,
                            fontFamily = bodyFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = if (isMuted) {
                            palette.signalAmber.copy(alpha = 0.16f)
                        } else {
                            palette.signalEmerald.copy(alpha = 0.14f)
                        }
                    ) {
                        Text(
                            text = if (isMuted) "BUS MUTED" else qualityProfile.audioLayoutLabel,
                            color = if (isMuted) palette.signalAmber else palette.signalEmerald,
                            fontFamily = monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.5.sp,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TvEngineeringMetricCell(
    label: String,
    value: String,
    subValue: String,
    monoFont: FontFamily,
    palette: TvCinemaStudioPalette,
    valueColor: Color = palette.consoleInkPrimary,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF121826),
        border = BorderStroke(0.9.dp, Color(0xFF232E44))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                color = palette.consoleInkMuted,
                fontFamily = monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 8.sp,
                letterSpacing = 0.8.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                color = valueColor,
                fontFamily = monoFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
            Text(
                text = subValue,
                color = palette.consoleInkSecondary,
                fontFamily = monoFont,
                fontWeight = FontWeight.Medium,
                fontSize = 8.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
        }
    }
}


// -------------------------------------------------------------------------------------------------
// SECTION 8: PUBLIC EPG STREAMING-GUIDE TV CHANNEL CARD
// -------------------------------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BounzeRedesignedTvChannelCard(
    name: String,
    category: String,
    country: String,
    logoUrl: String,
    qualityBadge: String,
    isActive: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val palette = rememberTvCinemaStudioPalette(tokens)
    val haptics = LocalHapticFeedback.current

    val cleanName = name.trim().ifBlank { "Live Broadcast Channel" }
    val categoryDisplay = remember(category) { formatTvCategoryDisplayLabel(category.ifBlank { "LIVE TV" }) }
    val qualityProfile = remember(qualityBadge) { parseTvVideoQualityProfile(qualityBadge) }
    val identity = remember(cleanName, category, country) {
        synthesizeTvChannelIdentity(
            channelName = cleanName,
            category = category,
            country = country
        )
    }
    val epgSlot = remember(cleanName, identity.categoryKind) {
        synthesizeTvEpgProgramSlot(
            channelName = cleanName,
            categoryKind = identity.categoryKind,
            clockMinuteTick = 0
        )
    }
    val categoryAccent = remember(identity.categoryKind, palette.accent) {
        resolveTvCategoryAccentColor(identity.categoryKind, palette.accent)
    }
    val activeAccent = if (palette.isDark) palette.accentOnDark else palette.accent

    val cardInteraction = remember { MutableInteractionSource() }
    val isCardPressed by cardInteraction.collectIsPressedAsState()
    val cardScale by animateFloatAsState(
        targetValue = if (isCardPressed) 0.982f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
        label = "tvCardPressScale"
    )
    val animatedSurfaceColor by animateColorAsState(
        targetValue = if (isActive) palette.cardSurfaceActive else palette.cardSurface,
        animationSpec = tween(240),
        label = "tvCardSurface"
    )
    val animatedBorderColor by animateColorAsState(
        targetValue = if (isActive) palette.cardBorderActive else palette.cardBorder,
        animationSpec = tween(240),
        label = "tvCardBorder"
    )
    val animatedBorderWidth by animateDpAsState(
        targetValue = if (isActive) 1.75.dp else 1.dp,
        animationSpec = tween(220),
        label = "tvCardBorderW"
    )

    val cardShape = RoundedCornerShape(18.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .scale(cardScale)
            .shadow(
                elevation = if (isActive) 8.dp else if (palette.isDark) 4.dp else 2.5.dp,
                shape = cardShape,
                ambientColor = if (isActive) activeAccent.copy(alpha = 0.35f) else palette.cardShadow,
                spotColor = if (isActive) activeAccent.copy(alpha = 0.35f) else palette.cardShadow
            )
            .clip(cardShape)
            .clickable(
                interactionSource = cardInteraction,
                indication = null,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            ),
        shape = cardShape,
        color = animatedSurfaceColor,
        border = BorderStroke(animatedBorderWidth, animatedBorderColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    // Subtle top specular bevel on dark cards & ambient active glow wash
                    if (isActive) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    activeAccent.copy(alpha = if (palette.isDark) 0.22f else 0.12f),
                                    Color.Transparent,
                                    categoryAccent.copy(alpha = if (palette.isDark) 0.10f else 0.05f)
                                )
                            )
                        )
                    }
                    if (palette.isDark) {
                        drawLine(
                            color = Color.White.copy(alpha = if (isActive) 0.14f else 0.06f),
                            start = Offset(16.dp.toPx(), 1.dp.toPx()),
                            end = Offset(size.width - 16.dp.toPx(), 1.dp.toPx()),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                }
        ) {
            // Left vertical broadcast tuned indicator rail
            if (isActive) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(vertical = 10.dp)
                        .width(4.dp)
                        .height(58.dp)
                        .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    palette.tallyCrimson,
                                    activeAccent,
                                    categoryAccent
                                )
                            )
                        )
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = if (isActive) 13.dp else 11.dp,
                        end = 10.dp,
                        top = 11.dp,
                        bottom = 11.dp
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Left Network Logo Badge (AsyncImage + Broadcast Tower Geometric Fallback)
                TvCinemaNetworkLogoTile(
                    channelName = cleanName,
                    logoUrl = logoUrl,
                    identity = identity,
                    isActive = isActive,
                    accentColor = activeAccent,
                    tallyCrimson = palette.tallyCrimson,
                    monoFont = tokens.monoFont
                )

                // 2. Center EPG Metadata, Quality Pill & Broadcast Timeline Column
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // Top Row: Channel Name + Animated Live Equalizer Pill when active
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = cleanName,
                            color = palette.cardInkPrimary,
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.5.sp,
                            lineHeight = 17.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                            softWrap = false,
                        )

                        if (isActive) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.tallyCrimson.copy(alpha = if (palette.isDark) 0.22f else 0.14f),
                                border = BorderStroke(
                                    1.dp,
                                    palette.tallyCrimson.copy(alpha = 0.58f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    LiveChannelEqualizerBadgeCanvas(
                                        barColor = palette.tallyCrimson,
                                        isLive = true,
                                        modifier = Modifier.size(width = 12.dp, height = 9.dp)
                                    )
                                    Text(
                                        text = "LIVE",
                                        color = if (palette.isDark) Color(0xFFFFD5DC) else Color(0xFFB4122D),
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 8.5.sp,
                                        letterSpacing = 0.7.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    // Middle Row: Quality Pill + Category Tag + Country Tag
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TvCinemaQualityPill(
                            profile = qualityProfile,
                            palette = palette,
                            onDarkSurface = palette.isDark,
                            monoFont = tokens.monoFont,
                            compact = true
                        )

                        TvCinemaMetadataTag(
                            label = categoryDisplay,
                            containerColor = palette.cardSurfaceSubtle,
                            contentColor = palette.cardInkSecondary,
                            borderColor = palette.cardBorder,
                            monoFont = tokens.monoFont,
                            leadingDotColor = categoryAccent,
                            compact = true
                        )

                        TvCinemaMetadataTag(
                            label = identity.countryShort,
                            containerColor = palette.cardSurfaceSubtle,
                            contentColor = palette.cardInkSecondary,
                            borderColor = palette.cardBorder,
                            monoFont = tokens.monoFont,
                            leadingIcon = Icons.Rounded.Public,
                            compact = true
                        )
                    }

                    // Bottom Row: Live EPG Current Program + Progress Track
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = epgSlot.nowTitle,
                                color = palette.cardInkMuted,
                                fontFamily = tokens.bodyFont,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                                softWrap = false,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = epgSlot.remainingLabel,
                                color = if (isActive) activeAccent else palette.cardInkMuted,
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        TvCinemaEpgProgressTrack(
                            progress = epgSlot.progressFraction,
                            trackColor = if (palette.isDark) {
                                Color(0xFF252F45)
                            } else {
                                Color(0xFFDCE2EE)
                            },
                            fillColor = if (isActive) activeAccent else categoryAccent.copy(alpha = 0.78f),
                            isActive = isActive
                        )
                    }
                }

                // 3. Right Interactive Favorite Star Button + Active Tuned Micro-Badge
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TvCinemaFavoriteStarButton(
                        isFavorite = isFavorite,
                        palette = palette,
                        onToggle = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onToggleFavorite()
                        }
                    )

                    Text(
                        text = if (isActive) "ON AIR" else "CH ${identity.virtualNumber}",
                        color = if (isActive) activeAccent else palette.cardInkMuted,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.sp,
                        letterSpacing = 0.4.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Rounded network logo tile combining AsyncImage loading with our museum-grade
 * BroadcastTowerFallbackCanvas whenever logoUrl is empty or fails to load,
 * plus virtual channel badge & pulsing live beacon overlay.
 */
@Composable
private fun TvCinemaNetworkLogoTile(
    channelName: String,
    logoUrl: String,
    identity: TvChannelIdentitySpec,
    isActive: Boolean,
    accentColor: Color,
    tallyCrimson: Color,
    monoFont: FontFamily
) {
    val cleanUrl = logoUrl.trim()
    var isLogoLoaded by remember(cleanUrl) { mutableStateOf(false) }
    var hasLogoError by remember(cleanUrl) { mutableStateOf(false) }

    val tileShape = RoundedCornerShape(14.dp)

    Box(
        modifier = Modifier
            .size(62.dp)
            .clip(tileShape)
            .border(
                width = if (isActive) 1.6.dp else 1.dp,
                color = if (isActive) accentColor.copy(alpha = 0.85f) else Color(0xFF33415C).copy(alpha = 0.48f),
                shape = tileShape
            )
    ) {
        // Always-ready geometric broadcast tower fallback layer underneath
        BroadcastTowerFallbackCanvas(
            monogram = identity.monogram,
            primaryColor = identity.towerPrimaryColor,
            secondaryColor = identity.towerSecondaryColor,
            accentGlow = accentColor,
            isActive = isActive,
            modifier = Modifier.fillMaxSize()
        )

        // Network Logo overlay when a valid URL is supplied and loads cleanly
        if (cleanUrl.isNotEmpty() && !hasLogoError) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (isLogoLoaded) {
                            Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF28344B),
                                    Color(0xFF131926)
                                )
                            )
                        } else {
                            Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                        }
                    )
                    .padding(7.dp),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = cleanUrl,
                    contentDescription = "$channelName network logo",
                    contentScale = ContentScale.Fit,
                    onSuccess = {
                        isLogoLoaded = true
                        hasLogoError = false
                    },
                    onError = {
                        isLogoLoaded = false
                        hasLogoError = true
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Virtual channel micro-stamp at bottom-left when logo image is visible
        if (isLogoLoaded && !hasLogoError) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(3.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF070A12).copy(alpha = 0.84f))
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            ) {
                Text(
                    text = identity.virtualNumber,
                    color = Color(0xFFEFF4FF),
                    fontFamily = monoFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 7.5.sp,
                    letterSpacing = 0.4.sp
                )
            }
        }

        // Pulsing crimson live tally dot pinned at top-right corner when tuned
        if (isActive) {
            BroadcastTallyLampCanvas(
                isLive = true,
                crimsonColor = tallyCrimson,
                standbyAmber = Color(0xFFF5A623),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(11.dp)
            )
        }
    }
}

/**
 * Tactile spring-animated favorite star button with golden glow ring.
 */
@Composable
private fun TvCinemaFavoriteStarButton(
    isFavorite: Boolean,
    palette: TvCinemaStudioPalette,
    onToggle: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val starScale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.84f
            isFavorite -> 1.08f
            else -> 1.0f
        },
        animationSpec = spring(
            dampingRatio = 0.46f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tvFavStarScale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isFavorite) palette.favoriteGoldSurface else palette.cardSurfaceSubtle,
        animationSpec = tween(220),
        label = "tvFavBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isFavorite) palette.favoriteGold.copy(alpha = 0.72f) else palette.cardBorder,
        animationSpec = tween(220),
        label = "tvFavBorder"
    )
    val starTint by animateColorAsState(
        targetValue = if (isFavorite) {
            if (palette.isDark) palette.favoriteGold else Color(0xFFD99000)
        } else {
            palette.cardInkMuted
        },
        animationSpec = tween(220),
        label = "tvFavTint"
    )

    Surface(
        modifier = Modifier
            .size(40.dp)
            .scale(starScale)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onToggle
            ),
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(1.1.dp, borderColor)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                contentDescription = if (isFavorite) "Remove channel from favorites" else "Add channel to favorites",
                tint = starTint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

// -------------------------------------------------------------------------------------------------
// SECTION 9: PUBLIC EPG CATEGORY FILTER RIBBON WITH SPRING-SLIDING SELECTION PILL
// -------------------------------------------------------------------------------------------------

@Composable
fun BounzeTvEpgCategoryRibbon(
    categories: List<String>,
    selectedCategory: String,
    onSelectCategory: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (categories.isEmpty()) return

    val tokens = LocalOrngTokens.current
    val palette = rememberTvCinemaStudioPalette(tokens)
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    val scrollState = rememberScrollState()
    var viewportWidthPx by remember { mutableFloatStateOf(0f) }

    // Track exact measured horizontal bounds (leftPx, widthPx) for each category chip
    val chipBounds = remember { mutableStateMapOf<Int, Pair<Float, Float>>() }

    val selectedIndex = remember(categories, selectedCategory) {
        val exact = categories.indexOfFirst { it.equals(selectedCategory, ignoreCase = true) }
        if (exact >= 0) exact else 0
    }

    val targetBounds = chipBounds[selectedIndex]
    val hasMeasuredSelection = targetBounds != null

    val animatedPillLeftPx by animateFloatAsState(
        targetValue = targetBounds?.first ?: 0f,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "epgRibbonPillLeft"
    )
    val animatedPillWidthPx by animateFloatAsState(
        targetValue = targetBounds?.second ?: 0f,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "epgRibbonPillWidth"
    )

    // Auto-center selected category smoothly in the horizontal ribbon whenever selection changes
    LaunchedEffect(selectedIndex, targetBounds, viewportWidthPx) {
        val bounds = targetBounds ?: return@LaunchedEffect
        if (viewportWidthPx <= 0f) return@LaunchedEffect
        val chipCenterX = bounds.first + bounds.second * 0.5f
        val desiredScroll = (chipCenterX - viewportWidthPx * 0.5f)
            .roundToInt()
            .coerceIn(0, scrollState.maxValue)
        scrollState.animateScrollTo(
            value = desiredScroll,
            animationSpec = spring(
                dampingRatio = 0.82f,
                stiffness = Spring.StiffnessLow
            )
        )
    }

    val ribbonShape = RoundedCornerShape(17.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                viewportWidthPx = coords.size.width.toFloat()
            },
        shape = ribbonShape,
        color = palette.ribbonShellBg,
        border = BorderStroke(1.1.dp, palette.ribbonShellBorder)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .horizontalScroll(scrollState)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                // Sliding Spring Selection Pill Layer rendered underneath the chips
                if (hasMeasuredSelection && animatedPillWidthPx > 2f) {
                    val pillLeftDp = with(density) { animatedPillLeftPx.toDp() }
                    val pillWidthDp = with(density) { animatedPillWidthPx.toDp() }
                    Box(
                        modifier = Modifier
                            .offset(x = pillLeftDp)
                            .width(pillWidthDp)
                            .fillMaxHeight()
                            .shadow(
                                elevation = if (palette.isDark) 6.dp else 4.dp,
                                shape = RoundedCornerShape(12.dp),
                                ambientColor = palette.ribbonSelectedBg.copy(alpha = 0.45f),
                                spotColor = palette.ribbonSelectedBg.copy(alpha = 0.45f)
                            )
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        blendTvCinemaColor(palette.ribbonSelectedBg, Color.White, 0.14f),
                                        palette.ribbonSelectedBg,
                                        blendTvCinemaColor(palette.ribbonSelectedBg, Color.Black, 0.12f)
                                    )
                                )
                            )
                            .border(
                                width = 1.dp,
                                color = palette.ribbonSelectedBorder,
                                shape = RoundedCornerShape(12.dp)
                            )
                    )
                }

                // Scrollable EPG Category Chips
                Row(
                    modifier = Modifier.fillMaxHeight(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEachIndexed { index, rawCategory ->
                        val isSelected = index == selectedIndex
                        val categoryKind = remember(rawCategory) { classifyTvCategoryKind(rawCategory) }
                        val displayLabel = remember(rawCategory) { formatTvCategoryDisplayLabel(rawCategory) }
                        val categoryIcon = remember(categoryKind) { resolveTvCategoryIcon(categoryKind) }
                        val categoryDotColor = remember(categoryKind, palette.accent) {
                            resolveTvCategoryAccentColor(categoryKind, palette.accent)
                        }

                        TvEpgCategoryChip(
                            label = displayLabel,
                            icon = categoryIcon,
                            dotColor = categoryDotColor,
                            isSelected = isSelected,
                            hasSlidingPillBackdrop = hasMeasuredSelection,
                            palette = palette,
                            monoFont = tokens.monoFont,
                            onMeasured = { leftPx, widthPx ->
                                chipBounds[index] = leftPx to widthPx
                            },
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectCategory(rawCategory)
                            }
                        )
                    }
                }
            }

            // Left Edge Scroll Fade Scrim (only visible once scrolled past start)
            if (scrollState.value > 6) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(24.dp)
                        .fillMaxHeight()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    palette.ribbonShellBg,
                                    palette.ribbonShellBg.copy(alpha = 0f)
                                )
                            )
                        )
                )
            }

            // Right Edge Scroll Fade Scrim (visible while more categories remain to the right)
            if (scrollState.maxValue > 6 && scrollState.value < scrollState.maxValue - 6) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(28.dp)
                        .fillMaxHeight()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    palette.ribbonShellBg.copy(alpha = 0f),
                                    palette.ribbonShellBg
                                )
                            )
                        )
                )
            }
        }
    }
}

@Composable
private fun TvEpgCategoryChip(
    label: String,
    icon: ImageVector,
    dotColor: Color,
    isSelected: Boolean,
    hasSlidingPillBackdrop: Boolean,
    palette: TvCinemaStudioPalette,
    monoFont: FontFamily,
    onMeasured: (leftPx: Float, widthPx: Float) -> Unit,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val chipScale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessHigh),
        label = "epgChipScale"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) palette.ribbonSelectedInk else palette.ribbonUnselectedInk,
        animationSpec = tween(200),
        label = "epgChipInk"
    )

    val chipShape = RoundedCornerShape(12.dp)
    val chipBackground = when {
        isSelected && !hasSlidingPillBackdrop -> palette.ribbonSelectedBg
        isSelected -> Color.Transparent
        else -> palette.ribbonUnselectedBg
    }
    val chipBorder = when {
        isSelected -> Color.Transparent
        else -> palette.ribbonShellBorder.copy(alpha = 0.65f)
    }

    Box(
        modifier = Modifier
            .fillMaxHeight()
            .onGloballyPositioned { coords ->
                onMeasured(coords.positionInParent().x, coords.size.width.toFloat())
            }
            .scale(chipScale)
            .clip(chipShape)
            .background(chipBackground)
            .border(
                width = if (isSelected) 0.dp else 0.9.dp,
                color = chipBorder,
                shape = chipShape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 13.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) contentColor else dotColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                color = contentColor,
                fontFamily = monoFont,
                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 0.6.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(5.5.dp)
                        .clip(CircleShape)
                        .background(contentColor.copy(alpha = 0.92f))
                )
            }
        }
    }
}
