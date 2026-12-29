package com.example.orng.ui.studio

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import com.example.orng.audio.AudioAnalysisBus
import com.example.orng.ui.BounzyMood
import com.example.ui.theme.LocalOrngTokens
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// =================================================================================================
// BOUNZY 3.0 — Flagship Sculpted Studio Mascot Character Renderer
// =================================================================================================

@Composable
fun BounzeMascotV3Renderer(
    mood: BounzyMood,
    accentColor: Color,
    secondaryColor: Color,
    forceLightRim: Boolean,
    stableBodyColor: Boolean,
    beatPulse: Float,
    vocalLevel: Float,
    energy: Float,
    choreoSeed: Int,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "bounzy_v3_master")

    val bouncePeriodMs = resolveV3BouncePeriodMs(mood)
    val bouncePhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = bouncePeriodMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bounzy_v3_bounce"
    )

    val swayPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = (bouncePeriodMs * 1.9f).toInt().coerceIn(720, 4200), easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bounzy_v3_sway"
    )

    val spinDeg by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bounzy_v3_spin"
    )

    val blinkClock by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bounzy_v3_blink"
    )

    val particleClock by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bounzy_v3_particles"
    )

    val shimmerClock by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bounzy_v3_shimmer"
    )

    val tokens = LocalOrngTokens.current
    val isDarkMode = tokens.palette.isDark || forceLightRim
    val liveTelemetry by AudioAnalysisBus.telemetry.collectAsState()

    val effectiveBeat = (if (beatPulse > 0.001f) beatPulse else liveTelemetry.beatPulse).coerceIn(0f, 1f)
    val effectiveVocal = (if (vocalLevel > 0.001f) vocalLevel else liveTelemetry.centerVocalEnergy.coerceAtLeast(0f)).coerceIn(0f, 1f)
    val effectiveEnergy = (if (abs(energy - 0.5f) > 0.002f) energy else liveTelemetry.overallEnergy.coerceIn(0.18f, 1f)).coerceIn(0f, 1f)
    val effectiveBass = max(effectiveBeat * 0.85f, liveTelemetry.bassEnergy.coerceIn(0f, 1f))
    val effectiveTreble = max(effectiveEnergy * 0.55f, liveTelemetry.trebleEnergy.coerceIn(0f, 1f))

    Canvas(modifier = modifier) {
        if (size.width <= 1f || size.height <= 1f) return@Canvas

        val palette = resolveBounzyV3Palette(
            mood = mood,
            accentColor = accentColor,
            secondaryColor = secondaryColor,
            isDarkMode = isDarkMode,
            stableBodyColor = stableBodyColor
        )

        val frame = buildBounzyV3FrameContext(
            canvasSize = size,
            mood = mood,
            palette = palette,
            isDarkMode = isDarkMode,
            bouncePhase = bouncePhase,
            swayPhase = swayPhase,
            spinDeg = spinDeg,
            blinkClock = blinkClock,
            particleClock = particleClock,
            shimmerClock = shimmerClock,
            beatPulse = effectiveBeat,
            vocalLevel = effectiveVocal,
            energy = effectiveEnergy,
            bassEnergy = effectiveBass,
            trebleEnergy = effectiveTreble,
            choreoSeed = choreoSeed
        )

        // 1. Grounded contact shadow & stage atmosphere
        drawBounzyV3StageBackdrop(frame)

        // 2. Back-plane props, halos, and kinetic trails behind the character
        drawBounzyV3BackProps(frame)

        // 3. Articulated legs, studio sneakers & optional ground board
        drawBounzyV3LegsAndSneakers(frame)

        // 4. Main tilted character torso, accessories, face, arms & foreground props
        withTransform({
            rotate(degrees = frame.choreo.tiltDeg, pivot = frame.bodyCenter)
        }) {
            // Back-layer arms when behind body (e.g. hugs, guitar strap)
            drawBounzyV3BackLayerArms(frame)

            // Antenna & glowing musical 4-point star crest (behind top of headband)
            drawBounzyV3AntennaCrest(frame)

            // Studio headphone headband arch & ear-cup housing base
            drawBounzyV3HeadphoneBandBack(frame)

            // Sculpted rounded squircle-plush acoustic body chassis
            drawBounzyV3BodyChassis(frame)

            // Over-ear studio headphone acoustic cups with glowing bass rings
            drawBounzyV3HeadphoneCupsFront(frame)

            // Optional mood headgear overlays (crown, cat ears, painter beret, etc.)
            drawBounzyV3HeadgearOverlay(frame)

            // Hyper-expressive face: airbrushed rosy cheeks, 12 eye systems & lip-synced mouth
            drawBounzyV3FaceSystem(frame)

            // Expressive articulated arms, plush mittens & foreground musical props
            drawBounzyV3ArmsAndForegroundProps(frame)

            // Astronaut zero-G glass helmet dome encloses head cleanly over face
            if (frame.mood == BounzyMood.ASTRONAUT_ZERO_G) {
                drawPropAstronautHelmetDome(frame)
            }
        }

        // 5. Foreground atmospheric micro-particles (notes, sakura, confetti, tears, rain, Zzz)
        drawBounzyV3AmbientParticles(frame)
    }
}

// =================================================================================================
// Core Internal Models & Enums (Strictly Private to Prevent Package Collisions)
// =================================================================================================

private enum class BounzyEyeStyle {
    STUDIO_GLOSSY,
    CRESCENT_JOY,
    STAR_SPARKLE,
    HEART_LOVE,
    NEON_VISOR,
    SLEEPY_DREAM,
    TEAR_WELLED,
    FIERCE_HYPE,
    WINK_CHARM,
    STUDIO_GLASSES,
    ZEN_PEACEFUL,
    SPIRAL_SPIN
}

private enum class BounzyMouthStyle {
    ENERGETIC_D_GRIN,
    VOCAL_SING_O,
    COZY_CAT_COLON3,
    QUIVER_CRY_FROWN,
    WHISTLE_GROOVE,
    FIERCE_SMIRK,
    SLEEPY_YAWN,
    SERENE_SMILE,
    OPEN_CHEER,
    ANGRY_GRIT
}

private enum class BounzyPropKind {
    NONE,
    VINYL_RECORD,
    STUDIO_MIC,
    CONCERT_LIGHTSTICK,
    ELECTRIC_GUITAR,
    ACOUSTIC_GUITAR,
    SYNTH_KEYTAR,
    SAXOPHONE,
    VIOLIN_BOW,
    DRUMSTICKS_SNARE,
    PIANO_KEYS,
    COZY_MUG,
    MINI_DJ_DECK,
    CASSETTE_TAPE,
    BOOMBOX,
    TROPHY_CUP,
    CONDUCTOR_BATON,
    OPEN_BOOK,
    MAGNIFYING_GLASS,
    ARTIST_PALETTE,
    GAMEPAD,
    BROADCAST_MIC,
    RADAR_BEAM_ORB,
    ROCKET_PARCEL
}

private enum class BounzyHeadgearKind {
    NONE,
    GOLDEN_CROWN,
    CAT_EARS,
    PAINTER_BERET,
    DETECTIVE_CAP,
    DIVA_TIARA,
    FESTIVAL_BANDANA
}

private enum class BounzyParticleKind {
    MUSICAL_NOTES,
    CHERRY_BLOSSOM,
    CONFETTI_FIREWORKS,
    SLEEPY_ZZZ,
    RAIN_DROPS,
    FLOATING_HEARTS,
    LOFI_BUBBLES,
    FIRE_EMBERS,
    STAR_CONSTELLATION,
    CYBER_GLITCH,
    ANGRY_STEAM,
    ZEN_ORBIT_BEADS,
    SPEED_SPARKS,
    RADIO_WAVES
}

private enum class BounzyArmPose {
    BOUNCE_CHEER,
    SPRINT_PUMP,
    ROCK_HORNS_UP,
    DJ_SCRATCH_DECK,
    HOLD_MIC_SING,
    HOLD_GUITAR_STRUM,
    HOLD_KEYTAR,
    HOLD_SAXOPHONE,
    PLAY_VIOLIN,
    DRUM_ALTERNATE,
    PLAY_PIANO,
    HOLD_MUG_COZY,
    HOLD_VINYL_HUG,
    WAVE_HELLO,
    DROOP_SAD,
    ANGRY_FISTS,
    ZEN_MUDRA,
    ZERO_G_FLOAT,
    LIGHTSTICK_WAVE,
    CONDUCT_BATON,
    HOIST_TROPHY,
    HOLD_BOOK,
    HOLD_MAGNIFIER,
    PAINT_BRUSH,
    HOLD_GAMEPAD,
    BEAM_THROW,
    BEAM_CATCH,
    SHOULDER_COOL,
    SLEEP_TUCK,
    MIC_DROP
}

private data class BounzyV3Palette(
    val bodyBase: Color,
    val bodyHighlight: Color,
    val bodyShadow: Color,
    val bellyVelvet: Color,
    val rimLightBounce: Color,
    val stickerRim: Color,
    val inkOutline: Color,
    val cheekBlush: Color,
    val headphoneShell: Color,
    val headphoneShellLight: Color,
    val headphonePad: Color,
    val headphoneRingGlow: Color,
    val antennaStarCore: Color,
    val antennaStarGlow: Color,
    val sneakerUpper: Color,
    val sneakerTrim: Color,
    val sneakerSole: Color,
    val propPrimary: Color,
    val propSecondary: Color,
    val stageGlow: Color,
    val visorTint: Color,
    val visorRim: Color,
    val eyeIris: Color
)

private data class BounzyV3ChoreoState(
    val liftY: Float,
    val swayX: Float,
    val scaleX: Float,
    val scaleY: Float,
    val tiltDeg: Float,
    val antennaBendX: Float,
    val antennaBounceY: Float,
    val gazeX: Float,
    val gazeY: Float,
    val eyeOpenFactor: Float,
    val mouthOpenFactor: Float,
    val leftLegSwingX: Float,
    val rightLegSwingX: Float,
    val leftFootLiftY: Float,
    val rightFootLiftY: Float,
    val leftFootTiltDeg: Float,
    val rightFootTiltDeg: Float,
    val hasSkateboard: Boolean,
    val boardFlipDeg: Float,
    val shadowScale: Float,
    val armPose: BounzyArmPose,
    val eyeStyle: BounzyEyeStyle,
    val mouthStyle: BounzyMouthStyle,
    val propKind: BounzyPropKind,
    val headgearKind: BounzyHeadgearKind,
    val particleKind: BounzyParticleKind,
    val choreoVariant: Int
)

private data class BounzyV3FrameContext(
    val canvasSize: Size,
    val unit: Float,
    val strokeW: Float,
    val rimStrokeW: Float,
    val mood: BounzyMood,
    val palette: BounzyV3Palette,
    val isDarkMode: Boolean,
    val bouncePhase: Float,
    val swayPhase: Float,
    val spinDeg: Float,
    val blinkClock: Float,
    val particleClock: Float,
    val shimmerClock: Float,
    val beatPulse: Float,
    val vocalLevel: Float,
    val energy: Float,
    val bassEnergy: Float,
    val trebleEnergy: Float,
    val choreoSeed: Int,
    val bodyCenter: Offset,
    val bodyWidth: Float,
    val bodyHeight: Float,
    val groundY: Float,
    val choreo: BounzyV3ChoreoState
)

// =================================================================================================
// Timing, Color & Material Resolution Engine
// =================================================================================================

private fun resolveV3BouncePeriodMs(mood: BounzyMood): Int = when (mood) {
    BounzyMood.HEADBANG_METAL -> 265
    BounzyMood.ROCK_HYPE, BounzyMood.FIRE_FLAME_HYPE, BounzyMood.DRUMMER_BEAT, BounzyMood.RAVE_BASS_DROP -> 305
    BounzyMood.RUNNING, BounzyMood.SPEED_DEMON_HYPER, BounzyMood.BEAM_THROW_SEND, BounzyMood.ROCKET_FILE_DELIVERY -> 325
    BounzyMood.ANGRY_STOMP -> 335
    BounzyMood.AIR_GUITAR_SOLO, BounzyMood.GUITAR_SHRED -> 350
    BounzyMood.EUROVISION_STAGE_DIVA, BounzyMood.FESTIVAL_CONFETTI_CANNON, BounzyMood.BEATBOX_BOOMBOX,
    BounzyMood.PARTY_JAM_HOST, BounzyMood.PARTY_SYNC_DANCE, BounzyMood.REPLAY_HYPE_REVEAL -> 375
    BounzyMood.BEAM_CATCH_DROP, BounzyMood.PARTY_CROWD_WAVE, BounzyMood.REPLAY_CROWN_FLEX -> 415
    BounzyMood.KPOP_LIGHTSTICK_WAVE, BounzyMood.VINYL_SCRATCH_DUEL, BounzyMood.NEON_SKATER_FLIP,
    BounzyMood.CYBER_HOLOGRAM_DANCE, BounzyMood.BREAKDANCE_SPIN -> 435
    BounzyMood.EXCITED_JUMP, BounzyMood.SYNTH_KEYTAR, BounzyMood.UPBEAT_PARTY_JUMP,
    BounzyMood.FIREWORKS_FINALE, BounzyMood.CYBER_GLITCH_PULSE, BounzyMood.GAMER_COMBO -> 455
    BounzyMood.KARAOKE_MIC_DROP, BounzyMood.CHAMPION_TROPHY_HOIST, BounzyMood.CROWN_CHAMPION -> 485
    BounzyMood.DISCO_FEVER, BounzyMood.DJ_SCRATCH, BounzyMood.SINGING_KARAOKE, BounzyMood.KARAOKE_STAR -> 520
    BounzyMood.DANCING_GROOVE, BounzyMood.MOONWALK_SLIDE, BounzyMood.CASSETTE_BOOGIE,
    BounzyMood.SKATEBOARD_CRUISE, BounzyMood.CELEBRATE -> 555
    BounzyMood.SYNTHWAVE_CRUISE, BounzyMood.MIDNIGHT_CITY_POP, BounzyMood.VINYL_RECORD_COLLECTOR,
    BounzyMood.VINYL_CRATE, BounzyMood.VINYL_SPIN_HUG -> 610
    BounzyMood.LOADING_SPIN, BounzyMood.RADIO_TUNER, BounzyMood.CAST_BEAM -> 720
    BounzyMood.ORCHESTRA_GRAND_FINALE, BounzyMood.CONDUCTOR_MAESTRO,
    BounzyMood.ACOUSTIC_CAMPFIRE_STRUM, BounzyMood.CHERRY_BLOSSOM_SWAY -> 810
    BounzyMood.SAX_JAZZ_GROOVE, BounzyMood.PIANO_VIRTUOSO, BounzyMood.VIOLIN_EMOTE,
    BounzyMood.SUNSET_BEACH_SWAY -> 880
    BounzyMood.LOFI_CAT_NAP, BounzyMood.COFFEE_MORNING_VIBE -> 1320
    BounzyMood.SAD_CRYING, BounzyMood.EMOTIONAL_TEARS, BounzyMood.HEARTBROKEN_RAIN,
    BounzyMood.STAR_GAZER, BounzyMood.RAINY_LOFI -> 1720
    BounzyMood.SLEEPY_ZZZ, BounzyMood.SLEEPY_CLOUD_DRIFT, BounzyMood.BUBBLE_CHILL,
    BounzyMood.SLOWED_REVERB_FLOAT, BounzyMood.ROMANTIC_SWAY, BounzyMood.CHILL_LOFI_SIP,
    BounzyMood.FLOATING_ZEN, BounzyMood.ASTRONAUT_ZERO_G -> 1980
    else -> 940
}

private fun colorLuminance(c: Color): Float =
    (c.red * 0.299f + c.green * 0.587f + c.blue * 0.114f).coerceIn(0f, 1f)

private fun brightenColor(c: Color, amount: Float): Color =
    lerp(c, Color.White, amount.coerceIn(0f, 1f))

private fun darkenColor(c: Color, amount: Float): Color =
    lerp(c, Color(0xFF0E1016), amount.coerceIn(0f, 1f))

private fun ensureVibrantBodyColor(raw: Color, isDarkMode: Boolean): Color {
    val lum = colorLuminance(raw)
    return when {
        isDarkMode && lum < 0.44f -> lerp(raw, Color(0xFFCCFF00), 0.55f)
        !isDarkMode && lum > 0.94f -> lerp(raw, Color(0xFFFFD84D), 0.22f)
        else -> raw
    }
}

private fun resolveMoodSignatureBodyColor(mood: BounzyMood, fallbackAccent: Color): Color = when (mood) {
    BounzyMood.ANGRY_STOMP -> Color(0xFFFF6859)
    BounzyMood.ROCK_HYPE, BounzyMood.FIRE_FLAME_HYPE, BounzyMood.RAVE_BASS_DROP -> Color(0xFFFF8C3B)
    BounzyMood.HEADBANG_METAL, BounzyMood.AIR_GUITAR_SOLO, BounzyMood.GUITAR_SHRED -> Color(0xFFFF5C6C)
    BounzyMood.SAD_CRYING, BounzyMood.EMOTIONAL_TEARS, BounzyMood.HEARTBROKEN_RAIN -> Color(0xFF7FD4FF)
    BounzyMood.BUBBLE_CHILL, BounzyMood.RAINY_LOFI -> Color(0xFF8BE2FF)
    BounzyMood.SLEEPY_ZZZ, BounzyMood.SLEEPY_CLOUD_DRIFT, BounzyMood.FLOATING_ZEN,
    BounzyMood.SLOWED_REVERB_FLOAT, BounzyMood.STAR_GAZER -> Color(0xFFCBB8FF)
    BounzyMood.ROMANTIC_SWAY, BounzyMood.HEART_EYES_LOVE, BounzyMood.CHERRY_BLOSSOM_SWAY -> Color(0xFFFFA3DC)
    BounzyMood.SINGING_KARAOKE, BounzyMood.KARAOKE_STAR, BounzyMood.SYNTH_KEYTAR,
    BounzyMood.EUROVISION_STAGE_DIVA, BounzyMood.KPOP_LIGHTSTICK_WAVE -> Color(0xFFFF96E0)
    BounzyMood.CHILL_LOFI_SIP, BounzyMood.LOFI_CAT_NAP, BounzyMood.COFFEE_MORNING_VIBE -> Color(0xFFFFE29A)
    BounzyMood.SPEED_DEMON_HYPER, BounzyMood.UPBEAT_PARTY_JUMP, BounzyMood.MOONWALK_SLIDE,
    BounzyMood.BREAKDANCE_SPIN, BounzyMood.HAPPY_BOUNCE, BounzyMood.PARTY_SYNC_DANCE -> Color(0xFFCEFF2E)
    BounzyMood.DJ_SCRATCH, BounzyMood.SEARCH_DETECTIVE, BounzyMood.CAST_BEAM,
    BounzyMood.BEAM_THROW_SEND, BounzyMood.BEAM_CATCH_DROP, BounzyMood.CYBER_HOLOGRAM_DANCE -> Color(0xFF72DAFF)
    BounzyMood.READING_BOOK, BounzyMood.CASSETTE_BOOGIE, BounzyMood.VINYL_CRATE,
    BounzyMood.VINYL_RECORD_COLLECTOR, BounzyMood.CROWN_CHAMPION, BounzyMood.CHAMPION_TROPHY_HOIST,
    BounzyMood.REPLAY_CROWN_FLEX -> Color(0xFFFFDA52)
    BounzyMood.PAINTING_STUDIO, BounzyMood.RADIO_TUNER, BounzyMood.SKATEBOARD_CRUISE,
    BounzyMood.GAMER_COMBO, BounzyMood.NEON_SKATER_FLIP -> Color(0xFF5CF2B8)
    BounzyMood.DRUMMER_BEAT, BounzyMood.FIREWORKS_FINALE, BounzyMood.FESTIVAL_CONFETTI_CANNON,
    BounzyMood.REPLAY_HYPE_REVEAL -> Color(0xFFFF61A6)
    BounzyMood.SAX_JAZZ_GROOVE, BounzyMood.SUNSET_BEACH_SWAY, BounzyMood.ACOUSTIC_CAMPFIRE_STRUM -> Color(0xFFFFBC59)
    BounzyMood.PIANO_VIRTUOSO, BounzyMood.VIOLIN_EMOTE, BounzyMood.ORCHESTRA_GRAND_FINALE,
    BounzyMood.CONDUCTOR_MAESTRO -> Color(0xFFFFF4DC)
    BounzyMood.ASTRONAUT_ZERO_G, BounzyMood.CYBER_GLITCH_PULSE, BounzyMood.MIDNIGHT_CITY_POP,
    BounzyMood.SYNTHWAVE_CRUISE -> Color(0xFF7DE8FF)
    BounzyMood.BEATBOX_BOOMBOX, BounzyMood.VINYL_SCRATCH_DUEL, BounzyMood.DISCO_FEVER,
    BounzyMood.KARAOKE_MIC_DROP, BounzyMood.ROCKET_FILE_DELIVERY -> Color(0xFFFFC947)
    else -> fallbackAccent
}

private fun resolveBounzyV3Palette(
    mood: BounzyMood,
    accentColor: Color,
    secondaryColor: Color,
    isDarkMode: Boolean,
    stableBodyColor: Boolean
): BounzyV3Palette {
    val rawBody = if (stableBodyColor) accentColor else resolveMoodSignatureBodyColor(mood, accentColor)
    val bodyBase = ensureVibrantBodyColor(rawBody, isDarkMode)
    val bodyHighlight = brightenColor(bodyBase, 0.42f)
    val bodyShadow = darkenColor(bodyBase, 0.24f)
    val bellyVelvet = brightenColor(bodyBase, 0.54f)
    val rimLightBounce = lerp(secondaryColor, Color.White, 0.48f)

    val inkOutline = Color(0xFF121318)
    val stickerRim = if (isDarkMode) Color(0xFFF8FAFC) else Color(0xFF111114)

    val cheekBlush = when (mood) {
        BounzyMood.SAD_CRYING, BounzyMood.EMOTIONAL_TEARS, BounzyMood.HEARTBROKEN_RAIN -> Color(0xFFFF8BB8)
        BounzyMood.ANGRY_STOMP, BounzyMood.FIRE_FLAME_HYPE -> Color(0xFFFF4D4D)
        BounzyMood.CYBER_GLITCH_PULSE, BounzyMood.CYBER_HOLOGRAM_DANCE -> Color(0xFFFF55CC)
        else -> Color(0xFFFF7A9E)
    }

    val headphoneShell = when (mood) {
        BounzyMood.CROWN_CHAMPION, BounzyMood.CHAMPION_TROPHY_HOIST, BounzyMood.REPLAY_CROWN_FLEX -> Color(0xFF2B2418)
        BounzyMood.CHERRY_BLOSSOM_SWAY, BounzyMood.ROMANTIC_SWAY -> Color(0xFF342236)
        BounzyMood.ASTRONAUT_ZERO_G -> Color(0xFF233042)
        else -> Color(0xFF1E222D)
    }
    val headphoneShellLight = brightenColor(headphoneShell, 0.34f)
    val headphonePad = Color(0xFF141720)

    val headphoneRingGlow = when (mood) {
        BounzyMood.SAD_CRYING, BounzyMood.EMOTIONAL_TEARS, BounzyMood.HEARTBROKEN_RAIN -> Color(0xFF5CE1FF)
        BounzyMood.HEART_EYES_LOVE, BounzyMood.ROMANTIC_SWAY, BounzyMood.CHERRY_BLOSSOM_SWAY -> Color(0xFFFF6EC7)
        BounzyMood.FIRE_FLAME_HYPE, BounzyMood.ROCK_HYPE, BounzyMood.HEADBANG_METAL -> Color(0xFFFF7B29)
        BounzyMood.SYNTHWAVE_CRUISE, BounzyMood.MIDNIGHT_CITY_POP, BounzyMood.CYBER_HOLOGRAM_DANCE -> Color(0xFF00F5FF)
        BounzyMood.CROWN_CHAMPION, BounzyMood.CHAMPION_TROPHY_HOIST, BounzyMood.SAX_JAZZ_GROOVE -> Color(0xFFFFD84D)
        else -> if (colorLuminance(secondaryColor) > 0.36f) secondaryColor else Color(0xFF00F0FF)
    }

    val antennaStarCore = when (mood) {
        BounzyMood.HEART_EYES_LOVE, BounzyMood.ROMANTIC_SWAY -> Color(0xFFFF72B6)
        BounzyMood.SAD_CRYING, BounzyMood.EMOTIONAL_TEARS, BounzyMood.HEARTBROKEN_RAIN -> Color(0xFF8BE4FF)
        BounzyMood.FIRE_FLAME_HYPE, BounzyMood.ANGRY_STOMP -> Color(0xFFFF8A2B)
        BounzyMood.CYBER_GLITCH_PULSE, BounzyMood.CYBER_HOLOGRAM_DANCE -> Color(0xFF42F8FF)
        else -> Color(0xFFFFE548)
    }
    val antennaStarGlow = brightenColor(antennaStarCore, 0.35f)

    val sneakerUpper = when (mood) {
        BounzyMood.CROWN_CHAMPION, BounzyMood.CHAMPION_TROPHY_HOIST -> Color(0xFFFFD23F)
        BounzyMood.ROCK_HYPE, BounzyMood.HEADBANG_METAL, BounzyMood.ANGRY_STOMP -> Color(0xFFFF4655)
        BounzyMood.ASTRONAUT_ZERO_G -> Color(0xFFEAF2FF)
        BounzyMood.CHERRY_BLOSSOM_SWAY, BounzyMood.ROMANTIC_SWAY -> Color(0xFFFF74B8)
        else -> lerp(secondaryColor, Color(0xFFFF5E8A), 0.38f)
    }
    val sneakerTrim = brightenColor(bodyBase, 0.12f)
    val sneakerSole = Color(0xFFFDFEFE)

    val propPrimary = when (mood) {
        BounzyMood.GUITAR_SHRED, BounzyMood.AIR_GUITAR_SOLO, BounzyMood.ROCK_HYPE -> Color(0xFFFF385C)
        BounzyMood.ACOUSTIC_CAMPFIRE_STRUM -> Color(0xFFD98842)
        BounzyMood.SAX_JAZZ_GROOVE, BounzyMood.CROWN_CHAMPION, BounzyMood.CHAMPION_TROPHY_HOIST,
        BounzyMood.REPLAY_CROWN_FLEX -> Color(0xFFFFD447)
        BounzyMood.VIOLIN_EMOTE, BounzyMood.ORCHESTRA_GRAND_FINALE -> Color(0xFFB85B2A)
        BounzyMood.SYNTH_KEYTAR, BounzyMood.SYNTHWAVE_CRUISE -> Color(0xFFFF4FD8)
        BounzyMood.COFFEE_MORNING_VIBE, BounzyMood.CHILL_LOFI_SIP -> Color(0xFFFFF3E0)
        BounzyMood.KPOP_LIGHTSTICK_WAVE -> Color(0xFFFF67D4)
        else -> secondaryColor
    }
    val propSecondary = brightenColor(bodyBase, 0.18f)

    val stageGlow = lerp(bodyBase, headphoneRingGlow, 0.45f)
    val visorTint = when (mood) {
        BounzyMood.SYNTHWAVE_CRUISE, BounzyMood.MIDNIGHT_CITY_POP, BounzyMood.DISCO_FEVER -> Color(0xFFFF42B8)
        BounzyMood.DJ_SCRATCH, BounzyMood.CYBER_HOLOGRAM_DANCE, BounzyMood.CYBER_GLITCH_PULSE -> Color(0xFF00E5FF)
        BounzyMood.RAVE_BASS_DROP, BounzyMood.NEON_SKATER_FLIP -> Color(0xFFB8FF00)
        else -> Color(0xFF1F2436)
    }
    val visorRim = brightenColor(headphoneRingGlow, 0.25f)
    val eyeIris = when (mood) {
        BounzyMood.SAD_CRYING, BounzyMood.EMOTIONAL_TEARS, BounzyMood.HEARTBROKEN_RAIN -> Color(0xFF3A82F6)
        BounzyMood.HEART_EYES_LOVE, BounzyMood.ROMANTIC_SWAY -> Color(0xFFFF4791)
        BounzyMood.FIRE_FLAME_HYPE, BounzyMood.ANGRY_STOMP -> Color(0xFFFF5924)
        else -> Color(0xFF2D3561)
    }

    return BounzyV3Palette(
        bodyBase = bodyBase,
        bodyHighlight = bodyHighlight,
        bodyShadow = bodyShadow,
        bellyVelvet = bellyVelvet,
        rimLightBounce = rimLightBounce,
        stickerRim = stickerRim,
        inkOutline = inkOutline,
        cheekBlush = cheekBlush,
        headphoneShell = headphoneShell,
        headphoneShellLight = headphoneShellLight,
        headphonePad = headphonePad,
        headphoneRingGlow = headphoneRingGlow,
        antennaStarCore = antennaStarCore,
        antennaStarGlow = antennaStarGlow,
        sneakerUpper = sneakerUpper,
        sneakerTrim = sneakerTrim,
        sneakerSole = sneakerSole,
        propPrimary = propPrimary,
        propSecondary = propSecondary,
        stageGlow = stageGlow,
        visorTint = visorTint,
        visorRim = visorRim,
        eyeIris = eyeIris
    )
}

// =================================================================================================
// Mood-to-Expression & Choreography Mapping (All 84 BounzyMood States)
// =================================================================================================

private fun resolveEyeStyle(mood: BounzyMood): BounzyEyeStyle = when (mood) {
    BounzyMood.HAPPY_BOUNCE, BounzyMood.CELEBRATE, BounzyMood.DANCING_GROOVE,
    BounzyMood.WAVE_GREETING, BounzyMood.CHERRY_BLOSSOM_SWAY, BounzyMood.PARTY_CROWD_WAVE,
    BounzyMood.FESTIVAL_CONFETTI_CANNON, BounzyMood.SUNSET_BEACH_SWAY,
    BounzyMood.ACOUSTIC_CAMPFIRE_STRUM, BounzyMood.PARTY_SYNC_DANCE -> BounzyEyeStyle.CRESCENT_JOY

    BounzyMood.EXCITED_JUMP, BounzyMood.KARAOKE_STAR, BounzyMood.EUROVISION_STAGE_DIVA,
    BounzyMood.KPOP_LIGHTSTICK_WAVE, BounzyMood.FIREWORKS_FINALE, BounzyMood.REPLAY_HYPE_REVEAL,
    BounzyMood.REPLAY_CROWN_FLEX, BounzyMood.CHAMPION_TROPHY_HOIST, BounzyMood.CROWN_CHAMPION,
    BounzyMood.STAR_GAZER, BounzyMood.UPBEAT_PARTY_JUMP -> BounzyEyeStyle.STAR_SPARKLE

    BounzyMood.HEART_EYES_LOVE, BounzyMood.ROMANTIC_SWAY -> BounzyEyeStyle.HEART_LOVE

    BounzyMood.SHADES_COOL, BounzyMood.DJ_SCRATCH, BounzyMood.SYNTHWAVE_CRUISE,
    BounzyMood.MIDNIGHT_CITY_POP, BounzyMood.DISCO_FEVER, BounzyMood.RAVE_BASS_DROP,
    BounzyMood.MOONWALK_SLIDE, BounzyMood.BEATBOX_BOOMBOX, BounzyMood.CYBER_HOLOGRAM_DANCE,
    BounzyMood.CYBER_GLITCH_PULSE, BounzyMood.VINYL_SCRATCH_DUEL, BounzyMood.NEON_SKATER_FLIP,
    BounzyMood.SKATEBOARD_CRUISE -> BounzyEyeStyle.NEON_VISOR

    BounzyMood.SLEEPY_ZZZ, BounzyMood.SLEEPY_CLOUD_DRIFT, BounzyMood.LOFI_CAT_NAP,
    BounzyMood.SLOWED_REVERB_FLOAT -> BounzyEyeStyle.SLEEPY_DREAM

    BounzyMood.SAD_CRYING, BounzyMood.EMOTIONAL_TEARS, BounzyMood.HEARTBROKEN_RAIN -> BounzyEyeStyle.TEAR_WELLED

    BounzyMood.ANGRY_STOMP, BounzyMood.ROCK_HYPE, BounzyMood.HEADBANG_METAL,
    BounzyMood.FIRE_FLAME_HYPE, BounzyMood.SPEED_DEMON_HYPER, BounzyMood.GUITAR_SHRED,
    BounzyMood.AIR_GUITAR_SOLO, BounzyMood.DRUMMER_BEAT, BounzyMood.KARAOKE_MIC_DROP -> BounzyEyeStyle.FIERCE_HYPE

    BounzyMood.WINK_GUIDE, BounzyMood.RADIO_TUNER, BounzyMood.CAST_BEAM,
    BounzyMood.BEAM_THROW_SEND, BounzyMood.BEAM_CATCH_DROP, BounzyMood.ROCKET_FILE_DELIVERY,
    BounzyMood.PARTY_JAM_HOST -> BounzyEyeStyle.WINK_CHARM

    BounzyMood.READING_BOOK, BounzyMood.SEARCH_DETECTIVE, BounzyMood.PAINTING_STUDIO,
    BounzyMood.VINYL_RECORD_COLLECTOR, BounzyMood.VINYL_CRATE, BounzyMood.CONDUCTOR_MAESTRO,
    BounzyMood.ORCHESTRA_GRAND_FINALE, BounzyMood.PIANO_VIRTUOSO, BounzyMood.VIOLIN_EMOTE -> BounzyEyeStyle.STUDIO_GLASSES

    BounzyMood.FLOATING_ZEN, BounzyMood.BUBBLE_CHILL, BounzyMood.CHILL_LOFI_SIP,
    BounzyMood.COFFEE_MORNING_VIBE, BounzyMood.RAINY_LOFI, BounzyMood.SAX_JAZZ_GROOVE,
    BounzyMood.LISTENING_VIBE -> BounzyEyeStyle.ZEN_PEACEFUL

    BounzyMood.LOADING_SPIN, BounzyMood.BREAKDANCE_SPIN -> BounzyEyeStyle.SPIRAL_SPIN

    else -> BounzyEyeStyle.STUDIO_GLOSSY
}

private fun resolveMouthStyle(mood: BounzyMood): BounzyMouthStyle = when (mood) {
    BounzyMood.SINGING_KARAOKE, BounzyMood.KARAOKE_STAR, BounzyMood.EUROVISION_STAGE_DIVA,
    BounzyMood.ORCHESTRA_GRAND_FINALE, BounzyMood.CONDUCTOR_MAESTRO -> BounzyMouthStyle.VOCAL_SING_O

    BounzyMood.SAD_CRYING, BounzyMood.EMOTIONAL_TEARS, BounzyMood.HEARTBROKEN_RAIN -> BounzyMouthStyle.QUIVER_CRY_FROWN

    BounzyMood.ANGRY_STOMP -> BounzyMouthStyle.ANGRY_GRIT

    BounzyMood.LOFI_CAT_NAP, BounzyMood.CHILL_LOFI_SIP, BounzyMood.COFFEE_MORNING_VIBE,
    BounzyMood.RAINY_LOFI, BounzyMood.BUBBLE_CHILL, BounzyMood.CHERRY_BLOSSOM_SWAY,
    BounzyMood.VINYL_SPIN_HUG, BounzyMood.ROMANTIC_SWAY, BounzyMood.HEART_EYES_LOVE -> BounzyMouthStyle.COZY_CAT_COLON3

    BounzyMood.SLEEPY_ZZZ, BounzyMood.SLEEPY_CLOUD_DRIFT, BounzyMood.SLOWED_REVERB_FLOAT -> BounzyMouthStyle.SLEEPY_YAWN

    BounzyMood.SHADES_COOL, BounzyMood.DJ_SCRATCH, BounzyMood.SYNTHWAVE_CRUISE,
    BounzyMood.MIDNIGHT_CITY_POP, BounzyMood.KARAOKE_MIC_DROP, BounzyMood.VINYL_SCRATCH_DUEL,
    BounzyMood.SPEED_DEMON_HYPER, BounzyMood.NEON_SKATER_FLIP, BounzyMood.ROCK_HYPE,
    BounzyMood.HEADBANG_METAL, BounzyMood.GUITAR_SHRED, BounzyMood.AIR_GUITAR_SOLO -> BounzyMouthStyle.FIERCE_SMIRK

    BounzyMood.SAX_JAZZ_GROOVE, BounzyMood.MOONWALK_SLIDE, BounzyMood.CASSETTE_BOOGIE,
    BounzyMood.LISTENING_VIBE, BounzyMood.SUNSET_BEACH_SWAY -> BounzyMouthStyle.WHISTLE_GROOVE

    BounzyMood.FLOATING_ZEN, BounzyMood.READING_BOOK, BounzyMood.SEARCH_DETECTIVE,
    BounzyMood.PAINTING_STUDIO, BounzyMood.PIANO_VIRTUOSO, BounzyMood.VIOLIN_EMOTE,
    BounzyMood.VINYL_RECORD_COLLECTOR, BounzyMood.VINYL_CRATE, BounzyMood.STAR_GAZER,
    BounzyMood.ASTRONAUT_ZERO_G -> BounzyMouthStyle.SERENE_SMILE

    BounzyMood.EXCITED_JUMP, BounzyMood.CELEBRATE, BounzyMood.FIREWORKS_FINALE,
    BounzyMood.FESTIVAL_CONFETTI_CANNON, BounzyMood.UPBEAT_PARTY_JUMP, BounzyMood.FIRE_FLAME_HYPE,
    BounzyMood.RAVE_BASS_DROP, BounzyMood.KPOP_LIGHTSTICK_WAVE, BounzyMood.REPLAY_HYPE_REVEAL,
    BounzyMood.CHAMPION_TROPHY_HOIST -> BounzyMouthStyle.OPEN_CHEER

    else -> BounzyMouthStyle.ENERGETIC_D_GRIN
}

private fun resolvePropKind(mood: BounzyMood): BounzyPropKind = when (mood) {
    BounzyMood.VINYL_SPIN_HUG, BounzyMood.VINYL_CRATE, BounzyMood.VINYL_SCRATCH_DUEL,
    BounzyMood.VINYL_RECORD_COLLECTOR -> BounzyPropKind.VINYL_RECORD

    BounzyMood.SINGING_KARAOKE, BounzyMood.KARAOKE_STAR, BounzyMood.KARAOKE_MIC_DROP,
    BounzyMood.EUROVISION_STAGE_DIVA -> BounzyPropKind.STUDIO_MIC

    BounzyMood.KPOP_LIGHTSTICK_WAVE -> BounzyPropKind.CONCERT_LIGHTSTICK

    BounzyMood.GUITAR_SHRED, BounzyMood.AIR_GUITAR_SOLO, BounzyMood.ROCK_HYPE,
    BounzyMood.HEADBANG_METAL -> BounzyPropKind.ELECTRIC_GUITAR

    BounzyMood.ACOUSTIC_CAMPFIRE_STRUM -> BounzyPropKind.ACOUSTIC_GUITAR
    BounzyMood.SYNTH_KEYTAR, BounzyMood.SYNTHWAVE_CRUISE -> BounzyPropKind.SYNTH_KEYTAR
    BounzyMood.SAX_JAZZ_GROOVE -> BounzyPropKind.SAXOPHONE
    BounzyMood.VIOLIN_EMOTE, BounzyMood.ORCHESTRA_GRAND_FINALE -> BounzyPropKind.VIOLIN_BOW
    BounzyMood.DRUMMER_BEAT -> BounzyPropKind.DRUMSTICKS_SNARE
    BounzyMood.PIANO_VIRTUOSO -> BounzyPropKind.PIANO_KEYS
    BounzyMood.COFFEE_MORNING_VIBE, BounzyMood.CHILL_LOFI_SIP, BounzyMood.RAINY_LOFI -> BounzyPropKind.COZY_MUG
    BounzyMood.DJ_SCRATCH -> BounzyPropKind.MINI_DJ_DECK
    BounzyMood.CASSETTE_BOOGIE -> BounzyPropKind.CASSETTE_TAPE
    BounzyMood.BEATBOX_BOOMBOX, BounzyMood.PARTY_JAM_HOST -> BounzyPropKind.BOOMBOX
    BounzyMood.CHAMPION_TROPHY_HOIST, BounzyMood.CROWN_CHAMPION, BounzyMood.REPLAY_CROWN_FLEX -> BounzyPropKind.TROPHY_CUP
    BounzyMood.CONDUCTOR_MAESTRO -> BounzyPropKind.CONDUCTOR_BATON
    BounzyMood.READING_BOOK -> BounzyPropKind.OPEN_BOOK
    BounzyMood.SEARCH_DETECTIVE -> BounzyPropKind.MAGNIFYING_GLASS
    BounzyMood.PAINTING_STUDIO -> BounzyPropKind.ARTIST_PALETTE
    BounzyMood.GAMER_COMBO -> BounzyPropKind.GAMEPAD
    BounzyMood.RADIO_TUNER -> BounzyPropKind.BROADCAST_MIC
    BounzyMood.CAST_BEAM, BounzyMood.BEAM_THROW_SEND, BounzyMood.BEAM_CATCH_DROP -> BounzyPropKind.RADAR_BEAM_ORB
    BounzyMood.ROCKET_FILE_DELIVERY -> BounzyPropKind.ROCKET_PARCEL
    else -> BounzyPropKind.NONE
}

private fun resolveHeadgearKind(mood: BounzyMood): BounzyHeadgearKind = when (mood) {
    BounzyMood.CROWN_CHAMPION, BounzyMood.CHAMPION_TROPHY_HOIST, BounzyMood.REPLAY_CROWN_FLEX -> BounzyHeadgearKind.GOLDEN_CROWN
    BounzyMood.LOFI_CAT_NAP -> BounzyHeadgearKind.CAT_EARS
    BounzyMood.PAINTING_STUDIO -> BounzyHeadgearKind.PAINTER_BERET
    BounzyMood.SEARCH_DETECTIVE -> BounzyHeadgearKind.DETECTIVE_CAP
    BounzyMood.EUROVISION_STAGE_DIVA, BounzyMood.KARAOKE_STAR -> BounzyHeadgearKind.DIVA_TIARA
    BounzyMood.FESTIVAL_CONFETTI_CANNON, BounzyMood.ROCK_HYPE, BounzyMood.DRUMMER_BEAT -> BounzyHeadgearKind.FESTIVAL_BANDANA
    else -> BounzyHeadgearKind.NONE
}

private fun resolveParticleKind(mood: BounzyMood): BounzyParticleKind = when (mood) {
    BounzyMood.CHERRY_BLOSSOM_SWAY -> BounzyParticleKind.CHERRY_BLOSSOM
    BounzyMood.CELEBRATE, BounzyMood.FIREWORKS_FINALE, BounzyMood.FESTIVAL_CONFETTI_CANNON,
    BounzyMood.UPBEAT_PARTY_JUMP, BounzyMood.REPLAY_HYPE_REVEAL, BounzyMood.EUROVISION_STAGE_DIVA,
    BounzyMood.CHAMPION_TROPHY_HOIST, BounzyMood.CROWN_CHAMPION, BounzyMood.REPLAY_CROWN_FLEX -> BounzyParticleKind.CONFETTI_FIREWORKS
    BounzyMood.SLEEPY_ZZZ, BounzyMood.SLEEPY_CLOUD_DRIFT, BounzyMood.LOFI_CAT_NAP -> BounzyParticleKind.SLEEPY_ZZZ
    BounzyMood.RAINY_LOFI, BounzyMood.HEARTBROKEN_RAIN, BounzyMood.SAD_CRYING, BounzyMood.EMOTIONAL_TEARS -> BounzyParticleKind.RAIN_DROPS
    BounzyMood.HEART_EYES_LOVE, BounzyMood.ROMANTIC_SWAY -> BounzyParticleKind.FLOATING_HEARTS
    BounzyMood.BUBBLE_CHILL, BounzyMood.SLOWED_REVERB_FLOAT -> BounzyParticleKind.LOFI_BUBBLES
    BounzyMood.FIRE_FLAME_HYPE, BounzyMood.ROCK_HYPE, BounzyMood.HEADBANG_METAL,
    BounzyMood.ACOUSTIC_CAMPFIRE_STRUM -> BounzyParticleKind.FIRE_EMBERS
    BounzyMood.STAR_GAZER, BounzyMood.ASTRONAUT_ZERO_G, BounzyMood.MIDNIGHT_CITY_POP,
    BounzyMood.SYNTHWAVE_CRUISE, BounzyMood.KPOP_LIGHTSTICK_WAVE -> BounzyParticleKind.STAR_CONSTELLATION
    BounzyMood.CYBER_GLITCH_PULSE, BounzyMood.CYBER_HOLOGRAM_DANCE, BounzyMood.GAMER_COMBO,
    BounzyMood.RAVE_BASS_DROP -> BounzyParticleKind.CYBER_GLITCH
    BounzyMood.ANGRY_STOMP -> BounzyParticleKind.ANGRY_STEAM
    BounzyMood.FLOATING_ZEN -> BounzyParticleKind.ZEN_ORBIT_BEADS
    BounzyMood.RUNNING, BounzyMood.SPEED_DEMON_HYPER, BounzyMood.NEON_SKATER_FLIP,
    BounzyMood.SKATEBOARD_CRUISE, BounzyMood.BREAKDANCE_SPIN, BounzyMood.ROCKET_FILE_DELIVERY -> BounzyParticleKind.SPEED_SPARKS
    BounzyMood.CAST_BEAM, BounzyMood.BEAM_THROW_SEND, BounzyMood.BEAM_CATCH_DROP,
    BounzyMood.RADIO_TUNER -> BounzyParticleKind.RADIO_WAVES
    else -> BounzyParticleKind.MUSICAL_NOTES
}

private fun resolveArmPose(mood: BounzyMood): BounzyArmPose = when (mood) {
    BounzyMood.RUNNING, BounzyMood.SPEED_DEMON_HYPER -> BounzyArmPose.SPRINT_PUMP
    BounzyMood.ROCK_HYPE, BounzyMood.HEADBANG_METAL, BounzyMood.FIRE_FLAME_HYPE -> BounzyArmPose.ROCK_HORNS_UP
    BounzyMood.DJ_SCRATCH -> BounzyArmPose.DJ_SCRATCH_DECK
    BounzyMood.SINGING_KARAOKE, BounzyMood.KARAOKE_STAR, BounzyMood.EUROVISION_STAGE_DIVA -> BounzyArmPose.HOLD_MIC_SING
    BounzyMood.KARAOKE_MIC_DROP -> BounzyArmPose.MIC_DROP
    BounzyMood.GUITAR_SHRED, BounzyMood.AIR_GUITAR_SOLO, BounzyMood.ACOUSTIC_CAMPFIRE_STRUM -> BounzyArmPose.HOLD_GUITAR_STRUM
    BounzyMood.SYNTH_KEYTAR, BounzyMood.SYNTHWAVE_CRUISE -> BounzyArmPose.HOLD_KEYTAR
    BounzyMood.SAX_JAZZ_GROOVE -> BounzyArmPose.HOLD_SAXOPHONE
    BounzyMood.VIOLIN_EMOTE, BounzyMood.ORCHESTRA_GRAND_FINALE -> BounzyArmPose.PLAY_VIOLIN
    BounzyMood.DRUMMER_BEAT -> BounzyArmPose.DRUM_ALTERNATE
    BounzyMood.PIANO_VIRTUOSO -> BounzyArmPose.PLAY_PIANO
    BounzyMood.COFFEE_MORNING_VIBE, BounzyMood.CHILL_LOFI_SIP, BounzyMood.RAINY_LOFI -> BounzyArmPose.HOLD_MUG_COZY
    BounzyMood.VINYL_SPIN_HUG, BounzyMood.VINYL_CRATE, BounzyMood.VINYL_SCRATCH_DUEL,
    BounzyMood.VINYL_RECORD_COLLECTOR -> BounzyArmPose.HOLD_VINYL_HUG
    BounzyMood.WAVE_GREETING, BounzyMood.WINK_GUIDE, BounzyMood.PARTY_CROWD_WAVE -> BounzyArmPose.WAVE_HELLO
    BounzyMood.SAD_CRYING, BounzyMood.EMOTIONAL_TEARS, BounzyMood.HEARTBROKEN_RAIN -> BounzyArmPose.DROOP_SAD
    BounzyMood.ANGRY_STOMP -> BounzyArmPose.ANGRY_FISTS
    BounzyMood.FLOATING_ZEN -> BounzyArmPose.ZEN_MUDRA
    BounzyMood.ASTRONAUT_ZERO_G, BounzyMood.SLOWED_REVERB_FLOAT, BounzyMood.BUBBLE_CHILL -> BounzyArmPose.ZERO_G_FLOAT
    BounzyMood.KPOP_LIGHTSTICK_WAVE -> BounzyArmPose.LIGHTSTICK_WAVE
    BounzyMood.CONDUCTOR_MAESTRO -> BounzyArmPose.CONDUCT_BATON
    BounzyMood.CHAMPION_TROPHY_HOIST, BounzyMood.CROWN_CHAMPION, BounzyMood.REPLAY_CROWN_FLEX -> BounzyArmPose.HOIST_TROPHY
    BounzyMood.READING_BOOK -> BounzyArmPose.HOLD_BOOK
    BounzyMood.SEARCH_DETECTIVE -> BounzyArmPose.HOLD_MAGNIFIER
    BounzyMood.PAINTING_STUDIO -> BounzyArmPose.PAINT_BRUSH
    BounzyMood.GAMER_COMBO -> BounzyArmPose.HOLD_GAMEPAD
    BounzyMood.BEAM_THROW_SEND, BounzyMood.CAST_BEAM, BounzyMood.ROCKET_FILE_DELIVERY -> BounzyArmPose.BEAM_THROW
    BounzyMood.BEAM_CATCH_DROP -> BounzyArmPose.BEAM_CATCH
    BounzyMood.SHADES_COOL, BounzyMood.MIDNIGHT_CITY_POP, BounzyMood.MOONWALK_SLIDE,
    BounzyMood.SKATEBOARD_CRUISE, BounzyMood.NEON_SKATER_FLIP -> BounzyArmPose.SHOULDER_COOL
    BounzyMood.SLEEPY_ZZZ, BounzyMood.SLEEPY_CLOUD_DRIFT, BounzyMood.LOFI_CAT_NAP -> BounzyArmPose.SLEEP_TUCK
    else -> BounzyArmPose.BOUNCE_CHEER
}

private fun buildBounzyV3FrameContext(
    canvasSize: Size,
    mood: BounzyMood,
    palette: BounzyV3Palette,
    isDarkMode: Boolean,
    bouncePhase: Float,
    swayPhase: Float,
    spinDeg: Float,
    blinkClock: Float,
    particleClock: Float,
    shimmerClock: Float,
    beatPulse: Float,
    vocalLevel: Float,
    energy: Float,
    bassEnergy: Float,
    trebleEnergy: Float,
    choreoSeed: Int
): BounzyV3FrameContext {
    val w = canvasSize.width
    val h = canvasSize.height
    val unit = min(w, h)
    val strokeW = (unit * 0.032f).coerceIn(1.5f, 4.2f)
    val rimStrokeW = strokeW * 1.95f

    val rawSin = sin(bouncePhase)
    val rawCos = cos(bouncePhase)
    val swaySin = sin(swayPhase)
    val swayCos = cos(swayPhase)
    val choreoVariant = abs(choreoSeed) % 6

    val isSad = mood == BounzyMood.SAD_CRYING || mood == BounzyMood.EMOTIONAL_TEARS || mood == BounzyMood.HEARTBROKEN_RAIN
    val isSleepy = mood == BounzyMood.SLEEPY_ZZZ || mood == BounzyMood.SLEEPY_CLOUD_DRIFT || mood == BounzyMood.LOFI_CAT_NAP
    val isFloating = mood == BounzyMood.FLOATING_ZEN || mood == BounzyMood.SLOWED_REVERB_FLOAT ||
        mood == BounzyMood.ASTRONAUT_ZERO_G || mood == BounzyMood.SLEEPY_CLOUD_DRIFT
    val isHighHype = mood == BounzyMood.EXCITED_JUMP || mood == BounzyMood.UPBEAT_PARTY_JUMP ||
        mood == BounzyMood.RAVE_BASS_DROP || mood == BounzyMood.FIREWORKS_FINALE ||
        mood == BounzyMood.FESTIVAL_CONFETTI_CANNON || mood == BounzyMood.ROCK_HYPE ||
        mood == BounzyMood.HEADBANG_METAL || mood == BounzyMood.FIRE_FLAME_HYPE ||
        mood == BounzyMood.SPEED_DEMON_HYPER || mood == BounzyMood.REPLAY_HYPE_REVEAL

    val bounceAmp = when {
        isHighHype -> unit * 0.115f
        mood == BounzyMood.CELEBRATE || mood == BounzyMood.BREAKDANCE_SPIN || mood == BounzyMood.NEON_SKATER_FLIP -> unit * 0.10f
        isFloating -> unit * 0.085f
        mood == BounzyMood.RUNNING || mood == BounzyMood.SKATEBOARD_CRUISE ||
            mood == BounzyMood.DANCING_GROOVE || mood == BounzyMood.PARTY_SYNC_DANCE ||
            mood == BounzyMood.EUROVISION_STAGE_DIVA || mood == BounzyMood.KPOP_LIGHTSTICK_WAVE -> unit * 0.075f
        isSad || isSleepy -> unit * 0.018f
        mood == BounzyMood.READING_BOOK || mood == BounzyMood.PIANO_VIRTUOSO ||
            mood == BounzyMood.CHILL_LOFI_SIP || mood == BounzyMood.COFFEE_MORNING_VIBE -> unit * 0.024f
        else -> unit * 0.052f
    }

    val beatLift = if (isSad || isSleepy) 0f else beatPulse * unit * (0.042f + energy * 0.022f)
    val liftY = if (isFloating) {
        -unit * 0.055f + swaySin * bounceAmp * 0.72f
    } else {
        -abs(rawSin) * bounceAmp - beatLift
    }

    val swayX = when (mood) {
        BounzyMood.ANGRY_STOMP -> rawSin * unit * 0.032f
        BounzyMood.CYBER_GLITCH_PULSE -> (if (sin(bouncePhase * 3f) > 0.72f) unit * 0.045f else 0f) * (if (rawCos >= 0f) 1f else -1f)
        BounzyMood.MOONWALK_SLIDE, BounzyMood.SKATEBOARD_CRUISE, BounzyMood.NEON_SKATER_FLIP -> swayCos * unit * 0.082f
        BounzyMood.DANCING_GROOVE, BounzyMood.UPBEAT_PARTY_JUMP, BounzyMood.DISCO_FEVER,
        BounzyMood.PARTY_SYNC_DANCE, BounzyMood.PARTY_CROWD_WAVE, BounzyMood.SYNTH_KEYTAR,
        BounzyMood.SAX_JAZZ_GROOVE -> rawCos * unit * 0.056f
        BounzyMood.ROMANTIC_SWAY, BounzyMood.CHERRY_BLOSSOM_SWAY, BounzyMood.SUNSET_BEACH_SWAY,
        BounzyMood.VIOLIN_EMOTE, BounzyMood.SLOWED_REVERB_FLOAT -> swayCos * unit * 0.044f
        BounzyMood.HEADBANG_METAL, BounzyMood.ROCK_HYPE, BounzyMood.RAVE_BASS_DROP -> rawSin * unit * 0.048f
        BounzyMood.SAD_CRYING, BounzyMood.EMOTIONAL_TEARS, BounzyMood.HEARTBROKEN_RAIN -> swaySin * unit * 0.014f
        else -> swayCos * unit * 0.022f
    }

    // Volume-preserving squash & stretch coupled to jump phase + real-time beat pulse
    val squashImpulse = when {
        isSad || isSleepy -> 0.018f
        isHighHype -> 0.088f
        else -> 0.048f
    }
    val beatSquash = if (isSad || isSleepy) 0f else beatPulse * 0.062f
    val waveSquash = -rawSin * squashImpulse + beatSquash * (if (rawSin >= 0f) 0.7f else -0.55f)
    val scaleX = (1f + waveSquash).coerceIn(0.86f, 1.16f)
    val scaleY = (1f / scaleX).coerceIn(0.86f, 1.16f)

    val tiltDeg = when (mood) {
        BounzyMood.RUNNING, BounzyMood.SPEED_DEMON_HYPER -> 12f + rawSin * 5.5f
        BounzyMood.SKATEBOARD_CRUISE -> 8f + swaySin * 6f
        BounzyMood.NEON_SKATER_FLIP -> swaySin * 16f
        BounzyMood.BREAKDANCE_SPIN -> sin(bouncePhase) * 28f
        BounzyMood.ASTRONAUT_ZERO_G -> swayCos * 14f
        BounzyMood.HEADBANG_METAL, BounzyMood.AIR_GUITAR_SOLO -> rawSin * 18f
        BounzyMood.ROCK_HYPE, BounzyMood.RAVE_BASS_DROP, BounzyMood.FIRE_FLAME_HYPE -> rawSin * 13f
        BounzyMood.DANCING_GROOVE, BounzyMood.UPBEAT_PARTY_JUMP, BounzyMood.DISCO_FEVER,
        BounzyMood.PARTY_SYNC_DANCE -> rawSin * 10.5f
        BounzyMood.ROMANTIC_SWAY, BounzyMood.CHERRY_BLOSSOM_SWAY, BounzyMood.SUNSET_BEACH_SWAY,
        BounzyMood.VIOLIN_EMOTE, BounzyMood.SAX_JAZZ_GROOVE -> swayCos * 9.5f
        BounzyMood.SAD_CRYING, BounzyMood.EMOTIONAL_TEARS, BounzyMood.HEARTBROKEN_RAIN -> -7.5f + swaySin * 3f
        BounzyMood.SLEEPY_ZZZ, BounzyMood.LOFI_CAT_NAP -> -5.5f + swaySin * 2.5f
        BounzyMood.ANGRY_STOMP -> rawCos * 5.5f
        BounzyMood.DJ_SCRATCH, BounzyMood.VINYL_SCRATCH_DUEL -> -4f + rawSin * 6f
        BounzyMood.BEAM_THROW_SEND -> -10f + rawSin * 6f
        BounzyMood.BEAM_CATCH_DROP -> 8f - rawSin * 5f
        else -> swayCos * 4.2f
    }

    // Spring-lagged antenna physics (lags slightly behind horizontal sway & stretches on jump)
    val antennaBendX = (-swayX * 0.72f - (tiltDeg / 22f) * unit * 0.055f + sin(bouncePhase - 0.9f) * unit * 0.032f)
        .coerceIn(-unit * 0.14f, unit * 0.14f)
    val antennaBounceY = (-liftY * 0.18f - beatPulse * unit * 0.025f).coerceIn(-unit * 0.05f, unit * 0.05f)

    // Smooth gaze drift + natural single/double blink cycle
    val gazeX = when {
        mood == BounzyMood.SEARCH_DETECTIVE -> sin(swayPhase * 1.5f) * 0.38f
        mood == BounzyMood.READING_BOOK -> sin(swayPhase * 2f) * 0.28f
        mood == BounzyMood.RUNNING || mood == BounzyMood.SPEED_DEMON_HYPER -> 0.25f
        isSad -> -0.10f
        else -> swayCos * 0.18f
    }
    val gazeY = when {
        mood == BounzyMood.READING_BOOK || mood == BounzyMood.PIANO_VIRTUOSO -> 0.24f
        mood == BounzyMood.STAR_GAZER || mood == BounzyMood.FIREWORKS_FINALE -> -0.24f
        isSad -> 0.20f
        else -> swaySin * 0.09f
    }

    // Natural double-blink profile at 0.76..0.82 and quick echo at 0.85..0.90
    val eyeOpenFactor = when {
        blinkClock in 0.76f..0.79f -> 1f - ((blinkClock - 0.76f) / 0.03f)
        blinkClock in 0.79f..0.82f -> (blinkClock - 0.79f) / 0.03f
        blinkClock in 0.86f..0.885f && (choreoVariant % 2 == 0) -> 1f - ((blinkClock - 0.86f) / 0.025f)
        blinkClock in 0.885f..0.91f && (choreoVariant % 2 == 0) -> (blinkClock - 0.885f) / 0.025f
        else -> 1f
    }.coerceIn(0.06f, 1f)

    // Vocal lip-sync openness blends live vocal energy + singing mood cadence + beat
    val isSingingMood = mood == BounzyMood.SINGING_KARAOKE || mood == BounzyMood.KARAOKE_STAR ||
        mood == BounzyMood.EUROVISION_STAGE_DIVA || mood == BounzyMood.ORCHESTRA_GRAND_FINALE
    val vocalMotion = if (isSingingMood) {
        (0.42f + vocalLevel * 0.58f + abs(sin(bouncePhase * 1.5f)) * 0.22f).coerceIn(0.28f, 1f)
    } else {
        (vocalLevel * 0.78f + beatPulse * 0.28f + energy * 0.16f).coerceIn(0.08f, 1f)
    }

    // Articulated leg & sneaker swing physics
    val isCalmFeet = isSad || isSleepy || mood == BounzyMood.ROMANTIC_SWAY ||
        mood == BounzyMood.CHILL_LOFI_SIP || mood == BounzyMood.RAINY_LOFI ||
        mood == BounzyMood.COFFEE_MORNING_VIBE || mood == BounzyMood.READING_BOOK ||
        mood == BounzyMood.PIANO_VIRTUOSO || mood == BounzyMood.VIOLIN_EMOTE ||
        mood == BounzyMood.LISTENING_VIBE

    val leftLegSwingX = when {
        mood == BounzyMood.RUNNING || mood == BounzyMood.SPEED_DEMON_HYPER -> rawSin * unit * 0.115f
        mood == BounzyMood.MOONWALK_SLIDE -> rawCos * unit * 0.085f
        isHighHype || mood == BounzyMood.DANCING_GROOVE || mood == BounzyMood.DISCO_FEVER ||
            mood == BounzyMood.PARTY_SYNC_DANCE -> (if (choreoVariant % 2 == 0) rawSin else rawCos) * unit * 0.068f
        isCalmFeet -> 0f
        else -> rawSin * unit * 0.024f
    }
    val rightLegSwingX = -leftLegSwingX

    val leftFootLiftY = when {
        mood == BounzyMood.RUNNING || mood == BounzyMood.SPEED_DEMON_HYPER -> -max(0f, rawCos) * unit * 0.075f
        mood == BounzyMood.ANGRY_STOMP -> -max(0f, rawSin) * unit * 0.085f
        isHighHype -> -abs(rawSin) * unit * 0.048f
        isFloating -> swayCos * unit * 0.028f
        isCalmFeet -> 0f
        else -> -max(0f, rawSin) * unit * 0.026f
    }
    val rightFootLiftY = when {
        mood == BounzyMood.RUNNING || mood == BounzyMood.SPEED_DEMON_HYPER -> -max(0f, -rawCos) * unit * 0.075f
        mood == BounzyMood.ANGRY_STOMP -> -max(0f, -rawSin) * unit * 0.085f
        isHighHype -> -abs(rawCos) * unit * 0.048f
        isFloating -> -swayCos * unit * 0.028f
        isCalmFeet -> 0f
        else -> -max(0f, -rawSin) * unit * 0.026f
    }

    val leftFootTiltDeg = when {
        mood == BounzyMood.RUNNING || mood == BounzyMood.SPEED_DEMON_HYPER -> rawSin * 26f
        mood == BounzyMood.MOONWALK_SLIDE -> if (rawCos > 0f) -22f else 6f
        isFloating -> -14f + swaySin * 8f
        isHighHype -> rawSin * 16f
        else -> -4f + rawSin * 5f
    }
    val rightFootTiltDeg = when {
        mood == BounzyMood.RUNNING || mood == BounzyMood.SPEED_DEMON_HYPER -> -rawSin * 26f
        mood == BounzyMood.MOONWALK_SLIDE -> if (rawCos <= 0f) 22f else -6f
        isFloating -> 14f - swaySin * 8f
        isHighHype -> -rawSin * 16f
        else -> 4f - rawSin * 5f
    }

    val hasSkateboard = mood == BounzyMood.SKATEBOARD_CRUISE || mood == BounzyMood.NEON_SKATER_FLIP
    val boardFlipDeg = if (mood == BounzyMood.NEON_SKATER_FLIP) {
        sin(bouncePhase) * 18f
    } else {
        swaySin * 4f
    }

    val groundY = h * 0.875f
    val bodyW = unit * 0.54f * scaleX
    val bodyH = unit * 0.46f * scaleY
    val bodyCenter = Offset(
        x = w * 0.5f + swayX,
        y = h * 0.535f + liftY
    )
    val shadowScale = (1f - abs(liftY) / (unit * 0.24f)).coerceIn(0.42f, 1.04f)

    val choreo = BounzyV3ChoreoState(
        liftY = liftY,
        swayX = swayX,
        scaleX = scaleX,
        scaleY = scaleY,
        tiltDeg = tiltDeg,
        antennaBendX = antennaBendX,
        antennaBounceY = antennaBounceY,
        gazeX = gazeX,
        gazeY = gazeY,
        eyeOpenFactor = eyeOpenFactor,
        mouthOpenFactor = vocalMotion,
        leftLegSwingX = leftLegSwingX,
        rightLegSwingX = rightLegSwingX,
        leftFootLiftY = leftFootLiftY,
        rightFootLiftY = rightFootLiftY,
        leftFootTiltDeg = leftFootTiltDeg,
        rightFootTiltDeg = rightFootTiltDeg,
        hasSkateboard = hasSkateboard,
        boardFlipDeg = boardFlipDeg,
        shadowScale = shadowScale,
        armPose = resolveArmPose(mood),
        eyeStyle = resolveEyeStyle(mood),
        mouthStyle = resolveMouthStyle(mood),
        propKind = resolvePropKind(mood),
        headgearKind = resolveHeadgearKind(mood),
        particleKind = resolveParticleKind(mood),
        choreoVariant = choreoVariant
    )

    return BounzyV3FrameContext(
        canvasSize = canvasSize,
        unit = unit,
        strokeW = strokeW,
        rimStrokeW = rimStrokeW,
        mood = mood,
        palette = palette,
        isDarkMode = isDarkMode,
        bouncePhase = bouncePhase,
        swayPhase = swayPhase,
        spinDeg = spinDeg,
        blinkClock = blinkClock,
        particleClock = particleClock,
        shimmerClock = shimmerClock,
        beatPulse = beatPulse,
        vocalLevel = vocalLevel,
        energy = energy,
        bassEnergy = bassEnergy,
        trebleEnergy = trebleEnergy,
        choreoSeed = choreoSeed,
        bodyCenter = bodyCenter,
        bodyWidth = bodyW,
        bodyHeight = bodyH,
        groundY = groundY,
        choreo = choreo
    )
}

// =================================================================================================
// LAYER 1: Grounded Dynamic Contact Shadow & Stage Aura Backdrop
// =================================================================================================

private fun DrawScope.drawBounzyV3StageBackdrop(frame: BounzyV3FrameContext) {
    val u = frame.unit
    val cx = frame.canvasSize.width * 0.5f + frame.choreo.swayX * 0.65f
    val gy = frame.groundY
    val sScale = frame.choreo.shadowScale

    // Subtle radial stage glow on dark themes or high-energy/concert moods
    val glowAlpha = when {
        frame.mood == BounzyMood.EUROVISION_STAGE_DIVA || frame.mood == BounzyMood.FIREWORKS_FINALE ||
            frame.mood == BounzyMood.DISCO_FEVER || frame.mood == BounzyMood.RAVE_BASS_DROP ||
            frame.mood == BounzyMood.CYBER_HOLOGRAM_DANCE || frame.mood == BounzyMood.KPOP_LIGHTSTICK_WAVE ->
            0.24f + frame.beatPulse * 0.16f
        frame.isDarkMode -> 0.14f + frame.beatPulse * 0.08f
        else -> 0.08f + frame.beatPulse * 0.05f
    }

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                frame.palette.stageGlow.copy(alpha = glowAlpha),
                frame.palette.stageGlow.copy(alpha = glowAlpha * 0.32f),
                Color.Transparent
            ),
            center = Offset(frame.bodyCenter.x, frame.bodyCenter.y + u * 0.04f),
            radius = u * (0.48f + frame.beatPulse * 0.06f)
        ),
        radius = u * (0.48f + frame.beatPulse * 0.06f),
        center = Offset(frame.bodyCenter.x, frame.bodyCenter.y + u * 0.04f)
    )

    // Mood-specific floor stage plates (hologram grid, zen ripple, puddle, synthwave reflection)
    when (frame.mood) {
        BounzyMood.CYBER_HOLOGRAM_DANCE, BounzyMood.CYBER_GLITCH_PULSE, BounzyMood.SYNTHWAVE_CRUISE -> {
            val plateW = u * 0.72f * sScale
            val plateH = u * 0.13f
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF00F5FF).copy(alpha = 0.34f + frame.beatPulse * 0.18f),
                        Color(0xFFFF3CC7).copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = Offset(cx, gy),
                    radius = plateW * 0.55f
                ),
                topLeft = Offset(cx - plateW * 0.5f, gy - plateH * 0.5f),
                size = Size(plateW, plateH)
            )
            drawOval(
                color = Color(0xFF00F5FF).copy(alpha = 0.65f),
                topLeft = Offset(cx - plateW * 0.44f, gy - plateH * 0.38f),
                size = Size(plateW * 0.88f, plateH * 0.76f),
                style = Stroke(width = frame.strokeW * 0.45f)
            )
        }
        BounzyMood.FLOATING_ZEN, BounzyMood.BUBBLE_CHILL, BounzyMood.SLOWED_REVERB_FLOAT -> {
            for (ring in 0..2) {
                val p = (frame.particleClock + ring * 0.33f) % 1f
                val rw = u * (0.28f + p * 0.46f)
                val rh = u * (0.055f + p * 0.065f)
                drawOval(
                    color = frame.palette.headphoneRingGlow.copy(alpha = (1f - p) * 0.38f),
                    topLeft = Offset(cx - rw * 0.5f, gy - rh * 0.5f),
                    size = Size(rw, rh),
                    style = Stroke(width = frame.strokeW * 0.42f)
                )
            }
        }
        BounzyMood.RAINY_LOFI, BounzyMood.HEARTBROKEN_RAIN -> {
            val puddleW = u * 0.66f
            val puddleH = u * 0.105f
            drawOval(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF4BA3FF).copy(alpha = 0.18f),
                        Color(0xFF91D8FF).copy(alpha = 0.34f),
                        Color(0xFF4BA3FF).copy(alpha = 0.18f)
                    )
                ),
                topLeft = Offset(cx - puddleW * 0.5f, gy - puddleH * 0.45f),
                size = Size(puddleW, puddleH)
            )
        }
        BounzyMood.DISCO_FEVER, BounzyMood.EUROVISION_STAGE_DIVA, BounzyMood.FESTIVAL_CONFETTI_CANNON,
        BounzyMood.PARTY_SYNC_DANCE, BounzyMood.PARTY_CROWD_WAVE, BounzyMood.UPBEAT_PARTY_JUMP -> {
            val spotW = u * (0.64f + frame.beatPulse * 0.10f)
            val spotH = u * 0.12f
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        frame.palette.antennaStarCore.copy(alpha = 0.35f + frame.beatPulse * 0.18f),
                        frame.palette.headphoneRingGlow.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = Offset(cx, gy),
                    radius = spotW * 0.52f
                ),
                topLeft = Offset(cx - spotW * 0.5f, gy - spotH * 0.5f),
                size = Size(spotW, spotH)
            )
        }
        else -> Unit
    }

    // Dual-layer grounded contact shadow ellipse (shrinks & softens as BOUNZY jumps)
    val outerShadowW = u * 0.56f * sScale
    val outerShadowH = u * 0.092f * sScale
    val shadowBaseColor = if (frame.isDarkMode) Color(0xFF05070B) else Color(0xFF141720)
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                shadowBaseColor.copy(alpha = (0.34f * sScale).coerceIn(0.10f, 0.36f)),
                shadowBaseColor.copy(alpha = (0.14f * sScale).coerceIn(0.04f, 0.16f)),
                Color.Transparent
            ),
            center = Offset(cx, gy),
            radius = outerShadowW * 0.54f
        ),
        topLeft = Offset(cx - outerShadowW * 0.5f, gy - outerShadowH * 0.5f),
        size = Size(outerShadowW, outerShadowH)
    )

    val coreShadowW = u * 0.36f * sScale
    val coreShadowH = u * 0.052f * sScale
    drawOval(
        color = shadowBaseColor.copy(alpha = (0.28f * sScale).coerceIn(0.08f, 0.30f)),
        topLeft = Offset(cx - coreShadowW * 0.5f, gy - coreShadowH * 0.5f),
        size = Size(coreShadowW, coreShadowH)
    )
}

// =================================================================================================
// LAYER 2: Back-Plane Props, Halos, Rainclouds, Wings, Equalizers & Speed Trails
// =================================================================================================

private fun DrawScope.drawBounzyV3BackProps(frame: BounzyV3FrameContext) {
    val u = frame.unit
    val c = frame.bodyCenter

    when (frame.mood) {
        // Speed motion streaks behind sprinting / hyper BOUNZY
        BounzyMood.RUNNING, BounzyMood.SPEED_DEMON_HYPER, BounzyMood.ROCKET_FILE_DELIVERY -> {
            val streakCount = if (frame.mood == BounzyMood.SPEED_DEMON_HYPER) 5 else 3
            for (i in 0 until streakCount) {
                val frac = i / max(1, streakCount - 1).toFloat()
                val y = c.y - u * 0.20f + frac * u * 0.38f
                val phaseShift = sin(frame.bouncePhase + i * 1.4f) * u * 0.03f
                val len = u * (0.14f + (i % 2) * 0.08f + frame.beatPulse * 0.05f)
                val xEnd = c.x - frame.bodyWidth * 0.56f + phaseShift
                val xStart = (xEnd - len).coerceAtLeast(u * 0.03f)
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, frame.palette.headphoneRingGlow, frame.palette.antennaStarCore),
                        startX = xStart,
                        endX = xEnd
                    ),
                    start = Offset(xStart, y),
                    end = Offset(xEnd, y),
                    strokeWidth = frame.strokeW * (0.72f + (i % 2) * 0.25f),
                    cap = StrokeCap.Round
                )
            }
        }

        // Giant spinning 12" collector vinyl halo behind BOUNZY
        BounzyMood.VINYL_SPIN_HUG, BounzyMood.VINYL_RECORD_COLLECTOR, BounzyMood.VINYL_CRATE -> {
            val discCenter = Offset(c.x + u * 0.14f, c.y - u * 0.06f)
            val discR = u * 0.26f
            drawVinylDiscGraphic(
                center = discCenter,
                radius = discR,
                spinDeg = frame.spinDeg,
                labelColor = frame.palette.propPrimary,
                accentColor = frame.palette.antennaStarCore,
                stickerRim = frame.palette.stickerRim,
                inkOutline = frame.palette.inkOutline,
                strokeW = frame.strokeW * 0.72f,
                isDarkMode = frame.isDarkMode
            )
        }

        // Stage diva / Eurovision / Fireworks starburst rays halo
        BounzyMood.EUROVISION_STAGE_DIVA, BounzyMood.FIREWORKS_FINALE, BounzyMood.REPLAY_HYPE_REVEAL,
        BounzyMood.FESTIVAL_CONFETTI_CANNON -> {
            val rayCount = 12
            val outerR = u * (0.45f + frame.beatPulse * 0.05f)
            val innerR = u * 0.22f
            for (r in 0 until rayCount) {
                val angle = (r * (360f / rayCount) + frame.spinDeg * 0.35f) * (PI / 180.0)
                val isMajor = r % 2 == 0
                val pStart = Offset(c.x + cos(angle).toFloat() * innerR, c.y + sin(angle).toFloat() * innerR)
                val pEnd = Offset(
                    c.x + cos(angle).toFloat() * (if (isMajor) outerR else outerR * 0.80f),
                    c.y + sin(angle).toFloat() * (if (isMajor) outerR else outerR * 0.80f)
                )
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            (if (isMajor) frame.palette.antennaStarCore else frame.palette.headphoneRingGlow).copy(alpha = 0.55f),
                            Color.Transparent
                        ),
                        start = pStart,
                        end = pEnd
                    ),
                    start = pStart,
                    end = pEnd,
                    strokeWidth = frame.strokeW * (if (isMajor) 1.45f else 0.75f),
                    cap = StrokeCap.Round
                )
            }
        }

        // Soft floating dream cloud pillow behind & beneath BOUNZY
        BounzyMood.SLEEPY_CLOUD_DRIFT, BounzyMood.SLOWED_REVERB_FLOAT -> {
            val cloudY = c.y + frame.bodyHeight * 0.42f
            drawCloudSilhouette(
                center = Offset(c.x, cloudY),
                width = u * 0.72f,
                height = u * 0.22f,
                fillColor = if (frame.isDarkMode) Color(0xFFDDE7FF) else Color(0xFFFFFFFF),
                shadowColor = Color(0xFFB3C5F5),
                outlineColor = frame.palette.inkOutline,
                rimColor = frame.palette.stickerRim,
                strokeW = frame.strokeW * 0.75f,
                isDarkMode = frame.isDarkMode
            )
        }

        // Hovering moody raincloud overhead for Lo-Fi Rain & Heartbreak
        BounzyMood.RAINY_LOFI, BounzyMood.HEARTBROKEN_RAIN -> {
            val cloudCenter = Offset(c.x + sin(frame.swayPhase) * u * 0.03f, u * 0.145f)
            drawCloudSilhouette(
                center = cloudCenter,
                width = u * 0.54f,
                height = u * 0.18f,
                fillColor = if (frame.mood == BounzyMood.HEARTBROKEN_RAIN) Color(0xFF5D6D8C) else Color(0xFF8AA4C8),
                shadowColor = Color(0xFF3A4966),
                outlineColor = frame.palette.inkOutline,
                rimColor = frame.palette.stickerRim,
                strokeW = frame.strokeW * 0.7f,
                isDarkMode = frame.isDarkMode
            )
        }

        // Sunset beach horizon disc & ocean shimmer behind BOUNZY
        BounzyMood.SUNSET_BEACH_SWAY -> {
            val sunCenter = Offset(c.x, c.y - u * 0.08f)
            val sunR = u * 0.34f
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFFFE066), Color(0xFFFF7B54), Color(0xFFFF4D8D)),
                    startY = sunCenter.y - sunR,
                    endY = sunCenter.y + sunR
                ),
                radius = sunR,
                center = sunCenter,
                alpha = 0.42f
            )
            // Retro horizontal sun stripes
            for (s in 0..3) {
                val sy = sunCenter.y + u * (0.04f + s * 0.055f)
                drawLine(
                    color = if (frame.isDarkMode) Color(0xFF121622).copy(alpha = 0.55f) else Color.White.copy(alpha = 0.45f),
                    start = Offset(sunCenter.x - sunR * 0.85f, sy),
                    end = Offset(sunCenter.x + sunR * 0.85f, sy),
                    strokeWidth = frame.strokeW * (0.55f + s * 0.18f)
                )
            }
        }

        // Synthwave / Midnight City Pop neon grid sun & skyline bars
        BounzyMood.SYNTHWAVE_CRUISE, BounzyMood.MIDNIGHT_CITY_POP -> {
            val sunCenter = Offset(c.x, c.y - u * 0.06f)
            val sunR = u * 0.36f
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFFFE64D), Color(0xFFFF3CAC), Color(0xFF6B2CF5)),
                    startY = sunCenter.y - sunR,
                    endY = sunCenter.y + sunR
                ),
                radius = sunR,
                center = sunCenter,
                alpha = 0.38f
            )
            // Mini audio-reactive city skyline equalizer silhouettes
            val barCount = 7
            val barSpan = u * 0.68f
            val barStartX = c.x - barSpan * 0.5f
            for (b in 0 until barCount) {
                val bx = barStartX + (b / (barCount - 1f)) * barSpan
                val pulse = 0.35f + 0.65f * abs(sin(frame.bouncePhase + b * 0.9f)) * (0.6f + frame.beatPulse * 0.4f)
                val bh = u * (0.08f + pulse * 0.14f)
                drawRoundRect(
                    color = Color(0xFF00F5FF).copy(alpha = 0.28f),
                    topLeft = Offset(bx - u * 0.032f, frame.groundY - bh),
                    size = Size(u * 0.064f, bh),
                    cornerRadius = CornerRadius(u * 0.015f, u * 0.015f)
                )
            }
        }

        // Flame aura tongues behind Fire Hype / Metal / Rock
        BounzyMood.FIRE_FLAME_HYPE, BounzyMood.HEADBANG_METAL, BounzyMood.ROCK_HYPE -> {
            val flameCount = 5
            for (f in 0 until flameCount) {
                val frac = (f - 2) * 0.14f
                val flicker = sin(frame.bouncePhase * 2f + f * 1.3f) * u * 0.03f
                val base = Offset(c.x + frac * u, c.y + frame.bodyHeight * 0.25f)
                val tip = Offset(
                    c.x + frac * u * 1.35f + flicker,
                    c.y - frame.bodyHeight * (0.68f + (1f - abs(frac) * 2.2f) * 0.35f) - frame.beatPulse * u * 0.06f
                )
                val flamePath = Path().apply {
                    moveTo(base.x - u * 0.08f, base.y)
                    quadraticTo(base.x - u * 0.10f, (base.y + tip.y) * 0.5f, tip.x, tip.y)
                    quadraticTo(base.x + u * 0.10f, (base.y + tip.y) * 0.5f, base.x + u * 0.08f, base.y)
                    close()
                }
                drawPath(
                    path = flamePath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFFFEE58).copy(alpha = 0.68f),
                            Color(0xFFFF6D00).copy(alpha = 0.58f),
                            Color(0xFFFF1744).copy(alpha = 0.24f)
                        ),
                        startY = tip.y,
                        endY = base.y
                    )
                )
            }
        }

        // Disco mirror ball hanging above BOUNZY with rotating facet sparkles
        BounzyMood.DISCO_FEVER -> {
            val ballCenter = Offset(c.x + u * 0.24f, u * 0.15f)
            val ballR = u * 0.085f
            drawLine(
                color = frame.palette.stickerRim.copy(alpha = 0.7f),
                start = Offset(ballCenter.x, 0f),
                end = Offset(ballCenter.x, ballCenter.y - ballR),
                strokeWidth = frame.strokeW * 0.5f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, Color(0xFFB8C6E0), Color(0xFF566380)),
                    center = Offset(ballCenter.x - ballR * 0.3f, ballCenter.y - ballR * 0.3f),
                    radius = ballR * 1.4f
                ),
                radius = ballR,
                center = ballCenter
            )
            drawCircle(
                color = frame.palette.inkOutline,
                radius = ballR,
                center = ballCenter,
                style = Stroke(width = frame.strokeW * 0.55f)
            )
            // Disco grid facets
            drawLine(
                color = Color.White.copy(alpha = 0.65f),
                start = Offset(ballCenter.x - ballR * 0.88f, ballCenter.y),
                end = Offset(ballCenter.x + ballR * 0.88f, ballCenter.y),
                strokeWidth = frame.strokeW * 0.3f
            )
            drawLine(
                color = Color.White.copy(alpha = 0.65f),
                start = Offset(ballCenter.x, ballCenter.y - ballR * 0.88f),
                end = Offset(ballCenter.x, ballCenter.y + ballR * 0.88f),
                strokeWidth = frame.strokeW * 0.3f
            )
            // Sparkling light beams from disco ball
            for (b in 0..3) {
                val ang = (frame.spinDeg * 0.7f + b * 90f) * (PI / 180.0)
                val endP = Offset(
                    ballCenter.x + cos(ang).toFloat() * u * 0.22f,
                    ballCenter.y + sin(ang).toFloat() * u * 0.22f
                )
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.White.copy(alpha = 0.62f), Color.Transparent),
                        start = ballCenter,
                        end = endP
                    ),
                    start = ballCenter,
                    end = endP,
                    strokeWidth = frame.strokeW * 0.55f,
                    cap = StrokeCap.Round
                )
            }
        }

        // Concert equalizer pulse rings behind Boombox / Bass Drop / Sync Dance
        BounzyMood.RAVE_BASS_DROP, BounzyMood.BEATBOX_BOOMBOX, BounzyMood.PARTY_SYNC_DANCE,
        BounzyMood.PARTY_JAM_HOST -> {
            for (ring in 0..2) {
                val p = (frame.particleClock + ring * 0.33f) % 1f
                val rad = u * (0.24f + p * 0.28f + frame.beatPulse * 0.04f)
                drawCircle(
                    color = (if (ring % 2 == 0) frame.palette.headphoneRingGlow else frame.palette.antennaStarCore)
                        .copy(alpha = (1f - p) * 0.42f),
                    radius = rad,
                    center = c,
                    style = Stroke(width = frame.strokeW * (0.75f - p * 0.35f))
                )
            }
        }

        // Cyber Hologram rotating dual tech ring
        BounzyMood.CYBER_HOLOGRAM_DANCE, BounzyMood.CYBER_GLITCH_PULSE -> {
            val ringR = u * 0.37f
            rotate(degrees = frame.spinDeg * 0.5f, pivot = c) {
                drawArc(
                    color = Color(0xFF00F5FF).copy(alpha = 0.58f),
                    startAngle = 0f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(c.x - ringR, c.y - ringR),
                    size = Size(ringR * 2f, ringR * 2f),
                    style = Stroke(width = frame.strokeW * 0.6f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = Color(0xFFFF3CC7).copy(alpha = 0.58f),
                    startAngle = 180f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(c.x - ringR, c.y - ringR),
                    size = Size(ringR * 2f, ringR * 2f),
                    style = Stroke(width = frame.strokeW * 0.6f, cap = StrokeCap.Round)
                )
            }
        }

        // Broadcast / Cast Beam concentric directional sonar arcs
        BounzyMood.CAST_BEAM, BounzyMood.BEAM_THROW_SEND, BounzyMood.BEAM_CATCH_DROP, BounzyMood.RADIO_TUNER -> {
            val origin = Offset(c.x + u * 0.20f, c.y - u * 0.14f)
            for (k in 0..2) {
                val p = (frame.particleClock + k * 0.33f) % 1f
                val r = u * (0.08f + p * 0.24f)
                drawArc(
                    color = frame.palette.headphoneRingGlow.copy(alpha = (1f - p) * 0.72f),
                    startAngle = -55f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(origin.x - r, origin.y - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = frame.strokeW * 0.68f, cap = StrokeCap.Round)
                )
            }
        }

        // Warm glowing campfire aura behind acoustic strum
        BounzyMood.ACOUSTIC_CAMPFIRE_STRUM -> {
            val fireCenter = Offset(c.x, frame.groundY - u * 0.04f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFA938).copy(alpha = 0.38f + sin(frame.bouncePhase * 2f) * 0.08f),
                        Color(0xFFFF5E2B).copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = fireCenter,
                    radius = u * 0.40f
                ),
                radius = u * 0.40f,
                center = fireCenter
            )
        }

        else -> Unit
    }
}

// =================================================================================================
// LAYER 3: Articulated Studio Sneakers, Bouncy Legs & Optional Skateboard Deck
// =================================================================================================

private fun DrawScope.drawBounzyV3LegsAndSneakers(frame: BounzyV3FrameContext) {
    val u = frame.unit
    val c = frame.bodyCenter
    val ch = frame.choreo

    val hipY = c.y + frame.bodyHeight * 0.40f
    val baseFootY = (frame.groundY - u * 0.032f).coerceAtLeast(hipY + u * 0.10f)

    val leftHip = Offset(c.x - frame.bodyWidth * 0.21f, hipY)
    val rightHip = Offset(c.x + frame.bodyWidth * 0.21f, hipY)

    val isFloating = frame.mood == BounzyMood.FLOATING_ZEN || frame.mood == BounzyMood.ASTRONAUT_ZERO_G ||
        frame.mood == BounzyMood.SLOWED_REVERB_FLOAT || frame.mood == BounzyMood.SLEEPY_CLOUD_DRIFT

    val effectiveFootY = if (isFloating) {
        hipY + u * 0.145f
    } else if (ch.hasSkateboard) {
        baseFootY - u * 0.068f
    } else {
        baseFootY
    }

    val leftFoot = Offset(
        x = c.x - frame.bodyWidth * 0.23f + ch.leftLegSwingX,
        y = effectiveFootY + ch.leftFootLiftY
    )
    val rightFoot = Offset(
        x = c.x + frame.bodyWidth * 0.23f + ch.rightLegSwingX,
        y = effectiveFootY + ch.rightFootLiftY
    )

    // Optional skateboard deck beneath sneakers
    if (ch.hasSkateboard) {
        drawBounzyV3Skateboard(
            frame = frame,
            center = Offset((leftFoot.x + rightFoot.x) * 0.5f, effectiveFootY + u * 0.055f),
            tiltDeg = ch.boardFlipDeg
        )
    }

    // Draw articulated curved legs (with die-cut sticker rim on dark mode)
    drawArticulatedLimbSegment(
        start = leftHip,
        control = Offset((leftHip.x + leftFoot.x) * 0.5f - u * 0.025f, (leftHip.y + leftFoot.y) * 0.5f),
        end = Offset(leftFoot.x, leftFoot.y - u * 0.022f),
        strokeW = frame.strokeW * 1.42f,
        rimStrokeW = frame.strokeW * 2.15f,
        fillColor = frame.palette.inkOutline,
        rimColor = frame.palette.stickerRim,
        isDarkMode = frame.isDarkMode
    )
    drawArticulatedLimbSegment(
        start = rightHip,
        control = Offset((rightHip.x + rightFoot.x) * 0.5f + u * 0.025f, (rightHip.y + rightFoot.y) * 0.5f),
        end = Offset(rightFoot.x, rightFoot.y - u * 0.022f),
        strokeW = frame.strokeW * 1.42f,
        rimStrokeW = frame.strokeW * 2.15f,
        fillColor = frame.palette.inkOutline,
        rimColor = frame.palette.stickerRim,
        isDarkMode = frame.isDarkMode
    )

    // Designer studio sneakers (left faces slightly left, right faces slightly right)
    drawBounzyV3StudioSneaker(
        frame = frame,
        ankleCenter = leftFoot,
        facingRight = frame.mood == BounzyMood.RUNNING || frame.mood == BounzyMood.SPEED_DEMON_HYPER,
        tiltDeg = ch.leftFootTiltDeg
    )
    drawBounzyV3StudioSneaker(
        frame = frame,
        ankleCenter = rightFoot,
        facingRight = true,
        tiltDeg = ch.rightFootTiltDeg
    )
}

private fun DrawScope.drawBounzyV3StudioSneaker(
    frame: BounzyV3FrameContext,
    ankleCenter: Offset,
    facingRight: Boolean,
    tiltDeg: Float
) {
    val u = frame.unit
    val dir = if (facingRight) 1f else -1f
    val shoeW = u * 0.145f
    val shoeH = u * 0.072f
    val sw = frame.strokeW * 0.72f

    withTransform({
        rotate(degrees = tiltDeg, pivot = ankleCenter)
    }) {
        val leftX = ankleCenter.x - shoeW * (if (facingRight) 0.34f else 0.66f)
        val topY = ankleCenter.y - shoeH * 0.45f
        val soleTopY = topY + shoeH * 0.62f

        val sneakerPath = Path().apply {
            if (facingRight) {
                moveTo(leftX + shoeW * 0.10f, topY + shoeH * 0.18f)
                cubicTo(
                    leftX + shoeW * 0.25f, topY - shoeH * 0.08f,
                    leftX + shoeW * 0.62f, topY + shoeH * 0.02f,
                    leftX + shoeW * 0.94f, topY + shoeH * 0.44f
                )
                cubicTo(
                    leftX + shoeW * 1.04f, topY + shoeH * 0.62f,
                    leftX + shoeW * 0.98f, topY + shoeH * 0.98f,
                    leftX + shoeW * 0.80f, topY + shoeH
                )
                lineTo(leftX + shoeW * 0.14f, topY + shoeH)
                cubicTo(
                    leftX - shoeW * 0.02f, topY + shoeH * 0.96f,
                    leftX - shoeW * 0.02f, topY + shoeH * 0.38f,
                    leftX + shoeW * 0.10f, topY + shoeH * 0.18f
                )
            } else {
                moveTo(leftX + shoeW * 0.90f, topY + shoeH * 0.18f)
                cubicTo(
                    leftX + shoeW * 0.75f, topY - shoeH * 0.08f,
                    leftX + shoeW * 0.38f, topY + shoeH * 0.02f,
                    leftX + shoeW * 0.06f, topY + shoeH * 0.44f
                )
                cubicTo(
                    leftX - shoeW * 0.04f, topY + shoeH * 0.62f,
                    leftX + shoeW * 0.02f, topY + shoeH * 0.98f,
                    leftX + shoeW * 0.20f, topY + shoeH
                )
                lineTo(leftX + shoeW * 0.86f, topY + shoeH)
                cubicTo(
                    leftX + shoeW * 1.02f, topY + shoeH * 0.96f,
                    leftX + shoeW * 1.02f, topY + shoeH * 0.38f,
                    leftX + shoeW * 0.90f, topY + shoeH * 0.18f
                )
            }
            close()
        }

        // Die-cut sticker rim on dark stages
        if (frame.isDarkMode) {
            drawPath(
                path = sneakerPath,
                color = frame.palette.stickerRim,
                style = Stroke(width = sw * 2.15f, join = StrokeJoin.Round, cap = StrokeCap.Round)
            )
        }

        // Main sneaker upper gradient fill
        drawPath(
            path = sneakerPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    brightenColor(frame.palette.sneakerUpper, 0.16f),
                    frame.palette.sneakerUpper,
                    darkenColor(frame.palette.sneakerUpper, 0.18f)
                ),
                startY = topY,
                endY = topY + shoeH
            )
        )

        // Chunky crisp white midsole band clipped nicely inside bottom
        val solePath = Path().apply {
            addRoundRect(
                RoundRect(
                    left = leftX + shoeW * 0.03f,
                    top = soleTopY,
                    right = leftX + shoeW * 0.97f,
                    bottom = topY + shoeH,
                    cornerRadius = CornerRadius(shoeH * 0.32f, shoeH * 0.32f)
                )
            )
        }
        drawPath(path = solePath, color = frame.palette.sneakerSole)

        // Contrast midsole accent stripe
        drawLine(
            color = frame.palette.sneakerTrim,
            start = Offset(leftX + shoeW * 0.14f, soleTopY + shoeH * 0.16f),
            end = Offset(leftX + shoeW * 0.86f, soleTopY + shoeH * 0.16f),
            strokeWidth = sw * 0.55f,
            cap = StrokeCap.Round
        )

        // Toe cap specular gloss dot
        val toeHighlightX = if (facingRight) leftX + shoeW * 0.74f else leftX + shoeW * 0.26f
        drawCircle(
            color = Color.White.copy(alpha = 0.72f),
            radius = shoeH * 0.12f,
            center = Offset(toeHighlightX, topY + shoeH * 0.38f)
        )

        // Twin mini lace bars
        val laceBaseX = ankleCenter.x + dir * shoeW * 0.12f
        for (l in 0..1) {
            val ly = topY + shoeH * (0.24f + l * 0.15f)
            drawLine(
                color = Color.White,
                start = Offset(laceBaseX - dir * shoeW * 0.06f, ly),
                end = Offset(laceBaseX + dir * shoeW * 0.10f, ly + shoeH * 0.05f),
                strokeWidth = sw * 0.52f,
                cap = StrokeCap.Round
            )
        }

        // Crisp ink outline
        drawPath(
            path = sneakerPath,
            color = frame.palette.inkOutline,
            style = Stroke(width = sw, join = StrokeJoin.Round, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawBounzyV3Skateboard(
    frame: BounzyV3FrameContext,
    center: Offset,
    tiltDeg: Float
) {
    val u = frame.unit
    val deckW = u * 0.46f
    val deckH = u * 0.048f
    val sw = frame.strokeW * 0.70f

    withTransform({
        rotate(degrees = tiltDeg, pivot = center)
    }) {
        // Wheels underneath trucks
        val wheelR = u * 0.032f
        val leftWheel = Offset(center.x - deckW * 0.28f, center.y + deckH * 0.95f)
        val rightWheel = Offset(center.x + deckW * 0.28f, center.y + deckH * 0.95f)

        for (wPos in listOf(leftWheel, rightWheel)) {
            if (frame.isDarkMode) {
                drawCircle(color = frame.palette.stickerRim, radius = wheelR + sw * 0.8f, center = wPos)
            }
            drawCircle(color = frame.palette.antennaStarCore, radius = wheelR, center = wPos)
            drawCircle(color = frame.palette.inkOutline, radius = wheelR, center = wPos, style = Stroke(width = sw * 0.85f))
            // Spinning hub spoke
            val ang = frame.spinDeg * (PI / 180.0)
            drawCircle(
                color = frame.palette.inkOutline,
                radius = wheelR * 0.32f,
                center = Offset(wPos.x + cos(ang).toFloat() * wheelR * 0.22f, wPos.y + sin(ang).toFloat() * wheelR * 0.22f)
            )
        }

        // Curved nose & tail skateboard deck path
        val deckPath = Path().apply {
            moveTo(center.x - deckW * 0.50f, center.y - deckH * 0.42f)
            quadraticTo(center.x - deckW * 0.36f, center.y + deckH * 0.12f, center.x - deckW * 0.22f, center.y + deckH * 0.12f)
            lineTo(center.x + deckW * 0.22f, center.y + deckH * 0.12f)
            quadraticTo(center.x + deckW * 0.36f, center.y + deckH * 0.12f, center.x + deckW * 0.50f, center.y - deckH * 0.42f)
            lineTo(center.x + deckW * 0.47f, center.y + deckH * 0.30f)
            quadraticTo(center.x + deckW * 0.34f, center.y + deckH * 0.72f, center.x + deckW * 0.20f, center.y + deckH * 0.72f)
            lineTo(center.x - deckW * 0.20f, center.y + deckH * 0.72f)
            quadraticTo(center.x - deckW * 0.34f, center.y + deckH * 0.72f, center.x - deckW * 0.47f, center.y + deckH * 0.30f)
            close()
        }
        if (frame.isDarkMode) {
            drawPath(deckPath, frame.palette.stickerRim, style = Stroke(width = sw * 2.1f, join = StrokeJoin.Round))
        }
        drawPath(
            path = deckPath,
            brush = Brush.horizontalGradient(
                colors = listOf(frame.palette.headphoneRingGlow, frame.palette.propPrimary, frame.palette.antennaStarCore),
                startX = center.x - deckW * 0.5f,
                endX = center.x + deckW * 0.5f
            )
        )
        drawPath(deckPath, frame.palette.inkOutline, style = Stroke(width = sw, join = StrokeJoin.Round))
    }
}

// =================================================================================================
// LAYER 4: Sculpted Rounded Squircle-Plush Acoustic Body Chassis
// =================================================================================================

private fun buildSculptedBounzyBodyPath(center: Offset, width: Float, height: Float): Path {
    val hw = width * 0.5f
    val hh = height * 0.5f
    val cx = center.x
    val cy = center.y

    // Warm plush designer-toy silhouette: gently crowned top, fuller cuddly lower cheeks, soft chubby base
    return Path().apply {
        moveTo(cx, cy - hh)
        // Top-right crown to upper-right temple
        cubicTo(
            cx + hw * 0.58f, cy - hh,
            cx + hw * 0.94f, cy - hh * 0.72f,
            cx + hw * 0.97f, cy - hh * 0.16f
        )
        // Right plush cheek bulge down to lower-right corner
        cubicTo(
            cx + hw * 1.03f, cy + hh * 0.44f,
            cx + hw * 0.86f, cy + hh * 0.96f,
            cx + hw * 0.34f, cy + hh * 1.00f
        )
        // Soft rounded belly bottom
        cubicTo(
            cx + hw * 0.14f, cy + hh * 1.02f,
            cx - hw * 0.14f, cy + hh * 1.02f,
            cx - hw * 0.34f, cy + hh * 1.00f
        )
        // Lower-left corner up across left plush cheek
        cubicTo(
            cx - hw * 0.86f, cy + hh * 0.96f,
            cx - hw * 1.03f, cy + hh * 0.44f,
            cx - hw * 0.97f, cy - hh * 0.16f
        )
        // Upper-left temple back to crown
        cubicTo(
            cx - hw * 0.94f, cy - hh * 0.72f,
            cx - hw * 0.58f, cy - hh,
            cx, cy - hh
        )
        close()
    }
}

private fun DrawScope.drawBounzyV3BodyChassis(frame: BounzyV3FrameContext) {
    val c = frame.bodyCenter
    val bw = frame.bodyWidth
    val bh = frame.bodyHeight
    val u = frame.unit
    val pal = frame.palette

    val bodyPath = buildSculptedBounzyBodyPath(c, bw, bh)

    // 1. Crisp die-cut sticker rim halo on dark themes so BOUNZY pops off every dark stage
    if (frame.isDarkMode) {
        drawPath(
            path = bodyPath,
            color = pal.stickerRim,
            style = Stroke(width = frame.rimStrokeW * 1.25f, join = StrokeJoin.Round, cap = StrokeCap.Round)
        )
    }

    // 2. Multi-stop radial 3D studio volume shading (top-left key light -> rich midtone -> warm lower shadow)
    drawPath(
        path = bodyPath,
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.00f to pal.bodyHighlight,
                0.38f to pal.bodyBase,
                0.82f to lerp(pal.bodyBase, pal.bodyShadow, 0.55f),
                1.00f to pal.bodyShadow
            ),
            center = Offset(c.x - bw * 0.22f, c.y - bh * 0.28f),
            radius = max(bw, bh) * 0.92f
        )
    )

    // 3. Soft velvet belly highlight cushion (subtle plush tactile warmth)
    val bellyW = bw * 0.56f
    val bellyH = bh * 0.34f
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                pal.bellyVelvet.copy(alpha = 0.42f),
                pal.bellyVelvet.copy(alpha = 0.14f),
                Color.Transparent
            ),
            center = Offset(c.x, c.y + bh * 0.26f),
            radius = bellyW * 0.56f
        ),
        topLeft = Offset(c.x - bellyW * 0.5f, c.y + bh * 0.10f),
        size = Size(bellyW, bellyH)
    )

    // 4. Top-left studio key-light glossy specular crescent + secondary catch dot
    val specPath = Path().apply {
        moveTo(c.x - bw * 0.34f, c.y - bh * 0.28f)
        cubicTo(
            c.x - bw * 0.32f, c.y - bh * 0.42f,
            c.x - bw * 0.15f, c.y - bh * 0.46f,
            c.x - bw * 0.04f, c.y - bh * 0.42f
        )
        cubicTo(
            c.x - bw * 0.14f, c.y - bh * 0.39f,
            c.x - bw * 0.24f, c.y - bh * 0.34f,
            c.x - bw * 0.34f, c.y - bh * 0.28f
        )
        close()
    }
    drawPath(path = specPath, color = Color.White.copy(alpha = 0.46f))
    drawCircle(
        color = Color.White.copy(alpha = 0.52f),
        radius = u * 0.015f,
        center = Offset(c.x + bw * 0.06f, c.y - bh * 0.40f)
    )

    // 5. Bottom-right ambient studio bounce light rim arc
    drawArc(
        color = pal.rimLightBounce.copy(alpha = 0.34f + frame.beatPulse * 0.16f),
        startAngle = 14f,
        sweepAngle = 68f,
        useCenter = false,
        topLeft = Offset(c.x - bw * 0.44f, c.y - bh * 0.43f),
        size = Size(bw * 0.88f, bh * 0.86f),
        style = Stroke(width = frame.strokeW * 0.95f, cap = StrokeCap.Round)
    )

    // 6. Subtle tactile acoustic micro-dimples on lower cheek corners (studio speaker toy DNA)
    val dimpleColor = pal.bodyShadow.copy(alpha = 0.34f)
    for (side in listOf(-1f, 1f)) {
        for (dot in 0..2) {
            val dx = c.x + side * bw * (0.35f + (dot % 2) * 0.045f)
            val dy = c.y + bh * (0.24f + dot * 0.055f)
            drawCircle(color = dimpleColor, radius = u * 0.0075f, center = Offset(dx, dy))
        }
    }

    // 7. Subtle holographic glitch horizontal slice accents on cyber moods
    if (frame.mood == BounzyMood.CYBER_GLITCH_PULSE || frame.mood == BounzyMood.CYBER_HOLOGRAM_DANCE) {
        val sliceY = c.y - bh * 0.20f + frame.shimmerClock * bh * 0.55f
        drawLine(
            color = Color(0xFF00F5FF).copy(alpha = 0.55f),
            start = Offset(c.x - bw * 0.42f, sliceY),
            end = Offset(c.x + bw * 0.42f, sliceY),
            strokeWidth = frame.strokeW * 0.45f
        )
    }

    // 8. Bold crisp ink contour
    drawPath(
        path = bodyPath,
        color = pal.inkOutline,
        style = Stroke(width = frame.strokeW * 1.05f, join = StrokeJoin.Round, cap = StrokeCap.Round)
    )
}

// =================================================================================================
// LAYER 5: Spring-Bending Beat Antenna + Glowing 4-Point Musical Star Crest
// =================================================================================================

private fun DrawScope.drawBounzyV3AntennaCrest(frame: BounzyV3FrameContext) {
    val c = frame.bodyCenter
    val bh = frame.bodyHeight
    val u = frame.unit
    val pal = frame.palette
    val ch = frame.choreo

    val base = Offset(c.x, c.y - bh * 0.52f)
    val stemHeight = u * 0.165f + ch.antennaBounceY
    val tip = Offset(
        x = base.x + ch.antennaBendX,
        y = base.y - stemHeight
    )
    val ctrl1 = Offset(base.x + ch.antennaBendX * 0.16f, base.y - stemHeight * 0.45f)
    val ctrl2 = Offset(base.x + ch.antennaBendX * 0.85f, base.y - stemHeight * 0.78f)

    val stemPath = Path().apply {
        moveTo(base.x, base.y)
        cubicTo(ctrl1.x, ctrl1.y, ctrl2.x, ctrl2.y, tip.x, tip.y)
    }

    // Mounting grommet base collar
    val collarW = u * 0.088f
    val collarH = u * 0.036f
    if (frame.isDarkMode) {
        drawRoundRect(
            color = pal.stickerRim,
            topLeft = Offset(base.x - collarW * 0.5f - frame.strokeW * 0.55f, base.y - collarH * 0.5f - frame.strokeW * 0.55f),
            size = Size(collarW + frame.strokeW * 1.1f, collarH + frame.strokeW * 1.1f),
            cornerRadius = CornerRadius(collarH * 0.6f, collarH * 0.6f)
        )
    }
    drawRoundRect(
        color = pal.headphoneShell,
        topLeft = Offset(base.x - collarW * 0.5f, base.y - collarH * 0.5f),
        size = Size(collarW, collarH),
        cornerRadius = CornerRadius(collarH * 0.5f, collarH * 0.5f)
    )
    drawRoundRect(
        color = pal.inkOutline,
        topLeft = Offset(base.x - collarW * 0.5f, base.y - collarH * 0.5f),
        size = Size(collarW, collarH),
        cornerRadius = CornerRadius(collarH * 0.5f, collarH * 0.5f),
        style = Stroke(width = frame.strokeW * 0.72f)
    )

    // Spring-bending stem with die-cut rim
    if (frame.isDarkMode) {
        drawPath(
            path = stemPath,
            color = pal.stickerRim,
            style = Stroke(width = frame.strokeW * 1.95f, cap = StrokeCap.Round)
        )
    }
    drawPath(
        path = stemPath,
        color = pal.inkOutline,
        style = Stroke(width = frame.strokeW * 1.10f, cap = StrokeCap.Round)
    )
    // Metallic highlight stripe along spring stem
    drawPath(
        path = stemPath,
        color = pal.headphoneShellLight.copy(alpha = 0.75f),
        style = Stroke(width = frame.strokeW * 0.35f, cap = StrokeCap.Round)
    )

    // Mini spring coil ticks along stem
    for (k in 1..2) {
        val t = k * 0.33f
        val mx = base.x + ch.antennaBendX * t * t
        val my = base.y - stemHeight * t
        drawLine(
            color = pal.antennaStarCore.copy(alpha = 0.85f),
            start = Offset(mx - u * 0.018f, my),
            end = Offset(mx + u * 0.018f, my),
            strokeWidth = frame.strokeW * 0.45f,
            cap = StrokeCap.Round
        )
    }

    // Glowing 4-point musical star crest at the tip
    val beatBoost = 1f + frame.beatPulse * 0.28f + frame.energy * 0.12f
    val starOuterR = u * 0.072f * beatBoost
    val starInnerR = starOuterR * 0.38f

    // Radial beat bloom behind star
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                pal.antennaStarGlow.copy(alpha = 0.62f + frame.beatPulse * 0.28f),
                pal.antennaStarCore.copy(alpha = 0.22f),
                Color.Transparent
            ),
            center = tip,
            radius = starOuterR * 1.95f
        ),
        radius = starOuterR * 1.95f,
        center = tip
    )

    val starRot = sin(frame.bouncePhase) * 14f + (if (frame.beatPulse > 0.35f) frame.beatPulse * 18f else 0f)
    rotate(degrees = starRot, pivot = tip) {
        drawFourPointStar(
            center = tip,
            outerRadius = starOuterR,
            innerRadius = starInnerR,
            fillBrush = Brush.radialGradient(
                colors = listOf(Color.White, pal.antennaStarGlow, pal.antennaStarCore),
                center = Offset(tip.x - starOuterR * 0.18f, tip.y - starOuterR * 0.18f),
                radius = starOuterR * 1.15f
            ),
            outlineColor = pal.inkOutline,
            rimColor = pal.stickerRim,
            strokeW = frame.strokeW * 0.68f,
            isDarkMode = frame.isDarkMode
        )
    }

    // Micro-sparkles orbiting the star during hype/celebration/stage moods
    val emitSparkles = frame.energy > 0.52f || frame.beatPulse > 0.28f ||
        frame.mood == BounzyMood.CELEBRATE || frame.mood == BounzyMood.EXCITED_JUMP ||
        frame.mood == BounzyMood.FIREWORKS_FINALE || frame.mood == BounzyMood.EUROVISION_STAGE_DIVA ||
        frame.mood == BounzyMood.KPOP_LIGHTSTICK_WAVE || frame.mood == BounzyMood.KARAOKE_STAR ||
        frame.mood == BounzyMood.UPBEAT_PARTY_JUMP || frame.mood == BounzyMood.REPLAY_HYPE_REVEAL

    if (emitSparkles) {
        for (s in 0..2) {
            val ang = (frame.spinDeg * 1.4f + s * 120f) * (PI / 180.0)
            val dist = starOuterR * (1.28f + 0.25f * sin(frame.bouncePhase + s))
            val sp = Offset(tip.x + cos(ang).toFloat() * dist, tip.y + sin(ang).toFloat() * dist)
            drawFourPointStar(
                center = sp,
                outerRadius = u * 0.022f,
                innerRadius = u * 0.008f,
                fillBrush = Brush.radialGradient(listOf(Color.White, pal.headphoneRingGlow)),
                outlineColor = Color.Transparent,
                rimColor = Color.Transparent,
                strokeW = 0f,
                isDarkMode = false
            )
        }
    }
}

// =================================================================================================
// LAYER 6: Signature Articulated Over-Ear Studio Headphones + Mood Headgear Overlays
// =================================================================================================

private fun DrawScope.drawBounzyV3HeadphoneBandBack(frame: BounzyV3FrameContext) {
    val c = frame.bodyCenter
    val bw = frame.bodyWidth
    val bh = frame.bodyHeight
    val u = frame.unit
    val pal = frame.palette

    val bandW = bw * 1.14f
    val bandH = bh * 1.06f
    val bandTopLeft = Offset(c.x - bandW * 0.5f, c.y - bh * 0.62f)
    val bandSize = Size(bandW, bandH)
    val bandThickness = u * 0.068f

    // Outer die-cut sticker halo behind metallic arch
    if (frame.isDarkMode) {
        drawArc(
            color = pal.stickerRim,
            startAngle = 192f,
            sweepAngle = 156f,
            useCenter = false,
            topLeft = bandTopLeft,
            size = bandSize,
            style = Stroke(width = bandThickness + frame.strokeW * 2.1f, cap = StrokeCap.Round)
        )
    }

    // Dark ink contour outer arch
    drawArc(
        color = pal.inkOutline,
        startAngle = 192f,
        sweepAngle = 156f,
        useCenter = false,
        topLeft = bandTopLeft,
        size = bandSize,
        style = Stroke(width = bandThickness + frame.strokeW * 0.9f, cap = StrokeCap.Round)
    )

    // Brushed metallic studio arch body
    drawArc(
        brush = Brush.horizontalGradient(
            colors = listOf(pal.headphoneShell, pal.headphoneShellLight, pal.headphoneShell),
            startX = bandTopLeft.x,
            endX = bandTopLeft.x + bandW
        ),
        startAngle = 194f,
        sweepAngle = 152f,
        useCenter = false,
        topLeft = bandTopLeft,
        size = bandSize,
        style = Stroke(width = bandThickness * 0.78f, cap = StrokeCap.Round)
    )

    // Cushioned plush top headband pad (center crown segment)
    drawArc(
        color = pal.headphoneRingGlow.copy(alpha = 0.85f),
        startAngle = 240f,
        sweepAngle = 60f,
        useCenter = false,
        topLeft = Offset(bandTopLeft.x + u * 0.01f, bandTopLeft.y + u * 0.012f),
        size = Size(bandSize.width - u * 0.02f, bandSize.height - u * 0.02f),
        style = Stroke(width = bandThickness * 0.34f, cap = StrokeCap.Round)
    )

    // Glossy metallic specular highlight along upper-left arch
    drawArc(
        color = Color.White.copy(alpha = 0.42f),
        startAngle = 212f,
        sweepAngle = 52f,
        useCenter = false,
        topLeft = Offset(bandTopLeft.x, bandTopLeft.y - u * 0.008f),
        size = bandSize,
        style = Stroke(width = bandThickness * 0.22f, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawBounzyV3HeadphoneCupsFront(frame: BounzyV3FrameContext) {
    val c = frame.bodyCenter
    val bw = frame.bodyWidth
    val bh = frame.bodyHeight
    val u = frame.unit
    val pal = frame.palette

    val cupW = u * 0.135f
    val cupH = bh * 0.48f
    val cupY = c.y - bh * 0.03f
    val beatExpand = 1f + frame.beatPulse * 0.16f + frame.bassEnergy * 0.08f

    for (side in listOf(-1f, 1f)) {
        val cupCenter = Offset(c.x + side * (bw * 0.515f), cupY)
        val sw = frame.strokeW * 0.82f

        // 1. Acoustic bass wave ripples radiating off the ear cups on beats
        if (frame.beatPulse > 0.16f || frame.energy > 0.42f) {
            val waveAlpha = (0.28f + frame.beatPulse * 0.48f).coerceIn(0f, 0.78f)
            val arcStart = if (side < 0f) 142f else -38f
            for (r in 0..1) {
                val rr = cupH * (0.48f + r * 0.22f + frame.beatPulse * 0.14f)
                drawArc(
                    color = pal.headphoneRingGlow.copy(alpha = waveAlpha * (1f - r * 0.42f)),
                    startAngle = arcStart,
                    sweepAngle = 76f,
                    useCenter = false,
                    topLeft = Offset(cupCenter.x + side * cupW * 0.25f - rr, cupCenter.y - rr),
                    size = Size(rr * 2f, rr * 2f),
                    style = Stroke(width = frame.strokeW * 0.58f, cap = StrokeCap.Round)
                )
            }
        }

        // 2. Soft leatherette ear-cushion pad hugging the cheek
        val padW = cupW * 0.52f
        val padH = cupH * 0.90f
        val padX = cupCenter.x - side * cupW * 0.28f - padW * 0.5f
        drawRoundRect(
            color = pal.headphonePad,
            topLeft = Offset(padX, cupCenter.y - padH * 0.5f),
            size = Size(padW, padH),
            cornerRadius = CornerRadius(padW * 0.5f, padW * 0.5f)
        )

        // 3. Sculpted outer studio cup housing
        val housingLeft = cupCenter.x - cupW * 0.48f
        val housingTop = cupCenter.y - cupH * 0.5f
        val housingCorner = CornerRadius(cupW * 0.48f, cupW * 0.48f)

        if (frame.isDarkMode) {
            drawRoundRect(
                color = pal.stickerRim,
                topLeft = Offset(housingLeft - sw * 0.8f, housingTop - sw * 0.8f),
                size = Size(cupW * 0.96f + sw * 1.6f, cupH + sw * 1.6f),
                cornerRadius = CornerRadius(cupW * 0.56f, cupW * 0.56f)
            )
        }

        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(pal.headphoneShellLight, pal.headphoneShell, darkenColor(pal.headphoneShell, 0.28f)),
                startY = housingTop,
                endY = housingTop + cupH
            ),
            topLeft = Offset(housingLeft, housingTop),
            size = Size(cupW * 0.96f, cupH),
            cornerRadius = housingCorner
        )

        // 4. Glowing concentric bass-ring speaker driver on outer cup face
        val ringCenter = Offset(cupCenter.x + side * cupW * 0.06f, cupCenter.y)
        val ringRx = cupW * 0.26f * beatExpand
        val ringRy = cupH * 0.30f * beatExpand

        // Bloom glow
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    pal.headphoneRingGlow.copy(alpha = 0.55f + frame.beatPulse * 0.32f),
                    Color.Transparent
                ),
                center = ringCenter,
                radius = ringRy * 1.45f
            ),
            topLeft = Offset(ringCenter.x - ringRx * 1.6f, ringCenter.y - ringRy * 1.4f),
            size = Size(ringRx * 3.2f, ringRy * 2.8f)
        )

        // Outer neon bass ring
        drawOval(
            color = pal.headphoneRingGlow,
            topLeft = Offset(ringCenter.x - ringRx, ringCenter.y - ringRy),
            size = Size(ringRx * 2f, ringRy * 2f),
            style = Stroke(width = frame.strokeW * 0.66f)
        )

        // Inner speaker dome cap
        drawOval(
            color = brightenColor(pal.headphoneRingGlow, 0.45f),
            topLeft = Offset(ringCenter.x - ringRx * 0.46f, ringCenter.y - ringRy * 0.46f),
            size = Size(ringRx * 0.92f, ringRy * 0.92f)
        )

        // Top gloss bevel on ear cup
        drawLine(
            color = Color.White.copy(alpha = 0.48f),
            start = Offset(cupCenter.x - cupW * 0.14f, housingTop + cupH * 0.14f),
            end = Offset(cupCenter.x + cupW * 0.14f, housingTop + cupH * 0.14f),
            strokeWidth = frame.strokeW * 0.48f,
            cap = StrokeCap.Round
        )

        // Crisp ink contour around housing
        drawRoundRect(
            color = pal.inkOutline,
            topLeft = Offset(housingLeft, housingTop),
            size = Size(cupW * 0.96f, cupH),
            cornerRadius = housingCorner,
            style = Stroke(width = sw)
        )
    }
}

private fun DrawScope.drawBounzyV3HeadgearOverlay(frame: BounzyV3FrameContext) {
    val c = frame.bodyCenter
    val bw = frame.bodyWidth
    val bh = frame.bodyHeight
    val u = frame.unit
    val pal = frame.palette
    val sw = frame.strokeW * 0.72f

    when (frame.choreo.headgearKind) {
        BounzyHeadgearKind.NONE -> Unit

        BounzyHeadgearKind.GOLDEN_CROWN -> {
            val crownBaseY = c.y - bh * 0.50f
            val crownW = bw * 0.42f
            val crownH = u * 0.125f
            val crownPath = Path().apply {
                moveTo(c.x - crownW * 0.48f, crownBaseY)
                lineTo(c.x - crownW * 0.56f, crownBaseY - crownH * 0.85f)
                lineTo(c.x - crownW * 0.22f, crownBaseY - crownH * 0.42f)
                lineTo(c.x, crownBaseY - crownH * 1.05f)
                lineTo(c.x + crownW * 0.22f, crownBaseY - crownH * 0.42f)
                lineTo(c.x + crownW * 0.56f, crownBaseY - crownH * 0.85f)
                lineTo(c.x + crownW * 0.48f, crownBaseY)
                close()
            }
            if (frame.isDarkMode) {
                drawPath(crownPath, pal.stickerRim, style = Stroke(width = sw * 2.1f, join = StrokeJoin.Round))
            }
            drawPath(
                path = crownPath,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFFFF28C), Color(0xFFFFCA28), Color(0xFFE69100)),
                    startY = crownBaseY - crownH,
                    endY = crownBaseY
                )
            )
            // Crown ruby & sapphire jewels
            drawCircle(color = Color(0xFFFF2E63), radius = u * 0.017f, center = Offset(c.x, crownBaseY - crownH * 0.34f))
            drawCircle(color = Color(0xFF00E5FF), radius = u * 0.013f, center = Offset(c.x - crownW * 0.28f, crownBaseY - crownH * 0.28f))
            drawCircle(color = Color(0xFF00E5FF), radius = u * 0.013f, center = Offset(c.x + crownW * 0.28f, crownBaseY - crownH * 0.28f))
            drawPath(crownPath, pal.inkOutline, style = Stroke(width = sw, join = StrokeJoin.Round))
        }

        BounzyHeadgearKind.CAT_EARS -> {
            for (side in listOf(-1f, 1f)) {
                val earBaseX = c.x + side * bw * 0.26f
                val earBaseY = c.y - bh * 0.48f
                val earPath = Path().apply {
                    moveTo(earBaseX - side * u * 0.065f, earBaseY)
                    lineTo(earBaseX + side * u * 0.03f, earBaseY - u * 0.115f)
                    lineTo(earBaseX + side * u * 0.075f, earBaseY + u * 0.02f)
                    close()
                }
                if (frame.isDarkMode) {
                    drawPath(earPath, pal.stickerRim, style = Stroke(width = sw * 2.0f, join = StrokeJoin.Round))
                }
                drawPath(earPath, pal.headphoneShell)
                val innerEar = Path().apply {
                    moveTo(earBaseX - side * u * 0.032f, earBaseY - u * 0.006f)
                    lineTo(earBaseX + side * u * 0.024f, earBaseY - u * 0.075f)
                    lineTo(earBaseX + side * u * 0.045f, earBaseY + u * 0.008f)
                    close()
                }
                drawPath(innerEar, Color(0xFFFF9CC7))
                drawPath(earPath, pal.inkOutline, style = Stroke(width = sw, join = StrokeJoin.Round))
            }
        }

        BounzyHeadgearKind.PAINTER_BERET -> {
            val beretCenter = Offset(c.x - bw * 0.08f, c.y - bh * 0.54f)
            rotate(degrees = -14f, pivot = beretCenter) {
                val rectW = bw * 0.56f
                val rectH = u * 0.115f
                if (frame.isDarkMode) {
                    drawOval(
                        color = pal.stickerRim,
                        topLeft = Offset(beretCenter.x - rectW * 0.5f - sw, beretCenter.y - rectH * 0.5f - sw),
                        size = Size(rectW + sw * 2f, rectH + sw * 2f)
                    )
                }
                drawOval(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFFFF5E7E), Color(0xFFD62B54)),
                        startY = beretCenter.y - rectH * 0.5f,
                        endY = beretCenter.y + rectH * 0.5f
                    ),
                    topLeft = Offset(beretCenter.x - rectW * 0.5f, beretCenter.y - rectH * 0.5f),
                    size = Size(rectW, rectH)
                )
                drawOval(
                    color = pal.inkOutline,
                    topLeft = Offset(beretCenter.x - rectW * 0.5f, beretCenter.y - rectH * 0.5f),
                    size = Size(rectW, rectH),
                    style = Stroke(width = sw)
                )
                // Beret stem nub
                drawLine(
                    color = pal.inkOutline,
                    start = Offset(beretCenter.x, beretCenter.y - rectH * 0.45f),
                    end = Offset(beretCenter.x + u * 0.02f, beretCenter.y - rectH * 0.85f),
                    strokeWidth = sw * 1.15f,
                    cap = StrokeCap.Round
                )
            }
        }

        BounzyHeadgearKind.DETECTIVE_CAP -> {
            val capY = c.y - bh * 0.52f
            val capW = bw * 0.54f
            val capH = u * 0.105f
            if (frame.isDarkMode) {
                drawOval(
                    color = pal.stickerRim,
                    topLeft = Offset(c.x - capW * 0.52f - sw, capY - capH * 0.45f - sw),
                    size = Size(capW * 1.04f + sw * 2f, capH + sw * 2f)
                )
            }
            // Brim visor
            drawOval(
                color = Color(0xFF7A5638),
                topLeft = Offset(c.x - capW * 0.54f, capY - capH * 0.14f),
                size = Size(capW * 1.08f, capH * 0.46f)
            )
            // Crown dome
            drawArc(
                color = Color(0xFFA67951),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(c.x - capW * 0.42f, capY - capH * 0.72f),
                size = Size(capW * 0.84f, capH * 1.44f)
            )
            drawArc(
                color = pal.inkOutline,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(c.x - capW * 0.42f, capY - capH * 0.72f),
                size = Size(capW * 0.84f, capH * 1.44f),
                style = Stroke(width = sw)
            )
        }

        BounzyHeadgearKind.DIVA_TIARA -> {
            val tiaraY = c.y - bh * 0.48f
            val tiaraW = bw * 0.36f
            val tiaraPath = Path().apply {
                moveTo(c.x - tiaraW * 0.5f, tiaraY)
                quadraticTo(c.x - tiaraW * 0.25f, tiaraY - u * 0.075f, c.x, tiaraY - u * 0.095f)
                quadraticTo(c.x + tiaraW * 0.25f, tiaraY - u * 0.075f, c.x + tiaraW * 0.5f, tiaraY)
            }
            drawPath(
                path = tiaraPath,
                color = Color(0xFFFFF5B8),
                style = Stroke(width = sw * 1.25f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawFourPointStar(
                center = Offset(c.x, tiaraY - u * 0.095f),
                outerRadius = u * 0.036f,
                innerRadius = u * 0.014f,
                fillBrush = Brush.radialGradient(listOf(Color.White, Color(0xFFFF66C4))),
                outlineColor = pal.inkOutline,
                rimColor = pal.stickerRim,
                strokeW = sw * 0.55f,
                isDarkMode = frame.isDarkMode
            )
        }

        BounzyHeadgearKind.FESTIVAL_BANDANA -> {
            val bandY = c.y - bh * 0.33f
            val bandW = bw * 0.86f
            drawArc(
                color = pal.propPrimary,
                startAngle = 205f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(c.x - bandW * 0.5f, bandY - bh * 0.14f),
                size = Size(bandW, bh * 0.34f),
                style = Stroke(width = u * 0.042f, cap = StrokeCap.Round)
            )
            drawArc(
                color = pal.inkOutline,
                startAngle = 205f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(c.x - bandW * 0.5f, bandY - bh * 0.14f),
                size = Size(bandW, bh * 0.34f),
                style = Stroke(width = sw * 0.65f, cap = StrokeCap.Round)
            )
        }
    }
}

// =================================================================================================
// LAYER 7: Hyper-Expressive Face System (Airbrushed Cheeks, 12 Eye Renderers, Lip-Synced Mouth)
// =================================================================================================

private fun DrawScope.drawBounzyV3FaceSystem(frame: BounzyV3FrameContext) {
    drawBounzyV3Cheeks(frame)

    val c = frame.bodyCenter
    val bw = frame.bodyWidth
    val bh = frame.bodyHeight
    val eyeY = c.y - bh * 0.055f
    val eyeSpacing = bw * 0.225f
    val leftEyeCenter = Offset(c.x - eyeSpacing, eyeY)
    val rightEyeCenter = Offset(c.x + eyeSpacing, eyeY)

    when (frame.choreo.eyeStyle) {
        BounzyEyeStyle.STUDIO_GLOSSY -> drawEyesStudioGlossy(frame, leftEyeCenter, rightEyeCenter)
        BounzyEyeStyle.CRESCENT_JOY -> drawEyesCrescentJoy(frame, leftEyeCenter, rightEyeCenter)
        BounzyEyeStyle.STAR_SPARKLE -> drawEyesStarSparkle(frame, leftEyeCenter, rightEyeCenter)
        BounzyEyeStyle.HEART_LOVE -> drawEyesHeartLove(frame, leftEyeCenter, rightEyeCenter)
        BounzyEyeStyle.NEON_VISOR -> drawEyesNeonVisor(frame, leftEyeCenter, rightEyeCenter)
        BounzyEyeStyle.SLEEPY_DREAM -> drawEyesSleepyDream(frame, leftEyeCenter, rightEyeCenter)
        BounzyEyeStyle.TEAR_WELLED -> drawEyesTearWelled(frame, leftEyeCenter, rightEyeCenter)
        BounzyEyeStyle.FIERCE_HYPE -> drawEyesFierceHype(frame, leftEyeCenter, rightEyeCenter)
        BounzyEyeStyle.WINK_CHARM -> drawEyesWinkCharm(frame, leftEyeCenter, rightEyeCenter)
        BounzyEyeStyle.STUDIO_GLASSES -> drawEyesStudioGlasses(frame, leftEyeCenter, rightEyeCenter)
        BounzyEyeStyle.ZEN_PEACEFUL -> drawEyesZenPeaceful(frame, leftEyeCenter, rightEyeCenter)
        BounzyEyeStyle.SPIRAL_SPIN -> drawEyesSpiralSpin(frame, leftEyeCenter, rightEyeCenter)
    }

    drawBounzyV3Mouth(frame)
}

private fun DrawScope.drawBounzyV3Cheeks(frame: BounzyV3FrameContext) {
    val c = frame.bodyCenter
    val bw = frame.bodyWidth
    val bh = frame.bodyHeight
    val u = frame.unit
    val blush = frame.palette.cheekBlush
    val cheekY = c.y + bh * 0.095f
    val cheekRx = bw * 0.135f
    val cheekRy = bh * 0.088f
    val alphaBoost = when (frame.mood) {
        BounzyMood.HEART_EYES_LOVE, BounzyMood.ROMANTIC_SWAY, BounzyMood.CHERRY_BLOSSOM_SWAY,
        BounzyMood.SINGING_KARAOKE, BounzyMood.KARAOKE_STAR -> 0.62f
        BounzyMood.SAD_CRYING, BounzyMood.EMOTIONAL_TEARS, BounzyMood.HEARTBROKEN_RAIN -> 0.44f
        else -> 0.50f + frame.beatPulse * 0.10f
    }

    for (side in listOf(-1f, 1f)) {
        val cc = Offset(c.x + side * bw * 0.305f, cheekY)
        // Soft multi-stop airbrushed radial blush glow
        drawOval(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to blush.copy(alpha = alphaBoost),
                    0.55f to blush.copy(alpha = alphaBoost * 0.48f),
                    1.0f to Color.Transparent
                ),
                center = cc,
                radius = cheekRx * 1.12f
            ),
            topLeft = Offset(cc.x - cheekRx, cc.y - cheekRy),
            size = Size(cheekRx * 2f, cheekRy * 2f)
        )
        // Twin subtle kawaii highlight dots on blush
        drawCircle(
            color = Color.White.copy(alpha = 0.48f),
            radius = u * 0.0085f,
            center = Offset(cc.x - side * cheekRx * 0.20f, cc.y - cheekRy * 0.16f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.32f),
            radius = u * 0.0055f,
            center = Offset(cc.x + side * cheekRx * 0.18f, cc.y + cheekRy * 0.12f)
        )
    }
}

// 1. Big Glossy Designer-Toy Studio Eyes (gaze drift, natural double-blink, lash curve, dual catchlights)
private fun DrawScope.drawEyesStudioGlossy(
    frame: BounzyV3FrameContext,
    leftCenter: Offset,
    rightCenter: Offset
) {
    drawSingleStudioGlossyEye(frame, leftCenter, isLeft = true)
    drawSingleStudioGlossyEye(frame, rightCenter, isLeft = false)
}

private fun DrawScope.drawSingleStudioGlossyEye(
    frame: BounzyV3FrameContext,
    center: Offset,
    isLeft: Boolean
) {
    val u = frame.unit
    val pal = frame.palette
    val open = frame.choreo.eyeOpenFactor
    val eyeRx = u * 0.056f
    val eyeRy = u * 0.068f * open

    // When mostly closed during blink, draw a crisp happy closed lash arc
    if (open < 0.22f) {
        drawArc(
            color = pal.inkOutline,
            startAngle = 15f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(center.x - eyeRx, center.y - u * 0.025f),
            size = Size(eyeRx * 2f, u * 0.055f),
            style = Stroke(width = frame.strokeW * 1.05f, cap = StrokeCap.Round)
        )
        return
    }

    val gazeDx = frame.choreo.gazeX * eyeRx * 0.36f
    val gazeDy = frame.choreo.gazeY * eyeRy * 0.32f
    val pupilCenter = Offset(center.x + gazeDx, center.y + gazeDy)

    // Subtle soft white sclera crescent at lower edge for lively designer-toy depth
    drawOval(
        color = Color(0xFFF9FBFF),
        topLeft = Offset(center.x - eyeRx * 1.04f, center.y - eyeRy * 1.02f),
        size = Size(eyeRx * 2.08f, eyeRy * 2.04f)
    )

    // Deep glossy studio eye body with subtle iris gradient at bottom
    drawOval(
        brush = Brush.verticalGradient(
            colorStops = arrayOf(
                0.00f to Color(0xFF0E1018),
                0.56f to Color(0xFF151929),
                0.86f to pal.eyeIris,
                1.00f to brightenColor(pal.eyeIris, 0.34f)
            ),
            startY = pupilCenter.y - eyeRy * 0.94f,
            endY = pupilCenter.y + eyeRy * 0.94f
        ),
        topLeft = Offset(pupilCenter.x - eyeRx * 0.92f, pupilCenter.y - eyeRy * 0.94f),
        size = Size(eyeRx * 1.84f, eyeRy * 1.88f)
    )

    // Deep core pupil
    drawOval(
        color = Color(0xFF0B0D14),
        topLeft = Offset(pupilCenter.x - eyeRx * 0.56f, pupilCenter.y - eyeRy * 0.54f),
        size = Size(eyeRx * 1.12f, eyeRy * 1.08f)
    )

    // Primary top-left studio softbox specular catchlight
    val bigHighlight = Offset(pupilCenter.x - eyeRx * 0.34f, pupilCenter.y - eyeRy * 0.34f)
    drawOval(
        color = Color.White,
        topLeft = Offset(bigHighlight.x - eyeRx * 0.30f, bigHighlight.y - eyeRy * 0.28f),
        size = Size(eyeRx * 0.60f, eyeRy * 0.56f)
    )

    // Secondary bottom-right ambient bounce spark
    drawCircle(
        color = Color.White.copy(alpha = 0.88f),
        radius = eyeRx * 0.16f,
        center = Offset(pupilCenter.x + eyeRx * 0.36f, pupilCenter.y + eyeRy * 0.38f)
    )

    // Outer crisp eye outline + upper sculpted lash flick
    drawOval(
        color = pal.inkOutline,
        topLeft = Offset(center.x - eyeRx * 1.04f, center.y - eyeRy * 1.02f),
        size = Size(eyeRx * 2.08f, eyeRy * 2.04f),
        style = Stroke(width = frame.strokeW * 0.62f)
    )
    val lashDir = if (isLeft) -1f else 1f
    val lashPath = Path().apply {
        moveTo(center.x - lashDir * eyeRx * 0.62f, center.y - eyeRy * 0.92f)
        quadraticTo(
            center.x + lashDir * eyeRx * 0.28f,
            center.y - eyeRy * 1.18f,
            center.x + lashDir * eyeRx * 1.18f,
            center.y - eyeRy * 0.62f
        )
    }
    drawPath(
        path = lashPath,
        color = pal.inkOutline,
        style = Stroke(width = frame.strokeW * 0.85f, cap = StrokeCap.Round)
    )
}

// 2. Joyful Curved Crescent Smile-Eyes
private fun DrawScope.drawEyesCrescentJoy(
    frame: BounzyV3FrameContext,
    leftCenter: Offset,
    rightCenter: Offset
) {
    val u = frame.unit
    val pal = frame.palette
    val w = u * 0.118f
    val h = u * 0.088f
    val lift = frame.beatPulse * u * 0.010f

    for ((idx, center) in listOf(leftCenter, rightCenter).withIndex()) {
        val dir = if (idx == 0) -1f else 1f
        val cy = center.y - lift
        // Soft warm brow glow behind arc
        drawArc(
            color = pal.bodyHighlight.copy(alpha = 0.52f),
            startAngle = 198f,
            sweepAngle = 144f,
            useCenter = false,
            topLeft = Offset(center.x - w * 0.52f, cy - h * 0.36f),
            size = Size(w * 1.04f, h * 1.05f),
            style = Stroke(width = frame.strokeW * 1.65f, cap = StrokeCap.Round)
        )
        // Main expressive crescent arc
        drawArc(
            color = pal.inkOutline,
            startAngle = 196f,
            sweepAngle = 148f,
            useCenter = false,
            topLeft = Offset(center.x - w * 0.50f, cy - h * 0.42f),
            size = Size(w, h),
            style = Stroke(width = frame.strokeW * 1.28f, cap = StrokeCap.Round)
        )
        // Cute outer corner lash flick
        val corner = Offset(center.x + dir * w * 0.48f, cy + h * 0.06f)
        drawLine(
            color = pal.inkOutline,
            start = corner,
            end = Offset(corner.x + dir * u * 0.022f, corner.y - u * 0.018f),
            strokeWidth = frame.strokeW * 0.85f,
            cap = StrokeCap.Round
        )
    }
}

// 3. Sparkling 4-Point Musical Star Eyes
private fun DrawScope.drawEyesStarSparkle(
    frame: BounzyV3FrameContext,
    leftCenter: Offset,
    rightCenter: Offset
) {
    val u = frame.unit
    val pal = frame.palette
    val pulse = 1f + frame.beatPulse * 0.22f + abs(sin(frame.bouncePhase)) * 0.08f
    val outerR = u * 0.072f * pulse
    val innerR = outerR * 0.38f

    for ((idx, center) in listOf(leftCenter, rightCenter).withIndex()) {
        val rot = (if (idx == 0) 1f else -1f) * sin(frame.bouncePhase) * 16f
        // Warm glow halo behind star eye
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(pal.antennaStarGlow.copy(alpha = 0.55f), Color.Transparent),
                center = center,
                radius = outerR * 1.45f
            ),
            radius = outerR * 1.45f,
            center = center
        )
        rotate(degrees = rot, pivot = center) {
            drawFourPointStar(
                center = center,
                outerRadius = outerR,
                innerRadius = innerR,
                fillBrush = Brush.radialGradient(
                    colors = listOf(Color.White, Color(0xFFFFF49C), Color(0xFFFFC107)),
                    center = center,
                    radius = outerR
                ),
                outlineColor = pal.inkOutline,
                rimColor = Color.Transparent,
                strokeW = frame.strokeW * 0.72f,
                isDarkMode = false
            )
        }
        // Tiny orbiting twinkle dot
        drawCircle(
            color = Color.White,
            radius = u * 0.011f,
            center = Offset(center.x - outerR * 0.42f, center.y - outerR * 0.42f)
        )
    }
}

// 4. Glossy Pulsing Sculpted Heart-Eyes
private fun DrawScope.drawEyesHeartLove(
    frame: BounzyV3FrameContext,
    leftCenter: Offset,
    rightCenter: Offset
) {
    val u = frame.unit
    val pal = frame.palette
    val pulse = 1f + abs(sin(frame.bouncePhase * 1.5f)) * 0.14f + frame.beatPulse * 0.16f
    val heartSize = u * 0.118f * pulse

    for ((idx, center) in listOf(leftCenter, rightCenter).withIndex()) {
        val tilt = if (idx == 0) -8f else 8f
        rotate(degrees = tilt, pivot = center) {
            // Soft rosy glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFF4D94).copy(alpha = 0.42f), Color.Transparent),
                    center = center,
                    radius = heartSize * 0.85f
                ),
                radius = heartSize * 0.85f,
                center = center
            )
            drawHeartShape(
                center = center,
                sizePx = heartSize,
                fillBrush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFFF7EB6), Color(0xFFFF2E7E), Color(0xFFD6135E)),
                    startY = center.y - heartSize * 0.5f,
                    endY = center.y + heartSize * 0.5f
                ),
                outlineColor = pal.inkOutline,
                strokeW = frame.strokeW * 0.72f
            )
            // Glossy curved highlight inside left lobe
            drawCircle(
                color = Color.White.copy(alpha = 0.85f),
                radius = heartSize * 0.11f,
                center = Offset(center.x - heartSize * 0.20f, center.y - heartSize * 0.16f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.55f),
                radius = heartSize * 0.055f,
                center = Offset(center.x - heartSize * 0.08f, center.y - heartSize * 0.25f)
            )
        }
    }
}

// 5. Sleek Translucent Neon Studio Visor Sunglasses with Animated Diagonal Glint Sweep
private fun DrawScope.drawEyesNeonVisor(
    frame: BounzyV3FrameContext,
    leftCenter: Offset,
    rightCenter: Offset
) {
    val u = frame.unit
    val pal = frame.palette
    val midX = (leftCenter.x + rightCenter.x) * 0.5f
    val midY = (leftCenter.y + rightCenter.y) * 0.5f
    val visorW = frame.bodyWidth * 0.78f
    val visorH = u * 0.145f
    val left = midX - visorW * 0.5f
    val top = midY - visorH * 0.52f

    // Sculpted futuristic wraparound studio visor silhouette
    val visorPath = Path().apply {
        moveTo(left + visorW * 0.06f, top)
        lineTo(left + visorW * 0.94f, top)
        cubicTo(
            left + visorW * 1.03f, top,
            left + visorW * 1.04f, top + visorH * 0.72f,
            left + visorW * 0.86f, top + visorH * 0.94f
        )
        cubicTo(
            left + visorW * 0.72f, top + visorH * 1.06f,
            left + visorW * 0.58f, top + visorH * 0.92f,
            midX, top + visorH * 0.72f
        )
        cubicTo(
            left + visorW * 0.42f, top + visorH * 0.92f,
            left + visorW * 0.28f, top + visorH * 1.06f,
            left + visorW * 0.14f, top + visorH * 0.94f
        )
        cubicTo(
            left - visorW * 0.04f, top + visorH * 0.72f,
            left - visorW * 0.03f, top,
            left + visorW * 0.06f, top
        )
        close()
    }

    // Subtle outer neon rim bloom
    drawPath(
        path = visorPath,
        color = pal.visorRim.copy(alpha = 0.42f + frame.beatPulse * 0.28f),
        style = Stroke(width = frame.strokeW * 2.1f, join = StrokeJoin.Round)
    )

    // Translucent glossy tinted visor lens
    drawPath(
        path = visorPath,
        brush = Brush.linearGradient(
            colors = listOf(
                Color(0xFF141826).copy(alpha = 0.94f),
                pal.visorTint.copy(alpha = 0.88f),
                Color(0xFF141826).copy(alpha = 0.96f)
            ),
            start = Offset(left, top),
            end = Offset(left + visorW, top + visorH)
        )
    )

    // Subtle glowing eyes peeking through translucent studio lens
    for (ec in listOf(leftCenter, rightCenter)) {
        drawCircle(
            color = pal.visorRim.copy(alpha = 0.34f + frame.beatPulse * 0.24f),
            radius = u * 0.024f,
            center = ec
        )
    }

    // Animated diagonal studio lens glint sweep clipped inside visor rect
    clipRect(left = left, top = top, right = left + visorW, bottom = top + visorH) {
        val sweepX = left - visorW * 0.25f + frame.shimmerClock * visorW * 1.55f
        val glintPath = Path().apply {
            moveTo(sweepX, top - u * 0.02f)
            lineTo(sweepX + visorW * 0.16f, top - u * 0.02f)
            lineTo(sweepX - visorW * 0.04f, top + visorH + u * 0.02f)
            lineTo(sweepX - visorW * 0.20f, top + visorH + u * 0.02f)
            close()
        }
        drawPath(path = glintPath, color = Color.White.copy(alpha = 0.48f))

        // Secondary thinner specular streak
        val thinX = sweepX + visorW * 0.24f
        drawLine(
            color = Color.White.copy(alpha = 0.36f),
            start = Offset(thinX, top),
            end = Offset(thinX - visorW * 0.16f, top + visorH),
            strokeWidth = frame.strokeW * 0.65f
        )
    }

    // Metallic rim accent + crisp ink contour
    drawPath(
        path = visorPath,
        color = pal.visorRim,
        style = Stroke(width = frame.strokeW * 1.15f, join = StrokeJoin.Round)
    )
    drawPath(
        path = visorPath,
        color = pal.inkOutline,
        style = Stroke(width = frame.strokeW * 0.62f, join = StrokeJoin.Round)
    )
}

// 6. Dreamy Sleepy Half-Lids + Soft Lash Droop
private fun DrawScope.drawEyesSleepyDream(
    frame: BounzyV3FrameContext,
    leftCenter: Offset,
    rightCenter: Offset
) {
    val u = frame.unit
    val pal = frame.palette
    val w = u * 0.112f
    val h = u * 0.072f
    val breathDroop = sin(frame.swayPhase) * u * 0.008f

    for ((idx, center) in listOf(leftCenter, rightCenter).withIndex()) {
        val dir = if (idx == 0) -1f else 1f
        val cy = center.y + breathDroop

        // Soft half-closed sleepy eyelid pocket
        drawArc(
            color = pal.bodyShadow.copy(alpha = 0.35f),
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(center.x - w * 0.48f, cy - h * 0.45f),
            size = Size(w * 0.96f, h * 0.92f)
        )
        // Downward curved drowsy lash line
        drawArc(
            color = pal.inkOutline,
            startAngle = 12f,
            sweepAngle = 156f,
            useCenter = false,
            topLeft = Offset(center.x - w * 0.50f, cy - h * 0.42f),
            size = Size(w, h * 0.92f),
            style = Stroke(width = frame.strokeW * 1.12f, cap = StrokeCap.Round)
        )
        // Delicate downward sleepy eyelashes
        for (l in 0..1) {
            val lx = center.x + dir * (w * 0.20f + l * w * 0.22f)
            val ly = cy + h * (0.42f - l * 0.08f)
            drawLine(
                color = pal.inkOutline,
                start = Offset(lx, ly),
                end = Offset(lx + dir * u * 0.015f, ly + u * 0.018f),
                strokeWidth = frame.strokeW * 0.65f,
                cap = StrokeCap.Round
            )
        }
    }
}

// 7. Expressive Shimmering Glossy Tear-Welled Eyes + Animated Falling Teardrop Droplets
private fun DrawScope.drawEyesTearWelled(
    frame: BounzyV3FrameContext,
    leftCenter: Offset,
    rightCenter: Offset
) {
    val u = frame.unit
    val pal = frame.palette
    val eyeRx = u * 0.060f
    val eyeRy = u * 0.066f
    val quiver = sin(frame.bouncePhase * 3f) * u * 0.005f

    for ((idx, center) in listOf(leftCenter, rightCenter).withIndex()) {
        val dir = if (idx == 0) -1f else 1f
        val ec = Offset(center.x, center.y + quiver)

        // Worried upturned inner brow
        drawLine(
            color = pal.inkOutline,
            start = Offset(ec.x - dir * eyeRx * 0.85f, ec.y - eyeRy * 1.42f),
            end = Offset(ec.x + dir * eyeRx * 0.95f, ec.y - eyeRy * 1.02f),
            strokeWidth = frame.strokeW * 0.92f,
            cap = StrokeCap.Round
        )

        // Outer sclera
        drawOval(
            color = Color(0xFFF3FAFF),
            topLeft = Offset(ec.x - eyeRx * 1.05f, ec.y - eyeRy * 1.02f),
            size = Size(eyeRx * 2.10f, eyeRy * 2.04f)
        )

        // Glossy deep sad eye gradient
        drawOval(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF141B30), Color(0xFF2855B8), Color(0xFF66C7FF)),
                startY = ec.y - eyeRy,
                endY = ec.y + eyeRy
            ),
            topLeft = Offset(ec.x - eyeRx * 0.92f, ec.y - eyeRy * 0.92f),
            size = Size(eyeRx * 1.84f, eyeRy * 1.84f)
        )

        // Shimmering liquid tear pool welling at bottom of eye
        drawOval(
            color = Color(0xFFB5ECFF).copy(alpha = 0.82f),
            topLeft = Offset(ec.x - eyeRx * 0.86f, ec.y + eyeRy * 0.24f),
            size = Size(eyeRx * 1.72f, eyeRy * 0.66f)
        )

        // Oversized trembling studio tear catchlights
        drawCircle(
            color = Color.White,
            radius = eyeRx * 0.34f,
            center = Offset(ec.x - eyeRx * 0.32f, ec.y - eyeRy * 0.30f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.92f),
            radius = eyeRx * 0.22f,
            center = Offset(ec.x + eyeRx * 0.28f, ec.y + eyeRy * 0.32f)
        )

        drawOval(
            color = pal.inkOutline,
            topLeft = Offset(ec.x - eyeRx * 1.05f, ec.y - eyeRy * 1.02f),
            size = Size(eyeRx * 2.10f, eyeRy * 2.04f),
            style = Stroke(width = frame.strokeW * 0.68f)
        )

        // Animated falling teardrop droplets streaming down cheeks
        for (drop in 0..1) {
            val phase = (frame.particleClock + drop * 0.5f + idx * 0.25f) % 1f
            val tx = ec.x + dir * (eyeRx * 0.65f + phase * u * 0.032f)
            val ty = ec.y + eyeRy * 0.85f + phase * u * 0.20f
            val dropAlpha = (1f - phase).coerceIn(0f, 1f)
            drawTeardrop(
                center = Offset(tx, ty),
                radius = u * (0.022f - phase * 0.006f),
                fillColor = Color(0xFF72D6FF).copy(alpha = dropAlpha * 0.92f),
                outlineColor = pal.inkOutline.copy(alpha = dropAlpha * 0.85f),
                strokeW = frame.strokeW * 0.45f
            )
        }
    }
}

// 8. Fierce Angled Brows + Fiery Rim Gleam
private fun DrawScope.drawEyesFierceHype(
    frame: BounzyV3FrameContext,
    leftCenter: Offset,
    rightCenter: Offset
) {
    val u = frame.unit
    val pal = frame.palette
    val eyeRx = u * 0.056f
    val eyeRy = u * 0.058f

    for ((idx, center) in listOf(leftCenter, rightCenter).withIndex()) {
        val dir = if (idx == 0) -1f else 1f
        // Base fierce glossy eye
        drawOval(
            color = Color(0xFFFFFBF5),
            topLeft = Offset(center.x - eyeRx, center.y - eyeRy),
            size = Size(eyeRx * 2f, eyeRy * 2f)
        )
        drawOval(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF141418), Color(0xFF28131A), Color(0xFFFF4D29)),
                startY = center.y - eyeRy,
                endY = center.y + eyeRy
            ),
            topLeft = Offset(center.x - eyeRx * 0.86f, center.y - eyeRy * 0.86f),
            size = Size(eyeRx * 1.72f, eyeRy * 1.72f)
        )
        // Fiery spark highlight
        drawCircle(
            color = Color(0xFFFFF59D),
            radius = eyeRx * 0.30f,
            center = Offset(center.x - eyeRx * 0.24f, center.y - eyeRy * 0.14f)
        )
        drawOval(
            color = pal.inkOutline,
            topLeft = Offset(center.x - eyeRx, center.y - eyeRy),
            size = Size(eyeRx * 2f, eyeRy * 2f),
            style = Stroke(width = frame.strokeW * 0.72f)
        )
        // Angled fierce brow slicing across top of eye
        val browOuter = Offset(center.x + dir * eyeRx * 1.32f, center.y - eyeRy * 1.18f)
        val browInner = Offset(center.x - dir * eyeRx * 1.08f, center.y - eyeRy * 0.42f)
        drawLine(
            color = pal.bodyBase,
            start = Offset(browOuter.x, browOuter.y - frame.strokeW * 0.4f),
            end = Offset(browInner.x, browInner.y - frame.strokeW * 0.4f),
            strokeWidth = frame.strokeW * 1.65f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = pal.inkOutline,
            start = browOuter,
            end = browInner,
            strokeWidth = frame.strokeW * 1.25f,
            cap = StrokeCap.Round
        )
    }
}

// 9. Playful Wink Eye (Left Glossy Studio Eye + Right Crisp Curved Wink)
private fun DrawScope.drawEyesWinkCharm(
    frame: BounzyV3FrameContext,
    leftCenter: Offset,
    rightCenter: Offset
) {
    drawSingleStudioGlossyEye(frame, leftCenter, isLeft = true)

    val u = frame.unit
    val pal = frame.palette
    val w = u * 0.114f
    val h = u * 0.082f

    // Crisp playful wink chevron-arc on right eye
    val winkPath = Path().apply {
        moveTo(rightCenter.x - w * 0.46f, rightCenter.y + h * 0.12f)
        quadraticTo(rightCenter.x, rightCenter.y - h * 0.46f, rightCenter.x + w * 0.48f, rightCenter.y + h * 0.14f)
    }
    drawPath(
        path = winkPath,
        color = pal.inkOutline,
        style = Stroke(width = frame.strokeW * 1.24f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Cute raised eyebrow above winking eye
    drawArc(
        color = pal.inkOutline,
        startAngle = 205f,
        sweepAngle = 125f,
        useCenter = false,
        topLeft = Offset(rightCenter.x - w * 0.44f, rightCenter.y - h * 0.96f),
        size = Size(w * 0.88f, h * 0.56f),
        style = Stroke(width = frame.strokeW * 0.72f, cap = StrokeCap.Round)
    )
}

// 10. Round Studio Wire-Rim Glasses over Focused Glossy Eyes
private fun DrawScope.drawEyesStudioGlasses(
    frame: BounzyV3FrameContext,
    leftCenter: Offset,
    rightCenter: Offset
) {
    drawEyesStudioGlossy(frame, leftCenter, rightCenter)

    val u = frame.unit
    val pal = frame.palette
    val lensR = u * 0.092f
    val frameColor = if (frame.mood == BounzyMood.CONDUCTOR_MAESTRO || frame.mood == BounzyMood.ORCHESTRA_GRAND_FINALE) {
        Color(0xFFE6B84C)
    } else {
        pal.inkOutline
    }

    for (center in listOf(leftCenter, rightCenter)) {
        // Subtle translucent lens tint
        drawCircle(
            color = Color(0xFFD6F4FF).copy(alpha = 0.22f),
            radius = lensR,
            center = center
        )
        // Diagonal lens reflection gleam
        drawLine(
            color = Color.White.copy(alpha = 0.62f),
            start = Offset(center.x - lensR * 0.45f, center.y - lensR * 0.55f),
            end = Offset(center.x + lensR * 0.18f, center.y + lensR * 0.45f),
            strokeWidth = frame.strokeW * 0.55f,
            cap = StrokeCap.Round
        )
        // Round rim frame
        drawCircle(
            color = frameColor,
            radius = lensR,
            center = center,
            style = Stroke(width = frame.strokeW * 0.85f)
        )
    }

    // Center bridge connecting lenses
    val bridgeY = leftCenter.y - u * 0.008f
    drawArc(
        color = frameColor,
        startAngle = 195f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(leftCenter.x + lensR * 0.88f, bridgeY - u * 0.025f),
        size = Size((rightCenter.x - leftCenter.x) - lensR * 1.76f, u * 0.045f),
        style = Stroke(width = frame.strokeW * 0.82f, cap = StrokeCap.Round)
    )
}

// 11. Zen Closed Peaceful Meditation Curves
private fun DrawScope.drawEyesZenPeaceful(
    frame: BounzyV3FrameContext,
    leftCenter: Offset,
    rightCenter: Offset
) {
    val u = frame.unit
    val pal = frame.palette
    val w = u * 0.106f
    val h = u * 0.062f

    for (center in listOf(leftCenter, rightCenter)) {
        // Serene downward U-curve
        drawArc(
            color = pal.inkOutline,
            startAngle = 18f,
            sweepAngle = 144f,
            useCenter = false,
            topLeft = Offset(center.x - w * 0.5f, center.y - h * 0.32f),
            size = Size(w, h),
            style = Stroke(width = frame.strokeW * 1.12f, cap = StrokeCap.Round)
        )
        // Relaxed gentle eyebrow curve above
        drawArc(
            color = pal.inkOutline.copy(alpha = 0.65f),
            startAngle = 210f,
            sweepAngle = 120f,
            useCenter = false,
            topLeft = Offset(center.x - w * 0.42f, center.y - h * 1.05f),
            size = Size(w * 0.84f, h * 0.62f),
            style = Stroke(width = frame.strokeW * 0.58f, cap = StrokeCap.Round)
        )
    }
}

// 12. Animated Hypnotic Vinyl-Groove Spiral Eyes
private fun DrawScope.drawEyesSpiralSpin(
    frame: BounzyV3FrameContext,
    leftCenter: Offset,
    rightCenter: Offset
) {
    val u = frame.unit
    val pal = frame.palette
    val maxR = u * 0.064f

    for ((idx, center) in listOf(leftCenter, rightCenter).withIndex()) {
        val dir = if (idx == 0) 1f else -1f
        drawCircle(color = Color.White.copy(alpha = 0.92f), radius = maxR * 1.06f, center = center)
        rotate(degrees = frame.spinDeg * 1.8f * dir, pivot = center) {
            val spiral = Path()
            val steps = 32
            for (s in 0..steps) {
                val t = s / steps.toFloat()
                val angle = t * 4.5f * PI.toFloat()
                val r = t * maxR * 0.95f
                val px = center.x + cos(angle) * r
                val py = center.y + sin(angle) * r
                if (s == 0) spiral.moveTo(px, py) else spiral.lineTo(px, py)
            }
            drawPath(
                path = spiral,
                color = pal.inkOutline,
                style = Stroke(width = frame.strokeW * 0.72f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
        drawCircle(
            color = pal.inkOutline,
            radius = maxR * 1.06f,
            center = center,
            style = Stroke(width = frame.strokeW * 0.55f)
        )
    }
}

// =================================================================================================
// Real-Time Lip-Synced Vocal Mouth Renderer
// =================================================================================================

private fun DrawScope.drawBounzyV3Mouth(frame: BounzyV3FrameContext) {
    val c = frame.bodyCenter
    val bw = frame.bodyWidth
    val bh = frame.bodyHeight
    val u = frame.unit
    val pal = frame.palette
    val open = frame.choreo.mouthOpenFactor
    val mouthCenter = Offset(c.x, c.y + bh * 0.145f)
    val sw = frame.strokeW * 0.88f
    val oralDark = Color(0xFF28121D)
    val tonguePink = Color(0xFFFF6D9D)

    when (frame.choreo.mouthStyle) {
        BounzyMouthStyle.VOCAL_SING_O -> {
            // Real-time lip-synced singing O-mouth that expands & morphs dynamically with vocalLevel
            val rx = u * (0.044f + open * 0.036f)
            val ry = u * (0.042f + open * 0.056f)
            drawOval(
                color = oralDark,
                topLeft = Offset(mouthCenter.x - rx, mouthCenter.y - ry * 0.65f),
                size = Size(rx * 2f, ry * 1.65f)
            )
            // Cute pink tongue nestled inside lower singing curve
            drawArc(
                color = tonguePink,
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = true,
                topLeft = Offset(mouthCenter.x - rx * 0.72f, mouthCenter.y + ry * 0.05f),
                size = Size(rx * 1.44f, ry * 0.90f)
            )
            // Subtle white tooth glint when singing strongly
            if (open > 0.45f) {
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(mouthCenter.x - rx * 0.48f, mouthCenter.y - ry * 0.58f),
                    size = Size(rx * 0.96f, ry * 0.24f),
                    cornerRadius = CornerRadius(u * 0.01f, u * 0.01f)
                )
            }
            drawOval(
                color = pal.inkOutline,
                topLeft = Offset(mouthCenter.x - rx, mouthCenter.y - ry * 0.65f),
                size = Size(rx * 2f, ry * 1.65f),
                style = Stroke(width = sw)
            )
        }

        BounzyMouthStyle.ENERGETIC_D_GRIN, BounzyMouthStyle.OPEN_CHEER -> {
            val isCheer = frame.choreo.mouthStyle == BounzyMouthStyle.OPEN_CHEER
            val mw = bw * (if (isCheer) 0.34f else 0.28f) + open * u * 0.032f
            val mh = u * ((if (isCheer) 0.072f else 0.052f) + open * 0.046f)
            val topY = mouthCenter.y - mh * 0.34f

            val grinPath = Path().apply {
                moveTo(mouthCenter.x - mw * 0.5f, topY)
                quadraticTo(mouthCenter.x, topY + mh * 0.14f, mouthCenter.x + mw * 0.5f, topY)
                cubicTo(
                    mouthCenter.x + mw * 0.48f, topY + mh * 1.18f,
                    mouthCenter.x - mw * 0.48f, topY + mh * 1.18f,
                    mouthCenter.x - mw * 0.5f, topY
                )
                close()
            }
            drawPath(path = grinPath, color = oralDark)

            // Cute rosy tongue arc inside grin
            val tonguePath = Path().apply {
                moveTo(mouthCenter.x - mw * 0.30f, topY + mh * 0.72f)
                quadraticTo(mouthCenter.x, topY + mh * 0.34f, mouthCenter.x + mw * 0.30f, topY + mh * 0.72f)
                quadraticTo(mouthCenter.x, topY + mh * 1.04f, mouthCenter.x - mw * 0.30f, topY + mh * 0.72f)
                close()
            }
            drawPath(path = tonguePath, color = tonguePink)

            // Crisp top teeth strip
            val toothH = mh * 0.24f
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(mouthCenter.x - mw * 0.34f, topY + mh * 0.06f),
                size = Size(mw * 0.68f, toothH),
                cornerRadius = CornerRadius(toothH * 0.4f, toothH * 0.4f)
            )
            drawPath(path = grinPath, color = pal.inkOutline, style = Stroke(width = sw, join = StrokeJoin.Round))
        }

        BounzyMouthStyle.COZY_CAT_COLON3 -> {
            // Iconic kawaii :3 cat-smile (opens gently with vocalLevel!)
            val lobeW = u * 0.055f
            val lobeH = u * 0.036f
            val catPath = Path().apply {
                moveTo(mouthCenter.x - lobeW * 1.05f, mouthCenter.y - lobeH * 0.25f)
                quadraticTo(mouthCenter.x - lobeW * 0.52f, mouthCenter.y + lobeH * 0.95f, mouthCenter.x, mouthCenter.y - lobeH * 0.05f)
                quadraticTo(mouthCenter.x + lobeW * 0.52f, mouthCenter.y + lobeH * 0.95f, mouthCenter.x + lobeW * 1.05f, mouthCenter.y - lobeH * 0.25f)
            }
            if (open > 0.42f) {
                drawOval(
                    color = tonguePink.copy(alpha = 0.92f),
                    topLeft = Offset(mouthCenter.x - u * 0.022f, mouthCenter.y + u * 0.008f),
                    size = Size(u * 0.044f, u * (0.026f + open * 0.018f))
                )
            }
            drawPath(
                path = catPath,
                color = pal.inkOutline,
                style = Stroke(width = sw * 1.05f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        BounzyMouthStyle.QUIVER_CRY_FROWN -> {
            // Wavy quivering sad frown that trembles gently
            val mw = bw * 0.26f
            val q = sin(frame.bouncePhase * 4f) * u * 0.008f
            val frownPath = Path().apply {
                moveTo(mouthCenter.x - mw * 0.5f, mouthCenter.y + u * 0.032f)
                cubicTo(
                    mouthCenter.x - mw * 0.24f, mouthCenter.y - u * 0.034f + q,
                    mouthCenter.x + mw * 0.24f, mouthCenter.y - u * 0.034f - q,
                    mouthCenter.x + mw * 0.5f, mouthCenter.y + u * 0.032f
                )
            }
            if (open > 0.36f) {
                // Sobbing open oval mouth
                val sobPath = Path().apply {
                    addPath(frownPath)
                    quadraticTo(mouthCenter.x, mouthCenter.y + u * (0.052f + open * 0.024f), mouthCenter.x - mw * 0.5f, mouthCenter.y + u * 0.032f)
                    close()
                }
                drawPath(sobPath, oralDark)
                drawPath(sobPath, pal.inkOutline, style = Stroke(width = sw, join = StrokeJoin.Round))
            } else {
                drawPath(frownPath, pal.inkOutline, style = Stroke(width = sw * 1.08f, cap = StrokeCap.Round))
            }
        }

        BounzyMouthStyle.WHISTLE_GROOVE -> {
            val r = u * (0.026f + open * 0.018f)
            val wx = mouthCenter.x + u * 0.018f
            drawCircle(color = oralDark, radius = r, center = Offset(wx, mouthCenter.y + u * 0.01f))
            drawCircle(color = pal.inkOutline, radius = r, center = Offset(wx, mouthCenter.y + u * 0.01f), style = Stroke(width = sw))
        }

        BounzyMouthStyle.FIERCE_SMIRK -> {
            val mw = bw * 0.28f
            val smirkPath = Path().apply {
                moveTo(mouthCenter.x - mw * 0.45f, mouthCenter.y + u * 0.022f)
                quadraticTo(mouthCenter.x + mw * 0.12f, mouthCenter.y + u * 0.036f, mouthCenter.x + mw * 0.52f, mouthCenter.y - u * 0.026f)
            }
            drawPath(smirkPath, pal.inkOutline, style = Stroke(width = sw * 1.12f, cap = StrokeCap.Round))
            // Playful little fang gleam when energy is high
            if (open > 0.38f || frame.energy > 0.55f) {
                val fang = Path().apply {
                    moveTo(mouthCenter.x + mw * 0.18f, mouthCenter.y + u * 0.004f)
                    lineTo(mouthCenter.x + mw * 0.28f, mouthCenter.y + u * 0.034f)
                    lineTo(mouthCenter.x + mw * 0.36f, mouthCenter.y - u * 0.008f)
                    close()
                }
                drawPath(fang, Color.White)
                drawPath(fang, pal.inkOutline, style = Stroke(width = sw * 0.55f, join = StrokeJoin.Round))
            }
        }

        BounzyMouthStyle.SLEEPY_YAWN -> {
            val yawnPulse = 0.5f + 0.5f * sin(frame.swayPhase)
            val rx = u * (0.024f + yawnPulse * 0.018f)
            val ry = u * (0.022f + yawnPulse * 0.026f)
            drawOval(
                color = oralDark,
                topLeft = Offset(mouthCenter.x - rx, mouthCenter.y - ry * 0.45f),
                size = Size(rx * 2f, ry * 1.55f)
            )
            drawOval(
                color = pal.inkOutline,
                topLeft = Offset(mouthCenter.x - rx, mouthCenter.y - ry * 0.45f),
                size = Size(rx * 2f, ry * 1.55f),
                style = Stroke(width = sw * 0.9f)
            )
        }

        BounzyMouthStyle.SERENE_SMILE -> {
            val mw = bw * 0.22f
            drawArc(
                color = pal.inkOutline,
                startAngle = 18f,
                sweepAngle = 144f,
                useCenter = false,
                topLeft = Offset(mouthCenter.x - mw * 0.5f, mouthCenter.y - u * 0.032f),
                size = Size(mw, u * 0.064f),
                style = Stroke(width = sw * 1.05f, cap = StrokeCap.Round)
            )
        }

        BounzyMouthStyle.ANGRY_GRIT -> {
            // Gritted comic teeth rectangle with clenched vertical tooth lines
            val mw = bw * 0.30f
            val mh = u * (0.052f + open * 0.018f)
            val topLeft = Offset(mouthCenter.x - mw * 0.5f, mouthCenter.y - mh * 0.35f)
            drawRoundRect(
                color = Color.White,
                topLeft = topLeft,
                size = Size(mw, mh),
                cornerRadius = CornerRadius(mh * 0.35f, mh * 0.35f)
            )
            // Horizontal clench line + vertical tooth seams
            drawLine(
                color = pal.inkOutline,
                start = Offset(topLeft.x + mw * 0.06f, topLeft.y + mh * 0.5f),
                end = Offset(topLeft.x + mw * 0.94f, topLeft.y + mh * 0.5f),
                strokeWidth = sw * 0.65f
            )
            for (t in 1..3) {
                val tx = topLeft.x + mw * (t / 4f)
                drawLine(
                    color = pal.inkOutline,
                    start = Offset(tx, topLeft.y + mh * 0.08f),
                    end = Offset(tx, topLeft.y + mh * 0.92f),
                    strokeWidth = sw * 0.52f
                )
            }
            drawRoundRect(
                color = pal.inkOutline,
                topLeft = topLeft,
                size = Size(mw, mh),
                cornerRadius = CornerRadius(mh * 0.35f, mh * 0.35f),
                style = Stroke(width = sw)
            )
        }
    }
}

// =================================================================================================
// LAYER 8: Articulated Arms, Plush Mittens & Handcrafted Foreground Props
// =================================================================================================

private fun DrawScope.drawBounzyV3BackLayerArms(frame: BounzyV3FrameContext) {
    // Subtle guitar strap across body when holding electric/acoustic guitar or keytar
    if (frame.choreo.propKind == BounzyPropKind.ELECTRIC_GUITAR ||
        frame.choreo.propKind == BounzyPropKind.ACOUSTIC_GUITAR ||
        frame.choreo.propKind == BounzyPropKind.SYNTH_KEYTAR
    ) {
        val c = frame.bodyCenter
        val bw = frame.bodyWidth
        val bh = frame.bodyHeight
        drawLine(
            color = frame.palette.inkOutline,
            start = Offset(c.x - bw * 0.36f, c.y - bh * 0.42f),
            end = Offset(c.x + bw * 0.40f, c.y + bh * 0.34f),
            strokeWidth = frame.strokeW * 1.45f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawBounzyV3ArmsAndForegroundProps(frame: BounzyV3FrameContext) {
    val c = frame.bodyCenter
    val bw = frame.bodyWidth
    val bh = frame.bodyHeight
    val u = frame.unit
    val rawSin = sin(frame.bouncePhase)
    val rawCos = cos(frame.bouncePhase)
    val swaySin = sin(frame.swayPhase)
    val beatLift = frame.beatPulse * u * 0.045f

    val leftShoulder = Offset(c.x - bw * 0.45f, c.y + bh * 0.08f)
    val rightShoulder = Offset(c.x + bw * 0.45f, c.y + bh * 0.08f)

    // Compute expressive left & right elbow + mitten coordinates based on mood choreography
    val leftHand: Offset
    val rightHand: Offset
    val leftElbow: Offset
    val rightElbow: Offset

    when (frame.choreo.armPose) {
        BounzyArmPose.SPRINT_PUMP -> {
            leftHand = Offset(leftShoulder.x - u * 0.12f, leftShoulder.y + rawSin * u * 0.13f)
            rightHand = Offset(rightShoulder.x + u * 0.12f, rightShoulder.y - rawSin * u * 0.13f)
            leftElbow = Offset(leftShoulder.x - u * 0.09f, leftShoulder.y + u * 0.04f)
            rightElbow = Offset(rightShoulder.x + u * 0.09f, rightShoulder.y + u * 0.04f)
        }
        BounzyArmPose.ROCK_HORNS_UP -> {
            leftHand = Offset(leftShoulder.x - u * 0.12f, leftShoulder.y - u * 0.21f + rawSin * u * 0.06f - beatLift)
            rightHand = Offset(rightShoulder.x + u * 0.12f, rightShoulder.y - u * 0.21f - rawSin * u * 0.06f - beatLift)
            leftElbow = Offset(leftShoulder.x - u * 0.13f, leftShoulder.y - u * 0.05f)
            rightElbow = Offset(rightShoulder.x + u * 0.13f, rightShoulder.y - u * 0.05f)
        }
        BounzyArmPose.DJ_SCRATCH_DECK -> {
            leftHand = Offset(c.x - u * 0.15f + rawSin * u * 0.045f, c.y + bh * 0.34f)
            rightHand = Offset(c.x + u * 0.14f + rawCos * u * 0.03f, c.y + bh * 0.34f)
            leftElbow = Offset(leftShoulder.x - u * 0.08f, leftShoulder.y + u * 0.09f)
            rightElbow = Offset(rightShoulder.x + u * 0.08f, rightShoulder.y + u * 0.09f)
        }
        BounzyArmPose.HOLD_MIC_SING -> {
            leftHand = Offset(leftShoulder.x - u * 0.13f, leftShoulder.y - u * 0.14f - beatLift + rawSin * u * 0.04f)
            rightHand = Offset(c.x + bw * 0.20f, c.y + bh * 0.20f - frame.vocalLevel * u * 0.025f)
            leftElbow = Offset(leftShoulder.x - u * 0.11f, leftShoulder.y - u * 0.02f)
            rightElbow = Offset(rightShoulder.x + u * 0.07f, rightShoulder.y + u * 0.10f)
        }
        BounzyArmPose.MIC_DROP -> {
            leftHand = Offset(leftShoulder.x - u * 0.11f, leftShoulder.y + u * 0.07f)
            rightHand = Offset(rightShoulder.x + u * 0.15f, rightShoulder.y - u * 0.04f)
            leftElbow = Offset(leftShoulder.x - u * 0.09f, leftShoulder.y + u * 0.04f)
            rightElbow = Offset(rightShoulder.x + u * 0.08f, rightShoulder.y - u * 0.02f)
        }
        BounzyArmPose.HOLD_GUITAR_STRUM -> {
            leftHand = Offset(c.x - bw * 0.36f, c.y + bh * 0.06f + rawSin * u * 0.02f)
            rightHand = Offset(c.x + bw * 0.14f, c.y + bh * 0.28f + rawSin * u * 0.055f)
            leftElbow = Offset(leftShoulder.x - u * 0.06f, leftShoulder.y + u * 0.06f)
            rightElbow = Offset(rightShoulder.x + u * 0.04f, rightShoulder.y + u * 0.14f)
        }
        BounzyArmPose.HOLD_KEYTAR -> {
            leftHand = Offset(c.x - bw * 0.34f, c.y + bh * 0.08f)
            rightHand = Offset(c.x + bw * 0.18f + rawCos * u * 0.03f, c.y + bh * 0.24f + rawSin * u * 0.025f)
            leftElbow = Offset(leftShoulder.x - u * 0.08f, leftShoulder.y + u * 0.06f)
            rightElbow = Offset(rightShoulder.x + u * 0.06f, rightShoulder.y + u * 0.10f)
        }
        BounzyArmPose.HOLD_SAXOPHONE -> {
            leftHand = Offset(c.x + bw * 0.06f, c.y + bh * 0.22f)
            rightHand = Offset(c.x + bw * 0.22f, c.y + bh * 0.31f)
            leftElbow = Offset(leftShoulder.x - u * 0.02f, leftShoulder.y + u * 0.12f)
            rightElbow = Offset(rightShoulder.x + u * 0.06f, rightShoulder.y + u * 0.12f)
        }
        BounzyArmPose.PLAY_VIOLIN -> {
            leftHand = Offset(c.x - bw * 0.28f, c.y + bh * 0.16f)
            rightHand = Offset(c.x + bw * 0.24f + swaySin * u * 0.09f, c.y + bh * 0.14f - swaySin * u * 0.04f)
            leftElbow = Offset(leftShoulder.x - u * 0.06f, leftShoulder.y + u * 0.08f)
            rightElbow = Offset(rightShoulder.x + u * 0.09f, rightShoulder.y + u * 0.04f)
        }
        BounzyArmPose.DRUM_ALTERNATE -> {
            leftHand = Offset(c.x - bw * 0.20f, c.y + bh * 0.24f + rawSin * u * 0.075f)
            rightHand = Offset(c.x + bw * 0.20f, c.y + bh * 0.24f - rawSin * u * 0.075f)
            leftElbow = Offset(leftShoulder.x - u * 0.09f, leftShoulder.y + u * 0.05f)
            rightElbow = Offset(rightShoulder.x + u * 0.09f, rightShoulder.y + u * 0.05f)
        }
        BounzyArmPose.PLAY_PIANO -> {
            leftHand = Offset(c.x - bw * 0.22f + rawSin * u * 0.03f, c.y + bh * 0.30f - abs(rawSin) * u * 0.025f)
            rightHand = Offset(c.x + bw * 0.22f + rawCos * u * 0.03f, c.y + bh * 0.30f - abs(rawCos) * u * 0.025f)
            leftElbow = Offset(leftShoulder.x - u * 0.07f, leftShoulder.y + u * 0.10f)
            rightElbow = Offset(rightShoulder.x + u * 0.07f, rightShoulder.y + u * 0.10f)
        }
        BounzyArmPose.HOLD_MUG_COZY -> {
            leftHand = Offset(leftShoulder.x - u * 0.05f, leftShoulder.y + u * 0.12f)
            rightHand = Offset(c.x + bw * 0.26f, c.y + bh * 0.22f + swaySin * u * 0.015f)
            leftElbow = Offset(leftShoulder.x - u * 0.08f, leftShoulder.y + u * 0.07f)
            rightElbow = Offset(rightShoulder.x + u * 0.08f, rightShoulder.y + u * 0.09f)
        }
        BounzyArmPose.HOLD_VINYL_HUG -> {
            leftHand = Offset(c.x - bw * 0.14f, c.y + bh * 0.26f)
            rightHand = Offset(c.x + bw * 0.24f, c.y + bh * 0.22f + rawSin * u * 0.025f)
            leftElbow = Offset(leftShoulder.x - u * 0.05f, leftShoulder.y + u * 0.10f)
            rightElbow = Offset(rightShoulder.x + u * 0.07f, rightShoulder.y + u * 0.09f)
        }
        BounzyArmPose.WAVE_HELLO -> {
            leftHand = Offset(leftShoulder.x - u * 0.09f, leftShoulder.y + u * 0.11f)
            rightHand = Offset(rightShoulder.x + u * 0.16f + rawSin * u * 0.065f, rightShoulder.y - u * 0.22f)
            leftElbow = Offset(leftShoulder.x - u * 0.09f, leftShoulder.y + u * 0.06f)
            rightElbow = Offset(rightShoulder.x + u * 0.13f, rightShoulder.y - u * 0.06f)
        }
        BounzyArmPose.DROOP_SAD -> {
            leftHand = Offset(leftShoulder.x - u * 0.05f, leftShoulder.y + u * 0.16f)
            rightHand = Offset(rightShoulder.x + u * 0.05f, rightShoulder.y + u * 0.16f)
            leftElbow = Offset(leftShoulder.x - u * 0.06f, leftShoulder.y + u * 0.08f)
            rightElbow = Offset(rightShoulder.x + u * 0.06f, rightShoulder.y + u * 0.08f)
        }
        BounzyArmPose.ANGRY_FISTS -> {
            val shake = rawSin * u * 0.025f
            leftHand = Offset(leftShoulder.x - u * 0.11f + shake, leftShoulder.y + u * 0.09f)
            rightHand = Offset(rightShoulder.x + u * 0.11f - shake, rightShoulder.y + u * 0.09f)
            leftElbow = Offset(leftShoulder.x - u * 0.12f, leftShoulder.y + u * 0.02f)
            rightElbow = Offset(rightShoulder.x + u * 0.12f, rightShoulder.y + u * 0.02f)
        }
        BounzyArmPose.ZEN_MUDRA -> {
            leftHand = Offset(leftShoulder.x - u * 0.13f, leftShoulder.y + u * 0.05f + swaySin * u * 0.02f)
            rightHand = Offset(rightShoulder.x + u * 0.13f, rightShoulder.y + u * 0.05f + swaySin * u * 0.02f)
            leftElbow = Offset(leftShoulder.x - u * 0.08f, leftShoulder.y + u * 0.10f)
            rightElbow = Offset(rightShoulder.x + u * 0.08f, rightShoulder.y + u * 0.10f)
        }
        BounzyArmPose.ZERO_G_FLOAT -> {
            leftHand = Offset(leftShoulder.x - u * 0.15f, leftShoulder.y - u * 0.09f + swaySin * u * 0.05f)
            rightHand = Offset(rightShoulder.x + u * 0.15f, rightShoulder.y - u * 0.07f - swaySin * u * 0.05f)
            leftElbow = Offset(leftShoulder.x - u * 0.10f, leftShoulder.y - u * 0.02f)
            rightElbow = Offset(rightShoulder.x + u * 0.10f, rightShoulder.y - u * 0.02f)
        }
        BounzyArmPose.LIGHTSTICK_WAVE -> {
            leftHand = Offset(leftShoulder.x - u * 0.11f, leftShoulder.y + u * 0.08f)
            rightHand = Offset(rightShoulder.x + u * 0.15f + rawSin * u * 0.08f, rightShoulder.y - u * 0.19f - beatLift)
            leftElbow = Offset(leftShoulder.x - u * 0.09f, leftShoulder.y + u * 0.04f)
            rightElbow = Offset(rightShoulder.x + u * 0.12f, rightShoulder.y - u * 0.05f)
        }
        BounzyArmPose.CONDUCT_BATON -> {
            val swayCos = cos(frame.swayPhase)
            leftHand = Offset(leftShoulder.x - u * 0.13f, leftShoulder.y - u * 0.05f + swayCos * u * 0.05f)
            rightHand = Offset(rightShoulder.x + u * 0.14f + swaySin * u * 0.07f, rightShoulder.y - u * 0.14f + sin(frame.swayPhase * 2f) * u * 0.05f)
            leftElbow = Offset(leftShoulder.x - u * 0.10f, leftShoulder.y + u * 0.02f)
            rightElbow = Offset(rightShoulder.x + u * 0.11f, rightShoulder.y - u * 0.03f)
        }
        BounzyArmPose.HOIST_TROPHY -> {
            leftHand = Offset(leftShoulder.x - u * 0.11f, leftShoulder.y + u * 0.05f)
            rightHand = Offset(rightShoulder.x + u * 0.14f, rightShoulder.y - u * 0.17f - beatLift)
            leftElbow = Offset(leftShoulder.x - u * 0.09f, leftShoulder.y + u * 0.02f)
            rightElbow = Offset(rightShoulder.x + u * 0.11f, rightShoulder.y - u * 0.05f)
        }
        BounzyArmPose.HOLD_BOOK -> {
            leftHand = Offset(c.x - bw * 0.16f, c.y + bh * 0.28f)
            rightHand = Offset(c.x + bw * 0.16f, c.y + bh * 0.28f)
            leftElbow = Offset(leftShoulder.x - u * 0.06f, leftShoulder.y + u * 0.11f)
            rightElbow = Offset(rightShoulder.x + u * 0.06f, rightShoulder.y + u * 0.11f)
        }
        BounzyArmPose.HOLD_MAGNIFIER -> {
            leftHand = Offset(leftShoulder.x - u * 0.08f, leftShoulder.y + u * 0.10f)
            rightHand = Offset(rightShoulder.x + u * 0.13f, rightShoulder.y - u * 0.04f + swaySin * u * 0.04f)
            leftElbow = Offset(leftShoulder.x - u * 0.08f, leftShoulder.y + u * 0.06f)
            rightElbow = Offset(rightShoulder.x + u * 0.10f, rightShoulder.y + u * 0.03f)
        }
        BounzyArmPose.PAINT_BRUSH -> {
            val swayCos = cos(frame.swayPhase)
            leftHand = Offset(leftShoulder.x - u * 0.12f, leftShoulder.y + u * 0.08f)
            rightHand = Offset(rightShoulder.x + u * 0.14f + swaySin * u * 0.05f, rightShoulder.y - u * 0.08f + swayCos * u * 0.04f)
            leftElbow = Offset(leftShoulder.x - u * 0.09f, leftShoulder.y + u * 0.04f)
            rightElbow = Offset(rightShoulder.x + u * 0.10f, rightShoulder.y - u * 0.01f)
        }
        BounzyArmPose.HOLD_GAMEPAD -> {
            leftHand = Offset(c.x - bw * 0.18f, c.y + bh * 0.28f + rawSin * u * 0.015f)
            rightHand = Offset(c.x + bw * 0.18f, c.y + bh * 0.28f - rawSin * u * 0.015f)
            leftElbow = Offset(leftShoulder.x - u * 0.05f, leftShoulder.y + u * 0.10f)
            rightElbow = Offset(rightShoulder.x + u * 0.05f, rightShoulder.y + u * 0.10f)
        }
        BounzyArmPose.BEAM_THROW -> {
            leftHand = Offset(leftShoulder.x - u * 0.12f, leftShoulder.y + u * 0.08f)
            rightHand = Offset(rightShoulder.x + u * 0.18f, rightShoulder.y - u * 0.12f - beatLift)
            leftElbow = Offset(leftShoulder.x - u * 0.09f, leftShoulder.y + u * 0.04f)
            rightElbow = Offset(rightShoulder.x + u * 0.11f, rightShoulder.y - u * 0.04f)
        }
        BounzyArmPose.BEAM_CATCH -> {
            leftHand = Offset(leftShoulder.x - u * 0.10f, leftShoulder.y - u * 0.14f)
            rightHand = Offset(rightShoulder.x + u * 0.10f, rightShoulder.y - u * 0.14f)
            leftElbow = Offset(leftShoulder.x - u * 0.10f, leftShoulder.y - u * 0.02f)
            rightElbow = Offset(rightShoulder.x + u * 0.10f, rightShoulder.y - u * 0.02f)
        }
        BounzyArmPose.SHOULDER_COOL -> {
            leftHand = Offset(leftShoulder.x - u * 0.11f, leftShoulder.y + u * 0.09f)
            rightHand = Offset(rightShoulder.x + u * 0.14f, rightShoulder.y - u * 0.04f + rawSin * u * 0.04f)
            leftElbow = Offset(leftShoulder.x - u * 0.12f, leftShoulder.y + u * 0.03f)
            rightElbow = Offset(rightShoulder.x + u * 0.10f, rightShoulder.y + u * 0.02f)
        }
        BounzyArmPose.SLEEP_TUCK -> {
            leftHand = Offset(c.x - bw * 0.24f, c.y + bh * 0.24f)
            rightHand = Offset(c.x + bw * 0.24f, c.y + bh * 0.24f)
            leftElbow = Offset(leftShoulder.x - u * 0.05f, leftShoulder.y + u * 0.10f)
            rightElbow = Offset(rightShoulder.x + u * 0.05f, rightShoulder.y + u * 0.10f)
        }
        BounzyArmPose.BOUNCE_CHEER -> {
            val alt = if (frame.choreo.choreoVariant % 2 == 0) rawSin else rawCos
            leftHand = Offset(leftShoulder.x - u * 0.13f, leftShoulder.y - u * 0.09f + alt * u * 0.09f - beatLift)
            rightHand = Offset(rightShoulder.x + u * 0.13f, rightShoulder.y - u * 0.09f - alt * u * 0.09f - beatLift)
            leftElbow = Offset(leftShoulder.x - u * 0.10f, leftShoulder.y + u * 0.01f)
            rightElbow = Offset(rightShoulder.x + u * 0.10f, rightShoulder.y + u * 0.01f)
        }
    }

    // Props that sit behind the mittens (e.g. guitar body, piano deck, DJ deck, open book, gamepad)
    when (frame.choreo.propKind) {
        BounzyPropKind.ELECTRIC_GUITAR -> drawPropElectricGuitar(frame, leftHand, rightHand)
        BounzyPropKind.ACOUSTIC_GUITAR -> drawPropAcousticGuitar(frame, leftHand, rightHand)
        BounzyPropKind.SYNTH_KEYTAR -> drawPropSynthKeytar(frame, leftHand, rightHand)
        BounzyPropKind.MINI_DJ_DECK -> drawPropMiniDjDeck(frame, leftHand, rightHand)
        BounzyPropKind.PIANO_KEYS -> drawPropMiniPianoKeys(frame, leftHand, rightHand)
        BounzyPropKind.OPEN_BOOK -> drawPropOpenBook(frame, leftHand, rightHand)
        BounzyPropKind.GAMEPAD -> drawPropGamepadController(frame, leftHand, rightHand)
        BounzyPropKind.BOOMBOX -> drawPropBoombox(frame, leftHand, rightHand)
        else -> Unit
    }

    // Draw articulated curved arms with die-cut sticker rim
    drawArticulatedLimbSegment(
        start = leftShoulder,
        control = leftElbow,
        end = leftHand,
        strokeW = frame.strokeW * 1.28f,
        rimStrokeW = frame.strokeW * 2.02f,
        fillColor = frame.palette.inkOutline,
        rimColor = frame.palette.stickerRim,
        isDarkMode = frame.isDarkMode
    )
    drawArticulatedLimbSegment(
        start = rightShoulder,
        control = rightElbow,
        end = rightHand,
        strokeW = frame.strokeW * 1.28f,
        rimStrokeW = frame.strokeW * 2.02f,
        fillColor = frame.palette.inkOutline,
        rimColor = frame.palette.stickerRim,
        isDarkMode = frame.isDarkMode
    )

    // Plush tactile mittens/hands at wrist tips
    drawPlushMittenHand(frame, leftHand, isLeft = true)
    drawPlushMittenHand(frame, rightHand, isLeft = false)

    // Foreground hand-held props positioned cleanly at BOUNZY's mitten(s)
    when (frame.choreo.propKind) {
        BounzyPropKind.VINYL_RECORD -> drawPropVinylRecordForeground(frame, rightHand)
        BounzyPropKind.STUDIO_MIC -> drawPropStudioMic(frame, rightHand)
        BounzyPropKind.CONCERT_LIGHTSTICK -> drawPropConcertLightstick(frame, rightHand)
        BounzyPropKind.SAXOPHONE -> drawPropSaxophone(frame, leftHand, rightHand)
        BounzyPropKind.VIOLIN_BOW -> drawPropViolinAndBow(frame, leftHand, rightHand)
        BounzyPropKind.DRUMSTICKS_SNARE -> drawPropDrumsticksAndSnare(frame, leftHand, rightHand)
        BounzyPropKind.COZY_MUG -> drawPropCozyMug(frame, rightHand)
        BounzyPropKind.CASSETTE_TAPE -> drawPropCassetteTape(frame, rightHand)
        BounzyPropKind.TROPHY_CUP -> drawPropTrophyCup(frame, rightHand)
        BounzyPropKind.CONDUCTOR_BATON -> drawPropConductorBaton(frame, rightHand)
        BounzyPropKind.MAGNIFYING_GLASS -> drawPropMagnifyingGlass(frame, rightHand)
        BounzyPropKind.ARTIST_PALETTE -> drawPropArtistPaletteAndBrush(frame, leftHand, rightHand)
        BounzyPropKind.BROADCAST_MIC -> drawPropBroadcastMic(frame, rightHand)
        BounzyPropKind.RADAR_BEAM_ORB -> drawPropRadarBeamOrb(frame, rightHand)
        BounzyPropKind.ROCKET_PARCEL -> drawPropRocketParcel(frame, rightHand)
        else -> Unit
    }
}

private fun DrawScope.drawPlushMittenHand(
    frame: BounzyV3FrameContext,
    center: Offset,
    isLeft: Boolean
) {
    val u = frame.unit
    val pal = frame.palette
    val r = u * 0.044f
    val sw = frame.strokeW * 0.70f
    val thumbDir = if (isLeft) 1f else -1f

    if (frame.isDarkMode) {
        drawCircle(color = pal.stickerRim, radius = r + sw * 1.1f, center = center)
    }
    // Plush rounded mitten body matching BOUNZY's bright cream/white studio gloves
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, Color(0xFFF2F5FC), Color(0xFFD2DBE8)),
            center = Offset(center.x - r * 0.25f, center.y - r * 0.25f),
            radius = r * 1.25f
        ),
        radius = r,
        center = center
    )
    // Cute side thumb bump
    val thumbCenter = Offset(center.x + thumbDir * r * 0.72f, center.y - r * 0.18f)
    drawCircle(color = Color(0xFFF6F8FD), radius = r * 0.44f, center = thumbCenter)
    drawCircle(color = pal.inkOutline, radius = r * 0.44f, center = thumbCenter, style = Stroke(width = sw * 0.85f))
    // Crisp glove outline
    drawCircle(color = pal.inkOutline, radius = r, center = center, style = Stroke(width = sw))
    // Specular shine dot
    drawCircle(
        color = Color.White,
        radius = r * 0.24f,
        center = Offset(center.x - r * 0.28f, center.y - r * 0.28f)
    )
}

// -------------------------------------------------------------------------------------------------
// Handcrafted Musical & Studio Props (Part A: Props 1–12)
// -------------------------------------------------------------------------------------------------

private fun DrawScope.drawPropVinylRecordForeground(frame: BounzyV3FrameContext, hand: Offset) {
    val u = frame.unit
    val center = Offset(hand.x + u * 0.055f, hand.y - u * 0.01f)
    val radius = u * 0.135f
    drawVinylDiscGraphic(
        center = center,
        radius = radius,
        spinDeg = frame.spinDeg * 1.4f,
        labelColor = frame.palette.propPrimary,
        accentColor = frame.palette.antennaStarCore,
        stickerRim = frame.palette.stickerRim,
        inkOutline = frame.palette.inkOutline,
        strokeW = frame.strokeW * 0.68f,
        isDarkMode = frame.isDarkMode
    )
}

private fun DrawScope.drawPropStudioMic(frame: BounzyV3FrameContext, hand: Offset) {
    val u = frame.unit
    val pal = frame.palette
    val sw = frame.strokeW * 0.68f
    val isDrop = frame.mood == BounzyMood.KARAOKE_MIC_DROP
    val dropOffset = if (isDrop) u * 0.09f + abs(sin(frame.bouncePhase)) * u * 0.045f else 0f
    val pivot = Offset(hand.x, hand.y + dropOffset)
    val tilt = if (isDrop) 142f + sin(frame.bouncePhase) * 14f else -28f

    withTransform({
        rotate(degrees = tilt, pivot = pivot)
    }) {
        // Tapered chrome mic handle
        val handleW = u * 0.044f
        val handleH = u * 0.14f
        val handlePath = Path().apply {
            moveTo(pivot.x - handleW * 0.55f, pivot.y - handleH * 0.55f)
            lineTo(pivot.x + handleW * 0.55f, pivot.y - handleH * 0.55f)
            lineTo(pivot.x + handleW * 0.34f, pivot.y + handleH * 0.55f)
            lineTo(pivot.x - handleW * 0.34f, pivot.y + handleH * 0.55f)
            close()
        }
        if (frame.isDarkMode) {
            drawPath(handlePath, pal.stickerRim, style = Stroke(width = sw * 2.0f, join = StrokeJoin.Round))
        }
        drawPath(
            path = handlePath,
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFF282D3B), Color(0xFF59637A), Color(0xFF1C202B)),
                startX = pivot.x - handleW * 0.6f,
                endX = pivot.x + handleW * 0.6f
            )
        )
        drawPath(handlePath, pal.inkOutline, style = Stroke(width = sw, join = StrokeJoin.Round))

        // Glowing EQ indicator ring on mic body
        drawLine(
            color = pal.headphoneRingGlow,
            start = Offset(pivot.x - handleW * 0.42f, pivot.y - handleH * 0.25f),
            end = Offset(pivot.x + handleW * 0.42f, pivot.y - handleH * 0.25f),
            strokeWidth = sw * 0.95f,
            cap = StrokeCap.Round
        )

        // Spherical silver mesh grille head
        val headCenter = Offset(pivot.x, pivot.y - handleH * 0.78f)
        val headR = u * 0.058f
        if (frame.isDarkMode) {
            drawCircle(color = pal.stickerRim, radius = headR + sw, center = headCenter)
        }
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, Color(0xFFD4DCEB), Color(0xFF7B879E)),
                center = Offset(headCenter.x - headR * 0.3f, headCenter.y - headR * 0.3f),
                radius = headR * 1.35f
            ),
            radius = headR,
            center = headCenter
        )
        // Metallic equator band + grille lines
        drawLine(
            color = pal.inkOutline,
            start = Offset(headCenter.x - headR * 0.96f, headCenter.y),
            end = Offset(headCenter.x + headR * 0.96f, headCenter.y),
            strokeWidth = sw * 0.72f
        )
        drawLine(
            color = pal.inkOutline.copy(alpha = 0.52f),
            start = Offset(headCenter.x - headR * 0.72f, headCenter.y - headR * 0.44f),
            end = Offset(headCenter.x + headR * 0.72f, headCenter.y - headR * 0.44f),
            strokeWidth = sw * 0.42f
        )
        drawCircle(color = pal.inkOutline, radius = headR, center = headCenter, style = Stroke(width = sw))
    }
}

private fun DrawScope.drawPropConcertLightstick(frame: BounzyV3FrameContext, hand: Offset) {
    val u = frame.unit
    val pal = frame.palette
    val sw = frame.strokeW * 0.68f
    val waveTilt = 14f + sin(frame.bouncePhase) * 24f

    withTransform({
        rotate(degrees = waveTilt, pivot = hand)
    }) {
        val orbCenter = Offset(hand.x, hand.y - u * 0.145f)
        val orbR = u * 0.072f

        // Volumetric concert beam cone projecting upward from lightstick
        val beamPath = Path().apply {
            moveTo(orbCenter.x - orbR * 0.55f, orbCenter.y)
            lineTo(orbCenter.x - orbR * 2.4f, orbCenter.y - u * 0.28f)
            lineTo(orbCenter.x + orbR * 2.4f, orbCenter.y - u * 0.28f)
            lineTo(orbCenter.x + orbR * 0.55f, orbCenter.y)
            close()
        }
        drawPath(
            path = beamPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, pal.propPrimary.copy(alpha = 0.38f + frame.beatPulse * 0.24f)),
                startY = orbCenter.y - u * 0.28f,
                endY = orbCenter.y
            )
        )

        // Sleek white concert handle
        val handleW = u * 0.036f
        val handleH = u * 0.13f
        if (frame.isDarkMode) {
            drawRoundRect(
                color = pal.stickerRim,
                topLeft = Offset(hand.x - handleW * 0.5f - sw * 0.7f, hand.y - handleH * 0.65f - sw * 0.7f),
                size = Size(handleW + sw * 1.4f, handleH + sw * 1.4f),
                cornerRadius = CornerRadius(handleW * 0.6f, handleW * 0.6f)
            )
        }
        drawRoundRect(
            color = Color(0xFFF6F8FF),
            topLeft = Offset(hand.x - handleW * 0.5f, hand.y - handleH * 0.65f),
            size = Size(handleW, handleH),
            cornerRadius = CornerRadius(handleW * 0.5f, handleW * 0.5f)
        )
        drawRoundRect(
            color = pal.inkOutline,
            topLeft = Offset(hand.x - handleW * 0.5f, hand.y - handleH * 0.65f),
            size = Size(handleW, handleH),
            cornerRadius = CornerRadius(handleW * 0.5f, handleW * 0.5f),
            style = Stroke(width = sw)
        )

        // Glowing crystal dome orb with rotating 4-point idol star core
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, pal.propPrimary.copy(alpha = 0.85f), pal.headphoneRingGlow.copy(alpha = 0.45f)),
                center = orbCenter,
                radius = orbR * 1.45f
            ),
            radius = orbR * 1.45f,
            center = orbCenter
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.92f), pal.propPrimary.copy(alpha = 0.65f)),
                center = Offset(orbCenter.x - orbR * 0.25f, orbCenter.y - orbR * 0.25f),
                radius = orbR * 1.15f
            ),
            radius = orbR,
            center = orbCenter
        )
        rotate(degrees = frame.spinDeg, pivot = orbCenter) {
            drawFourPointStar(
                center = orbCenter,
                outerRadius = orbR * 0.62f,
                innerRadius = orbR * 0.24f,
                fillBrush = Brush.radialGradient(listOf(Color.White, Color(0xFFFFEE58))),
                outlineColor = pal.inkOutline,
                rimColor = Color.Transparent,
                strokeW = sw * 0.45f,
                isDarkMode = false
            )
        }
        drawCircle(color = pal.inkOutline, radius = orbR, center = orbCenter, style = Stroke(width = sw))
    }
}

private fun DrawScope.drawPropElectricGuitar(
    frame: BounzyV3FrameContext,
    leftHand: Offset,
    rightHand: Offset
) {
    val u = frame.unit
    val pal = frame.palette
    val sw = frame.strokeW * 0.68f
    val bodyCenter = Offset(rightHand.x + u * 0.03f, rightHand.y + u * 0.01f)
    val neckAngle = -26f + sin(frame.bouncePhase) * 6f

    withTransform({
        rotate(degrees = neckAngle, pivot = bodyCenter)
    }) {
        // Long guitar neck & fretboard extending past left hand
        val neckLen = u * 0.34f
        val neckH = u * 0.042f
        val neckLeft = bodyCenter.x - neckLen
        if (frame.isDarkMode) {
            drawRoundRect(
                color = pal.stickerRim,
                topLeft = Offset(neckLeft - sw, bodyCenter.y - neckH * 0.5f - sw),
                size = Size(neckLen + sw * 2f, neckH + sw * 2f),
                cornerRadius = CornerRadius(neckH * 0.4f, neckH * 0.4f)
            )
        }
        drawRoundRect(
            color = Color(0xFF4B352A),
            topLeft = Offset(neckLeft, bodyCenter.y - neckH * 0.5f),
            size = Size(neckLen, neckH),
            cornerRadius = CornerRadius(neckH * 0.25f, neckH * 0.25f)
        )
        // Fret inlays
        for (f in 1..4) {
            val fx = neckLeft + neckLen * (f / 5.5f)
            drawCircle(color = Color(0xFFFFF8E1), radius = u * 0.006f, center = Offset(fx, bodyCenter.y))
        }
        drawRoundRect(
            color = pal.inkOutline,
            topLeft = Offset(neckLeft, bodyCenter.y - neckH * 0.5f),
            size = Size(neckLen, neckH),
            cornerRadius = CornerRadius(neckH * 0.25f, neckH * 0.25f),
            style = Stroke(width = sw * 0.85f)
        )

        // Angled rock headstock
        val headPath = Path().apply {
            moveTo(neckLeft + u * 0.01f, bodyCenter.y - neckH * 0.55f)
            lineTo(neckLeft - u * 0.085f, bodyCenter.y - neckH * 0.95f)
            lineTo(neckLeft - u * 0.095f, bodyCenter.y + neckH * 0.55f)
            lineTo(neckLeft + u * 0.01f, bodyCenter.y + neckH * 0.55f)
            close()
        }
        drawPath(headPath, pal.propPrimary)
        drawPath(headPath, pal.inkOutline, style = Stroke(width = sw * 0.85f, join = StrokeJoin.Round))

        // Double-cutaway sculpted electric guitar body
        val gw = u * 0.23f
        val gh = u * 0.165f
        val guitarBody = Path().apply {
            moveTo(bodyCenter.x - gw * 0.45f, bodyCenter.y - gh * 0.18f)
            cubicTo(
                bodyCenter.x - gw * 0.35f, bodyCenter.y - gh * 0.62f,
                bodyCenter.x + gw * 0.08f, bodyCenter.y - gh * 0.56f,
                bodyCenter.x + gw * 0.38f, bodyCenter.y - gh * 0.46f
            )
            cubicTo(
                bodyCenter.x + gw * 0.62f, bodyCenter.y - gh * 0.28f,
                bodyCenter.x + gw * 0.62f, bodyCenter.y + gh * 0.32f,
                bodyCenter.x + gw * 0.38f, bodyCenter.y + gh * 0.48f
            )
            cubicTo(
                bodyCenter.x + gw * 0.06f, bodyCenter.y + gh * 0.62f,
                bodyCenter.x - gw * 0.36f, bodyCenter.y + gh * 0.58f,
                bodyCenter.x - gw * 0.45f, bodyCenter.y + gh * 0.18f
            )
            close()
        }
        if (frame.isDarkMode) {
            drawPath(guitarBody, pal.stickerRim, style = Stroke(width = sw * 2.1f, join = StrokeJoin.Round))
        }
        drawPath(
            path = guitarBody,
            brush = Brush.linearGradient(
                colors = listOf(brightenColor(pal.propPrimary, 0.22f), pal.propPrimary, darkenColor(pal.propPrimary, 0.26f)),
                start = Offset(bodyCenter.x - gw * 0.4f, bodyCenter.y - gh * 0.5f),
                end = Offset(bodyCenter.x + gw * 0.4f, bodyCenter.y + gh * 0.5f)
            )
        )
        // White pearloid pickguard
        drawOval(
            color = Color.White.copy(alpha = 0.88f),
            topLeft = Offset(bodyCenter.x - gw * 0.28f, bodyCenter.y - gh * 0.28f),
            size = Size(gw * 0.48f, gh * 0.56f)
        )
        // Twin chrome humbucker pickups + bridge
        drawRoundRect(
            color = Color(0xFF1F2430),
            topLeft = Offset(bodyCenter.x - gw * 0.14f, bodyCenter.y - gh * 0.20f),
            size = Size(gw * 0.12f, gh * 0.40f),
            cornerRadius = CornerRadius(u * 0.008f, u * 0.008f)
        )
        drawRoundRect(
            color = Color(0xFFD9E1F2),
            topLeft = Offset(bodyCenter.x + gw * 0.08f, bodyCenter.y - gh * 0.20f),
            size = Size(gw * 0.10f, gh * 0.40f),
            cornerRadius = CornerRadius(u * 0.008f, u * 0.008f)
        )
        // Guitar strings glinting across body & neck
        for (s in -1..1) {
            val sy = bodyCenter.y + s * u * 0.011f
            drawLine(
                color = Color.White.copy(alpha = 0.72f),
                start = Offset(neckLeft, sy),
                end = Offset(bodyCenter.x + gw * 0.16f, sy),
                strokeWidth = sw * 0.25f
            )
        }
        drawPath(guitarBody, pal.inkOutline, style = Stroke(width = sw, join = StrokeJoin.Round))
    }

    // Sonic strum vibration arcs around right hand on beat
    if (frame.beatPulse > 0.20f || frame.energy > 0.45f) {
        val sr = u * (0.075f + frame.beatPulse * 0.03f)
        drawArc(
            color = pal.antennaStarCore.copy(alpha = 0.72f),
            startAngle = -55f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = Offset(rightHand.x - sr, rightHand.y - sr),
            size = Size(sr * 2f, sr * 2f),
            style = Stroke(width = sw * 0.75f, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawPropAcousticGuitar(
    frame: BounzyV3FrameContext,
    leftHand: Offset,
    rightHand: Offset
) {
    val u = frame.unit
    val pal = frame.palette
    val sw = frame.strokeW * 0.68f
    val bodyCenter = Offset(rightHand.x + u * 0.02f, rightHand.y + u * 0.02f)

    withTransform({
        rotate(degrees = -20f + sin(frame.swayPhase) * 4f, pivot = bodyCenter)
    }) {
        // Warm wooden neck
        val neckLen = u * 0.30f
        val neckH = u * 0.038f
        drawRoundRect(
            color = Color(0xFF6B4226),
            topLeft = Offset(bodyCenter.x - neckLen, bodyCenter.y - neckH * 0.5f),
            size = Size(neckLen, neckH),
            cornerRadius = CornerRadius(u * 0.01f, u * 0.01f)
        )
        drawRoundRect(
            color = pal.inkOutline,
            topLeft = Offset(bodyCenter.x - neckLen, bodyCenter.y - neckH * 0.5f),
            size = Size(neckLen, neckH),
            cornerRadius = CornerRadius(u * 0.01f, u * 0.01f),
            style = Stroke(width = sw * 0.8f)
        )

        // Figure-8 warm spruce acoustic body
        val lowerR = u * 0.095f
        val upperR = u * 0.072f
        val lowerC = Offset(bodyCenter.x + u * 0.045f, bodyCenter.y)
        val upperC = Offset(bodyCenter.x - u * 0.055f, bodyCenter.y)

        if (frame.isDarkMode) {
            drawCircle(pal.stickerRim, lowerR + sw, lowerC)
            drawCircle(pal.stickerRim, upperR + sw, upperC)
        }
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFF6C278), Color(0xFFD6863C), Color(0xFFA05922)),
                center = Offset(lowerC.x - u * 0.02f, lowerC.y - u * 0.03f),
                radius = lowerR * 1.4f
            ),
            radius = lowerR,
            center = lowerC
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFF6C278), Color(0xFFD6863C)),
                center = upperC,
                radius = upperR * 1.2f
            ),
            radius = upperR,
            center = upperC
        )
        // Acoustic rosette sound-hole
        drawCircle(color = Color(0xFF3A1F10), radius = u * 0.036f, center = Offset(bodyCenter.x - u * 0.015f, bodyCenter.y))
        drawCircle(
            color = Color(0xFFFFE4A8),
            radius = u * 0.044f,
            center = Offset(bodyCenter.x - u * 0.015f, bodyCenter.y),
            style = Stroke(width = sw * 0.45f)
        )
        // Rosewood bridge
        drawRoundRect(
            color = Color(0xFF4A2512),
            topLeft = Offset(bodyCenter.x + u * 0.055f, bodyCenter.y - u * 0.032f),
            size = Size(u * 0.022f, u * 0.064f),
            cornerRadius = CornerRadius(u * 0.006f, u * 0.006f)
        )
        drawCircle(pal.inkOutline, lowerR, lowerC, style = Stroke(width = sw))
        drawCircle(pal.inkOutline, upperR, upperC, style = Stroke(width = sw))
    }
}

private fun DrawScope.drawPropSynthKeytar(
    frame: BounzyV3FrameContext,
    leftHand: Offset,
    rightHand: Offset
) {
    val u = frame.unit
    val pal = frame.palette
    val sw = frame.strokeW * 0.68f
    val center = Offset((leftHand.x + rightHand.x) * 0.5f + u * 0.04f, (leftHand.y + rightHand.y) * 0.5f + u * 0.02f)

    withTransform({
        rotate(degrees = -18f + sin(frame.bouncePhase) * 5f, pivot = center)
    }) {
        val kw = u * 0.36f
        val kh = u * 0.115f
        val left = center.x - kw * 0.5f
        val top = center.y - kh * 0.5f

        val keytarPath = Path().apply {
            moveTo(left - u * 0.10f, top + kh * 0.15f)
            lineTo(left + kw * 0.14f, top)
            lineTo(left + kw, top + kh * 0.06f)
            lineTo(left + kw * 0.94f, top + kh)
            lineTo(left + kw * 0.10f, top + kh)
            lineTo(left - u * 0.10f, top + kh * 0.55f)
            close()
        }
        if (frame.isDarkMode) {
            drawPath(keytarPath, pal.stickerRim, style = Stroke(width = sw * 2.0f, join = StrokeJoin.Round))
        }
        drawPath(
            path = keytarPath,
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFF281D45), pal.propPrimary, Color(0xFF00E5FF)),
                startX = left - u * 0.10f,
                endX = left + kw
            )
        )
        // White & black synth keys strip
        val keysLeft = left + kw * 0.18f
        val keysW = kw * 0.72f
        val keysTop = top + kh * 0.36f
        val keysH = kh * 0.54f
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(keysLeft, keysTop),
            size = Size(keysW, keysH),
            cornerRadius = CornerRadius(u * 0.008f, u * 0.008f)
        )
        val whiteCount = 7
        for (k in 1 until whiteCount) {
            val kx = keysLeft + keysW * (k / whiteCount.toFloat())
            drawLine(
                color = pal.inkOutline.copy(alpha = 0.45f),
                start = Offset(kx, keysTop),
                end = Offset(kx, keysTop + keysH),
                strokeWidth = sw * 0.35f
            )
            if (k != 3) {
                drawRect(
                    color = pal.inkOutline,
                    topLeft = Offset(kx - keysW * 0.032f, keysTop),
                    size = Size(keysW * 0.064f, keysH * 0.56f)
                )
            }
        }
        // Glowing synthwave LED ribbon along top edge
        drawLine(
            color = Color(0xFF00F5FF),
            start = Offset(left + kw * 0.18f, top + kh * 0.18f),
            end = Offset(left + kw * 0.88f, top + kh * 0.18f),
            strokeWidth = sw * 0.72f,
            cap = StrokeCap.Round
        )
        drawPath(keytarPath, pal.inkOutline, style = Stroke(width = sw, join = StrokeJoin.Round))
    }
}

private fun DrawScope.drawPropSaxophone(
    frame: BounzyV3FrameContext,
    leftHand: Offset,
    rightHand: Offset
) {
    val u = frame.unit
    val pal = frame.palette
    val sw = frame.strokeW * 0.68f
    val saxOrigin = Offset(frame.bodyCenter.x + u * 0.03f, frame.bodyCenter.y + frame.bodyHeight * 0.14f)

    // Curved brass J-tube of alto saxophone
    val saxPath = Path().apply {
        moveTo(saxOrigin.x, saxOrigin.y)
        cubicTo(
            saxOrigin.x + u * 0.09f, saxOrigin.y + u * 0.03f,
            saxOrigin.x + u * 0.08f, saxOrigin.y + u * 0.24f,
            saxOrigin.x + u * 0.15f, saxOrigin.y + u * 0.26f
        )
        cubicTo(
            saxOrigin.x + u * 0.23f, saxOrigin.y + u * 0.27f,
            saxOrigin.x + u * 0.25f, saxOrigin.y + u * 0.16f,
            saxOrigin.x + u * 0.26f, saxOrigin.y + u * 0.08f
        )
    }

    if (frame.isDarkMode) {
        drawPath(saxPath, pal.stickerRim, style = Stroke(width = u * 0.056f + sw * 1.4f, cap = StrokeCap.Round))
    }
    drawPath(saxPath, pal.inkOutline, style = Stroke(width = u * 0.056f + sw * 0.55f, cap = StrokeCap.Round))
    drawPath(
        path = saxPath,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFFF39E), Color(0xFFFFC107), Color(0xFFD68600)),
            startY = saxOrigin.y,
            endY = saxOrigin.y + u * 0.28f
        ),
        style = Stroke(width = u * 0.044f, cap = StrokeCap.Round)
    )

    // Flared brass bell opening
    val bellCenter = Offset(saxOrigin.x + u * 0.27f, saxOrigin.y + u * 0.07f)
    rotate(degrees = 16f, pivot = bellCenter) {
        drawOval(
            color = Color(0xFFFFD54F),
            topLeft = Offset(bellCenter.x - u * 0.052f, bellCenter.y - u * 0.028f),
            size = Size(u * 0.104f, u * 0.056f)
        )
        drawOval(
            color = Color(0xFF7A4500),
            topLeft = Offset(bellCenter.x - u * 0.036f, bellCenter.y - u * 0.016f),
            size = Size(u * 0.072f, u * 0.032f)
        )
        drawOval(
            color = pal.inkOutline,
            topLeft = Offset(bellCenter.x - u * 0.052f, bellCenter.y - u * 0.028f),
            size = Size(u * 0.104f, u * 0.056f),
            style = Stroke(width = sw * 0.85f)
        )
    }

    // Pearl key buttons along vertical tube
    for (k in 0..2) {
        drawCircle(
            color = Color.White,
            radius = u * 0.011f,
            center = Offset(saxOrigin.x + u * (0.085f + k * 0.014f), saxOrigin.y + u * (0.10f + k * 0.045f))
        )
    }
}

private fun DrawScope.drawPropViolinAndBow(
    frame: BounzyV3FrameContext,
    leftHand: Offset,
    rightHand: Offset
) {
    val u = frame.unit
    val pal = frame.palette
    val sw = frame.strokeW * 0.66f
    val violinC = Offset(leftHand.x + u * 0.09f, leftHand.y + u * 0.04f)

    withTransform({
        rotate(degrees = 24f, pivot = violinC)
    }) {
        // Varnished mahogany figure-8 violin body
        val rBig = u * 0.068f
        val rSmall = u * 0.052f
        val cBig = Offset(violinC.x + u * 0.035f, violinC.y)
        val cSmall = Offset(violinC.x - u * 0.042f, violinC.y)
        if (frame.isDarkMode) {
            drawCircle(pal.stickerRim, rBig + sw, cBig)
            drawCircle(pal.stickerRim, rSmall + sw, cSmall)
        }
        drawCircle(Color(0xFFC86428), rBig, cBig)
        drawCircle(Color(0xFFD97836), rSmall, cSmall)
        // Ebony fingerboard & tailpiece
        drawLine(
            color = Color(0xFF1D1A1C),
            start = Offset(violinC.x - u * 0.145f, violinC.y),
            end = Offset(violinC.x + u * 0.01f, violinC.y),
            strokeWidth = u * 0.022f,
            cap = StrokeCap.Round
        )
        // Delicate bridge & specular varnish shine
        drawLine(
            color = Color(0xFFFFE8B6),
            start = Offset(violinC.x + u * 0.02f, violinC.y - u * 0.022f),
            end = Offset(violinC.x + u * 0.02f, violinC.y + u * 0.022f),
            strokeWidth = sw * 0.65f
        )
        drawCircle(pal.inkOutline, rBig, cBig, style = Stroke(width = sw * 0.9f))
        drawCircle(pal.inkOutline, rSmall, cSmall, style = Stroke(width = sw * 0.9f))
    }

    // Animated sliding orchestral horsehair bow held in right hand
    val bowEnd = Offset(rightHand.x - u * 0.25f, rightHand.y + u * 0.08f)
    drawLine(
        color = Color(0xFF5D3418),
        start = rightHand,
        end = bowEnd,
        strokeWidth = sw * 0.95f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color(0xFFFDF8EA),
        start = Offset(rightHand.x, rightHand.y + u * 0.012f),
        end = Offset(bowEnd.x, bowEnd.y + u * 0.012f),
        strokeWidth = sw * 0.45f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawPropDrumsticksAndSnare(
    frame: BounzyV3FrameContext,
    leftHand: Offset,
    rightHand: Offset
) {
    val u = frame.unit
    val pal = frame.palette
    val sw = frame.strokeW * 0.68f
    val snareCenter = Offset(frame.bodyCenter.x, frame.bodyCenter.y + frame.bodyHeight * 0.46f)
    val snareW = u * 0.34f
    val snareH = u * 0.11f

    // Mini studio snare drum shell
    if (frame.isDarkMode) {
        drawRoundRect(
            color = pal.stickerRim,
            topLeft = Offset(snareCenter.x - snareW * 0.5f - sw, snareCenter.y - snareH * 0.2f - sw),
            size = Size(snareW + sw * 2f, snareH + sw * 2f),
            cornerRadius = CornerRadius(u * 0.03f, u * 0.03f)
        )
    }
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(darkenColor(pal.propPrimary, 0.22f), pal.propPrimary, brightenColor(pal.propPrimary, 0.2f), pal.propPrimary),
            startX = snareCenter.x - snareW * 0.5f,
            endX = snareCenter.x + snareW * 0.5f
        ),
        topLeft = Offset(snareCenter.x - snareW * 0.5f, snareCenter.y - snareH * 0.1f),
        size = Size(snareW, snareH * 0.9f),
        cornerRadius = CornerRadius(u * 0.025f, u * 0.025f)
    )
    // Drum head oval on top
    drawOval(
        color = Color(0xFFFFFCF2),
        topLeft = Offset(snareCenter.x - snareW * 0.5f, snareCenter.y - snareH * 0.38f),
        size = Size(snareW, snareH * 0.58f)
    )
    drawOval(
        color = pal.inkOutline,
        topLeft = Offset(snareCenter.x - snareW * 0.5f, snareCenter.y - snareH * 0.38f),
        size = Size(snareW, snareH * 0.58f),
        style = Stroke(width = sw)
    )

    // Rapidly alternating wooden drumsticks with nylon tips
    val leftTip = Offset(snareCenter.x - u * 0.045f, snareCenter.y - u * 0.01f + max(0f, sin(frame.bouncePhase)) * u * 0.025f)
    val rightTip = Offset(snareCenter.x + u * 0.045f, snareCenter.y - u * 0.01f + max(0f, -sin(frame.bouncePhase)) * u * 0.025f)
    for ((hand, tip) in listOf(leftHand to leftTip, rightHand to rightTip)) {
        drawLine(color = pal.inkOutline, start = hand, end = tip, strokeWidth = sw * 1.45f, cap = StrokeCap.Round)
        drawLine(color = Color(0xFFE6B678), start = hand, end = tip, strokeWidth = sw * 0.85f, cap = StrokeCap.Round)
        drawCircle(color = Color.White, radius = u * 0.015f, center = tip)
        drawCircle(color = pal.inkOutline, radius = u * 0.015f, center = tip, style = Stroke(width = sw * 0.5f))
    }

    // Impact star burst on rim shot
    if (frame.beatPulse > 0.25f) {
        val hitCenter = if (sin(frame.bouncePhase) >= 0f) leftTip else rightTip
        drawFourPointStar(
            center = Offset(hitCenter.x, hitCenter.y - u * 0.03f),
            outerRadius = u * 0.038f,
            innerRadius = u * 0.014f,
            fillBrush = Brush.radialGradient(listOf(Color.White, Color(0xFFFFEA00))),
            outlineColor = pal.inkOutline,
            rimColor = Color.Transparent,
            strokeW = sw * 0.45f,
            isDarkMode = false
        )
    }
}

private fun DrawScope.drawPropMiniPianoKeys(
    frame: BounzyV3FrameContext,
    leftHand: Offset,
    rightHand: Offset
) {
    val u = frame.unit
    val pal = frame.palette
    val sw = frame.strokeW * 0.66f
    val deckCenter = Offset(frame.bodyCenter.x, frame.bodyCenter.y + frame.bodyHeight * 0.43f)
    val deckW = u * 0.48f
    val deckH = u * 0.115f
    val left = deckCenter.x - deckW * 0.5f
    val top = deckCenter.y - deckH * 0.5f

    if (frame.isDarkMode) {
        drawRoundRect(
            color = pal.stickerRim,
            topLeft = Offset(left - sw, top - sw),
            size = Size(deckW + sw * 2f, deckH + sw * 2f),
            cornerRadius = CornerRadius(u * 0.025f, u * 0.025f)
        )
    }
    // Glossy grand-piano black cabinet
    drawRoundRect(
        color = Color(0xFF1A1E29),
        topLeft = Offset(left, top),
        size = Size(deckW, deckH),
        cornerRadius = CornerRadius(u * 0.022f, u * 0.022f)
    )

    // 8 animated ivory piano keys (active key glows gently in accent color)
    val keyCount = 8
    val padX = u * 0.022f
    val keysW = deckW - padX * 2f
    val keyW = keysW / keyCount
    val activeIdx = ((frame.particleClock * keyCount).toInt()) % keyCount
    for (k in 0 until keyCount) {
        val kx = left + padX + k * keyW
        val isActive = k == activeIdx || (k == (activeIdx + 2) % keyCount && frame.beatPulse > 0.35f)
        drawRoundRect(
            color = if (isActive) pal.headphoneRingGlow else Color(0xFFFFFDF8),
            topLeft = Offset(kx + 0.8f, top + deckH * 0.16f),
            size = Size(keyW - 1.6f, deckH * 0.72f),
            cornerRadius = CornerRadius(u * 0.008f, u * 0.008f)
        )
    }
    // Ebony sharps
    for (k in 0 until keyCount - 1) {
        if (k == 2 || k == 6) continue
        val kx = left + padX + (k + 1) * keyW - keyW * 0.30f
        drawRoundRect(
            color = Color(0xFF13151D),
            topLeft = Offset(kx, top + deckH * 0.14f),
            size = Size(keyW * 0.60f, deckH * 0.44f),
            cornerRadius = CornerRadius(u * 0.006f, u * 0.006f)
        )
    }
    drawRoundRect(
        color = pal.inkOutline,
        topLeft = Offset(left, top),
        size = Size(deckW, deckH),
        cornerRadius = CornerRadius(u * 0.022f, u * 0.022f),
        style = Stroke(width = sw)
    )
}

private fun DrawScope.drawPropCozyMug(frame: BounzyV3FrameContext, hand: Offset) {
    val u = frame.unit
    val pal = frame.palette
    val sw = frame.strokeW * 0.68f
    val mugCenter = Offset(hand.x + u * 0.045f, hand.y - u * 0.01f)
    val mugW = u * 0.125f
    val mugH = u * 0.118f
    val left = mugCenter.x - mugW * 0.5f
    val top = mugCenter.y - mugH * 0.5f

    // Curved ceramic C-handle
    drawArc(
        color = pal.inkOutline,
        startAngle = -85f,
        sweepAngle = 170f,
        useCenter = false,
        topLeft = Offset(left + mugW * 0.72f, top + mugH * 0.18f),
        size = Size(mugW * 0.54f, mugH * 0.62f),
        style = Stroke(width = sw * 1.45f, cap = StrokeCap.Round)
    )
    drawArc(
        color = Color(0xFFFFF5E4),
        startAngle = -85f,
        sweepAngle = 170f,
        useCenter = false,
        topLeft = Offset(left + mugW * 0.72f, top + mugH * 0.18f),
        size = Size(mugW * 0.54f, mugH * 0.62f),
        style = Stroke(width = sw * 0.75f, cap = StrokeCap.Round)
    )

    if (frame.isDarkMode) {
        drawRoundRect(
            color = pal.stickerRim,
            topLeft = Offset(left - sw, top - sw),
            size = Size(mugW + sw * 2f, mugH + sw * 2f),
            cornerRadius = CornerRadius(u * 0.028f, u * 0.028f)
        )
    }
    // Warm cream ceramic mug body
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0xFFFFFBF2), Color(0xFFFFEBD0), Color(0xFFE6C8A0)),
            startX = left,
            endX = left + mugW
        ),
        topLeft = Offset(left, top),
        size = Size(mugW, mugH),
        cornerRadius = CornerRadius(u * 0.024f, u * 0.024f)
    )
    // Coffee liquid rim oval on top
    drawOval(
        color = Color(0xFF6B3E26),
        topLeft = Offset(left + mugW * 0.08f, top - mugH * 0.10f),
        size = Size(mugW * 0.84f, mugH * 0.24f)
    )
    // Cute tiny heart printed on mug front
    drawHeartShape(
        center = Offset(mugCenter.x, mugCenter.y + mugH * 0.08f),
        sizePx = u * 0.042f,
        fillBrush = Brush.verticalGradient(listOf(Color(0xFFFF7A9E), Color(0xFFE83E6B))),
        outlineColor = Color.Transparent,
        strokeW = 0f
    )
    drawRoundRect(
        color = pal.inkOutline,
        topLeft = Offset(left, top),
        size = Size(mugW, mugH),
        cornerRadius = CornerRadius(u * 0.024f, u * 0.024f),
        style = Stroke(width = sw)
    )

    // Rising sinusoidal aromatic steam curls above mug
    for (s in -1..1) {
        val phase = (frame.particleClock + (s + 1) * 0.33f) % 1f
        val sx = mugCenter.x + s * u * 0.028f
        val syBase = top - u * 0.02f - phase * u * 0.05f
        val steamAlpha = (1f - phase) * 0.72f
        val steamPath = Path().apply {
            moveTo(sx, syBase)
            cubicTo(
                sx - u * 0.018f, syBase - u * 0.03f,
                sx + u * 0.018f, syBase - u * 0.06f,
                sx, syBase - u * 0.09f
            )
        }
        drawPath(
            path = steamPath,
            color = Color.White.copy(alpha = steamAlpha),
            style = Stroke(width = sw * 0.58f, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawPropMiniDjDeck(
    frame: BounzyV3FrameContext,
    leftHand: Offset,
    rightHand: Offset
) {
    val u = frame.unit
    val pal = frame.palette
    val sw = frame.strokeW * 0.68f
    val deckCenter = Offset(frame.bodyCenter.x, frame.bodyCenter.y + frame.bodyHeight * 0.44f)
    val deckW = u * 0.50f
    val deckH = u * 0.135f
    val left = deckCenter.x - deckW * 0.5f
    val top = deckCenter.y - deckH * 0.5f

    if (frame.isDarkMode) {
        drawRoundRect(
            color = pal.stickerRim,
            topLeft = Offset(left - sw, top - sw),
            size = Size(deckW + sw * 2f, deckH + sw * 2f),
            cornerRadius = CornerRadius(u * 0.03f, u * 0.03f)
        )
    }
    // Matte studio DJ console chassis
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF2B3142), Color(0xFF151822)),
            startY = top,
            endY = top + deckH
        ),
        topLeft = Offset(left, top),
        size = Size(deckW, deckH),
        cornerRadius = CornerRadius(u * 0.026f, u * 0.026f)
    )

    // Dual spinning jog platters with glowing cue markers
    val jogR = deckH * 0.36f
    for ((idx, side) in listOf(-1f, 1f).withIndex()) {
        val jc = Offset(deckCenter.x + side * deckW * 0.30f, deckCenter.y)
        drawCircle(color = Color(0xFF0E1017), radius = jogR, center = jc)
        drawCircle(
            color = if (idx == 0) Color(0xFF00F5FF) else Color(0xFFFF40C8),
            radius = jogR * 0.84f,
            center = jc,
            style = Stroke(width = sw * 0.55f)
        )
        val cueAngle = (frame.spinDeg * (if (idx == 0) 1.6f else -1.1f)) * (PI / 180.0)
        drawLine(
            color = Color.White,
            start = jc,
            end = Offset(jc.x + cos(cueAngle).toFloat() * jogR * 0.72f, jc.y + sin(cueAngle).toFloat() * jogR * 0.72f),
            strokeWidth = sw * 0.52f,
            cap = StrokeCap.Round
        )
    }

    // Center mixer crossfader & glowing RGB performance pads
    val padColors = listOf(Color(0xFF00F5FF), Color(0xFFFF40C8), Color(0xFFCCFF00), Color(0xFFFF9800))
    for (p in 0..3) {
        val px = deckCenter.x - u * 0.044f + (p % 2) * u * 0.052f
        val py = top + deckH * (0.20f + (p / 2) * 0.28f)
        drawRoundRect(
            color = padColors[p].copy(alpha = if (p == (frame.particleClock * 4).toInt() % 4) 1f else 0.55f),
            topLeft = Offset(px, py),
            size = Size(u * 0.036f, u * 0.022f),
            cornerRadius = CornerRadius(u * 0.005f, u * 0.005f)
        )
    }
    // Crossfader track & thumb
    val xfY = top + deckH * 0.80f
    drawLine(
        color = Color(0xFF6B7794),
        start = Offset(deckCenter.x - u * 0.048f, xfY),
        end = Offset(deckCenter.x + u * 0.048f, xfY),
        strokeWidth = sw * 0.52f,
        cap = StrokeCap.Round
    )
    val xfPos = deckCenter.x + sin(frame.bouncePhase) * u * 0.032f
    drawRoundRect(
        color = Color.White,
        topLeft = Offset(xfPos - u * 0.012f, xfY - u * 0.016f),
        size = Size(u * 0.024f, u * 0.032f),
        cornerRadius = CornerRadius(u * 0.004f, u * 0.004f)
    )

    drawRoundRect(
        color = pal.inkOutline,
        topLeft = Offset(left, top),
        size = Size(deckW, deckH),
        cornerRadius = CornerRadius(u * 0.026f, u * 0.026f),
        style = Stroke(width = sw)
    )
}

// -------------------------------------------------------------------------------------------------
// Handcrafted Musical & Studio Props (Part B: Props 13–24)
// -------------------------------------------------------------------------------------------------

private fun DrawScope.drawPropCassetteTape(frame: BounzyV3FrameContext, hand: Offset) {
    val u = frame.unit
    val pal = frame.palette
    val sw = frame.strokeW * 0.66f
    val center = Offset(hand.x + u * 0.045f, hand.y - u * 0.01f)
    val cw = u * 0.215f
    val ch = u * 0.135f
    val left = center.x - cw * 0.5f
    val top = center.y - ch * 0.5f

    withTransform({
        rotate(degrees = -12f + sin(frame.bouncePhase) * 8f, pivot = center)
    }) {
        if (frame.isDarkMode) {
            drawRoundRect(
                color = pal.stickerRim,
                topLeft = Offset(left - sw, top - sw),
                size = Size(cw + sw * 2f, ch + sw * 2f),
                cornerRadius = CornerRadius(u * 0.024f, u * 0.024f)
            )
        }
        // Translucent smoked cassette shell
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF333B52), Color(0xFF1A1F2E)),
                startY = top,
                endY = top + ch
            ),
            topLeft = Offset(left, top),
            size = Size(cw, ch),
            cornerRadius = CornerRadius(u * 0.020f, u * 0.020f)
        )
        // Retro striped paper cassette label
        drawRoundRect(
            color = Color(0xFFFFF8E7),
            topLeft = Offset(left + cw * 0.08f, top + ch * 0.12f),
            size = Size(cw * 0.84f, ch * 0.62f),
            cornerRadius = CornerRadius(u * 0.012f, u * 0.012f)
        )
        drawRect(
            color = pal.propPrimary,
            topLeft = Offset(left + cw * 0.08f, top + ch * 0.12f),
            size = Size(cw * 0.84f, ch * 0.16f)
        )
        // Magnetic tape window + twin spinning toothed hubs
        val winW = cw * 0.56f
        val winH = ch * 0.26f
        drawRoundRect(
            color = Color(0xFF151924),
            topLeft = Offset(center.x - winW * 0.5f, top + ch * 0.36f),
            size = Size(winW, winH),
            cornerRadius = CornerRadius(winH * 0.45f, winH * 0.45f)
        )
        for (side in listOf(-1f, 1f)) {
            val hubC = Offset(center.x + side * cw * 0.17f, top + ch * 0.49f)
            val hubR = ch * 0.11f
            drawCircle(color = Color.White, radius = hubR, center = hubC)
            val spokeAng = frame.spinDeg * (PI / 180.0)
            for (sp in 0..2) {
                val a = spokeAng + sp * (2.0 * PI / 3.0)
                drawLine(
                    color = pal.inkOutline,
                    start = hubC,
                    end = Offset(hubC.x + cos(a).toFloat() * hubR * 0.85f, hubC.y + sin(a).toFloat() * hubR * 0.85f),
                    strokeWidth = sw * 0.42f
                )
            }
        }
        // Bottom trapezoidal tape head bay
        val bayPath = Path().apply {
            moveTo(left + cw * 0.22f, top + ch)
            lineTo(left + cw * 0.28f, top + ch * 0.80f)
            lineTo(left + cw * 0.72f, top + ch * 0.80f)
            lineTo(left + cw * 0.78f, top + ch)
            close()
        }
        drawPath(bayPath, Color(0xFF10131C))
        drawRoundRect(
            color = pal.inkOutline,
            topLeft = Offset(left, top),
            size = Size(cw, ch),
            cornerRadius = CornerRadius(u * 0.020f, u * 0.020f),
            style = Stroke(width = sw)
        )
    }
}

private fun DrawScope.drawPropBoombox(
    frame: BounzyV3FrameContext,
    leftHand: Offset,
    rightHand: Offset
) {
    val u = frame.unit
    val pal = frame.palette
    val sw = frame.strokeW * 0.68f
    val center = Offset(frame.bodyCenter.x, frame.bodyCenter.y + frame.bodyHeight * 0.42f)
    val bw = u * 0.44f
    val bh = u * 0.175f
    val left = center.x - bw * 0.5f
    val top = center.y - bh * 0.5f
    val beatBump = 1f + frame.beatPulse * 0.14f

    // Chrome top carry handle
    val handlePath = Path().apply {
        moveTo(left + bw * 0.22f, top)
        lineTo(left + bw * 0.22f, top - u * 0.045f)
        lineTo(left + bw * 0.78f, top - u * 0.045f)
        lineTo(left + bw * 0.78f, top)
    }
    drawPath(handlePath, pal.inkOutline, style = Stroke(width = sw * 1.45f, join = StrokeJoin.Round, cap = StrokeCap.Round))
    drawPath(handlePath, Color(0xFFD5DFF0), style = Stroke(width = sw * 0.65f, join = StrokeJoin.Round, cap = StrokeCap.Round))

    if (frame.isDarkMode) {
        drawRoundRect(
            color = pal.stickerRim,
            topLeft = Offset(left - sw, top - sw),
            size = Size(bw + sw * 2f, bh + sw * 2f),
            cornerRadius = CornerRadius(u * 0.028f, u * 0.028f)
        )
    }
    // Boombox metal cabinet
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF424A60), Color(0xFF212635)),
            startY = top,
            endY = top + bh
        ),
        topLeft = Offset(left, top),
        size = Size(bw, bh),
        cornerRadius = CornerRadius(u * 0.024f, u * 0.024f)
    )

    // Twin beat-pulsing bass woofers
    val wooferR = bh * 0.34f * beatBump
    for (side in listOf(-1f, 1f)) {
        val wc = Offset(center.x + side * bw * 0.31f, center.y + bh * 0.04f)
        drawCircle(color = Color(0xFF10131C), radius = wooferR, center = wc)
        drawCircle(
            color = pal.headphoneRingGlow,
            radius = wooferR * 0.78f,
            center = wc,
            style = Stroke(width = sw * 0.62f)
        )
        drawCircle(color = Color(0xFF394259), radius = wooferR * 0.36f, center = wc)
        drawCircle(color = Color.White.copy(alpha = 0.75f), radius = wooferR * 0.12f, center = Offset(wc.x - wooferR * 0.14f, wc.y - wooferR * 0.14f))
    }

    // Center glowing LED VU meter strip & cassette door
    val eqW = bw * 0.24f
    drawRoundRect(
        color = Color(0xFF0E111A),
        topLeft = Offset(center.x - eqW * 0.5f, top + bh * 0.18f),
        size = Size(eqW, bh * 0.24f),
        cornerRadius = CornerRadius(u * 0.008f, u * 0.008f)
    )
    for (seg in 0..4) {
        val sx = center.x - eqW * 0.42f + seg * (eqW * 0.18f)
        val lit = (seg / 4f) <= (0.45f + frame.beatPulse * 0.55f)
        drawRect(
            color = if (lit) (if (seg >= 4) Color(0xFFFF4060) else Color(0xFF00F5B8)) else Color(0xFF283044),
            topLeft = Offset(sx, top + bh * 0.24f),
            size = Size(eqW * 0.13f, bh * 0.12f)
        )
    }
    drawRoundRect(
        color = Color(0xFF161A26),
        topLeft = Offset(center.x - eqW * 0.45f, top + bh * 0.50f),
        size = Size(eqW * 0.90f, bh * 0.34f),
        cornerRadius = CornerRadius(u * 0.008f, u * 0.008f)
    )

    drawRoundRect(
        color = pal.inkOutline,
        topLeft = Offset(left, top),
        size = Size(bw, bh),
        cornerRadius = CornerRadius(u * 0.024f, u * 0.024f),
        style = Stroke(width = sw)
    )
}

private fun DrawScope.drawPropTrophyCup(frame: BounzyV3FrameContext, hand: Offset) {
    val u = frame.unit
    val pal = frame.palette
    val sw = frame.strokeW * 0.68f
    val basePos = Offset(hand.x + u * 0.01f, hand.y - u * 0.02f)

    withTransform({
        rotate(degrees = 10f + sin(frame.bouncePhase) * 8f, pivot = basePos)
    }) {
        val cupTopY = basePos.y - u * 0.175f
        val cupW = u * 0.135f
        val cupH = u * 0.115f

        // Curved trophy ear handles
        for (side in listOf(-1f, 1f)) {
            drawArc(
                color = Color(0xFFFFCA28),
                startAngle = if (side < 0f) 95f else -85f,
                sweepAngle = 170f,
                useCenter = false,
                topLeft = Offset(basePos.x + side * cupW * 0.36f - u * 0.03f, cupTopY + cupH * 0.16f),
                size = Size(u * 0.06f, cupH * 0.62f),
                style = Stroke(width = sw * 1.15f, cap = StrokeCap.Round)
            )
        }

        // Sculpted golden chalice path
        val chalice = Path().apply {
            moveTo(basePos.x - cupW * 0.50f, cupTopY)
            lineTo(basePos.x + cupW * 0.50f, cupTopY)
            cubicTo(
                basePos.x + cupW * 0.46f, cupTopY + cupH * 0.82f,
                basePos.x + cupW * 0.16f, cupTopY + cupH,
                basePos.x + cupW * 0.12f, cupTopY + cupH
            )
            lineTo(basePos.x + cupW * 0.12f, basePos.y - u * 0.025f)
            lineTo(basePos.x + cupW * 0.36f, basePos.y)
            lineTo(basePos.x - cupW * 0.36f, basePos.y)
            lineTo(basePos.x - cupW * 0.12f, basePos.y - u * 0.025f)
            lineTo(basePos.x - cupW * 0.12f, cupTopY + cupH)
            cubicTo(
                basePos.x - cupW * 0.16f, cupTopY + cupH,
                basePos.x - cupW * 0.46f, cupTopY + cupH * 0.82f,
                basePos.x - cupW * 0.50f, cupTopY
            )
            close()
        }
        if (frame.isDarkMode) {
            drawPath(chalice, pal.stickerRim, style = Stroke(width = sw * 2.0f, join = StrokeJoin.Round))
        }
        drawPath(
            path = chalice,
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFFE09200), Color(0xFFFFF08A), Color(0xFFFFC107), Color(0xFFCC7A00)),
                startX = basePos.x - cupW * 0.5f,
                endX = basePos.x + cupW * 0.5f
            )
        )
        // Engraved star emblem on chalice front
        drawFourPointStar(
            center = Offset(basePos.x, cupTopY + cupH * 0.44f),
            outerRadius = u * 0.028f,
            innerRadius = u * 0.011f,
            fillBrush = Brush.radialGradient(listOf(Color.White, Color(0xFFFFF59D))),
            outlineColor = pal.inkOutline,
            rimColor = Color.Transparent,
            strokeW = sw * 0.42f,
            isDarkMode = false
        )
        drawPath(chalice, pal.inkOutline, style = Stroke(width = sw, join = StrokeJoin.Round))
    }
}

private fun DrawScope.drawPropConductorBaton(frame: BounzyV3FrameContext, hand: Offset) {
    val u = frame.unit
    val pal = frame.palette
    val sw = frame.strokeW * 0.65f
    val tip = Offset(hand.x + u * 0.14f + sin(frame.swayPhase * 2f) * u * 0.04f, hand.y - u * 0.17f + cos(frame.swayPhase) * u * 0.04f)

    // Luminous maestro sweep trail tracing figure-8 music ribbon behind baton tip
    val ribbonPath = Path().apply {
        moveTo(tip.x - u * 0.15f, tip.y + u * 0.02f)
        cubicTo(
            tip.x - u * 0.08f, tip.y - u * 0.09f,
            tip.x + u * 0.02f, tip.y + u * 0.08f,
            tip.x, tip.y
        )
    }
    drawPath(
        path = ribbonPath,
        brush = Brush.horizontalGradient(
            colors = listOf(Color.Transparent, pal.antennaStarGlow.copy(alpha = 0.72f), Color.White),
            startX = tip.x - u * 0.15f,
            endX = tip.x
        ),
        style = Stroke(width = sw * 0.95f, cap = StrokeCap.Round)
    )

    // Cork grip + sleek white conductor baton
    drawLine(color = pal.inkOutline, start = hand, end = tip, strokeWidth = sw * 1.35f, cap = StrokeCap.Round)
    drawLine(color = Color.White, start = hand, end = tip, strokeWidth = sw * 0.72f, cap = StrokeCap.Round)
    drawCircle(color = Color(0xFFD69F68), radius = u * 0.018f, center = hand)

    // Twinkling star at baton tip
    drawFourPointStar(
        center = tip,
        outerRadius = u * 0.032f,
        innerRadius = u * 0.012f,
        fillBrush = Brush.radialGradient(listOf(Color.White, pal.antennaStarCore)),
        outlineColor = Color.Transparent,
        rimColor = Color.Transparent,
        strokeW = 0f,
        isDarkMode = false
    )
}

private fun DrawScope.drawPropOpenBook(
    frame: BounzyV3FrameContext,
    leftHand: Offset,
    rightHand: Offset
) {
    val u = frame.unit
    val pal = frame.palette
    val sw = frame.strokeW * 0.66f
    val center = Offset((leftHand.x + rightHand.x) * 0.5f, (leftHand.y + rightHand.y) * 0.5f + u * 0.02f)
    val bookW = u * 0.34f
    val bookH = u * 0.155f

    val leftPage = Path().apply {
        moveTo(center.x, center.y - bookH * 0.42f)
        quadraticTo(center.x - bookW * 0.25f, center.y - bookH * 0.60f, center.x - bookW * 0.50f, center.y - bookH * 0.38f)
        lineTo(center.x - bookW * 0.46f, center.y + bookH * 0.44f)
        quadraticTo(center.x - bookW * 0.22f, center.y + bookH * 0.28f, center.x, center.y + bookH * 0.48f)
        close()
    }
    val rightPage = Path().apply {
        moveTo(center.x, center.y - bookH * 0.42f)
        quadraticTo(center.x + bookW * 0.25f, center.y - bookH * 0.60f, center.x + bookW * 0.50f, center.y - bookH * 0.38f)
        lineTo(center.x + bookW * 0.46f, center.y + bookH * 0.44f)
        quadraticTo(center.x + bookW * 0.22f, center.y + bookH * 0.28f, center.x, center.y + bookH * 0.48f)
        close()
    }

    // Hardcover backing cover
    drawRoundRect(
        color = pal.propPrimary,
        topLeft = Offset(center.x - bookW * 0.54f, center.y - bookH * 0.36f),
        size = Size(bookW * 1.08f, bookH * 0.88f),
        cornerRadius = CornerRadius(u * 0.018f, u * 0.018f)
    )
    drawRoundRect(
        color = pal.inkOutline,
        topLeft = Offset(center.x - bookW * 0.54f, center.y - bookH * 0.36f),
        size = Size(bookW * 1.08f, bookH * 0.88f),
        cornerRadius = CornerRadius(u * 0.018f, u * 0.018f),
        style = Stroke(width = sw)
    )

    // Cream fanned paper pages
    drawPath(leftPage, Color(0xFFFFFDF6))
    drawPath(rightPage, Color(0xFFF6F1E2))

    // Printed lyric lines on pages
    for (line in 0..2) {
        val ly = center.y - bookH * 0.18f + line * bookH * 0.18f
        drawLine(
            color = pal.inkOutline.copy(alpha = 0.34f),
            start = Offset(center.x - bookW * 0.38f, ly),
            end = Offset(center.x - bookW * 0.10f, ly),
            strokeWidth = sw * 0.45f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = pal.inkOutline.copy(alpha = 0.34f),
            start = Offset(center.x + bookW * 0.10f, ly),
            end = Offset(center.x + bookW * 0.38f, ly),
            strokeWidth = sw * 0.45f,
            cap = StrokeCap.Round
        )
    }

    drawPath(leftPage, pal.inkOutline, style = Stroke(width = sw * 0.85f, join = StrokeJoin.Round))
    drawPath(rightPage, pal.inkOutline, style = Stroke(width = sw * 0.85f, join = StrokeJoin.Round))
}

private fun DrawScope.drawPropMagnifyingGlass(frame: BounzyV3FrameContext, hand: Offset) {
    val u = frame.unit
    val pal = frame.palette
    val sw = frame.strokeW * 0.70f
    val lensCenter = Offset(hand.x + u * 0.065f, hand.y - u * 0.105f)
    val lensR = u * 0.088f

    // Wooden handle from hand to lens rim
    drawLine(
        color = pal.inkOutline,
        start = Offset(hand.x - u * 0.01f, hand.y + u * 0.02f),
        end = Offset(lensCenter.x - lensR * 0.55f, lensCenter.y + lensR * 0.72f),
        strokeWidth = sw * 2.1f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color(0xFF96633B),
        start = Offset(hand.x - u * 0.01f, hand.y + u * 0.02f),
        end = Offset(lensCenter.x - lensR * 0.55f, lensCenter.y + lensR * 0.72f),
        strokeWidth = sw * 1.15f,
        cap = StrokeCap.Round
    )

    if (frame.isDarkMode) {
        drawCircle(color = pal.stickerRim, radius = lensR + sw * 1.2f, center = lensCenter, style = Stroke(width = sw * 1.6f))
    }
    // Translucent cyan-tinted magnifying glass lens
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.55f), Color(0xFF8BE4FF).copy(alpha = 0.36f)),
            center = Offset(lensCenter.x - lensR * 0.25f, lensCenter.y - lensR * 0.25f),
            radius = lensR * 1.2f
        ),
        radius = lensR,
        center = lensCenter
    )
    // Specular curved arc reflection inside lens
    drawArc(
        color = Color.White.copy(alpha = 0.85f),
        startAngle = 205f,
        sweepAngle = 68f,
        useCenter = false,
        topLeft = Offset(lensCenter.x - lensR * 0.70f, lensCenter.y - lensR * 0.70f),
        size = Size(lensR * 1.40f, lensR * 1.40f),
        style = Stroke(width = sw * 0.68f, cap = StrokeCap.Round)
    )
    // Brushed metallic rim
    drawCircle(color = Color(0xFFD6DFEE), radius = lensR, center = lensCenter, style = Stroke(width = sw * 1.35f))
    drawCircle(color = pal.inkOutline, radius = lensR + sw * 0.4f, center = lensCenter, style = Stroke(width = sw * 0.65f))
}

private fun DrawScope.drawPropArtistPaletteAndBrush(
    frame: BounzyV3FrameContext,
    leftHand: Offset,
    rightHand: Offset
) {
    val u = frame.unit
    val pal = frame.palette
    val sw = frame.strokeW * 0.66f

    // Wooden studio artist palette held in left hand
    val palCenter = Offset(leftHand.x - u * 0.045f, leftHand.y + u * 0.01f)
    val palRx = u * 0.11f
    val palRy = u * 0.082f
    if (frame.isDarkMode) {
        drawOval(
            color = pal.stickerRim,
            topLeft = Offset(palCenter.x - palRx - sw, palCenter.y - palRy - sw),
            size = Size((palRx + sw) * 2f, (palRy + sw) * 2f)
        )
    }
    drawOval(
        color = Color(0xFFEBC388),
        topLeft = Offset(palCenter.x - palRx, palCenter.y - palRy),
        size = Size(palRx * 2f, palRy * 2f)
    )
    drawOval(
        color = pal.inkOutline,
        topLeft = Offset(palCenter.x - palRx, palCenter.y - palRy),
        size = Size(palRx * 2f, palRy * 2f),
        style = Stroke(width = sw)
    )
    // Five vivid studio paint dabs
    val paintColors = listOf(
        Color(0xFFFF4D6D),
        Color(0xFFFFCA28),
        Color(0xFF4BE3B0),
        Color(0xFF38BDF8),
        Color(0xFFC084FC)
    )
    for ((i, pc) in paintColors.withIndex()) {
        val ang = (-145f + i * 48f) * (PI / 180.0)
        drawCircle(
            color = pc,
            radius = u * 0.017f,
            center = Offset(palCenter.x + cos(ang).toFloat() * palRx * 0.62f, palCenter.y + sin(ang).toFloat() * palRy * 0.58f)
        )
    }

    // Dipped artist paintbrush held in right hand with neon stroke flourish
    val brushTip = Offset(rightHand.x + u * 0.11f, rightHand.y - u * 0.13f)
    drawLine(color = pal.inkOutline, start = Offset(rightHand.x - u * 0.02f, rightHand.y + u * 0.03f), end = brushTip, strokeWidth = sw * 1.45f, cap = StrokeCap.Round)
    drawLine(color = Color(0xFFD6914F), start = Offset(rightHand.x - u * 0.02f, rightHand.y + u * 0.03f), end = brushTip, strokeWidth = sw * 0.82f, cap = StrokeCap.Round)
    drawCircle(color = pal.headphoneRingGlow, radius = u * 0.024f, center = brushTip)
    drawCircle(color = pal.inkOutline, radius = u * 0.024f, center = brushTip, style = Stroke(width = sw * 0.55f))
}

private fun DrawScope.drawPropGamepadController(
    frame: BounzyV3FrameContext,
    leftHand: Offset,
    rightHand: Offset
) {
    val u = frame.unit
    val pal = frame.palette
    val sw = frame.strokeW * 0.66f
    val center = Offset((leftHand.x + rightHand.x) * 0.5f, (leftHand.y + rightHand.y) * 0.5f + u * 0.01f)
    val gw = u * 0.30f
    val gh = u * 0.135f
    val left = center.x - gw * 0.5f
    val top = center.y - gh * 0.5f

    if (frame.isDarkMode) {
        drawRoundRect(
            color = pal.stickerRim,
            topLeft = Offset(left - sw, top - sw),
            size = Size(gw + sw * 2f, gh + sw * 2f),
            cornerRadius = CornerRadius(gh * 0.55f, gh * 0.55f)
        )
    }
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF333B52), Color(0xFF1A1F2E)),
            startY = top,
            endY = top + gh
        ),
        topLeft = Offset(left, top),
        size = Size(gw, gh),
        cornerRadius = CornerRadius(gh * 0.48f, gh * 0.48f)
    )

    // Left D-Pad cross
    val dpadC = Offset(center.x - gw * 0.25f, center.y)
    drawLine(color = Color(0xFFE2E8F0), start = Offset(dpadC.x - u * 0.028f, dpadC.y), end = Offset(dpadC.x + u * 0.028f, dpadC.y), strokeWidth = sw * 1.15f, cap = StrokeCap.Round)
    drawLine(color = Color(0xFFE2E8F0), start = Offset(dpadC.x, dpadC.y - u * 0.028f), end = Offset(dpadC.x, dpadC.y + u * 0.028f), strokeWidth = sw * 1.15f, cap = StrokeCap.Round)

    // Right glowing ABXY action buttons
    val abxyC = Offset(center.x + gw * 0.25f, center.y)
    val btnOffset = u * 0.022f
    val btnR = u * 0.012f
    drawCircle(color = Color(0xFF4BE3B0), radius = btnR, center = Offset(abxyC.x, abxyC.y + btnOffset))
    drawCircle(color = Color(0xFFFF4D6D), radius = btnR, center = Offset(abxyC.x + btnOffset, abxyC.y))
    drawCircle(color = Color(0xFF38BDF8), radius = btnR, center = Offset(abxyC.x - btnOffset, abxyC.y))
    drawCircle(color = Color(0xFFFFD84D), radius = btnR, center = Offset(abxyC.x, abxyC.y - btnOffset))

    drawRoundRect(
        color = pal.inkOutline,
        topLeft = Offset(left, top),
        size = Size(gw, gh),
        cornerRadius = CornerRadius(gh * 0.48f, gh * 0.48f),
        style = Stroke(width = sw)
    )
}

private fun DrawScope.drawPropBroadcastMic(frame: BounzyV3FrameContext, hand: Offset) {
    val u = frame.unit
    val pal = frame.palette
    val sw = frame.strokeW * 0.68f
    val center = Offset(hand.x + u * 0.04f, hand.y - u * 0.07f)
    val mw = u * 0.095f
    val mh = u * 0.14f

    // Glowing ON-AIR red beacon pulse behind retro broadcast capsule
    val beaconAlpha = 0.40f + 0.45f * abs(sin(frame.bouncePhase))
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFF2E55).copy(alpha = beaconAlpha), Color.Transparent),
            center = Offset(center.x, center.y - mh * 0.55f),
            radius = u * 0.095f
        ),
        radius = u * 0.095f,
        center = Offset(center.x, center.y - mh * 0.55f)
    )

    if (frame.isDarkMode) {
        drawRoundRect(
            color = pal.stickerRim,
            topLeft = Offset(center.x - mw * 0.5f - sw, center.y - mh * 0.5f - sw),
            size = Size(mw + sw * 2f, mh + sw * 2f),
            cornerRadius = CornerRadius(mw * 0.55f, mw * 0.55f)
        )
    }
    // Retro chrome pill broadcast microphone
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0xFF9EAAC2), Color.White, Color(0xFF7B879E)),
            startX = center.x - mw * 0.5f,
            endX = center.x + mw * 0.5f
        ),
        topLeft = Offset(center.x - mw * 0.5f, center.y - mh * 0.5f),
        size = Size(mw, mh),
        cornerRadius = CornerRadius(mw * 0.5f, mw * 0.5f)
    )
    // Horizontal chrome acoustic grille louvers
    for (g in -2..2) {
        val gy = center.y + g * mh * 0.14f
        drawLine(
            color = pal.inkOutline.copy(alpha = 0.65f),
            start = Offset(center.x - mw * 0.36f, gy),
            end = Offset(center.x + mw * 0.36f, gy),
            strokeWidth = sw * 0.48f,
            cap = StrokeCap.Round
        )
    }
    drawRoundRect(
        color = pal.inkOutline,
        topLeft = Offset(center.x - mw * 0.5f, center.y - mh * 0.5f),
        size = Size(mw, mh),
        cornerRadius = CornerRadius(mw * 0.5f, mw * 0.5f),
        style = Stroke(width = sw)
    )
    // Red ON-AIR LED jewel at crown
    drawCircle(color = Color(0xFFFF2E55), radius = u * 0.018f, center = Offset(center.x, center.y - mh * 0.56f))
}

private fun DrawScope.drawPropRadarBeamOrb(frame: BounzyV3FrameContext, hand: Offset) {
    val u = frame.unit
    val pal = frame.palette
    val sw = frame.strokeW * 0.66f
    val orbCenter = Offset(hand.x + u * 0.06f, hand.y - u * 0.06f)
    val orbR = u * 0.068f * (1f + frame.beatPulse * 0.18f)

    // Luminous transfer beam bloom
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, pal.headphoneRingGlow.copy(alpha = 0.78f), Color.Transparent),
            center = orbCenter,
            radius = orbR * 2.1f
        ),
        radius = orbR * 2.1f,
        center = orbCenter
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, pal.headphoneRingGlow, pal.propPrimary),
            center = Offset(orbCenter.x - orbR * 0.25f, orbCenter.y - orbR * 0.25f),
            radius = orbR * 1.15f
        ),
        radius = orbR,
        center = orbCenter
    )
    // Musical note symbol embedded inside orb
    drawMusicNote(
        center = orbCenter,
        scale = u * 0.052f,
        color = pal.inkOutline,
        strokeW = sw * 0.72f
    )
    drawCircle(color = pal.inkOutline, radius = orbR, center = orbCenter, style = Stroke(width = sw))
}

private fun DrawScope.drawPropRocketParcel(frame: BounzyV3FrameContext, hand: Offset) {
    val u = frame.unit
    val pal = frame.palette
    val sw = frame.strokeW * 0.66f
    val rCenter = Offset(hand.x + u * 0.075f, hand.y - u * 0.085f)

    withTransform({
        rotate(degrees = 32f + sin(frame.bouncePhase) * 6f, pivot = rCenter)
    }) {
        val rw = u * 0.092f
        val rh = u * 0.175f

        // Thruster exhaust flame
        val flameH = u * (0.065f + abs(sin(frame.bouncePhase * 2f)) * 0.035f)
        val flame = Path().apply {
            moveTo(rCenter.x - rw * 0.28f, rCenter.y + rh * 0.44f)
            lineTo(rCenter.x, rCenter.y + rh * 0.44f + flameH)
            lineTo(rCenter.x + rw * 0.28f, rCenter.y + rh * 0.44f)
            close()
        }
        drawPath(flame, Brush.verticalGradient(listOf(Color(0xFFFFEE58), Color(0xFFFF5722))))

        // Side fins
        for (side in listOf(-1f, 1f)) {
            val fin = Path().apply {
                moveTo(rCenter.x + side * rw * 0.42f, rCenter.y + rh * 0.08f)
                lineTo(rCenter.x + side * rw * 0.85f, rCenter.y + rh * 0.44f)
                lineTo(rCenter.x + side * rw * 0.36f, rCenter.y + rh * 0.42f)
                close()
            }
            drawPath(fin, pal.propPrimary)
            drawPath(fin, pal.inkOutline, style = Stroke(width = sw * 0.85f, join = StrokeJoin.Round))
        }

        // Rocket fuselage nosecone
        val hull = Path().apply {
            moveTo(rCenter.x, rCenter.y - rh * 0.54f)
            cubicTo(
                rCenter.x + rw * 0.64f, rCenter.y - rh * 0.18f,
                rCenter.x + rw * 0.52f, rCenter.y + rh * 0.34f,
                rCenter.x + rw * 0.34f, rCenter.y + rh * 0.46f
            )
            lineTo(rCenter.x - rw * 0.34f, rCenter.y + rh * 0.46f)
            cubicTo(
                rCenter.x - rw * 0.52f, rCenter.y + rh * 0.34f,
                rCenter.x - rw * 0.64f, rCenter.y - rh * 0.18f,
                rCenter.x, rCenter.y - rh * 0.54f
            )
            close()
        }
        if (frame.isDarkMode) {
            drawPath(hull, pal.stickerRim, style = Stroke(width = sw * 2.0f, join = StrokeJoin.Round))
        }
        drawPath(hull, Color(0xFFF6F8FC))
        // Porthole window
        drawCircle(color = Color(0xFF38BDF8), radius = rw * 0.26f, center = Offset(rCenter.x, rCenter.y - rh * 0.05f))
        drawCircle(color = pal.inkOutline, radius = rw * 0.26f, center = Offset(rCenter.x, rCenter.y - rh * 0.05f), style = Stroke(width = sw * 0.65f))
        drawPath(hull, pal.inkOutline, style = Stroke(width = sw, join = StrokeJoin.Round))
    }
}

private fun DrawScope.drawPropAstronautHelmetDome(frame: BounzyV3FrameContext) {
    val c = frame.bodyCenter
    val u = frame.unit
    val pal = frame.palette
    val sw = frame.strokeW * 0.72f
    val domeR = max(frame.bodyWidth, frame.bodyHeight) * 0.68f

    // Subtle iridescent space visor bubble tint
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.00f to Color.Transparent,
                0.72f to Color(0xFF7DD3FC).copy(alpha = 0.10f),
                0.92f to Color(0xFFE0F2FE).copy(alpha = 0.34f),
                1.00f to Color.White.copy(alpha = 0.52f)
            ),
            center = c,
            radius = domeR
        ),
        radius = domeR,
        center = c
    )

    // Crisp outer glass dome rim
    drawCircle(
        color = Color(0xFFE2F1FF).copy(alpha = 0.85f),
        radius = domeR,
        center = c,
        style = Stroke(width = sw * 1.15f)
    )
    drawCircle(
        color = pal.inkOutline.copy(alpha = 0.75f),
        radius = domeR + sw * 0.45f,
        center = c,
        style = Stroke(width = sw * 0.55f)
    )

    // Top-left glossy curved glass bubble reflection
    drawArc(
        color = Color.White.copy(alpha = 0.72f),
        startAngle = 206f,
        sweepAngle = 54f,
        useCenter = false,
        topLeft = Offset(c.x - domeR * 0.84f, c.y - domeR * 0.84f),
        size = Size(domeR * 1.68f, domeR * 1.68f),
        style = Stroke(width = sw * 1.1f, cap = StrokeCap.Round)
    )

    // Tiny ringed pastel planet orbiting helmet bubble
    val orbAng = frame.spinDeg * (PI / 180.0)
    val planetC = Offset(c.x + cos(orbAng).toFloat() * domeR * 1.06f, c.y + sin(orbAng).toFloat() * domeR * 0.42f - domeR * 0.48f)
    val planetR = u * 0.032f
    drawCircle(color = Color(0xFFFF9DE2), radius = planetR, center = planetC)
    drawOval(
        color = Color(0xFFFFEE58),
        topLeft = Offset(planetC.x - planetR * 1.6f, planetC.y - planetR * 0.35f),
        size = Size(planetR * 3.2f, planetR * 0.70f),
        style = Stroke(width = sw * 0.55f)
    )
}

// =================================================================================================
// LAYER 9: Atmospheric Micro-Particle Engine (14 Tailored Particle Systems)
// =================================================================================================

private fun DrawScope.drawBounzyV3AmbientParticles(frame: BounzyV3FrameContext) {
    val u = frame.unit
    val c = frame.bodyCenter
    val pal = frame.palette
    val t = frame.particleClock
    val sw = frame.strokeW * 0.58f

    when (frame.choreo.particleKind) {
        BounzyParticleKind.MUSICAL_NOTES -> {
            val noteCount = if (frame.energy > 0.55f) 4 else 3
            for (i in 0 until noteCount) {
                val p = (t + i / noteCount.toFloat()) % 1f
                val side = if (i % 2 == 0) 1f else -1f
                val nx = c.x + side * (frame.bodyWidth * 0.54f + sin(p * 2f * PI.toFloat() + i) * u * 0.06f)
                val ny = c.y + u * 0.05f - p * u * 0.44f
                val alpha = (sin(p * PI.toFloat())).coerceIn(0f, 1f)
                val noteColor = if (i % 2 == 0) pal.headphoneRingGlow else pal.antennaStarCore
                if (i % 2 == 0) {
                    drawBeamedEighthNotes(
                        center = Offset(nx, ny),
                        scale = u * (0.048f + frame.beatPulse * 0.012f),
                        color = noteColor.copy(alpha = alpha),
                        outlineColor = pal.inkOutline.copy(alpha = alpha * 0.85f),
                        strokeW = sw * 0.75f
                    )
                } else {
                    drawMusicNote(
                        center = Offset(nx, ny),
                        scale = u * (0.046f + frame.beatPulse * 0.010f),
                        color = noteColor.copy(alpha = alpha),
                        strokeW = sw * 0.75f
                    )
                }
            }
        }

        BounzyParticleKind.CHERRY_BLOSSOM -> {
            // Drifting 5-petal pink sakura blossoms fluttering down on breeze
            val petalCount = 7
            for (i in 0 until petalCount) {
                val p = (t + i / petalCount.toFloat()) % 1f
                val px = u * (0.10f + ((i * 37) % 80) / 100f) + sin(p * 2f * PI.toFloat() + i) * u * 0.07f
                val py = u * 0.06f + p * u * 0.82f
                val alpha = sin(p * PI.toFloat()).coerceIn(0f, 1f) * 0.92f
                val rot = frame.spinDeg * 0.6f + i * 55f
                drawSakuraPetal(
                    center = Offset(px, py),
                    sizePx = u * (0.036f + (i % 3) * 0.008f),
                    rotationDeg = rot,
                    fillColor = if (i % 2 == 0) Color(0xFFFFB7D5).copy(alpha = alpha) else Color(0xFFFFDCEB).copy(alpha = alpha),
                    outlineColor = Color(0xFFD95B8F).copy(alpha = alpha * 0.75f),
                    strokeW = sw * 0.45f
                )
            }
        }

        BounzyParticleKind.CONFETTI_FIREWORKS -> {
            // Festive fluttering confetti ribbons + twinkling celebratory bursts
            val confettiColors = listOf(
                Color(0xFFFF4D9E),
                Color(0xFFCCFF00),
                Color(0xFF00F0FF),
                Color(0xFFFFD84D),
                Color(0xFFC084FC)
            )
            for (i in 0..8) {
                val p = (t + i / 9f) % 1f
                val cxPos = u * (0.08f + ((i * 29) % 84) / 100f) + sin(p * 6.28f + i) * u * 0.045f
                val cyPos = u * 0.05f + p * u * 0.80f
                val alpha = sin(p * PI.toFloat()).coerceIn(0f, 1f)
                drawConfettiPiece(
                    center = Offset(cxPos, cyPos),
                    width = u * 0.032f,
                    height = u * 0.015f,
                    rotationDeg = frame.spinDeg * 1.5f + i * 44f,
                    color = confettiColors[i % confettiColors.size].copy(alpha = alpha)
                )
            }
            // Twin corner starburst fireworks on finale/celebration
            if (frame.mood == BounzyMood.FIREWORKS_FINALE || frame.mood == BounzyMood.FESTIVAL_CONFETTI_CANNON ||
                frame.mood == BounzyMood.EUROVISION_STAGE_DIVA || frame.mood == BounzyMood.REPLAY_HYPE_REVEAL
            ) {
                drawFireworkBurst(
                    center = Offset(u * 0.16f, u * 0.18f),
                    progress = t,
                    maxRadius = u * 0.13f,
                    color = pal.antennaStarCore,
                    strokeW = sw * 0.75f
                )
                drawFireworkBurst(
                    center = Offset(u * 0.84f, u * 0.20f),
                    progress = (t + 0.5f) % 1f,
                    maxRadius = u * 0.13f,
                    color = pal.headphoneRingGlow,
                    strokeW = sw * 0.75f
                )
            }
        }

        BounzyParticleKind.SLEEPY_ZZZ -> {
            // Rising dreamy floating Zzz glyphs drifting softly upward-right
            for (z in 0..2) {
                val p = (t + z * 0.33f) % 1f
                val zx = c.x + frame.bodyWidth * 0.42f + p * u * 0.18f + sin(p * 4f + z) * u * 0.02f
                val zy = c.y - frame.bodyHeight * 0.32f - p * u * 0.28f
                val zSize = u * (0.032f + p * 0.036f)
                val alpha = sin(p * PI.toFloat()).coerceIn(0f, 1f)
                drawZzzGlyph(
                    center = Offset(zx, zy),
                    sizePx = zSize,
                    color = (if (frame.isDarkMode) Color(0xFFD8D0FF) else pal.inkOutline).copy(alpha = alpha),
                    strokeW = sw * 0.85f
                )
            }
        }

        BounzyParticleKind.RAIN_DROPS -> {
            // Gentle diagonal lo-fi rain streaks + tiny puddle splashes
            val dropCount = 8
            for (r in 0 until dropCount) {
                val p = (t + r / dropCount.toFloat()) % 1f
                val rx = u * (0.14f + ((r * 23) % 72) / 100f) - p * u * 0.06f
                val ry = u * 0.18f + p * u * 0.68f
                val alpha = sin(p * PI.toFloat()).coerceIn(0f, 1f) * 0.76f
                drawLine(
                    color = Color(0xFF7FD8FF).copy(alpha = alpha),
                    start = Offset(rx, ry),
                    end = Offset(rx - u * 0.015f, ry + u * 0.048f),
                    strokeWidth = sw * 0.62f,
                    cap = StrokeCap.Round
                )
            }
        }

        BounzyParticleKind.FLOATING_HEARTS -> {
            for (h in 0..3) {
                val p = (t + h * 0.25f) % 1f
                val side = if (h % 2 == 0) 1f else -1f
                val hx = c.x + side * (frame.bodyWidth * 0.46f + sin(p * 6.28f + h) * u * 0.055f)
                val hy = c.y + u * 0.02f - p * u * 0.42f
                val alpha = sin(p * PI.toFloat()).coerceIn(0f, 1f)
                val hSize = u * (0.038f + (1f - p) * 0.024f)
                drawHeartShape(
                    center = Offset(hx, hy),
                    sizePx = hSize,
                    fillBrush = Brush.verticalGradient(
                        listOf(Color(0xFFFF88C2).copy(alpha = alpha), Color(0xFFFF2E7E).copy(alpha = alpha))
                    ),
                    outlineColor = pal.inkOutline.copy(alpha = alpha * 0.75f),
                    strokeW = sw * 0.55f
                )
            }
        }

        BounzyParticleKind.LOFI_BUBBLES -> {
            for (b in 0..5) {
                val p = (t + b / 6f) % 1f
                val bx = u * (0.12f + ((b * 31) % 76) / 100f) + sin(p * 6.28f + b) * u * 0.04f
                val by = frame.groundY - u * 0.06f - p * u * 0.74f
                val alpha = sin(p * PI.toFloat()).coerceIn(0f, 1f)
                val br = u * (0.022f + (b % 3) * 0.012f)
                drawLofiBubble(
                    center = Offset(bx, by),
                    radius = br,
                    tint = if (b % 2 == 0) Color(0xFF8BE4FF) else Color(0xFFFFB0E6),
                    alpha = alpha,
                    strokeW = sw * 0.55f
                )
            }
        }

        BounzyParticleKind.FIRE_EMBERS -> {
            for (e in 0..7) {
                val p = (t + e / 8f) % 1f
                val ex = c.x + (((e * 37) % 100) / 100f - 0.5f) * u * 0.72f + sin(p * 8f + e) * u * 0.03f
                val ey = frame.groundY - u * 0.08f - p * u * 0.68f
                val alpha = (1f - p) * 0.92f
                val er = u * (0.015f + (1f - p) * 0.014f)
                drawCircle(
                    color = (if (e % 2 == 0) Color(0xFFFFEE58) else Color(0xFFFF6D00)).copy(alpha = alpha),
                    radius = er,
                    center = Offset(ex, ey)
                )
            }
        }

        BounzyParticleKind.STAR_CONSTELLATION -> {
            val positions = listOf(
                Offset(u * 0.14f, u * 0.18f),
                Offset(u * 0.85f, u * 0.16f),
                Offset(u * 0.12f, u * 0.62f),
                Offset(u * 0.88f, u * 0.58f),
                Offset(u * 0.24f, u * 0.34f),
                Offset(u * 0.78f, u * 0.36f)
            )
            for ((idx, pos) in positions.withIndex()) {
                val twinkle = 0.45f + 0.55f * abs(sin(frame.bouncePhase + idx * 1.1f))
                drawFourPointStar(
                    center = pos,
                    outerRadius = u * (0.028f + (idx % 2) * 0.012f) * twinkle,
                    innerRadius = u * 0.010f * twinkle,
                    fillBrush = Brush.radialGradient(listOf(Color.White, pal.antennaStarCore)),
                    outlineColor = Color.Transparent,
                    rimColor = Color.Transparent,
                    strokeW = 0f,
                    isDarkMode = false
                )
            }
        }

        BounzyParticleKind.CYBER_GLITCH -> {
            for (g in 0..5) {
                val p = (t + g / 6f) % 1f
                val side = if (g % 2 == 0) 1f else -1f
                val gx = c.x + side * (frame.bodyWidth * 0.56f + (g % 3) * u * 0.055f)
                val gy = u * 0.18f + ((g * 43) % 62) / 100f * u
                val alpha = (0.35f + 0.65f * abs(sin(frame.bouncePhase * 2f + g))) * (1f - p * 0.4f)
                drawRect(
                    color = (if (g % 2 == 0) Color(0xFF00F5FF) else Color(0xFFFF3CC7)).copy(alpha = alpha),
                    topLeft = Offset(gx - u * 0.025f, gy - u * 0.008f),
                    size = Size(u * (0.045f + (g % 2) * 0.025f), u * 0.014f)
                )
            }
        }

        BounzyParticleKind.ANGRY_STEAM -> {
            for (s in listOf(-1f, 1f)) {
                val p = (t + (if (s > 0f) 0.5f else 0f)) % 1f
                val sx = c.x + s * (frame.bodyWidth * 0.48f + p * u * 0.14f)
                val sy = c.y - frame.bodyHeight * 0.26f - p * u * 0.18f
                val sr = u * (0.026f + p * 0.026f)
                val alpha = (1f - p) * 0.85f
                drawCircle(color = Color.White.copy(alpha = alpha), radius = sr, center = Offset(sx, sy))
                drawCircle(color = pal.inkOutline.copy(alpha = alpha * 0.7f), radius = sr, center = Offset(sx, sy), style = Stroke(width = sw * 0.55f))
            }
            // Comic anger vein pop mark on upper-right temple
            drawLightningSpark(
                center = Offset(c.x + frame.bodyWidth * 0.42f, c.y - frame.bodyHeight * 0.40f),
                sizePx = u * 0.052f,
                color = Color(0xFFFF3B30),
                strokeW = sw * 0.85f
            )
        }

        BounzyParticleKind.ZEN_ORBIT_BEADS -> {
            val beadCount = 6
            for (b in 0 until beadCount) {
                val ang = (frame.spinDeg * 0.65f + b * (360f / beadCount)) * (PI / 180.0)
                val bx = c.x + cos(ang).toFloat() * u * 0.42f
                val by = c.y + sin(ang).toFloat() * u * 0.16f + u * 0.08f
                val r = u * (0.018f + (sin(ang).toFloat() + 1f) * 0.006f)
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color.White, pal.headphoneRingGlow)),
                    radius = r,
                    center = Offset(bx, by)
                )
                drawCircle(color = pal.inkOutline.copy(alpha = 0.75f), radius = r, center = Offset(bx, by), style = Stroke(width = sw * 0.45f))
            }
        }

        BounzyParticleKind.SPEED_SPARKS -> {
            for (s in 0..4) {
                val p = (t + s * 0.2f) % 1f
                val sx = c.x - frame.bodyWidth * 0.48f - p * u * 0.28f
                val sy = c.y + (s - 2) * u * 0.09f
                val alpha = (1f - p)
                drawFourPointStar(
                    center = Offset(sx, sy),
                    outerRadius = u * 0.028f * (1f - p * 0.4f),
                    innerRadius = u * 0.010f,
                    fillBrush = Brush.radialGradient(listOf(Color.White.copy(alpha = alpha), pal.antennaStarCore.copy(alpha = alpha))),
                    outlineColor = Color.Transparent,
                    rimColor = Color.Transparent,
                    strokeW = 0f,
                    isDarkMode = false
                )
            }
        }

        BounzyParticleKind.RADIO_WAVES -> {
            for (wIdx in 0..2) {
                val p = (t + wIdx * 0.33f) % 1f
                val rx = c.x + frame.bodyWidth * 0.50f + p * u * 0.22f
                val ry = c.y - frame.bodyHeight * 0.28f - p * u * 0.12f
                val alpha = (1f - p) * 0.85f
                drawCircle(
                    color = pal.headphoneRingGlow.copy(alpha = alpha),
                    radius = u * (0.018f + p * 0.026f),
                    center = Offset(rx, ry),
                    style = Stroke(width = sw * 0.72f)
                )
            }
        }
    }
}

// =================================================================================================
// Reusable Low-Level Studio Vector Primitives
// =================================================================================================

private fun DrawScope.drawArticulatedLimbSegment(
    start: Offset,
    control: Offset,
    end: Offset,
    strokeW: Float,
    rimStrokeW: Float,
    fillColor: Color,
    rimColor: Color,
    isDarkMode: Boolean
) {
    val path = Path().apply {
        moveTo(start.x, start.y)
        quadraticTo(control.x, control.y, end.x, end.y)
    }
    if (isDarkMode) {
        drawPath(
            path = path,
            color = rimColor,
            style = Stroke(width = rimStrokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
    drawPath(
        path = path,
        color = fillColor,
        style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawVinylDiscGraphic(
    center: Offset,
    radius: Float,
    spinDeg: Float,
    labelColor: Color,
    accentColor: Color,
    stickerRim: Color,
    inkOutline: Color,
    strokeW: Float,
    isDarkMode: Boolean
) {
    if (isDarkMode) {
        drawCircle(color = stickerRim, radius = radius + strokeW * 1.15f, center = center)
    }

    // Deep glossy black 180g audiophile vinyl body
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF282C3A), Color(0xFF12151E), Color(0xFF0A0C12)),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )

    // Iridescent diagonal studio light sheen wedge spinning across grooves
    rotate(degrees = spinDeg * 0.45f, pivot = center) {
        drawArc(
            color = Color.White.copy(alpha = 0.22f),
            startAngle = -35f,
            sweepAngle = 42f,
            useCenter = true,
            topLeft = Offset(center.x - radius * 0.94f, center.y - radius * 0.94f),
            size = Size(radius * 1.88f, radius * 1.88f)
        )
        drawArc(
            color = Color(0xFF70E8FF).copy(alpha = 0.16f),
            startAngle = 145f,
            sweepAngle = 42f,
            useCenter = true,
            topLeft = Offset(center.x - radius * 0.94f, center.y - radius * 0.94f),
            size = Size(radius * 1.88f, radius * 1.88f)
        )
    }

    // Concentric micro-grooves
    for (g in 1..3) {
        drawCircle(
            color = Color.White.copy(alpha = 0.14f),
            radius = radius * (0.48f + g * 0.14f),
            center = center,
            style = Stroke(width = strokeW * 0.34f)
        )
    }

    // Center printed studio paper record label
    val labelR = radius * 0.38f
    rotate(degrees = spinDeg, pivot = center) {
        drawCircle(color = labelColor, radius = labelR, center = center)
        drawArc(
            color = accentColor,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(center.x - labelR, center.y - labelR),
            size = Size(labelR * 2f, labelR * 2f)
        )
        drawCircle(color = inkOutline, radius = labelR, center = center, style = Stroke(width = strokeW * 0.55f))
    }

    // Center spindle hole
    drawCircle(color = Color(0xFF0E1017), radius = radius * 0.085f, center = center)
    drawCircle(color = inkOutline, radius = radius, center = center, style = Stroke(width = strokeW))
}

private fun DrawScope.drawFourPointStar(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    fillBrush: Brush,
    outlineColor: Color,
    rimColor: Color,
    strokeW: Float,
    isDarkMode: Boolean
) {
    val path = Path().apply {
        for (i in 0 until 8) {
            val r = if (i % 2 == 0) outerRadius else innerRadius
            val angle = (i * 45.0 - 90.0) * (PI / 180.0)
            val px = center.x + cos(angle).toFloat() * r
            val py = center.y + sin(angle).toFloat() * r
            if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
    }
    if (isDarkMode && rimColor != Color.Transparent && strokeW > 0f) {
        drawPath(path, rimColor, style = Stroke(width = strokeW * 2.15f, join = StrokeJoin.Round))
    }
    drawPath(path = path, brush = fillBrush, style = Fill)
    if (outlineColor != Color.Transparent && strokeW > 0f) {
        drawPath(path, outlineColor, style = Stroke(width = strokeW, join = StrokeJoin.Round))
    }
}

private fun DrawScope.drawHeartShape(
    center: Offset,
    sizePx: Float,
    fillBrush: Brush,
    outlineColor: Color,
    strokeW: Float
) {
    val s = sizePx * 0.5f
    val path = Path().apply {
        moveTo(center.x, center.y + s * 0.88f)
        cubicTo(
            center.x - s * 1.18f, center.y + s * 0.14f,
            center.x - s * 1.12f, center.y - s * 0.92f,
            center.x, center.y - s * 0.28f
        )
        cubicTo(
            center.x + s * 1.12f, center.y - s * 0.92f,
            center.x + s * 1.18f, center.y + s * 0.14f,
            center.x, center.y + s * 0.88f
        )
        close()
    }
    drawPath(path = path, brush = fillBrush)
    if (outlineColor != Color.Transparent && strokeW > 0f) {
        drawPath(path = path, color = outlineColor, style = Stroke(width = strokeW, join = StrokeJoin.Round))
    }
}

private fun DrawScope.drawCloudSilhouette(
    center: Offset,
    width: Float,
    height: Float,
    fillColor: Color,
    shadowColor: Color,
    outlineColor: Color,
    rimColor: Color,
    strokeW: Float,
    isDarkMode: Boolean
) {
    val hw = width * 0.5f
    val hh = height * 0.5f
    val cloudPath = Path().apply {
        moveTo(center.x - hw * 0.72f, center.y + hh * 0.55f)
        cubicTo(
            center.x - hw * 1.06f, center.y + hh * 0.52f,
            center.x - hw * 1.05f, center.y - hh * 0.28f,
            center.x - hw * 0.58f, center.y - hh * 0.34f
        )
        cubicTo(
            center.x - hw * 0.45f, center.y - hh * 1.02f,
            center.x + hw * 0.22f, center.y - hh * 1.05f,
            center.x + hw * 0.42f, center.y - hh * 0.38f
        )
        cubicTo(
            center.x + hw * 0.96f, center.y - hh * 0.42f,
            center.x + hw * 1.08f, center.y + hh * 0.48f,
            center.x + hw * 0.68f, center.y + hh * 0.55f
        )
        close()
    }
    if (isDarkMode) {
        drawPath(cloudPath, rimColor, style = Stroke(width = strokeW * 2.0f, join = StrokeJoin.Round))
    }
    drawPath(
        path = cloudPath,
        brush = Brush.verticalGradient(
            colors = listOf(fillColor, shadowColor),
            startY = center.y - hh,
            endY = center.y + hh
        )
    )
    drawPath(cloudPath, outlineColor, style = Stroke(width = strokeW, join = StrokeJoin.Round))
}

private fun DrawScope.drawTeardrop(
    center: Offset,
    radius: Float,
    fillColor: Color,
    outlineColor: Color,
    strokeW: Float
) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius * 1.35f)
        cubicTo(
            center.x + radius * 0.95f, center.y - radius * 0.15f,
            center.x + radius * 1.05f, center.y + radius * 0.95f,
            center.x, center.y + radius * 1.05f
        )
        cubicTo(
            center.x - radius * 1.05f, center.y + radius * 0.95f,
            center.x - radius * 0.95f, center.y - radius * 0.15f,
            center.x, center.y - radius * 1.35f
        )
        close()
    }
    drawPath(path, fillColor)
    drawCircle(color = Color.White.copy(alpha = 0.78f), radius = radius * 0.24f, center = Offset(center.x - radius * 0.22f, center.y + radius * 0.12f))
    if (strokeW > 0f) {
        drawPath(path, outlineColor, style = Stroke(width = strokeW, join = StrokeJoin.Round))
    }
}

private fun DrawScope.drawMusicNote(
    center: Offset,
    scale: Float,
    color: Color,
    strokeW: Float
) {
    val head = Offset(center.x - scale * 0.18f, center.y + scale * 0.34f)
    val stemTop = Offset(head.x + scale * 0.24f, center.y - scale * 0.45f)
    drawOval(
        color = color,
        topLeft = Offset(head.x - scale * 0.26f, head.y - scale * 0.18f),
        size = Size(scale * 0.52f, scale * 0.36f)
    )
    drawLine(
        color = color,
        start = Offset(head.x + scale * 0.20f, head.y),
        end = stemTop,
        strokeWidth = strokeW,
        cap = StrokeCap.Round
    )
    val flag = Path().apply {
        moveTo(stemTop.x, stemTop.y)
        quadraticTo(stemTop.x + scale * 0.45f, stemTop.y + scale * 0.15f, stemTop.x + scale * 0.30f, stemTop.y + scale * 0.46f)
    }
    drawPath(flag, color, style = Stroke(width = strokeW, cap = StrokeCap.Round))
}

private fun DrawScope.drawBeamedEighthNotes(
    center: Offset,
    scale: Float,
    color: Color,
    outlineColor: Color,
    strokeW: Float
) {
    val leftHead = Offset(center.x - scale * 0.36f, center.y + scale * 0.34f)
    val rightHead = Offset(center.x + scale * 0.26f, center.y + scale * 0.24f)
    val leftTop = Offset(leftHead.x + scale * 0.18f, center.y - scale * 0.42f)
    val rightTop = Offset(rightHead.x + scale * 0.18f, center.y - scale * 0.52f)

    // Subtle dark halo behind stems for legibility on bright & dark stages
    drawLine(outlineColor, Offset(leftHead.x + scale * 0.18f, leftHead.y), leftTop, strokeW * 1.75f, StrokeCap.Round)
    drawLine(outlineColor, Offset(rightHead.x + scale * 0.18f, rightHead.y), rightTop, strokeW * 1.75f, StrokeCap.Round)
    drawLine(outlineColor, leftTop, rightTop, strokeW * 2.15f, StrokeCap.Round)

    drawLine(color, Offset(leftHead.x + scale * 0.18f, leftHead.y), leftTop, strokeW, StrokeCap.Round)
    drawLine(color, Offset(rightHead.x + scale * 0.18f, rightHead.y), rightTop, strokeW, StrokeCap.Round)
    drawLine(color, leftTop, rightTop, strokeW * 1.45f, StrokeCap.Round)

    for (h in listOf(leftHead, rightHead)) {
        drawOval(
            color = color,
            topLeft = Offset(h.x - scale * 0.24f, h.y - scale * 0.16f),
            size = Size(scale * 0.48f, scale * 0.32f)
        )
        drawOval(
            color = outlineColor,
            topLeft = Offset(h.x - scale * 0.24f, h.y - scale * 0.16f),
            size = Size(scale * 0.48f, scale * 0.32f),
            style = Stroke(width = strokeW * 0.55f)
        )
    }
}

private fun DrawScope.drawSakuraPetal(
    center: Offset,
    sizePx: Float,
    rotationDeg: Float,
    fillColor: Color,
    outlineColor: Color,
    strokeW: Float
) {
    rotate(degrees = rotationDeg, pivot = center) {
        val s = sizePx * 0.5f
        val petal = Path().apply {
            moveTo(center.x, center.y + s)
            cubicTo(center.x - s * 1.05f, center.y + s * 0.25f, center.x - s * 0.92f, center.y - s * 0.85f, center.x - s * 0.18f, center.y - s * 0.95f)
            lineTo(center.x, center.y - s * 0.62f)
            lineTo(center.x + s * 0.18f, center.y - s * 0.95f)
            cubicTo(center.x + s * 0.92f, center.y - s * 0.85f, center.x + s * 1.05f, center.y + s * 0.25f, center.x, center.y + s)
            close()
        }
        drawPath(petal, fillColor)
        drawPath(petal, outlineColor, style = Stroke(width = strokeW, join = StrokeJoin.Round))
    }
}

private fun DrawScope.drawConfettiPiece(
    center: Offset,
    width: Float,
    height: Float,
    rotationDeg: Float,
    color: Color
) {
    rotate(degrees = rotationDeg, pivot = center) {
        drawRoundRect(
            color = color,
            topLeft = Offset(center.x - width * 0.5f, center.y - height * 0.5f),
            size = Size(width, height),
            cornerRadius = CornerRadius(height * 0.4f, height * 0.4f)
        )
    }
}

private fun DrawScope.drawFireworkBurst(
    center: Offset,
    progress: Float,
    maxRadius: Float,
    color: Color,
    strokeW: Float
) {
    val rInner = maxRadius * progress * 0.45f
    val rOuter = maxRadius * (0.30f + progress * 0.70f)
    val alpha = (1f - progress).coerceIn(0f, 1f)
    val rays = 8
    for (k in 0 until rays) {
        val ang = k * (2.0 * PI / rays)
        val p1 = Offset(center.x + cos(ang).toFloat() * rInner, center.y + sin(ang).toFloat() * rInner)
        val p2 = Offset(center.x + cos(ang).toFloat() * rOuter, center.y + sin(ang).toFloat() * rOuter)
        drawLine(
            color = color.copy(alpha = alpha),
            start = p1,
            end = p2,
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        drawCircle(color = Color.White.copy(alpha = alpha), radius = strokeW * 0.6f, center = p2)
    }
}

private fun DrawScope.drawZzzGlyph(
    center: Offset,
    sizePx: Float,
    color: Color,
    strokeW: Float
) {
    val hs = sizePx * 0.45f
    val zPath = Path().apply {
        moveTo(center.x - hs, center.y - hs)
        lineTo(center.x + hs, center.y - hs)
        lineTo(center.x - hs, center.y + hs)
        lineTo(center.x + hs, center.y + hs)
    }
    drawPath(zPath, color, style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawLofiBubble(
    center: Offset,
    radius: Float,
    tint: Color,
    alpha: Float,
    strokeW: Float
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.Transparent, tint.copy(alpha = alpha * 0.25f), Color.White.copy(alpha = alpha * 0.65f)),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )
    drawCircle(
        color = Color.White.copy(alpha = alpha * 0.85f),
        radius = radius * 0.24f,
        center = Offset(center.x - radius * 0.34f, center.y - radius * 0.34f)
    )
    drawCircle(
        color = tint.copy(alpha = alpha * 0.85f),
        radius = radius,
        center = center,
        style = Stroke(width = strokeW)
    )
}

private fun DrawScope.drawLightningSpark(
    center: Offset,
    sizePx: Float,
    color: Color,
    strokeW: Float
) {
    val s = sizePx * 0.45f
    for (quad in 0..3) {
        val sx = if (quad % 2 == 0) -1f else 1f
        val sy = if (quad < 2) -1f else 1f
        val corner = Path().apply {
            moveTo(center.x + sx * s * 0.28f, center.y + sy * s)
            quadraticTo(center.x + sx * s * 0.25f, center.y + sy * s * 0.25f, center.x + sx * s, center.y + sy * s * 0.28f)
        }
        drawPath(corner, color, style = Stroke(width = strokeW, cap = StrokeCap.Round))
    }
}
