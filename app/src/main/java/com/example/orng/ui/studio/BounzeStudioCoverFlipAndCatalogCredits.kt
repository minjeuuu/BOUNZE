package com.example.orng.ui.studio

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.data.TrackEntity
import com.example.orng.ui.BounzeMascotCanvas
import com.example.orng.ui.BounzyMood
import com.example.ui.theme.LocalOrngTokens
import com.example.ui.theme.OrngThemePalette
import com.example.ui.theme.OrngThemeTokens
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

// =================================================================================================
// BOUNZE! STUDIO — COVER FLIP ARCADE, EDITORIAL ALBUM CREDITS DOSSIER & ANIMATED TRACK ROW
// =================================================================================================

private enum class StudioCoverHapticKind {
    LIGHT_TICK,
    CARD_FLIP,
    MATCH_CHIME,
    MISMATCH_THUD,
    VICTORY_FANFARE,
    COPY_SUCCESS
}

private fun performStudioCoverHaptic(view: View, kind: StudioCoverHapticKind) {
    val constant = when (kind) {
        StudioCoverHapticKind.LIGHT_TICK -> HapticFeedbackConstants.CLOCK_TICK
        StudioCoverHapticKind.CARD_FLIP -> HapticFeedbackConstants.KEYBOARD_TAP
        StudioCoverHapticKind.MATCH_CHIME -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM
            else HapticFeedbackConstants.VIRTUAL_KEY
        }
        StudioCoverHapticKind.MISMATCH_THUD -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.REJECT
            else HapticFeedbackConstants.LONG_PRESS
        }
        StudioCoverHapticKind.VICTORY_FANFARE -> HapticFeedbackConstants.LONG_PRESS
        StudioCoverHapticKind.COPY_SUCCESS -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM
            else HapticFeedbackConstants.VIRTUAL_KEY
        }
    }
    try {
        view.performHapticFeedback(constant)
    } catch (_: Throwable) {
        try {
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        } catch (_: Throwable) {
            // Device haptic hardware unavailable
        }
    }
}

private fun parseStudioHexColor(hex: String?, fallback: Color): Color {
    if (hex.isNullOrBlank()) return fallback
    val cleaned = hex.trim().removePrefix("#")
    return try {
        when (cleaned.length) {
            6 -> Color(0xFF000000L or cleaned.toLong(16))
            8 -> Color(cleaned.toLong(16))
            else -> fallback
        }
    } catch (_: Throwable) {
        fallback
    }
}

private fun studioContrastRatio(foreground: Color, background: Color): Float {
    val l1 = foreground.luminance() + 0.05f
    val l2 = background.luminance() + 0.05f
    return if (l1 > l2) l1 / l2 else l2 / l1
}

private fun readableInkOn(surface: Color): Color {
    val darkInk = Color(0xFF0E0F14)
    val lightInk = Color(0xFFF7F8FC)
    return if (studioContrastRatio(darkInk, surface) >= studioContrastRatio(lightInk, surface)) {
        darkInk
    } else {
        lightInk
    }
}

private fun readableAccentOn(accent: Color, surface: Color, isDark: Boolean): Color {
    if (studioContrastRatio(accent, surface) >= 4.2f) return accent
    val target = if (isDark) Color(0xFFFFFFFF) else Color(0xFF101118)
    var candidate = accent
    for (step in 1..10) {
        candidate = lerp(accent, target, step * 0.09f)
        if (studioContrastRatio(candidate, surface) >= 4.5f) return candidate
    }
    return if (isDark) Color(0xFFF2F5FF) else Color(0xFF121420)
}

private fun formatCoverFlipClock(elapsedMs: Long): String {
    val safeMs = elapsedMs.coerceAtLeast(0L)
    val totalSeconds = safeMs / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    val tenths = (safeMs % 1000L) / 100L
    return "%02d:%02d.%d".format(minutes, seconds, tenths)
}

private fun formatCoverFlipCompactTime(elapsedMs: Long): String {
    val safeMs = elapsedMs.coerceAtLeast(0L)
    val totalSeconds = safeMs / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%02d:%02d".format(minutes, seconds)
}

private fun formatCommaNumber(value: Int): String {
    val s = abs(value).toString()
    val sb = StringBuilder()
    val len = s.length
    for (i in 0 until len) {
        if (i > 0 && (len - i) % 3 == 0) sb.append(',')
        sb.append(s[i])
    }
    return if (value < 0) "-$sb" else sb.toString()
}

private fun DrawScope.drawFourPointSparkle(
    center: Offset,
    radius: Float,
    color: Color,
    rotationDeg: Float = 0f,
    alpha: Float = 1f
) {
    if (radius <= 0.5f || alpha <= 0.01f) return
    val inner = radius * 0.24f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x + inner * 0.55f, center.y - inner * 0.55f, center.x + radius, center.y)
        quadraticTo(center.x + inner * 0.55f, center.y + inner * 0.55f, center.x, center.y + radius)
        quadraticTo(center.x - inner * 0.55f, center.y + inner * 0.55f, center.x - radius, center.y)
        quadraticTo(center.x - inner * 0.55f, center.y - inner * 0.55f, center.x, center.y - radius)
        close()
    }
    rotate(degrees = rotationDeg, pivot = center) {
        drawPath(path = path, color = color.copy(alpha = alpha.coerceIn(0f, 1f)))
    }
}

// =================================================================================================
// PART 1: BOUNZE REDESIGNED COVER FLIP GAME (~1,250+ LINES)
// =================================================================================================

private enum class CoverFlipGridMode(
    val cols: Int,
    val rows: Int,
    val pairCount: Int,
    val titleLabel: String,
    val subtitleLabel: String,
    val parMoves: Int,
    val parSeconds: Int,
    val modeMultiplier: Float
) {
    STUDIO_3X4(
        cols = 3,
        rows = 4,
        pairCount = 6,
        titleLabel = "3×4 STUDIO",
        subtitleLabel = "6 PAIRS",
        parMoves = 10,
        parSeconds = 34,
        modeMultiplier = 1.0f
    ),
    MASTER_4X4(
        cols = 4,
        rows = 4,
        pairCount = 8,
        titleLabel = "4×4 MASTER",
        subtitleLabel = "8 PAIRS",
        parMoves = 14,
        parSeconds = 52,
        modeMultiplier = 1.35f
    )
}

private enum class CoverFlipPhase {
    READY,
    PLAYING,
    EVALUATING,
    VICTORY
}

private enum class GeometricSleeveStyle {
    CONCENTRIC_VINYL,
    BAUHAUS_COMPOSITION,
    SWISS_TYPO_GRID,
    PRISM_SUNBURST,
    REEL_TAPE_DUO,
    SONIC_WAVEFORM_MONO,
    ORBITAL_RINGS,
    OPTICAL_CHECKER
}

@Immutable
private data class CoverFlipCardModel(
    val uid: String,
    val pairId: String,
    val copyIndex: Int,
    val title: String,
    val artist: String,
    val album: String,
    val year: Int,
    val codec: String,
    val catalogCode: String,
    val artUri: String?,
    val primaryColor: Color,
    val accentColor: Color,
    val sleeveStyle: GeometricSleeveStyle,
    val isFaceUp: Boolean = false,
    val isMatched: Boolean = false,
    val matchOrder: Int = 0,
    val mismatchNonce: Int = 0
)

@Immutable
private data class CoverFlipMatchLog(
    val pairId: String,
    val albumTitle: String,
    val artistName: String,
    val primaryColor: Color,
    val accentColor: Color,
    val artUri: String?,
    val pointsAwarded: Int,
    val comboCount: Int,
    val elapsedMs: Long
)

private enum class ConfettiGlyphShape {
    RIBBON,
    DISC,
    DIAMOND,
    SPARKLE
}

private data class CoverFlipConfettiParticle(
    var xNorm: Float,
    var yNorm: Float,
    var vx: Float,
    var vy: Float,
    var rotationDeg: Float,
    var angularVelocity: Float,
    var sizeDp: Float,
    val color: Color,
    val shape: ConfettiGlyphShape,
    var ageSec: Float = 0f,
    val maxLifeSec: Float = 1.55f
)

private data class CoverFlipShockwaveRing(
    val cxNorm: Float,
    val cyNorm: Float,
    val color: Color,
    var ageSec: Float = 0f,
    val maxLifeSec: Float = 0.65f
)

private data class CoverFlipFloatingPop(
    val id: Long,
    val label: String,
    val subLabel: String,
    val color: Color,
    val spawnTimeMs: Long
)

private data class CoverFlipScoreBreakdown(
    val matchPoints: Int,
    val comboBonus: Int,
    val speedBonus: Int,
    val accuracyBonus: Int,
    val peekPenalty: Int,
    val totalScore: Int,
    val accuracyPct: Int,
    val rankCode: String,
    val rankTitle: String
)

private data class FallbackPressingSpec(
    val album: String,
    val artist: String,
    val title: String,
    val year: Int,
    val codec: String,
    val primaryHex: String,
    val accentHex: String,
    val style: GeometricSleeveStyle
)

private val StudioFallbackPressings = listOf(
    FallbackPressingSpec(
        album = "Midnight Lathe Vol. I",
        artist = "Bounze Analog Collective",
        title = "Velvet Subharmonic",
        year = 2026,
        codec = "FLAC",
        primaryHex = "#241E4E",
        accentHex = "#CCFF00",
        style = GeometricSleeveStyle.CONCENTRIC_VINYL
    ),
    FallbackPressingSpec(
        album = "Pastel FM Broadcast",
        artist = "Sora & The Tape Heads",
        title = "Chromatic Static",
        year = 2025,
        codec = "WAV",
        primaryHex = "#E85D75",
        accentHex = "#FFE66D",
        style = GeometricSleeveStyle.BAUHAUS_COMPOSITION
    ),
    FallbackPressingSpec(
        album = "Studio B Master Reel",
        artist = "Kairo Synth Ensemble",
        title = "33 RPM Horizon",
        year = 2024,
        codec = "24-BIT",
        primaryHex = "#104F55",
        accentHex = "#72EFDD",
        style = GeometricSleeveStyle.REEL_TAPE_DUO
    ),
    FallbackPressingSpec(
        album = "Swiss Pressing No. 04",
        artist = "Nadia K. Quartet",
        title = "Gridline Groove",
        year = 2026,
        codec = "FLAC",
        primaryHex = "#F46036",
        accentHex = "#FFF3B0",
        style = GeometricSleeveStyle.SWISS_TYPO_GRID
    ),
    FallbackPressingSpec(
        album = "Prism Turntable Club",
        artist = "Dusk & Neon",
        title = "Refraction Suite",
        year = 2025,
        codec = "HI-RES",
        primaryHex = "#3A0CA3",
        accentHex = "#F72585",
        style = GeometricSleeveStyle.PRISM_SUNBURST
    ),
    FallbackPressingSpec(
        album = "Oscillator Nocturne",
        artist = "Mina Solis",
        title = "Sine Wave Lullaby",
        year = 2023,
        codec = "ALAC",
        primaryHex = "#1B4332",
        accentHex = "#95D5B2",
        style = GeometricSleeveStyle.SONIC_WAVEFORM_MONO
    ),
    FallbackPressingSpec(
        album = "Orbital Groove Archive",
        artist = "Taro & Echo Unit",
        title = "Gravity Spin",
        year = 2026,
        codec = "FLAC",
        primaryHex = "#1D3557",
        accentHex = "#A8DADC",
        style = GeometricSleeveStyle.ORBITAL_RINGS
    ),
    FallbackPressingSpec(
        album = "Op-Art Mono Sessions",
        artist = "The Pressing Plant",
        title = "Checkerboard Dub",
        year = 2024,
        codec = "WAV",
        primaryHex = "#5A189A",
        accentHex = "#FF9E00",
        style = GeometricSleeveStyle.OPTICAL_CHECKER
    )
)

private val FallbackColorPairs = listOf(
    Color(0xFF2B2D42) to Color(0xFFCCFF00),
    Color(0xFF9B2226) to Color(0xFFFFD166),
    Color(0xFF005F73) to Color(0xFF94D2BD),
    Color(0xFF3C096C) to Color(0xFFFF85A1),
    Color(0xFF1B4332) to Color(0xFF74C69D),
    Color(0xFF7F4F24) to Color(0xFFFEE440),
    Color(0xFF1D3557) to Color(0xFF72EFDD),
    Color(0xFF590D22) to Color(0xFFFFB3C1)
)

private fun buildCoverFlipDeck(
    tracks: List<TrackEntity>,
    mode: CoverFlipGridMode,
    dealSeed: Int
): List<CoverFlipCardModel> {
    val pairTarget = mode.pairCount
    val styles = GeometricSleeveStyle.entries
    val selectedBases = mutableListOf<CoverFlipCardModel>()
    val seenKeys = HashSet<String>()

    // Prefer tracks with real cover art first, then distinct albums, then distinct tracks
    val prioritizedTracks = tracks
        .sortedWith(
            compareByDescending<TrackEntity> { !it.artUri.isNullOrBlank() }
                .thenBy { it.album.lowercase() }
                .thenBy { it.title.lowercase() }
        )

    fun tryAddTrack(track: TrackEntity, requireUniqueAlbum: Boolean) {
        if (selectedBases.size >= pairTarget) return
        val key = if (requireUniqueAlbum) {
            val artKey = track.artUri?.trim().orEmpty()
            val albumKey = track.album.trim().lowercase().ifBlank { track.title.trim().lowercase() }
            if (artKey.isNotBlank()) "art::$artKey" else "alb::$albumKey::${track.artist.trim().lowercase()}"
        } else {
            "trk::${track.id}"
        }
        if (!seenKeys.add(key)) return

        val idx = selectedBases.size
        val fallbackPair = FallbackColorPairs[idx % FallbackColorPairs.size]
        val seedColor = parseStudioHexColor(track.artSeedColorHex, fallbackPair.first)
        val accentColor = parseStudioHexColor(track.artAccentColorHex, fallbackPair.second)
        val catalogSuffix = (101 + ((abs(track.id.hashCode()) + idx * 17) % 890))
        val cleanAlbum = track.album.trim().ifBlank { track.title.trim().ifBlank { "Studio Pressing #${idx + 1}" } }
        val cleanArtist = track.artist.trim().ifBlank { "Unknown Artist" }
        val cleanTitle = track.title.trim().ifBlank { cleanAlbum }

        selectedBases.add(
            CoverFlipCardModel(
                uid = "",
                pairId = "pair_$idx",
                copyIndex = 0,
                title = cleanTitle,
                artist = cleanArtist,
                album = cleanAlbum,
                year = track.year.takeIf { it in 1920..2099 } ?: 2026,
                codec = track.codec.trim().uppercase().ifBlank { "FLAC" },
                catalogCode = "BNZ-$catalogSuffix",
                artUri = track.artUri?.trim()?.takeIf { it.isNotBlank() },
                primaryColor = seedColor,
                accentColor = accentColor,
                sleeveStyle = styles[(abs(track.id.hashCode()) + idx) % styles.size]
            )
        )
    }

    // Pass 1: unique albums / artworks
    val shuffledInput = prioritizedTracks.shuffled(Random(dealSeed * 31 + 7))
    val withArt = shuffledInput.filter { !it.artUri.isNullOrBlank() }
    val withoutArt = shuffledInput.filter { it.artUri.isNullOrBlank() }
    for (t in withArt) tryAddTrack(t, requireUniqueAlbum = true)
    for (t in withoutArt) tryAddTrack(t, requireUniqueAlbum = true)
    // Pass 2: if library has few albums, pull remaining distinct tracks
    if (selectedBases.size < pairTarget) {
        for (t in shuffledInput) tryAddTrack(t, requireUniqueAlbum = false)
    }
    // Pass 3: pad from bespoke BOUNZE! Studio Pressing collection
    var fallbackCursor = abs(dealSeed) % StudioFallbackPressings.size
    while (selectedBases.size < pairTarget) {
        val spec = StudioFallbackPressings[fallbackCursor % StudioFallbackPressings.size]
        fallbackCursor++
        val idx = selectedBases.size
        selectedBases.add(
            CoverFlipCardModel(
                uid = "",
                pairId = "pair_$idx",
                copyIndex = 0,
                title = spec.title,
                artist = spec.artist,
                album = spec.album,
                year = spec.year,
                codec = spec.codec,
                catalogCode = "BNZ-${200 + idx * 13}",
                artUri = null,
                primaryColor = parseStudioHexColor(spec.primaryHex, FallbackColorPairs[idx % FallbackColorPairs.size].first),
                accentColor = parseStudioHexColor(spec.accentHex, FallbackColorPairs[idx % FallbackColorPairs.size].second),
                sleeveStyle = spec.style
            )
        )
    }

    val doubled = buildList {
        selectedBases.forEachIndexed { idx, base ->
            add(base.copy(uid = "${base.pairId}_A_$dealSeed", copyIndex = 0))
            add(base.copy(uid = "${base.pairId}_B_$dealSeed", copyIndex = 1))
        }
    }
    return doubled.shuffled(Random(dealSeed * 997 + mode.pairCount * 13))
}

private fun evaluateCoverFlipScore(
    mode: CoverFlipGridMode,
    baseMatchPoints: Int,
    comboBonusPoints: Int,
    moves: Int,
    elapsedMs: Long,
    usedPeek: Boolean
): CoverFlipScoreBreakdown {
    val safeMoves = moves.coerceAtLeast(mode.pairCount)
    val accuracyPct = ((mode.pairCount.toFloat() / safeMoves.toFloat()) * 100f)
        .roundToInt()
        .coerceIn(0, 100)
    val elapsedSec = (elapsedMs / 1000f).coerceAtLeast(1f)
    val secondsUnderPar = (mode.parSeconds.toFloat() - elapsedSec).coerceAtLeast(0f)
    val speedBonus = (secondsUnderPar * 18f * mode.modeMultiplier).roundToInt()
    val accuracyBonus = when {
        accuracyPct >= 95 -> (550 * mode.modeMultiplier).roundToInt()
        accuracyPct >= 80 -> (380 * mode.modeMultiplier).roundToInt()
        accuracyPct >= 65 -> (240 * mode.modeMultiplier).roundToInt()
        accuracyPct >= 50 -> (120 * mode.modeMultiplier).roundToInt()
        else -> 40
    }
    val peekPenalty = if (usedPeek) 120 else 0
    val totalScore = (baseMatchPoints + comboBonusPoints + speedBonus + accuracyBonus - peekPenalty)
        .coerceAtLeast(100)

    val (rankCode, rankTitle) = when {
        accuracyPct >= 85 && elapsedSec <= mode.parSeconds * 1.1f -> "S+" to "MASTER PRESSING"
        accuracyPct >= 72 || totalScore >= (2200 * mode.modeMultiplier).roundToInt() -> "S" to "GOLD RECORD"
        accuracyPct >= 58 -> "A+" to "STUDIO CURATOR"
        accuracyPct >= 46 -> "A" to "VINYL COLLECTOR"
        else -> "B" to "GROOVE KEEPER"
    }

    return CoverFlipScoreBreakdown(
        matchPoints = baseMatchPoints,
        comboBonus = comboBonusPoints,
        speedBonus = speedBonus,
        accuracyBonus = accuracyBonus,
        peekPenalty = peekPenalty,
        totalScore = totalScore,
        accuracyPct = accuracyPct,
        rankCode = rankCode,
        rankTitle = rankTitle
    )
}

@Composable
fun BounzeRedesignedCoverFlipGame(
    tracks: List<TrackEntity>,
    onRecordScore: (gameKey: String, score: Int, accuracyPct: Int, maxCombo: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val palette = tokens.palette
    val view = LocalView.current
    val density = LocalDensity.current

    var gridMode by remember { mutableStateOf(CoverFlipGridMode.STUDIO_3X4) }
    var dealSeed by remember { mutableIntStateOf(1) }
    var phase by remember { mutableStateOf(CoverFlipPhase.READY) }

    var cards by remember(tracks.size, gridMode, dealSeed) {
        mutableStateOf(buildCoverFlipDeck(tracks, gridMode, dealSeed))
    }

    var firstFlippedIndex by remember { mutableIntStateOf(-1) }
    var secondFlippedIndex by remember { mutableIntStateOf(-1) }
    var movesCount by remember { mutableIntStateOf(0) }
    var matchedPairs by remember { mutableIntStateOf(0) }
    var comboStreak by remember { mutableIntStateOf(0) }
    var maxCombo by remember { mutableIntStateOf(0) }
    var baseMatchPoints by remember { mutableIntStateOf(0) }
    var comboBonusPoints by remember { mutableIntStateOf(0) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var timerStartedAtMs by remember { mutableLongStateOf(0L) }
    var usedPeekThisRound by remember { mutableStateOf(false) }
    var isPeeking by remember { mutableStateOf(false) }
    var scoreRecordedThisRound by remember { mutableStateOf(false) }
    var victoryBreakdown by remember { mutableStateOf<CoverFlipScoreBreakdown?>(null) }

    // Mascot & visual feedback state
    var mascotCelebrationNonce by remember { mutableIntStateOf(0) }
    var isMascotCelebrating by remember { mutableStateOf(false) }
    var mascotStatusBanner by remember { mutableStateOf("Tap any vinyl jacket to begin flipping!") }
    var lastMatchedAlbum by remember { mutableStateOf<String?>(null) }
    val matchLogs = remember { mutableStateListOf<CoverFlipMatchLog>() }

    LaunchedEffect(mascotCelebrationNonce) {
        if (mascotCelebrationNonce > 0) {
            isMascotCelebrating = true
            delay(1650L)
            isMascotCelebrating = false
        }
    }

    // Confetti & shockwave particle engine
    val confettiParticles = remember { mutableStateListOf<CoverFlipConfettiParticle>() }
    val shockwaveRings = remember { mutableStateListOf<CoverFlipShockwaveRing>() }
    val floatingPops = remember { mutableStateListOf<CoverFlipFloatingPop>() }
    var particleClockTick by remember { mutableLongStateOf(0L) }

    fun spawnConfettiBurst(
        originXNorm: Float,
        originYNorm: Float,
        count: Int,
        primaryTint: Color,
        secondaryTint: Color
    ) {
        val burstPalette = listOf(
            palette.accent,
            palette.accent2,
            primaryTint,
            secondaryTint,
            Color(0xFFFFD166),
            Color(0xFF72EFDD),
            Color(0xFFFF6BA9)
        )
        val shapes = ConfettiGlyphShape.entries
        repeat(count) { idx ->
            val angle = Random.nextFloat() * (2f * PI.toFloat())
            val speed = 0.28f + Random.nextFloat() * 0.85f
            confettiParticles.add(
                CoverFlipConfettiParticle(
                    xNorm = originXNorm + (Random.nextFloat() - 0.5f) * 0.08f,
                    yNorm = originYNorm + (Random.nextFloat() - 0.5f) * 0.08f,
                    vx = cos(angle) * speed * 0.72f,
                    vy = sin(angle) * speed - 0.48f,
                    rotationDeg = Random.nextFloat() * 360f,
                    angularVelocity = (Random.nextFloat() - 0.5f) * 520f,
                    sizeDp = 5.5f + Random.nextFloat() * 6.5f,
                    color = burstPalette[idx % burstPalette.size],
                    shape = shapes[idx % shapes.size],
                    ageSec = 0f,
                    maxLifeSec = 1.15f + Random.nextFloat() * 0.75f
                )
            )
        }
        shockwaveRings.add(
            CoverFlipShockwaveRing(
                cxNorm = originXNorm,
                cyNorm = originYNorm,
                color = palette.accent
            )
        )
        shockwaveRings.add(
            CoverFlipShockwaveRing(
                cxNorm = originXNorm,
                cyNorm = originYNorm,
                color = primaryTint,
                maxLifeSec = 0.82f
            )
        )
    }

    fun startFreshRound(newMode: CoverFlipGridMode = gridMode) {
        gridMode = newMode
        dealSeed += 1
        phase = CoverFlipPhase.READY
        firstFlippedIndex = -1
        secondFlippedIndex = -1
        movesCount = 0
        matchedPairs = 0
        comboStreak = 0
        maxCombo = 0
        baseMatchPoints = 0
        comboBonusPoints = 0
        elapsedMs = 0L
        timerStartedAtMs = 0L
        usedPeekThisRound = false
        isPeeking = false
        scoreRecordedThisRound = false
        victoryBreakdown = null
        lastMatchedAlbum = null
        isMascotCelebrating = false
        mascotCelebrationNonce = 0
        mascotStatusBanner = "Fresh ${newMode.titleLabel} pressing dealt! Flip a sleeve to start."
        matchLogs.clear()
        confettiParticles.clear()
        shockwaveRings.clear()
        floatingPops.clear()
    }

    // Live 60fps clock while playing
    LaunchedEffect(phase, dealSeed) {
        if (phase == CoverFlipPhase.PLAYING || phase == CoverFlipPhase.EVALUATING) {
            if (timerStartedAtMs == 0L) {
                timerStartedAtMs = System.currentTimeMillis() - elapsedMs
            }
            while (phase == CoverFlipPhase.PLAYING || phase == CoverFlipPhase.EVALUATING) {
                elapsedMs = (System.currentTimeMillis() - timerStartedAtMs).coerceAtLeast(0L)
                delay(50L)
            }
        }
    }

    // 60fps particle & floating pop physics loop
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                val dt = if (lastNanos == 0L) 0.016f else ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = frameNanos
                if (confettiParticles.isNotEmpty() || shockwaveRings.isNotEmpty() || floatingPops.isNotEmpty()) {
                    var idx = confettiParticles.lastIndex
                    while (idx >= 0) {
                        val p = confettiParticles[idx]
                        p.ageSec += dt
                        if (p.ageSec >= p.maxLifeSec) {
                            confettiParticles.removeAt(idx)
                        } else {
                            p.vy += 1.45f * dt
                            p.vx *= (1f - 0.55f * dt)
                            p.xNorm += p.vx * dt
                            p.yNorm += p.vy * dt
                            p.rotationDeg += p.angularVelocity * dt
                        }
                        idx--
                    }
                    var rIdx = shockwaveRings.lastIndex
                    while (rIdx >= 0) {
                        val ring = shockwaveRings[rIdx]
                        ring.ageSec += dt
                        if (ring.ageSec >= ring.maxLifeSec) {
                            shockwaveRings.removeAt(rIdx)
                        }
                        rIdx--
                    }
                    val now = System.currentTimeMillis()
                    var popIdx = floatingPops.lastIndex
                    while (popIdx >= 0) {
                        if (now - floatingPops[popIdx].spawnTimeMs > 1250L) {
                            floatingPops.removeAt(popIdx)
                        }
                        popIdx--
                    }
                    particleClockTick = frameNanos
                }
            }
        }
    }

    // Handle 1.1s studio PEEK hint
    LaunchedEffect(isPeeking) {
        if (isPeeking) {
            delay(1150L)
            isPeeking = false
        }
    }

    // Pair evaluation coroutine
    LaunchedEffect(phase, firstFlippedIndex, secondFlippedIndex) {
        if (phase != CoverFlipPhase.EVALUATING) return@LaunchedEffect
        val idxA = firstFlippedIndex
        val idxB = secondFlippedIndex
        if (idxA !in cards.indices || idxB !in cards.indices) {
            phase = CoverFlipPhase.PLAYING
            return@LaunchedEffect
        }

        val cardA = cards[idxA]
        val cardB = cards[idxB]
        val isMatch = cardA.pairId == cardB.pairId

        if (isMatch) {
            delay(240L)
            val newStreak = comboStreak + 1
            val newMaxCombo = max(maxCombo, newStreak)
            val newMatchedPairs = matchedPairs + 1
            val basePts = (180f * gridMode.modeMultiplier).roundToInt()
            val streakBonus = if (newStreak >= 2) ((newStreak - 1) * 95f * gridMode.modeMultiplier).roundToInt() else 0

            comboStreak = newStreak
            maxCombo = newMaxCombo
            matchedPairs = newMatchedPairs
            baseMatchPoints += basePts
            comboBonusPoints += streakBonus
            lastMatchedAlbum = cardA.album
            mascotCelebrationNonce += 1

            cards = cards.mapIndexed { index, item ->
                if (index == idxA || index == idxB) {
                    item.copy(isFaceUp = true, isMatched = true, matchOrder = newMatchedPairs)
                } else {
                    item
                }
            }

            performStudioCoverHaptic(view, StudioCoverHapticKind.MATCH_CHIME)

            val colB = idxB % gridMode.cols
            val rowB = idxB / gridMode.cols
            val originX = ((colB + 0.5f) / gridMode.cols.toFloat()).coerceIn(0.15f, 0.85f)
            val originY = ((rowB + 0.5f) / gridMode.rows.toFloat()).coerceIn(0.15f, 0.85f)
            spawnConfettiBurst(
                originXNorm = originX,
                originYNorm = originY,
                count = if (newStreak >= 3) 44 else 28,
                primaryTint = cardA.primaryColor,
                secondaryTint = cardA.accentColor
            )

            floatingPops.add(
                CoverFlipFloatingPop(
                    id = System.nanoTime(),
                    label = "+${basePts + streakBonus}",
                    subLabel = if (newStreak >= 2) "${newStreak}× STREAK!" else "MATCHED!",
                    color = palette.accent,
                    spawnTimeMs = System.currentTimeMillis()
                )
            )

            matchLogs.add(
                0,
                CoverFlipMatchLog(
                    pairId = cardA.pairId,
                    albumTitle = cardA.album,
                    artistName = cardA.artist,
                    primaryColor = cardA.primaryColor,
                    accentColor = cardA.accentColor,
                    artUri = cardA.artUri,
                    pointsAwarded = basePts + streakBonus,
                    comboCount = newStreak,
                    elapsedMs = elapsedMs
                )
            )

            firstFlippedIndex = -1
            secondFlippedIndex = -1

            if (newMatchedPairs >= gridMode.pairCount) {
                val finalBreakdown = evaluateCoverFlipScore(
                    mode = gridMode,
                    baseMatchPoints = baseMatchPoints,
                    comboBonusPoints = comboBonusPoints,
                    moves = movesCount,
                    elapsedMs = elapsedMs,
                    usedPeek = usedPeekThisRound
                )
                victoryBreakdown = finalBreakdown
                phase = CoverFlipPhase.VICTORY
                mascotStatusBanner = "MASTER CLEAR! ${finalBreakdown.rankCode} — ${finalBreakdown.rankTitle}!"
                performStudioCoverHaptic(view, StudioCoverHapticKind.VICTORY_FANFARE)

                spawnConfettiBurst(0.28f, 0.35f, 36, palette.accent, palette.accent2)
                spawnConfettiBurst(0.72f, 0.35f, 36, palette.accent2, Color(0xFFFFD166))

                if (!scoreRecordedThisRound) {
                    scoreRecordedThisRound = true
                    onRecordScore(
                        "cover_flip",
                        finalBreakdown.totalScore,
                        finalBreakdown.accuracyPct,
                        newMaxCombo
                    )
                }
            } else {
                val left = gridMode.pairCount - newMatchedPairs
                mascotStatusBanner = if (newStreak >= 2) {
                    "${newStreak}× STREAK! Matched \"${cardA.album}\" — $left pairs left!"
                } else {
                    "Matched \"${cardA.album}\" — $left pairs remaining!"
                }
                phase = CoverFlipPhase.PLAYING
            }
        } else {
            // Brief memorize window + tactile mismatch wobble
            delay(360L)
            cards = cards.mapIndexed { index, item ->
                if (index == idxA || index == idxB) {
                    item.copy(mismatchNonce = item.mismatchNonce + 1)
                } else {
                    item
                }
            }
            performStudioCoverHaptic(view, StudioCoverHapticKind.MISMATCH_THUD)
            delay(460L)
            cards = cards.mapIndexed { index, item ->
                if (index == idxA || index == idxB) {
                    item.copy(isFaceUp = false)
                } else {
                    item
                }
            }
            comboStreak = 0
            firstFlippedIndex = -1
            secondFlippedIndex = -1
            mascotStatusBanner = "Keep those sleeves memorized — try the next pair!"
            phase = CoverFlipPhase.PLAYING
        }
    }

    fun handleCardTap(index: Int) {
        if (isPeeking) return
        if (phase == CoverFlipPhase.EVALUATING || phase == CoverFlipPhase.VICTORY) return
        val tapped = cards.getOrNull(index) ?: return
        if (tapped.isMatched || tapped.isFaceUp) return

        performStudioCoverHaptic(view, StudioCoverHapticKind.CARD_FLIP)

        if (phase == CoverFlipPhase.READY) {
            phase = CoverFlipPhase.PLAYING
            timerStartedAtMs = System.currentTimeMillis()
            mascotStatusBanner = "Hunting matching pressings..."
        }

        cards = cards.mapIndexed { i, item ->
            if (i == index) item.copy(isFaceUp = true) else item
        }

        if (firstFlippedIndex == -1) {
            firstFlippedIndex = index
            mascotStatusBanner = "Spotted \"${tapped.album}\" — find its twin!"
        } else {
            secondFlippedIndex = index
            movesCount += 1
            phase = CoverFlipPhase.EVALUATING
        }
    }

    val liveScoreDisplay by animateIntAsState(
        targetValue = victoryBreakdown?.totalScore ?: (baseMatchPoints + comboBonusPoints),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 260f),
        label = "cover_flip_score_roll"
    )

    val mascotMood = when {
        phase == CoverFlipPhase.VICTORY -> BounzyMood.CELEBRATE
        isMascotCelebrating -> BounzyMood.CELEBRATE
        comboStreak >= 3 -> BounzyMood.EXCITED_JUMP
        phase == CoverFlipPhase.PLAYING || phase == CoverFlipPhase.EVALUATING -> BounzyMood.SEARCH_DETECTIVE
        else -> BounzyMood.HAPPY_BOUNCE
    }

    val accentReadable = remember(palette.accent, palette.surface, palette.isDark) {
        readableAccentOn(palette.accent, palette.surface, palette.isDark)
    }
    val onAccentInk = remember(palette.accent) { readableInkOn(palette.accent) }
    val shellBg = if (palette.isDark) {
        lerp(palette.bg, palette.surface, 0.45f)
    } else {
        lerp(palette.bg, palette.surface, 0.55f)
    }
    val outerBorder = if (palette.isDark) {
        palette.ink.copy(alpha = 0.16f)
    } else {
        palette.ink.copy(alpha = 0.14f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(shellBg)
            .border(1.25.dp, outerBorder, RoundedCornerShape(24.dp))
    ) {
        // Subtle architectural grid & ambient radial light wash behind the arcade board
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCoverFlipStudioBackdrop(
                isDark = palette.isDark,
                accent = palette.accent,
                accent2 = palette.accent2,
                ink = palette.ink
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Arcade Console Header & Mode Switcher
            CoverFlipConsoleHeader(
                tokens = tokens,
                gridMode = gridMode,
                accentReadable = accentReadable,
                onAccentInk = onAccentInk,
                onSelectMode = { chosen ->
                    if (chosen != gridMode) {
                        performStudioCoverHaptic(view, StudioCoverHapticKind.LIGHT_TICK)
                        startFreshRound(chosen)
                    }
                }
            )

            // 2. Live 4-Channel Hardware Telemetry Strip
            CoverFlipTelemetryStrip(
                tokens = tokens,
                score = liveScoreDisplay,
                moves = movesCount,
                parMoves = gridMode.parMoves,
                elapsedMs = elapsedMs,
                comboStreak = comboStreak,
                accentReadable = accentReadable
            )

            // 3. Mascot Companion Reaction Stage & Pair Progress Pips
            CoverFlipMascotStageBar(
                tokens = tokens,
                mood = mascotMood,
                statusText = mascotStatusBanner,
                matchedPairs = matchedPairs,
                totalPairs = gridMode.pairCount,
                comboStreak = comboStreak,
                accentReadable = accentReadable
            )

            // 4. Tactile 3D Album Sleeve Grid + Confetti/Sparkle Canvas Overlay
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        if (palette.isDark) Color(0xFF0A0C12).copy(alpha = 0.72f)
                        else palette.surface2.copy(alpha = 0.78f)
                    )
                    .border(
                        width = 1.dp,
                        color = if (palette.isDark) palette.ink.copy(alpha = 0.14f) else palette.ink.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(20.dp)
                    )
                    .padding(10.dp)
            ) {
                val boardGap = if (gridMode == CoverFlipGridMode.MASTER_4X4) 7.dp else 9.dp
                val cols = gridMode.cols
                val rows = gridMode.rows

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(boardGap)
                ) {
                    for (r in 0 until rows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(boardGap)
                        ) {
                            for (c in 0 until cols) {
                                val cardIndex = r * cols + c
                                val card = cards.getOrNull(cardIndex)
                                if (card != null) {
                                    CoverFlipSleeveTile(
                                        card = card,
                                        forceFaceUp = isPeeking,
                                        compactMode = gridMode == CoverFlipGridMode.MASTER_4X4,
                                        tokens = tokens,
                                        cameraDistancePx = 14f * density.density,
                                        onClick = { handleCardTap(cardIndex) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                    )
                                } else {
                                    Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                }
                            }
                        }
                    }
                }

                // 60fps Confetti, Sparkles & Shockwave Overlay
                if (confettiParticles.isNotEmpty() || shockwaveRings.isNotEmpty()) {
                    val tickRead = particleClockTick
                    Canvas(modifier = Modifier.matchParentSize()) {
                        @Suppress("UNUSED_VARIABLE")
                        val forceRedraw = tickRead
                        for (ring in shockwaveRings) {
                            val progress = (ring.ageSec / ring.maxLifeSec).coerceIn(0f, 1f)
                            val eased = 1f - (1f - progress) * (1f - progress)
                            val maxR = size.minDimension * 0.42f
                            drawCircle(
                                color = ring.color.copy(alpha = (1f - progress) * 0.65f),
                                radius = maxR * eased,
                                center = Offset(ring.cxNorm * size.width, ring.cyNorm * size.height),
                                style = Stroke(width = (4.dp.toPx() * (1f - progress * 0.7f)).coerceAtLeast(1f))
                            )
                        }
                        for (p in confettiParticles) {
                            val lifeNorm = (p.ageSec / p.maxLifeSec).coerceIn(0f, 1f)
                            val alpha = if (lifeNorm < 0.7f) 1f else (1f - (lifeNorm - 0.7f) / 0.3f).coerceIn(0f, 1f)
                            val cx = p.xNorm * size.width
                            val cy = p.yNorm * size.height
                            val rad = p.sizeDp.dp.toPx() * (1f - lifeNorm * 0.25f)
                            when (p.shape) {
                                ConfettiGlyphShape.RIBBON -> {
                                    rotate(degrees = p.rotationDeg, pivot = Offset(cx, cy)) {
                                        drawRoundRect(
                                            color = p.color.copy(alpha = alpha),
                                            topLeft = Offset(cx - rad, cy - rad * 0.42f),
                                            size = Size(rad * 2f, rad * 0.84f),
                                            cornerRadius = CornerRadius(rad * 0.25f, rad * 0.25f)
                                        )
                                    }
                                }
                                ConfettiGlyphShape.DISC -> {
                                    drawCircle(
                                        color = p.color.copy(alpha = alpha),
                                        radius = rad * 0.65f,
                                        center = Offset(cx, cy)
                                    )
                                }
                                ConfettiGlyphShape.DIAMOND -> {
                                    val dPath = Path().apply {
                                        moveTo(cx, cy - rad)
                                        lineTo(cx + rad * 0.72f, cy)
                                        lineTo(cx, cy + rad)
                                        lineTo(cx - rad * 0.72f, cy)
                                        close()
                                    }
                                    rotate(degrees = p.rotationDeg, pivot = Offset(cx, cy)) {
                                        drawPath(dPath, color = p.color.copy(alpha = alpha))
                                    }
                                }
                                ConfettiGlyphShape.SPARKLE -> {
                                    drawFourPointSparkle(
                                        center = Offset(cx, cy),
                                        radius = rad * 1.15f,
                                        color = p.color,
                                        rotationDeg = p.rotationDeg,
                                        alpha = alpha
                                    )
                                }
                            }
                        }
                    }
                }

                // Floating Score Popups
                val latestPop = floatingPops.lastOrNull()
                if (latestPop != null) {
                    @Suppress("UNUSED_VARIABLE")
                    val popFrameSync = particleClockTick
                    val ageFraction = ((System.currentTimeMillis() - latestPop.spawnTimeMs) / 1150f).coerceIn(0f, 1f)
                    val popAlpha = if (ageFraction < 0.2f) ageFraction / 0.2f else (1f - (ageFraction - 0.2f) / 0.8f).coerceIn(0f, 1f)
                    val floatOffsetY = (-14f - ageFraction * 44f).dp
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .offset(y = floatOffsetY)
                            .alpha(popAlpha)
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.accent)
                            .border(1.5.dp, onAccentInk.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = onAccentInk,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${latestPop.label}  ${latestPop.subLabel}",
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 12.sp,
                                color = onAccentInk,
                                letterSpacing = 0.6.sp
                            )
                        }
                    }
                }
            }

            // 5. Victory Scorecard Reveal (Animated)
            AnimatedVisibility(
                visible = phase == CoverFlipPhase.VICTORY && victoryBreakdown != null,
                enter = fadeIn(tween(260)) + expandVertically(spring(dampingRatio = 0.78f, stiffness = 260f)),
                exit = fadeOut(tween(180)) + shrinkVertically()
            ) {
                val breakdown = victoryBreakdown
                if (breakdown != null) {
                    CoverFlipVictoryScorecard(
                        tokens = tokens,
                        breakdown = breakdown,
                        movesCount = movesCount,
                        maxCombo = maxCombo,
                        elapsedMs = elapsedMs,
                        gridMode = gridMode,
                        accentReadable = accentReadable,
                        onAccentInk = onAccentInk,
                        onPlayAgain = {
                            performStudioCoverHaptic(view, StudioCoverHapticKind.LIGHT_TICK)
                            startFreshRound(gridMode)
                        },
                        onSwitchGridAndPlay = {
                            performStudioCoverHaptic(view, StudioCoverHapticKind.LIGHT_TICK)
                            val next = if (gridMode == CoverFlipGridMode.STUDIO_3X4) {
                                CoverFlipGridMode.MASTER_4X4
                            } else {
                                CoverFlipGridMode.STUDIO_3X4
                            }
                            startFreshRound(next)
                        }
                    )
                }
            }

            // 6. Matched Pressing Crate Strip (shows collected covers this round)
            AnimatedVisibility(
                visible = matchLogs.isNotEmpty(),
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                CoverFlipMatchedCrateShelf(
                    tokens = tokens,
                    logs = matchLogs,
                    accentReadable = accentReadable
                )
            }

            // 7. Hardware Action Deck (PEEK + NEW DEAL)
            CoverFlipActionDeck(
                tokens = tokens,
                canPeek = !usedPeekThisRound && phase != CoverFlipPhase.VICTORY && !isPeeking,
                isPeeking = isPeeking,
                onAccentInk = onAccentInk,
                accentReadable = accentReadable,
                onPeek = {
                    if (!usedPeekThisRound && phase != CoverFlipPhase.VICTORY && !isPeeking) {
                        performStudioCoverHaptic(view, StudioCoverHapticKind.CARD_FLIP)
                        usedPeekThisRound = true
                        isPeeking = true
                        mascotStatusBanner = "Quick sleeve inspection! Lock in those positions!"
                    }
                },
                onNewDeal = {
                    performStudioCoverHaptic(view, StudioCoverHapticKind.LIGHT_TICK)
                    startFreshRound(gridMode)
                }
            )
        }
    }
}

private fun DrawScope.drawCoverFlipStudioBackdrop(
    isDark: Boolean,
    accent: Color,
    accent2: Color,
    ink: Color
) {
    // Soft ambient radial corner washes
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                accent.copy(alpha = if (isDark) 0.13f else 0.10f),
                Color.Transparent
            ),
            center = Offset(size.width * 0.12f, size.height * 0.08f),
            radius = size.width * 0.65f
        ),
        radius = size.width * 0.65f,
        center = Offset(size.width * 0.12f, size.height * 0.08f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                accent2.copy(alpha = if (isDark) 0.11f else 0.09f),
                Color.Transparent
            ),
            center = Offset(size.width * 0.90f, size.height * 0.88f),
            radius = size.width * 0.60f
        ),
        radius = size.width * 0.60f,
        center = Offset(size.width * 0.90f, size.height * 0.88f)
    )

    // Precision architectural micro-dot matrix
    val step = 22.dp.toPx()
    val dotColor = ink.copy(alpha = if (isDark) 0.055f else 0.055f)
    var y = step * 0.6f
    while (y < size.height) {
        var x = step * 0.6f
        while (x < size.width) {
            drawCircle(color = dotColor, radius = 1.dp.toPx(), center = Offset(x, y))
            x += step
        }
        y += step
    }
}

@Composable
private fun CoverFlipConsoleHeader(
    tokens: OrngThemeTokens,
    gridMode: CoverFlipGridMode,
    accentReadable: Color,
    onAccentInk: Color,
    onSelectMode: (CoverFlipGridMode) -> Unit
) {
    val palette = tokens.palette
    val inf = rememberInfiniteTransition(label = "cf_led_pulse")
    val ledAlpha by inf.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(920, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "cf_led_alpha"
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.accent)
                        .border(1.25.dp, onAccentInk.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GridView,
                        contentDescription = null,
                        tint = onAccentInk,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Canvas(modifier = Modifier.size(7.dp)) {
                            drawCircle(color = palette.accent.copy(alpha = ledAlpha))
                        }
                        Text(
                            text = "BOUNZE ARCADE // DECK-CF01",
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 1.2.sp,
                            color = accentReadable
                        )
                    }
                    Text(
                        text = "COVER FLIP",
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 21.sp,
                        letterSpacing = 0.4.sp,
                        color = palette.ink
                    )
                }
            }

            // Live Pressing Edition Badge
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.surface2)
                    .border(1.dp, palette.ink.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 9.dp, vertical = 5.dp)
            ) {
                Text(
                    text = gridMode.subtitleLabel,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 10.sp,
                    letterSpacing = 1.0.sp,
                    color = palette.ink
                )
            }
        }

        // Tactile Switchable Grid Mode Bar (3x4 STUDIO vs 4x4 MASTER)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(palette.surface2.copy(alpha = 0.92f))
                .border(1.dp, palette.ink.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CoverFlipGridMode.entries.forEach { mode ->
                val selected = mode == gridMode
                val pillBg by animateColorAsState(
                    targetValue = if (selected) palette.accent else Color.Transparent,
                    animationSpec = tween(220),
                    label = "mode_pill_bg"
                )
                val pillText = if (selected) onAccentInk else palette.inkMuted

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(pillBg)
                        .clickable { onSelectMode(mode) }
                        .padding(vertical = 8.dp, horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (mode == CoverFlipGridMode.STUDIO_3X4) Icons.Rounded.Album else Icons.Rounded.Star,
                            contentDescription = null,
                            tint = pillText,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = mode.titleLabel,
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp,
                            letterSpacing = 0.7.sp,
                            color = pillText,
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

@Composable
private fun CoverFlipTelemetryStrip(
    tokens: OrngThemeTokens,
    score: Int,
    moves: Int,
    parMoves: Int,
    elapsedMs: Long,
    comboStreak: Int,
    accentReadable: Color
) {
    val palette = tokens.palette
    val streakHot = comboStreak >= 2
    val streakBg by animateColorAsState(
        targetValue = if (streakHot) palette.accent.copy(alpha = if (palette.isDark) 0.22f else 0.28f) else palette.surface,
        animationSpec = tween(240),
        label = "streak_tile_bg"
    )
    val streakBorder by animateColorAsState(
        targetValue = if (streakHot) palette.accent else palette.ink.copy(alpha = 0.12f),
        animationSpec = tween(240),
        label = "streak_tile_border"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        CoverFlipLcdTile(
            label = "SCORE",
            value = formatCommaNumber(score),
            caption = "PTS",
            valueColor = accentReadable,
            tokens = tokens,
            modifier = Modifier.weight(1.12f)
        )
        CoverFlipLcdTile(
            label = "MOVES",
            value = "$moves",
            caption = "PAR $parMoves",
            valueColor = palette.ink,
            tokens = tokens,
            modifier = Modifier.weight(0.92f)
        )
        CoverFlipLcdTile(
            label = "TIME",
            value = formatCoverFlipCompactTime(elapsedMs),
            caption = "LIVE",
            valueColor = palette.ink,
            tokens = tokens,
            modifier = Modifier.weight(1.0f)
        )
        Box(
            modifier = Modifier
                .weight(0.96f)
                .clip(RoundedCornerShape(13.dp))
                .background(streakBg)
                .border(1.15.dp, streakBorder, RoundedCornerShape(13.dp))
                .padding(horizontal = 8.dp, vertical = 7.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "STREAK",
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.5.sp,
                    letterSpacing = 1.0.sp,
                    color = palette.inkMuted,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${comboStreak.coerceAtLeast(1)}×",
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 15.sp,
                    color = if (streakHot) accentReadable else palette.ink,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (comboStreak >= 3) "ON FIRE" else if (comboStreak == 2) "HOT" else "BASE",
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.sp,
                    letterSpacing = 0.7.sp,
                    color = if (streakHot) accentReadable else palette.inkMuted,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CoverFlipLcdTile(
    label: String,
    value: String,
    caption: String,
    valueColor: Color,
    tokens: OrngThemeTokens,
    modifier: Modifier = Modifier
) {
    val palette = tokens.palette
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(13.dp))
            .background(palette.surface)
            .border(1.dp, palette.ink.copy(alpha = 0.12f), RoundedCornerShape(13.dp))
            .padding(horizontal = 8.dp, vertical = 7.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 8.5.sp,
                letterSpacing = 1.0.sp,
                color = palette.inkMuted,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black,
                fontSize = 15.sp,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
            Text(
                text = caption,
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 8.sp,
                letterSpacing = 0.6.sp,
                color = palette.inkMuted,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CoverFlipMascotStageBar(
    tokens: OrngThemeTokens,
    mood: BounzyMood,
    statusText: String,
    matchedPairs: Int,
    totalPairs: Int,
    comboStreak: Int,
    accentReadable: Color
) {
    val palette = tokens.palette
    val isCelebrating = mood == BounzyMood.CELEBRATE || mood == BounzyMood.EXCITED_JUMP

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surface)
            .border(
                width = 1.dp,
                color = if (isCelebrating) palette.accent.copy(alpha = 0.7f) else palette.ink.copy(alpha = 0.12f),
                shape = RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Reacting BOUNZY Mascot Stage
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    if (palette.isDark) palette.surface2
                    else lerp(palette.surface2, palette.accent, 0.12f)
                )
                .border(1.dp, palette.ink.copy(alpha = 0.12f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            BounzeMascotCanvas(
                mood = mood,
                accentColor = palette.accent,
                secondaryColor = palette.accent2,
                beatPulse = if (isCelebrating) 0.85f else 0.28f,
                energy = if (isCelebrating) 0.92f else 0.48f,
                choreoSeed = matchedPairs + comboStreak,
                modifier = Modifier.size(48.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (mood) {
                        BounzyMood.CELEBRATE -> "BOUNZY // PARTY MATCH!"
                        BounzyMood.EXCITED_JUMP -> "BOUNZY // HOT STREAK!"
                        BounzyMood.SEARCH_DETECTIVE -> "BOUNZY // DETECTIVE"
                        else -> "BOUNZY // STUDIO HOST"
                    },
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 9.5.sp,
                    letterSpacing = 0.9.sp,
                    color = accentReadable,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
                Text(
                    text = "$matchedPairs / $totalPairs",
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 10.5.sp,
                    color = palette.ink
                )
            }

            Text(
                text = statusText,
                fontFamily = tokens.bodyFont,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                color = palette.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            // Vinyl Pip Progress Track
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (i in 0 until totalPairs) {
                    val lit = i < matchedPairs
                    val pipColor by animateColorAsState(
                        targetValue = if (lit) palette.accent else palette.ink.copy(alpha = 0.14f),
                        animationSpec = tween(240),
                        label = "pair_pip_$i"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(pipColor)
                    )
                }
            }
        }
    }
}

@Composable
private fun CoverFlipSleeveTile(
    card: CoverFlipCardModel,
    forceFaceUp: Boolean,
    compactMode: Boolean,
    tokens: OrngThemeTokens,
    cameraDistancePx: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = tokens.palette
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val showFrontTarget = card.isFaceUp || card.isMatched || forceFaceUp
    val rotationY by animateFloatAsState(
        targetValue = if (showFrontTarget) 180f else 0f,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = 300f
        ),
        label = "card_flip_rot_${card.uid}"
    )

    // Subtle lift scale mid-flip + press feedback
    val flipMidFactor = sin((rotationY / 180f) * PI).toFloat().coerceIn(0f, 1f)
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !showFrontTarget) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 420f),
        label = "card_press_${card.uid}"
    )
    val matchPulse = remember { Animatable(1f) }
    LaunchedEffect(card.isMatched) {
        if (card.isMatched) {
            matchPulse.snapTo(1.08f)
            matchPulse.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 340f))
        }
    }

    // Mismatch horizontal wobble shake
    val shakeOffsetX = remember { Animatable(0f) }
    LaunchedEffect(card.mismatchNonce) {
        if (card.mismatchNonce > 0) {
            val shakes = listOf(-8f, 8f, -6f, 6f, -3f, 0f)
            for (target in shakes) {
                shakeOffsetX.animateTo(target, tween(42, easing = LinearEasing))
            }
        }
    }

    val isShowingFront = rotationY >= 90f
    val tileShape = RoundedCornerShape(if (compactMode) 11.dp else 14.dp)

    // Holographic sheen sweep on matched cards
    val inf = rememberInfiniteTransition(label = "card_sheen_${card.uid}")
    val sheenProgress by inf.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sheen_sweep"
    )

    Box(
        modifier = modifier
            .offset(x = shakeOffsetX.value.dp)
            .graphicsLayer {
                this.rotationY = rotationY
                cameraDistance = cameraDistancePx
                val combinedScale = (pressScale * matchPulse.value) + (flipMidFactor * 0.055f)
                scaleX = combinedScale
                scaleY = combinedScale
            }
            .clip(tileShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = !card.isMatched && !card.isFaceUp && !forceFaceUp,
                onClick = onClick
            )
    ) {
        if (!isShowingFront) {
            // CARD BACK: Pressed Vinyl Jacket Back
            CoverFlipCardBackFace(
                tokens = tokens,
                compactMode = compactMode,
                cardIndexSeed = abs(card.uid.hashCode())
            )
        } else {
            // CARD FRONT: Counter-rotated 180° so art & text read properly
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { this.rotationY = 180f }
            ) {
                CoverFlipCardFrontFace(
                    card = card,
                    compactMode = compactMode,
                    tokens = tokens,
                    sheenProgress = if (card.isMatched) sheenProgress else -1f
                )
            }
        }
    }
}

@Composable
private fun CoverFlipCardBackFace(
    tokens: OrngThemeTokens,
    compactMode: Boolean,
    cardIndexSeed: Int
) {
    val palette = tokens.palette
    val backSurface = if (palette.isDark) Color(0xFF171A26) else Color(0xFF1E2233)
    val rimColor = palette.accent.copy(alpha = 0.55f)
    val subtleRing = Color(0xFFFFFFFF).copy(alpha = 0.09f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backSurface)
            .border(
                width = 1.25.dp,
                color = palette.ink.copy(alpha = if (palette.isDark) 0.22f else 0.18f),
                shape = RoundedCornerShape(if (compactMode) 11.dp else 14.dp)
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val center = Offset(w * 0.5f, h * 0.5f)

            // Diagonal woven sleeve sheen
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFFFFFF).copy(alpha = 0.07f),
                        Color.Transparent,
                        palette.accent.copy(alpha = 0.08f)
                    ),
                    start = Offset.Zero,
                    end = Offset(w, h)
                )
            )

            // Corner studio registration ticks
            val pad = w * 0.10f
            val tickLen = w * 0.11f
            val tickStroke = 1.2.dp.toPx()
            val tickColor = Color(0xFFFFFFFF).copy(alpha = 0.26f)
            // Top-left
            drawLine(tickColor, Offset(pad, pad), Offset(pad + tickLen, pad), tickStroke)
            drawLine(tickColor, Offset(pad, pad), Offset(pad, pad + tickLen), tickStroke)
            // Bottom-right
            drawLine(tickColor, Offset(w - pad, h - pad), Offset(w - pad - tickLen, h - pad), tickStroke)
            drawLine(tickColor, Offset(w - pad, h - pad), Offset(w - pad, h - pad - tickLen), tickStroke)

            // Concentric vinyl lathe grooves
            val maxR = min(w, h) * 0.37f
            for (step in 1..4) {
                val r = maxR * (step / 4f)
                drawCircle(
                    color = if (step == 4) rimColor else subtleRing,
                    radius = r,
                    center = center,
                    style = Stroke(width = if (step == 4) 1.4.dp.toPx() else 0.85.dp.toPx())
                )
            }

            // Center label disc & spindle hole
            drawCircle(
                color = palette.accent.copy(alpha = 0.92f),
                radius = maxR * 0.38f,
                center = center
            )
            drawCircle(
                color = backSurface,
                radius = maxR * 0.12f,
                center = center
            )

            // Tiny corner accent dot keyed by seed
            val cornerOffset = if (cardIndexSeed % 2 == 0) {
                Offset(w - pad * 1.1f, pad * 1.1f)
            } else {
                Offset(pad * 1.1f, h - pad * 1.1f)
            }
            drawCircle(
                color = palette.accent2.copy(alpha = 0.78f),
                radius = 2.2.dp.toPx(),
                center = cornerOffset
            )
        }
    }
}

@Composable
private fun CoverFlipCardFrontFace(
    card: CoverFlipCardModel,
    compactMode: Boolean,
    tokens: OrngThemeTokens,
    sheenProgress: Float
) {
    val palette = tokens.palette
    val tileRadius = if (compactMode) 11.dp else 14.dp
    val borderColor = if (card.isMatched) palette.accent else Color(0xFFFFFFFF).copy(alpha = 0.28f)
    val borderWidth = if (card.isMatched) 2.2.dp else 1.2.dp
    val badgeInk = remember(palette.accent) { readableInkOn(palette.accent) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(card.primaryColor)
            .border(borderWidth, borderColor, RoundedCornerShape(tileRadius))
    ) {
        // Layer 1: Bespoke Geometric Vinyl Sleeve Fallback (always beneath AsyncImage so there's zero blank flash)
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawGeometricVinylSleeveArtwork(
                style = card.sleeveStyle,
                primary = card.primaryColor,
                accent = card.accentColor
            )
        }

        // Layer 2: Real Album Artwork when available
        if (!card.artUri.isNullOrBlank()) {
            AsyncImage(
                model = card.artUri,
                contentDescription = "${card.album} by ${card.artist}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Layer 3: Physical Vinyl Jacket Spine Crease + Specular Highlight + Matched Holographic Sheen
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Subtle left cardboard spine highlight
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFFFFFFFF).copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    startX = 0f,
                    endX = w * 0.14f
                )
            )
            // Subtle circular record ring wear imprint on sleeve
            drawCircle(
                color = Color(0xFFFFFFFF).copy(alpha = 0.09f),
                radius = min(w, h) * 0.44f,
                center = Offset(w * 0.5f, h * 0.48f),
                style = Stroke(width = 1.dp.toPx())
            )

            // Holographic sheen sweep on matched cards
            if (sheenProgress in -0.35f..1.45f) {
                val sx = sheenProgress * w
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFFFFFFFF).copy(alpha = 0.34f),
                            palette.accent.copy(alpha = 0.26f),
                            Color.Transparent
                        ),
                        start = Offset(sx - w * 0.35f, 0f),
                        end = Offset(sx + w * 0.15f, h)
                    )
                )
            }
        }

        // Layer 4: Bottom High-Contrast Editorial Scrim with Album & Artist
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFF090A0F).copy(alpha = 0.78f),
                            Color(0xFF07080C).copy(alpha = 0.94f)
                        )
                    )
                )
                .padding(horizontal = if (compactMode) 5.dp else 7.dp, vertical = if (compactMode) 4.dp else 5.dp)
        ) {
            Column {
                Text(
                    text = card.album,
                    fontFamily = tokens.bodyFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (compactMode) 8.5.sp else 10.sp,
                    lineHeight = if (compactMode) 10.sp else 12.sp,
                    color = Color(0xFFFAFBFD),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
                Text(
                    text = card.artist,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Medium,
                    fontSize = if (compactMode) 7.sp else 8.sp,
                    color = Color(0xFFD6DCE8),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }
        }

        // Layer 5: Top-left pressing catalog micro-pill (non-compact) or matched checkmark seal
        if (card.isMatched) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(if (compactMode) 4.dp else 6.dp)
                    .size(if (compactMode) 18.dp else 21.dp)
                    .clip(CircleShape)
                    .background(palette.accent)
                    .border(1.dp, badgeInk.copy(alpha = 0.25f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Matched",
                    tint = badgeInk,
                    modifier = Modifier.size(if (compactMode) 11.dp else 13.dp)
                )
            }
        } else if (!compactMode && card.artUri.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(5.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color(0xFF0A0B10).copy(alpha = 0.70f))
                    .padding(horizontal = 4.dp, vertical = 1.5.dp)
            ) {
                Text(
                    text = card.catalogCode,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 7.sp,
                    color = Color(0xFFF4F6FA)
                )
            }
        }
    }
}

private fun DrawScope.drawGeometricVinylSleeveArtwork(
    style: GeometricSleeveStyle,
    primary: Color,
    accent: Color
) {
    val w = size.width
    val h = size.height
    val deep = lerp(primary, Color(0xFF07080D), 0.42f)
    val lightAccent = lerp(accent, Color(0xFFFFFFFF), 0.22f)

    // Base rich gradient background
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(primary, deep),
            start = Offset.Zero,
            end = Offset(w, h)
        )
    )

    when (style) {
        GeometricSleeveStyle.CONCENTRIC_VINYL -> {
            val center = Offset(w * 0.56f, h * 0.42f)
            val maxR = min(w, h) * 0.46f
            drawCircle(color = Color(0xFF101219), radius = maxR, center = center)
            for (i in 1..6) {
                drawCircle(
                    color = Color(0xFFFFFFFF).copy(alpha = 0.14f),
                    radius = maxR * (i / 6f),
                    center = center,
                    style = Stroke(width = 0.9.dp.toPx())
                )
            }
            drawCircle(color = accent, radius = maxR * 0.36f, center = center)
            drawCircle(color = deep, radius = maxR * 0.10f, center = center)
            // Sleeve diagonal sash
            drawLine(
                color = lightAccent.copy(alpha = 0.7f),
                start = Offset(0f, h * 0.22f),
                end = Offset(w * 0.42f, 0f),
                strokeWidth = 4.dp.toPx()
            )
        }

        GeometricSleeveStyle.BAUHAUS_COMPOSITION -> {
            drawRect(
                color = accent,
                topLeft = Offset(w * 0.10f, h * 0.10f),
                size = Size(w * 0.42f, h * 0.42f)
            )
            drawCircle(
                color = Color(0xFFF6F4EE),
                radius = w * 0.26f,
                center = Offset(w * 0.68f, h * 0.44f)
            )
            val tri = Path().apply {
                moveTo(w * 0.12f, h * 0.78f)
                lineTo(w * 0.52f, h * 0.34f)
                lineTo(w * 0.66f, h * 0.78f)
                close()
            }
            drawPath(tri, color = deep.copy(alpha = 0.85f))
            drawLine(
                color = lightAccent,
                start = Offset(w * 0.10f, h * 0.66f),
                end = Offset(w * 0.90f, h * 0.66f),
                strokeWidth = 2.5.dp.toPx()
            )
        }

        GeometricSleeveStyle.SWISS_TYPO_GRID -> {
            val cols = 4
            val cellW = w / cols
            for (r in 0..3) {
                for (c in 0 until cols) {
                    val x = c * cellW
                    val y = r * cellW
                    if ((r + c) % 2 == 0) {
                        drawRect(
                            color = accent.copy(alpha = if (r == 1) 0.92f else 0.26f),
                            topLeft = Offset(x + 2f, y + 2f),
                            size = Size(cellW - 4f, cellW - 4f)
                        )
                    } else {
                        drawCircle(
                            color = Color(0xFFFFFFFF).copy(alpha = 0.18f),
                            radius = cellW * 0.34f,
                            center = Offset(x + cellW * 0.5f, y + cellW * 0.5f)
                        )
                    }
                }
            }
        }

        GeometricSleeveStyle.PRISM_SUNBURST -> {
            val origin = Offset(w * 0.5f, h * 0.45f)
            val rayCount = 12
            for (i in 0 until rayCount) {
                val angleA = (i * (360f / rayCount)) * (PI / 180.0)
                val angleB = ((i + 0.45f) * (360f / rayCount)) * (PI / 180.0)
                val r = max(w, h) * 0.85f
                val ray = Path().apply {
                    moveTo(origin.x, origin.y)
                    lineTo(origin.x + (cos(angleA) * r).toFloat(), origin.y + (sin(angleA) * r).toFloat())
                    lineTo(origin.x + (cos(angleB) * r).toFloat(), origin.y + (sin(angleB) * r).toFloat())
                    close()
                }
                drawPath(
                    ray,
                    color = if (i % 2 == 0) accent.copy(alpha = 0.42f) else Color(0xFFFFFFFF).copy(alpha = 0.14f)
                )
            }
            drawCircle(color = accent, radius = w * 0.18f, center = origin)
            drawCircle(color = deep, radius = w * 0.08f, center = origin)
        }

        GeometricSleeveStyle.REEL_TAPE_DUO -> {
            val leftReel = Offset(w * 0.30f, h * 0.40f)
            val rightReel = Offset(w * 0.70f, h * 0.40f)
            val reelR = w * 0.21f
            // Tape bridge line
            drawLine(
                color = accent,
                start = Offset(leftReel.x, leftReel.y + reelR * 0.85f),
                end = Offset(rightReel.x, rightReel.y + reelR * 0.85f),
                strokeWidth = 2.5.dp.toPx()
            )
            listOf(leftReel, rightReel).forEach { c ->
                drawCircle(color = Color(0xFF10131C), radius = reelR, center = c)
                drawCircle(color = accent, radius = reelR, center = c, style = Stroke(width = 1.6.dp.toPx()))
                for (spoke in 0..2) {
                    val ang = (spoke * 120f + 18f) * (PI / 180.0)
                    drawLine(
                        color = Color(0xFFF5F7FB).copy(alpha = 0.75f),
                        start = c,
                        end = Offset(
                            c.x + (cos(ang) * reelR * 0.78f).toFloat(),
                            c.y + (sin(ang) * reelR * 0.78f).toFloat()
                        ),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                drawCircle(color = accent, radius = reelR * 0.26f, center = c)
            }
        }

        GeometricSleeveStyle.SONIC_WAVEFORM_MONO -> {
            val bars = 11
            val padX = w * 0.12f
            val usableW = w - padX * 2f
            val barStep = usableW / bars
            val midY = h * 0.44f
            for (i in 0 until bars) {
                val norm = abs(sin((i + 1) * 0.78f))
                val barH = (h * 0.12f) + (h * 0.42f * norm)
                val x = padX + i * barStep + barStep * 0.2f
                drawRoundRect(
                    color = if (i % 2 == 0) accent else Color(0xFFFFFFFF).copy(alpha = 0.82f),
                    topLeft = Offset(x, midY - barH * 0.5f),
                    size = Size(barStep * 0.6f, barH),
                    cornerRadius = CornerRadius(barStep * 0.3f, barStep * 0.3f)
                )
            }
        }

        GeometricSleeveStyle.ORBITAL_RINGS -> {
            val center = Offset(w * 0.5f, h * 0.43f)
            for (i in 0..2) {
                rotate(degrees = i * 52f - 26f, pivot = center) {
                    drawOval(
                        color = if (i == 0) accent else Color(0xFFFFFFFF).copy(alpha = 0.52f),
                        topLeft = Offset(center.x - w * 0.38f, center.y - h * 0.15f),
                        size = Size(w * 0.76f, h * 0.30f),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }
            drawCircle(color = lightAccent, radius = w * 0.11f, center = center)
        }

        GeometricSleeveStyle.OPTICAL_CHECKER -> {
            val rows = 6
            val cols = 6
            val cw = w / cols
            val ch = h / rows
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    if ((r + c) % 2 == 0) {
                        val wave = sin((r + c) * 0.6f)
                        drawRect(
                            color = if (wave > 0f) accent.copy(alpha = 0.55f) else Color(0xFFFFFFFF).copy(alpha = 0.15f),
                            topLeft = Offset(c * cw, r * ch),
                            size = Size(cw, ch)
                        )
                    }
                }
            }
            drawCircle(
                color = deep,
                radius = w * 0.24f,
                center = Offset(w * 0.5f, h * 0.44f)
            )
            drawCircle(
                color = accent,
                radius = w * 0.24f,
                center = Offset(w * 0.5f, h * 0.44f),
                style = Stroke(width = 2.4.dp.toPx())
            )
        }
    }
}

@Composable
private fun CoverFlipVictoryScorecard(
    tokens: OrngThemeTokens,
    breakdown: CoverFlipScoreBreakdown,
    movesCount: Int,
    maxCombo: Int,
    elapsedMs: Long,
    gridMode: CoverFlipGridMode,
    accentReadable: Color,
    onAccentInk: Color,
    onPlayAgain: () -> Unit,
    onSwitchGridAndPlay: () -> Unit
) {
    val palette = tokens.palette
    val cardBg = if (palette.isDark) {
        lerp(palette.surface, palette.accent, 0.10f)
    } else {
        lerp(palette.surface, palette.accent, 0.14f)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(cardBg)
            .border(1.75.dp, palette.accent, RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Header with Rank Grade Seal & Celebrating Mascot
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(palette.accent)
                        .border(1.5.dp, onAccentInk.copy(alpha = 0.25f), RoundedCornerShape(15.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = breakdown.rankCode,
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 24.sp,
                        color = onAccentInk
                    )
                }

                Column {
                    Text(
                        text = "VICTORY SCORECARD",
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 9.5.sp,
                        letterSpacing = 1.2.sp,
                        color = accentReadable
                    )
                    Text(
                        text = breakdown.rankTitle,
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp,
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                    Text(
                        text = "${formatCommaNumber(breakdown.totalScore)} TOTAL PTS",
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = palette.inkMuted
                    )
                }
            }

            BounzeMascotCanvas(
                mood = BounzyMood.CELEBRATE,
                accentColor = palette.accent,
                secondaryColor = palette.accent2,
                beatPulse = 0.9f,
                energy = 0.95f,
                modifier = Modifier.size(54.dp)
            )
        }

        // 4-Stat Summary Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            CoverFlipVictoryMiniStat("ACCURACY", "${breakdown.accuracyPct}%", tokens, Modifier.weight(1f))
            CoverFlipVictoryMiniStat("MAX COMBO", "${maxCombo.coerceAtLeast(1)}×", tokens, Modifier.weight(1f))
            CoverFlipVictoryMiniStat("MOVES", "$movesCount", tokens, Modifier.weight(1f))
            CoverFlipVictoryMiniStat("CLEAR", formatCoverFlipClock(elapsedMs), tokens, Modifier.weight(1.1f))
        }

        // Score Breakdown Ledger
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(13.dp))
                .background(palette.surface.copy(alpha = 0.92f))
                .border(1.dp, palette.ink.copy(alpha = 0.12f), RoundedCornerShape(13.dp))
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CoverFlipBreakdownRow("Pair Match Base", "+${formatCommaNumber(breakdown.matchPoints)}", tokens, palette.ink)
            CoverFlipBreakdownRow("Combo Streak Bonus", "+${formatCommaNumber(breakdown.comboBonus)}", tokens, accentReadable)
            CoverFlipBreakdownRow("Speed Under Par", "+${formatCommaNumber(breakdown.speedBonus)}", tokens, palette.ink)
            CoverFlipBreakdownRow("Precision Bonus", "+${formatCommaNumber(breakdown.accuracyBonus)}", tokens, palette.ink)
            if (breakdown.peekPenalty > 0) {
                CoverFlipBreakdownRow("Studio Peek Offset", "-${breakdown.peekPenalty}", tokens, palette.inkMuted)
            }
        }

        // Recorded Confirmation Tag
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(palette.surface2)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = accentReadable,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "RECORDED TO COVER FLIP ARCADE LEDGER",
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 9.5.sp,
                letterSpacing = 0.8.sp,
                color = palette.ink
            )
        }

        // Dual Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.accent)
                    .clickable(onClick = onPlayAgain)
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = onAccentInk,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "PLAY AGAIN",
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 11.5.sp,
                        letterSpacing = 0.7.sp,
                        color = onAccentInk
                    )
                }
            }

            val altLabel = if (gridMode == CoverFlipGridMode.STUDIO_3X4) "TRY 4×4 MASTER" else "TRY 3×4 STUDIO"
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.surface)
                    .border(1.2.dp, palette.ink.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                    .clickable(onClick = onSwitchGridAndPlay)
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = altLabel,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    letterSpacing = 0.6.sp,
                    color = palette.ink,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CoverFlipVictoryMiniStat(
    label: String,
    value: String,
    tokens: OrngThemeTokens,
    modifier: Modifier = Modifier
) {
    val palette = tokens.palette
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(palette.surface)
            .border(1.dp, palette.ink.copy(alpha = 0.12f), RoundedCornerShape(11.dp))
            .padding(vertical = 7.dp, horizontal = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            fontFamily = tokens.monoFont,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            letterSpacing = 0.7.sp,
            color = palette.inkMuted,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            fontFamily = tokens.monoFont,
            fontWeight = FontWeight.Black,
            fontSize = 13.sp,
            color = palette.ink,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CoverFlipBreakdownRow(
    label: String,
    value: String,
    tokens: OrngThemeTokens,
    valueColor: Color
) {
    val palette = tokens.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontFamily = tokens.bodyFont,
            fontWeight = FontWeight.Medium,
            fontSize = 11.5.sp,
            color = palette.inkMuted
        )
        Text(
            text = value,
            fontFamily = tokens.monoFont,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 11.5.sp,
            color = valueColor
        )
    }
}

@Composable
private fun CoverFlipMatchedCrateShelf(
    tokens: OrngThemeTokens,
    logs: List<CoverFlipMatchLog>,
    accentReadable: Color
) {
    val palette = tokens.palette
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "MATCHED VINYL CRATE",
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 9.5.sp,
                letterSpacing = 1.1.sp,
                color = palette.inkMuted
            )
            Text(
                text = "${logs.size} COLLECTED",
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 9.5.sp,
                color = accentReadable
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            logs.forEach { entry ->
                Row(
                    modifier = Modifier
                        .widthIn(min = 148.dp, max = 210.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surface)
                        .border(1.dp, palette.ink.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                        .padding(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(entry.primaryColor)
                    ) {
                        if (!entry.artUri.isNullOrBlank()) {
                            AsyncImage(
                                model = entry.artUri,
                                contentDescription = entry.albumTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawCircle(
                                    color = entry.accentColor,
                                    radius = size.minDimension * 0.34f,
                                    center = center
                                )
                                drawCircle(
                                    color = entry.primaryColor,
                                    radius = size.minDimension * 0.12f,
                                    center = center
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.albumTitle,
                            fontFamily = tokens.bodyFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                        Text(
                            text = "+${entry.pointsAwarded} PTS • ${entry.comboCount}×",
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            color = accentReadable,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CoverFlipActionDeck(
    tokens: OrngThemeTokens,
    canPeek: Boolean,
    isPeeking: Boolean,
    onAccentInk: Color,
    accentReadable: Color,
    onPeek: () -> Unit,
    onNewDeal: () -> Unit
) {
    val palette = tokens.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Peek Sleeve Hint Button (once per round)
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(13.dp))
                .background(
                    if (isPeeking) palette.accent.copy(alpha = 0.25f)
                    else palette.surface
                )
                .border(
                    width = 1.1.dp,
                    color = if (canPeek) palette.accent.copy(alpha = 0.65f) else palette.ink.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(13.dp)
                )
                .alpha(if (canPeek || isPeeking) 1f else 0.52f)
                .clickable(enabled = canPeek, onClick = onPeek)
                .padding(vertical = 11.dp, horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = if (canPeek || isPeeking) accentReadable else palette.inkMuted,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = when {
                        isPeeking -> "INSPECTING..."
                        canPeek -> "PEEK SLEEVES (1×)"
                        else -> "PEEK USED"
                    },
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 10.5.sp,
                    letterSpacing = 0.6.sp,
                    color = if (canPeek || isPeeking) palette.ink else palette.inkMuted,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // New Deal / Reshuffle Button
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(13.dp))
                .background(palette.accent)
                .clickable(onClick = onNewDeal)
                .padding(vertical = 11.dp, horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    tint = onAccentInk,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "NEW DEAL",
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp,
                    letterSpacing = 0.8.sp,
                    color = onAccentInk,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}


// =================================================================================================
// PART 2: BOUNZE EDITORIAL ALBUM CREDITS DOSSIER CARD (~650+ LINES)
// =================================================================================================

private enum class DossierCreditFilter(val label: String) {
    ALL("ALL"),
    CREATIVE("CREATIVE"),
    ENGINEERING("ENGINEERING"),
    RELEASE("PRESSING")
}

private enum class CodecQualityTier(val badgeLabel: String) {
    HI_RES_MASTER("HI-RES MASTER"),
    SPATIAL_ATMOS("SPATIAL ATMOS"),
    LOSSLESS_STUDIO("LOSSLESS"),
    DIGITAL_MASTER("STUDIO DIGITAL")
}

@Immutable
private data class ParsedDossierCodecSpec(
    val formatTag: String,
    val bitDepthTag: String,
    val sampleRateTag: String,
    val bitrateTag: String,
    val tier: CodecQualityTier,
    val rawSummary: String
)

private fun parseDossierCodecSpec(raw: String): ParsedDossierCodecSpec {
    val clean = raw.trim()
    val upper = clean.uppercase()

    val formatTag = when {
        upper.contains("ATMOS") -> "ATMOS"
        upper.contains("DSD") -> "DSD"
        upper.contains("FLAC") -> "FLAC"
        upper.contains("ALAC") -> "ALAC"
        upper.contains("WAV") -> "WAV"
        upper.contains("AIFF") -> "AIFF"
        upper.contains("PCM") -> "PCM"
        upper.contains("OPUS") -> "OPUS"
        upper.contains("AAC") || upper.contains("M4A") -> "AAC"
        upper.contains("MP3") -> "MP3"
        upper.isNotBlank() -> upper.split(" ", "•", "|", "/", "-").firstOrNull { it.isNotBlank() }?.take(8) ?: "PCM"
        else -> "FLAC"
    }

    val bitDepthTag = when {
        upper.contains("32-BIT") || upper.contains("32 BIT") || upper.contains("32BIT") -> "32-BIT"
        upper.contains("24-BIT") || upper.contains("24 BIT") || upper.contains("24BIT") -> "24-BIT"
        upper.contains("16-BIT") || upper.contains("16 BIT") || upper.contains("16BIT") -> "16-BIT"
        upper.contains("DSD") -> "1-BIT"
        else -> "24-BIT"
    }

    val sampleRateTag = when {
        upper.contains("384") -> "384 kHz"
        upper.contains("192") -> "192 kHz"
        upper.contains("176.4") -> "176.4 kHz"
        upper.contains("96") -> "96 kHz"
        upper.contains("88.2") -> "88.2 kHz"
        upper.contains("48") -> "48 kHz"
        upper.contains("44.1") -> "44.1 kHz"
        else -> "48 kHz"
    }

    val bitrateMatch = Regex("(\\d{2,5})\\s*KBPS", RegexOption.IGNORE_CASE).find(clean)
    val bitrateTag = bitrateMatch?.groupValues?.getOrNull(1)?.let { "$it kbps" }
        ?: when (formatTag) {
            "FLAC", "ALAC" -> "1,411+ kbps"
            "WAV", "AIFF", "PCM" -> "2,304 kbps"
            "DSD" -> "5,644 kbps"
            else -> "320 kbps"
        }

    val tier = when {
        upper.contains("ATMOS") || upper.contains("SPATIAL") -> CodecQualityTier.SPATIAL_ATMOS
        upper.contains("HI-RES") || upper.contains("HIRES") || upper.contains("DSD") ||
            upper.contains("24-BIT") || upper.contains("24 BIT") || upper.contains("32-BIT") ||
            upper.contains("96") || upper.contains("192") || upper.contains("88.2") -> CodecQualityTier.HI_RES_MASTER
        formatTag in setOf("FLAC", "ALAC", "WAV", "AIFF", "PCM") || upper.contains("LOSSLESS") -> CodecQualityTier.LOSSLESS_STUDIO
        else -> CodecQualityTier.DIGITAL_MASTER
    }

    return ParsedDossierCodecSpec(
        formatTag = formatTag,
        bitDepthTag = bitDepthTag,
        sampleRateTag = sampleRateTag,
        bitrateTag = bitrateTag,
        tier = tier,
        rawSummary = clean.ifBlank { "$formatTag • $bitDepthTag / $sampleRateTag" }
    )
}

private fun parseCreditNamesList(raw: String): List<String> {
    if (raw.isBlank()) return emptyList()
    return raw.split(",", ";", "•", "|", "\n")
        .map { it.trim() }
        .filter { it.isNotBlank() && !it.equals("unknown", ignoreCase = true) && it != "-" }
        .distinct()
}

private fun buildPressingMatrixCode(
    albumTitle: String,
    artistName: String,
    releaseDate: String
): String {
    val yearDigits = Regex("(19|20)\\d{2}").find(releaseDate)?.value?.takeLast(2) ?: "26"
    val hashVal = abs((albumTitle.trim() + "::" + artistName.trim()).hashCode())
    val lot = 100 + (hashVal % 899)
    val side = if (hashVal % 2 == 0) "A1" else "B1"
    return "BNZ-$yearDigits-$side-$lot"
}

private fun formatFullCreditsClipboardBlock(
    albumTitle: String,
    artistName: String,
    releaseDate: String,
    recordLabel: String,
    composers: String,
    producers: String,
    lyricists: String,
    engineers: String,
    codecSpec: String,
    copyright: String,
    matrixCode: String
): String = buildString {
    appendLine("══════════════════════════════════")
    appendLine("STUDIO LINER NOTES & MASTERING DOSSIER")
    appendLine("══════════════════════════════════")
    appendLine("Album: ${albumTitle.ifBlank { "Untitled Release" }}")
    appendLine("Artist: ${artistName.ifBlank { "Unknown Artist" }}")
    if (releaseDate.isNotBlank()) appendLine("Release Date: $releaseDate")
    if (recordLabel.isNotBlank()) appendLine("Record Label: $recordLabel")
    appendLine("Pressing Matrix: $matrixCode")
    if (codecSpec.isNotBlank()) appendLine("Audio Master Spec: $codecSpec")
    appendLine("──────────────────────────────────")
    if (producers.isNotBlank()) appendLine("Producers: $producers")
    if (composers.isNotBlank()) appendLine("Composers: $composers")
    if (lyricists.isNotBlank()) appendLine("Lyricists: $lyricists")
    if (engineers.isNotBlank()) appendLine("Mastering & Engineers: $engineers")
    if (copyright.isNotBlank()) {
        appendLine("──────────────────────────────────")
        appendLine(copyright)
    }
}

private fun copyTextToAndroidClipboard(context: Context, label: String, text: String): Boolean {
    return try {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
        clipboard != null
    } catch (_: Throwable) {
        false
    }
}

@Composable
fun BounzeEditorialAlbumCreditsDossierCard(
    albumTitle: String,
    artistName: String,
    releaseDate: String,
    recordLabel: String,
    composers: String,
    producers: String,
    lyricists: String,
    engineers: String,
    codecSpec: String,
    copyright: String,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val palette = tokens.palette
    val view = LocalView.current
    val context = LocalContext.current

    var isExpanded by remember { mutableStateOf(false) }
    var activeFilter by remember { mutableStateOf(DossierCreditFilter.ALL) }
    var copiedFeedbackActive by remember { mutableStateOf(false) }

    val parsedSpec = remember(codecSpec) { parseDossierCodecSpec(codecSpec) }
    val matrixCode = remember(albumTitle, artistName, releaseDate) {
        buildPressingMatrixCode(albumTitle, artistName, releaseDate)
    }

    val producerList = remember(producers) { parseCreditNamesList(producers) }
    val composerList = remember(composers) { parseCreditNamesList(composers) }
    val lyricistList = remember(lyricists) { parseCreditNamesList(lyricists) }
    val engineerList = remember(engineers) { parseCreditNamesList(engineers) }

    val totalPersonnelCount = remember(producerList, composerList, lyricistList, engineerList) {
        (producerList + composerList + lyricistList + engineerList).distinct().size
    }

    val safeAlbumTitle = albumTitle.trim().ifBlank { "Studio Release" }
    val safeArtistName = artistName.trim().ifBlank { "Recording Artist" }
    val safeReleaseDate = releaseDate.trim().ifBlank { "Archival Edition" }
    val safeRecordLabel = recordLabel.trim().ifBlank { "Independent Pressing" }
    val safeCopyright = remember(copyright, safeReleaseDate, safeRecordLabel) {
        val raw = copyright.trim()
        when {
            raw.isBlank() -> "℗ © $safeReleaseDate $safeRecordLabel. All Rights Reserved."
            raw.startsWith("©") || raw.startsWith("℗") || raw.startsWith("(P)") || raw.startsWith("(C)") -> raw
            else -> "℗ © $raw"
        }
    }

    LaunchedEffect(copiedFeedbackActive) {
        if (copiedFeedbackActive) {
            delay(2200L)
            copiedFeedbackActive = false
        }
    }

    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
        label = "dossier_chevron_rot"
    )

    val cardSurface = palette.surface
    val cardSubSurface = palette.surface2
    val borderHairline = if (palette.isDark) {
        palette.ink.copy(alpha = 0.16f)
    } else {
        palette.ink.copy(alpha = 0.13f)
    }
    val accentReadable = remember(palette.accent, cardSurface, palette.isDark) {
        readableAccentOn(palette.accent, cardSurface, palette.isDark)
    }
    val onAccentInk = remember(palette.accent) { readableInkOn(palette.accent) }

    // Tier badge colors with verified high contrast on both light & dark modes
    val (tierBadgeBg, tierBadgeFg) = remember(parsedSpec.tier, palette.isDark, palette.accent) {
        when (parsedSpec.tier) {
            CodecQualityTier.HI_RES_MASTER -> {
                if (palette.isDark) Color(0xFF3A2E10) to Color(0xFFFFD86B)
                else Color(0xFFFFF1C7) to Color(0xFF6B4700)
            }
            CodecQualityTier.SPATIAL_ATMOS -> {
                if (palette.isDark) Color(0xFF0E2C3E) to Color(0xFF7BE3FF)
                else Color(0xFFD9F4FF) to Color(0xFF004C6D)
            }
            CodecQualityTier.LOSSLESS_STUDIO -> {
                if (palette.isDark) Color(0xFF103425) to Color(0xFF7CF2B8)
                else Color(0xFFD8FAE8) to Color(0xFF0A5233)
            }
            CodecQualityTier.DIGITAL_MASTER -> {
                if (palette.isDark) Color(0xFF232736) to Color(0xFFD5DCF0)
                else Color(0xFFE9ECF5) to Color(0xFF252A3C)
            }
        }
    }

    val dossierShape = RoundedCornerShape(22.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(dossierShape)
            .background(cardSurface)
            .border(1.15.dp, borderHairline, dossierShape)
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
    ) {
        // Editorial Top Accent Ribbon
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
        ) {
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(palette.accent, palette.accent2, palette.accent.copy(alpha = 0.3f))
                )
            )
        }

        // Collapsible Header Area (always visible, 1-tap toggle)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    performStudioCoverHaptic(view, StudioCoverHapticKind.LIGHT_TICK)
                    isExpanded = !isExpanded
                }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Miniature Pressing Vinyl Colophon Emblem
                DossierVinylEmblemCanvas(
                    accent = palette.accent,
                    ink = palette.ink,
                    isDark = palette.isDark,
                    spinning = isExpanded,
                    modifier = Modifier.size(46.dp)
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "STUDIO LINER NOTES // DOSSIER",
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                        letterSpacing = 1.25.sp,
                        color = accentReadable,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = safeAlbumTitle,
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 17.sp,
                        lineHeight = 20.sp,
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                    Text(
                        text = "$safeArtistName  •  $safeReleaseDate",
                        fontFamily = tokens.bodyFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        color = palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }

                // Expand / Collapse Tactile Pill
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(cardSubSurface)
                        .border(1.dp, borderHairline, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    DossierChevronGlyphCanvas(
                        tint = palette.ink,
                        rotationDeg = chevronRotation,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Collapsed Quick Spec Strip (Hi-Res Badge + Label + Personnel Count)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                // Hi-Res / Lossless / Atmos Micro-Badge
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(tierBadgeBg)
                        .border(0.9.dp, tierBadgeFg.copy(alpha = 0.35f), RoundedCornerShape(7.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = tierBadgeFg,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = "${parsedSpec.formatTag} • ${parsedSpec.bitDepthTag}",
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.7.sp,
                        color = tierBadgeFg,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Record Label Pill
                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clip(RoundedCornerShape(7.dp))
                        .background(cardSubSurface)
                        .border(0.8.dp, borderHairline, RoundedCornerShape(7.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = safeRecordLabel,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 9.5.sp,
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                Text(
                    text = if (isExpanded) "COLLAPSE" else if (totalPersonnelCount > 0) "$totalPersonnelCount CREDITS" else "INSPECT",
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.5.sp,
                    letterSpacing = 0.9.sp,
                    color = accentReadable
                )
            }
        }

        // Expanded Studio Mastering & Personnel Ledger
        if (isExpanded) {
            // Hairline Editorial Rule
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(borderHairline)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Filter Tabs for Scanning Liner Notes
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DossierCreditFilter.entries.forEach { tab ->
                        val selected = tab == activeFilter
                        val tabBg by animateColorAsState(
                            targetValue = if (selected) palette.accent else cardSubSurface,
                            animationSpec = tween(180),
                            label = "dossier_tab_bg"
                        )
                        val tabFg = if (selected) onAccentInk else palette.inkMuted

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(tabBg)
                                .border(
                                    width = 0.9.dp,
                                    color = if (selected) palette.accent else borderHairline,
                                    shape = RoundedCornerShape(9.dp)
                                )
                                .clickable {
                                    performStudioCoverHaptic(view, StudioCoverHapticKind.LIGHT_TICK)
                                    activeFilter = tab
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = tab.label,
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 9.5.sp,
                                letterSpacing = 0.8.sp,
                                color = tabFg
                            )
                        }
                    }
                }

                // Two-Column Typographic Credits Ledger
                val showCreative = activeFilter == DossierCreditFilter.ALL || activeFilter == DossierCreditFilter.CREATIVE
                val showEngineering = activeFilter == DossierCreditFilter.ALL || activeFilter == DossierCreditFilter.ENGINEERING
                val showRelease = activeFilter == DossierCreditFilter.ALL || activeFilter == DossierCreditFilter.RELEASE

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(15.dp))
                        .background(cardSubSurface.copy(alpha = 0.65f))
                        .border(1.dp, borderHairline, RoundedCornerShape(15.dp))
                ) {
                    if (showCreative) {
                        DossierTwoColumnLedgerRow(
                            leftLabel = "PRODUCERS",
                            leftItems = producerList,
                            leftFallback = "Executive Studio Team",
                            rightLabel = "COMPOSERS",
                            rightItems = composerList,
                            rightFallback = safeArtistName,
                            tokens = tokens,
                            accentReadable = accentReadable,
                            dividerColor = borderHairline
                        )
                    }

                    if (showCreative && showEngineering) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(borderHairline)
                        )
                    }

                    if (showEngineering || showCreative) {
                        DossierTwoColumnLedgerRow(
                            leftLabel = "LYRICISTS",
                            leftItems = lyricistList,
                            leftFallback = if (showCreative) safeArtistName else "Instrumental / Unlisted",
                            rightLabel = "MASTERING ENGINEERS",
                            rightItems = engineerList,
                            rightFallback = "Archival Mastering Suite",
                            tokens = tokens,
                            accentReadable = accentReadable,
                            dividerColor = borderHairline
                        )
                    }

                    if ((showCreative || showEngineering) && showRelease) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(borderHairline)
                        )
                    }

                    if (showRelease) {
                        DossierTwoColumnLedgerRow(
                            leftLabel = "RECORD LABEL",
                            leftItems = listOf(safeRecordLabel),
                            leftFallback = "Independent Pressing",
                            rightLabel = "RELEASE DATE",
                            rightItems = listOf(safeReleaseDate),
                            rightFallback = "Archival Issue",
                            tokens = tokens,
                            accentReadable = accentReadable,
                            dividerColor = borderHairline
                        )
                    }
                }

                // Hi-Res Codec & Mastering Signal-Path Console
                DossierMasteringSignalCard(
                    tokens = tokens,
                    parsedSpec = parsedSpec,
                    tierBadgeBg = tierBadgeBg,
                    tierBadgeFg = tierBadgeFg,
                    accentReadable = accentReadable,
                    borderHairline = borderHairline
                )

                // Archival Vinyl Pressing Colophon Graphic
                DossierVinylColophonPlate(
                    tokens = tokens,
                    matrixCode = matrixCode,
                    albumTitle = safeAlbumTitle,
                    recordLabel = safeRecordLabel,
                    accentReadable = accentReadable,
                    borderHairline = borderHairline
                )

                // Copyright Block + 1-Tap Copy Credits Action
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = safeCopyright,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.sp,
                        lineHeight = 14.sp,
                        color = palette.inkMuted
                    )

                    val copyBtnBg by animateColorAsState(
                        targetValue = if (copiedFeedbackActive) palette.accent else cardSubSurface,
                        animationSpec = tween(220),
                        label = "copy_credits_bg"
                    )
                    val copyBtnBorder by animateColorAsState(
                        targetValue = if (copiedFeedbackActive) palette.accent else palette.ink.copy(alpha = 0.2f),
                        animationSpec = tween(220),
                        label = "copy_credits_border"
                    )
                    val copyBtnFg = if (copiedFeedbackActive) onAccentInk else palette.ink

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(13.dp))
                            .background(copyBtnBg)
                            .border(1.15.dp, copyBtnBorder, RoundedCornerShape(13.dp))
                            .clickable {
                                val textBlock = formatFullCreditsClipboardBlock(
                                    albumTitle = safeAlbumTitle,
                                    artistName = safeArtistName,
                                    releaseDate = safeReleaseDate,
                                    recordLabel = safeRecordLabel,
                                    composers = composers,
                                    producers = producers,
                                    lyricists = lyricists,
                                    engineers = engineers,
                                    codecSpec = parsedSpec.rawSummary,
                                    copyright = safeCopyright,
                                    matrixCode = matrixCode
                                )
                                copyTextToAndroidClipboard(context, "BOUNZE! Album Credits", textBlock)
                                performStudioCoverHaptic(view, StudioCoverHapticKind.COPY_SUCCESS)
                                copiedFeedbackActive = true
                            }
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (copiedFeedbackActive) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = copyBtnFg,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            DossierCopyGlyphCanvas(
                                tint = copyBtnFg,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (copiedFeedbackActive) "CREDITS COPIED TO CLIPBOARD" else "COPY FULL CREDITS DOSSIER",
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp,
                            letterSpacing = 0.8.sp,
                            color = copyBtnFg
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DossierTwoColumnLedgerRow(
    leftLabel: String,
    leftItems: List<String>,
    leftFallback: String,
    rightLabel: String,
    rightItems: List<String>,
    rightFallback: String,
    tokens: OrngThemeTokens,
    accentReadable: Color,
    dividerColor: Color
) {
    val palette = tokens.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        DossierLedgerColumnCell(
            header = leftLabel,
            items = leftItems,
            fallback = leftFallback,
            tokens = tokens,
            accentReadable = accentReadable,
            modifier = Modifier.weight(1f)
        )

        Box(
            modifier = Modifier
                .width(1.dp)
                .height(48.dp)
                .align(Alignment.CenterVertically)
                .background(dividerColor)
        )

        DossierLedgerColumnCell(
            header = rightLabel,
            items = rightItems,
            fallback = rightFallback,
            tokens = tokens,
            accentReadable = accentReadable,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun DossierLedgerColumnCell(
    header: String,
    items: List<String>,
    fallback: String,
    tokens: OrngThemeTokens,
    accentReadable: Color,
    modifier: Modifier = Modifier
) {
    val palette = tokens.palette
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = header,
            fontFamily = tokens.monoFont,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 8.5.sp,
            letterSpacing = 1.25.sp,
            color = accentReadable,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
        )

        if (items.isEmpty()) {
            Text(
                text = fallback,
                fontFamily = tokens.bodyFont,
                fontWeight = FontWeight.Normal,
                fontStyle = FontStyle.Italic,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = palette.inkMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        } else {
            items.take(4).forEach { person ->
                Text(
                    text = person,
                    fontFamily = tokens.bodyFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                    color = palette.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (items.size > 4) {
                Text(
                    text = "+${items.size - 4} more",
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.5.sp,
                    color = palette.inkMuted
                )
            }
        }
    }
}

@Composable
private fun DossierMasteringSignalCard(
    tokens: OrngThemeTokens,
    parsedSpec: ParsedDossierCodecSpec,
    tierBadgeBg: Color,
    tierBadgeFg: Color,
    accentReadable: Color,
    borderHairline: Color
) {
    val palette = tokens.palette
    val inf = rememberInfiniteTransition(label = "signal_pulse")
    val pulsePhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "signal_dot_phase"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surface2.copy(alpha = 0.78f))
            .border(1.dp, borderHairline, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "MASTERING AUDIO SPEC",
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 9.5.sp,
                letterSpacing = 1.2.sp,
                color = palette.inkMuted
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(tierBadgeBg)
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = parsedSpec.tier.badgeLabel,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 8.5.sp,
                    letterSpacing = 0.8.sp,
                    color = tierBadgeFg
                )
            }
        }

        // Signal-Chain Micro-Diagram Canvas
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
        ) {
            val cy = size.height * 0.5f
            val startX = 12.dp.toPx()
            val endX = size.width - 12.dp.toPx()
            val span = (endX - startX).coerceAtLeast(1f)

            // Base signal bus line
            drawLine(
                color = palette.ink.copy(alpha = 0.16f),
                start = Offset(startX, cy),
                end = Offset(endX, cy),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Animated travelling signal light
            val travelerX = startX + span * pulsePhase
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, palette.accent, Color.Transparent),
                    startX = (travelerX - 36.dp.toPx()).coerceAtLeast(startX),
                    endX = (travelerX + 36.dp.toPx()).coerceAtMost(endX)
                ),
                start = Offset((travelerX - 36.dp.toPx()).coerceAtLeast(startX), cy),
                end = Offset((travelerX + 36.dp.toPx()).coerceAtMost(endX), cy),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )

            // 4 mastering nodes (SRC -> BUS -> CODEC -> OUT)
            val nodeCount = 4
            for (i in 0 until nodeCount) {
                val nx = startX + span * (i / (nodeCount - 1f))
                val dist = abs(nx - travelerX) / span
                val lit = dist < 0.16f
                drawCircle(
                    color = if (lit) palette.accent else palette.surface,
                    radius = if (lit) 5.5.dp.toPx() else 4.2.dp.toPx(),
                    center = Offset(nx, cy)
                )
                drawCircle(
                    color = if (lit) palette.accent else palette.ink.copy(alpha = 0.4f),
                    radius = if (lit) 5.5.dp.toPx() else 4.2.dp.toPx(),
                    center = Offset(nx, cy),
                    style = Stroke(width = 1.4.dp.toPx())
                )
            }
        }

        // 4 Crisp Technical Readout Pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            DossierSpecMiniCell("CODEC", parsedSpec.formatTag, tokens, accentReadable, Modifier.weight(1f))
            DossierSpecMiniCell("DEPTH", parsedSpec.bitDepthTag, tokens, palette.ink, Modifier.weight(1f))
            DossierSpecMiniCell("RATE", parsedSpec.sampleRateTag, tokens, palette.ink, Modifier.weight(1.05f))
            DossierSpecMiniCell("BITRATE", parsedSpec.bitrateTag, tokens, palette.ink, Modifier.weight(1.15f))
        }
    }
}

@Composable
private fun DossierSpecMiniCell(
    label: String,
    value: String,
    tokens: OrngThemeTokens,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val palette = tokens.palette
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(palette.surface)
            .border(0.8.dp, palette.ink.copy(alpha = 0.10f), RoundedCornerShape(9.dp))
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            fontFamily = tokens.monoFont,
            fontWeight = FontWeight.Bold,
            fontSize = 7.5.sp,
            letterSpacing = 0.8.sp,
            color = palette.inkMuted,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            fontFamily = tokens.monoFont,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 10.sp,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
        )
    }
}

@Composable
private fun DossierVinylColophonPlate(
    tokens: OrngThemeTokens,
    matrixCode: String,
    albumTitle: String,
    recordLabel: String,
    accentReadable: Color,
    borderHairline: Color
) {
    val palette = tokens.palette

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (palette.isDark) Color(0xFF0E1017) else lerp(palette.surface2, palette.bg, 0.4f)
            )
            .border(1.dp, borderHairline, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Intricate Vinyl Pressing & Interlocking Stereo Rings Colophon Graphic
        Canvas(modifier = Modifier.size(60.dp)) {
            val w = size.width
            val h = size.height
            val c = Offset(w * 0.5f, h * 0.5f)
            val outerR = min(w, h) * 0.47f

            // Vinyl disc body
            drawCircle(
                color = if (palette.isDark) Color(0xFF181B25) else Color(0xFF1D202B),
                radius = outerR,
                center = c
            )
            // Micro-grooves
            for (g in 1..5) {
                drawCircle(
                    color = Color(0xFFFFFFFF).copy(alpha = 0.13f),
                    radius = outerR * (0.45f + g * 0.10f),
                    center = c,
                    style = Stroke(width = 0.75.dp.toPx())
                )
            }
            // Specular vinyl light cone
            drawArc(
                color = Color(0xFFFFFFFF).copy(alpha = 0.14f),
                startAngle = -52f,
                sweepAngle = 34f,
                useCenter = true,
                topLeft = Offset(c.x - outerR, c.y - outerR),
                size = Size(outerR * 2f, outerR * 2f)
            )
            drawArc(
                color = Color(0xFFFFFFFF).copy(alpha = 0.10f),
                startAngle = 128f,
                sweepAngle = 34f,
                useCenter = true,
                topLeft = Offset(c.x - outerR, c.y - outerR),
                size = Size(outerR * 2f, outerR * 2f)
            )
            // Pressed center label
            drawCircle(
                color = palette.accent,
                radius = outerR * 0.36f,
                center = c
            )
            drawCircle(
                color = Color(0xFF12141B),
                radius = outerR * 0.10f,
                center = c
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "33⅓ RPM • STEREO PRESSING",
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 8.5.sp,
                    letterSpacing = 1.0.sp,
                    color = accentReadable
                )
                // Interlocking Stereo Rings micro-icon
                Canvas(modifier = Modifier.size(width = 18.dp, height = 10.dp)) {
                    val r = size.height * 0.42f
                    drawCircle(
                        color = palette.ink.copy(alpha = 0.72f),
                        radius = r,
                        center = Offset(size.width * 0.34f, size.height * 0.5f),
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                    drawCircle(
                        color = palette.ink.copy(alpha = 0.72f),
                        radius = r,
                        center = Offset(size.width * 0.66f, size.height * 0.5f),
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                }
            }

            Text(
                text = "MATRIX // $matrixCode",
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black,
                fontSize = 12.sp,
                letterSpacing = 0.9.sp,
                color = palette.ink
            )

            Text(
                text = "Catalogued under $recordLabel — \"$albumTitle\"",
                fontFamily = tokens.bodyFont,
                fontWeight = FontWeight.Normal,
                fontSize = 10.5.sp,
                lineHeight = 14.sp,
                color = palette.inkMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DossierVinylEmblemCanvas(
    accent: Color,
    ink: Color,
    isDark: Boolean,
    spinning: Boolean,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "dossier_vinyl_spin")
    val spinAngle by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "dossier_vinyl_deg"
    )
    val activeDeg = if (spinning) spinAngle else 24f

    Canvas(modifier = modifier) {
        val c = Offset(size.width * 0.5f, size.height * 0.5f)
        val r = size.minDimension * 0.48f
        rotate(degrees = activeDeg, pivot = c) {
            drawCircle(
                color = if (isDark) Color(0xFF171A24) else Color(0xFF1F2330),
                radius = r,
                center = c
            )
            drawCircle(
                color = Color(0xFFFFFFFF).copy(alpha = 0.16f),
                radius = r * 0.80f,
                center = c,
                style = Stroke(width = 0.9.dp.toPx())
            )
            drawCircle(
                color = Color(0xFFFFFFFF).copy(alpha = 0.12f),
                radius = r * 0.62f,
                center = c,
                style = Stroke(width = 0.8.dp.toPx())
            )
            // Sheen wedge so spin is visibly tangible
            drawArc(
                color = Color(0xFFFFFFFF).copy(alpha = 0.18f),
                startAngle = -35f,
                sweepAngle = 42f,
                useCenter = true,
                topLeft = Offset(c.x - r, c.y - r),
                size = Size(r * 2f, r * 2f)
            )
            drawCircle(color = accent, radius = r * 0.36f, center = c)
            drawCircle(color = Color(0xFF141620), radius = r * 0.11f, center = c)
        }
        drawCircle(
            color = ink.copy(alpha = 0.18f),
            radius = r,
            center = c,
            style = Stroke(width = 1.dp.toPx())
        )
    }
}

@Composable
private fun DossierChevronGlyphCanvas(
    tint: Color,
    rotationDeg: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        rotate(degrees = rotationDeg, pivot = Offset(w * 0.5f, h * 0.5f)) {
            val path = Path().apply {
                moveTo(w * 0.22f, h * 0.36f)
                lineTo(w * 0.50f, h * 0.66f)
                lineTo(w * 0.78f, h * 0.36f)
            }
            drawPath(
                path = path,
                color = tint,
                style = Stroke(
                    width = 2.1.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}

@Composable
private fun DossierCopyGlyphCanvas(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        // Back sheet
        drawRoundRect(
            color = tint.copy(alpha = 0.65f),
            topLeft = Offset(w * 0.12f, h * 0.08f),
            size = Size(w * 0.58f, h * 0.68f),
            cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx()),
            style = stroke
        )
        // Front sheet
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.30f, h * 0.24f),
            size = Size(w * 0.58f, h * 0.68f),
            cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx()),
            style = stroke
        )
    }
}


// =================================================================================================
// PART 3: BOUNZE EDITORIAL ANIMATED TRACK ROW (~620+ LINES)
// =================================================================================================

private enum class TrackQualityTierStyle {
    HI_RES_GOLD,
    SPATIAL_ATMOS_CYAN,
    LOSSLESS_EMERALD,
    STUDIO_NEUTRAL
}

@Immutable
private data class ResolvedTrackQualityBadge(
    val displayText: String,
    val style: TrackQualityTierStyle,
    val showSparkDot: Boolean
)

private fun resolveTrackQualityBadge(raw: String): ResolvedTrackQualityBadge? {
    val clean = raw.trim()
    if (clean.isBlank()) return null
    val upper = clean.uppercase()

    val style = when {
        upper.contains("ATMOS") || upper.contains("SPATIAL") || upper.contains("360") -> {
            TrackQualityTierStyle.SPATIAL_ATMOS_CYAN
        }
        upper.contains("HI-RES") || upper.contains("HIRES") || upper.contains("DSD") ||
            upper.contains("24-BIT") || upper.contains("24BIT") || upper.contains("32-BIT") ||
            upper.contains("MASTER") || upper.contains("96") || upper.contains("192") -> {
            TrackQualityTierStyle.HI_RES_GOLD
        }
        upper.contains("FLAC") || upper.contains("ALAC") || upper.contains("WAV") ||
            upper.contains("AIFF") || upper.contains("PCM") || upper.contains("LOSSLESS") -> {
            TrackQualityTierStyle.LOSSLESS_EMERALD
        }
        else -> TrackQualityTierStyle.STUDIO_NEUTRAL
    }

    val compactLabel = when {
        upper.contains("ATMOS") -> "ATMOS"
        upper.contains("HI-RES") || upper.contains("HIRES") -> "HI-RES"
        upper.contains("DSD") -> "DSD"
        upper.contains("FLAC") -> "FLAC"
        upper.contains("ALAC") -> "ALAC"
        upper.contains("WAV") -> "WAV"
        upper.contains("LOSSLESS") -> "LOSSLESS"
        upper.length > 10 -> upper.take(10)
        else -> upper
    }

    return ResolvedTrackQualityBadge(
        displayText = compactLabel,
        style = style,
        showSparkDot = style == TrackQualityTierStyle.HI_RES_GOLD || style == TrackQualityTierStyle.SPATIAL_ATMOS_CYAN
    )
}

private fun formatTrackIndexDigits(trackNumber: Int): String {
    return when {
        trackNumber <= 0 -> "—"
        trackNumber < 10 -> "0$trackNumber"
        trackNumber <= 999 -> trackNumber.toString()
        else -> "999"
    }
}

@Composable
fun BounzeEditorialAnimatedTrackRow(
    trackNumber: Int,
    title: String,
    subtitle: String,
    durationLabel: String,
    artModel: Any? = null,
    isPlaying: Boolean = false,
    isCurrentTrack: Boolean = false,
    isExplicit: Boolean = false,
    qualityBadge: String = "",
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val palette = tokens.palette
    val view = LocalView.current

    val rowInteractionSource = remember { MutableInteractionSource() }
    val isRowPressed by rowInteractionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isRowPressed) 0.985f else 1.0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
        label = "track_row_press_scale"
    )

    val resolvedBadge = remember(qualityBadge) { resolveTrackQualityBadge(qualityBadge) }
    val formattedTrackIndex = remember(trackNumber) { formatTrackIndexDigits(trackNumber) }
    val safeTitle = title.trim().ifBlank { "Untitled Track" }
    val safeSubtitle = subtitle.trim()
    val safeDuration = durationLabel.trim().ifBlank { "--:--" }

    val baseSurface = if (isCurrentTrack) {
        if (palette.isDark) {
            lerp(palette.surface, palette.accent, 0.13f)
        } else {
            lerp(palette.surface, palette.accent, 0.16f)
        }
    } else if (isRowPressed) {
        palette.surface2.copy(alpha = 0.85f)
    } else {
        Color.Transparent
    }

    val animatedRowBg by animateColorAsState(
        targetValue = baseSurface,
        animationSpec = tween(durationMillis = 200),
        label = "track_row_bg"
    )

    val borderColorTarget = when {
        isCurrentTrack -> palette.accent.copy(alpha = if (palette.isDark) 0.48f else 0.52f)
        isRowPressed -> palette.ink.copy(alpha = 0.12f)
        else -> Color.Transparent
    }
    val animatedBorderColor by animateColorAsState(
        targetValue = borderColorTarget,
        animationSpec = tween(durationMillis = 200),
        label = "track_row_border"
    )

    val effectiveSurfaceForContrast = if (isCurrentTrack) baseSurface else palette.bg
    val accentReadable = remember(palette.accent, effectiveSurfaceForContrast, palette.isDark) {
        readableAccentOn(palette.accent, effectiveSurfaceForContrast, palette.isDark)
    }

    val titleColor by animateColorAsState(
        targetValue = if (isCurrentTrack) accentReadable else palette.ink,
        animationSpec = tween(durationMillis = 180),
        label = "track_row_title_color"
    )

    val durationColor = if (isCurrentTrack) accentReadable else palette.inkMuted
    val activeRailWidth by animateDpAsState(
        targetValue = if (isCurrentTrack) 3.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
        label = "track_row_rail_w"
    )

    val rowShape = RoundedCornerShape(14.dp)
    val accessibilitySummary = remember(
        trackNumber,
        safeTitle,
        safeSubtitle,
        isCurrentTrack,
        isPlaying,
        isExplicit,
        resolvedBadge,
        safeDuration
    ) {
        buildString {
            if (trackNumber > 0) append("Track $trackNumber, ")
            append(safeTitle)
            if (safeSubtitle.isNotBlank()) append(", by $safeSubtitle")
            if (isCurrentTrack && isPlaying) append(", now playing")
            else if (isCurrentTrack) append(", current track paused")
            if (isExplicit) append(", explicit")
            if (resolvedBadge != null) append(", ${resolvedBadge.displayText}")
            append(", duration $safeDuration")
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .scale(pressScale)
            .clip(rowShape)
            .background(animatedRowBg)
            .border(1.dp, animatedBorderColor, rowShape)
            .semantics(mergeDescendants = true) {
                contentDescription = accessibilitySummary
            }
            .clickable(
                interactionSource = rowInteractionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    performStudioCoverHaptic(view, StudioCoverHapticKind.LIGHT_TICK)
                    onClick()
                }
            )
    ) {
        // Subtle live acoustic pulse hairline along bottom edge when actively playing
        if (isCurrentTrack && isPlaying) {
            TrackRowLiveShimmerEdge(
                accent = palette.accent,
                accent2 = palette.accent2,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(2.dp)
            )
        }

        // Left glowing active-track vertical rail
        if (activeRailWidth > 0.dp) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(vertical = 10.dp)
                    .width(activeRailWidth)
                    .height(28.dp)
                    .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                    .background(palette.accent)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = if (isCurrentTrack) 12.dp else 10.dp,
                    end = 6.dp,
                    top = 9.dp,
                    bottom = 9.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Leading Slot: Tabular Track Number OR 60fps 3-Bar Equalizer Canvas
            Box(
                modifier = Modifier.width(28.dp),
                contentAlignment = Alignment.Center
            ) {
                when {
                    isCurrentTrack && isPlaying -> {
                        EditorialThreeBarEqualizerCanvas(
                            barColor = accentReadable,
                            glowColor = palette.accent,
                            seedOffset = trackNumber,
                            isActive = true,
                            modifier = Modifier.size(width = 20.dp, height = 18.dp)
                        )
                    }
                    isCurrentTrack && !isPlaying -> {
                        EditorialThreeBarEqualizerCanvas(
                            barColor = accentReadable.copy(alpha = 0.72f),
                            glowColor = palette.accent.copy(alpha = 0.35f),
                            seedOffset = trackNumber,
                            isActive = false,
                            modifier = Modifier.size(width = 20.dp, height = 18.dp)
                        )
                    }
                    else -> {
                        Text(
                            text = formattedTrackIndex,
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = palette.inkMuted,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            style = TextStyle(
                                fontFeatureSettings = "tnum"
                            ),
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // 2. Optional Rounded Cover Thumbnail (AsyncImage)
            if (artModel != null) {
                EditorialTrackRowArtworkThumb(
                    artModel = artModel,
                    title = safeTitle,
                    isCurrentTrack = isCurrentTrack,
                    isPlaying = isPlaying,
                    palette = palette,
                    modifier = Modifier.size(46.dp)
                )
            }

            // 3. Title, Explicit Badge, Quality Micro-Pill & Artist Subtitle
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = safeTitle,
                    fontFamily = tokens.bodyFont,
                    fontWeight = if (isCurrentTrack) FontWeight.Bold else FontWeight.SemiBold,
                    fontSize = 14.5.sp,
                    lineHeight = 18.sp,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // Subtle 'E' Explicit Micro-Badge
                    if (isExplicit) {
                        EditorialExplicitMicroBadge(
                            tokens = tokens,
                            isCurrentTrack = isCurrentTrack
                        )
                    }

                    // Audiophile Quality Micro-Pill (FLAC / HI-RES / ATMOS / DSD / WAV)
                    if (resolvedBadge != null) {
                        EditorialQualityMicroPill(
                            badge = resolvedBadge,
                            tokens = tokens
                        )
                    }

                    // Artist / Subtitle Text
                    if (safeSubtitle.isNotBlank()) {
                        Text(
                            text = safeSubtitle,
                            fontFamily = tokens.bodyFont,
                            fontWeight = FontWeight.Normal,
                            fontSize = 12.sp,
                            lineHeight = 15.sp,
                            color = if (isCurrentTrack) palette.ink.copy(alpha = 0.78f) else palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                            softWrap = false,
                        )
                    }
                }
            }

            // 4. Tabular Monospace Duration Label
            Text(
                text = safeDuration,
                fontFamily = tokens.monoFont,
                fontWeight = if (isCurrentTrack) FontWeight.Bold else FontWeight.Medium,
                fontSize = 11.5.sp,
                color = durationColor,
                maxLines = 1,
                style = TextStyle(
                    fontFeatureSettings = "tnum"
                ),
                modifier = Modifier.padding(start = 2.dp),
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )

            // 5. Tactile Overflow Action Button
            EditorialTrackRowOverflowButton(
                tint = if (isCurrentTrack) palette.ink else palette.inkMuted,
                pressSurface = palette.surface2,
                onClick = {
                    performStudioCoverHaptic(view, StudioCoverHapticKind.LIGHT_TICK)
                    onMoreClick()
                }
            )
        }
    }
}

@Composable
private fun EditorialThreeBarEqualizerCanvas(
    barColor: Color,
    glowColor: Color,
    seedOffset: Int,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    var animSeconds by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isActive) {
        if (!isActive) return@LaunchedEffect
        var startNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (startNanos == 0L) startNanos = frameNanos
                animSeconds = (frameNanos - startNanos) / 1_000_000_000f
            }
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val barCount = 3
        val gap = w * 0.14f
        val barWidth = (w - gap * (barCount - 1)) / barCount
        val corner = CornerRadius(barWidth * 0.5f, barWidth * 0.5f)
        val seedPhase = (seedOffset % 7) * 0.73f

        for (i in 0 until barCount) {
            val heightFraction = if (isActive) {
                val freqA = when (i) {
                    0 -> 6.4f
                    1 -> 8.1f
                    else -> 5.7f
                }
                val freqB = when (i) {
                    0 -> 11.2f
                    1 -> 13.7f
                    else -> 9.8f
                }
                val phaseOffset = i * 1.45f + seedPhase
                val waveA = (sin(animSeconds * freqA + phaseOffset) + 1f) * 0.5f
                val waveB = (sin(animSeconds * freqB + phaseOffset * 1.7f) + 1f) * 0.5f
                (0.22f + waveA * 0.54f + waveB * 0.24f).coerceIn(0.18f, 1.0f)
            } else {
                when (i) {
                    0 -> 0.34f
                    1 -> 0.54f
                    else -> 0.28f
                }
            }

            val barHeight = (h * heightFraction).coerceAtLeast(barWidth)
            val left = i * (barWidth + gap)
            val top = h - barHeight

            // Subtle ambient vertical glow behind active bar
            if (isActive) {
                drawRoundRect(
                    color = glowColor.copy(alpha = 0.22f),
                    topLeft = Offset(left - 1.dp.toPx(), (top - 1.dp.toPx()).coerceAtLeast(0f)),
                    size = Size(barWidth + 2.dp.toPx(), (barHeight + 2.dp.toPx()).coerceAtMost(h)),
                    cornerRadius = corner
                )
            }

            // Crisp primary rounded equalizer bar
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        lerp(barColor, Color.White, if (isActive) 0.16f else 0f),
                        barColor
                    ),
                    startY = top,
                    endY = h
                ),
                topLeft = Offset(left, top),
                size = Size(barWidth, barHeight),
                cornerRadius = corner
            )
        }
    }
}

@Composable
private fun EditorialTrackRowArtworkThumb(
    artModel: Any,
    title: String,
    isCurrentTrack: Boolean,
    isPlaying: Boolean,
    palette: OrngThemePalette,
    modifier: Modifier = Modifier
) {
    val thumbShape = RoundedCornerShape(10.dp)
    val rimColor = if (isCurrentTrack) {
        palette.accent.copy(alpha = 0.85f)
    } else {
        palette.ink.copy(alpha = 0.14f)
    }

    Box(
        modifier = modifier
            .clip(thumbShape)
            .background(palette.surface2)
            .border(if (isCurrentTrack) 1.5.dp else 0.8.dp, rimColor, thumbShape)
    ) {
        // Fallback miniature vinyl canvas underneath AsyncImage
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width * 0.5f, size.height * 0.5f)
            val r = size.minDimension * 0.42f
            drawCircle(color = palette.ink.copy(alpha = 0.12f), radius = r, center = c)
            drawCircle(color = palette.accent.copy(alpha = 0.45f), radius = r * 0.42f, center = c)
            drawCircle(color = palette.surface2, radius = r * 0.14f, center = c)
        }

        AsyncImage(
            model = artModel,
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle dark glaze + active corner indicator dot when currently playing
        if (isCurrentTrack) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0A0C12).copy(alpha = if (isPlaying) 0.22f else 0.14f))
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(palette.accent)
                    .border(1.dp, Color(0xFF0A0C12), CircleShape)
            )
        }
    }
}

@Composable
private fun EditorialExplicitMicroBadge(
    tokens: OrngThemeTokens,
    isCurrentTrack: Boolean
) {
    val palette = tokens.palette
    val badgeBg = if (palette.isDark) {
        palette.ink.copy(alpha = if (isCurrentTrack) 0.20f else 0.14f)
    } else {
        palette.ink.copy(alpha = if (isCurrentTrack) 0.14f else 0.10f)
    }
    val badgeFg = if (palette.isDark) {
        Color(0xFFE6EAF5)
    } else {
        Color(0xFF1A1D28)
    }

    Box(
        modifier = Modifier
            .size(15.dp)
            .clip(RoundedCornerShape(3.5.dp))
            .background(badgeBg)
            .border(0.75.dp, badgeFg.copy(alpha = 0.26f), RoundedCornerShape(3.5.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "E",
            fontFamily = tokens.monoFont,
            fontWeight = FontWeight.Black,
            fontSize = 8.5.sp,
            lineHeight = 9.sp,
            color = badgeFg
        )
    }
}

@Composable
private fun EditorialQualityMicroPill(
    badge: ResolvedTrackQualityBadge,
    tokens: OrngThemeTokens
) {
    val isDark = tokens.palette.isDark
    val (pillBg, pillFg) = remember(badge.style, isDark) {
        when (badge.style) {
            TrackQualityTierStyle.HI_RES_GOLD -> {
                if (isDark) Color(0xFF3A2D0F) to Color(0xFFFFD86B)
                else Color(0xFFFFF1C7) to Color(0xFF6B4700)
            }
            TrackQualityTierStyle.SPATIAL_ATMOS_CYAN -> {
                if (isDark) Color(0xFF0E2C3E) to Color(0xFF7BE3FF)
                else Color(0xFFD9F4FF) to Color(0xFF004C6D)
            }
            TrackQualityTierStyle.LOSSLESS_EMERALD -> {
                if (isDark) Color(0xFF103425) to Color(0xFF7CF2B8)
                else Color(0xFFD8FAE8) to Color(0xFF0A5233)
            }
            TrackQualityTierStyle.STUDIO_NEUTRAL -> {
                if (isDark) Color(0xFF232736) to Color(0xFFD6DDF0)
                else Color(0xFFEAECEF) to Color(0xFF262B3C)
            }
        }
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(4.5.dp))
            .background(pillBg)
            .border(0.7.dp, pillFg.copy(alpha = 0.34f), RoundedCornerShape(4.5.dp))
            .padding(horizontal = 5.dp, vertical = 1.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        if (badge.showSparkDot) {
            Canvas(modifier = Modifier.size(5.dp)) {
                val c = Offset(size.width * 0.5f, size.height * 0.5f)
                val r = size.minDimension * 0.48f
                val diamond = Path().apply {
                    moveTo(c.x, c.y - r)
                    lineTo(c.x + r, c.y)
                    lineTo(c.x, c.y + r)
                    lineTo(c.x - r, c.y)
                    close()
                }
                drawPath(diamond, color = pillFg)
            }
        }
        Text(
            text = badge.displayText,
            fontFamily = tokens.monoFont,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 8.sp,
            lineHeight = 9.5.sp,
            letterSpacing = 0.45.sp,
            color = pillFg,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TrackRowLiveShimmerEdge(
    accent: Color,
    accent2: Color,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "track_row_shimmer")
    val phase by inf.animateFloat(
        initialValue = -0.25f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "track_row_shimmer_x"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val bandStart = ((phase - 0.25f) * w).coerceIn(0f, w)
        val bandEnd = ((phase + 0.25f) * w).coerceIn(0f, w)
        drawRect(color = accent.copy(alpha = 0.16f))
        if (bandEnd > bandStart + 1f) {
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, accent, accent2, Color.Transparent),
                    startX = bandStart,
                    endX = bandEnd
                )
            )
        }
    }
}

@Composable
private fun EditorialTrackRowOverflowButton(
    tint: Color,
    pressSurface: Color,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val btnScale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1.0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 480f),
        label = "overflow_btn_scale"
    )
    val bgAlpha by animateFloatAsState(
        targetValue = if (isPressed) 0.85f else 0f,
        animationSpec = tween(140),
        label = "overflow_btn_bg"
    )

    Box(
        modifier = Modifier
            .size(36.dp)
            .scale(btnScale)
            .clip(CircleShape)
            .background(pressSurface.copy(alpha = bgAlpha))
            .semantics { contentDescription = "More track options" }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(18.dp)) {
            val cx = size.width * 0.5f
            val dotR = 1.65.dp.toPx()
            val spacing = 4.8.dp.toPx()
            val cy = size.height * 0.5f
            drawCircle(color = tint, radius = dotR, center = Offset(cx, cy - spacing))
            drawCircle(color = tint, radius = dotR, center = Offset(cx, cy))
            drawCircle(color = tint, radius = dotR, center = Offset(cx, cy + spacing))
        }
    }
}
