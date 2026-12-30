package com.example.orng.ui.studio

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private enum class RadioBand(
    val shortLabel: String,
    val rangeCaption: String,
    val modeStamp: String
) {
    FM("FM", "88–108 MHz", "FM STEREO"),
    SW("SW", "6.0–18.0 MHz", "SHORTWAVE"),
    DAB("DAB+", "174–240 MHz", "DIGITAL MUX"),
    HIRES("HI-RES", "DIRECT DAC", "CLASS-A TUBE")
}

private object RadioHardwarePalette {
    // Rich American walnut cabinet tones
    val walnutDeep = Color(0xFF21120A)
    val walnutDark = Color(0xFF341C10)
    val walnutMid = Color(0xFF4F2B17)
    val walnutWarm = Color(0xFF6A3A1E)
    val walnutHighlight = Color(0xFF8C532E)
    val walnutFiber = Color(0xFF1A0D07)

    // Brushed vintage brass fillets & trim
    val brassBright = Color(0xFFE7C87D)
    val brassMid = Color(0xFFC59B49)
    val brassDark = Color(0xFF7D5D24)
    val brassShadow = Color(0xFF3B2A0F)

    // Recessed tungsten-amber dial glass
    val dialHousing = Color(0xFF110D0A)
    val dialGlassDark = Color(0xFF1C140C)
    val dialAmberGlow = Color(0xFFFFB84D)
    val dialAmberCore = Color(0xFFFFDC96)
    val dialAmberInk = Color(0xFFFFD88A)
    val dialTealInk = Color(0xFF7CE8C8)
    val dialCrimson = Color(0xFFFF3B2F)
    val dialCrimsonGlow = Color(0xFFFF6E52)

    // EM84 Magic Eye phosphor green
    val magicEyeBack = Color(0xFF0A140F)
    val magicEyeDim = Color(0xFF123B26)
    val magicEyeBright = Color(0xFF35FF88)
    val magicEyeCore = Color(0xFFB8FFD2)

    // Vacuum tube physics
    val tubeChamberBg = Color(0xFF0E0B09)
    val tubeGlassTint = Color(0xFFD6E3EC)
    val tubeGetterSilver = Color(0xFF707880)
    val tubePlateDark = Color(0xFF282B30)
    val tubePlateEdge = Color(0xFF494E57)
    val tubeFilamentHot = Color(0xFFFFF0C2)
    val tubeFilamentOrange = Color(0xFFFF7A1A)
    val tubeHaloAmber = Color(0xFFFF5500)

    // Acoustic tweed & woven brass grille
    val tweedDeep = Color(0xFF1B140E)
    val tweedBase = Color(0xFF2D2116)
    val tweedGold = Color(0xFF8B6B3B)
    val tweedLight = Color(0xFFB5945A)

    // Machined knurled aluminum dials
    val aluBright = Color(0xFFE6E9EE)
    val aluMid = Color(0xFFADB3BC)
    val aluDark = Color(0xFF565C66)
    val aluFace = Color(0xFF272A30)
    val rubberFoot = Color(0xFF141416)
}

@Composable
fun BounzeStudioRetroRadioStage(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    bpm: Int,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val haptics = LocalHapticFeedback.current

    val seedColor = remember(track.artSeedColorHex) {
        parseHexColorSafe(track.artSeedColorHex, RadioHardwarePalette.brassMid)
    }
    val accentColor = remember(track.artAccentColorHex) {
        parseHexColorSafe(track.artAccentColorHex, RadioHardwarePalette.dialAmberGlow)
    }

    // Deterministic per-track initial dial station so every song lands on its own frequency
    val initialTrackDial = remember(track.id) {
        val h = (track.id.hashCode() and 0x7FFFFFFF) % 820
        (0.09f + (h / 1000f)).coerceIn(0.09f, 0.91f)
    }

    var selectedBand by remember {
        mutableStateOf(if (track.isHiRes) RadioBand.HIRES else RadioBand.FM)
    }
    var tuningPosition by remember(track.id) { mutableFloatStateOf(initialTrackDial) }
    var toneBassLevel by remember { mutableFloatStateOf(0.64f) }
    var warmthLevel by remember { mutableFloatStateOf(0.76f) }
    var triodeClassABoost by remember { mutableStateOf(true) }
    var afcLocked by remember { mutableStateOf(true) }

    // Latest telemetry & play state references for 60fps animation physics
    val latestTelemetry by rememberUpdatedState(telemetry)
    val latestIsPlaying by rememberUpdatedState(isPlaying)
    val latestTone by rememberUpdatedState(toneBassLevel)
    val latestWarmth by rememberUpdatedState(warmthLevel)
    val latestTriode by rememberUpdatedState(triodeClassABoost)

    // Smooth 60fps physics state
    var clockSec by remember { mutableFloatStateOf(0f) }
    var sMeterNeedle by remember { mutableFloatStateOf(0.18f) }
    var magicEyeAperture by remember { mutableFloatStateOf(0.24f) }
    var needleMicroDrift by remember { mutableFloatStateOf(0f) }
    var tubeBassGlow by remember { mutableFloatStateOf(0.32f) }
    var tubeMidGlow by remember { mutableFloatStateOf(0.35f) }
    var tubeVocalGlow by remember { mutableFloatStateOf(0.30f) }
    var beatPulseSmooth by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                val dt = if (lastNanos == 0L) {
                    0.016f
                } else {
                    ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                }
                lastNanos = frameNanos
                clockSec += dt

                val t = latestTelemetry
                val playing = latestIsPlaying
                val warmth = latestWarmth
                val tone = latestTone
                val biasBoost = if (latestTriode) 1.15f else 0.92f

                val rawVocal = if (t.centerVocalEnergy >= 0f) {
                    t.centerVocalEnergy.coerceIn(0f, 1f)
                } else {
                    (t.midEnergy * 0.82f + t.trebleEnergy * 0.18f).coerceIn(0f, 1f)
                }

                // Target S-Meter reading driven by overallEnergy + active carrier floor
                val carrierFloor = if (playing) 0.28f else 0.12f
                val targetSMeter = if (playing) {
                    (carrierFloor + t.overallEnergy.coerceIn(0f, 1f) * 0.68f +
                        t.beatPulse.coerceIn(0f, 1f) * 0.09f).coerceIn(0.05f, 0.98f)
                } else {
                    0.12f + 0.012f * sin(clockSec * 1.4f)
                }
                val sMeterRate = if (targetSMeter > sMeterNeedle) 16f else 5.2f
                sMeterNeedle += (targetSMeter - sMeterNeedle) * (1f - kotlin.math.exp((-sMeterRate * dt).toDouble()).toFloat())

                // Target EM84 Magic Eye phosphor aperture driven by rmsLevel
                val targetEye = if (playing) {
                    (0.18f + t.rmsLevel.coerceIn(0f, 1f) * 0.78f + t.peakLevel.coerceIn(0f, 1f) * 0.08f)
                        .coerceIn(0.12f, 0.98f)
                } else {
                    0.16f + 0.02f * sin(clockSec * 2.1f)
                }
                val eyeRate = if (targetEye > magicEyeAperture) 20f else 7.5f
                magicEyeAperture += (targetEye - magicEyeAperture) * (1f - kotlin.math.exp((-eyeRate * dt).toDouble()).toFloat())

                // Micro-pitch vernier needle shimmer when playing
                val targetDrift = if (playing) {
                    val bpmHz = (bpm.coerceIn(60, 200) / 60f) * 0.5f
                    (sin(clockSec * 2f * PI.toFloat() * bpmHz) * 0.0032f +
                        t.beatPulse.coerceIn(0f, 1f) * 0.0055f)
                } else {
                    0f
                }
                needleMicroDrift += (targetDrift - needleMicroDrift) * (1f - kotlin.math.exp((-10f * dt).toDouble()).toFloat())

                // Vacuum tube thermal & audio-reactive brightness (bass, mid, vocal)
                val idleHeater = 0.24f + warmth * 0.28f
                val targetTube1 = if (playing) {
                    (idleHeater + (t.bassEnergy * 0.55f + t.subBassEnergy * 0.25f) * (0.65f + tone * 0.55f)) * biasBoost
                } else {
                    idleHeater * 0.85f
                }.coerceIn(0.18f, 1.0f)

                val targetTube2 = if (playing) {
                    (idleHeater + t.midEnergy * 0.65f + t.overallEnergy * 0.20f) * biasBoost
                } else {
                    idleHeater * 0.88f
                }.coerceIn(0.18f, 1.0f)

                val targetTube3 = if (playing) {
                    (idleHeater + rawVocal * 0.72f + t.trebleEnergy * 0.14f) * biasBoost
                } else {
                    idleHeater * 0.84f
                }.coerceIn(0.18f, 1.0f)

                val thermalAttack = 11f
                val thermalCool = 3.8f
                tubeBassGlow += (targetTube1 - tubeBassGlow) *
                    (1f - kotlin.math.exp((-(if (targetTube1 > tubeBassGlow) thermalAttack else thermalCool) * dt).toDouble()).toFloat())
                tubeMidGlow += (targetTube2 - tubeMidGlow) *
                    (1f - kotlin.math.exp((-(if (targetTube2 > tubeMidGlow) thermalAttack else thermalCool) * dt).toDouble()).toFloat())
                tubeVocalGlow += (targetTube3 - tubeVocalGlow) *
                    (1f - kotlin.math.exp((-(if (targetTube3 > tubeVocalGlow) thermalAttack else thermalCool) * dt).toDouble()).toFloat())

                val targetBeat = if (playing) t.beatPulse.coerceIn(0f, 1f) else 0f
                beatPulseSmooth += (targetBeat - beatPulseSmooth) * (1f - kotlin.math.exp((-14f * dt).toDouble()).toFloat())
            }
        }
    }

    val frequencyReadout = remember(selectedBand, tuningPosition, track.sampleRateHz) {
        formatStationFrequency(selectedBand, tuningPosition, track.sampleRateHz)
    }

    val effectiveNeedlePos = (tuningPosition + needleMicroDrift).coerceIn(0.03f, 0.97f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Main Tabletop Walnut-and-Brushed-Brass Vacuum Tube Receiver Cabinet
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .drawBehind {
                    drawWalnutCabinetBackdrop(
                        warmthLevel = warmthLevel,
                        ambientPulse = beatPulseSmooth
                    )
                }
                .padding(10.dp)
        ) {
            // Inner brass-framed anodized receiver faceplate
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF1A130E),
                                Color(0xFF140F0B),
                                Color(0xFF1C140E)
                            )
                        )
                    )
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                RadioHardwarePalette.brassBright,
                                RadioHardwarePalette.brassDark,
                                RadioHardwarePalette.brassMid,
                                RadioHardwarePalette.brassBright
                            )
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                // 1. TOP ESCUTCHEON HEADER STRIP (Model nameplate + Pilot Lamps)
                RadioTopHeaderStrip(
                    selectedBand = selectedBand,
                    frequencyReadout = frequencyReadout,
                    isPlaying = isPlaying,
                    isHiRes = track.isHiRes || selectedBand == RadioBand.HIRES,
                    afcLocked = afcLocked,
                    onToggleAfc = {
                        afcLocked = !afcLocked
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                )

                // 2. RECESSED BACKLIT AMBER-TUNGSTEN GLASS TUNING DIAL + S-METER + EM84 MAGIC EYE
                RetroGlassTuningDial(
                    band = selectedBand,
                    needlePos = effectiveNeedlePos,
                    sMeterLevel = sMeterNeedle,
                    magicEyeLevel = magicEyeAperture,
                    warmthLevel = warmthLevel,
                    isPlaying = isPlaying,
                    clockSec = clockSec,
                    onScrubTuning = { deltaFraction ->
                        val prevStep = (tuningPosition * 40f).roundToInt()
                        tuningPosition = (tuningPosition + deltaFraction).coerceIn(0.04f, 0.96f)
                        val newStep = (tuningPosition * 40f).roundToInt()
                        if (newStep != prevStep) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp)
                )

                // 3. VISIBLE RECESSED VACUUM TUBE BAY (3 Glowing 12AX7 / EL34 Tubes)
                VacuumTubeBayWindow(
                    tube1Glow = tubeBassGlow,
                    tube2Glow = tubeMidGlow,
                    tube3Glow = tubeVocalGlow,
                    warmthLevel = warmthLevel,
                    triodeClassABoost = triodeClassABoost,
                    clockSec = clockSec,
                    onToggleBiasMode = {
                        triodeClassABoost = !triodeClassABoost
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(114.dp)
                )

                // 4. ACOUSTIC TWEED / BRASS SPEAKER GRILLE WITH EMBEDDED ALBUM ARTWORK SLEEVE BAY
                AcousticTweedGrilleAndSleeveBay(
                    track = track,
                    bpm = bpm,
                    seedColor = seedColor,
                    accentColor = accentColor,
                    bassPulse = beatPulseSmooth,
                    rmsLevel = magicEyeAperture,
                    toneLevel = toneBassLevel,
                    selectedBand = selectedBand,
                    onSelectBand = { band ->
                        selectedBand = band
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                // 5. LOWER BRUSHED BRASS CONTROL DECK WITH 3 MACHINED KNURLED ALUMINUM ROTARY DIALS
                RotaryControlDeckStrip(
                    tuningPosition = tuningPosition,
                    toneBassLevel = toneBassLevel,
                    warmthLevel = warmthLevel,
                    telemetry = telemetry,
                    isPlaying = isPlaying,
                    onTuningChange = { tuningPosition = it },
                    onToneChange = { toneBassLevel = it },
                    onWarmthChange = { warmthLevel = it }
                )

                // 6. BOTTOM ENGRAVED SERIAL / SPEC NAMEPLATE
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF120C08))
                        .border(0.75.dp, RadioHardwarePalette.brassDark.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "BOUNZE R-84 VACUUM TUBE HI-FI",
                        color = RadioHardwarePalette.brassBright,
                        fontFamily = tokens.monoFont,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp
                    )
                    Text(
                        text = "${track.codec.uppercase(Locale.ROOT)} • ${track.bitDepth}B/${track.sampleRateHz / 1000}kHz • $bpm BPM",
                        color = RadioHardwarePalette.dialAmberInk.copy(alpha = 0.85f),
                        fontFamily = tokens.monoFont,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Rubber Vibration Isolation Feet with Brass Collar Washers
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
        ) {
            drawRubberIsolationFeet()
        }
    }
}

@Composable
private fun RadioTopHeaderStrip(
    selectedBand: RadioBand,
    frequencyReadout: String,
    isPlaying: Boolean,
    isHiRes: Boolean,
    afcLocked: Boolean,
    onToggleAfc: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left vintage brass brand crest + active band
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                RadioHardwarePalette.brassBright,
                                RadioHardwarePalette.brassDark
                            )
                        )
                    )
                    .border(1.dp, RadioHardwarePalette.brassShadow, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Radio,
                    contentDescription = null,
                    tint = Color(0xFF1E1208),
                    modifier = Modifier.size(13.dp)
                )
            }
            Column {
                Text(
                    text = frequencyReadout,
                    color = RadioHardwarePalette.dialAmberCore,
                    fontFamily = tokens.monoFont,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp
                )
                Text(
                    text = selectedBand.modeStamp,
                    color = RadioHardwarePalette.brassBright.copy(alpha = 0.78f),
                    fontFamily = tokens.monoFont,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.2.sp
                )
            }
        }

        // Right recessed pilot lamps (STEREO, HI-RES, AFC LOCK)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            JeweledPilotLamp(
                label = "STEREO",
                isLit = isPlaying,
                litColor = RadioHardwarePalette.dialCrimsonGlow,
                haloColor = RadioHardwarePalette.dialCrimson
            )
            JeweledPilotLamp(
                label = "HI-RES",
                isLit = isHiRes,
                litColor = RadioHardwarePalette.dialAmberCore,
                haloColor = RadioHardwarePalette.dialAmberGlow
            )
            JeweledPilotLamp(
                label = "AFC",
                isLit = afcLocked,
                litColor = RadioHardwarePalette.magicEyeBright,
                haloColor = RadioHardwarePalette.magicEyeBright,
                modifier = Modifier.clickable(onClick = onToggleAfc)
            )
        }
    }
}

@Composable
private fun JeweledPilotLamp(
    label: String,
    isLit: Boolean,
    litColor: Color,
    haloColor: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF100B08))
            .border(0.75.dp, RadioHardwarePalette.brassDark.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Canvas(modifier = Modifier.size(9.dp)) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension * 0.44f
            // Outer brass bezel ring
            drawCircle(
                color = RadioHardwarePalette.brassMid,
                radius = r * 1.15f,
                center = c
            )
            if (isLit) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(haloColor.copy(alpha = 0.72f), Color.Transparent),
                        center = c,
                        radius = r * 2.4f
                    ),
                    radius = r * 2.4f,
                    center = c
                )
            }
            // Faceted jewel lens
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (isLit) {
                        listOf(Color.White, litColor, haloColor.copy(alpha = 0.85f))
                    } else {
                        listOf(Color(0xFF443A32), Color(0xFF231C17), Color(0xFF120E0B))
                    },
                    center = Offset(c.x - r * 0.25f, c.y - r * 0.25f),
                    radius = r * 1.15f
                ),
                radius = r * 0.86f,
                center = c
            )
        }
        Text(
            text = label,
            color = if (isLit) litColor else Color(0xFF8A7A68),
            fontFamily = tokens.monoFont,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.7.sp
        )
    }
}

@Composable
private fun RetroGlassTuningDial(
    band: RadioBand,
    needlePos: Float,
    sMeterLevel: Float,
    magicEyeLevel: Float,
    warmthLevel: Float,
    isPlaying: Boolean,
    clockSec: Float,
    onScrubTuning: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(RadioHardwarePalette.dialHousing)
            .border(
                width = 2.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        RadioHardwarePalette.brassShadow,
                        RadioHardwarePalette.brassBright,
                        RadioHardwarePalette.brassDark
                    )
                ),
                shape = RoundedCornerShape(10.dp)
            )
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, dragAmount ->
                    change.consume()
                    if (size.width > 0) {
                        onScrubTuning(dragAmount / (size.width * 0.78f))
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Warm incandescent edge-lit amber glass backlight
            val flicker = if (isPlaying) 0.97f + 0.03f * sin(clockSec * 19f) else 0.86f
            val lampPower = (0.45f + warmthLevel * 0.55f) * flicker

            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF150E08),
                        Color(0xFF281A0D),
                        Color(0xFF1D130A)
                    )
                )
            )
            // Left and right tungsten dial edge bulbs
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        RadioHardwarePalette.dialAmberGlow.copy(alpha = 0.42f * lampPower),
                        RadioHardwarePalette.dialAmberGlow.copy(alpha = 0.14f * lampPower),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.18f, h * 0.46f),
                    radius = w * 0.48f
                ),
                radius = w * 0.48f,
                center = Offset(w * 0.18f, h * 0.46f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        RadioHardwarePalette.dialAmberGlow.copy(alpha = 0.42f * lampPower),
                        RadioHardwarePalette.dialAmberGlow.copy(alpha = 0.14f * lampPower),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.84f, h * 0.46f),
                    radius = w * 0.46f
                ),
                radius = w * 0.46f,
                center = Offset(w * 0.84f, h * 0.46f)
            )

            // Layout regions inside glass window:
            // Left 23%: Analog S-Meter arc gauge
            // Right 75%: Dual-band Frequency Scale + Vernier Tuning Rail + EM84 Magic Eye bar
            val sMeterRect = Rect(
                left = w * 0.028f,
                top = h * 0.14f,
                right = w * 0.255f,
                bottom = h * 0.86f
            )
            drawAnalogSMeter(
                rect = sMeterRect,
                level = sMeterLevel,
                lampPower = lampPower
            )

            // Vertical brass divider pillar between S-Meter and Tuning Scale
            val dividerX = w * 0.278f
            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        RadioHardwarePalette.brassShadow,
                        RadioHardwarePalette.brassBright,
                        RadioHardwarePalette.brassShadow
                    )
                ),
                start = Offset(dividerX, h * 0.08f),
                end = Offset(dividerX, h * 0.92f),
                strokeWidth = 2.5f
            )

            val scaleLeft = w * 0.305f
            val scaleRight = w * 0.962f
            val scaleWidth = scaleRight - scaleLeft

            // Top brushed chrome vernier carriage slide rail
            val railY = h * 0.15f
            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        RadioHardwarePalette.aluBright,
                        RadioHardwarePalette.aluDark
                    ),
                    startY = railY - 3f,
                    endY = railY + 3f
                ),
                start = Offset(scaleLeft - 4f, railY),
                end = Offset(scaleRight + 4f, railY),
                strokeWidth = 4f,
                cap = StrokeCap.Round
            )

            // Upper FM scale baseline (88 - 108 MHz)
            val fmLineY = h * 0.34f
            drawLine(
                color = RadioHardwarePalette.dialAmberInk.copy(alpha = 0.85f * lampPower),
                start = Offset(scaleLeft, fmLineY),
                end = Offset(scaleRight, fmLineY),
                strokeWidth = 1.6f
            )
            val fmTicks = 40
            for (i in 0..fmTicks) {
                val frac = i / fmTicks.toFloat()
                val x = scaleLeft + scaleWidth * frac
                val isMajor = i % 4 == 0
                val isMid = i % 2 == 0
                val tickH = when {
                    isMajor -> h * 0.095f
                    isMid -> h * 0.06f
                    else -> h * 0.036f
                }
                drawLine(
                    color = if (isMajor) {
                        RadioHardwarePalette.dialAmberCore.copy(alpha = 0.95f * lampPower)
                    } else {
                        RadioHardwarePalette.dialAmberInk.copy(alpha = 0.52f * lampPower)
                    },
                    start = Offset(x, fmLineY - tickH),
                    end = Offset(x, fmLineY + (if (isMajor) 2.5f else 0f)),
                    strokeWidth = if (isMajor) 2.0f else 1.1f
                )
            }

            // Lower SW / DAB+ scale baseline (6.0 - 18.0 MHz / Ch 5A-13F)
            val swLineY = h * 0.57f
            drawLine(
                color = RadioHardwarePalette.dialTealInk.copy(alpha = 0.78f * lampPower),
                start = Offset(scaleLeft, swLineY),
                end = Offset(scaleRight, swLineY),
                strokeWidth = 1.4f
            )
            val swTicks = 36
            for (i in 0..swTicks) {
                val frac = i / swTicks.toFloat()
                val x = scaleLeft + scaleWidth * frac
                val isMajor = i % 6 == 0
                val isMid = i % 3 == 0
                val tickH = when {
                    isMajor -> h * 0.082f
                    isMid -> h * 0.052f
                    else -> h * 0.03f
                }
                drawLine(
                    color = if (isMajor) {
                        RadioHardwarePalette.dialTealInk.copy(alpha = 0.92f * lampPower)
                    } else {
                        RadioHardwarePalette.dialTealInk.copy(alpha = 0.45f * lampPower)
                    },
                    start = Offset(x, swLineY),
                    end = Offset(x, swLineY + tickH),
                    strokeWidth = if (isMajor) 1.8f else 1.0f
                )
            }

            // Active band highlight indicator band behind selected scale
            val activeBandY = if (band == RadioBand.FM || band == RadioBand.HIRES) fmLineY else swLineY
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        RadioHardwarePalette.dialAmberGlow.copy(alpha = 0.28f * lampPower),
                        Color.Transparent
                    )
                ),
                start = Offset(scaleLeft, activeBandY),
                end = Offset(scaleRight, activeBandY),
                strokeWidth = 10f
            )

            // Bottom EM84 "MAGIC EYE" Vacuum Tuning Indicator Tube Bar
            val eyeRect = Rect(
                left = scaleLeft + scaleWidth * 0.10f,
                top = h * 0.74f,
                right = scaleRight - scaleWidth * 0.06f,
                bottom = h * 0.89f
            )
            drawMagicEyeEm84Tube(
                rect = eyeRect,
                aperture = magicEyeLevel,
                isPlaying = isPlaying
            )

            // Glowing Red Mechanical Vernier Tuning Needle + Carriage
            val needleX = scaleLeft + scaleWidth * needlePos
            // Soft cast shadow onto glass scale
            drawLine(
                color = Color.Black.copy(alpha = 0.55f),
                start = Offset(needleX + 3.5f, railY),
                end = Offset(needleX + 3.5f, h * 0.69f),
                strokeWidth = 4.2f,
                cap = StrokeCap.Round
            )
            // Outer red edge-lit halo
            drawLine(
                color = RadioHardwarePalette.dialCrimsonGlow.copy(alpha = 0.42f),
                start = Offset(needleX, railY + 2f),
                end = Offset(needleX, h * 0.69f),
                strokeWidth = 9.5f,
                cap = StrokeCap.Round
            )
            // Core mechanical lacquered red pointer needle
            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFFF8870),
                        RadioHardwarePalette.dialCrimson,
                        Color(0xFFFF5A3C)
                    ),
                    startY = railY,
                    endY = h * 0.69f
                ),
                start = Offset(needleX, railY),
                end = Offset(needleX, h * 0.69f),
                strokeWidth = 3.2f,
                cap = StrokeCap.Round
            )
            // Weighted brass/red slider carriage riding the top rail
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        RadioHardwarePalette.brassBright,
                        RadioHardwarePalette.dialCrimson,
                        Color(0xFF7A150E)
                    )
                ),
                topLeft = Offset(needleX - 6.5f, railY - 6f),
                size = Size(13f, 12f),
                cornerRadius = CornerRadius(3f, 3f)
            )
            // Glowing pointer diamond tip
            val tipY = h * 0.69f
            val tipPath = Path().apply {
                moveTo(needleX, tipY + 5f)
                lineTo(needleX - 4f, tipY - 2f)
                lineTo(needleX + 4f, tipY - 2f)
                close()
            }
            drawPath(tipPath, color = Color(0xFFFFC2A8))

            // Recessed inner shadow vignette around the dial glass
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to Color.Black.copy(alpha = 0.56f),
                    0.12f to Color.Transparent,
                    0.88f to Color.Transparent,
                    1.0f to Color.Black.copy(alpha = 0.52f)
                )
            )

            // Diagonal Multi-Band Glass Reflection Streak
            val glare1 = Path().apply {
                moveTo(w * 0.14f, 0f)
                lineTo(w * 0.29f, 0f)
                lineTo(w * 0.12f, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = glare1,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.13f),
                        Color.White.copy(alpha = 0.03f),
                        Color.Transparent
                    ),
                    start = Offset(w * 0.2f, 0f),
                    end = Offset(w * 0.05f, h)
                )
            )
            val glare2 = Path().apply {
                moveTo(w * 0.68f, 0f)
                lineTo(w * 0.74f, 0f)
                lineTo(w * 0.57f, h)
                lineTo(w * 0.52f, h)
                close()
            }
            drawPath(
                path = glare2,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    start = Offset(w * 0.70f, 0f),
                    end = Offset(w * 0.54f, h)
                )
            )
            // Crisp top beveled glass specular edge
            drawLine(
                color = Color.White.copy(alpha = 0.22f),
                start = Offset(8f, 2f),
                end = Offset(w - 8f, 2f),
                strokeWidth = 1.2f
            )
        }

        // Crisp frequency numeral legends overlaid cleanly over the glass graduations
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 4.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top FM scale numerals (aligned over right 70% dial region)
            Row(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .weight(0.29f)
                        .padding(start = 4.dp, top = 1.dp)
                ) {
                    Text(
                        text = "SIGNAL",
                        color = RadioHardwarePalette.dialAmberInk.copy(alpha = 0.85f),
                        fontFamily = tokens.monoFont,
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }
                Row(
                    modifier = Modifier
                        .weight(0.71f)
                        .padding(top = 15.dp, start = 4.dp, end = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf("88", "92", "96", "100", "104", "108").forEach { freq ->
                        Text(
                            text = freq,
                            color = RadioHardwarePalette.dialAmberCore.copy(alpha = 0.92f),
                            fontFamily = tokens.monoFont,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Middle SW / DAB+ legend numerals
            Row(modifier = Modifier.fillMaxWidth()) {
                Spacer(modifier = Modifier.weight(0.29f))
                Row(
                    modifier = Modifier
                        .weight(0.71f)
                        .padding(start = 4.dp, end = 2.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val swLabels = if (band == RadioBand.DAB) {
                        listOf("5A", "7D", "9B", "11B", "12D", "13F")
                    } else {
                        listOf("6.0", "8.4", "10.8", "13.2", "15.6", "18.0")
                    }
                    swLabels.forEach { freq ->
                        Text(
                            text = freq,
                            color = RadioHardwarePalette.dialTealInk.copy(alpha = 0.88f),
                            fontFamily = tokens.monoFont,
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Bottom EM84 + S-Meter captions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 1.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.weight(0.29f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "S-METER",
                        color = RadioHardwarePalette.brassBright.copy(alpha = 0.82f),
                        fontFamily = tokens.monoFont,
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                }
                Row(
                    modifier = Modifier
                        .weight(0.71f)
                        .padding(start = 6.dp, end = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "EM84",
                        color = RadioHardwarePalette.magicEyeBright.copy(alpha = 0.88f),
                        fontFamily = tokens.monoFont,
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "MAGIC EYE TUNING",
                        color = RadioHardwarePalette.dialAmberInk.copy(alpha = 0.62f),
                        fontFamily = tokens.monoFont,
                        fontSize = 6.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawAnalogSMeter(
    rect: Rect,
    level: Float,
    lampPower: Float
) {
    // Warm recessed amber meter card
    drawRoundRect(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF422C14).copy(alpha = 0.95f),
                Color(0xFF21150B),
                Color(0xFF120C07)
            ),
            center = Offset(rect.center.x, rect.top + rect.height * 0.35f),
            radius = rect.width * 0.9f
        ),
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawRoundRect(
        color = RadioHardwarePalette.brassDark.copy(alpha = 0.85f),
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = CornerRadius(6f, 6f),
        style = Stroke(width = 1.5f)
    )

    val pivot = Offset(rect.center.x, rect.bottom - rect.height * 0.14f)
    val arcRadius = rect.height * 0.66f
    val startDeg = -132f
    val sweepDeg = 84f

    // Base signal scale arc (0..9 amber, +20dB red overload zone)
    val arcTopLeft = Offset(pivot.x - arcRadius, pivot.y - arcRadius)
    val arcSize = Size(arcRadius * 2f, arcRadius * 2f)

    drawArc(
        color = RadioHardwarePalette.dialAmberInk.copy(alpha = 0.82f * lampPower),
        startAngle = startDeg,
        sweepAngle = sweepDeg * 0.72f,
        useCenter = false,
        topLeft = arcTopLeft,
        size = arcSize,
        style = Stroke(width = 1.8f, cap = StrokeCap.Round)
    )
    drawArc(
        color = RadioHardwarePalette.dialCrimson.copy(alpha = 0.92f),
        startAngle = startDeg + sweepDeg * 0.72f,
        sweepAngle = sweepDeg * 0.28f,
        useCenter = false,
        topLeft = arcTopLeft,
        size = arcSize,
        style = Stroke(width = 2.6f, cap = StrokeCap.Round)
    )

    // Graduated S-unit ticks
    val tickCount = 10
    for (i in 0..tickCount) {
        val frac = i / tickCount.toFloat()
        val angleRad = Math.toRadians((startDeg + sweepDeg * frac).toDouble())
        val isRed = frac >= 0.72f
        val isMajor = i % 2 == 0
        val innerR = arcRadius - (if (isMajor) 7f else 4f)
        val outerR = arcRadius + 1.5f
        drawLine(
            color = if (isRed) RadioHardwarePalette.dialCrimson else RadioHardwarePalette.dialAmberCore.copy(alpha = 0.9f),
            start = Offset(pivot.x + cos(angleRad).toFloat() * innerR, pivot.y + sin(angleRad).toFloat() * innerR),
            end = Offset(pivot.x + cos(angleRad).toFloat() * outerR, pivot.y + sin(angleRad).toFloat() * outerR),
            strokeWidth = if (isMajor) 1.6f else 1.0f
        )
    }

    // Damped live S-Meter needle
    val clamped = level.coerceIn(0f, 1f)
    val needleRad = Math.toRadians((startDeg + sweepDeg * clamped).toDouble())
    val tipLen = arcRadius + 2f
    val tip = Offset(
        pivot.x + cos(needleRad).toFloat() * tipLen,
        pivot.y + sin(needleRad).toFloat() * tipLen
    )
    // Needle shadow
    drawLine(
        color = Color.Black.copy(alpha = 0.55f),
        start = Offset(pivot.x + 2f, pivot.y + 1f),
        end = Offset(tip.x + 2f, tip.y + 1.5f),
        strokeWidth = 2.2f,
        cap = StrokeCap.Round
    )
    // Needle body
    drawLine(
        color = Color(0xFFFF6E4E),
        start = pivot,
        end = tip,
        strokeWidth = 1.9f,
        cap = StrokeCap.Round
    )
    // Brass jewel pivot dome
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(RadioHardwarePalette.brassBright, RadioHardwarePalette.brassShadow),
            center = Offset(pivot.x - 1.5f, pivot.y - 1.5f),
            radius = 7f
        ),
        radius = 5.5f,
        center = pivot
    )
}

private fun DrawScope.drawMagicEyeEm84Tube(
    rect: Rect,
    aperture: Float,
    isPlaying: Boolean
) {
    // Dark recessed glass slot
    drawRoundRect(
        color = RadioHardwarePalette.magicEyeBack,
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = CornerRadius(rect.height / 2f, rect.height / 2f)
    )
    drawRoundRect(
        color = Color(0xFF3E4B43),
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = CornerRadius(rect.height / 2f, rect.height / 2f),
        style = Stroke(width = 1.2f)
    )

    val padX = 4f
    val padY = 2.5f
    val innerW = (rect.width - padX * 2f).coerceAtLeast(10f)
    val innerH = (rect.height - padY * 2f).coerceAtLeast(4f)
    val innerLeft = rect.left + padX
    val innerTop = rect.top + padY
    val halfW = innerW / 2f

    // Phosphor ribbons grow symmetrically inward from left & right edges, narrowing the center dark gap
    val ribbonReach = (0.14f + aperture.coerceIn(0f, 1f) * 0.35f) * innerW
    val glowAlpha = if (isPlaying) 0.92f else 0.52f

    // Subtle full-tube dim green cathode glow
    drawRoundRect(
        color = RadioHardwarePalette.magicEyeDim.copy(alpha = 0.55f),
        topLeft = Offset(innerLeft, innerTop),
        size = Size(innerW, innerH),
        cornerRadius = CornerRadius(innerH / 2f, innerH / 2f)
    )

    // Left emerald phosphor bar
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                RadioHardwarePalette.magicEyeBright.copy(alpha = 0.72f * glowAlpha),
                RadioHardwarePalette.magicEyeCore.copy(alpha = glowAlpha)
            ),
            startX = innerLeft,
            endX = innerLeft + ribbonReach
        ),
        topLeft = Offset(innerLeft, innerTop),
        size = Size(ribbonReach, innerH),
        cornerRadius = CornerRadius(innerH / 2f, innerH / 2f)
    )
    // Right emerald phosphor bar
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                RadioHardwarePalette.magicEyeCore.copy(alpha = glowAlpha),
                RadioHardwarePalette.magicEyeBright.copy(alpha = 0.72f * glowAlpha)
            ),
            startX = innerLeft + innerW - ribbonReach,
            endX = innerLeft + innerW
        ),
        topLeft = Offset(innerLeft + innerW - ribbonReach, innerTop),
        size = Size(ribbonReach, innerH),
        cornerRadius = CornerRadius(innerH / 2f, innerH / 2f)
    )

    // Volumetric green bloom when strong signal closes the eye
    if (aperture > 0.35f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    RadioHardwarePalette.magicEyeBright.copy(alpha = 0.28f * aperture),
                    Color.Transparent
                ),
                center = Offset(innerLeft + halfW, rect.center.y),
                radius = innerW * 0.42f
            ),
            radius = innerW * 0.42f,
            center = Offset(innerLeft + halfW, rect.center.y)
        )
    }

    // Specular glass highlight line along upper tube curvature
    drawLine(
        color = Color.White.copy(alpha = 0.32f),
        start = Offset(rect.left + 8f, rect.top + 2.5f),
        end = Offset(rect.right - 8f, rect.top + 2.5f),
        strokeWidth = 1.2f,
        cap = StrokeCap.Round
    )
}

@Composable
private fun VacuumTubeBayWindow(
    tube1Glow: Float,
    tube2Glow: Float,
    tube3Glow: Float,
    warmthLevel: Float,
    triodeClassABoost: Boolean,
    clockSec: Float,
    onToggleBiasMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(RadioHardwarePalette.tubeChamberBg)
            .border(
                width = 1.6.dp,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        RadioHardwarePalette.brassDark,
                        RadioHardwarePalette.brassBright,
                        RadioHardwarePalette.brassMid,
                        RadioHardwarePalette.brassDark
                    )
                ),
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onToggleBiasMode)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Dark recessed interior chamber with brushed copper-mesh ventilation backdrop
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A0706),
                        Color(0xFF17100B),
                        Color(0xFF100B08)
                    )
                )
            )

            // Back ventilation louver slots & copper heat shield mesh
            val slotCount = 11
            for (i in 0 until slotCount) {
                val y = h * (0.14f + i * 0.068f)
                drawLine(
                    color = Color(0xFF281B12).copy(alpha = 0.65f),
                    start = Offset(w * 0.04f, y),
                    end = Offset(w * 0.96f, y),
                    strokeWidth = 1.4f
                )
            }

            // Brushed aluminum/copper chassis deck floor inside tube bay
            val deckY = h * 0.80f
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF3A2D21),
                        Color(0xFF1C140E)
                    ),
                    startY = deckY,
                    endY = h
                ),
                topLeft = Offset(0f, deckY),
                size = Size(w, h - deckY)
            )
            drawLine(
                color = RadioHardwarePalette.brassMid.copy(alpha = 0.55f),
                start = Offset(0f, deckY),
                end = Offset(w, deckY),
                strokeWidth = 1.5f
            )

            // Subtle ambient thermal flicker
            val shimmer1 = 0.96f + 0.04f * sin(clockSec * 11f)
            val shimmer2 = 0.96f + 0.04f * sin(clockSec * 13.7f + 1.1f)
            val shimmer3 = 0.96f + 0.04f * sin(clockSec * 9.8f + 2.3f)

            // Draw 3 detailed glowing Vacuum Tubes (12AX7 Bass, EL34 Power Mid, 12AX7 Vocal)
            drawDetailedVacuumTube(
                centerX = w * 0.20f,
                baseY = deckY,
                tubeWidth = w * 0.135f,
                tubeHeight = h * 0.66f,
                glow = (tube1Glow * shimmer1).coerceIn(0.15f, 1f),
                warmth = warmthLevel,
                isPowerEl34 = false
            )
            drawDetailedVacuumTube(
                centerX = w * 0.50f,
                baseY = deckY,
                tubeWidth = w * 0.165f,
                tubeHeight = h * 0.72f,
                glow = (tube2Glow * shimmer2).coerceIn(0.15f, 1f),
                warmth = warmthLevel,
                isPowerEl34 = true
            )
            drawDetailedVacuumTube(
                centerX = w * 0.80f,
                baseY = deckY,
                tubeWidth = w * 0.135f,
                tubeHeight = h * 0.66f,
                glow = (tube3Glow * shimmer3).coerceIn(0.15f, 1f),
                warmth = warmthLevel,
                isPowerEl34 = false
            )

            // Smoked protective glass front reflection
            val streak = Path().apply {
                moveTo(w * 0.08f, 0f)
                lineTo(w * 0.18f, 0f)
                lineTo(w * 0.05f, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = streak,
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.09f), Color.Transparent),
                    start = Offset(w * 0.12f, 0f),
                    end = Offset(w * 0.02f, h)
                )
            )
        }

        // Top-right interactive bias mode badge (CLASS-A TRIODE / ULTRALINEAR)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Color(0xCC18100A))
                .border(
                    0.75.dp,
                    if (triodeClassABoost) RadioHardwarePalette.dialAmberGlow else RadioHardwarePalette.brassDark,
                    RoundedCornerShape(5.dp)
                )
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(
                text = if (triodeClassABoost) "CLASS-A TRIODE" else "ULTRALINEAR",
                color = if (triodeClassABoost) RadioHardwarePalette.dialAmberCore else RadioHardwarePalette.brassBright,
                fontFamily = tokens.monoFont,
                fontSize = 7.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp
            )
        }

        // Bottom tube legends aligned under each socket
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            Text(
                text = "V1 12AX7 • BASS",
                color = RadioHardwarePalette.dialAmberInk.copy(alpha = 0.85f),
                fontFamily = tokens.monoFont,
                fontSize = 7.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "V2 EL34 • MID",
                color = RadioHardwarePalette.dialAmberCore.copy(alpha = 0.92f),
                fontFamily = tokens.monoFont,
                fontSize = 7.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "V3 12AX7 • VOCAL",
                color = RadioHardwarePalette.dialAmberInk.copy(alpha = 0.85f),
                fontFamily = tokens.monoFont,
                fontSize = 7.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun DrawScope.drawDetailedVacuumTube(
    centerX: Float,
    baseY: Float,
    tubeWidth: Float,
    tubeHeight: Float,
    glow: Float,
    warmth: Float,
    isPowerEl34: Boolean
) {
    val left = centerX - tubeWidth / 2f
    val top = baseY - tubeHeight
    val coreY = top + tubeHeight * 0.50f
    val haloIntensity = (glow * (0.65f + warmth * 0.55f)).coerceIn(0.15f, 1.15f)

    // 1. Volumetric warm orange-amber halo cast onto the chamber back wall
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                RadioHardwarePalette.tubeFilamentOrange.copy(alpha = (0.58f * haloIntensity).coerceAtMost(0.85f)),
                RadioHardwarePalette.tubeHaloAmber.copy(alpha = (0.26f * haloIntensity).coerceAtMost(0.45f)),
                Color.Transparent
            ),
            center = Offset(centerX, coreY),
            radius = tubeHeight * 0.88f
        ),
        radius = tubeHeight * 0.88f,
        center = Offset(centerX, coreY)
    )

    // 2. Ceramic socket collar & brass pin base
    val socketH = tubeHeight * 0.14f
    val socketW = tubeWidth * 1.14f
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color(0xFF2B2219),
                RadioHardwarePalette.brassMid,
                RadioHardwarePalette.brassBright,
                RadioHardwarePalette.brassDark,
                Color(0xFF1E1710)
            ),
            startX = centerX - socketW / 2f,
            endX = centerX + socketW / 2f
        ),
        topLeft = Offset(centerX - socketW / 2f, baseY - socketH),
        size = Size(socketW, socketH + 3f),
        cornerRadius = CornerRadius(4f, 4f)
    )

    // 3. Glass envelope body silhouette
    val bulbTop = top + tubeHeight * 0.08f
    val bulbBottom = baseY - socketH + 2f
    val bulbH = bulbBottom - bulbTop
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                RadioHardwarePalette.tubeGlassTint.copy(alpha = 0.24f),
                Color(0xFF1D1815).copy(alpha = 0.58f),
                Color(0xFF161210).copy(alpha = 0.48f),
                RadioHardwarePalette.tubeGlassTint.copy(alpha = 0.28f)
            ),
            startX = left,
            endX = left + tubeWidth
        ),
        topLeft = Offset(left, bulbTop),
        size = Size(tubeWidth, bulbH),
        cornerRadius = CornerRadius(tubeWidth * 0.46f, tubeWidth * 0.42f)
    )

    // Evacuated glass tip ("nipple") on top of 12AX7 preamp tubes
    if (!isPowerEl34) {
        val tipPath = Path().apply {
            moveTo(centerX - tubeWidth * 0.12f, bulbTop + 3f)
            lineTo(centerX, top)
            lineTo(centerX + tubeWidth * 0.12f, bulbTop + 3f)
            close()
        }
        drawPath(tipPath, color = RadioHardwarePalette.tubeGetterSilver.copy(alpha = 0.72f))
    }

    // Metallic silver barium getter flash coating inside top dome
    drawArc(
        brush = Brush.verticalGradient(
            colors = listOf(
                RadioHardwarePalette.tubeGetterSilver.copy(alpha = 0.82f),
                Color(0xFF3E444A).copy(alpha = 0.35f),
                Color.Transparent
            ),
            startY = bulbTop,
            endY = bulbTop + bulbH * 0.34f
        ),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(left + 1.5f, bulbTop + 1f),
        size = Size(tubeWidth - 3f, bulbH * 0.46f)
    )

    // 4. Internal stamped dark anode plate structure + mica spacers
    val plateW = tubeWidth * (if (isPowerEl34) 0.56f else 0.48f)
    val plateTop = bulbTop + bulbH * 0.24f
    val plateH = bulbH * 0.56f
    // Upper & lower mica spacer discs
    drawLine(
        color = Color(0xFFB5A999).copy(alpha = 0.55f),
        start = Offset(centerX - tubeWidth * 0.38f, plateTop),
        end = Offset(centerX + tubeWidth * 0.38f, plateTop),
        strokeWidth = 2.2f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color(0xFFB5A999).copy(alpha = 0.55f),
        start = Offset(centerX - tubeWidth * 0.38f, plateTop + plateH),
        end = Offset(centerX + tubeWidth * 0.38f, plateTop + plateH),
        strokeWidth = 2.2f,
        cap = StrokeCap.Round
    )
    // Vertical grid support rods
    drawLine(
        color = Color(0xFF8C8E94).copy(alpha = 0.6f),
        start = Offset(centerX - plateW * 0.62f, plateTop - 4f),
        end = Offset(centerX - plateW * 0.62f, bulbBottom - 2f),
        strokeWidth = 1.1f
    )
    drawLine(
        color = Color(0xFF8C8E94).copy(alpha = 0.6f),
        start = Offset(centerX + plateW * 0.62f, plateTop - 4f),
        end = Offset(centerX + plateW * 0.62f, bulbBottom - 2f),
        strokeWidth = 1.1f
    )

    // Stamped charcoal anode plate with inspection window slot
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                RadioHardwarePalette.tubePlateEdge,
                RadioHardwarePalette.tubePlateDark,
                RadioHardwarePalette.tubePlateEdge
            ),
            startX = centerX - plateW / 2f,
            endX = centerX + plateW / 2f
        ),
        topLeft = Offset(centerX - plateW / 2f, plateTop + 2f),
        size = Size(plateW, plateH - 4f),
        cornerRadius = CornerRadius(2.5f, 2.5f)
    )

    // 5. Glowing Tungsten Heater Filaments (Top cathode tip, center inspection slot, bottom cathode)
    val hotColor = lerp(
        RadioHardwarePalette.tubeFilamentOrange,
        RadioHardwarePalette.tubeFilamentHot,
        (glow * 0.85f).coerceIn(0f, 1f)
    )
    // Top glowing heater tip above upper mica spacer
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                hotColor.copy(alpha = 0.98f),
                RadioHardwarePalette.tubeFilamentOrange.copy(alpha = 0.72f * glow),
                Color.Transparent
            ),
            center = Offset(centerX, plateTop - 2f),
            radius = tubeWidth * 0.34f
        ),
        radius = tubeWidth * 0.34f,
        center = Offset(centerX, plateTop - 2f)
    )
    drawLine(
        color = hotColor,
        start = Offset(centerX - plateW * 0.18f, plateTop - 3f),
        end = Offset(centerX + plateW * 0.18f, plateTop - 3f),
        strokeWidth = 2.6f,
        cap = StrokeCap.Round
    )

    // Central cathode slot glow through anode plate window
    val slotH = plateH * 0.52f
    val slotTop = plateTop + (plateH - slotH) * 0.5f
    drawLine(
        color = RadioHardwarePalette.tubeFilamentOrange.copy(alpha = 0.65f * glow),
        start = Offset(centerX, slotTop),
        end = Offset(centerX, slotTop + slotH),
        strokeWidth = plateW * 0.42f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = hotColor.copy(alpha = (0.72f + glow * 0.28f).coerceAtMost(1f)),
        start = Offset(centerX, slotTop + 2f),
        end = Offset(centerX, slotTop + slotH - 2f),
        strokeWidth = 2.6f,
        cap = StrokeCap.Round
    )

    // Bottom heater filament glow below lower mica spacer
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                hotColor.copy(alpha = 0.92f * glow),
                RadioHardwarePalette.tubeHaloAmber.copy(alpha = 0.55f * glow),
                Color.Transparent
            ),
            center = Offset(centerX, plateTop + plateH + 4f),
            radius = tubeWidth * 0.32f
        ),
        radius = tubeWidth * 0.32f,
        center = Offset(centerX, plateTop + plateH + 4f)
    )

    // 6. Crisp vertical specular glass reflection streaks on left & right tube walls
    drawLine(
        color = Color.White.copy(alpha = 0.38f),
        start = Offset(left + tubeWidth * 0.18f, bulbTop + bulbH * 0.16f),
        end = Offset(left + tubeWidth * 0.18f, bulbBottom - bulbH * 0.12f),
        strokeWidth = 2.0f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color.White.copy(alpha = 0.16f),
        start = Offset(left + tubeWidth * 0.84f, bulbTop + bulbH * 0.22f),
        end = Offset(left + tubeWidth * 0.84f, bulbBottom - bulbH * 0.18f),
        strokeWidth = 1.2f,
        cap = StrokeCap.Round
    )
    // Glass outer contour highlight
    drawRoundRect(
        color = RadioHardwarePalette.tubeGlassTint.copy(alpha = 0.36f),
        topLeft = Offset(left, bulbTop),
        size = Size(tubeWidth, bulbH),
        cornerRadius = CornerRadius(tubeWidth * 0.46f, tubeWidth * 0.42f),
        style = Stroke(width = 1.2f)
    )
}

@Composable
private fun AcousticTweedGrilleAndSleeveBay(
    track: TrackEntity,
    bpm: Int,
    seedColor: Color,
    accentColor: Color,
    bassPulse: Float,
    rmsLevel: Float,
    toneLevel: Float,
    selectedBand: RadioBand,
    onSelectBand: (RadioBand) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        RadioHardwarePalette.brassBright,
                        RadioHardwarePalette.brassDark,
                        RadioHardwarePalette.brassMid
                    )
                ),
                shape = RoundedCornerShape(10.dp)
            )
            .drawBehind {
                drawAcousticTweedGrille(
                    bassPulse = bassPulse,
                    toneLevel = toneLevel
                )
            }
            .padding(9.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Embedded Brass-Framed Album Artwork Sleeve Bay
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF150E09))
                    .border(
                        width = 2.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                RadioHardwarePalette.brassBright,
                                RadioHardwarePalette.brassDark,
                                RadioHardwarePalette.brassBright
                            )
                        ),
                        shape = RoundedCornerShape(8.dp)
                    )
                    .padding(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    seedColor.copy(alpha = 0.85f),
                                    accentColor.copy(alpha = 0.85f)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (!track.artUri.isNullOrBlank()) {
                        AsyncImage(
                            model = track.artUri,
                            contentDescription = track.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Album,
                            contentDescription = null,
                            tint = Color(0xFFFFF4DC),
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    // Warm vintage protective glass corner sheen
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.16f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.25f)
                                ),
                                start = Offset.Zero,
                                end = Offset(size.width, size.height)
                            )
                        )
                    }
                }
            }

            // Right side: Engraved Brass Track Escutcheon + Interactive Band Selector Pills
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                // Dark walnut & brass track metadata plaque with high-contrast cream/amber ink
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0xE8160F0A))
                        .border(
                            0.9.dp,
                            RadioHardwarePalette.brassMid.copy(alpha = 0.72f),
                            RoundedCornerShape(7.dp)
                        )
                        .padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = track.title.ifBlank { "Untitled Broadcast" },
                            color = Color(0xFFFFF1D6),
                            fontFamily = tokens.displayFont,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                            softWrap = false,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = RadioHardwarePalette.dialAmberGlow.copy(
                                alpha = (0.55f + rmsLevel * 0.45f).coerceIn(0.45f, 1f)
                            ),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        text = buildString {
                            append(track.artist.ifBlank { "Studio Signal" })
                            if (track.album.isNotBlank()) {
                                append(" — ")
                                append(track.album)
                            }
                        },
                        color = RadioHardwarePalette.brassBright.copy(alpha = 0.90f),
                        fontFamily = tokens.bodyFont,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }

                // Interactive Band Selector Pills (FM, SW, DAB+, HI-RES)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    RadioBand.entries.forEach { band ->
                        val active = band == selectedBand
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (active) {
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                RadioHardwarePalette.brassBright,
                                                RadioHardwarePalette.brassMid
                                            )
                                        )
                                    } else {
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color(0xFF281D14),
                                                Color(0xFF17100A)
                                            )
                                        )
                                    }
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (active) {
                                        RadioHardwarePalette.dialAmberCore
                                    } else {
                                        RadioHardwarePalette.brassDark.copy(alpha = 0.78f)
                                    },
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .clickable { onSelectBand(band) }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(4.5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (active) Color(0xFF2A1405)
                                            else RadioHardwarePalette.brassDark.copy(alpha = 0.5f)
                                        )
                                )
                                Text(
                                    text = band.shortLabel,
                                    color = if (active) Color(0xFF1A0E04) else Color(0xFFEAD7B7),
                                    fontFamily = tokens.monoFont,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.3.sp,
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
    }
}

private fun DrawScope.drawAcousticTweedGrille(
    bassPulse: Float,
    toneLevel: Float
) {
    val w = size.width
    val h = size.height

    // Deep acoustic cloth base
    drawRect(color = RadioHardwarePalette.tweedDeep)

    // Subtle hidden circular speaker woofer cone behind the acoustic tweed cloth (right side)
    val coneCenter = Offset(w * 0.72f, h * 0.52f)
    val coneRadius = h * (0.46f + bassPulse * 0.035f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF0A0705).copy(alpha = 0.82f),
                Color(0xFF18110B).copy(alpha = 0.55f),
                Color.Transparent
            ),
            center = coneCenter,
            radius = coneRadius * 1.15f
        ),
        radius = coneRadius * 1.15f,
        center = coneCenter
    )
    drawCircle(
        color = RadioHardwarePalette.brassDark.copy(alpha = 0.16f + toneLevel * 0.12f),
        radius = coneRadius * 0.88f,
        center = coneCenter,
        style = Stroke(width = 3.5f)
    )

    // Procedural woven tweed / brass basketweave threads
    val step = 7.5f
    var y = 0f
    var rowIdx = 0
    while (y < h) {
        val threadColor = if (rowIdx % 3 == 0) {
            RadioHardwarePalette.tweedGold.copy(alpha = 0.30f)
        } else {
            RadioHardwarePalette.tweedBase.copy(alpha = 0.58f)
        }
        drawLine(
            color = threadColor,
            start = Offset(0f, y),
            end = Offset(w, y),
            strokeWidth = 2.0f
        )
        y += step
        rowIdx++
    }
    var x = 0f
    var colIdx = 0
    while (x < w) {
        val threadColor = if (colIdx % 4 == 0) {
            RadioHardwarePalette.tweedLight.copy(alpha = 0.24f)
        } else {
            RadioHardwarePalette.tweedGold.copy(alpha = 0.18f)
        }
        drawLine(
            color = threadColor,
            start = Offset(x, 0f),
            end = Offset(x, h),
            strokeWidth = 1.6f
        )
        x += step
        colIdx++
    }

    // Inner recessed bezel shadow around the speaker cloth
    drawRect(
        brush = Brush.verticalGradient(
            0.0f to Color.Black.copy(alpha = 0.48f),
            0.14f to Color.Transparent,
            0.86f to Color.Transparent,
            1.0f to Color.Black.copy(alpha = 0.44f)
        )
    )
}

@Composable
private fun RotaryControlDeckStrip(
    tuningPosition: Float,
    toneBassLevel: Float,
    warmthLevel: Float,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    onTuningChange: (Float) -> Unit,
    onToneChange: (Float) -> Unit,
    onWarmthChange: (Float) -> Unit
) {
    val tokens = LocalOrngTokens.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF281F17),
                        Color(0xFF1A130D),
                        Color(0xFF140F0A)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        RadioHardwarePalette.brassDark,
                        RadioHardwarePalette.brassBright,
                        RadioHardwarePalette.brassDark
                    )
                ),
                shape = RoundedCornerShape(10.dp)
            )
            .padding(horizontal = 8.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        MachinedKnurledKnob(
            label = "TUNING",
            valueCaption = "${(88.0f + tuningPosition * 20.0f).let { String.format(Locale.ROOT, "%.1f", it) }}",
            value = tuningPosition,
            ringGlowColor = RadioHardwarePalette.dialCrimsonGlow,
            reactivePulse = if (isPlaying) telemetry.overallEnergy else 0f,
            onValueChange = onTuningChange
        )
        MachinedKnurledKnob(
            label = "TONE / BASS",
            valueCaption = "${((toneBassLevel - 0.5f) * 12f).roundToInt().let { if (it >= 0) "+${it}dB" else "${it}dB" }}",
            value = toneBassLevel,
            ringGlowColor = RadioHardwarePalette.dialTealInk,
            reactivePulse = if (isPlaying) telemetry.bassEnergy else 0f,
            onValueChange = onToneChange
        )
        MachinedKnurledKnob(
            label = "WARMTH",
            valueCaption = "${(warmthLevel * 100f).roundToInt()}%",
            value = warmthLevel,
            ringGlowColor = RadioHardwarePalette.dialAmberGlow,
            reactivePulse = if (isPlaying) telemetry.midEnergy else 0f,
            onValueChange = onWarmthChange
        )
    }
}

@Composable
private fun MachinedKnurledKnob(
    label: String,
    valueCaption: String,
    value: Float,
    ringGlowColor: Color,
    reactivePulse: Float,
    onValueChange: (Float) -> Unit,
    knobSize: Dp = 66.dp
) {
    val tokens = LocalOrngTokens.current
    val haptics = LocalHapticFeedback.current
    val latestValue by rememberUpdatedState(value)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(knobSize)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {
                            val next = when {
                                latestValue < 0.25f -> 0.45f
                                latestValue < 0.55f -> 0.72f
                                latestValue < 0.85f -> 0.94f
                                else -> 0.18f
                            }
                            onValueChange(next)
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val delta = (dragAmount.x - dragAmount.y) / 170f
                        val prevDetent = (latestValue * 24f).roundToInt()
                        val updated = (latestValue + delta).coerceIn(0.02f, 0.98f)
                        val newDetent = (updated * 24f).roundToInt()
                        if (newDetent != prevDetent) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onValueChange(updated)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val outerR = size.minDimension * 0.47f
                val startDeg = 135f
                val totalSweep = 270f
                val activeSweep = totalSweep * value.coerceIn(0f, 1f)

                // Outer calibrated acoustic EQ tone ring track
                drawArc(
                    color = Color(0xFF3A2D21),
                    startAngle = startDeg,
                    sweepAngle = totalSweep,
                    useCenter = false,
                    topLeft = Offset(c.x - outerR, c.y - outerR),
                    size = Size(outerR * 2f, outerR * 2f),
                    style = Stroke(width = 3.2f, cap = StrokeCap.Round)
                )
                // Active glowing acoustic EQ tone ring reacting to knob value & telemetry
                val glowBoost = (0.68f + reactivePulse.coerceIn(0f, 1f) * 0.32f)
                drawArc(
                    color = ringGlowColor.copy(alpha = 0.34f * glowBoost),
                    startAngle = startDeg,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = Offset(c.x - outerR, c.y - outerR),
                    size = Size(outerR * 2f, outerR * 2f),
                    style = Stroke(width = 7.5f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = ringGlowColor.copy(alpha = 0.95f),
                    startAngle = startDeg,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = Offset(c.x - outerR, c.y - outerR),
                    size = Size(outerR * 2f, outerR * 2f),
                    style = Stroke(width = 3.0f, cap = StrokeCap.Round)
                )

                // Drop shadow cast by machined aluminum knob skirt
                val knobR = size.minDimension * 0.36f
                drawCircle(
                    color = Color.Black.copy(alpha = 0.62f),
                    radius = knobR * 1.08f,
                    center = Offset(c.x + 2.5f, c.y + 3.5f)
                )

                // 36 radial machined knurling teeth around knob circumference
                val rotDeg = startDeg + activeSweep
                val toothCount = 36
                for (i in 0 until toothCount) {
                    val deg = rotDeg + (i * (360f / toothCount))
                    val rad = Math.toRadians(deg.toDouble())
                    val toothColor = if (i % 2 == 0) {
                        RadioHardwarePalette.aluBright.copy(alpha = 0.85f)
                    } else {
                        RadioHardwarePalette.aluDark
                    }
                    drawLine(
                        color = toothColor,
                        start = Offset(
                            c.x + cos(rad).toFloat() * (knobR * 0.86f),
                            c.y + sin(rad).toFloat() * (knobR * 0.86f)
                        ),
                        end = Offset(
                            c.x + cos(rad).toFloat() * (knobR * 1.03f),
                            c.y + sin(rad).toFloat() * (knobR * 1.03f)
                        ),
                        strokeWidth = 2.0f,
                        cap = StrokeCap.Round
                    )
                }

                // Brushed brass chamfer ring between skirt and brushed aluminum cap
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            RadioHardwarePalette.brassBright,
                            RadioHardwarePalette.brassDark,
                            RadioHardwarePalette.brassMid,
                            RadioHardwarePalette.brassShadow,
                            RadioHardwarePalette.brassBright
                        ),
                        center = c
                    ),
                    radius = knobR * 0.90f,
                    center = c
                )

                // Concentric lathe-turned aluminum front cap
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            RadioHardwarePalette.aluBright,
                            RadioHardwarePalette.aluMid,
                            RadioHardwarePalette.aluDark,
                            RadioHardwarePalette.aluBright,
                            RadioHardwarePalette.aluMid,
                            RadioHardwarePalette.aluDark,
                            RadioHardwarePalette.aluBright
                        ),
                        center = c
                    ),
                    radius = knobR * 0.80f,
                    center = c
                )
                // Inner dark anodized machined cap inset
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF424750),
                            RadioHardwarePalette.aluFace
                        ),
                        center = Offset(c.x - knobR * 0.18f, c.y - knobR * 0.18f),
                        radius = knobR * 0.72f
                    ),
                    radius = knobR * 0.64f,
                    center = c
                )

                // Glowing recessed index pointer notch rotated to current value
                val indicatorRad = Math.toRadians(rotDeg.toDouble())
                drawLine(
                    color = ringGlowColor,
                    start = Offset(
                        c.x + cos(indicatorRad).toFloat() * (knobR * 0.24f),
                        c.y + sin(indicatorRad).toFloat() * (knobR * 0.24f)
                    ),
                    end = Offset(
                        c.x + cos(indicatorRad).toFloat() * (knobR * 0.78f),
                        c.y + sin(indicatorRad).toFloat() * (knobR * 0.78f)
                    ),
                    strokeWidth = 3.2f,
                    cap = StrokeCap.Round
                )
            }
        }

        Text(
            text = label,
            color = RadioHardwarePalette.brassBright,
            fontFamily = tokens.monoFont,
            fontSize = 8.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.7.sp
        )
        Text(
            text = valueCaption,
            color = Color(0xFFEBD9BE),
            fontFamily = tokens.monoFont,
            fontSize = 8.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

private fun DrawScope.drawWalnutCabinetBackdrop(
    warmthLevel: Float,
    ambientPulse: Float
) {
    val w = size.width
    val h = size.height

    // Base rich American walnut vertical lacquer gradient
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                RadioHardwarePalette.walnutWarm,
                RadioHardwarePalette.walnutMid,
                RadioHardwarePalette.walnutDark,
                RadioHardwarePalette.walnutMid,
                RadioHardwarePalette.walnutDeep
            )
        )
    )

    // Layered horizontal walnut wood-fiber grain lines
    val grainLines = 64
    for (i in 0 until grainLines) {
        val frac = i / grainLines.toFloat()
        val y = h * frac
        val wave = sin(frac * 19f) * 3.5f + cos(frac * 43f) * 1.8f
        val isDarkFiber = i % 3 == 0
        drawLine(
            color = if (isDarkFiber) {
                RadioHardwarePalette.walnutFiber.copy(alpha = 0.36f)
            } else {
                RadioHardwarePalette.walnutHighlight.copy(alpha = 0.14f + warmthLevel * 0.06f)
            },
            start = Offset(0f, y + wave),
            end = Offset(w, y - wave * 0.7f),
            strokeWidth = if (isDarkFiber) 2.2f else 1.2f
        )
    }

    // Subtle warm tube-glow bleed on cabinet surface
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                RadioHardwarePalette.dialAmberGlow.copy(alpha = 0.10f + ambientPulse * 0.05f),
                Color.Transparent
            ),
            center = Offset(w * 0.5f, h * 0.42f),
            radius = w * 0.72f
        ),
        radius = w * 0.72f,
        center = Offset(w * 0.5f, h * 0.42f)
    )

    // Top and left mitered corner bevel lacquer highlights
    drawLine(
        color = RadioHardwarePalette.walnutHighlight.copy(alpha = 0.65f),
        start = Offset(10f, 2f),
        end = Offset(w - 10f, 2f),
        strokeWidth = 3f
    )
    drawLine(
        color = Color.Black.copy(alpha = 0.62f),
        start = Offset(10f, h - 2f),
        end = Offset(w - 10f, h - 2f),
        strokeWidth = 3.5f
    )

    // Outer recessed brushed brass inlay fillet around cabinet perimeter
    val inset = 5f
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                RadioHardwarePalette.brassBright.copy(alpha = 0.72f),
                RadioHardwarePalette.brassDark.copy(alpha = 0.65f),
                RadioHardwarePalette.brassMid.copy(alpha = 0.78f),
                RadioHardwarePalette.brassShadow
            )
        ),
        topLeft = Offset(inset, inset),
        size = Size(w - inset * 2f, h - inset * 2f),
        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
        style = Stroke(width = 1.4f)
    )

    // Four recessed corner brass wood screws
    val screwOffsets = listOf(
        Offset(13f, 13f),
        Offset(w - 13f, 13f),
        Offset(13f, h - 13f),
        Offset(w - 13f, h - 13f)
    )
    screwOffsets.forEach { pos ->
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(RadioHardwarePalette.brassBright, RadioHardwarePalette.brassShadow),
                center = Offset(pos.x - 1f, pos.y - 1f),
                radius = 5f
            ),
            radius = 3.8f,
            center = pos
        )
        drawLine(
            color = RadioHardwarePalette.walnutFiber,
            start = Offset(pos.x - 2.4f, pos.y - 1.2f),
            end = Offset(pos.x + 2.4f, pos.y + 1.2f),
            strokeWidth = 1.1f
        )
    }
}

private fun DrawScope.drawRubberIsolationFeet() {
    val w = size.width
    val h = size.height
    val footWidth = w * 0.125f
    val centers = listOf(w * 0.14f, w * 0.86f)

    centers.forEach { cx ->
        // Soft floor contact shadow
        drawOval(
            color = Color.Black.copy(alpha = 0.38f),
            topLeft = Offset(cx - footWidth * 0.62f, h * 0.62f),
            size = Size(footWidth * 1.24f, h * 0.38f)
        )
        // Brushed brass isolation collar washer
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    RadioHardwarePalette.brassDark,
                    RadioHardwarePalette.brassBright,
                    RadioHardwarePalette.brassMid,
                    RadioHardwarePalette.brassShadow
                ),
                startX = cx - footWidth * 0.52f,
                endX = cx + footWidth * 0.52f
            ),
            topLeft = Offset(cx - footWidth * 0.52f, 0f),
            size = Size(footWidth * 1.04f, h * 0.34f),
            cornerRadius = CornerRadius(2f, 2f)
        )
        // Tapered black rubber anti-vibration foot pad
        val padPath = Path().apply {
            moveTo(cx - footWidth * 0.46f, h * 0.30f)
            lineTo(cx + footWidth * 0.46f, h * 0.30f)
            lineTo(cx + footWidth * 0.38f, h * 0.88f)
            lineTo(cx - footWidth * 0.38f, h * 0.88f)
            close()
        }
        drawPath(
            path = padPath,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color(0xFF0C0C0E),
                    Color(0xFF2B2C32),
                    RadioHardwarePalette.rubberFoot
                ),
                startX = cx - footWidth * 0.46f,
                endX = cx + footWidth * 0.46f
            )
        )
    }
}

private fun formatStationFrequency(
    band: RadioBand,
    tuningPos: Float,
    sampleRateHz: Int
): String {
    val clamped = tuningPos.coerceIn(0f, 1f)
    return when (band) {
        RadioBand.FM -> {
            val mhz = 88.0f + clamped * 20.0f
            String.format(Locale.ROOT, "FM %.1f MHz", mhz)
        }
        RadioBand.SW -> {
            val mhz = 6.0f + clamped * 12.0f
            String.format(Locale.ROOT, "SW %.2f MHz", mhz)
        }
        RadioBand.DAB -> {
            val channels = listOf("5A", "6B", "7D", "8A", "9B", "10C", "11B", "12A", "12D", "13F")
            val idx = (clamped * (channels.size - 1)).roundToInt().coerceIn(0, channels.lastIndex)
            val mhz = 174.9f + clamped * 64.3f
            String.format(Locale.ROOT, "DAB+ %s %.1f", channels[idx], mhz)
        }
        RadioBand.HIRES -> {
            val khz = if (sampleRateHz % 1000 == 0) "${sampleRateHz / 1000}" else String.format(Locale.ROOT, "%.1f", sampleRateHz / 1000f)
            "DIRECT $khz kHz"
        }
    }
}

private fun parseHexColorSafe(hex: String, fallback: Color): Color {
    return try {
        val clean = hex.trim().removePrefix("#")
        when (clean.length) {
            6 -> Color(("FF$clean").toLong(16))
            8 -> Color(clean.toLong(16))
            else -> fallback
        }
    } catch (_: Throwable) {
        fallback
    }
}
