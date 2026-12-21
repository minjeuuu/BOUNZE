package com.example.orng.ui
import androidx.compose.foundation.layout.width

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.orng.audio.BounzeSafeBitmap
import com.example.orng.data.TrackEntity
import com.example.orng.lyrics.LrcParser
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

enum class LyricStoryAspect(val id: String, val label: String, val ratio: Float, val outW: Int, val outH: Int) {
    STORY_9_16("story", "9:16 STORY", 9f / 16f, 1080, 1920),
    POST_4_5("post", "4:5 POST", 4f / 5f, 1080, 1350),
    SQUARE_1_1("square", "1:1 CARD", 1f, 1080, 1080)
}

enum class LyricStoryFontMode(val id: String, val label: String) {
    BRUTAL("brutal", "DISPLAY"),
    EDITORIAL("editorial", "SERIF"),
    MONO("mono", "MONO")
}

enum class LyricStoryTheme(
    val id: String,
    val label: String,
    val bgTop: Color,
    val bgBottom: Color,
    val cardBg: Color,
    val ink: Color,
    val accent: Color,
    val badgeBg: Color,
    val badgeInk: Color,
    val isDark: Boolean = false
) {
    ALBUM_WASH("album", "Album Wash", Color(0xFF1F263B), Color(0xFF101320), Color(0xFF171C2C), Color(0xFFFDFBF5), Color(0xFFCCFF00), Color(0xFFCCFF00), Color(0xFF111111), true),
    ACID_BRUTAL("acid", "Acid Brutal", Color(0xFFCCFF00), Color(0xFFB5EB00), Color(0xFFFFFBF0), Color(0xFF111111), Color(0xFFFF4D9E), Color(0xFF111111), Color(0xFFCCFF00), false),
    VINYL_CREAM("cream", "Vinyl Zine", Color(0xFFFFF6E5), Color(0xFFF0DFBE), Color(0xFFFFFFFF), Color(0xFF141218), Color(0xFF6B4FE0), Color(0xFFFFD84D), Color(0xFF111111), false),
    SPOTIFY_INK("spotify", "Editorial Dark", Color(0xFF141620), Color(0xFF0A0B10), Color(0xFF1D202E), Color(0xFFFFFFFF), Color(0xFF7CD4FF), Color(0xFFCCFF00), Color(0xFF111111), true),
    PINK_ZINE("pink", "Pink Pop", Color(0xFFFF4D9E), Color(0xFFDB2777), Color(0xFFFFFBF0), Color(0xFF111111), Color(0xFF7CD4FF), Color(0xFF111111), Color(0xFFFF9DE2), false),
    BAUHAUS_BLUE("bauhaus", "Cobalt Print", Color(0xFF1D4ED8), Color(0xFF1E3A8A), Color(0xFFF7F3E8), Color(0xFF111111), Color(0xFFFFD84D), Color(0xFFFF4D38), Color(0xFFFFFFFF), false),
    AMOLED_GOLD("amoled", "AMOLED Gold", Color(0xFF000000), Color(0xFF14120C), Color(0xFF111114), Color(0xFFFFFBF0), Color(0xFFFFD84D), Color(0xFFFFD84D), Color(0xFF111111), true)
}

private data class ResolvedStoryPalette(
    val bgTop: Color,
    val bgBottom: Color,
    val cardBg: Color,
    val ink: Color,
    val subInk: Color,
    val border: Color,
    val accent: Color,
    val badgeBg: Color,
    val badgeInk: Color,
    val isDark: Boolean
)

private fun parseStoryHexColor(raw: String, fallback: Color): Color {
    val clean = raw.trim()
    if (clean.isBlank()) return fallback
    return runCatching {
        val normalized = if (clean.startsWith("#")) clean else "#$clean"
        Color(android.graphics.Color.parseColor(normalized))
    }.getOrElse {
        runCatching { Color(clean.toLong(16).toInt()) }.getOrDefault(fallback)
    }
}

private fun resolvePaletteForTrack(theme: LyricStoryTheme, track: TrackEntity): ResolvedStoryPalette {
    if (theme != LyricStoryTheme.ALBUM_WASH) {
        return ResolvedStoryPalette(
            bgTop = theme.bgTop,
            bgBottom = theme.bgBottom,
            cardBg = theme.cardBg,
            ink = theme.ink,
            subInk = theme.ink.copy(alpha = 0.72f),
            border = if (theme.isDark) theme.accent else Color(0xFF111111),
            accent = theme.accent,
            badgeBg = theme.badgeBg,
            badgeInk = theme.badgeInk,
            isDark = theme.isDark
        )
    }
    val seed = parseStoryHexColor(track.artSeedColorHex, Color(0xFF1F263B))
    val accentRaw = parseStoryHexColor(track.artAccentColorHex, Color(0xFFCCFF00))
    val deepTop = Color(
        red = (seed.red * 0.42f).coerceIn(0.06f, 0.34f),
        green = (seed.green * 0.42f).coerceIn(0.06f, 0.34f),
        blue = (seed.blue * 0.42f).coerceIn(0.08f, 0.38f),
        alpha = 1f
    )
    val deepBottom = Color(
        red = (deepTop.red * 0.55f).coerceIn(0.04f, 0.20f),
        green = (deepTop.green * 0.55f).coerceIn(0.04f, 0.20f),
        blue = (deepTop.blue * 0.55f).coerceIn(0.05f, 0.24f),
        alpha = 1f
    )
    val cardFill = Color(
        red = (seed.red * 0.30f + 0.06f).coerceIn(0.08f, 0.28f),
        green = (seed.green * 0.30f + 0.06f).coerceIn(0.08f, 0.28f),
        blue = (seed.blue * 0.30f + 0.07f).coerceIn(0.10f, 0.32f),
        alpha = 1f
    )
    val safeAccent = if (accentRaw.luminance() < 0.38f) Color(0xFFCCFF00) else accentRaw
    val badgeInk = if (safeAccent.luminance() > 0.48f) Color(0xFF111111) else Color.White
    return ResolvedStoryPalette(
        bgTop = deepTop,
        bgBottom = deepBottom,
        cardBg = cardFill,
        ink = Color(0xFFFFFDF7),
        subInk = Color(0xFFD8DEE9),
        border = safeAccent,
        accent = safeAccent,
        badgeBg = safeAccent,
        badgeInk = badgeInk,
        isDark = true
    )
}

/**
 * Full-screen Neo-Editorial Brutalist Lyric Story Card Studio:
 * Pick 1 to 6 lines from the active track, choose 9:16 Story / 4:5 Post / 1:1 Card,
 * style with Album Monochrome Wash + 6 Neo-Brutal themes, font modes, BOUNZE! badge & Bounzy sticker,
 * and export ultra-sharp PNG directly to Instagram Stories, Gallery, or any app.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BounzeLyricStoryStudioDialog(
    track: TrackEntity,
    rawLyrics: String,
    initialHighlightLine: String = "",
    onToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val cfg = LocalConfiguration.current
    val isLandscapeTablet = cfg.screenWidthDp >= 720 && cfg.screenWidthDp > cfg.screenHeightDp

    val allLines = remember(rawLyrics) {
        val parsed = LrcParser.parse(rawLyrics).lines
            .map { it.text.trim() }
            .filter { it.isNotBlank() && !it.startsWith("[") }
        if (parsed.isNotEmpty()) parsed
        else rawLyrics.lines().map { it.trim() }.filter { it.isNotBlank() }
    }

    val selectedIndices = remember(rawLyrics) {
        val initIdx = allLines.indexOfFirst { initialHighlightLine.isNotBlank() && it.equals(initialHighlightLine.trim(), true) }
            .takeIf { it >= 0 } ?: 0
        mutableStateListOf<Int>().apply {
            if (allLines.isNotEmpty()) {
                for (i in initIdx until minOf(allLines.size, initIdx + 3)) add(i)
            }
        }
    }

    var activeTheme by remember { mutableStateOf(LyricStoryTheme.ALBUM_WASH) }
    var activeAspect by remember { mutableStateOf(LyricStoryAspect.STORY_9_16) }
    var activeFont by remember { mutableStateOf(LyricStoryFontMode.BRUTAL) }
    var showBounzeLogo by remember { mutableStateOf(true) }
    var includeMascotStamp by remember { mutableStateOf(true) }
    var isExporting by remember { mutableStateOf(false) }

    val resolvedPal = remember(activeTheme, track.id, track.artSeedColorHex, track.artAccentColorHex) {
        resolvePaletteForTrack(activeTheme, track)
    }
    val chosenLines = selectedIndices.sorted().mapNotNull { allLines.getOrNull(it) }
        .ifEmpty { listOf(track.title) }

    fun exportAndDispatch(mode: String) {
        if (isExporting) return
        isExporting = true
        scope.launch {
            var bmp: Bitmap? = null
            var coverBmp: Bitmap? = null
            val resultMsg = try {
                coverBmp = withContext(Dispatchers.IO) {
                    loadTrackCoverBitmapForStory(context, track.artUri)
                }
                bmp = withContext(Dispatchers.Default) {
                    renderLyricStoryBitmap(
                        context = context,
                        track = track,
                        coverBmp = coverBmp,
                        lines = chosenLines,
                        pal = resolvedPal,
                        aspect = activeAspect,
                        fontMode = activeFont,
                        showBounzeLogo = showBounzeLogo,
                        includeMascotStamp = includeMascotStamp
                    )
                }
                val rendered = bmp ?: error("Could not render card")
                when (mode) {
                    "GALLERY" -> withContext(Dispatchers.IO) {
                        saveStoryBitmapToGallery(context, rendered, track.title)
                    }
                    "INSTAGRAM" -> {
                        val uri = withContext(Dispatchers.IO) { writeTempStoryFileUri(context, rendered, "bounze_lyric_story") }
                        withContext(Dispatchers.Main) { launchInstagramStoryIntent(context, uri, resolvedPal) }
                    }
                    else -> {
                        val uri = withContext(Dispatchers.IO) { writeTempStoryFileUri(context, rendered, "bounze_lyric_share") }
                        withContext(Dispatchers.Main) { launchAnyAppShareIntent(context, uri, track.title) }
                    }
                }
            } catch (t: Throwable) {
                "Export failed: ${t.localizedMessage ?: "try again"}"
            } finally {
                if (coverBmp != null && !coverBmp.isRecycled) coverBmp.recycle()
                if (bmp != null && !bmp.isRecycled) bmp.recycle()
                isExporting = false
            }
            onToast(resultMsg)
        }
    }

    BounzeFullBleedDialog(onDismissRequest = onDismiss) {
        OrngBackdrop(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
            ) {
                BrutalModalTopHeader(
                    title = "SHARE LYRICS",
                    subtitle = "${selectedIndices.size}/6 LINES | ${activeAspect.label} HD",
                    headerBg = Color(0xFFFF9DE2),
                    onClose = onDismiss,
                    mascotMood = BounzyMood.PAINTING_STUDIO
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = if (isLandscapeTablet) 24.dp else 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isLandscapeTablet) {
                        Row(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            Box(
                                modifier = Modifier.weight(0.46f).fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                LyricStoryLivePreviewCard(
                                    track = track,
                                    lines = chosenLines,
                                    pal = resolvedPal,
                                    aspect = activeAspect,
                                    fontMode = activeFont,
                                    showBounzeLogo = showBounzeLogo,
                                    includeMascotStamp = includeMascotStamp
                                )
                            }
                            LyricStoryControlsPane(
                                allLines = allLines,
                                selectedIndices = selectedIndices,
                                activeTheme = activeTheme,
                                activeAspect = activeAspect,
                                activeFont = activeFont,
                                showBounzeLogo = showBounzeLogo,
                                includeMascotStamp = includeMascotStamp,
                                onSelectTheme = { activeTheme = it },
                                onSelectAspect = { activeAspect = it },
                                onSelectFont = { activeFont = it },
                                onToggleLogo = { showBounzeLogo = !showBounzeLogo },
                                onToggleMascot = { includeMascotStamp = !includeMascotStamp },
                                onToggleLine = { idx ->
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    if (selectedIndices.contains(idx)) {
                                        if (selectedIndices.size > 1) selectedIndices.remove(idx)
                                    } else if (selectedIndices.size < 6) {
                                        selectedIndices.add(idx)
                                    } else {
                                        onToast("Select up to 6 lyric lines per card")
                                    }
                                },
                                modifier = Modifier.weight(0.54f).fillMaxSize()
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (activeAspect == LyricStoryAspect.STORY_9_16) 272.dp else 248.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            LyricStoryLivePreviewCard(
                                track = track,
                                lines = chosenLines,
                                pal = resolvedPal,
                                aspect = activeAspect,
                                fontMode = activeFont,
                                showBounzeLogo = showBounzeLogo,
                                includeMascotStamp = includeMascotStamp
                            )
                        }
                        LyricStoryControlsPane(
                            allLines = allLines,
                            selectedIndices = selectedIndices,
                            activeTheme = activeTheme,
                            activeAspect = activeAspect,
                            activeFont = activeFont,
                            showBounzeLogo = showBounzeLogo,
                            includeMascotStamp = includeMascotStamp,
                            onSelectTheme = { activeTheme = it },
                            onSelectAspect = { activeAspect = it },
                            onSelectFont = { activeFont = it },
                            onToggleLogo = { showBounzeLogo = !showBounzeLogo },
                            onToggleMascot = { includeMascotStamp = !includeMascotStamp },
                            onToggleLine = { idx ->
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                if (selectedIndices.contains(idx)) {
                                    if (selectedIndices.size > 1) selectedIndices.remove(idx)
                                } else if (selectedIndices.size < 6) {
                                    selectedIndices.add(idx)
                                } else {
                                    onToast("Select up to 6 lyric lines per card")
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Bottom Action Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BrutalMechanicalButton(
                            onClick = { exportAndDispatch("INSTAGRAM") },
                            containerColor = Color(0xFFFF4D9E),
                            modifier = Modifier.weight(1.3f),
                            contentPadding = PaddingValues(vertical = 12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.PhotoCamera, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                                Text(
                                    text = if (isExporting) "EXPORTING..." else "IG STORY",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                    color = Color(0xFF111111),
                                    maxLines = 1
                                )
                            }
                        }
                        BrutalMechanicalButton(
                            onClick = { exportAndDispatch("GALLERY") },
                            containerColor = Color(0xFFCCFF00),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(Icons.Rounded.Download, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                                Text(
                                    text = "SAVE PNG",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                    color = Color(0xFF111111),
                                    maxLines = 1
                                )
                            }
                        }
                        BrutalMechanicalButton(
                            onClick = { exportAndDispatch("SHARE") },
                            containerColor = Color(0xFF7CD4FF),
                            modifier = Modifier.weight(0.95f),
                            contentPadding = PaddingValues(vertical = 12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(Icons.Rounded.Share, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                                Text(
                                    text = "SHARE",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                    color = Color(0xFF111111),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LyricStoryLivePreviewCard(
    track: TrackEntity,
    lines: List<String>,
    pal: ResolvedStoryPalette,
    aspect: LyricStoryAspect,
    fontMode: LyricStoryFontMode,
    showBounzeLogo: Boolean,
    includeMascotStamp: Boolean
) {
    val tokens = LocalOrngTokens.current
    val activeFamily = when (fontMode) {
        LyricStoryFontMode.BRUTAL -> tokens.displayFont
        LyricStoryFontMode.EDITORIAL -> FontFamily.Serif
        LyricStoryFontMode.MONO -> tokens.monoFont
    }
    val displayLines = remember(lines, track.title) {
        val clean = lines.map { it.trim() }.filter { it.isNotBlank() }.take(6)
        if (clean.isNotEmpty()) clean else listOf(track.title.ifBlank { "BOUNZE!" })
    }
    val isStory = aspect == LyricStoryAspect.STORY_9_16
    val isSquare = aspect == LyricStoryAspect.SQUARE_1_1

    Box(
        modifier = Modifier
            .aspectRatio(aspect.ratio)
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(pal.bgTop, pal.bgBottom)))
            .border(2.dp, Color(0xFF111111), RoundedCornerShape(22.dp))
    ) {
        // Full-bleed atmospheric album cover gradient wash (zero cluttered dots!)
        if (!track.artUri.isNullOrBlank()) {
            AsyncImage(
                model = track.artUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = if (pal.isDark) 0.36f else 0.16f,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.00f to pal.bgTop.copy(alpha = if (pal.isDark) 0.54f else 0.78f),
                            0.55f to pal.bgTop.copy(alpha = if (pal.isDark) 0.68f else 0.84f),
                            1.00f to pal.bgBottom.copy(alpha = if (pal.isDark) 0.88f else 0.92f)
                        )
                    )
            )
        }

        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    horizontal = if (isStory) 14.dp else 13.dp,
                    vertical = if (isStory) 16.dp else 12.dp
                )
        ) {
            if (!isSquare) {
                Spacer(Modifier.height(4.dp))
            }

            // Floating Frosted / Neo-Brutalist Lyric Card (tightly hugs content — ZERO dead void!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 3.dp, bottom = 3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 3.dp, y = 3.5.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF0A0B0E).copy(alpha = if (pal.isDark) 0.55f else 0.85f))
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(pal.cardBg.copy(alpha = if (pal.isDark) 0.86f else 0.96f))
                        .border(
                            width = if (pal.isDark) 1.5.dp else 2.dp,
                            color = if (pal.isDark) pal.ink.copy(alpha = 0.22f) else Color(0xFF111111),
                            shape = RoundedCornerShape(18.dp)
                        )
                        .padding(horizontal = 13.dp, vertical = if (isSquare) 11.dp else 14.dp),
                    verticalArrangement = Arrangement.spacedBy(if (isSquare) 8.dp else 11.dp)
                ) {
                    // Hero Lyrics Stage (tiered highlight on lead line, crisp vertical accent bar)
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .width(3.dp)
                                .height((displayLines.size * 16).coerceIn(28, 96).dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(pal.accent)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            displayLines.forEachIndexed { idx, line ->
                                Text(
                                    text = line,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = activeFamily,
                                        fontWeight = if (idx == 0) FontWeight.Black else FontWeight.Bold,
                                        lineHeight = if (displayLines.size > 4) 13.sp else 15.5.sp,
                                        fontSize = if (displayLines.size > 4) 10.sp else 12.sp
                                    ),
                                    color = if (idx == 0) pal.ink else pal.ink.copy(alpha = 0.72f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Hairline divider separating lyrics from track footer
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(pal.ink.copy(alpha = 0.14f))
                    )

                    // Sleek Bottom Track Strip inside Card (HD Cover + Title + Artist)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (isSquare) 28.dp else 32.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(pal.accent)
                                .border(1.2.dp, pal.ink.copy(alpha = 0.22f), RoundedCornerShape(7.dp))
                        ) {
                            if (!track.artUri.isNullOrBlank()) {
                                AsyncImage(
                                    model = track.artUri,
                                    contentDescription = track.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(0.5.dp)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 9.5.sp
                                ),
                                color = pal.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = track.artist,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.bodyFont,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 8.sp
                                ),
                                color = pal.subInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Clean Footer Branding below the floating card (3-Bar BOUNZE! Wordmark + True Boxy Bounzy Mascot)
            if (showBounzeLogo || includeMascotStamp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showBounzeLogo) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(pal.accent)
                                    .border(1.2.dp, Color(0xFF111111), RoundedCornerShape(5.dp))
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(1.5.dp),
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    Box(Modifier.width(2.2.dp).height(6.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF111111)))
                                    Box(Modifier.width(2.2.dp).height(10.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF111111)))
                                    Box(Modifier.width(2.2.dp).height(7.5.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF111111)))
                                }
                            }
                            Text(
                                text = "BOUNZE!",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 9.5.sp,
                                    letterSpacing = 0.7.sp
                                ),
                                color = pal.ink
                            )
                        }
                    } else {
                        Spacer(Modifier.size(1.dp))
                    }
                    if (includeMascotStamp) {
                        BounzeMascotCanvas(
                            mood = BounzyMood.WINK_GUIDE,
                            accentColor = Color(0xFFCCFF00),
                            secondaryColor = Color(0xFFFF4D9E),
                            forceLightRim = pal.isDark,
                            stableBodyColor = true,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            } else {
                Spacer(Modifier.height(2.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LyricStoryControlsPane(
    allLines: List<String>,
    selectedIndices: List<Int>,
    activeTheme: LyricStoryTheme,
    activeAspect: LyricStoryAspect,
    activeFont: LyricStoryFontMode,
    showBounzeLogo: Boolean,
    includeMascotStamp: Boolean,
    onSelectTheme: (LyricStoryTheme) -> Unit,
    onSelectAspect: (LyricStoryAspect) -> Unit,
    onSelectFont: (LyricStoryFontMode) -> Unit,
    onToggleLogo: () -> Unit,
    onToggleMascot: () -> Unit,
    onToggleLine: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Aspect Ratio + Font + Branding toggles (clean wrapped FlowRow, zero horizontal scrollbars)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LyricStoryAspect.entries.forEach { asp ->
                NeoBrutalOptionPill(
                    label = asp.label,
                    selected = activeAspect == asp,
                    selectedColor = Color(0xFF7CD4FF),
                    onClick = { onSelectAspect(asp) }
                )
            }
            LyricStoryFontMode.entries.forEach { fm ->
                NeoBrutalOptionPill(
                    label = fm.label,
                    selected = activeFont == fm,
                    selectedColor = Color(0xFFFFD84D),
                    onClick = { onSelectFont(fm) }
                )
            }
            NeoBrutalOptionPill(
                label = if (showBounzeLogo) "LOGO ON" else "LOGO OFF",
                selected = showBounzeLogo,
                selectedColor = Color(0xFFFF9DE2),
                onClick = onToggleLogo
            )
            NeoBrutalOptionPill(
                label = if (includeMascotStamp) "MASCOT ON" else "MASCOT OFF",
                selected = includeMascotStamp,
                leadingIcon = Icons.Rounded.AutoAwesome,
                selectedColor = Color(0xFFCCFF00),
                onClick = onToggleMascot
            )
        }

        // 7 Neo-Brutal & Album-Wash Palette Swatches
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LyricStoryTheme.entries.forEach { t ->
                NeoBrutalOptionPill(
                    label = t.label,
                    selected = activeTheme == t,
                    selectedColor = t.accent,
                    onClick = { onSelectTheme(t) }
                )
            }
        }

        // Tactile Lyric Line Multi-Selector Cards
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(tokens.palette.surface)
                .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp)),
            contentPadding = PaddingValues(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            itemsIndexed(allLines) { idx, line ->
                val isSelected = selectedIndices.contains(idx)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) Color(0xFFCCFF00) else tokens.palette.surface2)
                        .border(
                            width = if (isSelected) 2.2.dp else 1.4.dp,
                            color = Color(0xFF111111),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { onToggleLine(idx) }
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isSelected) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                    }
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = if (isSelected) FontWeight.Black else FontWeight.SemiBold
                        ),
                        color = if (isSelected) Color(0xFF111111) else tokens.palette.ink,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

private fun loadTrackCoverBitmapForStory(context: Context, artUri: String?): Bitmap? {
    val raw = artUri?.trim().orEmpty()
    if (raw.isBlank()) return null
    return runCatching {
        when {
            raw.startsWith("http://", true) || raw.startsWith("https://", true) -> {
                val conn = (URL(raw).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 6000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "BOUNZE/1.1.0 (Android)")
                }
                try {
                    if (conn.responseCode in 200..299) {
                        conn.inputStream.use { BounzeSafeBitmap.decodeStream(it, 600) }
                    } else null
                } finally {
                    conn.disconnect()
                }
            }
            raw.startsWith("content://", true) -> {
                context.contentResolver.openInputStream(Uri.parse(raw))?.use {
                    BounzeSafeBitmap.decodeStream(it, 600)
                }
            }
            else -> {
                val path = if (raw.startsWith("file://", true)) Uri.parse(raw).path.orEmpty() else raw
                if (File(path).exists()) BounzeSafeBitmap.decodeFile(path, 600) else null
            }
        }
    }.getOrNull()
}

private fun renderLyricStoryBitmap(
    context: Context,
    track: TrackEntity,
    coverBmp: Bitmap?,
    lines: List<String>,
    pal: ResolvedStoryPalette,
    aspect: LyricStoryAspect,
    fontMode: LyricStoryFontMode,
    showBounzeLogo: Boolean,
    includeMascotStamp: Boolean
): Bitmap {
    val w = aspect.outW
    val h = aspect.outH
    val bmp = Bitmap.createBitmap(w.coerceAtLeast(1), h.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(bmp)
    val inkDark = android.graphics.Color.parseColor("#111111")
    val displayTf = runCatching { ResourcesCompat.getFont(context, R.font.archivo_black) }.getOrNull()
        ?: Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    val monoTf = runCatching { ResourcesCompat.getFont(context, R.font.jetbrains_mono) }.getOrNull()
        ?: Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    val bodyTf = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    val lyricTf = when (fontMode) {
        LyricStoryFontMode.BRUTAL -> displayTf
        LyricStoryFontMode.EDITORIAL -> Typeface.create(Typeface.SERIF, Typeface.BOLD)
        LyricStoryFontMode.MONO -> monoTf
    }

    // 1. Lush Atmospheric Blurred Album Cover Wash + Soft Vertical Gradient Scrim
    val bgGrad = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), pal.bgTop.toArgb(), pal.bgBottom.toArgb(), Shader.TileMode.CLAMP)
    c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = bgGrad })

    if (coverBmp != null && !coverBmp.isRecycled) {
        runCatching {
            val tiny = Bitmap.createScaledBitmap(coverBmp, 28, 28, true)
            val washPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                alpha = if (pal.isDark) 115 else 48
            }
            c.drawBitmap(tiny, null, RectF(0f, 0f, w.toFloat(), h.toFloat()), washPaint)
            tiny.recycle()
        }
        val scrimGrad = LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            pal.bgTop.copy(alpha = if (pal.isDark) 0.56f else 0.78f).toArgb(),
            pal.bgBottom.copy(alpha = if (pal.isDark) 0.88f else 0.92f).toArgb(),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = scrimGrad })
    }

    // 2. Pre-measure Lyrics so Floating Card Fits Tightly (ZERO giant empty dead void!)
    val safeLines = lines.map { it.trim() }.filter { it.isNotBlank() }.take(6).ifEmpty {
        listOf(track.title.ifBlank { "BOUNZE!" })
    }
    val totalChars = safeLines.sumOf { it.length }
    val fontSize = when {
        aspect == LyricStoryAspect.SQUARE_1_1 && totalChars > 130 -> 38f
        aspect == LyricStoryAspect.SQUARE_1_1 && totalChars > 75 -> 46f
        totalChars > 200 -> 44f
        totalChars > 125 -> 52f
        totalChars > 65 -> 60f
        else -> 68f
    }

    val cardMarginX = if (aspect == LyricStoryAspect.STORY_9_16) 86f else 72f
    val cardLeft = cardMarginX
    val cardRight = w - cardMarginX
    val cardW = cardRight - cardLeft
    val innerPadX = 58f
    val railGap = 32f
    val textW = (cardW - innerPadX * 2f - railGap - 10f).toInt().coerceAtLeast(300)

    val lineLayouts = safeLines.mapIndexed { idx, line ->
        val lp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = lyricTf
            textSize = fontSize
            color = if (idx == 0) pal.ink.toArgb() else pal.ink.copy(alpha = 0.74f).toArgb()
        }
        StaticLayout.Builder.obtain(line, 0, line.length, lp, textW)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(10f, 1.12f)
            .build()
    }
    val lineGap = 24f
    val totalLyricsH = lineLayouts.sumOf { it.height }.toFloat() + (lineGap * (lineLayouts.size - 1).coerceAtLeast(0))

    val artSize = if (aspect == LyricStoryAspect.SQUARE_1_1) 114f else 128f
    val topPad = if (aspect == LyricStoryAspect.SQUARE_1_1) 52f else 66f
    val divGap = 46f
    val botPad = if (aspect == LyricStoryAspect.SQUARE_1_1) 44f else 54f
    val brandReserve = if (showBounzeLogo || includeMascotStamp) 170f else 64f
    val maxCardH = (h - brandReserve - 160f).coerceAtLeast(520f)
    val cardH = (topPad + totalLyricsH + divGap + 38f + artSize + botPad).coerceIn(480f, maxCardH)
    val cardTop = ((h - brandReserve - cardH) * 0.52f).coerceAtLeast(70f)
    val card = RectF(cardLeft, cardTop, cardRight, cardTop + cardH)

    // 3. Crisp Floating Frosted / Neo-Brutalist Card Container
    val shadowRect = RectF(card.left + 16f, card.top + 20f, card.right + 16f, card.bottom + 20f)
    c.drawRoundRect(
        shadowRect, 46f, 46f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (pal.isDark) android.graphics.Color.argb(125, 6, 8, 12) else android.graphics.Color.argb(215, 17, 17, 17)
        }
    )
    c.drawRoundRect(
        card, 46f, 46f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pal.cardBg.copy(alpha = if (pal.isDark) 0.88f else 0.97f).toArgb()
        }
    )
    c.drawRoundRect(
        card, 46f, 46f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (pal.isDark) pal.ink.copy(alpha = 0.24f).toArgb() else inkDark
            style = Paint.Style.STROKE
            strokeWidth = if (pal.isDark) 4.5f else 7f
        }
    )

    // 4. Draw Hero Lyrics + Crisp Vertical Accent Bar
    val lyricsTop = card.top + topPad
    val maxLyricsBottom = card.bottom - botPad - artSize - 38f - divGap * 0.5f
    val railBottom = (lyricsTop + totalLyricsH).coerceAtMost(maxLyricsBottom).coerceAtLeast(lyricsTop + 60f)
    c.drawRoundRect(
        RectF(card.left + innerPadX, lyricsTop + 6f, card.left + innerPadX + 10f, railBottom - 4f),
        5f, 5f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.accent.toArgb() }
    )

    c.save()
    c.clipRect(card.left + innerPadX + railGap, lyricsTop - 6f, card.right - innerPadX + 6f, maxLyricsBottom + 8f)
    var curY = lyricsTop
    for (lay in lineLayouts) {
        c.save()
        c.translate(card.left + innerPadX + railGap, curY)
        lay.draw(c)
        c.restore()
        curY += lay.height + lineGap
    }
    c.restore()

    // 5. Hairline Divider + Bottom Track Credits inside Card (HD Cover + Title + Artist)
    val divY = card.bottom - botPad - artSize - 36f
    c.drawLine(
        card.left + innerPadX, divY, card.right - innerPadX, divY,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pal.ink.copy(alpha = 0.16f).toArgb()
            strokeWidth = 2.6f
        }
    )

    val artTop = divY + 36f
    val artRect = RectF(card.left + innerPadX, artTop, card.left + innerPadX + artSize, artTop + artSize)
    c.save()
    c.clipPath(Path().apply { addRoundRect(artRect, 22f, 22f, Path.Direction.CW) })
    if (coverBmp != null && !coverBmp.isRecycled) {
        val side = minOf(coverBmp.width, coverBmp.height)
        val sx = (coverBmp.width - side) / 2
        val sy = (coverBmp.height - side) / 2
        c.drawBitmap(coverBmp, Rect(sx, sy, sx + side, sy + side), artRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    } else {
        c.drawRect(artRect, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.accent.toArgb() })
    }
    c.restore()
    c.drawRoundRect(
        artRect, 22f, 22f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pal.ink.copy(alpha = 0.22f).toArgb()
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
        }
    )

    val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = displayTf
        textSize = 34f
        color = pal.ink.toArgb()
    }
    val artistPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = bodyTf
        textSize = 27f
        color = pal.subInk.toArgb()
    }
    val metaLeft = artRect.right + 28f
    val metaW = (card.right - innerPadX - metaLeft).toInt().coerceAtLeast(180)
    val titleLay = StaticLayout.Builder.obtain(track.title, 0, track.title.length, titlePaint, metaW)
        .setMaxLines(1)
        .setEllipsize(android.text.TextUtils.TruncateAt.END)
        .build()
    val artistLay = StaticLayout.Builder.obtain(track.artist, 0, track.artist.length, artistPaint, metaW)
        .setMaxLines(1)
        .setEllipsize(android.text.TextUtils.TruncateAt.END)
        .build()
    val metaTotalH = titleLay.height + 8f + artistLay.height
    val metaTop = artRect.centerY() - metaTotalH * 0.5f

    c.save()
    c.translate(metaLeft, metaTop)
    titleLay.draw(c)
    c.restore()
    c.save()
    c.translate(metaLeft, metaTop + titleLay.height + 8f)
    artistLay.draw(c)
    c.restore()

    // 6. Clean Footer Branding Below Floating Card: 3-Bar BOUNZE! Wordmark + True Boxy Non-Circle Bounzy Mascot
    val footerCenterY = (card.bottom + h) * 0.5f

    if (showBounzeLogo) {
        val emblemSize = 58f
        val emblemLeft = card.left + 8f
        val emblemTop = footerCenterY - emblemSize * 0.5f
        val emblemRect = RectF(emblemLeft, emblemTop, emblemLeft + emblemSize, emblemTop + emblemSize)
        c.drawRoundRect(emblemRect, 16f, 16f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.accent.toArgb() })
        c.drawRoundRect(
            emblemRect, 16f, 16f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = inkDark; style = Paint.Style.STROKE; strokeWidth = 4f }
        )
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = inkDark }
        val bx = emblemRect.centerX()
        val bBot = emblemRect.bottom - 14f
        c.drawRoundRect(RectF(bx - 16f, bBot - 18f, bx - 8f, bBot), 4f, 4f, barPaint)
        c.drawRoundRect(RectF(bx - 4f, bBot - 30f, bx + 4f, bBot), 4f, 4f, barPaint)
        c.drawRoundRect(RectF(bx + 8f, bBot - 23f, bx + 16f, bBot), 4f, 4f, barPaint)

        val wordPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayTf
            textSize = 36f
            letterSpacing = 0.06f
            color = pal.ink.toArgb()
        }
        c.drawText("BOUNZE!", emblemRect.right + 20f, footerCenterY + 13f, wordPaint)
    }

    if (includeMascotStamp) {
        // True Rounded-Square Boxy BOUNZY Mascot (matches BounzeMascotCanvas — ZERO circular head!)
        val mx = card.right - 56f
        val my = footerCenterY
        val bw = 82f
        val bh = 70f
        val bodyRect = RectF(mx - bw * 0.5f, my - bh * 0.5f, mx + bw * 0.5f, my + bh * 0.5f)
        val outlineP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkDark
            style = Paint.Style.STROKE
            strokeWidth = 5.5f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        // Contoured rounded-rectangle white die-cut sticker rim on dark themes
        if (pal.isDark) {
            val rimP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }
            val rimBox = RectF(bodyRect.left - 16f, bodyRect.top - 18f, bodyRect.right + 16f, bodyRect.bottom + 15f)
            c.drawRoundRect(rimBox, 24f, 24f, rimP)
        }

        // Two tiny stubby feet at bottom
        val footP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = inkDark }
        c.drawRoundRect(RectF(mx - 23f, bodyRect.bottom - 3f, mx - 9f, bodyRect.bottom + 11f), 5f, 5f, footP)
        c.drawRoundRect(RectF(mx + 9f, bodyRect.bottom - 3f, mx + 23f, bodyRect.bottom + 11f), 5f, 5f, footP)

        // Boxy headphone arch hugging the square chassis + pink & sky earcups
        val archPath = Path().apply {
            moveTo(bodyRect.left - 6f, my - 4f)
            lineTo(bodyRect.left - 6f, bodyRect.top - 4f)
            quadTo(bodyRect.left - 6f, bodyRect.top - 16f, mx, bodyRect.top - 16f)
            quadTo(bodyRect.right + 6f, bodyRect.top - 16f, bodyRect.right + 6f, bodyRect.top - 4f)
            lineTo(bodyRect.right + 6f, my - 4f)
        }
        c.drawPath(archPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = inkDark; style = Paint.Style.STROKE; strokeWidth = 10.5f; strokeCap = Paint.Cap.ROUND })
        c.drawPath(archPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#FF4D9E"); style = Paint.Style.STROKE; strokeWidth = 4.5f; strokeCap = Paint.Cap.ROUND })

        val leftEar = RectF(bodyRect.left - 13f, my - 13f, bodyRect.left + 2f, my + 14f)
        val rightEar = RectF(bodyRect.right - 2f, my - 13f, bodyRect.right + 13f, my + 14f)
        c.drawRoundRect(leftEar, 7f, 7f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#FF4D9E") })
        c.drawRoundRect(leftEar, 7f, 7f, outlineP)
        c.drawRoundRect(rightEar, 7f, 7f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#7CD4FF") })
        c.drawRoundRect(rightEar, 7f, 7f, outlineP)

        // Boxy rounded-square chassis (sharp 18px corner radius, NOT a circle!)
        c.drawRoundRect(bodyRect, 18f, 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#181A22") })
        c.drawRoundRect(bodyRect, 18f, 18f, outlineP)

        // Bright lime inner visor screen
        val screenRect = RectF(bodyRect.left + 9f, bodyRect.top + 9f, bodyRect.right - 9f, bodyRect.bottom - 9f)
        c.drawRoundRect(screenRect, 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#CCFF00") })

        // Cute crisp dark eyes (left eye + right wink) & happy smile inside lime visor
        val faceInk = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = inkDark }
        val faceStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkDark
            style = Paint.Style.STROKE
            strokeWidth = 4.5f
            strokeCap = Paint.Cap.ROUND
        }
        c.drawRoundRect(RectF(mx - 19f, my - 11f, mx - 10f, my + 1f), 4.5f, 4.5f, faceInk)
        val wink = Path().apply { moveTo(mx + 6f, my - 4f); quadTo(mx + 14f, my - 13f, mx + 22f, my - 4f) }
        c.drawPath(wink, faceStroke)
        val grin = Path().apply { moveTo(mx - 9f, my + 9f); quadTo(mx, my + 18f, mx + 9f, my + 9f) }
        c.drawPath(grin, faceStroke)
    }

    return bmp
}

private fun saveStoryBitmapToGallery(context: Context, bmp: Bitmap, title: String): String {
    val safeName = title.replace(Regex("""[^a-zA-Z0-9_-]"""), "_").take(28).ifBlank { "lyric" }
    val fileName = "BOUNZE_Lyric_${safeName}_${System.currentTimeMillis()}.png"
    return runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/BOUNZE")
            }
            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("MediaStore unavailable")
            context.contentResolver.openOutputStream(uri)?.use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            "Saved HD Lyric Story to Pictures/BOUNZE"
        } else {
            val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "BOUNZE").apply { mkdirs() }
            val f = File(dir, fileName)
            FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            "Saved HD Lyric Story to ${f.name}"
        }
    }.getOrElse { "Save failed: ${it.message}" }
}

private fun writeTempStoryFileUri(context: Context, bmp: Bitmap, prefix: String): Uri {
    val dir = File(context.cacheDir, "shared_stories").apply { mkdirs() }
    val file = File(dir, "${prefix}_${System.currentTimeMillis()}.png")
    FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

private fun launchInstagramStoryIntent(context: Context, uri: Uri, pal: ResolvedStoryPalette): String {
    return runCatching {
        val igIntent = Intent("com.instagram.share.ADD_TO_STORY").apply {
            setDataAndType(uri, "image/png")
            putExtra("source_application", context.packageName)
            putExtra("top_background_color", String.format(Locale.US, "#%06X", 0xFFFFFF and pal.bgTop.toArgb()))
            putExtra("bottom_background_color", String.format(Locale.US, "#%06X", 0xFFFFFF and pal.bgBottom.toArgb()))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val pm = context.packageManager
        if (igIntent.resolveActivity(pm) != null) {
            context.grantUriPermission("com.instagram.android", uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            context.startActivity(igIntent)
            "Opened in Instagram Stories"
        } else {
            launchAnyAppShareIntent(context, uri, "BOUNZE! Lyric Story")
        }
    }.getOrElse { "Share failed: ${it.message}" }
}

private fun launchAnyAppShareIntent(context: Context, uri: Uri, title: String): String {
    return runCatching {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "$title on BOUNZE!")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share Lyric Card").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(chooser)
        "Sharing HD Lyric Story Card"
    }.getOrElse { "Share failed: ${it.message}" }
}
