package com.example.orng.ui.studio
import androidx.compose.ui.text.style.TextOverflow

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import android.os.Environment
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalOrngTokens
import java.io.File
import java.io.FileOutputStream

/**
 * Interactive Customizable Launcher Icon Forge for BOUNZE!.
 *
 * Lets users combine 5 authentic music-first Neo-Editorial Brutalist icon families
 * (3D Neo-Brutal Cube + B-Note, B-Note Solid, B-Note Outline, Vinyl Disc Mark,
 * and Bounzy Cube Face) with 16 official colorways, 4 surface patterns
 * (Solid Press, Swiss Grid, Halftone Dots, Diagonal Stripes), live simulated
 * Android home-screen dock preview (Light & Dark wallpapers + Circle/Squircle/Tile masks),
 * 1024x1024 PNG export, and instant Android launcher alias switching.
 */
object BounzeCustomIconForgeCatalog {

    enum class IconFamilyStyle(val id: String, val label: String) {
        CUBE_3D_B("cube_3d", "3D Cube B"),
        SOLID_B_NOTE("solid_b", "B-Note Solid"),
        OUTLINE_B_NOTE("outline_b", "B-Note Line"),
        VINYL_B_EMBLEM("vinyl_b", "Vinyl Disc"),
        MASCOT_CUBE("mascot_cube", "Bounzy Cube"),
        LIQUID_GLASS_B("liquid_glass", "Liquid Glass"),
        CASSETTE_CREST("cassette_crest", "Cassette"),
        EQ_MONOGRAM("eq_monogram", "5-Band EQ"),
        HOLO_CD_DISC("holo_cd", "Holo CD"),
        GOLD_VINYL_SLEEVE("gold_vinyl", "Gold LP"),
    }

    enum class BackdropPattern(val id: String, val label: String) {
        SOLID("solid", "Solid"),
        SWISS_GRID("grid", "Swiss Grid"),
        HALFTONE("dots", "Halftone"),
        STRIPES("stripes", "Stripes"),
    }

    data class IconPressEdition(
        val aliasId: String,
        val title: String,
        val bgColor: Color,
        val fgColor: Color,
        val accentColor: Color,
    )

    val editions: List<IconPressEdition> = listOf(
        IconPressEdition("acid_wink", "Acid Lime", Color(0xFFCCFF00), Color(0xFF111114), Color(0xFFFF48B0)),
        IconPressEdition("pink_pop", "Pink Pop", Color(0xFFFF76B8), Color(0xFF111114), Color(0xFFCCFF00)),
        IconPressEdition("cyan_wave", "Cyan Wave", Color(0xFF7CD4FF), Color(0xFF111114), Color(0xFFFFD84D)),
        IconPressEdition("obsidian", "Obsidian", Color(0xFF111114), Color(0xFFCCFF00), Color(0xFFFF76B8)),
        IconPressEdition("poster_gold", "Poster Gold", Color(0xFFFFD84D), Color(0xFF111114), Color(0xFF7CD4FF)),
        IconPressEdition("matcha", "Matcha", Color(0xFF8CFF9B), Color(0xFF111114), Color(0xFF111114)),
        IconPressEdition("lavender", "Lavender", Color(0xFFC7B8FF), Color(0xFF111114), Color(0xFFCCFF00)),
        IconPressEdition("coral", "Coral", Color(0xFFFF8A65), Color(0xFF111114), Color(0xFFFAF6EE)),
        IconPressEdition("vinyl", "Vinyl Dark", Color(0xFF1B1E28), Color(0xFFFAF6EE), Color(0xFFCCFF00)),
        IconPressEdition("cyber", "Cyber Mint", Color(0xFF00F5B8), Color(0xFF111114), Color(0xFF111114)),
        IconPressEdition("chrome", "Chrome", Color(0xFFE2E8F0), Color(0xFF111114), Color(0xFF38BDF8)),
        IconPressEdition("cherry", "Cherry", Color(0xFFE11D48), Color(0xFFFAF6EE), Color(0xFFFFD84D)),
        IconPressEdition("studio", "Studio Navy", Color(0xFF1E3A8A), Color(0xFFCCFF00), Color(0xFF7CD4FF)),
        IconPressEdition("radio", "Retro Orange", Color(0xFFF97316), Color(0xFF111114), Color(0xFFFAF6EE)),
        IconPressEdition("volt", "Volt Black", Color(0xFF0A0B0F), Color(0xFFD9FF00), Color(0xFF7CD4FF)),
        IconPressEdition("note", "Cream Paper", Color(0xFFFAF6EE), Color(0xFF111114), Color(0xFFFF48B0)),
    )

    /**
     * Renders a crisp 1024x1024 PNG of the customized BOUNZE! icon to the app's Pictures directory.
     */
    fun exportCustomIconPng(
        context: Context,
        edition: IconPressEdition,
        family: IconFamilyStyle,
        pattern: BackdropPattern,
    ): File? = runCatching {
        val sz = 1024
        val bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
        val c = AndroidCanvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = edition.bgColor.toArgb() }
        c.drawRoundRect(RectF(0f, 0f, sz.toFloat(), sz.toFloat()), 220f, 220f, bgPaint)

        // Backdrop Pattern
        val patPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = edition.fgColor.copy(alpha = 0.10f).toArgb()
            strokeWidth = 6f
        }
        when (pattern) {
            BackdropPattern.SWISS_GRID -> {
                var pos = 96f
                while (pos < sz) {
                    c.drawLine(pos, 0f, pos, sz.toFloat(), patPaint)
                    c.drawLine(0f, pos, sz.toFloat(), pos, patPaint)
                    pos += 96f
                }
            }
            BackdropPattern.HALFTONE -> {
                var y = 64f
                while (y < sz) {
                    var x = 64f
                    while (x < sz) {
                        c.drawCircle(x, y, 10f, patPaint)
                        x += 72f
                    }
                    y += 72f
                }
            }
            BackdropPattern.STRIPES -> {
                patPaint.strokeWidth = 22f
                var offset = -sz.toFloat()
                while (offset < sz * 2f) {
                    c.drawLine(offset, 0f, offset + sz, sz.toFloat(), patPaint)
                    offset += 112f
                }
            }
            BackdropPattern.SOLID -> Unit
        }

        // Isometric 3D Neo-Brutal Cube backdrop for CUBE_3D_B or MASCOT_CUBE
        val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF111114.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 28f
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }
        if (family == IconFamilyStyle.CUBE_3D_B || family == IconFamilyStyle.MASCOT_CUBE) {
            // Extruded right side panel + top face + front cube face
            val topFace = AndroidPath().apply {
                moveTo(220f, 290f); lineTo(350f, 180f); lineTo(810f, 180f); lineTo(680f, 290f); close()
            }
            val rightFace = AndroidPath().apply {
                moveTo(680f, 290f); lineTo(810f, 180f); lineTo(810f, 670f); lineTo(680f, 790f); close()
            }
            c.drawPath(topFace, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = edition.accentColor.toArgb() })
            c.drawPath(topFace, inkPaint)
            c.drawPath(rightFace, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = edition.fgColor.toArgb() })
            c.drawPath(rightFace, inkPaint)
            val frontRect = RectF(220f, 290f, 680f, 790f)
            c.drawRoundRect(frontRect, 48f, 48f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = edition.bgColor.toArgb() })
            c.drawRoundRect(frontRect, 48f, 48f, inkPaint)
        }

        // B-Note Glyph
        val fgStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = edition.fgColor.toArgb()
            style = Paint.Style.STROKE
            strokeWidth = if (family == IconFamilyStyle.OUTLINE_B_NOTE) 68f else 108f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val bPath = AndroidPath().apply {
            moveTo(330f, 250f)
            lineTo(330f, 770f)
            lineTo(540f, 770f)
            cubicTo(740f, 770f, 740f, 510f, 540f, 510f)
            lineTo(330f, 510f)
            moveTo(330f, 250f)
            lineTo(510f, 250f)
            cubicTo(680f, 250f, 680f, 490f, 510f, 490f)
        }
        c.drawPath(bPath, fgStroke)
        c.drawCircle(540f, 640f, 62f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = edition.accentColor.toArgb() })

        val dir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.cacheDir
        val outDir = File(dir, "BOUNZE_Icons").apply { mkdirs() }
        val file = File(outDir, "BOUNZE_${edition.aliasId}_${family.id}.png")
        FileOutputStream(file).use { fos -> bmp.compress(Bitmap.CompressFormat.PNG, 100, fos) }
        bmp.recycle()
        file
    }.getOrNull()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BounzeCustomIconForgeCard(
    activeIconId: String,
    onApplyIconId: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val tokens = LocalOrngTokens.current
    var familyIdx by remember { mutableIntStateOf(0) }
    var patternIdx by remember { mutableIntStateOf(1) }
    var maskIdx by remember { mutableIntStateOf(0) } // 0=RoundedSquare, 1=Circle, 2=Squircle
    var darkHomeMock by remember { mutableStateOf(true) }
    var exportNote by remember { mutableStateOf("") }

    val families = BounzeCustomIconForgeCatalog.IconFamilyStyle.values()
    val patterns = BounzeCustomIconForgeCatalog.BackdropPattern.values()
    val selectedEdition = remember(activeIconId) {
        BounzeCustomIconForgeCatalog.editions.firstOrNull { it.aliasId == activeIconId }
            ?: BounzeCustomIconForgeCatalog.editions.first()
    }
    val maskShape = when (maskIdx) {
        1 -> CircleShape
        2 -> RoundedCornerShape(28.dp)
        else -> RoundedCornerShape(18.dp)
    }

    Box(modifier = modifier.fillMaxWidth().padding(end = 3.dp, bottom = 3.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 3.dp, y = 3.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(tokens.shadowColor),
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(tokens.palette.surface)
                .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
                .padding(14.dp),
        ) {
            // Live Simulated Phone Home Screen Dock Preview
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (darkHomeMock) Color(0xFF10131C) else Color(0xFFF3EFE6))
                    .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                    .padding(12.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "HOME SCREEN PREVIEW",
                        color = if (darkHomeMock) Color(0xFFCCFF00) else Color(0xFF111114),
                        fontFamily = tokens.monoFont,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (darkHomeMock) Color(0xFF23283A) else Color(0xFFE5DFD2))
                                .clickable { darkHomeMock = !darkHomeMock }
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = if (darkHomeMock) "DARK WALL" else "LIGHT WALL",
                                color = if (darkHomeMock) Color.White else Color(0xFF111114),
                                fontFamily = tokens.monoFont,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Black,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFFCCFF00))
                                .clickable { maskIdx = (maskIdx + 1) % 3 }
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = when (maskIdx) { 1 -> "CIRCLE"; 2 -> "SQUIRCLE"; else -> "TILE" },
                                color = Color(0xFF111114),
                                fontFamily = tokens.monoFont,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Black,
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(86.dp)
                            .clip(maskShape)
                            .background(selectedEdition.bgColor)
                            .border(2.4.dp, Color(0xFF111114), maskShape)
                            .clickable { maskIdx = (maskIdx + 1) % 3 },
                    ) {
                        BounzeIconMarkGlyph(
                            edition = selectedEdition,
                            family = families[familyIdx],
                            pattern = patterns[patternIdx],
                            modifier = Modifier.fillMaxSize().padding(10.dp),
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedEdition.title,
                            color = if (darkHomeMock) Color.White else Color(0xFF111114),
                            fontFamily = tokens.displayFont,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                        )
                        Text(
                            text = "${families[familyIdx].label} / ${patterns[patternIdx].label}",
                            color = if (darkHomeMock) Color(0xFF94A3B8) else Color(0xFF475569),
                            fontFamily = tokens.monoFont,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFCCFF00))
                                    .border(1.4.dp, Color(0xFF111114), RoundedCornerShape(8.dp))
                                    .clickable { onApplyIconId(selectedEdition.aliasId) }
                                    .padding(horizontal = 9.dp, vertical = 5.dp),
                            ) {
                                Text("APPLY ICON", color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF7CD4FF))
                                    .border(1.4.dp, Color(0xFF111114), RoundedCornerShape(8.dp))
                                    .clickable {
                                        val saved = BounzeCustomIconForgeCatalog.exportCustomIconPng(
                                            context = context,
                                            edition = selectedEdition,
                                            family = families[familyIdx],
                                            pattern = patterns[patternIdx],
                                        )
                                        exportNote = if (saved != null) "Saved 1024px PNG: ${saved.name}" else "Export failed"
                                    }
                                    .padding(horizontal = 9.dp, vertical = 5.dp),
                            ) {
                                Text("EXPORT PNG", color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
                if (exportNote.isNotBlank()) {
                    Text(exportNote, color = Color(0xFFCCFF00), fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                }
            }

            // 5 Icon Families
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            ) {
                families.forEachIndexed { idx, fam ->
                    val active = familyIdx == idx
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) Color(0xFFCCFF00) else tokens.palette.surface2)
                            .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(8.dp))
                            .clickable { familyIdx = idx }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                    ) {
                        Text(fam.label, color = if (active) Color(0xFF111114) else tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black)
                    }
                }
            }

            // 4 Backdrop Press Patterns
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                patterns.forEachIndexed { idx, pat ->
                    val active = patternIdx == idx
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) Color(0xFFFF9DE2) else tokens.palette.surface2)
                            .border(1.5.dp, tokens.palette.borderColor, RoundedCornerShape(8.dp))
                            .clickable { patternIdx = idx }
                            .padding(vertical = 6.dp),
                    ) {
                        Text(pat.label, color = if (active) Color(0xFF111114) else tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black)
                    }
                }
            }

            // 16 Colorway Press Swatches
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                BounzeCustomIconForgeCatalog.editions.forEach { ed ->
                    val active = ed.aliasId == selectedEdition.aliasId
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ed.bgColor)
                            .border(if (active) 3.dp else 1.6.dp, if (active) Color(0xFFCCFF00) else Color(0xFF111114), RoundedCornerShape(12.dp))
                            .clickable { onApplyIconId(ed.aliasId) },
                    ) {
                        BounzeIconMarkGlyph(
                            edition = ed,
                            family = families[familyIdx],
                            pattern = patterns[patternIdx],
                            modifier = Modifier.fillMaxSize().padding(6.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BounzeIconMarkGlyph(
    edition: BounzeCustomIconForgeCatalog.IconPressEdition,
    family: BounzeCustomIconForgeCatalog.IconFamilyStyle,
    pattern: BounzeCustomIconForgeCatalog.BackdropPattern = BounzeCustomIconForgeCatalog.BackdropPattern.SOLID,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val c = Offset(w / 2f, h / 2f)

        // Backdrop Pattern Layer
        val patCol = edition.fgColor.copy(alpha = 0.14f)
        when (pattern) {
            BounzeCustomIconForgeCatalog.BackdropPattern.SWISS_GRID -> {
                val step = w / 4f
                for (i in 1..3) {
                    drawLine(patCol, Offset(i * step, 0f), Offset(i * step, h), strokeWidth = 1.4f)
                    drawLine(patCol, Offset(0f, i * step), Offset(w, i * step), strokeWidth = 1.4f)
                }
            }
            BounzeCustomIconForgeCatalog.BackdropPattern.HALFTONE -> {
                val step = w / 4f
                for (y in 0..4) for (x in 0..4) {
                    drawCircle(patCol, w * 0.03f, Offset(x * step, y * step))
                }
            }
            BounzeCustomIconForgeCatalog.BackdropPattern.STRIPES -> {
                for (i in -2..4) {
                    drawLine(patCol, Offset(i * w * 0.28f, 0f), Offset(i * w * 0.28f + h, h), strokeWidth = w * 0.06f)
                }
            }
            BounzeCustomIconForgeCatalog.BackdropPattern.SOLID -> Unit
        }

        // 3D Neo-Brutal Isometric Cube base for CUBE_3D_B & MASCOT_CUBE
        if (family == BounzeCustomIconForgeCatalog.IconFamilyStyle.CUBE_3D_B ||
            family == BounzeCustomIconForgeCatalog.IconFamilyStyle.MASCOT_CUBE
        ) {
            val topFace = Path().apply {
                moveTo(w * 0.12f, h * 0.26f)
                lineTo(w * 0.30f, h * 0.10f)
                lineTo(w * 0.88f, h * 0.10f)
                lineTo(w * 0.70f, h * 0.26f)
                close()
            }
            val rightFace = Path().apply {
                moveTo(w * 0.70f, h * 0.26f)
                lineTo(w * 0.88f, h * 0.10f)
                lineTo(w * 0.88f, h * 0.72f)
                lineTo(w * 0.70f, h * 0.88f)
                close()
            }
            drawPath(topFace, edition.accentColor)
            drawPath(topFace, Color(0xFF111114), style = Stroke(width = w * 0.045f, join = StrokeJoin.Round))
            drawPath(rightFace, edition.fgColor)
            drawPath(rightFace, Color(0xFF111114), style = Stroke(width = w * 0.045f, join = StrokeJoin.Round))
            drawRoundRect(
                color = edition.bgColor,
                topLeft = Offset(w * 0.12f, h * 0.26f),
                size = Size(w * 0.58f, h * 0.62f),
                cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
            )
            drawRoundRect(
                color = Color(0xFF111114),
                topLeft = Offset(w * 0.12f, h * 0.26f),
                size = Size(w * 0.58f, h * 0.62f),
                cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                style = Stroke(width = w * 0.045f),
            )
            if (family == BounzeCustomIconForgeCatalog.IconFamilyStyle.MASCOT_CUBE) {
                // Cute Bounzy face on front cube face + B-Note emblem on right isometric side!
                drawCircle(edition.fgColor, w * 0.052f, Offset(w * 0.29f, h * 0.50f))
                val wink = Path().apply {
                    moveTo(w * 0.45f, h * 0.52f)
                    quadraticTo(w * 0.51f, h * 0.43f, w * 0.57f, h * 0.52f)
                }
                drawPath(wink, edition.fgColor, style = Stroke(width = w * 0.042f, cap = StrokeCap.Round))
                val smile = Path().apply {
                    moveTo(w * 0.30f, h * 0.64f)
                    quadraticTo(w * 0.41f, h * 0.74f, w * 0.52f, h * 0.64f)
                }
                drawPath(smile, edition.fgColor, style = Stroke(width = w * 0.042f, cap = StrokeCap.Round))
                // Mini accent note dot on the right extruded face
                drawCircle(edition.accentColor, w * 0.055f, Offset(w * 0.79f, h * 0.54f))
                return@Canvas
            }
        }

        if (family == BounzeCustomIconForgeCatalog.IconFamilyStyle.CASSETTE_CREST) {
            drawRoundRect(edition.fgColor, Offset(w * 0.08f, h * 0.22f), Size(w * 0.84f, h * 0.56f), CornerRadius(w * 0.12f, w * 0.12f))
            drawRoundRect(edition.bgColor, Offset(w * 0.16f, h * 0.30f), Size(w * 0.68f, h * 0.24f), CornerRadius(w * 0.06f, w * 0.06f))
            drawCircle(edition.accentColor, w * 0.09f, Offset(w * 0.34f, h * 0.42f))
            drawCircle(edition.accentColor, w * 0.09f, Offset(w * 0.66f, h * 0.42f))
            drawCircle(edition.fgColor, w * 0.035f, Offset(w * 0.34f, h * 0.42f))
            drawCircle(edition.fgColor, w * 0.035f, Offset(w * 0.66f, h * 0.42f))
            drawRoundRect(edition.accentColor, Offset(w * 0.28f, h * 0.62f), Size(w * 0.44f, h * 0.10f), CornerRadius(w * 0.04f, w * 0.04f))
            return@Canvas
        }
        if (family == BounzeCustomIconForgeCatalog.IconFamilyStyle.EQ_MONOGRAM) {
            val heights = floatArrayOf(0.42f, 0.78f, 0.62f, 0.88f, 0.48f)
            val barW = w * 0.115f
            val gap = w * 0.055f
            val startX = (w - (barW * 5f + gap * 4f)) * 0.5f
            heights.forEachIndexed { idx, hf ->
                val bh = h * 0.72f * hf
                val x = startX + idx * (barW + gap)
                val col = if (idx == 1 || idx == 3) edition.accentColor else edition.fgColor
                drawRoundRect(col, Offset(x, h * 0.86f - bh), Size(barW, bh), CornerRadius(barW * 0.5f, barW * 0.5f))
            }
            return@Canvas
        }
        if (family == BounzeCustomIconForgeCatalog.IconFamilyStyle.HOLO_CD_DISC) {
            val rad = size.minDimension * 0.46f
            drawCircle(
                brush = androidx.compose.ui.graphics.Brush.sweepGradient(
                    listOf(Color(0xFF7CD4FF), Color(0xFFFF9DE2), Color(0xFFCCFF00), Color(0xFFA78BFA), Color(0xFF7CD4FF)),
                    center = c
                ),
                radius = rad,
                center = c
            )
            drawCircle(edition.fgColor, rad, c, style = Stroke(width = w * 0.045f))
            drawCircle(edition.bgColor, rad * 0.34f, c)
            drawCircle(edition.fgColor, rad * 0.16f, c)
            return@Canvas
        }
        if (family == BounzeCustomIconForgeCatalog.IconFamilyStyle.GOLD_VINYL_SLEEVE) {
            val rad = size.minDimension * 0.42f
            drawCircle(Color(0xFF14161D), rad, Offset(w * 0.60f, h * 0.50f))
            drawCircle(Color(0xFFFFD84D), rad * 0.38f, Offset(w * 0.60f, h * 0.50f))
            drawCircle(Color(0xFF14161D), rad * 0.12f, Offset(w * 0.60f, h * 0.50f))
            drawRoundRect(edition.accentColor, Offset(w * 0.08f, h * 0.14f), Size(w * 0.50f, h * 0.72f), CornerRadius(w * 0.07f, w * 0.07f))
            drawRoundRect(edition.fgColor, Offset(w * 0.08f, h * 0.14f), Size(w * 0.50f, h * 0.72f), CornerRadius(w * 0.07f, w * 0.07f), style = Stroke(width = w * 0.045f))
            return@Canvas
        }
        if (family == BounzeCustomIconForgeCatalog.IconFamilyStyle.LIQUID_GLASS_B) {
            drawRoundRect(
                brush = androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.34f), Color.Transparent, edition.accentColor.copy(alpha = 0.28f))
                ),
                topLeft = Offset(w * 0.04f, h * 0.04f),
                size = Size(w * 0.92f, h * 0.92f),
                cornerRadius = CornerRadius(w * 0.22f, w * 0.22f)
            )
        }
        if (family == BounzeCustomIconForgeCatalog.IconFamilyStyle.VINYL_B_EMBLEM) {
            drawCircle(edition.fgColor.copy(alpha = 0.18f), size.minDimension * 0.48f, c)
            drawCircle(edition.fgColor, size.minDimension * 0.46f, c, style = Stroke(width = w * 0.06f))
        }

        // Signature B-Note geometric music stem + twin rounded note bowls
        val isCubeB = family == BounzeCustomIconForgeCatalog.IconFamilyStyle.CUBE_3D_B
        val xOff = if (isCubeB) -w * 0.08f else 0f
        val yOff = if (isCubeB) h * 0.07f else 0f
        val sc = if (isCubeB) 0.72f else 1f
        val strokeW = w * 0.14f * sc
        val stemX = w * 0.28f * sc + xOff + (if (isCubeB) w * 0.08f else 0f)
        val bPath = Path().apply {
            moveTo(stemX, h * 0.14f * sc + yOff + (if (isCubeB) h * 0.18f else 0f))
            lineTo(stemX, h * 0.86f * sc + yOff + (if (isCubeB) h * 0.14f else 0f))
            lineTo(w * 0.56f * sc + xOff + (if (isCubeB) w * 0.08f else 0f), h * 0.86f * sc + yOff + (if (isCubeB) h * 0.14f else 0f))
            cubicTo(
                w * 0.86f * sc + xOff + (if (isCubeB) w * 0.08f else 0f), h * 0.86f * sc + yOff + (if (isCubeB) h * 0.14f else 0f),
                w * 0.86f * sc + xOff + (if (isCubeB) w * 0.08f else 0f), h * 0.50f * sc + yOff + (if (isCubeB) h * 0.16f else 0f),
                w * 0.56f * sc + xOff + (if (isCubeB) w * 0.08f else 0f), h * 0.50f * sc + yOff + (if (isCubeB) h * 0.16f else 0f),
            )
            lineTo(stemX, h * 0.50f * sc + yOff + (if (isCubeB) h * 0.16f else 0f))
            moveTo(stemX, h * 0.14f * sc + yOff + (if (isCubeB) h * 0.18f else 0f))
            lineTo(w * 0.52f * sc + xOff + (if (isCubeB) w * 0.08f else 0f), h * 0.14f * sc + yOff + (if (isCubeB) h * 0.18f else 0f))
            cubicTo(
                w * 0.78f * sc + xOff + (if (isCubeB) w * 0.08f else 0f), h * 0.14f * sc + yOff + (if (isCubeB) h * 0.18f else 0f),
                w * 0.78f * sc + xOff + (if (isCubeB) w * 0.08f else 0f), h * 0.48f * sc + yOff + (if (isCubeB) h * 0.16f else 0f),
                w * 0.52f * sc + xOff + (if (isCubeB) w * 0.08f else 0f), h * 0.48f * sc + yOff + (if (isCubeB) h * 0.16f else 0f),
            )
        }
        val style = Stroke(
            width = if (family == BounzeCustomIconForgeCatalog.IconFamilyStyle.OUTLINE_B_NOTE) strokeW * 0.72f else strokeW,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )
        drawPath(bPath, color = edition.fgColor, style = style)
        drawCircle(
            color = edition.accentColor,
            radius = w * 0.10f * sc,
            center = Offset(w * 0.54f * sc + xOff + (if (isCubeB) w * 0.08f else 0f), h * 0.68f * sc + yOff + (if (isCubeB) h * 0.15f else 0f)),
        )
    }
}
