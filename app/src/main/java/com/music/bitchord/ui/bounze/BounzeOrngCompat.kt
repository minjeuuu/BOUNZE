package com.music.bitchord.ui.bounze

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.ui.theme.BounzeContrastGuard
import com.music.bitchord.ui.theme.BounzeTokens
import com.music.bitchord.ui.theme.SFProDisplay
import kotlin.math.abs

@Immutable
data class TrackEntity(
    val id: String,
    val uriString: String = "",
    val isDemo: Boolean = false,
    val title: String,
    val artist: String,
    val album: String = "BOUNZE! Studio",
    val genre: String = "Pop",
    val year: Int = 2026,
    val trackNumber: Int = 1,
    val durationMs: Long = 180_000L,
    val codec: String = "FLAC",
    val sampleRateHz: Int = 48_000,
    val bitDepth: Int = 24,
    val bitrateKbps: Int = 1411,
    val channels: Int = 2,
    val bpm: Int = 118,
    val rating: Int = 0,
    val moodTags: String = "Energy,Focus",
    val artUri: String? = null,
    val artSeedColorHex: String = "#CCFF00",
    val artAccentColorHex: String = "#FF4D9E",
    val linerNotes: String = "",
    val waveformPeaksJson: String = "[]",
    val beatOnsetsJson: String = "[]",
    val replayGainDb: Float = 0f,
    val playCount: Int = 0,
    val lastPlayedAt: Long = 0L,
    val dateAdded: Long = 0L,
    val isFavorite: Boolean = false,
    val eqPresetId: String? = null,
    val folderLabel: String = "Library",
)

@Immutable
data class LyricsEntity(
    val trackId: String,
    val lrcText: String,
    val isEnhanced: Boolean = false,
    val offsetMs: Long = 0L,
    val translationText: String = "",
    val source: String = "ONLINE",
    val trustExactTiming: Boolean = false,
)

object AlbumArtPastelExtractor {
    fun hexToColor(hex: String?, fallback: Color = Color(0xFFCCFF00)): Color {
        if (hex.isNullOrBlank()) return fallback
        return runCatching {
            val cleaned = hex.trim().removePrefix("#")
            val parsed = when (cleaned.length) {
                6 -> 0xFF000000L or cleaned.toLong(16)
                8 -> cleaned.toLong(16)
                else -> return fallback
            }
            Color(parsed)
        }.getOrDefault(fallback)
    }
}

@Immutable
data class OrngThemePalette(
    val isDark: Boolean,
    val surface: Color,
    val surface2: Color,
    val ink: Color,
    val inkMuted: Color,
    val accent: Color,
    val accent2: Color,
    val bg: Color = surface,
    val card: Color = surface2,
    val borderColor: Color = if (isDark) Color(0xFF3E4452) else Color(0xFF111114),
    val cardHighlight: Color = accent,
)

@Immutable
data class OrngThemeTokens(
    val palette: OrngThemePalette,
    val displayFont: FontFamily = SFProDisplay,
    val bodyFont: FontFamily = SFProDisplay,
    val monoFont: FontFamily = FontFamily.Monospace,
    val cardRadius: Dp = 14.dp,
    val borderWidth: Dp = 2.5.dp,
    val shadowOffset: Dp = 4.dp,
) {
    val shadowColor: Color
        get() = if (palette.isDark) Color(0xFF030306) else Color(0xFF0E0E14)
}

@Immutable
data class BounzeTrackContext(
    val id: String = "",
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val genre: String = "",
    val moodTags: String = "",
    val bpm: Int = 118,
    val isFavorite: Boolean = false,
)

@Immutable
data class BounzeAudioTelemetry(
    val overallEnergy: Float = 0.55f,
    val bassEnergy: Float = 0.50f,
    val midEnergy: Float = 0.52f,
    val trebleEnergy: Float = 0.45f,
    val beatPulse: Float = 0.48f,
)

@Immutable
data class AudioTelemetry(
    val fftBins: List<Float> = List(32) { 0f },
    val waveform: List<Float> = List(32) { 0f },
    val leftVu: Float = 0f,
    val rightVu: Float = 0f,
    val leftRms: Float = 0f,
    val rightRms: Float = 0f,
    val rmsLevel: Float = 0f,
    val peakLevel: Float = 0f,
    val subBassEnergy: Float = 0f,
    val bassEnergy: Float = 0f,
    val midEnergy: Float = 0f,
    val trebleEnergy: Float = 0f,
    val overallEnergy: Float = 0f,
    val beatPulse: Float = 0f,
    val isClipping: Boolean = false,
    val centerVocalEnergy: Float = -1f,
    val stereoVocalDominance: Float = 0.5f,
)

fun Modifier.bouncyClick(
    enabled: Boolean = true,
    onClick: () -> Unit,
): Modifier = this.clickable(enabled = enabled, onClick = onClick)

@Composable
fun OrngCard(
    modifier: Modifier = Modifier,
    containerColor: Color? = null,
    borderColor: Color = Color(0xFF111114),
    onClick: (() -> Unit)? = null,
    windowTitle: String? = null,
    headerAccentColor: Color? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val resolvedBg = containerColor ?: tokens.palette.surface2
    val shape = RoundedCornerShape(14.dp)
    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Column(
        modifier = modifier
            .clip(shape)
            .background(resolvedBg)
            .border(2.5.dp, borderColor, shape)
            .then(clickMod),
    ) {
        if (!windowTitle.isNullOrBlank()) {
            val headerBg = headerAccentColor ?: tokens.palette.accent
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerBg)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = windowTitle,
                    color = BounzeContrastGuard.ensureReadable(Color(0xFF111114), headerBg),
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(borderColor),
            )
        }
        Box(content = content)
    }
}

@Composable
fun BrutalMechanicalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color? = null,
    borderColor: Color? = null,
    shadowOffset: Dp = 3.dp,
    cornerRadius: Dp = 12.dp,
    borderWidth: Dp = 2.2.dp,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val bg = containerColor ?: tokens.palette.accent
    val stroke = borderColor ?: Color(0xFF111114)
    val shape = RoundedCornerShape(cornerRadius)
    Box(modifier = modifier) {
        if (shadowOffset > 0.dp) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = shadowOffset, y = shadowOffset)
                    .clip(shape)
                    .background(tokens.shadowColor),
            )
        }
        Box(
            modifier = Modifier
                .clip(shape)
                .background(bg)
                .border(borderWidth, stroke, shape)
                .clickable(enabled = enabled, onClick = onClick)
                .padding(contentPadding),
            contentAlignment = contentAlignment,
            content = content,
        )
    }
}

@Composable
fun NeoBrutalOptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedColor: Color? = null,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
) {
    val tokens = LocalOrngTokens.current
    val bg = if (selected) (selectedColor ?: tokens.palette.accent) else tokens.palette.surface2
    val fg = BounzeContrastGuard.ensureReadable(Color(0xFF111114), bg)
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(2.dp, if (selected) Color(0xFF111114) else tokens.palette.borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
        }
        Text(
            text = label,
            color = fg,
            fontFamily = tokens.monoFont,
            fontWeight = FontWeight.Black,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (trailingIcon != null) {
            Spacer(modifier = Modifier.width(5.dp))
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

@Composable
fun GenerativeAlbumCover(
    track: TrackEntity?,
    size: Dp = 64.dp,
    cornerRadius: Dp = 14.dp,
    modifier: Modifier = Modifier,
    showHiResBadge: Boolean = false,
    showBorder: Boolean = true,
) {
    val tokens = LocalOrngTokens.current
    val paletteColors = listOf(
        Color(0xFFCCFF00),
        Color(0xFFFF9DE2),
        Color(0xFF7CD4FF),
        Color(0xFFFFD84D),
        Color(0xFFC7B8FF),
        Color(0xFF8CFF9B),
    )
    val hash = abs((track?.title.orEmpty() + track?.artist.orEmpty()).hashCode())
    val seedBg = AlbumArtPastelExtractor.hexToColor(
        track?.artSeedColorHex,
        paletteColors[hash % paletteColors.size],
    )
    val fg = BounzeContrastGuard.ensureReadable(Color(0xFF111114), seedBg)
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(seedBg)
            .then(
                if (showBorder) Modifier.border(2.dp, Color(0xFF111114), shape) else Modifier,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size((size.value * 0.42f).coerceIn(14f, 44f).dp),
        )
        if (showHiResBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(3.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF111114))
                    .padding(horizontal = 4.dp, vertical = 1.dp),
            ) {
                Text(
                    text = "HR",
                    color = Color(0xFFCCFF00),
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 8.sp,
                )
            }
        }
    }
}

fun com.music.bitchord.data.model.Song.toBounzeTrackContext(): BounzeTrackContext = BounzeTrackContext(
    id = videoId,
    title = title,
    artist = artist,
    album = albumName.orEmpty(),
)

fun BounzeTokens.toOrngThemeTokens(
    displayFont: FontFamily = SFProDisplay,
    bodyFont: FontFamily = SFProDisplay,
    monoFont: FontFamily = FontFamily.Monospace,
): OrngThemeTokens = OrngThemeTokens(
    palette = OrngThemePalette(
        isDark = isDark,
        surface = canvas,
        surface2 = card,
        ink = ink,
        inkMuted = mutedInk,
        accent = accent,
        accent2 = accentSecondary,
    ),
    displayFont = displayFont,
    bodyFont = bodyFont,
    monoFont = monoFont,
    cardRadius = cornerRadius,
    borderWidth = borderWidth,
    shadowOffset = shadowOffset,
)

val LocalOrngTokens = staticCompositionLocalOf {
    OrngThemeTokens(
        palette = OrngThemePalette(
            isDark = true,
            surface = Color(0xFF101114),
            surface2 = Color(0xFF191B20),
            ink = Color(0xFFF5F5F7),
            inkMuted = Color(0xFFA1A4B2),
            accent = Color(0xFFCCFF00),
            accent2 = Color(0xFFFF4D9E),
        ),
    )
}

private const val B_NOTE_SHADOW_DATA =
    "M39.6,32.6 L65.6,28.1 C75.4,26.6 80.0,32.8 79.1,41.6 C78.4,47.8 73.6,52.2 67.4,54.2 C76.2,55.4 81.8,61.2 80.4,70.0 C78.8,80.0 66.4,86.4 51.8,85.6 C39.8,84.8 33.0,78.8 34.4,70.1 C35.2,65.2 37.6,62.0 39.6,60.2 Z M50.4,41.1 L62.6,38.8 C66.4,38.1 68.4,40.4 67.9,43.8 C67.4,46.8 64.6,48.8 60.4,49.4 L50.4,50.8 Z M45.8,70.8 C45.4,65.8 51.6,61.2 58.8,61.0 C65.8,60.8 69.6,64.4 68.6,69.4 C67.6,74.2 61.4,77.2 54.6,77.0 C48.8,76.8 46.2,74.2 45.8,70.8 Z"

private const val B_NOTE_MAIN_DATA =
    "M36.0,29.0 L62.0,24.5 C71.8,23.0 76.4,29.2 75.5,38.0 C74.8,44.2 70.0,48.6 63.8,50.6 C72.6,51.8 78.2,57.6 76.8,66.4 C75.2,76.4 62.8,82.8 48.2,82.0 C36.2,81.2 29.4,75.2 30.8,66.5 C31.6,61.6 34.0,58.4 36.0,56.6 Z M46.8,37.5 L59.0,35.2 C62.8,34.5 64.8,36.8 64.3,40.2 C63.8,43.2 61.0,45.2 56.8,45.8 L46.8,47.2 Z M42.2,67.2 C41.8,62.2 48.0,57.6 55.2,57.4 C62.2,57.2 66.0,60.8 65.0,65.8 C64.0,70.6 57.8,73.6 51.0,73.4 C45.2,73.2 42.6,70.6 42.2,67.2 Z"

private val cachedShadowPath: Path by lazy {
    PathParser().parsePathString(B_NOTE_SHADOW_DATA).toPath().apply { fillType = PathFillType.EvenOdd }
}

private val cachedMainPath: Path by lazy {
    PathParser().parsePathString(B_NOTE_MAIN_DATA).toPath().apply { fillType = PathFillType.EvenOdd }
}

/**
 * Iconic BOUNZE! B-formed-with-music-note badge (matches the exact launcher app icon).
 */
@Composable
fun BounzeBNoteMark(
    modifier: Modifier = Modifier.size(36.dp),
    bgColor: Color = Color(0xFFCCFF00),
    shadowColor: Color = Color(0xFFFFFBF0),
    inkColor: Color = Color(0xFF111111),
) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(bgColor)
            .border(2.dp, inkColor, shape),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(32.dp)) {
            val sx = size.width / 76f
            val sy = size.height / 76f
            scale(scaleX = sx, scaleY = sy, pivot = androidx.compose.ui.geometry.Offset.Zero) {
                drawContext.transform.translate(-16f, -16f)
                drawPath(cachedShadowPath, color = shadowColor)
                drawPath(cachedMainPath, color = inkColor)
            }
        }
    }
}
