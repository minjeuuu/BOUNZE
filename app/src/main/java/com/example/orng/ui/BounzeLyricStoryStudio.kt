package com.example.orng.ui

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
import java.util.Locale

enum class LyricStoryTheme(
    val id: String,
    val label: String,
    val bgTop: Color,
    val bgBottom: Color,
    val cardBg: Color,
    val ink: Color,
    val accent: Color,
    val badgeBg: Color,
    val badgeInk: Color
) {
    ACID_BRUTAL("acid", "Acid Brutal", Color(0xFFCCFF00), Color(0xFFB5EB00), Color(0xFFFFFBF0), Color(0xFF111111), Color(0xFFFF4D9E), Color(0xFF111111), Color(0xFFCCFF00)),
    VINYL_CREAM("cream", "Vinyl Zine", Color(0xFFFFF8E8), Color(0xFFF3E6CE), Color(0xFFFFFFFF), Color(0xFF141218), Color(0xFF6B4FE0), Color(0xFFFFD84D), Color(0xFF111111)),
    MIDNIGHT_NEON("midnight", "Midnight Neon", Color(0xFF0E1018), Color(0xFF1A1E30), Color(0xFF161926), Color(0xFFF8FAFC), Color(0xFFCCFF00), Color(0xFFCCFF00), Color(0xFF111111)),
    PINK_ZINE("pink", "Pink Pop", Color(0xFFFF4D9E), Color(0xFFE03084), Color(0xFFFFFBF0), Color(0xFF111111), Color(0xFF7CD4FF), Color(0xFF111111), Color(0xFFFF9DE2)),
    BAUHAUS_BLUE("bauhaus", "Bauhaus Blue", Color(0xFF1D4ED8), Color(0xFF1E3A8A), Color(0xFFF6F2E7), Color(0xFF111111), Color(0xFFFFD84D), Color(0xFFFF4D38), Color(0xFFFFFFFF)),
    OBSIDIAN_GOLD("gold", "Obsidian Gold", Color(0xFF111111), Color(0xFF1D1A12), Color(0xFF181612), Color(0xFFFFFBF0), Color(0xFFFFD84D), Color(0xFFFFD84D), Color(0xFF111111))
}

/**
 * Full-screen Neo-Brutalist Lyric Story Card Studio:
 * Pick 1 to 6 lines from the active song's lyrics, style with 6 bold themes + Bounzy stamp,
 * and share directly to Instagram Stories (com.instagram.share.ADD_TO_STORY), save 1080x1920 PNG
 * to Gallery, or share to any app. Supports full-screen landscape 2-pane layout on tablets.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BounzeLyricStoryStudioDialog(
    track: TrackEntity,
    rawLyrics: String,
    initialHighlightLine: String = "",
    onDismiss: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val cfg = LocalConfiguration.current
    val isLandscapeTablet = cfg.screenWidthDp >= 640 && cfg.screenWidthDp > cfg.screenHeightDp

    val allLines = remember(rawLyrics) {
        val parsed = LrcParser.parse(rawLyrics)
        val rawList = if (parsed.lines.isNotEmpty()) parsed.lines.map { it.text } else rawLyrics.lines()
        rawList.map { it.trim() }.filter { it.isNotBlank() && it != "..." }.distinct()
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

    var activeTheme by remember { mutableStateOf(LyricStoryTheme.ACID_BRUTAL) }
    var includeMascotStamp by remember { mutableStateOf(true) }
    var isExporting by remember { mutableStateOf(false) }

    val chosenLines = selectedIndices.sorted().mapNotNull { allLines.getOrNull(it) }
        .ifEmpty { listOf(track.title) }

    fun exportAndDispatch(mode: String) {
        if (isExporting) return
        isExporting = true
        scope.launch {
            val bmp = withContext(Dispatchers.Default) {
                renderLyricStoryBitmap1080x1920(
                    context = context,
                    track = track,
                    lines = chosenLines,
                    theme = activeTheme,
                    includeMascotStamp = includeMascotStamp
                )
            }
            val resultMsg = withContext(Dispatchers.IO) {
                when (mode) {
                    "GALLERY" -> saveStoryBitmapToGallery(context, bmp, track.title)
                    "INSTAGRAM" -> shareToInstagramStory(context, bmp, activeTheme)
                    else -> shareStoryToAnyApp(context, bmp, track.title)
                }
            }
            bmp.recycle()
            isExporting = false
            onToast(resultMsg)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.palette.bg)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "LYRIC STORY STUDIO",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = tokens.palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Pick 1 to 6 lines for Instagram Story or Gallery (9:16 HD)",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BrutalMechanicalButton(
                        onClick = onDismiss,
                        containerColor = Color(0xFFFF4D9E),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                    }
                }

                // Body (2-pane on landscape tablet, stacked on phone)
                if (isLandscapeTablet) {
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier.weight(0.45f).fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            LyricStoryLivePreviewCard(
                                track = track,
                                lines = chosenLines,
                                theme = activeTheme,
                                includeMascotStamp = includeMascotStamp
                            )
                        }
                        Column(
                            modifier = Modifier.weight(0.55f).fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LyricStoryControlsPane(
                                allLines = allLines,
                                selectedIndices = selectedIndices,
                                activeTheme = activeTheme,
                                includeMascotStamp = includeMascotStamp,
                                onSelectTheme = { activeTheme = it },
                                onToggleMascot = { includeMascotStamp = !includeMascotStamp },
                                onToggleLine = { idx ->
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    if (selectedIndices.contains(idx)) {
                                        if (selectedIndices.size > 1) selectedIndices.remove(idx)
                                    } else if (selectedIndices.size < 6) {
                                        selectedIndices.add(idx)
                                    } else {
                                        onToast("Select up to 6 lyric lines per story card")
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(235.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        LyricStoryLivePreviewCard(
                            track = track,
                            lines = chosenLines,
                            theme = activeTheme,
                            includeMascotStamp = includeMascotStamp
                        )
                    }
                    LyricStoryControlsPane(
                        allLines = allLines,
                        selectedIndices = selectedIndices,
                        activeTheme = activeTheme,
                        includeMascotStamp = includeMascotStamp,
                        onSelectTheme = { activeTheme = it },
                        onToggleMascot = { includeMascotStamp = !includeMascotStamp },
                        onToggleLine = { idx ->
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            if (selectedIndices.contains(idx)) {
                                if (selectedIndices.size > 1) selectedIndices.remove(idx)
                            } else if (selectedIndices.size < 6) {
                                selectedIndices.add(idx)
                            } else {
                                onToast("Select up to 6 lyric lines per story card")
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
                        modifier = Modifier.weight(1.35f),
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
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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

@Composable
private fun LyricStoryLivePreviewCard(
    track: TrackEntity,
    lines: List<String>,
    theme: LyricStoryTheme,
    includeMascotStamp: Boolean
) {
    val tokens = LocalOrngTokens.current
    Box(
        modifier = Modifier
            .aspectRatio(9f / 16f)
            .clip(RoundedCornerShape(18.dp))
            .background(theme.bgTop)
            .border(2.6.dp, Color(0xFF111111), RoundedCornerShape(18.dp))
            .padding(12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(theme.cardBg)
                        .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                ) {
                    if (!track.artUri.isNullOrBlank()) {
                        AsyncImage(
                            model = track.artUri,
                            contentDescription = track.title,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                        color = theme.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = theme.ink.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 3.dp, bottom = 3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 3.dp, y = 3.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF111111))
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(theme.cardBg)
                        .border(2.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    lines.take(6).forEach { line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black,
                                lineHeight = 14.sp,
                                fontSize = 11.sp
                            ),
                            color = theme.ink,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(theme.badgeBg)
                        .border(1.5.dp, Color(0xFF111111), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "BOUNZE!",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 8.sp
                        ),
                        color = theme.badgeInk
                    )
                }
                if (includeMascotStamp) {
                    BounzeMascotCanvas(
                        mood = BounzyMood.WINK_GUIDE,
                        accentColor = Color(0xFFCCFF00),
                        secondaryColor = Color(0xFFFF4D9E),
                        stableBodyColor = true,
                        modifier = Modifier.size(22.dp)
                    )
                }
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
    includeMascotStamp: Boolean,
    onSelectTheme: (LyricStoryTheme) -> Unit,
    onToggleMascot: () -> Unit,
    onToggleLine: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
            NeoBrutalOptionPill(
                label = if (includeMascotStamp) "MASCOT ON" else "MASCOT OFF",
                selected = includeMascotStamp,
                leadingIcon = Icons.Rounded.AutoAwesome,
                selectedColor = Color(0xFFCCFF00),
                onClick = onToggleMascot
            )
        }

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

fun renderLyricStoryBitmap1080x1920(
    context: Context,
    track: TrackEntity,
    lines: List<String>,
    theme: LyricStoryTheme,
    includeMascotStamp: Boolean
): Bitmap {
    val w = 1080
    val h = 1920
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(bmp)
    val ink = android.graphics.Color.parseColor("#111111")
    val displayTf = runCatching { ResourcesCompat.getFont(context, R.font.archivo_black) }.getOrNull()
        ?: Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    val monoTf = runCatching { ResourcesCompat.getFont(context, R.font.jetbrains_mono) }.getOrNull()
        ?: Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)

    // Background gradient + halftone dots
    val bgGrad = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), theme.bgTop.toArgb(), theme.bgBottom.toArgb(), Shader.TileMode.CLAMP)
    c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = bgGrad })
    val dotP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color(theme.ink.toArgb()).copy(alpha = 0.08f).toArgb() }
    var dy = 48f
    while (dy < h) {
        var dx = 48f
        while (dx < w) {
            c.drawCircle(dx, dy, 5f, dotP)
            dx += 54f
        }
        dy += 54f
    }

    // Main Neo-Brutalist Story Card
    val card = RectF(84f, 230f, w - 84f, h - 250f)
    val shadow = RectF(card.left + 22f, card.top + 22f, card.right + 22f, card.bottom + 22f)
    c.drawRoundRect(shadow, 48f, 48f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink })
    c.drawRoundRect(card, 48f, 48f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.cardBg.toArgb() })
    c.drawRoundRect(card, 48f, 48f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; style = Paint.Style.STROKE; strokeWidth = 10f })

    // Header: Album Art + Track Title + Artist
    val artRect = RectF(card.left + 64f, card.top + 68f, card.left + 244f, card.top + 248f)
    c.drawRoundRect(RectF(artRect.left + 10f, artRect.top + 10f, artRect.right + 10f, artRect.bottom + 10f), 26f, 26f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink })
    val coverBmp = track.artUri?.takeIf { it.isNotBlank() }?.let { uriStr ->
        runCatching {
            val uri = Uri.parse(uriStr)
            if (uri.scheme == "content") {
                context.contentResolver.openInputStream(uri)?.use { BounzeSafeBitmap.decodeStream(it, 480) }
            } else {
                val p = if (uri.scheme == "file") uri.path.orEmpty() else uriStr
                if (File(p).exists()) BounzeSafeBitmap.decodeFile(p, 480) else null
            }
        }.getOrNull()
    }
    c.save()
    c.clipPath(Path().apply { addRoundRect(artRect, 26f, 26f, Path.Direction.CW) })
    if (coverBmp != null && !coverBmp.isRecycled) {
        val side = minOf(coverBmp.width, coverBmp.height)
        val sx = (coverBmp.width - side) / 2
        val sy = (coverBmp.height - side) / 2
        c.drawBitmap(coverBmp, Rect(sx, sy, sx + side, sy + side), artRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        coverBmp.recycle()
    } else {
        c.drawRect(artRect, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.accent.toArgb() })
    }
    c.restore()
    c.drawRoundRect(artRect, 26f, 26f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; style = Paint.Style.STROKE; strokeWidth = 7f })

    val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = displayTf
        textSize = 44f
        color = theme.ink.toArgb()
    }
    val artistPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = monoTf
        textSize = 30f
        color = Color(theme.ink.toArgb()).copy(alpha = 0.72f).toArgb()
    }
    val textLeft = artRect.right + 36f
    val headerMaxW = (card.right - 64f - textLeft).toInt().coerceAtLeast(180)
    c.save()
    c.translate(textLeft, artRect.top + 26f)
    StaticLayout.Builder.obtain(track.title, 0, track.title.length, titlePaint, headerMaxW)
        .setMaxLines(2)
        .setEllipsize(android.text.TextUtils.TruncateAt.END)
        .build().draw(c)
    c.restore()
    c.save()
    c.translate(textLeft, artRect.bottom - 52f)
    StaticLayout.Builder.obtain(track.artist, 0, track.artist.length, artistPaint, headerMaxW)
        .setMaxLines(1)
        .setEllipsize(android.text.TextUtils.TruncateAt.END)
        .build().draw(c)
    c.restore()

    // Accent divider line
    val divY = artRect.bottom + 54f
    c.drawLine(card.left + 64f, divY, card.right - 64f, divY, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; strokeWidth = 6f })

    // Lyric lines body
    val bodyText = lines.take(6).joinToString("\n\n")
    val fontSize = when {
        bodyText.length > 210 -> 44f
        bodyText.length > 130 -> 52f
        else -> 62f
    }
    val lyricPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = displayTf
        textSize = fontSize
        color = theme.ink.toArgb()
    }
    val bodyWidth = (card.width() - 128f).toInt().coerceAtLeast(300)
    val layout = StaticLayout.Builder.obtain(bodyText, 0, bodyText.length, lyricPaint, bodyWidth)
        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
        .setLineSpacing(10f, 1.08f)
        .build()
    val availH = (card.bottom - 200f) - (divY + 56f)
    val startY = divY + 56f + ((availH - layout.height).coerceAtLeast(0f) * 0.42f)
    c.save()
    c.translate(card.left + 64f, startY)
    layout.draw(c)
    c.restore()

    // Footer BOUNZE! badge + optional Bounzy stamp
    val badgeRect = RectF(card.left + 64f, card.bottom - 134f, card.left + 324f, card.bottom - 58f)
    c.drawRoundRect(RectF(badgeRect.left + 8f, badgeRect.top + 8f, badgeRect.right + 8f, badgeRect.bottom + 8f), 20f, 20f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink })
    c.drawRoundRect(badgeRect, 20f, 20f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.badgeBg.toArgb() })
    c.drawRoundRect(badgeRect, 20f, 20f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; style = Paint.Style.STROKE; strokeWidth = 6f })
    val badgeTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = displayTf; textSize = 34f; color = theme.badgeInk.toArgb() }
    c.drawText("BOUNZE!", badgeRect.left + 36f, badgeRect.centerY() + 12f, badgeTp)

    if (includeMascotStamp) {
        val mx = card.right - 136f
        val my = card.bottom - 102f
        val sw = 7f
        val strokeP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; style = Paint.Style.STROKE; strokeWidth = sw; strokeCap = Paint.Cap.ROUND }
        c.drawArc(RectF(mx - 58f, my - 66f, mx + 58f, my + 24f), 190f, 160f, false, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; style = Paint.Style.STROKE; strokeWidth = 14f; strokeCap = Paint.Cap.ROUND })
        c.drawArc(RectF(mx - 58f, my - 66f, mx + 58f, my + 24f), 195f, 150f, false, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#FF4D9E"); style = Paint.Style.STROKE; strokeWidth = 6f; strokeCap = Paint.Cap.ROUND })
        val bR = RectF(mx - 48f, my - 38f, mx + 48f, my + 38f)
        c.drawRoundRect(RectF(bR.left + 8f, bR.top + 8f, bR.right + 8f, bR.bottom + 8f), 24f, 24f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink })
        c.drawRoundRect(bR, 24f, 24f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#CCFF00") })
        c.drawRoundRect(bR, 24f, 24f, strokeP)
        c.drawCircle(mx - 19f, my - 4f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink })
        c.drawCircle(mx - 21f, my - 6f, 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE })
        val wink = Path().apply { moveTo(mx + 10f, my - 2f); quadTo(mx + 20f, my - 13f, mx + 30f, my - 2f) }
        c.drawPath(wink, strokeP)
        val grin = Path().apply { moveTo(mx - 14f, my + 12f); quadTo(mx, my + 28f, mx + 14f, my + 12f) }
        c.drawPath(grin, strokeP)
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

private fun shareToInstagramStory(context: Context, bmp: Bitmap, theme: LyricStoryTheme): String {
    return runCatching {
        val dir = File(context.cacheDir, "shared_stories").apply { mkdirs() }
        val file = File(dir, "bounze_lyric_story_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

        val igIntent = Intent("com.instagram.share.ADD_TO_STORY").apply {
            setDataAndType(uri, "image/png")
            putExtra("source_application", context.packageName)
            putExtra("top_background_color", String.format(Locale.US, "#%06X", 0xFFFFFF and theme.bgTop.toArgb()))
            putExtra("bottom_background_color", String.format(Locale.US, "#%06X", 0xFFFFFF and theme.bgBottom.toArgb()))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val pm = context.packageManager
        if (igIntent.resolveActivity(pm) != null) {
            context.grantUriPermission("com.instagram.android", uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            context.startActivity(igIntent)
            "Opened in Instagram Stories"
        } else {
            val fallback = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(fallback, "Share Lyric Story").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            "Opened system share sheet"
        }
    }.getOrElse { "Share failed: ${it.message}" }
}

private fun shareStoryToAnyApp(context: Context, bmp: Bitmap, title: String): String {
    return runCatching {
        val dir = File(context.cacheDir, "shared_stories").apply { mkdirs() }
        val file = File(dir, "bounze_lyric_share_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "$title on BOUNZE!")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Share Lyric Card").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        "Sharing HD Lyric Story Card"
    }.getOrElse { "Share failed: ${it.message}" }
}
