package com.example.orng.ui.studio

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.audio.AudioTelemetry
import com.example.orng.data.TrackEntity
import com.example.ui.theme.LocalOrngTokens
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Collectible sculpted ABS shell editions for the 1989 DMG-01 Handheld Chiptune Console.
 */
private enum class DmgShellEdition(val label: String) {
    CLASSIC_DMG("CLASSIC DMG"),
    POCKET_SILVER("POCKET SILVER"),
    ATOMIC_PURPLE("ATOMIC PURPLE"),
    KIWI_LIME("KIWI LIME")
}

/**
 * Authentic 4-shade dot-matrix LCD color palettes (Shade 0 lightest -> Shade 3 darkest).
 */
private enum class DmgLcdPalette(
    val label: String,
    val shortLabel: String,
    val shade0: Color,
    val shade1: Color,
    val shade2: Color,
    val shade3: Color,
    val backlightGlow: Color,
    val isBacklit: Boolean
) {
    OLIVE_DMG(
        label = "OLIVE DMG",
        shortLabel = "OLIVE",
        shade0 = Color(0xFF9BBC0F),
        shade1 = Color(0xFF8BAC0F),
        shade2 = Color(0xFF306230),
        shade3 = Color(0xFF0F380F),
        backlightGlow = Color(0xFFB5D627),
        isBacklit = false
    ),
    POCKET_BW(
        label = "POCKET B&W",
        shortLabel = "POCKET",
        shade0 = Color(0xFFD5DCC9),
        shade1 = Color(0xFFA7B29B),
        shade2 = Color(0xFF566251),
        shade3 = Color(0xFF192118),
        backlightGlow = Color(0xFFE7EDE0),
        isBacklit = false
    ),
    AMBER_BACKLIT(
        label = "AMBER BACKLIT",
        shortLabel = "AMBER",
        shade0 = Color(0xFFF4BB3B),
        shade1 = Color(0xFFC98B1C),
        shade2 = Color(0xFF78460C),
        shade3 = Color(0xFF2B1504),
        backlightGlow = Color(0xFFFFD86B),
        isBacklit = true
    ),
    GAME_BOY_LIGHT_TEAL(
        label = "GAME BOY LIGHT TEAL",
        shortLabel = "TEAL EL",
        shade0 = Color(0xFF7CF4DA),
        shade1 = Color(0xFF47CBB2),
        shade2 = Color(0xFF1A706A),
        shade3 = Color(0xFF072A2E),
        backlightGlow = Color(0xFFA5FFEE),
        isBacklit = true
    )
}

private enum class DmgLcdVisualMode(val label: String) {
    SPECTRUM_WAVE("SPEC+WAV"),
    CHIP_TRACKER("TRACKER"),
    PIXEL_VU("VU SCOPE"),
    ART_MARQUEE("COVER")
}

private enum class DmgDPadDirection {
    NONE, UP, DOWN, LEFT, RIGHT
}

@Immutable
private data class DmgShellPalette(
    val shellTop: Color,
    val shellMid: Color,
    val shellBottom: Color,
    val shellHighlight: Color,
    val shellShadow: Color,
    val grooveDark: Color,
    val grooveLight: Color,
    val lensOuter: Color,
    val lensInner: Color,
    val stripeTop: Color,
    val stripeBottom: Color,
    val lensText: Color,
    val engravedInk: Color,
    val engravedSubtle: Color,
    val dpadWell: Color,
    val dpadBodyTop: Color,
    val dpadBodyBottom: Color,
    val abWell: Color,
    val abButtonTop: Color,
    val abButtonBottom: Color,
    val abButtonHighlight: Color,
    val pillWell: Color,
    val pillRubberTop: Color,
    val pillRubberBottom: Color,
    val speakerSlotDark: Color,
    val speakerSlotRim: Color,
    val isTranslucentShell: Boolean
)

private fun paletteForDmgShell(edition: DmgShellEdition): DmgShellPalette = when (edition) {
    DmgShellEdition.CLASSIC_DMG -> DmgShellPalette(
        shellTop = Color(0xFFDCD8CA),
        shellMid = Color(0xFFD0CBB9),
        shellBottom = Color(0xFFBEB9A6),
        shellHighlight = Color(0xFFF3F0E6),
        shellShadow = Color(0xFF8C8776),
        grooveDark = Color(0xFF9C9787),
        grooveLight = Color(0xFFECE8DC),
        lensOuter = Color(0xFF5D616C),
        lensInner = Color(0xFF494D57),
        stripeTop = Color(0xFF8C1E52),
        stripeBottom = Color(0xFF23337A),
        lensText = Color(0xFFD6DAE3),
        engravedInk = Color(0xFF223174),
        engravedSubtle = Color(0xFF5B5850),
        dpadWell = Color(0xFFC0BBA9),
        dpadBodyTop = Color(0xFF2D3036),
        dpadBodyBottom = Color(0xFF17191D),
        abWell = Color(0xFFC1BCB0),
        abButtonTop = Color(0xFFB3215F),
        abButtonBottom = Color(0xFF7B113E),
        abButtonHighlight = Color(0xFFE05992),
        pillWell = Color(0xFFB8B3A2),
        pillRubberTop = Color(0xFF6B6E75),
        pillRubberBottom = Color(0xFF4B4E54),
        speakerSlotDark = Color(0xFF43413B),
        speakerSlotRim = Color(0xFFE9E5D8),
        isTranslucentShell = false
    )
    DmgShellEdition.POCKET_SILVER -> DmgShellPalette(
        shellTop = Color(0xFFD9DEE6),
        shellMid = Color(0xFFC4CBD6),
        shellBottom = Color(0xFFA7B0BE),
        shellHighlight = Color(0xFFF5F8FC),
        shellShadow = Color(0xFF6E7785),
        grooveDark = Color(0xFF7E8796),
        grooveLight = Color(0xFFEEF2F8),
        lensOuter = Color(0xFF262A32),
        lensInner = Color(0xFF1A1D24),
        stripeTop = Color(0xFFA3265E),
        stripeBottom = Color(0xFF2E49A6),
        lensText = Color(0xFFE2E7F0),
        engravedInk = Color(0xFF1E2638),
        engravedSubtle = Color(0xFF4C5566),
        dpadWell = Color(0xFFB1B8C4),
        dpadBodyTop = Color(0xFF2B2F37),
        dpadBodyBottom = Color(0xFF14171C),
        abWell = Color(0xFFB3BAC6),
        abButtonTop = Color(0xFF2F333C),
        abButtonBottom = Color(0xFF15181E),
        abButtonHighlight = Color(0xFF636B7A),
        pillWell = Color(0xFFA8B0BC),
        pillRubberTop = Color(0xFF565C68),
        pillRubberBottom = Color(0xFF393E47),
        speakerSlotDark = Color(0xFF333944),
        speakerSlotRim = Color(0xFFEAF0F8),
        isTranslucentShell = false
    )
    DmgShellEdition.ATOMIC_PURPLE -> DmgShellPalette(
        shellTop = Color(0xFF7758B0),
        shellMid = Color(0xFF5E4196),
        shellBottom = Color(0xFF472E7A),
        shellHighlight = Color(0xFFA88CE0),
        shellShadow = Color(0xFF28174A),
        grooveDark = Color(0xFF341F5E),
        grooveLight = Color(0xFF9375CE),
        lensOuter = Color(0xFF2C233B),
        lensInner = Color(0xFF1E172A),
        stripeTop = Color(0xFFC93B88),
        stripeBottom = Color(0xFF4B6CE0),
        lensText = Color(0xFFE5DAF8),
        engravedInk = Color(0xFFEAE2FF),
        engravedSubtle = Color(0xFFCBBBF0),
        dpadWell = Color(0xFF4A317A),
        dpadBodyTop = Color(0xFF2A2634),
        dpadBodyBottom = Color(0xFF14111B),
        abWell = Color(0xFF4A317A),
        abButtonTop = Color(0xFF2E2A38),
        abButtonBottom = Color(0xFF17141E),
        abButtonHighlight = Color(0xFF69617D),
        pillWell = Color(0xFF442C70),
        pillRubberTop = Color(0xFF5D5370),
        pillRubberBottom = Color(0xFF3C344A),
        speakerSlotDark = Color(0xFF1F1336),
        speakerSlotRim = Color(0xFF9477CF),
        isTranslucentShell = true
    )
    DmgShellEdition.KIWI_LIME -> DmgShellPalette(
        shellTop = Color(0xFF9CE03D),
        shellMid = Color(0xFF83C724),
        shellBottom = Color(0xFF68A615),
        shellHighlight = Color(0xFFC7F77A),
        shellShadow = Color(0xFF3F6B09),
        grooveDark = Color(0xFF51850E),
        grooveLight = Color(0xFFB9F062),
        lensOuter = Color(0xFF2C3138),
        lensInner = Color(0xFF1E2228),
        stripeTop = Color(0xFFB3255E),
        stripeBottom = Color(0xFF2D489E),
        lensText = Color(0xFFE0E6EE),
        engravedInk = Color(0xFF172E14),
        engravedSubtle = Color(0xFF2C4D16),
        dpadWell = Color(0xFF72B31B),
        dpadBodyTop = Color(0xFF2C3036),
        dpadBodyBottom = Color(0xFF16191D),
        abWell = Color(0xFF72B31B),
        abButtonTop = Color(0xFF2D3138),
        abButtonBottom = Color(0xFF16181C),
        abButtonHighlight = Color(0xFF646C7A),
        pillWell = Color(0xFF69A617),
        pillRubberTop = Color(0xFF4C535C),
        pillRubberBottom = Color(0xFF32373E),
        speakerSlotDark = Color(0xFF2D470B),
        speakerSlotRim = Color(0xFFB7EC64),
        isTranslucentShell = false
    )
}

private val CHIP_TRACKER_NOTES = listOf(
    "C-4", "D#4", "G-4", "A#4", "C-5", "G-4", "F-4", "D#4",
    "C-3", "G-3", "A#3", "D-4", "F-4", "G-4", "A#4", "C-5"
)

/**
 * Photorealistic 1989 DMG-01 Dot-Matrix Handheld Chiptune Console stage.
 * Features sculpted matte ABS shell with rounded bottom-right corner bevel, forehead grooves,
 * diagonal 6-slot acoustic speaker grille, dark slate display lens with dual burgundy & navy
 * pin-stripes, breathing crimson BATTERY LED, authentic 4-shade dot-matrix LCD with true pixel
 * grid texture & 4 interactive LCD palettes, 4 collectible shell finishes, and fully interactive
 * cross D-Pad, concave A & B buttons, and slanted rubber SELECT & START pills.
 */
@Composable
fun BounzeStudioHandheldDmgStage(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    bpm: Int,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val haptic = LocalHapticFeedback.current
    val monoFont = tokens.monoFont
    val displayFont = tokens.displayFont

    // Interactive hardware & LCD state
    var shellEdition by remember { mutableStateOf(DmgShellEdition.CLASSIC_DMG) }
    val shellPalette = remember(shellEdition) { paletteForDmgShell(shellEdition) }
    var lcdPalette by remember { mutableStateOf(DmgLcdPalette.OLIVE_DMG) }
    var visualMode by remember { mutableStateOf(DmgLcdVisualMode.SPECTRUM_WAVE) }
    var highContrastGrid by remember { mutableStateOf(true) }

    // Button press tactile states
    var activeDPadDir by remember { mutableStateOf(DmgDPadDirection.NONE) }
    var pressedA by remember { mutableStateOf(false) }
    var pressedB by remember { mutableStateOf(false) }
    var pressedSelect by remember { mutableStateOf(false) }
    var pressedStart by remember { mutableStateOf(false) }

    // LCD interactive FX overlay state (A-button pixel burst, status toast)
    var pixelBurstEnergy by remember { mutableFloatStateOf(0f) }
    var lcdToastText by remember { mutableStateOf<String?>(null) }
    var lcdToastTimer by remember { mutableFloatStateOf(0f) }

    // High-frequency 60fps animation state (zero GC allocation per frame)
    val fftBlocks = remember { FloatArray(16) { 0f } }
    val fftPeaks = remember { FloatArray(16) { 0f } }
    var wavePhase by remember { mutableFloatStateOf(0f) }
    var batteryBreath by remember { mutableFloatStateOf(0.7f) }
    var trackerRow by remember { mutableIntStateOf(0) }
    var frameTick by remember { mutableIntStateOf(0) }

    val latestTelemetry by rememberUpdatedState(telemetry)
    val latestPlaying by rememberUpdatedState(isPlaying)
    val latestBpm by rememberUpdatedState(bpm.coerceIn(55, 220))

    val showLcdToast: (String) -> Unit = { msg ->
        lcdToastText = msg
        lcdToastTimer = 1.9f
    }

    // 60fps chiptune LCD animation, pixel peak falloff, tracker step & BATTERY LED breathing
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        var stepAccum = 0f
        var rowCounter = 0
        while (true) {
            withFrameNanos { now ->
                val dt = if (lastNanos == 0L) 0.016f
                else ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = now

                val t = latestTelemetry
                val playing = latestPlaying
                val safeBpm = latestBpm.toFloat()

                if (lcdToastTimer > 0f) {
                    lcdToastTimer = (lcdToastTimer - dt).coerceAtLeast(0f)
                    if (lcdToastTimer <= 0f) {
                        lcdToastText = null
                    }
                }

                pixelBurstEnergy = (pixelBurstEnergy - dt * 2.4f).coerceAtLeast(0f)

                // Battery LED subtly breathes with audio energy & beat pulse
                val targetBattery = if (playing) {
                    (0.62f + t.overallEnergy * 0.28f + t.beatPulse * 0.25f + pixelBurstEnergy * 0.15f)
                        .coerceIn(0.55f, 1f)
                } else {
                    0.52f + 0.05f * sin(wavePhase * 2.2f)
                }
                batteryBreath = dmgLerpFloat(batteryBreath, targetBattery, (dt * 9f).coerceAtMost(1f))

                // Advance chiptune waveform phase & tracker rows
                if (playing) {
                    wavePhase = (wavePhase + dt * (2.6f + t.overallEnergy * 3.1f)) % 1000f
                    val stepDur = 60f / (safeBpm * 4f)
                    stepAccum += dt
                    if (stepAccum >= stepDur) {
                        stepAccum -= stepDur
                        rowCounter = (rowCounter + 1) % 64
                        trackerRow = rowCounter
                    }
                } else {
                    wavePhase = (wavePhase + dt * 0.45f) % 1000f
                }

                // Update 16-bar chiptune FFT pixel blocks & falling peak caps
                val bins = t.fftBins
                for (i in 0 until 16) {
                    val raw = if (playing) {
                        val b0 = bins.getOrElse(i * 2) { 0f }
                        val b1 = bins.getOrElse(i * 2 + 1) { b0 }
                        val avg = ((b0 + b1) * 0.5f).coerceIn(0f, 1f)
                        val pulseFloor = (0.10f + 0.08f * sin(wavePhase * 3.4f + i * 0.65f)) *
                            (0.35f + t.overallEnergy)
                        max(avg, pulseFloor.coerceIn(0f, 0.26f)) + pixelBurstEnergy * 0.35f
                    } else {
                        0.05f + pixelBurstEnergy * 0.45f
                    }.coerceIn(0f, 1f)

                    fftBlocks[i] = if (raw > fftBlocks[i]) {
                        dmgLerpFloat(fftBlocks[i], raw, (dt * 24f).coerceAtMost(1f))
                    } else {
                        (fftBlocks[i] - dt * 2.2f).coerceAtLeast(raw)
                    }

                    if (fftBlocks[i] >= fftPeaks[i]) {
                        fftPeaks[i] = fftBlocks[i]
                    } else {
                        fftPeaks[i] = (fftPeaks[i] - dt * 0.65f).coerceAtLeast(fftBlocks[i])
                    }
                }

                frameTick = (frameTick + 1) and 0x7FFFFFFF
            }
        }
    }

    // Smooth shell edition transition colors
    val animShellTop by animateColorAsState(shellPalette.shellTop, tween(280), label = "dmgTop")
    val animShellMid by animateColorAsState(shellPalette.shellMid, tween(280), label = "dmgMid")
    val animShellBot by animateColorAsState(shellPalette.shellBottom, tween(280), label = "dmgBot")

    // Authentic 1989 DMG-01 silhouette with iconic sweeping rounded bottom-right bevel
    val dmgShellShape = RoundedCornerShape(
        topStart = 14.dp,
        topEnd = 14.dp,
        bottomStart = 14.dp,
        bottomEnd = 52.dp
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Interactive Shell Finish Switcher
        DmgShellEditionStrip(
            selected = shellEdition,
            onSelect = { next ->
                shellEdition = next
                showLcdToast("SHELL: ${next.label}")
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            },
            monoFont = monoFont
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Main Sculpted 1989 DMG-01 Handheld Console Body
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 18.dp,
                    shape = dmgShellShape,
                    ambientColor = Color.Black.copy(alpha = 0.55f),
                    spotColor = Color.Black.copy(alpha = 0.65f)
                )
                .clip(dmgShellShape)
                .background(animShellMid)
        ) {
            // Photorealistic sculpted ABS shell, forehead grooves, power ridge, Atomic Purple PCB traces & bottom speaker grille
            Canvas(modifier = Modifier.matchParentSize()) {
                @Suppress("UNUSED_VARIABLE")
                val tick = frameTick
                drawDmgSculptedShellSurface(
                    palette = shellPalette.copy(
                        shellTop = animShellTop,
                        shellMid = animShellMid,
                        shellBottom = animShellBot
                    ),
                    audioEnergy = if (isPlaying) telemetry.overallEnergy else 0f
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 15.dp, end = 15.dp, top = 20.dp, bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Recessed Dark Slate Display Lens with Dual Burgundy/Navy Pin-Stripes, Crimson BATTERY LED & 4-Shade LCD
                DmgDisplayLensAssembly(
                    track = track,
                    telemetry = telemetry,
                    shellPalette = shellPalette,
                    lcdPalette = lcdPalette,
                    visualMode = visualMode,
                    highContrastGrid = highContrastGrid,
                    isPlaying = isPlaying,
                    bpm = bpm.coerceIn(55, 220),
                    batteryBreath = batteryBreath,
                    pixelBurstEnergy = pixelBurstEnergy,
                    lcdToastText = lcdToastText,
                    fftBlocks = fftBlocks,
                    fftPeaks = fftPeaks,
                    wavePhase = wavePhase,
                    trackerRow = trackerRow,
                    frameTick = frameTick,
                    monoFont = monoFont,
                    onTapLcd = {
                        val modes = DmgLcdVisualMode.entries
                        visualMode = modes[(visualMode.ordinal + 1) % modes.size]
                        showLcdToast("MODE: ${visualMode.label}")
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                )

                Spacer(modifier = Modifier.height(7.dp))

                // Embossed Console Branding & Interactive LCD Palette Pill Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "BOUNZE!",
                            color = shellPalette.engravedInk,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = displayFont,
                            letterSpacing = 0.6.sp
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "DMG-01",
                            color = shellPalette.engravedInk,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontStyle = FontStyle.Italic,
                            fontFamily = displayFont,
                            letterSpacing = 0.4.sp
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "TM",
                            color = shellPalette.engravedInk.copy(alpha = 0.8f),
                            fontSize = 6.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = monoFont,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }

                    // Interactive LCD Palette Selector (4 authentic dot-matrix screen palettes)
                    DmgLcdPaletteMiniBar(
                        selected = lcdPalette,
                        shellPalette = shellPalette,
                        monoFont = monoFont,
                        onSelect = { next ->
                            lcdPalette = next
                            showLcdToast("LCD: ${next.label}")
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Main Interactive Lower Control Deck: Left Raised Cross D-Pad + Right Concave A & B Action Bay
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Raised Dark-Charcoal Cross D-Pad (Left)
                    DmgTactileCrossDPad(
                        shellPalette = shellPalette,
                        activeDirection = activeDPadDir,
                        onDirectionTap = { dir ->
                            activeDPadDir = dir
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            when (dir) {
                                DmgDPadDirection.LEFT -> {
                                    val modes = DmgLcdVisualMode.entries
                                    visualMode = modes[(visualMode.ordinal - 1 + modes.size) % modes.size]
                                    showLcdToast("MODE: ${visualMode.label}")
                                }
                                DmgDPadDirection.RIGHT -> {
                                    val modes = DmgLcdVisualMode.entries
                                    visualMode = modes[(visualMode.ordinal + 1) % modes.size]
                                    showLcdToast("MODE: ${visualMode.label}")
                                }
                                DmgDPadDirection.UP -> {
                                    val palettes = DmgLcdPalette.entries
                                    lcdPalette = palettes[(lcdPalette.ordinal - 1 + palettes.size) % palettes.size]
                                    showLcdToast("LCD: ${lcdPalette.label}")
                                }
                                DmgDPadDirection.DOWN -> {
                                    val palettes = DmgLcdPalette.entries
                                    lcdPalette = palettes[(lcdPalette.ordinal + 1) % palettes.size]
                                    showLcdToast("LCD: ${lcdPalette.label}")
                                }
                                DmgDPadDirection.NONE -> Unit
                            }
                        },
                        onRelease = { activeDPadDir = DmgDPadDirection.NONE }
                    )

                    // Twin Concave Burgundy A & B Action Buttons inside Angled Thumb Bay (Right)
                    DmgConcaveActionButtonBay(
                        shellPalette = shellPalette,
                        pressedA = pressedA,
                        pressedB = pressedB,
                        monoFont = monoFont,
                        onPressA = { isDown ->
                            pressedA = isDown
                            if (isDown) {
                                pixelBurstEnergy = 1f
                                showLcdToast("A-BTN: 8-BIT BOOST!")
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                        },
                        onPressB = { isDown ->
                            pressedB = isDown
                            if (isDown) {
                                val palettes = DmgLcdPalette.entries
                                lcdPalette = palettes[(lcdPalette.ordinal + 1) % palettes.size]
                                showLcdToast("B-BTN: ${lcdPalette.label}")
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Bottom Row: Centered Slanted Rubber SELECT & START Pills + Right Acoustic Speaker Clearance
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset(x = (-10).dp),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DmgSlantedRubberPillButton(
                            label = "SELECT",
                            isPressed = pressedSelect,
                            shellPalette = shellPalette,
                            monoFont = monoFont,
                            onPressChange = { isDown ->
                                pressedSelect = isDown
                                if (isDown) {
                                    val editions = DmgShellEdition.entries
                                    shellEdition = editions[(shellEdition.ordinal + 1) % editions.size]
                                    showLcdToast("SHELL: ${shellEdition.label}")
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            }
                        )

                        DmgSlantedRubberPillButton(
                            label = "START",
                            isPressed = pressedStart,
                            shellPalette = shellPalette,
                            monoFont = monoFont,
                            onPressChange = { isDown ->
                                pressedStart = isDown
                                if (isDown) {
                                    highContrastGrid = !highContrastGrid
                                    pixelBurstEnergy = 0.65f
                                    showLcdToast(if (highContrastGrid) "MATRIX GRID: HI" else "MATRIX GRID: SOFT")
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            }
                        )
                    }

                    // Bottom molded PHONES headphone engraving near lower center edge
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .offset(x = (-8).dp, y = 4.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(shellPalette.grooveDark.copy(alpha = 0.25f))
                            .padding(horizontal = 8.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "◄ PHONES ►",
                            color = shellPalette.engravedSubtle.copy(alpha = 0.85f),
                            fontSize = 6.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = monoFont,
                            letterSpacing = 0.8.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DmgShellEditionStrip(
    selected: DmgShellEdition,
    onSelect: (DmgShellEdition) -> Unit,
    monoFont: FontFamily
) {
    val tokens = LocalOrngTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DmgShellEdition.entries.forEach { edition ->
            val isSelected = edition == selected
            val swatch = when (edition) {
                DmgShellEdition.CLASSIC_DMG -> Color(0xFFD6D2C4)
                DmgShellEdition.POCKET_SILVER -> Color(0xFFCED4DE)
                DmgShellEdition.ATOMIC_PURPLE -> Color(0xFF6B4CA8)
                DmgShellEdition.KIWI_LIME -> Color(0xFF8CD12D)
            }
            val bg = if (isSelected) swatch else tokens.palette.surface2.copy(alpha = 0.72f)
            val ink = when {
                isSelected && edition == DmgShellEdition.ATOMIC_PURPLE -> Color(0xFFF6F2FF)
                isSelected -> Color(0xFF171A20)
                else -> tokens.palette.inkMuted
            }
            val borderCol = if (isSelected) {
                if (edition == DmgShellEdition.ATOMIC_PURPLE) Color(0xFFCBB6FF) else Color(0xFF232730)
            } else {
                tokens.palette.borderColor.copy(alpha = 0.45f)
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(bg)
                    .border(1.dp, borderCol, RoundedCornerShape(6.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onSelect(edition) }
                    .padding(horizontal = 7.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(swatch)
                        .border(0.8.dp, Color.Black.copy(alpha = 0.45f), CircleShape)
                )
                Text(
                    text = edition.label,
                    color = ink,
                    fontSize = 8.sp,
                    fontWeight = if (isSelected) FontWeight.Black else FontWeight.SemiBold,
                    fontFamily = monoFont,
                    letterSpacing = 0.4.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun DmgLcdPaletteMiniBar(
    selected: DmgLcdPalette,
    shellPalette: DmgShellPalette,
    monoFont: FontFamily,
    onSelect: (DmgLcdPalette) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DmgLcdPalette.entries.forEach { pal ->
            val isSel = pal == selected
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (isSel) pal.shade0 else shellPalette.grooveDark.copy(alpha = 0.3f))
                    .border(
                        width = if (isSel) 1.2.dp else 0.8.dp,
                        color = if (isSel) pal.shade3 else shellPalette.engravedSubtle.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(4.dp)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onSelect(pal) }
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = pal.shortLabel,
                    color = if (isSel) pal.shade3 else shellPalette.engravedInk.copy(alpha = 0.8f),
                    fontSize = 6.2.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = monoFont,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Renders the 1989 DMG-01 sculpted matte ABS shell:
 * - Warm molded 3D contour gradient & beveled perimeter rim
 * - Horizontal forehead groove & dual vertical shoulder notch channels
 * - Top-left power switch ridge (`OFF • ON`)
 * - Subtle translucent PCB traces & IC components for Atomic Purple edition
 * - Iconic bottom-right diagonal 6-slot acoustic speaker grille
 */
private fun DrawScope.drawDmgSculptedShellSurface(
    palette: DmgShellPalette,
    audioEnergy: Float
) {
    val w = size.width
    val h = size.height

    // 1. Base molded ABS plastic contour shading
    drawRect(
        brush = Brush.verticalGradient(
            0f to palette.shellTop,
            0.52f to palette.shellMid,
            1f to palette.shellBottom
        )
    )

    // Side cylindrical wrap shading (subtle 3D handheld thickness)
    drawRect(
        brush = Brush.horizontalGradient(
            0f to palette.shellShadow.copy(alpha = 0.34f),
            0.05f to palette.shellHighlight.copy(alpha = 0.22f),
            0.14f to Color.Transparent,
            0.88f to Color.Transparent,
            0.96f to palette.shellShadow.copy(alpha = 0.26f),
            1f to palette.shellShadow.copy(alpha = 0.45f)
        )
    )

    // 2. Translucent Atomic Purple internal PCB & copper traces silhouette!
    if (palette.isTranslucentShell) {
        val pcbColor = Color(0xFF28184B).copy(alpha = 0.42f)
        val traceColor = Color(0xFF9F84E8).copy(alpha = 0.16f)
        val goldPad = Color(0xFFD9B26F).copy(alpha = 0.22f)

        // Internal lower motherboard shadow plate
        drawRoundRect(
            color = pcbColor,
            topLeft = Offset(w * 0.08f, h * 0.50f),
            size = Size(w * 0.84f, h * 0.42f),
            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
        )
        // Copper PCB trace lines
        for (i in 0 until 7) {
            val ty = h * 0.54f + i * 18.dp.toPx()
            drawLine(
                color = traceColor,
                start = Offset(w * 0.12f, ty),
                end = Offset(w * 0.86f, ty),
                strokeWidth = 1.dp.toPx()
            )
            drawCircle(
                color = goldPad,
                radius = 2.2.dp.toPx(),
                center = Offset(w * (0.16f + (i % 3) * 0.26f), ty)
            )
        }
        // Main CPU / Sound IC chip silhouette
        drawRoundRect(
            color = Color(0xFF140B29).copy(alpha = 0.36f),
            topLeft = Offset(w * 0.40f, h * 0.57f),
            size = Size(w * 0.20f, 34.dp.toPx()),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
    }

    // 3. Subtle matte ABS micro-grain specular speckles
    val step = 14.dp.toPx()
    var gy = 18.dp.toPx()
    var row = 0
    while (gy < h - 18.dp.toPx()) {
        val gxStart = if (row % 2 == 0) 14.dp.toPx() else 21.dp.toPx()
        var gx = gxStart
        while (gx < w - 14.dp.toPx()) {
            drawCircle(
                color = if ((row + gx.toInt()) % 2 == 0) {
                    Color.White.copy(alpha = 0.035f)
                } else {
                    Color.Black.copy(alpha = 0.025f)
                },
                radius = 0.7.dp.toPx(),
                center = Offset(gx, gy)
            )
            gx += step
        }
        gy += step
        row++
    }

    // 4. Iconic 1989 DMG-01 horizontal forehead groove & vertical shoulder channels
    val foreheadY = 14.dp.toPx()
    drawLine(
        color = palette.grooveDark.copy(alpha = 0.75f),
        start = Offset(0f, foreheadY),
        end = Offset(w, foreheadY),
        strokeWidth = 1.6.dp.toPx()
    )
    drawLine(
        color = palette.grooveLight.copy(alpha = 0.75f),
        start = Offset(0f, foreheadY + 1.6.dp.toPx()),
        end = Offset(w, foreheadY + 1.6.dp.toPx()),
        strokeWidth = 1.1.dp.toPx()
    )

    // Left & right vertical forehead divider notches
    val leftNotchX = 24.dp.toPx()
    val rightNotchX = w - 24.dp.toPx()
    for (nx in listOf(leftNotchX, rightNotchX)) {
        drawLine(
            color = palette.grooveDark.copy(alpha = 0.75f),
            start = Offset(nx, 0f),
            end = Offset(nx, foreheadY),
            strokeWidth = 1.5.dp.toPx()
        )
        drawLine(
            color = palette.grooveLight.copy(alpha = 0.75f),
            start = Offset(nx + 1.5.dp.toPx(), 0f),
            end = Offset(nx + 1.5.dp.toPx(), foreheadY),
            strokeWidth = 1.dp.toPx()
        )
    }

    // Top-left recessed power switch pill ridge (◄ OFF • ON ►)
    val ridgeW = 46.dp.toPx()
    val ridgeH = 6.dp.toPx()
    val ridgeX = leftNotchX + 10.dp.toPx()
    val ridgeY = 4.dp.toPx()
    drawRoundRect(
        color = palette.grooveDark.copy(alpha = 0.45f),
        topLeft = Offset(ridgeX, ridgeY),
        size = Size(ridgeW, ridgeH),
        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
    )
    // Power slider nub positioned to ON (right side)
    drawRoundRect(
        color = palette.shellHighlight.copy(alpha = 0.85f),
        topLeft = Offset(ridgeX + ridgeW * 0.56f, ridgeY + 0.8.dp.toPx()),
        size = Size(ridgeW * 0.38f, ridgeH - 1.6.dp.toPx()),
        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
    )

    // Top edge bevel specular line
    drawLine(
        color = palette.shellHighlight.copy(alpha = 0.65f),
        start = Offset(12.dp.toPx(), 1.dp.toPx()),
        end = Offset(w - 12.dp.toPx(), 1.dp.toPx()),
        strokeWidth = 1.2.dp.toPx()
    )

    // 5. Iconic Diagonal 6-Slot Acoustic Speaker Grille in the Sweeping Bottom-Right Corner
    val grilleCenter = Offset(w - 45.dp.toPx(), h - 38.dp.toPx())
    val slotCount = 6
    val slotSpacing = 8.4.dp.toPx()
    val slotWidth = 3.5.dp.toPx()

    rotate(degrees = -28f, pivot = grilleCenter) {
        for (i in 0 until slotCount) {
            val offsetFromCenter = (i - (slotCount - 1) / 2f) * slotSpacing
            // Outer slots slightly shorter to follow the rounded bottom-right shell curve
            val lengthScale = when (i) {
                0, 5 -> 0.72f
                1, 4 -> 0.90f
                else -> 1.0f
            }
            val slotLen = 36.dp.toPx() * lengthScale
            val sx = grilleCenter.x + offsetFromCenter - slotWidth * 0.5f
            val sy = grilleCenter.y - slotLen * 0.5f

            // Lower-right bright beveled ABS lip catching studio light
            drawRoundRect(
                color = palette.speakerSlotRim.copy(alpha = 0.78f),
                topLeft = Offset(sx + 1.dp.toPx(), sy + 1.2.dp.toPx()),
                size = Size(slotWidth, slotLen),
                cornerRadius = CornerRadius(slotWidth * 0.5f, slotWidth * 0.5f)
            )
            // Deeply carved dark acoustic slot
            drawRoundRect(
                color = palette.speakerSlotDark,
                topLeft = Offset(sx, sy),
                size = Size(slotWidth, slotLen),
                cornerRadius = CornerRadius(slotWidth * 0.5f, slotWidth * 0.5f)
            )
            // Subtle inner acoustic mesh shimmer responding gently to playback energy
            if (audioEnergy > 0.1f) {
                drawRoundRect(
                    color = Color.White.copy(alpha = (audioEnergy * 0.12f).coerceIn(0f, 0.14f)),
                    topLeft = Offset(sx + 0.6.dp.toPx(), sy + slotLen * 0.25f),
                    size = Size(slotWidth - 1.2.dp.toPx(), slotLen * 0.5f),
                    cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                )
            }
        }
    }
}

/**
 * Recessed dark slate acrylic display lens with iconic dual burgundy & navy pin-stripes,
 * "DOT MATRIX WITH STEREO SOUND" legend, breathing crimson BATTERY LED, and authentic
 * 4-shade dot-matrix LCD screen.
 */
@Composable
private fun DmgDisplayLensAssembly(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    shellPalette: DmgShellPalette,
    lcdPalette: DmgLcdPalette,
    visualMode: DmgLcdVisualMode,
    highContrastGrid: Boolean,
    isPlaying: Boolean,
    bpm: Int,
    batteryBreath: Float,
    pixelBurstEnergy: Float,
    lcdToastText: String?,
    fftBlocks: FloatArray,
    fftPeaks: FloatArray,
    wavePhase: Float,
    trackerRow: Int,
    frameTick: Int,
    monoFont: FontFamily,
    onTapLcd: () -> Unit
) {
    // Classic asymmetric rounded bezel lens (matching bottom-right bevel curve)
    val lensShape = RoundedCornerShape(
        topStart = 10.dp,
        topEnd = 10.dp,
        bottomStart = 10.dp,
        bottomEnd = 30.dp
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(lensShape)
            .background(
                Brush.verticalGradient(listOf(shellPalette.lensOuter, shellPalette.lensInner))
            )
            .border(
                width = 1.5.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.Black.copy(alpha = 0.65f),
                        shellPalette.shellHighlight.copy(alpha = 0.55f)
                    )
                ),
                shape = lensShape
            )
            .padding(start = 10.dp, end = 14.dp, top = 8.dp, bottom = 12.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top Dual Pin-Stripes (Burgundy & Navy) flanking "DOT MATRIX WITH STEREO SOUND"
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left dual pin-stripe segment
                Column(
                    modifier = Modifier.weight(0.28f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(shellPalette.stripeTop)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(shellPalette.stripeBottom)
                    )
                }

                Text(
                    text = "DOT MATRIX WITH STEREO SOUND",
                    color = shellPalette.lensText,
                    fontSize = 6.2.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = monoFont,
                    letterSpacing = 0.4.sp,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 6.dp),
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )

                // Right dual pin-stripe segment
                Column(
                    modifier = Modifier.weight(0.14f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(shellPalette.stripeTop)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(shellPalette.stripeBottom)
                    )
                }
            }

            Spacer(modifier = Modifier.height(7.dp))

            // Middle Lens Area: Left Glowing Crimson BATTERY LED + Recessed 4-Shade Dot-Matrix LCD
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left BATTERY Indicator Column
                Column(
                    modifier = Modifier
                        .width(34.dp)
                        .padding(end = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Canvas(modifier = Modifier.size(16.dp)) {
                        @Suppress("UNUSED_VARIABLE")
                        val tick = frameTick
                        val c = Offset(size.width * 0.5f, size.height * 0.5f)
                        val ledR = 4.dp.toPx()

                        // Breathing crimson glow aura
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFFF1E2D).copy(alpha = (batteryBreath * 0.72f).coerceIn(0.2f, 0.85f)),
                                    Color(0xFFFF1E2D).copy(alpha = (batteryBreath * 0.25f).coerceIn(0.05f, 0.35f)),
                                    Color.Transparent
                                ),
                                center = c,
                                radius = size.minDimension * 0.55f
                            ),
                            radius = size.minDimension * 0.55f,
                            center = c
                        )
                        // Recessed dark LED ring
                        drawCircle(
                            color = Color(0xFF1A090B),
                            radius = ledR + 0.8.dp.toPx(),
                            center = c
                        )
                        // Glowing crimson jewel
                        val coreColor = lerp(Color(0xFF8A0E18), Color(0xFFFF3846), batteryBreath)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFFFFA8AE), coreColor, Color(0xFF66060D)),
                                center = c - Offset(1.dp.toPx(), 1.dp.toPx()),
                                radius = ledR * 1.25f
                            ),
                            radius = ledR,
                            center = c
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "BATTERY",
                        color = shellPalette.lensText.copy(alpha = 0.88f),
                        fontSize = 5.4.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = monoFont,
                        letterSpacing = 0.2.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Authentic Recessed 4-Shade Dot-Matrix LCD Screen
                DmgFourShadeDotMatrixLcd(
                    track = track,
                    telemetry = telemetry,
                    palette = lcdPalette,
                    visualMode = visualMode,
                    highContrastGrid = highContrastGrid,
                    isPlaying = isPlaying,
                    bpm = bpm,
                    pixelBurstEnergy = pixelBurstEnergy,
                    lcdToastText = lcdToastText,
                    fftBlocks = fftBlocks,
                    fftPeaks = fftPeaks,
                    wavePhase = wavePhase,
                    trackerRow = trackerRow,
                    frameTick = frameTick,
                    monoFont = monoFont,
                    modifier = Modifier
                        .weight(1f)
                        .height(152.dp),
                    onTap = onTapLcd
                )
            }
        }
    }
}

/**
 * Authentic 4-shade Dot-Matrix LCD screen with true pixel-grid cell texture, inner glass
 * air-gap drop shadow, dithered-border album art preview, pixelized 16-bar chiptune FFT,
 * bouncing 8-bit stair-step oscilloscope wave, and live chiptune tracker mode.
 */
@Composable
private fun DmgFourShadeDotMatrixLcd(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    palette: DmgLcdPalette,
    visualMode: DmgLcdVisualMode,
    highContrastGrid: Boolean,
    isPlaying: Boolean,
    bpm: Int,
    pixelBurstEnergy: Float,
    lcdToastText: String?,
    fftBlocks: FloatArray,
    fftPeaks: FloatArray,
    wavePhase: Float,
    trackerRow: Int,
    frameTick: Int,
    monoFont: FontFamily,
    modifier: Modifier = Modifier,
    onTap: () -> Unit
) {
    // Desaturated tint ColorMatrix so album artwork harmonizes cleanly with the 4-shade LCD
    val lcdArtColorFilter = remember(palette) {
        val m = ColorMatrix()
        m.setToSaturation(0.28f)
        ColorFilter.colorMatrix(m)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(palette.shade0)
            .border(1.5.dp, Color(0xFF14181C), RoundedCornerShape(4.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onTap
            )
    ) {
        // 1. Primary 4-Shade Pixel Matrix Graphics Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            @Suppress("UNUSED_VARIABLE")
            val tick = frameTick
            val w = size.width
            val h = size.height

            // Subtle reflective / backlit illumination gradient
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        if (palette.isBacklit) palette.backlightGlow.copy(alpha = 0.38f)
                        else palette.shade0,
                        palette.shade1.copy(alpha = if (palette.isBacklit) 0.25f else 0.35f)
                    ),
                    center = Offset(w * 0.5f, h * 0.45f),
                    radius = w * 0.75f
                )
            )

            // Pixel-crisp top header bar & bottom status divider
            val headerH = 17.dp.toPx()
            val footerY = h - 18.dp.toPx()

            drawRect(
                color = palette.shade3,
                topLeft = Offset(0f, 0f),
                size = Size(w, headerH)
            )
            drawLine(
                color = palette.shade3,
                start = Offset(4.dp.toPx(), footerY),
                end = Offset(w - 4.dp.toPx(), footerY),
                strokeWidth = 1.5.dp.toPx()
            )

            // Layout bounds inside the LCD
            val artColW = if (visualMode == DmgLcdVisualMode.ART_MARQUEE) 76.dp.toPx() else 56.dp.toPx()
            val contentTop = headerH + 4.dp.toPx()
            val contentBot = footerY - 4.dp.toPx()
            val contentH = (contentBot - contentTop).coerceAtLeast(30f)
            val vizLeft = 6.dp.toPx()
            val vizRight = w - artColW - 8.dp.toPx()
            val vizW = (vizRight - vizLeft).coerceAtLeast(48f)

            // 1-bit pixel checkerboard dither frame around the album art zone on the right
            val artBoxSize = if (visualMode == DmgLcdVisualMode.ART_MARQUEE) 64.dp.toPx() else 48.dp.toPx()
            val artX = w - artBoxSize - 7.dp.toPx()
            val artY = contentTop + 2.dp.toPx()
            drawDmgDitherBorderFrame(
                topLeft = Offset(artX - 3.dp.toPx(), artY - 3.dp.toPx()),
                frameSize = Size(artBoxSize + 6.dp.toPx(), artBoxSize + 6.dp.toPx()),
                dark = palette.shade3,
                mid = palette.shade2
            )

            // Render active chiptune LCD visualizer mode
            when (visualMode) {
                DmgLcdVisualMode.SPECTRUM_WAVE -> {
                    // Upper 42%: Bouncing 8-bit stair-step oscilloscope wave
                    val waveH = contentH * 0.42f
                    val waveMidY = contentTop + waveH * 0.5f

                    // Pixel dotted center axis
                    val pxStep = 4.dp.toPx()
                    var dx = vizLeft
                    while (dx < vizRight) {
                        drawRect(
                            color = palette.shade2.copy(alpha = 0.55f),
                            topLeft = Offset(dx, waveMidY),
                            size = Size(2.dp.toPx(), 1.5.dp.toPx())
                        )
                        dx += pxStep * 2f
                    }

                    // Quantized 8-bit stepped oscilloscope blocks
                    val steps = 28
                    val stepW = vizW / steps
                    val samples = telemetry.waveform
                    val pxUnit = 2.4.dp.toPx()
                    val stepPath = Path()
                    for (i in 0 until steps) {
                        val x0 = vizLeft + i * stepW
                        val x1 = x0 + stepW
                        val rawS = if (samples.isNotEmpty()) {
                            samples[(i + (wavePhase * 10f).toInt()) % samples.size]
                        } else 0f
                        // Pulse-wave chiptune harmonic bounce
                        val chipPulse = if (isPlaying) {
                            val s = sin(wavePhase * 6.5f + i * 0.52f)
                            (if (s >= 0f) 0.45f else -0.45f) * (0.25f + telemetry.overallEnergy * 0.7f)
                        } else {
                            sin(wavePhase * 2f + i * 0.4f) * 0.08f
                        }
                        val combined = (rawS * 0.78f + chipPulse * 0.45f).coerceIn(-1f, 1f)
                        // Quantize vertically to discrete 8-bit LCD pixel steps!
                        val quantY = waveMidY - (combined * (waveH * 0.44f) / pxUnit).roundToInt() * pxUnit
                        if (i == 0) {
                            stepPath.moveTo(x0, quantY)
                        } else {
                            stepPath.lineTo(x0, quantY)
                        }
                        stepPath.lineTo(x1, quantY)
                    }
                    drawPath(
                        path = stepPath,
                        color = palette.shade3,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Square, join = StrokeJoin.Miter)
                    )

                    // Lower 54%: Pixelized 16-bar chiptune FFT spectrum with discrete brick pixels & peak caps
                    val specTop = contentTop + waveH + 4.dp.toPx()
                    val specH = (contentBot - specTop).coerceAtLeast(24f)
                    val bars = 16
                    val barGap = 1.6.dp.toPx()
                    val barW = (vizW - barGap * (bars - 1)) / bars
                    val rows = 9
                    val rowGap = 1.3.dp.toPx()
                    val rowH = (specH - rowGap * (rows - 1)) / rows

                    for (b in 0 until bars) {
                        val bx = vizLeft + b * (barW + barGap)
                        val litCount = (fftBlocks[b] * rows).roundToInt().coerceIn(0, rows)
                        val peakIdx = (fftPeaks[b] * rows).roundToInt().coerceIn(0, rows - 1)

                        for (r in 0 until rows) {
                            val ry = specTop + (rows - 1 - r) * (rowH + rowGap)
                            val isLit = r < litCount
                            val isPeak = r == peakIdx && fftPeaks[b] > 0.1f
                            val pixelColor = when {
                                isPeak -> palette.shade3
                                isLit && r >= rows - 2 -> palette.shade3
                                isLit -> palette.shade2
                                else -> palette.shade1.copy(alpha = 0.55f)
                            }
                            drawRect(
                                color = pixelColor,
                                topLeft = Offset(bx, ry),
                                size = Size(barW, rowH)
                            )
                        }
                    }
                }

                DmgLcdVisualMode.CHIP_TRACKER -> {
                    // 4-Channel Chiptune Tracker Matrix (PU1 / PU2 / WAV / NOI)
                    val colCount = 4
                    val colGap = 4.dp.toPx()
                    val colW = (vizW - colGap * (colCount - 1)) / colCount
                    val chLevels = floatArrayOf(
                        telemetry.bassEnergy,
                        telemetry.midEnergy,
                        telemetry.trebleEnergy,
                        telemetry.beatPulse
                    )
                    val visibleRows = 7
                    val rowH = contentH / visibleRows

                    for (r in 0 until visibleRows) {
                        val ry = contentTop + r * rowH
                        val isPlayRow = r == 3
                        if (isPlayRow) {
                            drawRect(
                                color = palette.shade3,
                                topLeft = Offset(vizLeft, ry),
                                size = Size(vizW, rowH - 1.dp.toPx())
                            )
                        }
                        for (c in 0 until colCount) {
                            val cx = vizLeft + c * (colW + colGap)
                            val stepIdx = (trackerRow + r + c * 3) % 16
                            val activeCell = ((stepIdx + c) % 3 == 0) || (chLevels[c] > 0.35f && isPlaying)
                            val barFill = if (activeCell) {
                                (0.35f + chLevels[c] * 0.65f).coerceIn(0.25f, 1f)
                            } else 0.14f

                            drawRect(
                                color = if (isPlayRow) palette.shade0 else palette.shade2,
                                topLeft = Offset(cx + 2.dp.toPx(), ry + 2.5.dp.toPx()),
                                size = Size((colW - 4.dp.toPx()) * barFill, (rowH - 5.dp.toPx()).coerceAtLeast(2.dp.toPx()))
                            )
                        }
                    }
                }

                DmgLcdVisualMode.PIXEL_VU -> {
                    // Dual chunky pixel stereo VU meters + 8-bit diamond phase scope
                    val vuH = 14.dp.toPx()
                    val segs = 14
                    val segGap = 1.8.dp.toPx()
                    val segW = (vizW - segGap * (segs - 1)) / segs
                    val leftLvl = if (isPlaying) telemetry.leftVu.coerceIn(0.06f, 1f) else 0.08f
                    val rightLvl = if (isPlaying) telemetry.rightVu.coerceIn(0.06f, 1f) else 0.08f

                    for (i in 0 until segs) {
                        val threshold = (i + 1) / segs.toFloat()
                        val sx = vizLeft + i * (segW + segGap)
                        drawRect(
                            color = if (leftLvl >= threshold - 0.04f) palette.shade3 else palette.shade1,
                            topLeft = Offset(sx, contentTop + 6.dp.toPx()),
                            size = Size(segW, vuH)
                        )
                        drawRect(
                            color = if (rightLvl >= threshold - 0.04f) palette.shade3 else palette.shade1,
                            topLeft = Offset(sx, contentTop + vuH + 12.dp.toPx()),
                            size = Size(segW, vuH)
                        )
                    }

                    // Lower pixel pulse diamond reacting to beatPulse & overallEnergy
                    val scopeCenter = Offset(vizLeft + vizW * 0.5f, contentBot - 22.dp.toPx())
                    val pulseR = (10.dp.toPx() + (telemetry.overallEnergy + telemetry.beatPulse) * 14.dp.toPx())
                        .coerceAtMost(24.dp.toPx())
                    val diamond = Path().apply {
                        moveTo(scopeCenter.x, scopeCenter.y - pulseR)
                        lineTo(scopeCenter.x + pulseR * 1.45f, scopeCenter.y)
                        lineTo(scopeCenter.x, scopeCenter.y + pulseR)
                        lineTo(scopeCenter.x - pulseR * 1.45f, scopeCenter.y)
                        close()
                    }
                    drawPath(diamond, color = palette.shade2)
                    drawPath(diamond, color = palette.shade3, style = Stroke(width = 2.dp.toPx()))
                }

                DmgLcdVisualMode.ART_MARQUEE -> {
                    // Chunky 8-bar bass-heavy pixel bounce next to expanded dithered cover art
                    val bars = 8
                    val barGap = 3.dp.toPx()
                    val barW = (vizW - barGap * (bars - 1)) / bars
                    for (b in 0 until bars) {
                        val bx = vizLeft + b * (barW + barGap)
                        val lvl = fftBlocks[(b * 2) % 16].coerceIn(0.08f, 1f)
                        val bh = contentH * lvl
                        drawRect(
                            color = palette.shade2,
                            topLeft = Offset(bx, contentBot - bh),
                            size = Size(barW, bh)
                        )
                        drawRect(
                            color = palette.shade3,
                            topLeft = Offset(bx, contentBot - bh),
                            size = Size(barW, 3.dp.toPx())
                        )
                    }
                }
            }

            // 8-Bit A-Button Pixel Ripple Burst FX when user taps A or START!
            if (pixelBurstEnergy > 0.05f) {
                val burstR = (1f - pixelBurstEnergy) * w * 0.55f + 8.dp.toPx()
                drawRect(
                    color = palette.shade3.copy(alpha = (pixelBurstEnergy * 0.75f).coerceIn(0f, 0.8f)),
                    topLeft = Offset(w * 0.5f - burstR, h * 0.5f - burstR * 0.6f),
                    size = Size(burstR * 2f, burstR * 1.2f),
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }

            // Authentic Dot-Matrix LCD Pixel Cell Grid Texture (horizontal & vertical subpixel lines)
            val gridStep = 2.6.dp.toPx()
            val gridAlpha = if (highContrastGrid) 0.18f else 0.08f
            var gx = 0f
            while (gx < w) {
                drawLine(
                    color = palette.shade3.copy(alpha = gridAlpha),
                    start = Offset(gx, 0f),
                    end = Offset(gx, h),
                    strokeWidth = 0.5.dp.toPx()
                )
                gx += gridStep
            }
            var gy = 0f
            while (gy < h) {
                drawLine(
                    color = palette.shade3.copy(alpha = gridAlpha * 1.15f),
                    start = Offset(0f, gy),
                    end = Offset(w, gy),
                    strokeWidth = 0.5.dp.toPx()
                )
                gy += gridStep
            }

            // Classic DMG-01 Recessed Inner Glass Air-Gap Drop Shadow (top & left edge)
            drawRect(
                brush = Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.34f),
                    0.09f to Color.Transparent
                )
            )
            drawRect(
                brush = Brush.horizontalGradient(
                    0f to Color.Black.copy(alpha = 0.28f),
                    0.06f to Color.Transparent
                )
            )

            // Subtle Diagonal Acrylic Glass Glare Highlight
            val glassGlare = Path().apply {
                moveTo(0f, 0f)
                lineTo(w * 0.36f, 0f)
                lineTo(w * 0.12f, h)
                lineTo(0f, h)
                close()
            }
            drawPath(glassGlare, color = Color.White.copy(alpha = 0.07f))
        }

        // 2. Crisp Pixel Typography & Dither-Framed Album Art Overlay
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Inverted Pixel Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(17.dp)
                    .padding(horizontal = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isPlaying) "▶ PLAY ${bpm}BPM" else "❚❚ PAUSE ${bpm}BPM",
                    color = palette.shade0,
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = monoFont,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )

                // 4-Channel Chiptune Activity Dots (PU1, PU2, WAV, NOI)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val chActive = listOf(
                        telemetry.bassEnergy > 0.22f,
                        telemetry.midEnergy > 0.22f,
                        telemetry.trebleEnergy > 0.22f,
                        telemetry.beatPulse > 0.25f
                    )
                    chActive.forEach { lit ->
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .background(if (isPlaying && lit) palette.shade0 else palette.shade2)
                        )
                    }
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = visualMode.label,
                        color = palette.shade0,
                        fontSize = 7.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = monoFont,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Middle Right Column: Dither-Framed Album Art Preview + Chiptune Metadata
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                val artSizeDp = if (visualMode == DmgLcdVisualMode.ART_MARQUEE) 64.dp else 48.dp
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 6.dp, end = 7.dp)
                        .width(artSizeDp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(artSizeDp)
                            .background(palette.shade1)
                            .border(1.dp, palette.shade3),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!track.artUri.isNullOrBlank()) {
                            AsyncImage(
                                model = track.artUri,
                                contentDescription = track.title,
                                contentScale = ContentScale.Crop,
                                colorFilter = lcdArtColorFilter,
                                modifier = Modifier.fillMaxSize()
                            )
                            // Authentic LCD tint glaze over the desaturated artwork
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(palette.shade0.copy(alpha = 0.34f))
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = palette.shade3,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = if (visualMode == DmgLcdVisualMode.CHIP_TRACKER) {
                            "ROW ${String.format(Locale.US, "%02X", trackerRow)} ${CHIP_TRACKER_NOTES[trackerRow % 16]}"
                        } else {
                            "${track.codec.uppercase(Locale.US)} ${track.sampleRateHz / 1000}K"
                        },
                        color = palette.shade3,
                        fontSize = 6.5.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = monoFont,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                    Text(
                        text = track.artist.uppercase(Locale.US),
                        color = palette.shade2,
                        fontSize = 6.2.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = monoFont,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }
            }

            // Bottom Chiptune Track Title / Toast Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp)
                    .padding(horizontal = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = lcdToastText ?: "♪ ${track.title.uppercase(Locale.US)}",
                    color = palette.shade3,
                    fontSize = 7.8.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = monoFont,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                    softWrap = false,
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "4CH",
                    color = palette.shade2,
                    fontSize = 7.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = monoFont
                )
            }
        }
    }
}

/**
 * Draws a crisp 1-bit pixel checkerboard dither border around the LCD album art frame.
 */
private fun DrawScope.drawDmgDitherBorderFrame(
    topLeft: Offset,
    frameSize: Size,
    dark: Color,
    mid: Color
) {
    val px = 2.dp.toPx()
    val cols = (frameSize.width / px).toInt().coerceAtLeast(2)
    val rows = (frameSize.height / px).toInt().coerceAtLeast(2)
    for (c in 0 until cols) {
        drawRect(
            color = if (c % 2 == 0) dark else mid,
            topLeft = Offset(topLeft.x + c * px, topLeft.y),
            size = Size(px, px)
        )
        drawRect(
            color = if (c % 2 == 1) dark else mid,
            topLeft = Offset(topLeft.x + c * px, topLeft.y + (rows - 1) * px),
            size = Size(px, px)
        )
    }
    for (r in 1 until rows - 1) {
        drawRect(
            color = if (r % 2 == 0) dark else mid,
            topLeft = Offset(topLeft.x, topLeft.y + r * px),
            size = Size(px, px)
        )
        drawRect(
            color = if (r % 2 == 1) dark else mid,
            topLeft = Offset(topLeft.x + (cols - 1) * px, topLeft.y + r * px),
            size = Size(px, px)
        )
    }
}

/**
 * Raised dark-charcoal Cross D-Pad set inside a sculpted circular recess with directional
 * embossed arrow indicators, 3-ridge arm grips, concave pivot dimple, and 4 interactive tap zones.
 */
@Composable
private fun DmgTactileCrossDPad(
    shellPalette: DmgShellPalette,
    activeDirection: DmgDPadDirection,
    onDirectionTap: (DmgDPadDirection) -> Unit,
    onRelease: () -> Unit
) {
    val shiftX by animateFloatAsState(
        targetValue = when (activeDirection) {
            DmgDPadDirection.LEFT -> -1.8f
            DmgDPadDirection.RIGHT -> 1.8f
            else -> 0f
        },
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "dpadX"
    )
    val shiftY by animateFloatAsState(
        targetValue = when (activeDirection) {
            DmgDPadDirection.UP -> -1.8f
            DmgDPadDirection.DOWN -> 1.8f
            else -> 0f
        },
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "dpadY"
    )

    Box(
        modifier = Modifier
            .size(104.dp)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { offset ->
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.5f
                        val dx = offset.x - cx
                        val dy = offset.y - cy
                        val dir = if (abs(dx) > abs(dy)) {
                            if (dx < 0f) DmgDPadDirection.LEFT else DmgDPadDirection.RIGHT
                        } else {
                            if (dy < 0f) DmgDPadDirection.UP else DmgDPadDirection.DOWN
                        }
                        onDirectionTap(dir)
                        tryAwaitRelease()
                        onRelease()
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width * 0.5f, size.height * 0.5f)
            val dishR = size.minDimension * 0.48f

            // Recessed circular shell dish under the D-Pad
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        shellPalette.dpadWell,
                        shellPalette.shellHighlight.copy(alpha = 0.55f)
                    ),
                    center = c + Offset(2.dp.toPx(), 2.dp.toPx()),
                    radius = dishR * 1.15f
                ),
                radius = dishR,
                center = c
            )

            // 4 Embossed directional arrow triangles around the dish perimeter
            val arrowDist = dishR * 0.87f
            val arrowR = 3.2.dp.toPx()
            val arrowCol = shellPalette.grooveDark.copy(alpha = 0.8f)
            for (angle in listOf(0f, 90f, 180f, 270f)) {
                rotate(degrees = angle, pivot = c) {
                    val tip = Offset(c.x, c.y - arrowDist - arrowR)
                    val path = Path().apply {
                        moveTo(tip.x, tip.y)
                        lineTo(tip.x - arrowR, tip.y + arrowR * 1.5f)
                        lineTo(tip.x + arrowR, tip.y + arrowR * 1.5f)
                        close()
                    }
                    drawPath(path, color = arrowCol)
                }
            }

            // Raised dark-charcoal cross body (shifts slightly toward pressed arm)
            val pc = c + Offset(shiftX.dp.toPx(), shiftY.dp.toPx())
            val armLen = dishR * 0.74f
            val armThick = 24.dp.toPx()
            val cr = CornerRadius(3.5.dp.toPx(), 3.5.dp.toPx())

            // Drop shadow under cross
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.48f),
                topLeft = Offset(pc.x - armThick * 0.5f + 1.5.dp.toPx(), pc.y - armLen + 2.5.dp.toPx()),
                size = Size(armThick, armLen * 2f),
                cornerRadius = cr
            )
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.48f),
                topLeft = Offset(pc.x - armLen + 1.5.dp.toPx(), pc.y - armThick * 0.5f + 2.5.dp.toPx()),
                size = Size(armLen * 2f, armThick),
                cornerRadius = cr
            )

            // Cross vertical & horizontal molded charcoal bars
            val bodyBrush = Brush.linearGradient(
                colors = listOf(shellPalette.dpadBodyTop, shellPalette.dpadBodyBottom),
                start = Offset(pc.x - armLen, pc.y - armLen),
                end = Offset(pc.x + armLen, pc.y + armLen)
            )
            drawRoundRect(
                brush = bodyBrush,
                topLeft = Offset(pc.x - armThick * 0.5f, pc.y - armLen),
                size = Size(armThick, armLen * 2f),
                cornerRadius = cr
            )
            drawRoundRect(
                brush = bodyBrush,
                topLeft = Offset(pc.x - armLen, pc.y - armThick * 0.5f),
                size = Size(armLen * 2f, armThick),
                cornerRadius = cr
            )

            // Crisp top specular bevel edges on cross arms
            drawLine(
                color = Color.White.copy(alpha = 0.16f),
                start = Offset(pc.x - armThick * 0.4f, pc.y - armLen + 1.dp.toPx()),
                end = Offset(pc.x + armThick * 0.4f, pc.y - armLen + 1.dp.toPx()),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = Color.White.copy(alpha = 0.14f),
                start = Offset(pc.x - armLen + 2.dp.toPx(), pc.y - armThick * 0.46f),
                end = Offset(pc.x - armThick * 0.55f, pc.y - armThick * 0.46f),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = Color.White.copy(alpha = 0.14f),
                start = Offset(pc.x + armThick * 0.55f, pc.y - armThick * 0.46f),
                end = Offset(pc.x + armLen - 2.dp.toPx(), pc.y - armThick * 0.46f),
                strokeWidth = 1.dp.toPx()
            )

            // 3 Tactile grip ridges on each of the 4 D-Pad arms
            val ridgeCol = Color.White.copy(alpha = 0.12f)
            val ridgeShadow = Color.Black.copy(alpha = 0.5f)
            for (angle in listOf(0f, 90f, 180f, 270f)) {
                rotate(degrees = angle, pivot = pc) {
                    for (rIdx in 0 until 3) {
                        val ry = pc.y - armLen + 5.5.dp.toPx() + rIdx * 3.6.dp.toPx()
                        drawLine(
                            color = ridgeShadow,
                            start = Offset(pc.x - 6.dp.toPx(), ry),
                            end = Offset(pc.x + 6.dp.toPx(), ry),
                            strokeWidth = 1.3.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = ridgeCol,
                            start = Offset(pc.x - 6.dp.toPx(), ry + 1.dp.toPx()),
                            end = Offset(pc.x + 6.dp.toPx(), ry + 1.dp.toPx()),
                            strokeWidth = 0.9.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            // Concave circular center pivot dimple
            val dimpleR = 8.dp.toPx()
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.55f),
                        shellPalette.dpadBodyBottom,
                        Color.White.copy(alpha = 0.12f)
                    ),
                    center = pc - Offset(2.dp.toPx(), 2.dp.toPx()),
                    radius = dimpleR * 1.4f
                ),
                radius = dimpleR,
                center = pc
            )
        }
    }
}

/**
 * Twin concave burgundy A & B action buttons nestled inside the classic angled recessed stadium bay
 * with angled embossed "B" and "A" legends below.
 */
@Composable
private fun DmgConcaveActionButtonBay(
    shellPalette: DmgShellPalette,
    pressedA: Boolean,
    pressedB: Boolean,
    monoFont: FontFamily,
    onPressA: (Boolean) -> Unit,
    onPressB: (Boolean) -> Unit
) {
    Box(
        modifier = Modifier
            .width(126.dp)
            .height(92.dp),
        contentAlignment = Alignment.Center
    ) {
        // Angled recessed stadium thumb bay (-25°)
        Box(
            modifier = Modifier
                .rotate(-25f)
                .width(114.dp)
                .height(50.dp)
                .clip(RoundedCornerShape(25.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            shellPalette.grooveDark.copy(alpha = 0.55f),
                            shellPalette.abWell,
                            shellPalette.shellHighlight.copy(alpha = 0.6f)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    color = shellPalette.grooveDark.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(25.dp)
                )
        )

        // B Button (lower-left in angled bay)
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = 12.dp, y = (-2).dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            DmgGlossyConcaveButton(
                isPressed = pressedB,
                shellPalette = shellPalette,
                onPressChange = onPressB
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "B",
                color = shellPalette.engravedInk,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                fontFamily = monoFont,
                modifier = Modifier.rotate(-25f)
            )
        }

        // A Button (upper-right in angled bay)
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-12).dp, y = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            DmgGlossyConcaveButton(
                isPressed = pressedA,
                shellPalette = shellPalette,
                onPressChange = onPressA
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "A",
                color = shellPalette.engravedInk,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                fontFamily = monoFont,
                modifier = Modifier.rotate(-25f)
            )
        }
    }
}

@Composable
private fun DmgGlossyConcaveButton(
    isPressed: Boolean,
    shellPalette: DmgShellPalette,
    onPressChange: (Boolean) -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "abScale"
    )
    Box(
        modifier = Modifier
            .size(38.dp)
            .scale(scale)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onPressChange(true)
                        tryAwaitRelease()
                        onPressChange(false)
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width * 0.5f, size.height * 0.5f)
            val r = size.minDimension * 0.46f

            // Button drop shadow
            drawCircle(
                color = Color.Black.copy(alpha = if (isPressed) 0.25f else 0.52f),
                radius = r,
                center = c + Offset(1.dp.toPx(), if (isPressed) 1.dp.toPx() else 2.8.dp.toPx())
            )

            // Glossy outer button skirt
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(shellPalette.abButtonTop, shellPalette.abButtonBottom),
                    start = Offset(c.x - r, c.y - r),
                    end = Offset(c.x + r, c.y + r)
                ),
                radius = r,
                center = c
            )

            // Concave spherical inner thumb dish
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        shellPalette.abButtonBottom,
                        shellPalette.abButtonTop,
                        shellPalette.abButtonHighlight.copy(alpha = 0.72f)
                    ),
                    center = c - Offset(r * 0.25f, r * 0.25f),
                    radius = r * 1.15f
                ),
                radius = r * 0.78f,
                center = c
            )

            // Specular crescent rim highlight
            drawArc(
                color = Color.White.copy(alpha = 0.42f),
                startAngle = 200f,
                sweepAngle = 95f,
                useCenter = false,
                topLeft = Offset(c.x - r * 0.88f, c.y - r * 0.88f),
                size = Size(r * 1.76f, r * 1.76f),
                style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}

/**
 * Slanted soft-rubber SELECT / START pill button inside an angled molded shell slot.
 */
@Composable
private fun DmgSlantedRubberPillButton(
    label: String,
    isPressed: Boolean,
    shellPalette: DmgShellPalette,
    monoFont: FontFamily,
    onPressChange: (Boolean) -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "pillScale"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .rotate(-25f)
            .pointerInput(label) {
                detectTapGestures(
                    onPress = {
                        onPressChange(true)
                        tryAwaitRelease()
                        onPressChange(false)
                    }
                )
            }
    ) {
        // Recessed pill well
        Box(
            modifier = Modifier
                .width(44.dp)
                .height(14.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(shellPalette.pillWell)
                .border(0.8.dp, shellPalette.grooveDark.copy(alpha = 0.55f), RoundedCornerShape(7.dp))
                .padding(2.dp),
            contentAlignment = Alignment.Center
        ) {
            // Soft matte dark-gray rubber cap
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .scale(scale)
                    .clip(RoundedCornerShape(5.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(shellPalette.pillRubberTop, shellPalette.pillRubberBottom)
                        )
                    )
                    .border(
                        0.6.dp,
                        Color.White.copy(alpha = if (isPressed) 0.08f else 0.24f),
                        RoundedCornerShape(5.dp)
                    )
            )
        }

        Spacer(modifier = Modifier.height(3.dp))

        Text(
            text = label,
            color = shellPalette.engravedInk,
            fontSize = 7.2.sp,
            fontWeight = FontWeight.Black,
            fontFamily = monoFont,
            letterSpacing = 0.6.sp
        )
    }
}

private fun dmgLerpFloat(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction
