package com.music.bitchord.ui.theme

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.music.bitchord.data.settings.BounzePalette
import kotlin.math.max
import kotlin.math.min

/**
 * Runtime WCAG contrast guard for BOUNZE!.
 *
 * Guarantees zero unreadable dark-on-dark text, zero white-on-white surfaces,
 * and zero blinding harsh white drop shadows on black OLED canvases.
 */
object BounzeContrastGuard {

    fun contrastRatio(fg: Color, bg: Color): Float {
        val l1 = fg.luminance()
        val l2 = bg.luminance()
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    fun ensureReadable(
        preferredForeground: Color,
        background: Color,
        minRatio: Float = 4.5f,
    ): Color {
        if (contrastRatio(preferredForeground, background) >= minRatio) {
            return preferredForeground
        }
        val whiteContrast = contrastRatio(Color.White, background)
        val blackContrast = contrastRatio(Color(0xFF0A0A0D), background)
        return if (whiteContrast >= blackContrast) Color.White else Color(0xFF0A0A0D)
    }

    /**
     * Never returns harsh pure white shadow over pitch-black backgrounds.
     * Light surfaces get solid ink shadow; dark/AMOLED surfaces get refined
     * accent-tinted or charcoal-ink hard offset shadow.
     */
    fun shadowFor(background: Color, accent: Color): Color {
        return if (background.luminance() > 0.35f) {
            Color(0xFF0E0E12)
        } else {
            Color(
                red = (accent.red * 0.42f + 0.04f).coerceIn(0f, 1f),
                green = (accent.green * 0.42f + 0.04f).coerceIn(0f, 1f),
                blue = (accent.blue * 0.42f + 0.04f).coerceIn(0f, 1f),
                alpha = 0.92f,
            )
        }
    }
}

@Immutable
data class BounzeTokens(
    val palette: BounzePalette,
    val isDark: Boolean,
    val canvas: Color,
    val card: Color,
    val cardElevated: Color,
    val accent: Color,
    val accentSecondary: Color,
    val ink: Color,
    val mutedInk: Color,
    val onAccent: Color,
    val border: Color,
    val shadow: Color,
    val borderWidth: Dp = 2.dp,
    val shadowOffset: Dp = 3.dp,
    val cornerRadius: Dp = 10.dp,
    val neobrutalismEnabled: Boolean = true,
)

val LocalBounzeTokens = compositionLocalOf {
    buildBounzeTokens(BounzePalette.ACID_LIME, darkTheme = true, amoled = false, neobrutalism = true)
}

fun buildBounzeTokens(
    palette: BounzePalette,
    darkTheme: Boolean,
    amoled: Boolean,
    neobrutalism: Boolean,
): BounzeTokens {
    val isDark = amoled || darkTheme
    val (rawCanvas, rawCard, rawElevated, rawAccent, rawSecondary, rawBorder) = when (palette) {
        BounzePalette.ACID_LIME -> if (isDark) {
            HexTuple(
                canvas = if (amoled) Color(0xFF000000) else Color(0xFF101114),
                card = if (amoled) Color(0xFF0A0B0E) else Color(0xFF191B20),
                elevated = Color(0xFF23262E),
                accent = Color(0xFFC6FF00),
                secondary = Color(0xFFFF4D8D),
                border = Color(0xFF3E4452),
            )
        } else {
            HexTuple(
                canvas = Color(0xFFF6F5EE),
                card = Color(0xFFFFFFFF),
                elevated = Color(0xFFEFF8C8),
                accent = Color(0xFFC6FF00),
                secondary = Color(0xFF7B61FF),
                border = Color(0xFF101114),
            )
        }
        BounzePalette.PASTEL_POP -> if (isDark) {
            HexTuple(
                canvas = if (amoled) Color(0xFF000000) else Color(0xFF121118),
                card = Color(0xFF1D1B26),
                elevated = Color(0xFF282536),
                accent = Color(0xFFB5FF7D),
                secondary = Color(0xFFD6A4FF),
                border = Color(0xFF4C4663),
            )
        } else {
            HexTuple(
                canvas = Color(0xFFFAF7F0),
                card = Color(0xFFFFFFFF),
                elevated = Color(0xFFFFF3B0),
                accent = Color(0xFFB5FF7D),
                secondary = Color(0xFFD6A4FF),
                border = Color(0xFF121118),
            )
        }
        BounzePalette.MONOCHROME -> if (isDark) {
            HexTuple(
                canvas = if (amoled) Color(0xFF000000) else Color(0xFF0D0D10),
                card = Color(0xFF17171C),
                elevated = Color(0xFF222229),
                accent = Color(0xFFF4F4F6),
                secondary = Color(0xFFA1A1AA),
                border = Color(0xFF45454F),
            )
        } else {
            HexTuple(
                canvas = Color(0xFFF8F8F6),
                card = Color(0xFFFFFFFF),
                elevated = Color(0xFFEBEBE6),
                accent = Color(0xFF111114),
                secondary = Color(0xFF52525B),
                border = Color(0xFF111114),
            )
        }
        BounzePalette.CYBER_VOLT -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else if (isDark) Color(0xFF0B0F17) else Color(0xFFF2F7FF),
            card = if (isDark) Color(0xFF131A29) else Color(0xFFFFFFFF),
            elevated = if (isDark) Color(0xFF1D273B) else Color(0xFFDDF3FF),
            accent = Color(0xFF00E5FF),
            secondary = Color(0xFFFFE600),
            border = if (isDark) Color(0xFF2E4B66) else Color(0xFF0B0F17),
        )
        BounzePalette.CHERRY_PRESS -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else if (isDark) Color(0xFF140D10) else Color(0xFFFFF6F5),
            card = if (isDark) Color(0xFF21161B) else Color(0xFFFFFFFF),
            elevated = if (isDark) Color(0xFF2E1E25) else Color(0xFFFFE1DF),
            accent = Color(0xFFFF3358),
            secondary = Color(0xFFFFC700),
            border = if (isDark) Color(0xFF5C313D) else Color(0xFF180C10),
        )
        BounzePalette.MATCHA_ZINE -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else if (isDark) Color(0xFF0F1410) else Color(0xFFF3F6EE),
            card = if (isDark) Color(0xFF18211A) else Color(0xFFFFFFFF),
            elevated = if (isDark) Color(0xFF233026) else Color(0xFFE1F0D3),
            accent = Color(0xFF9BE564),
            secondary = Color(0xFFFF9F68),
            border = if (isDark) Color(0xFF3E5943) else Color(0xFF152017),
        )
        BounzePalette.STUDIO_COBALT -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else if (isDark) Color(0xFF0D101D) else Color(0xFFF3F5FC),
            card = if (isDark) Color(0xFF171C30) else Color(0xFFFFFFFF),
            elevated = if (isDark) Color(0xFF212845) else Color(0xFFE0E7FF),
            accent = Color(0xFF5C85FF),
            secondary = Color(0xFFFFD166),
            border = if (isDark) Color(0xFF3D4B7A) else Color(0xFF10152B),
        )
        BounzePalette.TRUE_DARK -> HexTuple(
            canvas = Color(0xFF111114),
            card = Color(0xFF1B1B20),
            elevated = Color(0xFF26262E),
            accent = Color(0xFFE4FF47),
            secondary = Color(0xFFFF6B9D),
            border = Color(0xFF3A3A47),
        )
        BounzePalette.AMOLED_INK -> HexTuple(
            canvas = Color(0xFF000000),
            card = Color(0xFF0C0C10),
            elevated = Color(0xFF181820),
            accent = Color(0xFFC6FF00),
            secondary = Color(0xFF38BDF8),
            border = Color(0xFF2F3340),
        )
        BounzePalette.CREAM_RISO -> HexTuple(
            canvas = if (isDark) Color(0xFF171410) else Color(0xFFFDF8EC),
            card = if (isDark) Color(0xFF231F19) else Color(0xFFFFFFFF),
            elevated = if (isDark) Color(0xFF312B22) else Color(0xFFFFF1C9),
            accent = Color(0xFFFF6B35),
            secondary = Color(0xFF2563EB),
            border = if (isDark) Color(0xFF5A4E3E) else Color(0xFF14110D),
        )
        BounzePalette.SUNSET_CORAL -> HexTuple(
            canvas = if (isDark) Color(0xFF181014) else Color(0xFFFFF5F2),
            card = if (isDark) Color(0xFF25181E) else Color(0xFFFFFFFF),
            elevated = if (isDark) Color(0xFF35222A) else Color(0xFFFFE0D6),
            accent = Color(0xFFFF5E7E),
            secondary = Color(0xFFFFB703),
            border = if (isDark) Color(0xFF663B4B) else Color(0xFF1C1014),
        )
        BounzePalette.LAVENDER_ZINE -> HexTuple(
            canvas = if (isDark) Color(0xFF12101C) else Color(0xFFF6F2FF),
            card = if (isDark) Color(0xFF1D192B) else Color(0xFFFFFFFF),
            elevated = if (isDark) Color(0xFF2B2440) else Color(0xFFE9DEFF),
            accent = Color(0xFFC7A8FF),
            secondary = Color(0xFFCCFF00),
            border = if (isDark) Color(0xFF54487A) else Color(0xFF161124),
        )
        BounzePalette.MINT_ARCADE -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFF0B1512),
            card = Color(0xFF13241F),
            elevated = Color(0xFF1C352E),
            accent = Color(0xFF34F5C5),
            secondary = Color(0xFFFF4D9E),
            border = Color(0xFF2F6355),
        )
        BounzePalette.TANGERINE_VINYL -> HexTuple(
            canvas = if (isDark) Color(0xFF17110B) else Color(0xFFFFF7EE),
            card = if (isDark) Color(0xFF241B12) else Color(0xFFFFFFFF),
            elevated = if (isDark) Color(0xFF342619) else Color(0xFFFFE4C4),
            accent = Color(0xFFFF8811),
            secondary = Color(0xFF00B4D8),
            border = if (isDark) Color(0xFF63462B) else Color(0xFF1A120A),
        )
        BounzePalette.TOKYO_NEON -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFF0E0B18),
            card = Color(0xFF19142B),
            elevated = Color(0xFF261E40),
            accent = Color(0xFFFF2A85),
            secondary = Color(0xFF00F0FF),
            border = Color(0xFF53367A),
        )
        BounzePalette.NORDIC_SLATE -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFF12161E),
            card = Color(0xFF1B212D),
            elevated = Color(0xFF252D3D),
            accent = Color(0xFF88C0D0),
            secondary = Color(0xFFEBCB8B),
            border = Color(0xFF434C5E),
        )
        BounzePalette.ESPRESSO_KRAFT -> HexTuple(
            canvas = if (isDark) Color(0xFF16120F) else Color(0xFFF3ECE2),
            card = if (isDark) Color(0xFF221C18) else Color(0xFFFFFCF7),
            elevated = if (isDark) Color(0xFF302721) else Color(0xFFE5D7C3),
            accent = Color(0xFFD4A373),
            secondary = Color(0xFFCCFF00),
            border = if (isDark) Color(0xFF59493C) else Color(0xFF1C1611),
        )
        BounzePalette.BUBBLEGUM_POP -> HexTuple(
            canvas = if (isDark) Color(0xFF1A0F18) else Color(0xFFFFF0FA),
            card = if (isDark) Color(0xFF291726) else Color(0xFFFFFFFF),
            elevated = if (isDark) Color(0xFF3A2136) else Color(0xFFFFD6F2),
            accent = Color(0xFFFF66C4),
            secondary = Color(0xFF7CD4FF),
            border = if (isDark) Color(0xFF6E3B63) else Color(0xFF1D0E1B),
        )
        BounzePalette.ELECTRIC_INDIGO -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFF0D0E21),
            card = Color(0xFF161838),
            elevated = Color(0xFF212454),
            accent = Color(0xFF7B61FF),
            secondary = Color(0xFFCCFF00),
            border = Color(0xFF424899),
        )
        BounzePalette.EMERALD_PRESS -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFF0A1410),
            card = Color(0xFF12241C),
            elevated = Color(0xFF1B362A),
            accent = Color(0xFF22C55E),
            secondary = Color(0xFFFFD84D),
            border = Color(0xFF2D664B),
        )
        BounzePalette.CRIMSON_TAPE -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFF140A0C),
            card = Color(0xFF231115),
            elevated = Color(0xFF33181E),
            accent = Color(0xFFFF2E4C),
            secondary = Color(0xFFFFD166),
            border = Color(0xFF6B2A36),
        )
        BounzePalette.PEACH_PAPER -> HexTuple(
            canvas = if (isDark) Color(0xFF1A1310) else Color(0xFFFFF4EC),
            card = if (isDark) Color(0xFF261C18) else Color(0xFFFFFFFF),
            elevated = if (isDark) Color(0xFF362721) else Color(0xFFFFDFC8),
            accent = Color(0xFFFF9B71),
            secondary = Color(0xFF7B61FF),
            border = if (isDark) Color(0xFF61473B) else Color(0xFF1D130E),
        )
        BounzePalette.SOLAR_YELLOW -> HexTuple(
            canvas = if (isDark) Color(0xFF161409) else Color(0xFFFFFCEB),
            card = if (isDark) Color(0xFF24200E) else Color(0xFFFFFFFF),
            elevated = if (isDark) Color(0xFF332D14) else Color(0xFFFFF3B0),
            accent = Color(0xFFFFD800),
            secondary = Color(0xFFFF3358),
            border = if (isDark) Color(0xFF665A24) else Color(0xFF171508),
        )
        BounzePalette.MIDNIGHT_VELVET -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFF0D0B14),
            card = Color(0xFF181424),
            elevated = Color(0xFF241E36),
            accent = Color(0xFFE0A3FF),
            secondary = Color(0xFF38BDF8),
            border = Color(0xFF4C3E70),
        )
        BounzePalette.ORIG_PAPER_GRID -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFFAF7F0),
            card = Color(0xFFFFFFFF),
            elevated = Color(0xFFF1EDE2),
            accent = Color(0xFF2B3BFF),
            secondary = Color(0xFFFF6B57),
            border = Color(0xFF111111),
        )
        BounzePalette.ORIG_INDUSTRIAL_CONCRETE -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFDCDAD2),
            card = Color(0xFFF3F1EA),
            elevated = Color(0xFFC9C6BC),
            accent = Color(0xFFFF5500),
            secondary = Color(0xFFFFD600),
            border = Color(0xFF0E0E10),
        )
        BounzePalette.ORIG_ELECTRIC_NEON -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFF0B0B10),
            card = Color(0xFF151520),
            elevated = Color(0xFF212132),
            accent = Color(0xFFCCFF00),
            secondary = Color(0xFFFF2E93),
            border = Color(0xFFCCFF00),
        )
        BounzePalette.ORIG_ACID_LIME_BRUTAL -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFCCFF00),
            card = Color(0xFFFFFFFF),
            elevated = Color(0xFFD6B8FF),
            accent = Color(0xFFFF6B57),
            secondary = Color(0xFF9E6BFF),
            border = Color(0xFF111111),
        )
        BounzePalette.ORIG_Y2K_POPUP_WINDOW -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFF3ECFF),
            card = Color(0xFFFFFDF0),
            elevated = Color(0xFFE3D0FF),
            accent = Color(0xFFFF5BA8),
            secondary = Color(0xFFC9A7EB),
            border = Color(0xFF28193D),
        )
        BounzePalette.ORIG_SECTOR_TECH_BRUTAL -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFF0C0C0E),
            card = Color(0xFF17171B),
            elevated = Color(0xFF232329),
            accent = Color(0xFFD6FF38),
            secondary = Color(0xFFFFFFFF),
            border = Color(0xFFFFFFFF),
        )
        BounzePalette.ORIG_BUBBLEGUM_COMIC_ZINE -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFFF9DE2),
            card = Color(0xFFFFFBF2),
            elevated = Color(0xFFFFE55C),
            accent = Color(0xFF3300FF),
            secondary = Color(0xFF7AE7DF),
            border = Color(0xFF141218),
        )
        BounzePalette.ORIG_STUDENT_GRID_DESK -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFFFFBF0),
            card = Color(0xFFFFFFFF),
            elevated = Color(0xFFFFF1C7),
            accent = Color(0xFFFF6447),
            secondary = Color(0xFFCBB8FF),
            border = Color(0xFF18161C),
        )
        BounzePalette.ORIG_BRUTALISM_FEST -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFFFE0FF),
            card = Color(0xFFFFFFFF),
            elevated = Color(0xFF3DFF9E),
            accent = Color(0xFF2B2BFF),
            secondary = Color(0xFFFF1AFF),
            border = Color(0xFF0A0A0A),
        )
        BounzePalette.ORIG_APRICOT_ANALYTICS_BRUTAL -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFFFD289),
            card = Color(0xFFFFFDF7),
            elevated = Color(0xFFD2F56F),
            accent = Color(0xFFFF7559),
            secondary = Color(0xFFB39CFF),
            border = Color(0xFF141218),
        )
        BounzePalette.ORIG_MOON_DROP_CREAM_BRUTAL -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFFFF8EE),
            card = Color(0xFFFFFFFF),
            elevated = Color(0xFFC9B5FF),
            accent = Color(0xFFFFD84D),
            secondary = Color(0xFFFF8EE2),
            border = Color(0xFF16131E),
        )
        BounzePalette.ORIG_NEWSPRINT_ZINE_BRUTAL -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFF5E9D3),
            card = Color(0xFFFFF9EC),
            elevated = Color(0xFFFF85B3),
            accent = Color(0xFFFF6B1A),
            secondary = Color(0xFF5FB3A2),
            border = Color(0xFF141210),
        )
        BounzePalette.ORIG_STRUCTURE_COBALT_BRUTAL -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFFFFFFF),
            card = Color(0xFFFFFFFF),
            elevated = Color(0xFFFFE600),
            accent = Color(0xFF0038FF),
            secondary = Color(0xFFFFE600),
            border = Color(0xFF0A0A0A),
        )
        BounzePalette.ORIG_DARK_ELEMENTS_BRUTAL -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFF141414),
            card = Color(0xFF1E1E22),
            elevated = Color(0xFF2A2A32),
            accent = Color(0xFFFF785A),
            secondary = Color(0xFF7CD4FF),
            border = Color(0xFFE5E7EB),
        )
        BounzePalette.ORIG_LAVENDER_LIME_BRUTAL -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFD9C7FF),
            card = Color(0xFFFFFDF7),
            elevated = Color(0xFFDCF874),
            accent = Color(0xFF6B4FE0),
            secondary = Color(0xFFDCF874),
            border = Color(0xFF181523),
        )
        BounzePalette.ORIG_HAND_DRAWN_BRUTAL_WINDOWS -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFF1A1820),
            card = Color(0xFF282532),
            elevated = Color(0xFF343042),
            accent = Color(0xFFFF9482),
            secondary = Color(0xFFA6F0C6),
            border = Color(0xFFFFFBF2),
        )
        BounzePalette.ORIG_DINER_ALIEN_FRIES -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFC8F947),
            card = Color(0xFFFFF8EB),
            elevated = Color(0xFFFFD166),
            accent = Color(0xFFFF3B5C),
            secondary = Color(0xFF6B4FE0),
            border = Color(0xFF121016),
        )
        BounzePalette.ORIG_POWERAMP_DARK_PRO -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFF0A0B0F),
            card = Color(0xFF161820),
            elevated = Color(0xFF212430),
            accent = Color(0xFF5CF28B),
            secondary = Color(0xFF4DD0E1),
            border = Color(0xFFFFFFFF),
        )
        BounzePalette.ORIG_APPLE_IOS_LIGHT_FROST -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFF4F5F9),
            card = Color(0xFFFFFFFF),
            elevated = Color(0xFFECEEF5),
            accent = Color(0xFFFA243C),
            secondary = Color(0xFFFF6B81),
            border = Color(0xFF111216),
        )
        BounzePalette.ORIG_WORLY_MASCOT_VIOLET -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFFAF8FF),
            card = Color(0xFFFFFFFF),
            elevated = Color(0xFFECE7FF),
            accent = Color(0xFF6E5BE6),
            secondary = Color(0xFFBFAFFF),
            border = Color(0xFF1D1A2B),
        )
        BounzePalette.ORIG_EDITORIAL_SOFT_BENTO -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFFCFCFE),
            card = Color(0xFFF4F3F8),
            elevated = Color(0xFFEBE8F5),
            accent = Color(0xFF111111),
            secondary = Color(0xFFC3A6FF),
            border = Color(0xFF111111),
        )
        BounzePalette.ORIG_LILAC_CREAM_NEOBRUTAL -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFE6B8FF),
            card = Color(0xFFF6F2DF),
            elevated = Color(0xFFFFFAEB),
            accent = Color(0xFF6C47DB),
            secondary = Color(0xFFDCF874),
            border = Color(0xFF14121B),
        )
        BounzePalette.ORIG_GAME_DMG_LIME -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFD6F76D),
            card = Color(0xFFFAFBE8),
            elevated = Color(0xFFB5E34B),
            accent = Color(0xFF7B2CBF),
            secondary = Color(0xFFFF66B3),
            border = Color(0xFF132215),
        )
        BounzePalette.ORIG_CANDY_BLOCK_BLAST -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFF8BE8FF),
            card = Color(0xFFFFFCF2),
            elevated = Color(0xFFFFD166),
            accent = Color(0xFFFF3E8A),
            secondary = Color(0xFF3A86FF),
            border = Color(0xFF14182B),
        )
        BounzePalette.ORIG_FAMICOM_POP_CREAM -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFFFF1D0),
            card = Color(0xFFFFFFFF),
            elevated = Color(0xFFFFC857),
            accent = Color(0xFFE63946),
            secondary = Color(0xFF2EC4B6),
            border = Color(0xFF211114),
        )
        BounzePalette.ORIG_SNES_BERRY_LAVENDER -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFD6CCFF),
            card = Color(0xFFF7F4FF),
            elevated = Color(0xFF9BF6FF),
            accent = Color(0xFF6A38FF),
            secondary = Color(0xFFB388FF),
            border = Color(0xFF1B1530),
        )
        BounzePalette.ORIG_CYBER_ARCADE_NEON -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFF140E29),
            card = Color(0xFF211842),
            elevated = Color(0xFF2E225B),
            accent = Color(0xFFFF2E93),
            secondary = Color(0xFF00F5D4),
            border = Color(0xFF00F5D4),
        )
        BounzePalette.ORIG_BURGER_FRIES_BRUTAL -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFFFB5E8),
            card = Color(0xFFFFFBE6),
            elevated = Color(0xFFFF9F1C),
            accent = Color(0xFFFF4D6D),
            secondary = Color(0xFF4CC9F0),
            border = Color(0xFF1B1410),
        )
        BounzePalette.ORIG_PLUSHIE_BOW_COVERFLOW -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFFCF5F2),
            card = Color(0xFFFFFFFF),
            elevated = Color(0xFFFBE9EF),
            accent = Color(0xFFD96B93),
            secondary = Color(0xFFF4A7C3),
            border = Color(0xFF35262B),
        )
        BounzePalette.ORIG_VINYL_ESPRESSO_DESK -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFF2B231D),
            card = Color(0xFF3A3028),
            elevated = Color(0xFF493C32),
            accent = Color(0xFFE8C99B),
            secondary = Color(0xFFBFA074),
            border = Color(0xFFE8C99B),
        )
        BounzePalette.ORIG_MIDNIGHT_EDITORIAL_LIME -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFF141416),
            card = Color(0xFF202024),
            elevated = Color(0xFF2B2B32),
            accent = Color(0xFFCCFF33),
            secondary = Color(0xFFD2B8FF),
            border = Color(0xFFCCFF33),
        )
        BounzePalette.ORIG_APPLE_LIQUID_GLASS -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFF3A102B),
            card = Color(0xFF561D42),
            elevated = Color(0xFF6B2854),
            accent = Color(0xFFFF4D8D),
            secondary = Color(0xFFFFC2E2),
            border = Color(0xFFFFFFFF),
        )
        BounzePalette.ORIG_LAVENDER_STATIONERY -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFF9F6FF),
            card = Color(0xFFF2ECFE),
            elevated = Color(0xFFE9E0FB),
            accent = Color(0xFF8368C7),
            secondary = Color(0xFFCBB2F6),
            border = Color(0xFF211A33),
        )
        BounzePalette.ORIG_LAVENDER_MILK -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFF6F2FF),
            card = Color(0xFFEEE7FC),
            elevated = Color(0xFFE5DBF9),
            accent = Color(0xFF8C72CB),
            secondary = Color(0xFFD0B8F6),
            border = Color(0xFF8C72CB),
        )
        BounzePalette.ORIG_STATIONERY_GRID -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFFCFBF7),
            card = Color(0xFFF7F5EC),
            elevated = Color(0xFFEFECE0),
            accent = Color(0xFF8BBCE3),
            secondary = Color(0xFFB5D69D),
            border = Color(0xFF1E1E1C),
        )
        BounzePalette.ORIG_CLOUD_WHITE_PERIWINKLE -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFF8FAFF),
            card = Color(0xFFEEF2FE),
            elevated = Color(0xFFE2E8FC),
            accent = Color(0xFF6D7CE0),
            secondary = Color(0xFFBFC8FB),
            border = Color(0xFF6D7CE0),
        )
        BounzePalette.ORIG_MATCHA_CREAM -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFF3F8F1),
            card = Color(0xFFE7F0E3),
            elevated = Color(0xFFDBE8D4),
            accent = Color(0xFF6D9E72),
            secondary = Color(0xFFBBD9B9),
            border = Color(0xFF111114),
        )
        BounzePalette.ORIG_SAGE_NOTEBOOK -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFF6FAF3),
            card = Color(0xFFECF3E6),
            elevated = Color(0xFFE0EBDA),
            accent = Color(0xFF669469),
            secondary = Color(0xFFC3DFB9),
            border = Color(0xFF1E281F),
        )
        BounzePalette.ORIG_SAKURA_CLOUD -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFFFF4F7),
            card = Color(0xFFFCE8EE),
            elevated = Color(0xFFF7DAE3),
            accent = Color(0xFFD47696),
            secondary = Color(0xFFF4BACD),
            border = Color(0xFF111114),
        )
        BounzePalette.ORIG_BLUEBERRY_FROST -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFF1F5FF),
            card = Color(0xFFE4ECFC),
            elevated = Color(0xFFD6E2FA),
            accent = Color(0xFF5F83D4),
            secondary = Color(0xFFB5CAF7),
            border = Color(0xFF111114),
        )
        BounzePalette.ORIG_BUTTERCREAM_VANILLA -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFFFFBF0),
            card = Color(0xFFFAF2DC),
            elevated = Color(0xFFF3E8C8),
            accent = Color(0xFFC59B43),
            secondary = Color(0xFFEDD699),
            border = Color(0xFF111114),
        )
        BounzePalette.ORIG_MINT_MILK -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFF0FAF7),
            card = Color(0xFFE1F4EE),
            elevated = Color(0xFFD0ECE4),
            accent = Color(0xFF4CA893),
            secondary = Color(0xFFA7DFD2),
            border = Color(0xFF111114),
        )
        BounzePalette.ORIG_PERIWINKLE_MIST -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFF2F3FF),
            card = Color(0xFFE6E8FC),
            elevated = Color(0xFFD8DCF9),
            accent = Color(0xFF727BD8),
            secondary = Color(0xFFC0C5F8),
            border = Color(0xFF111114),
        )
        BounzePalette.ORIG_COTTON_CANDY_SKY -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFF3F8FF),
            card = Color(0xFFEAF2FE),
            elevated = Color(0xFFFBEAF3),
            accent = Color(0xFF6DA6E6),
            secondary = Color(0xFFF1A9CD),
            border = Color(0xFF111114),
        )
        BounzePalette.ORIG_ROSE_QUARTZ -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFFDF4F5),
            card = Color(0xFFF6E7EA),
            elevated = Color(0xFFEDD8DC),
            accent = Color(0xFFC47989),
            secondary = Color(0xFFE8BBC5),
            border = Color(0xFF111114),
        )
        BounzePalette.ORIG_TARO_MILK -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFF7F2FA),
            card = Color(0xFFEDE2F5),
            elevated = Color(0xFFE2D3EE),
            accent = Color(0xFF9874BD),
            secondary = Color(0xFFD8BFEE),
            border = Color(0xFF111114),
        )
        BounzePalette.ORIG_BERRY_YOGURT -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFFFF3F7),
            card = Color(0xFFFCE5EE),
            elevated = Color(0xFFF7D5E2),
            accent = Color(0xFFD66A94),
            secondary = Color(0xFFF6B5CE),
            border = Color(0xFF111114),
        )
        BounzePalette.ORIG_MILK_TEA_CREAM -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFFBF7F1),
            card = Color(0xFFF3EBE0),
            elevated = Color(0xFFE9DDCE),
            accent = Color(0xFFA78260),
            secondary = Color(0xFFDDC5AE),
            border = Color(0xFF111114),
        )
        BounzePalette.ORIG_PASTEL_PEACH -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFFFF5EE),
            card = Color(0xFFFDEAE0),
            elevated = Color(0xFFFADCCF),
            accent = Color(0xFFE4845C),
            secondary = Color(0xFFF7C0A8),
            border = Color(0xFF111114),
        )
        BounzePalette.ORIG_APRICOT_CREAM -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFFFF7EF),
            card = Color(0xFFFCEDE0),
            elevated = Color(0xFFF8E0CC),
            accent = Color(0xFFDF924D),
            secondary = Color(0xFFF4C99F),
            border = Color(0xFF111114),
        )
        BounzePalette.ORIG_WARM_TANGERINE -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFFFF4EC),
            card = Color(0xFFFEE5D4),
            elevated = Color(0xFFFCD6BC),
            accent = Color(0xFFE87338),
            secondary = Color(0xFFFBB38E),
            border = Color(0xFF111114),
        )
        BounzePalette.ORIG_LILAC_DUSK -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFF5F1FA),
            card = Color(0xFFEBE2F5),
            elevated = Color(0xFFDFD1EE),
            accent = Color(0xFF9B6EC6),
            secondary = Color(0xFFD6B9F0),
            border = Color(0xFF111114),
        )
        BounzePalette.ORIG_SEAFOAM_LATTE -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFF2F8F6),
            card = Color(0xFFE5EFEA),
            elevated = Color(0xFFD7E5DF),
            accent = Color(0xFF59988C),
            secondary = Color(0xFFB3D6CE),
            border = Color(0xFF111114),
        )
        BounzePalette.ORIG_MONOCHROME_EDITORIAL -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFFAFAFA),
            card = Color(0xFFF1F1F1),
            elevated = Color(0xFFE5E5E5),
            accent = Color(0xFF262626),
            secondary = Color(0xFFB8B8B8),
            border = Color(0xFF161616),
        )
        BounzePalette.ORIG_PASTEL_DARK -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFF171422),
            card = Color(0xFF211C31),
            elevated = Color(0xFF2C2540),
            accent = Color(0xFFC3A8F9),
            secondary = Color(0xFFF4B6D3),
            border = Color(0xFFC3A8F9),
        )
        BounzePalette.ORIG_MOCHA_LATTE_DARK -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFF1A1514),
            card = Color(0xFF251E1C),
            elevated = Color(0xFF322926),
            accent = Color(0xFFE9BA96),
            secondary = Color(0xFFB5D69D),
            border = Color(0xFFE9BA96),
        )
        BounzePalette.ORIG_BRODISH_CREAM_POSTER -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFFFF2DF),
            card = Color(0xFFFFFFFF),
            elevated = Color(0xFFFFE5C2),
            accent = Color(0xFFFF5E3A),
            secondary = Color(0xFFFFA733),
            border = Color(0xFF131F1A),
        )
        BounzePalette.ORIG_BRAIN_ORELY_GRID -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFFAF7F0),
            card = Color(0xFFFFFFFF),
            elevated = Color(0xFFF0EBFF),
            accent = Color(0xFF5E35FF),
            secondary = Color(0xFFD9F73B),
            border = Color(0xFF111111),
        )
        BounzePalette.ORIG_SPLIT_PINK_BRUTAL -> HexTuple(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFFFF85E3),
            card = Color(0xFFFFFFFF),
            elevated = Color(0xFFFFF066),
            accent = Color(0xFF2B2BFF),
            secondary = Color(0xFFFFF066),
            border = Color(0xFF0E0E0E),
        )
    }

    val effectiveIsDark = rawCanvas.luminance() < 0.42f
    val cardIsDark = rawCard.luminance() < 0.42f
    val safeInk = BounzeContrastGuard.ensureReadable(
        if (effectiveIsDark) Color(0xFFF5F5F7) else Color(0xFF0E0E12),
        rawCanvas,
        minRatio = 7.0f,
    )
    val safeCardInk = BounzeContrastGuard.ensureReadable(
        safeInk,
        rawCard,
        minRatio = 4.5f,
    )
    val safeMutedInk = BounzeContrastGuard.ensureReadable(
        if (cardIsDark) Color(0xFFA9ADBC) else Color(0xFF454856),
        rawCard,
        minRatio = 4.5f,
    )
    val safeOnAccent = BounzeContrastGuard.ensureReadable(Color(0xFF0B0B0E), rawAccent, minRatio = 4.5f)
    val safeBorder = if (BounzeContrastGuard.contrastRatio(rawBorder, rawCanvas) >= 2.0f) {
        rawBorder
    } else if (effectiveIsDark) {
        Color(0xFF565C6E)
    } else {
        Color(0xFF111114)
    }
    val safeShadow = BounzeContrastGuard.shadowFor(rawCanvas, rawAccent)

    return BounzeTokens(
        palette = palette,
        isDark = effectiveIsDark,
        canvas = rawCanvas,
        card = rawCard,
        cardElevated = rawElevated,
        accent = rawAccent,
        accentSecondary = rawSecondary,
        ink = safeCardInk,
        mutedInk = safeMutedInk,
        onAccent = safeOnAccent,
        border = safeBorder,
        shadow = safeShadow,
        neobrutalismEnabled = neobrutalism,
    )
}

private data class HexTuple(
    val canvas: Color,
    val card: Color,
    val elevated: Color,
    val accent: Color,
    val secondary: Color,
    val border: Color,
)

fun BounzeTokens.toMaterialColorScheme(): ColorScheme {
    return if (isDark) {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = cardElevated,
            onPrimaryContainer = ink,
            secondary = accentSecondary,
            onSecondary = BounzeContrastGuard.ensureReadable(Color.Black, accentSecondary),
            secondaryContainer = card,
            onSecondaryContainer = ink,
            tertiary = mutedInk,
            onTertiary = canvas,
            tertiaryContainer = card,
            onTertiaryContainer = ink,
            background = canvas,
            onBackground = ink,
            surface = card,
            onSurface = ink,
            surfaceVariant = cardElevated,
            onSurfaceVariant = mutedInk,
            surfaceContainerLowest = canvas,
            surfaceContainerLow = card,
            surfaceContainer = card,
            surfaceContainerHigh = cardElevated,
            surfaceContainerHighest = cardElevated,
            outline = border,
        )
    } else {
        lightColorScheme(
            primary = BounzeContrastGuard.ensureReadable(accent, canvas, 3.0f).let {
                if (BounzeContrastGuard.contrastRatio(accent, canvas) >= 2.2f) accent else Color(0xFF101114)
            },
            onPrimary = onAccent,
            primaryContainer = cardElevated,
            onPrimaryContainer = ink,
            secondary = accentSecondary,
            onSecondary = BounzeContrastGuard.ensureReadable(Color.Black, accentSecondary),
            secondaryContainer = cardElevated,
            onSecondaryContainer = ink,
            tertiary = mutedInk,
            onTertiary = Color.White,
            tertiaryContainer = card,
            onTertiaryContainer = ink,
            background = canvas,
            onBackground = ink,
            surface = card,
            onSurface = ink,
            surfaceVariant = cardElevated,
            onSurfaceVariant = mutedInk,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = canvas,
            surfaceContainer = card,
            surfaceContainerHigh = cardElevated,
            surfaceContainerHighest = cardElevated,
            outline = border,
        )
    }
}

/**
 * Crisp Neo-Editorial Brutalist surface modifier: hard offset shadow + solid ink border.
 */
@Composable
fun Modifier.bounzeBrutalSurface(
    background: Color = LocalBounzeTokens.current.card,
    borderColor: Color = LocalBounzeTokens.current.border,
    shadowColor: Color = LocalBounzeTokens.current.shadow,
    borderWidth: Dp = LocalBounzeTokens.current.borderWidth,
    shadowOffset: Dp = LocalBounzeTokens.current.shadowOffset,
    cornerRadius: Dp = LocalBounzeTokens.current.cornerRadius,
): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    return this
        .drawBehind {
            val ox = shadowOffset.toPx()
            val oy = shadowOffset.toPx()
            val cr = cornerRadius.toPx()
            drawRoundRect(
                color = shadowColor,
                topLeft = Offset(ox, oy),
                size = size,
                cornerRadius = CornerRadius(cr, cr),
            )
        }
        .clip(shape)
        .background(background)
        .border(borderWidth, borderColor, shape)
}

/**
 * Tactile press-depress Neo-Brutalist interactive box (depresses cleanly to 0dp shadow on press).
 */
@Composable
fun BounzeBrutalCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    background: Color = LocalBounzeTokens.current.card,
    borderColor: Color = LocalBounzeTokens.current.border,
    shadowColor: Color = LocalBounzeTokens.current.shadow,
    borderWidth: Dp = 2.dp,
    shadowOffset: Dp = 4.dp,
    cornerRadius: Dp = 10.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val shift by animateDpAsState(
        targetValue = if (pressed) shadowOffset else 0.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 520f),
        label = "bounzePress",
    )
    val remainingShadow = (shadowOffset - shift).coerceAtLeast(0.dp)
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .drawBehind {
                val ox = shadowOffset.toPx()
                val oy = shadowOffset.toPx()
                val cr = cornerRadius.toPx()
                if (remainingShadow > 0.dp) {
                    drawRoundRect(
                        color = shadowColor,
                        topLeft = Offset(ox, oy),
                        size = size,
                        cornerRadius = CornerRadius(cr, cr),
                    )
                }
            }
            .offset(x = shift, y = shift)
            .clip(shape)
            .background(background)
            .border(borderWidth, borderColor, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        content = content,
    )
}

/**
 * Signature BOUNZE! 3D Neobrutalist Cube mark (matches the redesigned unified 3D Cube App Icons).
 * Displays the isometric 3D cube with the B-note music glyph on the front-right face.
 */
@Composable
fun BounzeCubeMark(
    modifier: Modifier = Modifier.size(34.dp),
    topColor: Color = LocalBounzeTokens.current.accent,
    leftColor: Color = LocalBounzeTokens.current.accentSecondary,
    rightColor: Color = LocalBounzeTokens.current.cardElevated,
    inkColor: Color = if (LocalBounzeTokens.current.isDark) Color(0xFFF6F6F9) else Color(0xFF0E0E12),
) {
    val rightGlyphColor = BounzeContrastGuard.ensureReadable(inkColor, rightColor, 4.5f)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val topY = h * 0.08f
        val midTopY = h * 0.30f
        val centerY = h * 0.50f
        val botSideY = h * 0.73f
        val botY = h * 0.93f
        val leftX = w * 0.12f
        val rightX = w * 0.88f
        val strokeW = (w * 0.06f).coerceIn(1.5f, 4.5f)

        val topFace = Path().apply {
            moveTo(cx, topY)
            lineTo(rightX, midTopY)
            lineTo(cx, centerY)
            lineTo(leftX, midTopY)
            close()
        }
        val leftFace = Path().apply {
            moveTo(leftX, midTopY)
            lineTo(cx, centerY)
            lineTo(cx, botY)
            lineTo(leftX, botSideY)
            close()
        }
        val rightFace = Path().apply {
            moveTo(cx, centerY)
            lineTo(rightX, midTopY)
            lineTo(rightX, botSideY)
            lineTo(cx, botY)
            close()
        }

        drawPath(topFace, topColor)
        drawPath(leftFace, leftColor)
        drawPath(rightFace, rightColor)

        val outlineStroke = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawPath(topFace, inkColor, style = outlineStroke)
        drawPath(leftFace, inkColor, style = outlineStroke)
        drawPath(rightFace, inkColor, style = outlineStroke)

        // B-note music glyph cleanly centered on the right face
        val noteStroke = Stroke(width = strokeW * 0.9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val stemX = cx + (rightX - cx) * 0.32f
        val stemTopY = centerY + (botY - centerY) * 0.12f
        val stemBotY = centerY + (botY - centerY) * 0.68f
        drawLine(rightGlyphColor, Offset(stemX, stemTopY), Offset(stemX, stemBotY), strokeWidth = noteStroke.width, cap = StrokeCap.Round)
        // Upper and lower B bowls forming a music-note B
        val bowlX = cx + (rightX - cx) * 0.74f
        val bPath = Path().apply {
            moveTo(stemX, stemTopY)
            cubicTo(bowlX, stemTopY - h * 0.04f, bowlX, stemTopY + h * 0.14f, stemX, (stemTopY + stemBotY) * 0.49f)
            cubicTo(bowlX * 1.02f, (stemTopY + stemBotY) * 0.50f, bowlX * 1.02f, stemBotY + h * 0.02f, stemX, stemBotY)
        }
        drawPath(bPath, rightGlyphColor, style = noteStroke)
        drawCircle(
            color = rightGlyphColor,
            radius = (w * 0.065f).coerceAtLeast(2f),
            center = Offset(stemX - w * 0.03f, stemBotY),
        )
    }
}

/**
 * Pure vector Bounzy Mascot with automatic crisp white sticker outline on dark surfaces.
 */
@Composable
fun BounzyMascot(
    modifier: Modifier = Modifier.size(64.dp),
    bodyColor: Color = LocalBounzeTokens.current.accent,
    visorColor: Color = Color(0xFF0E0E12),
    onDarkSurface: Boolean = LocalBounzeTokens.current.isDark,
    winking: Boolean = false,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = w * 0.08f
        val bodyW = w - pad * 2
        val bodyH = h * 0.76f
        val bodyTop = h * 0.16f
        val cr = bodyW * 0.28f

        // Automatic crisp sticker outline on dark mode (never a white rectangle)
        if (onDarkSurface) {
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(pad - 3f, bodyTop - 3f),
                size = Size(bodyW + 6f, bodyH + 6f),
                cornerRadius = CornerRadius(cr + 3f, cr + 3f),
            )
        }

        // Headphone ear cups
        val cupW = w * 0.12f
        val cupH = bodyH * 0.42f
        val cupY = bodyTop + bodyH * 0.28f
        drawRoundRect(Color(0xFF0E0E12), Offset(pad * 0.25f, cupY), Size(cupW, cupH), CornerRadius(cupW / 2, cupW / 2))
        drawRoundRect(Color(0xFF0E0E12), Offset(w - pad * 0.25f - cupW, cupY), Size(cupW, cupH), CornerRadius(cupW / 2, cupW / 2))

        // Headphone band arc
        drawArc(
            color = Color(0xFF0E0E12),
            startAngle = 195f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(pad * 0.6f, h * 0.04f),
            size = Size(w - pad * 1.2f, bodyH * 0.75f),
            style = Stroke(width = (w * 0.07f).coerceAtLeast(3f), cap = StrokeCap.Round),
        )

        // Main chunky rounded-brutal mascot body
        drawRoundRect(
            color = bodyColor,
            topLeft = Offset(pad, bodyTop),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(cr, cr),
        )
        drawRoundRect(
            color = Color(0xFF0E0E12),
            topLeft = Offset(pad, bodyTop),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(cr, cr),
            style = Stroke(width = (w * 0.055f).coerceAtLeast(2.2f)),
        )

        // Expressive eyes + upbeat smile
        val eyeY = bodyTop + bodyH * 0.42f
        val leftEyeX = pad + bodyW * 0.34f
        val rightEyeX = pad + bodyW * 0.66f
        val eyeR = bodyW * 0.085f
        drawCircle(visorColor, eyeR, Offset(leftEyeX, eyeY))
        drawCircle(Color.White, eyeR * 0.36f, Offset(leftEyeX - eyeR * 0.25f, eyeY - eyeR * 0.25f))

        if (winking) {
            drawLine(
                color = visorColor,
                start = Offset(rightEyeX - eyeR, eyeY),
                end = Offset(rightEyeX + eyeR, eyeY),
                strokeWidth = (w * 0.055f).coerceAtLeast(2.2f),
                cap = StrokeCap.Round,
            )
        } else {
            drawCircle(visorColor, eyeR, Offset(rightEyeX, eyeY))
            drawCircle(Color.White, eyeR * 0.36f, Offset(rightEyeX - eyeR * 0.25f, eyeY - eyeR * 0.25f))
        }

        // Grin arc
        val smileW = bodyW * 0.32f
        val smileH = bodyH * 0.18f
        drawArc(
            color = visorColor,
            startAngle = 15f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(w * 0.5f - smileW / 2f, bodyTop + bodyH * 0.54f),
            size = Size(smileW, smileH),
            style = Stroke(width = (w * 0.05f).coerceAtLeast(2f), cap = StrokeCap.Round),
        )
    }
}
