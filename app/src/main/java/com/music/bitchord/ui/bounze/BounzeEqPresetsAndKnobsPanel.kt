package com.music.bitchord.ui.bounze

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.bounze.AmbientAudioEngine
import com.music.bitchord.data.bounze.AmbientLevels
import com.music.bitchord.data.bounze.BounzeGlobalEqualizerEngine
import com.music.bitchord.data.bounze.EqPresetSpec
import com.music.bitchord.data.bounze.EqPresets
import com.music.bitchord.data.bounze.VibePresetSpec
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.settings.EqualizerMode
import com.music.bitchord.ui.theme.BounzeBrutalCard
import com.music.bitchord.ui.theme.BounzeContrastGuard
import com.music.bitchord.ui.theme.LocalBounzeTokens
import com.music.bitchord.ui.theme.bounzeBrutalSurface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Original BOUNZE! Tactile Rotary Hardware Knobs + 45 Studio EQ Presets + 10 Vibe Presets.
 * Mounted inside EqualizerScreen and directly wired to the live 12-band DSP & playback speed.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BounzeEqPresetsAndKnobsPanel(
    modifier: Modifier = Modifier,
) {
    val tokens = LocalBounzeTokens.current
    val orngTokens = LocalOrngTokens.current

    val bands by AppSettings.equalizerBands.collectAsStateWithLifecycle()
    val preampDb by AppSettings.equalizerPreampDb.collectAsStateWithLifecycle()
    val playbackSpeed by AppSettings.playbackSpeed.collectAsStateWithLifecycle()

    var activeEqName by remember { mutableStateOf("Flat") }
    var activeVibeName by remember { mutableStateOf("Normal") }

    val bassNorm = ((bands.take(3).average().toFloat() + 12f) / 24f).coerceIn(0f, 1f)
    val midNorm = ((bands.drop(3).take(5).average().toFloat() + 12f) / 24f).coerceIn(0f, 1f)
    val trebleNorm = ((bands.drop(8).average().toFloat() + 12f) / 24f).coerceIn(0f, 1f)
    val preampNorm = ((preampDb + 12f) / 24f).coerceIn(0f, 1f)

    fun expand10To12(b10: List<Float>): List<Float> {
        if (b10.size >= 12) return b10.take(12)
        if (b10.size < 10) return List(12) { 0f }
        return listOf(
            b10[0], b10[1], b10[2], b10[3], b10[4], b10[5],
            b10[6], b10[7], (b10[7] + b10[8]) * 0.5f, b10[8],
            (b10[8] + b10[9]) * 0.5f, b10[9],
        )
    }

    fun applyEqPreset(spec: EqPresetSpec) {
        activeEqName = spec.name
        AppSettings.setEqualizerEnabled(true)
        AppSettings.setEqualizerMode(EqualizerMode.MANUAL)
        AppSettings.setEqualizerPreampDb(spec.preampDb)
        AppSettings.setEqualizerBands(expand10To12(spec.bandsDb))
    }

    fun applyVibePreset(vibe: VibePresetSpec) {
        activeVibeName = vibe.name
        AppSettings.setPlaybackSpeed(vibe.speed)
        EqPresets.builtIn.firstOrNull { it.name.equals(vibe.eqPresetName, true) }?.let(::applyEqPreset)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Tactile Rotary Hardware Knobs Rack
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .bounzeBrutalSurface(
                    background = tokens.card,
                    borderColor = tokens.border,
                    shadowOffset = 4.dp,
                    cornerRadius = 14.dp,
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(tokens.accent)
                        .border(1.8.dp, Color(0xFF111114), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = "ANALOG TONE KNOBS",
                        color = tokens.onAccent,
                        fontFamily = orngTokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 10.sp,
                    )
                }
                Text(
                    text = "DRAG UP / DOWN",
                    color = tokens.mutedInk,
                    fontFamily = orngTokens.monoFont,
                    fontSize = 9.5.sp,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                BrutalRotaryKnob(
                    label = "BASS",
                    valueText = "${((bassNorm * 24f) - 12f).roundToInt()} dB",
                    fraction = bassNorm,
                    accent = tokens.accent,
                    onFractionChange = { f ->
                        val db = (f * 24f - 12f).coerceIn(-12f, 12f)
                        val next = bands.toMutableList()
                        for (i in 0 until minOf(3, next.size)) next[i] = db
                        AppSettings.setEqualizerEnabled(true)
                        AppSettings.setEqualizerMode(EqualizerMode.MANUAL)
                        AppSettings.setEqualizerBands(next)
                    },
                )
                BrutalRotaryKnob(
                    label = "MID",
                    valueText = "${((midNorm * 24f) - 12f).roundToInt()} dB",
                    fraction = midNorm,
                    accent = Color(0xFF7CD4FF),
                    onFractionChange = { f ->
                        val db = (f * 24f - 12f).coerceIn(-12f, 12f)
                        val next = bands.toMutableList()
                        for (i in 3 until minOf(8, next.size)) next[i] = db
                        AppSettings.setEqualizerEnabled(true)
                        AppSettings.setEqualizerMode(EqualizerMode.MANUAL)
                        AppSettings.setEqualizerBands(next)
                    },
                )
                BrutalRotaryKnob(
                    label = "TREBLE",
                    valueText = "${((trebleNorm * 24f) - 12f).roundToInt()} dB",
                    fraction = trebleNorm,
                    accent = tokens.accentSecondary,
                    onFractionChange = { f ->
                        val db = (f * 24f - 12f).coerceIn(-12f, 12f)
                        val next = bands.toMutableList()
                        for (i in 8 until next.size) next[i] = db
                        AppSettings.setEqualizerEnabled(true)
                        AppSettings.setEqualizerMode(EqualizerMode.MANUAL)
                        AppSettings.setEqualizerBands(next)
                    },
                )
                BrutalRotaryKnob(
                    label = "PREAMP",
                    valueText = "${preampDb.roundToInt()} dB",
                    fraction = preampNorm,
                    accent = Color(0xFFFFD84D),
                    onFractionChange = { f ->
                        val db = (f * 24f - 12f).coerceIn(-12f, 12f)
                        AppSettings.setEqualizerEnabled(true)
                        AppSettings.setEqualizerPreampDb(db)
                    },
                )
            }
        }

        // 10 BOUNZE! Speed & Vibe Presets (Slowed+Reverb, Nightcore, Sped Up, Lo-Fi, etc.)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .bounzeBrutalSurface(
                    background = tokens.card,
                    borderColor = tokens.border,
                    shadowOffset = 4.dp,
                    cornerRadius = 14.dp,
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "VIBE & SPEED PRESETS (${EqPresets.vibePresets.size})",
                    color = tokens.ink,
                    fontFamily = orngTokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp,
                )
                Text(
                    text = "${String.format("%.2fx", playbackSpeed)}",
                    color = tokens.accent,
                    fontFamily = orngTokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp,
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                EqPresets.vibePresets.forEach { vibe ->
                    val sel = activeVibeName == vibe.name
                    val bg = if (sel) tokens.accentSecondary else tokens.cardElevated
                    val fg = BounzeContrastGuard.ensureReadable(if (sel) Color(0xFF111114) else tokens.ink, bg)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(bg)
                            .border(1.8.dp, if (sel) Color(0xFF111114) else tokens.border, RoundedCornerShape(8.dp))
                            .clickable { applyVibePreset(vibe) }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                    ) {
                        Text(vibe.name, color = fg, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            }
        }

        // 45 Original BOUNZE! Studio, Audiophile, Genre & Hardware EQ Presets
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .bounzeBrutalSurface(
                    background = tokens.card,
                    borderColor = tokens.border,
                    shadowOffset = 4.dp,
                    cornerRadius = 14.dp,
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "BOUNZE! STUDIO EQ PRESETS (${EqPresets.builtIn.size})",
                color = tokens.ink,
                fontFamily = orngTokens.monoFont,
                fontWeight = FontWeight.Black,
                fontSize = 11.sp,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                EqPresets.builtIn.forEach { spec ->
                    val sel = activeEqName == spec.name
                    val bg = if (sel) tokens.accent else tokens.cardElevated
                    val fg = BounzeContrastGuard.ensureReadable(if (sel) tokens.onAccent else tokens.ink, bg)
                    BounzeBrutalCard(
                        onClick = { applyEqPreset(spec) },
                        background = bg,
                        borderColor = if (sel) Color(0xFF111114) else tokens.border,
                        shadowOffset = 2.dp,
                        cornerRadius = 8.dp,
                    ) {
                        Text(
                            text = spec.name,
                            color = fg,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        // Standalone Global Equalizer Mode (External Media Apps)
        val context = LocalContext.current
        LaunchedEffect(Unit) {
            runCatching { BounzeGlobalEqualizerEngine.initialize(context) }
        }
        val globalEqState by BounzeGlobalEqualizerEngine.state.collectAsStateWithLifecycle()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .bounzeBrutalSurface(
                    background = tokens.card,
                    borderColor = tokens.border,
                    shadowOffset = 4.dp,
                    cornerRadius = 14.dp,
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "STANDALONE GLOBAL EQUALIZER",
                        color = tokens.ink,
                        fontFamily = orngTokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 11.sp,
                    )
                    Text(
                        text = "Output: ${globalEqState.activeOutputDevice}  |  Sessions: ${globalEqState.activeSessions.size}",
                        color = tokens.mutedInk,
                        fontFamily = orngTokens.monoFont,
                        fontSize = 10.sp,
                    )
                }
                Switch(
                    checked = globalEqState.enabled,
                    onCheckedChange = { enabled ->
                        BounzeGlobalEqualizerEngine.setEnabled(context, enabled)
                        if (enabled) {
                            BounzeGlobalEqualizerEngine.updateCurve(
                                context = context,
                                preampDb = preampDb,
                                bandsDb = bands.take(10),
                            )
                        }
                    },
                )
            }
        }

        // Procedural Ambient Soundscape Mixer (Rain, Cafe, Vinyl Crackle, Ocean, Fireplace, Brown Noise)
        val ambientEngine = remember { AmbientAudioEngine() }
        var ambientLevels by remember { mutableStateOf(AmbientLevels()) }
        DisposableEffect(Unit) {
            onDispose { ambientEngine.updateLevels(AmbientLevels()) }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .bounzeBrutalSurface(
                    background = tokens.card,
                    borderColor = tokens.border,
                    shadowOffset = 4.dp,
                    cornerRadius = 14.dp,
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "AMBIENT SOUNDSCAPE MIXER",
                    color = tokens.ink,
                    fontFamily = orngTokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp,
                )
                if (ambientLevels.isAnyActive) {
                    Text(
                        text = "MUTE ALL",
                        color = tokens.accentSecondary,
                        fontFamily = orngTokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 10.sp,
                        modifier = Modifier.clickable {
                            ambientLevels = AmbientLevels()
                            ambientEngine.updateLevels(ambientLevels)
                        },
                    )
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val layers = listOf(
                    Triple("Rain", ambientLevels.rain) { v: Float -> ambientLevels.copy(rain = v) },
                    Triple("Vinyl Crackle", ambientLevels.vinyl) { v: Float -> ambientLevels.copy(vinyl = v) },
                    Triple("Cafe", ambientLevels.cafe) { v: Float -> ambientLevels.copy(cafe = v) },
                    Triple("Ocean", ambientLevels.ocean) { v: Float -> ambientLevels.copy(ocean = v) },
                    Triple("Fireplace", ambientLevels.fireplace) { v: Float -> ambientLevels.copy(fireplace = v) },
                    Triple("Brown Noise", ambientLevels.brownNoise) { v: Float -> ambientLevels.copy(brownNoise = v) },
                )
                layers.forEach { (label, level, updater) ->
                    val active = level > 0.01f
                    val bg = if (active) tokens.accent else tokens.cardElevated
                    val fg = BounzeContrastGuard.ensureReadable(if (active) tokens.onAccent else tokens.ink, bg)
                    BounzeBrutalCard(
                        onClick = {
                            val nextLevel = when {
                                level < 0.05f -> 0.45f
                                level < 0.70f -> 0.85f
                                else -> 0f
                            }
                            ambientLevels = updater(nextLevel)
                            ambientEngine.updateLevels(ambientLevels)
                        },
                        background = bg,
                        borderColor = if (active) Color(0xFF111114) else tokens.border,
                        shadowOffset = 2.dp,
                        cornerRadius = 8.dp,
                    ) {
                        Text(
                            text = if (active) "$label ${(level * 100).roundToInt()}%" else label,
                            color = fg,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BrutalRotaryKnob(
    label: String,
    valueText: String,
    fraction: Float,
    accent: Color,
    onFractionChange: (Float) -> Unit,
) {
    val tokens = LocalBounzeTokens.current
    val orngTokens = LocalOrngTokens.current
    var liveFrac by remember(fraction) { mutableFloatStateOf(fraction) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Canvas(
            modifier = Modifier
                .size(64.dp)
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        liveFrac = (liveFrac - dragAmount.y / 140f).coerceIn(0f, 1f)
                        onFractionChange(liveFrac)
                    }
                },
        ) {
            val r = size.minDimension * 0.40f
            val c = Offset(size.width * 0.5f, size.height * 0.5f)
            // Track arc (135 deg -> 405 deg = 270 deg sweep)
            drawArc(
                color = tokens.border.copy(alpha = 0.45f),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(c.x - r * 1.18f, c.y - r * 1.18f),
                size = Size(r * 2.36f, r * 2.36f),
                style = Stroke(width = 5f, cap = StrokeCap.Round),
            )
            drawArc(
                color = accent,
                startAngle = 135f,
                sweepAngle = 270f * liveFrac,
                useCenter = false,
                topLeft = Offset(c.x - r * 1.18f, c.y - r * 1.18f),
                size = Size(r * 2.36f, r * 2.36f),
                style = Stroke(width = 5f, cap = StrokeCap.Round),
            )
            // Solid tactile hardware dial cap
            drawCircle(Color(0xFF111114), radius = r, center = c + Offset(2.5f, 2.5f))
            drawCircle(tokens.cardElevated, radius = r, center = c)
            drawCircle(Color(0xFF111114), radius = r, center = c, style = Stroke(3.5f))
            // Indicator notch
            val angleDeg = 135.0 + liveFrac * 270.0
            val rad = angleDeg * PI / 180.0
            drawLine(
                color = accent,
                start = c + Offset((cos(rad) * r * 0.28f).toFloat(), (sin(rad) * r * 0.28f).toFloat()),
                end = c + Offset((cos(rad) * r * 0.80f).toFloat(), (sin(rad) * r * 0.80f).toFloat()),
                strokeWidth = 5f,
                cap = StrokeCap.Round,
            )
        }
        Text(
            text = label,
            color = tokens.ink,
            fontFamily = orngTokens.monoFont,
            fontWeight = FontWeight.Black,
            fontSize = 10.sp,
        )
        Text(
            text = valueText,
            color = tokens.mutedInk,
            fontFamily = orngTokens.monoFont,
            fontSize = 9.5.sp,
        )
    }
}
