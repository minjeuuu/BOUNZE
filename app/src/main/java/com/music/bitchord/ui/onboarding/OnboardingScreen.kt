package com.music.bitchord.ui.onboarding

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.R
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.settings.AudioQuality
import com.music.bitchord.data.settings.BounzeFontPairing
import com.music.bitchord.data.settings.BounzePalette
import com.music.bitchord.data.settings.NowPlayingLayout
import com.music.bitchord.sharedui.resources.Res
import com.music.bitchord.sharedui.resources.ic_google_g
import com.music.bitchord.ui.bounze.BounzeBNoteMark
import com.music.bitchord.ui.bounze.BounzeMascotCanvas
import com.music.bitchord.ui.bounze.BounzeNeoBrutalFlagBadge
import com.music.bitchord.ui.bounze.BounzyMood
import com.music.bitchord.ui.bounze.LocalOrngTokens
import com.music.bitchord.ui.player.nowPlayingLayoutLabel
import com.music.bitchord.ui.theme.BounzeBrutalCard
import com.music.bitchord.ui.theme.BounzeContrastGuard
import com.music.bitchord.ui.theme.LocalBounzeTokens
import com.music.bitchord.ui.theme.bounzeBrutalSurface
import com.music.bitchord.ui.theme.buildBounzeTokens
import org.jetbrains.compose.resources.painterResource
import kotlin.math.sin

private const val STEP_WELCOME_NAME = 0
private const val STEP_PALETTE_FONTS = 1
private const val STEP_STAGES = 2
private const val STEP_LYRICS_KARAOKE = 3
private const val STEP_GLOBE_BROADCAST = 4
private const val STEP_AUDIO_ENGINE = 5
private const val STEP_SHELVES_SOCIAL = 6
private const val STEP_ACCOUNT_SIGNIN = 7
private const val STEP_READY = 8
private const val TOTAL_STEPS = 9
private const val NAME_LIMIT = 32

/**
 * Full 9-step BOUNZE! Neo-Editorial Brutalist Interactive Walkthrough.
 *
 * Replaces manual pack downloads (all assets & lyrics engines resolve automatically)
 * with live palette/font customization, 34 Now Playing stage selection, Tri-Line lyrics,
 * 247-country 3D Broadcast Globe preview, audio quality tuning, 3D shelves & social tools,
 * and clean Sign-In / Skip onboarding.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    signedIn: Boolean,
    initialName: String,
    onNameChosen: (String) -> Unit,
    onSignIn: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalBounzeTokens.current
    val orngTokens = LocalOrngTokens.current
    val focusManager = LocalFocusManager.current
    val view = LocalView.current

    var step by rememberSaveable { mutableIntStateOf(STEP_WELCOME_NAME) }
    var name by rememberSaveable { mutableStateOf(initialName.ifBlank { "Listener" }) }

    val activePalette by AppSettings.bounzePalette.collectAsStateWithLifecycle()
    val activeFont by AppSettings.bounzeFontPairing.collectAsStateWithLifecycle()
    val activeLayout by AppSettings.nowPlayingLayout.collectAsStateWithLifecycle()
    val triLineEnabled by AppSettings.triLineLyricsEnabled.collectAsStateWithLifecycle()
    val karaokeEnabled by AppSettings.karaokeVocalRemoval.collectAsStateWithLifecycle()
    val audioQuality by AppSettings.audioQualityWifi.collectAsStateWithLifecycle()

    BackHandler(enabled = step > 0) {
        step = (step - 1).coerceAtLeast(0)
    }

    LaunchedEffect(signedIn, step) {
        if (signedIn && step == STEP_ACCOUNT_SIGNIN) {
            step = STEP_READY
        }
    }

    val stepAccents = remember {
        listOf(
            Color(0xFFCCFF00),
            Color(0xFFFF9DE2),
            Color(0xFF7CD4FF),
            Color(0xFFFFD84D),
            Color(0xFF8CFF9B),
            Color(0xFFFFB58A),
            Color(0xFFC7B8FF),
            Color(0xFF38BDF8),
            Color(0xFFCCFF00),
        )
    }
    val stepTitles = remember {
        listOf(
            "WELCOME TO BOUNZE!",
            "PALETTES & TYPOGRAPHY",
            "34 NOW PLAYING STAGES",
            "TRI-LINE LYRICS & KARAOKE",
            "247-COUNTRY 3D GLOBE",
            "AUDIOPHILE SOUND ENGINE",
            "SHELVES, RICOCHET & AUX",
            "CONNECT YOUR MUSIC",
            "READY TO SPIN",
        )
    }
    val activeAccent = stepAccents[step.coerceIn(0, stepAccents.lastIndex)]
    val progressFrac by animateFloatAsState(
        targetValue = (step + 1).toFloat() / TOTAL_STEPS.toFloat(),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "walkthroughProgress",
    )

    val inf = rememberInfiniteTransition(label = "walkthroughInf")
    val spin by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(7200, easing = LinearEasing), RepeatMode.Restart),
        label = "wtSpin",
    )
    val pulse by inf.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
        label = "wtPulse",
    )

    fun saveNameIfValid() {
        val cleaned = name.trim().ifBlank { "Listener" }
        onNameChosen(cleaned)
    }

    fun advanceStep() {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        focusManager.clearFocus()
        if (step == STEP_WELCOME_NAME) saveNameIfValid()
        if (step < STEP_READY) {
            val next = step + 1
            step = if (next == STEP_ACCOUNT_SIGNIN && signedIn) STEP_READY else next
        } else {
            saveNameIfValid()
            onFinish()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.canvas)
            .pointerInput(Unit) { detectTapGestures { focusManager.clearFocus() } },
    ) {
        // Subtle brutalist architectural grid paper backdrop
        Canvas(modifier = Modifier.fillMaxSize()) {
            val grid = tokens.border.copy(alpha = if (tokens.isDark) 0.16f else 0.10f)
            val gap = 28.dp.toPx()
            var x = 0f
            while (x < size.width) {
                drawLine(grid, Offset(x, 0f), Offset(x, size.height), 1f)
                x += gap
            }
            var y = 0f
            while (y < size.height) {
                drawLine(grid, Offset(0f, y), Offset(size.width, y), 1f)
                y += gap
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .windowInsetsPadding(com.music.bitchord.ui.components.horizontalSafeInsets)
                .imePadding()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top bar: B-Note mark + Step counter + Skip walkthrough button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BounzeBNoteMark(modifier = Modifier.size(36.dp), bgColor = activeAccent)
                    Column {
                        Text(
                            text = "BOUNZE! SETUP",
                            color = tokens.ink,
                            fontFamily = orngTokens.displayFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp,
                        )
                        Text(
                            text = "STEP ${step + 1} OF $TOTAL_STEPS",
                            color = tokens.mutedInk,
                            fontFamily = orngTokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(tokens.card)
                        .border(2.dp, tokens.border, RoundedCornerShape(8.dp))
                        .clickable {
                            saveNameIfValid()
                            onFinish()
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = "SKIP",
                        color = tokens.ink,
                        fontFamily = orngTokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 11.sp,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Chunky Neo-Brutalist Progress Rail
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(tokens.card)
                    .border(2.dp, Color(0xFF111114), RoundedCornerShape(6.dp)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progressFrac.coerceIn(0.08f, 1f))
                        .background(activeAccent),
                )
            }

            Spacer(Modifier.height(14.dp))

            // Active Step Content Card
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    val forward = targetState >= initialState
                    val slide = tween<IntOffset>(300)
                    (slideInHorizontally(slide) { if (forward) it / 3 else -it / 3 } + fadeIn(tween(220)))
                        .togetherWith(
                            slideOutHorizontally(slide) { if (forward) -it / 3 else it / 3 } + fadeOut(tween(180)),
                        )
                },
                label = "wtStepContent",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
            ) { currentStep ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Header badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(activeAccent)
                            .border(2.dp, Color(0xFF111114), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = stepTitles[currentStep],
                            color = Color(0xFF111114),
                            fontFamily = orngTokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp,
                        )
                    }

                    when (currentStep) {
                        STEP_WELCOME_NAME -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bounzeBrutalSurface(background = tokens.card, cornerRadius = 14.dp)
                                    .padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                BounzeMascotCanvas(
                                    mood = BounzyMood.HAPPY_BOUNCE,
                                    accentColor = activeAccent,
                                    secondaryColor = tokens.accentSecondary,
                                    forceLightRim = tokens.isDark,
                                    beatPulse = (sin(pulse) * 0.5f + 0.5f),
                                    modifier = Modifier.size(116.dp),
                                )
                                Text(
                                    text = "Music built like hardware, styled like print.",
                                    color = tokens.ink,
                                    fontFamily = orngTokens.displayFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 24.sp,
                                    lineHeight = 29.sp,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = "Lossless streaming, local FLAC playback, 34 tactile Now Playing stages, Tri-Line synced lyrics, 3D shelves, and a 247-country broadcast globe.",
                                    color = tokens.mutedInk,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center,
                                )
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = "YOUR DISPLAY NAME",
                                        color = tokens.ink,
                                        fontFamily = orngTokens.monoFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 11.sp,
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(tokens.canvas)
                                            .border(2.5.dp, tokens.accent, RoundedCornerShape(10.dp))
                                            .padding(horizontal = 14.dp, vertical = 14.dp),
                                    ) {
                                        BasicTextField(
                                            value = name,
                                            onValueChange = { name = it.take(NAME_LIMIT) },
                                            singleLine = true,
                                            textStyle = MaterialTheme.typography.titleMedium.copy(
                                                color = tokens.ink,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            cursorBrush = SolidColor(tokens.accent),
                                            keyboardOptions = KeyboardOptions(
                                                capitalization = KeyboardCapitalization.Words,
                                                imeAction = ImeAction.Next,
                                            ),
                                            keyboardActions = KeyboardActions(onNext = { advanceStep() }),
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                    Text(
                                        text = "Shown on Open Aux rooms, Bounceback cards, and Ricochet shares.",
                                        color = tokens.mutedInk,
                                        fontSize = 11.sp,
                                    )
                                }
                            }
                        }

                        STEP_PALETTE_FONTS -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bounzeBrutalSurface(background = tokens.card, cornerRadius = 14.dp)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(Icons.Rounded.Palette, contentDescription = null, tint = activeAccent, modifier = Modifier.size(22.dp))
                                    Text(
                                        text = "Pick your live palette & fonts",
                                        color = tokens.ink,
                                        fontFamily = orngTokens.displayFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 20.sp,
                                    )
                                }
                                Text(
                                    text = "9 Neo-Brutalist color palettes and 9 bundled display font pairings switch instantaneously across the whole app.",
                                    color = tokens.mutedInk,
                                    fontSize = 12.sp,
                                )
                                Text("COLOR PALETTE", color = tokens.ink, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 11.sp)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    BounzePalette.entries.forEach { pal ->
                                        val preview = buildBounzeTokens(
                                            palette = pal,
                                            darkTheme = pal.isDarkDefault,
                                            amoled = pal == BounzePalette.AMOLED_INK,
                                            neobrutalism = true,
                                        )
                                        val selected = activePalette == pal
                                        BounzeBrutalCard(
                                            onClick = { AppSettings.setBounzePalette(pal) },
                                            background = preview.card,
                                            borderColor = if (selected) preview.accent else preview.border,
                                            shadowOffset = 3.dp,
                                            cornerRadius = 8.dp,
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Box(Modifier.size(14.dp).clip(CircleShape).background(preview.accent).border(1.5.dp, preview.ink, CircleShape))
                                                Text(pal.label, color = preview.ink, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                                if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = preview.accent, modifier = Modifier.size(14.dp))
                                            }
                                        }
                                    }
                                }
                                Text("DISPLAY FONT PAIRING", color = tokens.ink, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 11.sp)
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    BounzeFontPairing.entries.forEach { pairing ->
                                        val selected = activeFont == pairing
                                        val bg = if (selected) tokens.accent else tokens.cardElevated
                                        val fg = BounzeContrastGuard.ensureReadable(if (selected) tokens.onAccent else tokens.ink, bg)
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(bg)
                                                .border(2.dp, if (selected) Color(0xFF111114) else tokens.border, RoundedCornerShape(8.dp))
                                                .clickable { AppSettings.setBounzeFontPairing(pairing) }
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                        ) {
                                            Text(pairing.label, color = fg, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }

                        STEP_STAGES -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bounzeBrutalSurface(background = tokens.card, cornerRadius = 14.dp)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(Icons.Rounded.Album, contentDescription = null, tint = activeAccent, modifier = Modifier.size(22.dp))
                                    Text(
                                        text = "34 Now Playing Stages",
                                        color = tokens.ink,
                                        fontFamily = orngTokens.displayFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 20.sp,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(150.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF0E1016))
                                        .border(2.5.dp, activeAccent, RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize().padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        // Spinning vinyl preview
                                        Box(
                                            modifier = Modifier
                                                .size(104.dp)
                                                .rotate(spin)
                                                .clip(CircleShape)
                                                .background(Color(0xFF161820))
                                                .border(3.dp, activeAccent, CircleShape),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Canvas(Modifier.fillMaxSize()) {
                                                drawCircle(Color.White.copy(alpha = 0.2f), size.minDimension * 0.36f, style = Stroke(1.5f))
                                                drawCircle(Color.White.copy(alpha = 0.2f), size.minDimension * 0.28f, style = Stroke(1.5f))
                                                drawCircle(activeAccent, size.minDimension * 0.16f)
                                                drawCircle(Color.Black, size.minDimension * 0.05f)
                                            }
                                        }
                                        // Live equalizer bars preview
                                        Canvas(modifier = Modifier.width(120.dp).height(90.dp)) {
                                            val bars = 10
                                            val bw = size.width / bars * 0.65f
                                            val gap = size.width / bars * 0.35f
                                            for (i in 0 until bars) {
                                                val h = size.height * ((sin(pulse + i * 0.6f) + 1f) * 0.38f + 0.18f)
                                                drawRoundRect(
                                                    color = if (i % 2 == 0) activeAccent else Color(0xFFFF4D9E),
                                                    topLeft = Offset(i * (bw + gap), size.height - h),
                                                    size = Size(bw, h),
                                                    cornerRadius = CornerRadius(4f, 4f),
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = "Choose your starting stage. Switch anytime inside Now Playing or BOUNZE! Studio.",
                                    color = tokens.mutedInk,
                                    fontSize = 12.sp,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    NowPlayingLayout.entries.take(18).forEach { stage ->
                                        val selected = activeLayout == stage
                                        val bg = if (selected) activeAccent else tokens.cardElevated
                                        val fg = BounzeContrastGuard.ensureReadable(if (selected) Color(0xFF111114) else tokens.ink, bg)
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(bg)
                                                .border(1.8.dp, if (selected) Color(0xFF111114) else tokens.border, RoundedCornerShape(8.dp))
                                                .clickable { AppSettings.setNowPlayingLayout(stage) }
                                                .padding(horizontal = 9.dp, vertical = 6.dp),
                                        ) {
                                            Text(nowPlayingLayoutLabel(stage), color = fg, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }

                        STEP_LYRICS_KARAOKE -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bounzeBrutalSurface(background = tokens.card, cornerRadius = 14.dp)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(Icons.Rounded.Lyrics, contentDescription = null, tint = activeAccent, modifier = Modifier.size(22.dp))
                                    Text(
                                        text = "Tri-Line Synced Lyrics",
                                        color = tokens.ink,
                                        fontFamily = orngTokens.displayFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 20.sp,
                                    )
                                }
                                // Live Neo-Brutalist Tri-Line Card Preview
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF14151C))
                                        .border(2.5.dp, activeAccent, RoundedCornerShape(12.dp))
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "ORIGINAL + ROMANIZATION + TRANSLATION",
                                        color = activeAccent,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 9.sp,
                                    )
                                    Text(
                                        text = "밤하늘의 별빛처럼 빛나고 있어",
                                        color = Color.White,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 18.sp,
                                    )
                                    Text(
                                        text = "Bamhaneurui byeolbitcheoreom bitnago isseo",
                                        color = Color(0xFFFFD84D),
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                    )
                                    Text(
                                        text = "Shining brightly like starlight in the night sky",
                                        color = Color(0xFFC5C9D6),
                                        fontSize = 12.sp,
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Tri-Line Lyrics Display", color = tokens.ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text("Show original, pronunciation, and translation together", color = tokens.mutedInk, fontSize = 11.sp)
                                    }
                                    Switch(checked = triLineEnabled, onCheckedChange = AppSettings::setTriLineLyricsEnabled)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Karaoke Vocal Focus", color = tokens.ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text("Suppress lead vocals for clean sing-along sessions", color = tokens.mutedInk, fontSize = 11.sp)
                                    }
                                    Switch(checked = karaokeEnabled, onCheckedChange = AppSettings::setKaraokeVocalRemoval)
                                }
                            }
                        }

                        STEP_GLOBE_BROADCAST -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bounzeBrutalSurface(background = tokens.card, cornerRadius = 14.dp)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(Icons.Rounded.Public, contentDescription = null, tint = activeAccent, modifier = Modifier.size(22.dp))
                                    Text(
                                        text = "Live TV & World Radio Globe",
                                        color = tokens.ink,
                                        fontFamily = orngTokens.displayFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 20.sp,
                                    )
                                }
                                Text(
                                    text = "Spin a real 3D globe across 247 countries and territories with pure-vector flags, instant 2D flat atlas switching, live television streams, and thousands of international radio stations.",
                                    color = tokens.mutedInk,
                                    fontSize = 13.sp,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    listOf(
                                        "PH" to "Philippines",
                                        "KR" to "South Korea",
                                        "JP" to "Japan",
                                        "US" to "United States",
                                        "GB" to "United Kingdom",
                                        "FR" to "France",
                                        "BR" to "Brazil",
                                        "DE" to "Germany",
                                    ).forEach { (iso, country) ->
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(tokens.cardElevated)
                                                .border(1.8.dp, tokens.border, RoundedCornerShape(8.dp))
                                                .padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            BounzeNeoBrutalFlagBadge(countryCode = iso, width = 24.dp, height = 16.dp)
                                            Text(country, color = tokens.ink, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }

                        STEP_AUDIO_ENGINE -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bounzeBrutalSurface(background = tokens.card, cornerRadius = 14.dp)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(Icons.Rounded.Equalizer, contentDescription = null, tint = activeAccent, modifier = Modifier.size(22.dp))
                                    Text(
                                        text = "Bit-Perfect Audio Pipeline",
                                        color = tokens.ink,
                                        fontFamily = orngTokens.displayFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 20.sp,
                                    )
                                }
                                Text(
                                    text = "Direct USB DAC output, native FLAC & DSD decoding, 100-point live signal path fidelity gauge, ReplayGain loudness leveling, and full parametric EQ.",
                                    color = tokens.mutedInk,
                                    fontSize = 12.sp,
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AudioQuality.entries.reversed().forEach { q ->
                                        val selected = audioQuality == q
                                        val bg = if (selected) activeAccent else tokens.cardElevated
                                        val fg = BounzeContrastGuard.ensureReadable(if (selected) Color(0xFF111114) else tokens.ink, bg)
                                        BounzeBrutalCard(
                                            onClick = {
                                                AppSettings.setAudioQualityWifi(q)
                                                AppSettings.setAudioQualityCellular(q)
                                            },
                                            background = bg,
                                            borderColor = if (selected) Color(0xFF111114) else tokens.border,
                                            shadowOffset = 3.dp,
                                            cornerRadius = 10.dp,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(q.label, color = fg, fontWeight = FontWeight.Black, fontSize = 14.sp)
                                                    Text(q.detail, color = fg.copy(alpha = 0.8f), fontSize = 11.sp)
                                                }
                                                Text(q.hourly, color = fg, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        STEP_SHELVES_SOCIAL -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bounzeBrutalSurface(background = tokens.card, cornerRadius = 14.dp)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = "Physical Library & Live Rooms",
                                    color = tokens.ink,
                                    fontFamily = orngTokens.displayFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 20.sp,
                                )
                                listOf(
                                    Triple(Icons.Rounded.LibraryMusic, "3D Record Shelves", "Browse your albums as physical vinyl spines and pull out sleeves right from your shelf."),
                                    Triple(Icons.Rounded.Wifi, "Ricochet P2P Transfer", "Beam lossless tracks, full albums, and playlists straight to nearby phones with zero internet."),
                                    Triple(Icons.Rounded.Groups, "Open Aux Rooms", "Listen together in real-time synchronized rooms across Wi-Fi or mobile networks worldwide."),
                                    Triple(Icons.Rounded.GraphicEq, "Bounzeback Recaps", "Dynamic Neo-Brutalist listening stories, poster cards, and all-time stats."),
                                ).forEach { (icon, title, desc) ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(tokens.cardElevated)
                                            .border(2.dp, tokens.border, RoundedCornerShape(10.dp))
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(activeAccent)
                                                .border(2.dp, Color(0xFF111114), RoundedCornerShape(8.dp)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(icon, contentDescription = null, tint = Color(0xFF111114), modifier = Modifier.size(20.dp))
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(title, color = tokens.ink, fontWeight = FontWeight.Black, fontSize = 14.sp)
                                            Text(desc, color = tokens.mutedInk, fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }

                        STEP_ACCOUNT_SIGNIN -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bounzeBrutalSurface(background = tokens.card, cornerRadius = 14.dp)
                                    .padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                BounzeMascotCanvas(
                                    mood = BounzyMood.LISTENING_VIBE,
                                    accentColor = activeAccent,
                                    secondaryColor = tokens.accentSecondary,
                                    forceLightRim = tokens.isDark,
                                    modifier = Modifier.size(96.dp),
                                )
                                Text(
                                    text = "Connect Your Library",
                                    color = tokens.ink,
                                    fontFamily = orngTokens.displayFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 22.sp,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = "Sign in with Google for YouTube Music or tap any platform below for real in-app WebView login. Lyrics, covers, and 40 studio packs load automatically.",
                                    color = tokens.mutedInk,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center,
                                )
                                BounzeBrutalCard(
                                    onClick = {
                                        saveNameIfValid()
                                        onSignIn()
                                    },
                                    background = Color.White,
                                    borderColor = Color(0xFF111114),
                                    shadowOffset = 4.dp,
                                    cornerRadius = 12.dp,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Image(
                                            painter = painterResource(Res.drawable.ic_google_g),
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = "Sign in with Google (YouTube Music)",
                                            color = Color(0xFF111114),
                                            fontWeight = FontWeight.Black,
                                            fontSize = 15.sp,
                                        )
                                    }
                                }
                                var showAll24PlatformsInWalkthrough by remember { mutableStateOf(false) }
                                if (showAll24PlatformsInWalkthrough) {
                                    com.music.bitchord.ui.bounze.fusion.BounzeFlagshipStudiosHubDialog(
                                        initialPage = com.music.bitchord.ui.bounze.fusion.BounzeFusionStudioPage.PLATFORMS_24,
                                        listenerName = name,
                                        onDismiss = { showAll24PlatformsInWalkthrough = false },
                                    )
                                }
                                BounzeBrutalCard(
                                    onClick = { showAll24PlatformsInWalkthrough = true },
                                    background = Color(0xFF7CD4FF),
                                    borderColor = Color(0xFF111114),
                                    shadowOffset = 3.dp,
                                    cornerRadius = 12.dp,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 13.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "Sign in to Spotify, Apple, TIDAL, Qobuz & 20+ More",
                                            color = Color(0xFF111114),
                                            fontWeight = FontWeight.Black,
                                            fontSize = 13.sp,
                                        )
                                    }
                                }
                                BounzeBrutalCard(
                                    onClick = { step = STEP_READY },
                                    background = tokens.cardElevated,
                                    borderColor = tokens.border,
                                    shadowOffset = 3.dp,
                                    cornerRadius = 12.dp,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 13.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "Skip for now",
                                            color = tokens.ink,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                        )
                                    }
                                }
                            }
                        }

                        STEP_READY -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bounzeBrutalSurface(background = tokens.card, cornerRadius = 14.dp)
                                    .padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                BounzeMascotCanvas(
                                    mood = BounzyMood.CROWN_CHAMPION,
                                    accentColor = activeAccent,
                                    secondaryColor = tokens.accentSecondary,
                                    forceLightRim = tokens.isDark,
                                    beatPulse = (sin(pulse) * 0.5f + 0.5f),
                                    modifier = Modifier.size(116.dp),
                                )
                                Text(
                                    text = "All Set, ${name.trim().ifBlank { "Listener" }}!",
                                    color = tokens.ink,
                                    fontFamily = orngTokens.displayFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 24.sp,
                                    textAlign = TextAlign.Center,
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(tokens.cardElevated)
                                        .border(2.dp, tokens.border, RoundedCornerShape(10.dp))
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    SummaryRow("Palette", activePalette.label, tokens.ink, tokens.mutedInk)
                                    SummaryRow("Typography", activeFont.label, tokens.ink, tokens.mutedInk)
                                    SummaryRow("Stage Style", nowPlayingLayoutLabel(activeLayout), tokens.ink, tokens.mutedInk)
                                    SummaryRow("Audio Quality", audioQuality.label, tokens.ink, tokens.mutedInk)
                                    SummaryRow("Tri-Line Lyrics", if (triLineEnabled) "Enabled" else "Off", tokens.ink, tokens.mutedInk)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Bottom Navigation Row: Back + Next / Enter BOUNZE!
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (step > 0) {
                    BounzeBrutalCard(
                        onClick = { step = (step - 1).coerceAtLeast(0) },
                        background = tokens.card,
                        borderColor = tokens.border,
                        shadowOffset = 3.dp,
                        cornerRadius = 12.dp,
                        modifier = Modifier.weight(0.34f),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = tokens.ink, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("BACK", color = tokens.ink, fontWeight = FontWeight.Black, fontSize = 13.sp)
                        }
                    }
                }
                BounzeBrutalCard(
                    onClick = { advanceStep() },
                    background = activeAccent,
                    borderColor = Color(0xFF111114),
                    shadowOffset = 4.dp,
                    cornerRadius = 12.dp,
                    modifier = Modifier.weight(if (step > 0) 0.66f else 1f),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (step == STEP_READY) "ENTER BOUNZE!" else "CONTINUE",
                            color = Color(0xFF111114),
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp,
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = if (step == STEP_READY) Icons.Rounded.RocketLaunch else Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = Color(0xFF111114),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    ink: Color,
    mutedInk: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = mutedInk, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Text(value, color = ink, fontSize = 12.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
