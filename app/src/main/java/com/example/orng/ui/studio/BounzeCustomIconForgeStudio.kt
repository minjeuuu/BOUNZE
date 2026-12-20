package com.example.orng.ui.studio

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalOrngTokens

/**
 * Interactive Customizable Launcher Icon Forge for BOUNZE!.
 *
 * Lets users combine 3 authentic icon families (B-Note Classic Mark, Brutalist Outline Mark,
 * Vinyl B-Note Emblem) with 16 Neo-Editorial Brutalist colorways and preview Android adaptive
 * launcher shapes (Squircle, Circle, Rounded Square) in real time before applying.
 */
object BounzeCustomIconForgeCatalog {

    enum class IconFamilyStyle(val label: String) {
        SOLID_B_NOTE("B-Note Solid"),
        OUTLINE_B_NOTE("B-Note Outline"),
        VINYL_B_EMBLEM("Vinyl Disc Mark"),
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BounzeCustomIconForgeCard(
    activeIconId: String,
    onApplyIconId: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    var familyIdx by remember { mutableIntStateOf(0) }
    var maskIdx by remember { mutableIntStateOf(0) } // 0=RoundedSquare, 1=Circle, 2=Squircle
    val families = BounzeCustomIconForgeCatalog.IconFamilyStyle.values()
    val selectedEdition = remember(activeIconId) {
        BounzeCustomIconForgeCatalog.editions.firstOrNull { it.aliasId == activeIconId }
            ?: BounzeCustomIconForgeCatalog.editions.first()
    }
    val maskShape = when (maskIdx) {
        1 -> CircleShape
        2 -> RoundedCornerShape(26.dp)
        else -> RoundedCornerShape(18.dp)
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(tokens.palette.surface)
            .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
            .padding(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            // Live Large Adaptive Icon Preview
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(84.dp)
                    .clip(maskShape)
                    .background(selectedEdition.bgColor)
                    .border(2.4.dp, Color(0xFF111114), maskShape)
                    .clickable { maskIdx = (maskIdx + 1) % 3 },
            ) {
                BounzeIconMarkGlyph(
                    edition = selectedEdition,
                    family = families[familyIdx],
                    modifier = Modifier.fillMaxSize().padding(14.dp),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                Text("APP ICON FORGE", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                Text(selectedEdition.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 18.sp, fontWeight = FontWeight.Black)
                Text("Tap icon preview to test Circle / Squircle / Tile mask", color = tokens.palette.inkMuted, fontSize = 11.sp)
            }
        }

        // Family switcher
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            families.forEachIndexed { idx, fam ->
                val active = familyIdx == idx
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) Color(0xFFCCFF00) else tokens.palette.surface2)
                        .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(8.dp))
                        .clickable { familyIdx = idx }
                        .padding(vertical = 7.dp),
                ) {
                    Text(fam.label, color = if (active) Color(0xFF111114) else tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black)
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
                        modifier = Modifier.fillMaxSize().padding(8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun BounzeIconMarkGlyph(
    edition: BounzeCustomIconForgeCatalog.IconPressEdition,
    family: BounzeCustomIconForgeCatalog.IconFamilyStyle,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val c = Offset(w / 2f, h / 2f)

        if (family == BounzeCustomIconForgeCatalog.IconFamilyStyle.VINYL_B_EMBLEM) {
            drawCircle(edition.fgColor.copy(alpha = 0.18f), size.minDimension * 0.48f, c)
            drawCircle(edition.fgColor, size.minDimension * 0.46f, c, style = Stroke(width = w * 0.06f))
        }

        // Signature B-Note geometric music stem + twin rounded note bowls
        val strokeW = w * 0.14f
        val stemX = w * 0.28f
        val bPath = Path().apply {
            moveTo(stemX, h * 0.14f)
            lineTo(stemX, h * 0.86f)
            lineTo(w * 0.56f, h * 0.86f)
            cubicTo(w * 0.86f, h * 0.86f, w * 0.86f, h * 0.50f, w * 0.56f, h * 0.50f)
            lineTo(stemX, h * 0.50f)
            moveTo(stemX, h * 0.14f)
            lineTo(w * 0.52f, h * 0.14f)
            cubicTo(w * 0.78f, h * 0.14f, w * 0.78f, h * 0.48f, w * 0.52f, h * 0.48f)
        }
        val style = Stroke(
            width = if (family == BounzeCustomIconForgeCatalog.IconFamilyStyle.OUTLINE_B_NOTE) strokeW * 0.72f else strokeW,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )
        drawPath(bPath, color = edition.fgColor, style = style)
        // Accent eighth-note head dot in bottom bowl
        drawCircle(
            color = edition.accentColor,
            radius = w * 0.10f,
            center = Offset(w * 0.54f, h * 0.68f),
        )
    }
}
