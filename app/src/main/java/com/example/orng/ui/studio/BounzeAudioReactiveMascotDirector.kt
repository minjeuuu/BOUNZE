package com.example.orng.ui.studio

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.audio.AudioAnalysisBus
import com.example.orng.audio.AudioTelemetry
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// =============================================================================
// BOUNZY AUDIO-REACTIVE MASCOT DIRECTOR & HARDWARE WARDROBE STUDIO
// =============================================================================
// Precision vector choreography driven by live AudioAnalysisBus telemetry:
//  - Bass-synced squash-and-stretch spring physics & ground contact shadow
//  - Treble-reactive dual ear/antenna twitch & micro-sparkle/note particles
//  - BPM head-nod cadence, stereo eye tracking, and natural blink scheduler
//  - Beat-reactive glowing studio headphone LED rings & acoustic ear cups
//  - Seven smooth expressive face rigs: Grooving, Chill, Hyped, Listening,
//    Sleepy, Singing, and Scratching (with live miniature vinyl deck)
//  - Interactive tap spring jump, happy burst reaction, 360-degree 3rd-tap
//    spin, and tactile haptic click feedback
//  - Milled hardware wardrobe selector with live animated stage preview
// =============================================================================

private val MascotChassisDark = Color(0xFF141519)
private val MascotChassisRecessed = Color(0xFF0E1014)
private val MascotChassisLight = Color(0xFFF4F1EA)
private val MascotChassisLightRecessed = Color(0xFFE9E4D9)
private val MascotInkDark = Color(0xFF111114)
private val MascotAcidLime = Color(0xFFCCFF00)

object BounzeSmartMascotMoodEngine {

    private const val PREFS_NAME = "bounze_smart_mascot_wardrobe"
    private const val KEY_BODY_HEX = "body_hex"
    private const val KEY_ACCENT_HEX = "accent_hex"
    private const val KEY_PROP_OVERRIDE = "prop_override"
    private const val KEY_FINISH_STYLE = "finish_style"
    private const val KEY_AURA_MODE = "aura_mode"

    enum class SmartMascotEmotion(val badge: String, val tagline: String) {
        HYPE_DROP("HYPE", "Bass drop locked in"),
        ROCK_HEADBANG("ROCK", "Turn the amps up"),
        CYBER_HYPERPOP("CYBER", "Synth overdrive"),
        LOVE_ROMANTIC("LOVE", "Golden hour feels"),
        CHILL_LOFI("CHILL", "Warm tape focus"),
        KARAOKE_SING("SINGING", "Live mic ready"),
        HEARTBREAK_BALLAD("EMOTIONAL", "Deep cut mood"),
        CLASSICAL_MAESTRO("MAESTRO", "Full dynamic range"),
        SYNTH_GROOVE("GROOVING", "In the pocket"),
        VINYL_CRATE_DIGGER("CRATE", "Spinning rare wax"),
        SLEEPY_NIGHT("SLEEPY", "Drift off gently"),
        IDLE_CURIOUS("READY", "Queue up a track"),
    }

    enum class MascotExpressionMode(val id: String, val label: String, val shortCode: String) {
        GROOVING("grooving", "Grooving", "GRV"),
        CHILL("chill", "Chill", "CHL"),
        HYPED("hyped", "Hyped", "HYP"),
        LISTENING("listening", "Listening", "LSN"),
        SLEEPY("sleepy", "Sleepy", "SLP"),
        SINGING("singing", "Singing", "SNG"),
        SCRATCHING("scratching", "Scratching", "SCR"),
    }

    enum class MascotPropOverride(val id: String, val label: String) {
        AUTO("auto", "Auto"),
        HEADPHONES_ONLY("headphones", "Studio Cans"),
        SHADES("shades", "Shutter Shades"),
        CYBER_VISOR("visor", "LED Visor"),
        CROWN("crown", "Gold Crown"),
        MIC("mic", "Vocal Mic"),
        HEARTS("hearts", "Heart Aura"),
        NIGHTCAP("nightcap", "Nightcap"),
    }

    enum class MascotFinishStyle(val id: String, val label: String) {
        MATTE_VINYL("matte", "Matte Vinyl"),
        ANODIZED_METAL("anodized", "Anodized"),
        STUDIO_SATIN("satin", "Studio Satin"),
        PHOSPHOR_GLOW("phosphor", "Phosphor"),
    }

    enum class MascotAuraMode(val id: String, val label: String) {
        SPARK_NOTES("notes", "Notes & Sparks"),
        PULSE_RING("pulse", "Bass Rings"),
        VINYL_HALO("vinyl", "Vinyl Halo"),
        SPECTRUM_ARC("spectrum", "LED Arc"),
        CLEAN("clean", "Clean Stage"),
    }

    data class MascotColorSwatch(
        val id: String,
        val name: String,
        val body: Color,
        val accent: Color,
    )

    data class ExtendedMascotWardrobe(
        val bodyColor: Color,
        val accentColor: Color,
        val propOverride: MascotPropOverride,
        val finishStyle: MascotFinishStyle,
        val auraMode: MascotAuraMode,
    )

    val wardrobeSwatches: List<MascotColorSwatch> = listOf(
        MascotColorSwatch("acid_lime", "Acid Lime", Color(0xFFCCFF00), Color(0xFFFF48B0)),
        MascotColorSwatch("signal_orange", "Signal Orange", Color(0xFFFF6B35), Color(0xFF141519)),
        MascotColorSwatch("studio_bone", "Studio Bone", Color(0xFFF4F1EA), Color(0xFFFF5500)),
        MascotColorSwatch("pink_pop", "Pink Pop", Color(0xFFFF76B8), Color(0xFFCCFF00)),
        MascotColorSwatch("sky_wave", "Sky Wave", Color(0xFF7CD4FF), Color(0xFFFFD84D)),
        MascotColorSwatch("poster_gold", "Poster Gold", Color(0xFFFFD84D), Color(0xFF111114)),
        MascotColorSwatch("matcha_mint", "Matcha Mint", Color(0xFF8CFF9B), Color(0xFFFF48B0)),
        MascotColorSwatch("lavender_vinyl", "Lavender", Color(0xFFC7B8FF), Color(0xFFCCFF00)),
        MascotColorSwatch("coral_boom", "Coral Pop", Color(0xFFFF8A65), Color(0xFF7CD4FF)),
        MascotColorSwatch("cyber_teal", "Phosphor Mint", Color(0xFF00F5B8), Color(0xFFFF48B0)),
        MascotColorSwatch("cream_paper", "Cream Paper", Color(0xFFFAF6EE), Color(0xFFFF48B0)),
        MascotColorSwatch("peach_tape", "Peach Tape", Color(0xFFFFB58A), Color(0xFF111114)),
        MascotColorSwatch("electric_blue", "Cobalt", Color(0xFF60A5FA), Color(0xFFCCFF00)),
        MascotColorSwatch("cherry_burst", "Cherry", Color(0xFFFB7185), Color(0xFFFFD84D)),
        MascotColorSwatch("graphite_pro", "Graphite Pro", Color(0xFF2D313A), Color(0xFFCCFF00)),
    )

    fun saveWardrobe(context: Context, bodyColor: Color, accentColor: Color, propId: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putLong(KEY_BODY_HEX, bodyColor.value.toLong())
            .putLong(KEY_ACCENT_HEX, accentColor.value.toLong())
            .putString(KEY_PROP_OVERRIDE, propId)
            .apply()
    }

    fun loadWardrobe(context: Context): Triple<Color, Color, MascotPropOverride> {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val body = if (sp.contains(KEY_BODY_HEX)) Color(sp.getLong(KEY_BODY_HEX, 0L).toULong()) else Color(0xFFCCFF00)
        val accent = if (sp.contains(KEY_ACCENT_HEX)) Color(sp.getLong(KEY_ACCENT_HEX, 0L).toULong()) else Color(0xFFFF48B0)
        val propRaw = sp.getString(KEY_PROP_OVERRIDE, "auto") ?: "auto"
        val prop = MascotPropOverride.entries.firstOrNull { it.id == propRaw } ?: MascotPropOverride.AUTO
        return Triple(body, accent, prop)
    }

    fun saveExtendedWardrobe(
        context: Context,
        bodyColor: Color,
        accentColor: Color,
        prop: MascotPropOverride,
        finish: MascotFinishStyle,
        aura: MascotAuraMode,
    ) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putLong(KEY_BODY_HEX, bodyColor.value.toLong())
            .putLong(KEY_ACCENT_HEX, accentColor.value.toLong())
            .putString(KEY_PROP_OVERRIDE, prop.id)
            .putString(KEY_FINISH_STYLE, finish.id)
            .putString(KEY_AURA_MODE, aura.id)
            .apply()
    }

    fun loadExtendedWardrobe(context: Context): ExtendedMascotWardrobe {
        val base = loadWardrobe(context)
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val finishRaw = sp.getString(KEY_FINISH_STYLE, MascotFinishStyle.MATTE_VINYL.id)
        val auraRaw = sp.getString(KEY_AURA_MODE, MascotAuraMode.SPARK_NOTES.id)
        val finish = MascotFinishStyle.entries.firstOrNull { it.id == finishRaw } ?: MascotFinishStyle.MATTE_VINYL
        val aura = MascotAuraMode.entries.firstOrNull { it.id == auraRaw } ?: MascotAuraMode.SPARK_NOTES
        return ExtendedMascotWardrobe(
            bodyColor = base.first,
            accentColor = base.second,
            propOverride = base.third,
            finishStyle = finish,
            auraMode = aura,
        )
    }

    fun inferEmotion(
        isPlaying: Boolean,
        bpm: Int,
        genre: String,
        title: String,
        karaokeActive: Boolean,
        sleepTimerActive: Boolean,
        activeLyricLine: String = "",
        bassEnergy: Float = 0.4f,
    ): SmartMascotEmotion {
        if (sleepTimerActive) return SmartMascotEmotion.SLEEPY_NIGHT
        if (!isPlaying) return SmartMascotEmotion.IDLE_CURIOUS
        if (karaokeActive) return SmartMascotEmotion.KARAOKE_SING

        val combined = "${genre.lowercase(Locale.US)} ${title.lowercase(Locale.US)} ${activeLyricLine.lowercase(Locale.US)}"

        val hasHeartbreak = listOf(
            "sad", "cry", "tears", "ballad", "broken", "goodbye", "lonely", "miss you",
            "hurts", "눈물", "이별", "さよなら", "泪", "paalam", "sakit",
        ).any { combined.contains(it) }

        val hasLove = listOf(
            "love", "amore", "heart", "sweet", "kiss", "forever", "darling", "baby",
            "사랑", "愛", "喜欢", "mahal", "kilig", "romance", "valentine",
        ).any { combined.contains(it) }

        val hasRock = listOf(
            "rock", "metal", "punk", "guitar", "grunge", "alt", "band", "anthem",
            "xdinary", "day6", "nirvana", "green day", "linkin",
        ).any { combined.contains(it) }

        val hasCyber = listOf(
            "hyperpop", "cyber", "glitch", "techno", "trance", "rave", "dubstep",
            "dnb", "drum and bass", "phonk", "synthwave", "electro",
        ).any { combined.contains(it) }

        val hasClassical = listOf(
            "classical", "orchestra", "symphony", "piano", "violin", "concerto",
            "sonata", "opera", "cello", "ost", "soundtrack",
        ).any { combined.contains(it) }

        val hasLofi = listOf(
            "lofi", "lo-fi", "ambient", "acoustic", "jazz", "bossa", "chill",
            "study", "coffee", "rain", "sleep", "soft",
        ).any { combined.contains(it) }

        val hasVinyl = listOf(
            "vinyl", "soul", "funk", "disco", "motown", "city pop", "retro", "80s", "90s",
            "hip hop", "hip-hop", "boom bap", "scratch", "dj", "remix", "turntable",
        ).any { combined.contains(it) }

        return when {
            hasCyber || bpm >= 146 -> SmartMascotEmotion.CYBER_HYPERPOP
            hasRock -> SmartMascotEmotion.ROCK_HEADBANG
            hasHeartbreak -> SmartMascotEmotion.HEARTBREAK_BALLAD
            hasLove && bpm < 130 -> SmartMascotEmotion.LOVE_ROMANTIC
            hasClassical -> SmartMascotEmotion.CLASSICAL_MAESTRO
            hasLofi || bpm in 50..88 -> SmartMascotEmotion.CHILL_LOFI
            hasVinyl -> SmartMascotEmotion.VINYL_CRATE_DIGGER
            bpm >= 126 || bassEnergy >= 0.72f -> SmartMascotEmotion.HYPE_DROP
            else -> SmartMascotEmotion.SYNTH_GROOVE
        }
    }

    /**
     * Maps the high-level musical emotion + live telemetry into one of the 7
     * dedicated expressive face rigs (Grooving, Chill, Hyped, Listening, Sleepy,
     * Singing, Scratching).
     */
    fun resolveExpressionMode(
        emotion: SmartMascotEmotion,
        isPlaying: Boolean,
        bassEnergy: Float,
        vocalEnergy: Float,
        trebleEnergy: Float,
        karaokeActive: Boolean,
    ): MascotExpressionMode {
        if (emotion == SmartMascotEmotion.SLEEPY_NIGHT) return MascotExpressionMode.SLEEPY
        if (!isPlaying || emotion == SmartMascotEmotion.IDLE_CURIOUS) return MascotExpressionMode.LISTENING
        if (karaokeActive || emotion == SmartMascotEmotion.KARAOKE_SING) return MascotExpressionMode.SINGING

        return when (emotion) {
            SmartMascotEmotion.VINYL_CRATE_DIGGER -> MascotExpressionMode.SCRATCHING
            SmartMascotEmotion.HYPE_DROP,
            SmartMascotEmotion.ROCK_HEADBANG,
            SmartMascotEmotion.CYBER_HYPERPOP -> {
                if (bassEnergy > 0.50f || trebleEnergy > 0.52f) MascotExpressionMode.HYPED
                else MascotExpressionMode.GROOVING
            }
            SmartMascotEmotion.CHILL_LOFI,
            SmartMascotEmotion.LOVE_ROMANTIC,
            SmartMascotEmotion.HEARTBREAK_BALLAD -> MascotExpressionMode.CHILL
            SmartMascotEmotion.CLASSICAL_MAESTRO -> {
                if (vocalEnergy > 0.58f) MascotExpressionMode.SINGING else MascotExpressionMode.LISTENING
            }
            SmartMascotEmotion.SYNTH_GROOVE -> {
                when {
                    vocalEnergy > 0.68f -> MascotExpressionMode.SINGING
                    bassEnergy > 0.76f -> MascotExpressionMode.HYPED
                    else -> MascotExpressionMode.GROOVING
                }
            }
            SmartMascotEmotion.SLEEPY_NIGHT -> MascotExpressionMode.SLEEPY
            SmartMascotEmotion.KARAOKE_SING -> MascotExpressionMode.SINGING
            SmartMascotEmotion.IDLE_CURIOUS -> MascotExpressionMode.LISTENING
        }
    }

    /**
     * Generates a crisp, natural reactive remark when the user taps Bounzy.
     */
    fun buildReactionLine(
        emotion: SmartMascotEmotion,
        trackTitle: String,
        artist: String,
        bpm: Int,
        codec: String,
        tapCount: Int,
    ): String {
        val cleanTitle = trackTitle.trim().take(28)
        val cleanArtist = artist.trim().take(22)
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        if (tapCount > 0 && tapCount % 3 == 0) {
            return if (cleanTitle.isNotBlank()) "360 spin for $cleanTitle!" else "Triple-tap 360 spin!"
        }
        return when (emotion) {
            SmartMascotEmotion.HYPE_DROP -> if (bpm > 0) "$bpm BPM drop hitting clean!" else "Sub-bass locked in!"
            SmartMascotEmotion.ROCK_HEADBANG -> if (cleanArtist.isNotBlank()) "Headbanging to $cleanArtist!" else "Turn the cabinet up!"
            SmartMascotEmotion.CYBER_HYPERPOP -> "Synth pulse at peak velocity!"
            SmartMascotEmotion.LOVE_ROMANTIC -> if (cleanTitle.isNotBlank()) "$cleanTitle hits right in the feels." else "Pure golden-hour melody."
            SmartMascotEmotion.CHILL_LOFI -> if (hour >= 21 || hour < 5) "Late-night warm tape session." else "Smooth chill groove locked."
            SmartMascotEmotion.KARAOKE_SING -> "Mic is hot — sing the hook!"
            SmartMascotEmotion.HEARTBREAK_BALLAD -> "Deep cut hours. Lyrics ready."
            SmartMascotEmotion.CLASSICAL_MAESTRO -> if (codec.isNotBlank()) "$codec full dynamic clarity." else "Full orchestral dynamics."
            SmartMascotEmotion.VINYL_CRATE_DIGGER -> "33 RPM wax spinning warm."
            SmartMascotEmotion.SLEEPY_NIGHT -> "Sleep timer armed. Rest easy."
            SmartMascotEmotion.SYNTH_GROOVE -> if (cleanTitle.isNotBlank()) "In the pocket on $cleanTitle." else "Groove locked in."
            SmartMascotEmotion.IDLE_CURIOUS -> when {
                hour < 12 -> "Morning! Ready to spin a track?"
                hour < 18 -> "Afternoon crate is open."
                else -> "Evening deck ready whenever you are."
            }
        }
    }
}

// =============================================================================
// INTERNAL PARTICLE & CHOREOGRAPHY PHYSICS ENGINE
// =============================================================================

private enum class MascotParticleKind {
    SPARKLE_4PT,
    EIGHTH_NOTE,
    DOUBLE_NOTE,
    HEART_MINI,
    ZZZ_GLYPH,
    SHOCK_DOT,
    VINYL_GLINT,
}

private class MascotParticle(
    var x: Float = 0f,
    var y: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var age: Float = 0f,
    var lifetime: Float = 1f,
    var size: Float = 0.04f,
    var rotation: Float = 0f,
    var rotSpeed: Float = 0f,
    var kind: MascotParticleKind = MascotParticleKind.SPARKLE_4PT,
    var useAccent: Boolean = true,
) {
    val alive: Boolean get() = age < lifetime
    val progress: Float get() = (age / lifetime).coerceIn(0f, 1f)
}

private class MascotPhysicsRig {
    // Beat & harmonic oscillation clocks
    var beatPhase: Float = 0f
    var subBeatPhase: Float = 0f
    var breathPhase: Float = 0f
    var scratchPhase: Float = 0f

    // Bass squash-and-stretch spring physics (1D mass-spring damper)
    var squashDisp: Float = 0f
    var squashVel: Float = 0f
    var prevBass: Float = 0f

    // Treble ear/antenna spring twitch physics (L & R slightly asymmetric for organic life)
    var earTwitchL: Float = 0f
    var earTwitchVelL: Float = 0f
    var earTwitchR: Float = 0f
    var earTwitchVelR: Float = 0f
    var prevTreble: Float = 0f

    // Head-nod cadence & stereo gaze tracking
    var headNodPitch: Float = 0f
    var headTiltDeg: Float = 0f
    var gazeOffsetX: Float = 0f
    var gazeOffsetY: Float = 0f

    // Natural blink timer
    var blinkCountdown: Float = 3.2f
    var blinkProgress: Float = 0f // 0 = open, 1 = fully shut
    var isBlinking: Boolean = false

    // Tap celebration joy window (seconds remaining)
    var tapJoyTimer: Float = 0f

    // Particle emitter cooldowns & pseudo-random seed
    var noteEmitCooldown: Float = 0f
    var sparkleEmitCooldown: Float = 0f
    var zzzEmitCooldown: Float = 0f
    var rngSeed: Int = 0x5B0A91

    val particles: MutableList<MascotParticle> = ArrayList(28)

    private fun nextRand(): Float {
        rngSeed = rngSeed * 1664525 + 1013904223
        val bits = (rngSeed ushr 8) and 0x00FFFFFF
        return bits / 16777216f
    }

    fun triggerTapBurst(isTripleSpin: Boolean) {
        tapJoyTimer = if (isTripleSpin) 2.2f else 1.45f
        squashVel -= 4.8f
        earTwitchVelL += 11f
        earTwitchVelR -= 11f
        val count = if (isTripleSpin) 11 else 7
        for (i in 0 until count) {
            val angle = -PI.toFloat() * 0.92f + (i.toFloat() / max(1, count - 1)) * (PI.toFloat() * 0.84f)
            val speed = 0.28f + nextRand() * 0.34f
            spawnParticle(
                x = 0.5f + cos(angle) * 0.14f,
                y = 0.42f + sin(angle) * 0.10f,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed - 0.16f,
                lifetime = 0.72f + nextRand() * 0.45f,
                size = 0.036f + nextRand() * 0.024f,
                rotSpeed = (nextRand() - 0.5f) * 180f,
                kind = when {
                    i % 3 == 0 -> MascotParticleKind.EIGHTH_NOTE
                    i % 3 == 1 -> MascotParticleKind.SPARKLE_4PT
                    else -> MascotParticleKind.HEART_MINI
                },
                useAccent = i % 2 == 0,
            )
        }
    }

    private fun spawnParticle(
        x: Float,
        y: Float,
        vx: Float,
        vy: Float,
        lifetime: Float,
        size: Float,
        rotSpeed: Float,
        kind: MascotParticleKind,
        useAccent: Boolean,
    ) {
        if (particles.size >= 24) {
            val reusable = particles.firstOrNull { !it.alive } ?: particles.minByOrNull { it.lifetime - it.age }
            if (reusable != null) {
                reusable.x = x
                reusable.y = y
                reusable.vx = vx
                reusable.vy = vy
                reusable.age = 0f
                reusable.lifetime = lifetime
                reusable.size = size
                reusable.rotation = 0f
                reusable.rotSpeed = rotSpeed
                reusable.kind = kind
                reusable.useAccent = useAccent
                return
            }
        }
        particles.add(
            MascotParticle(
                x = x,
                y = y,
                vx = vx,
                vy = vy,
                age = 0f,
                lifetime = lifetime,
                size = size,
                rotation = 0f,
                rotSpeed = rotSpeed,
                kind = kind,
                useAccent = useAccent,
            ),
        )
    }

    fun step(
        dt: Float,
        isPlaying: Boolean,
        bpm: Int,
        bass: Float,
        treble: Float,
        beatPulse: Float,
        stereoBalance: Float,
        expression: BounzeSmartMascotMoodEngine.MascotExpressionMode,
        auraMode: BounzeSmartMascotMoodEngine.MascotAuraMode,
    ) {
        val safeDt = dt.coerceIn(0.001f, 0.05f)
        val safeBpm = bpm.coerceIn(60, 200)
        val radPerSec = (safeBpm / 60f) * (2f * PI.toFloat())

        // 1. Advance musical & breathing clocks
        breathPhase = (breathPhase + safeDt * 1.95f) % (2f * PI.toFloat())
        if (isPlaying) {
            beatPhase = (beatPhase + safeDt * radPerSec) % (2f * PI.toFloat())
            subBeatPhase = (subBeatPhase + safeDt * radPerSec * 2f) % (2f * PI.toFloat())
            if (expression == BounzeSmartMascotMoodEngine.MascotExpressionMode.SCRATCHING) {
                scratchPhase = (scratchPhase + safeDt * radPerSec * 1.5f) % (2f * PI.toFloat())
            }
        } else {
            // Smoothly settle beat phase toward neutral rest
            beatPhase += (0f - beatPhase) * min(1f, safeDt * 3.5f)
        }

        // 2. Bass transient detection -> impulse into squash-and-stretch spring
        val bassDelta = (bass - prevBass).coerceAtLeast(0f)
        prevBass = bass
        val kickImpulse = if (isPlaying) {
            (bassDelta * 8.5f + (beatPulse - 0.35f).coerceAtLeast(0f) * 3.2f).coerceAtMost(2.6f)
        } else 0f
        squashVel += kickImpulse * safeDt * 24f

        // Spring damper integration (stiffness = 140, damping = 12)
        val squashTarget = if (isPlaying) bass * 0.24f else sin(breathPhase) * 0.025f
        val squashForce = (squashTarget - squashDisp) * 140f - squashVel * 12f
        squashVel += squashForce * safeDt
        squashDisp = (squashDisp + squashVel * safeDt).coerceIn(-0.45f, 0.45f)

        // 3. Treble transient detection -> sharp dual ear/antenna twitch
        val trebleDelta = (treble - prevTreble).coerceAtLeast(0f)
        prevTreble = treble
        if (isPlaying && (trebleDelta > 0.06f || treble > 0.56f)) {
            val strength = (trebleDelta * 26f + treble * 4.5f).coerceAtMost(14f)
            val sign = if (sin(subBeatPhase) >= 0f) 1f else -1f
            earTwitchVelL += strength * sign * safeDt * 18f
            earTwitchVelR -= strength * sign * 0.85f * safeDt * 18f
        }
        // Fast damped harmonic oscillator for ears/antennas
        val earForceL = -earTwitchL * 240f - earTwitchVelL * 15f
        earTwitchVelL += earForceL * safeDt
        earTwitchL = (earTwitchL + earTwitchVelL * safeDt).coerceIn(-1f, 1f)

        val earForceR = -earTwitchR * 230f - earTwitchVelR * 14.5f
        earTwitchVelR += earForceR * safeDt
        earTwitchR = (earTwitchR + earTwitchVelR * safeDt).coerceIn(-1f, 1f)

        // 4. BPM head-nod cadence & stereo gaze tracking
        val nodIntensity = when (expression) {
            BounzeSmartMascotMoodEngine.MascotExpressionMode.HYPED -> 1.45f
            BounzeSmartMascotMoodEngine.MascotExpressionMode.SCRATCHING -> 1.25f
            BounzeSmartMascotMoodEngine.MascotExpressionMode.GROOVING -> 1.0f
            BounzeSmartMascotMoodEngine.MascotExpressionMode.SINGING -> 0.85f
            BounzeSmartMascotMoodEngine.MascotExpressionMode.CHILL -> 0.55f
            BounzeSmartMascotMoodEngine.MascotExpressionMode.LISTENING -> 0.35f
            BounzeSmartMascotMoodEngine.MascotExpressionMode.SLEEPY -> 0.25f
        }
        val targetNod = if (isPlaying) {
            // Double-humped musical nod: crisp drop on downbeat, buoyant rebound on upbeat
            (sin(beatPhase) * 0.65f + sin(beatPhase * 2f) * 0.35f) * nodIntensity
        } else {
            sin(breathPhase * 0.6f) * 0.12f
        }
        headNodPitch += (targetNod - headNodPitch) * min(1f, safeDt * 16f)

        val targetTilt = if (isPlaying) {
            sin(beatPhase * 0.5f) * 6.4f * nodIntensity
        } else {
            sin(breathPhase * 0.45f) * 1.8f
        }
        headTiltDeg += (targetTilt - headTiltDeg) * min(1f, safeDt * 12f)

        // Subtle stereo eye gaze tracking
        val targetGazeX = if (isPlaying) {
            (stereoBalance * 0.9f + sin(beatPhase * 0.25f) * 0.28f).coerceIn(-1f, 1f)
        } else {
            sin(breathPhase * 0.35f) * 0.35f
        }
        val targetGazeY = if (expression == BounzeSmartMascotMoodEngine.MascotExpressionMode.SCRATCHING) {
            0.35f
        } else {
            -headNodPitch * 0.22f
        }
        gazeOffsetX += (targetGazeX - gazeOffsetX) * min(1f, safeDt * 8f)
        gazeOffsetY += (targetGazeY - gazeOffsetY) * min(1f, safeDt * 8f)

        // 5. Natural Blink Scheduler
        if (expression == BounzeSmartMascotMoodEngine.MascotExpressionMode.SLEEPY) {
            blinkProgress += (1f - blinkProgress) * min(1f, safeDt * 6f)
        } else if (isBlinking) {
            blinkProgress += safeDt * 13.5f
            if (blinkProgress >= 2f) {
                blinkProgress = 0f
                isBlinking = false
                blinkCountdown = 2.6f + nextRand() * 2.8f
            }
        } else {
            blinkProgress = 0f
            blinkCountdown -= safeDt
            if (blinkCountdown <= 0f) {
                isBlinking = true
            }
        }

        // 6. Tap joy decay
        if (tapJoyTimer > 0f) {
            tapJoyTimer = (tapJoyTimer - safeDt).coerceAtLeast(0f)
        }

        // 7. Audio-reactive particle emissions
        noteEmitCooldown = (noteEmitCooldown - safeDt).coerceAtLeast(0f)
        sparkleEmitCooldown = (sparkleEmitCooldown - safeDt).coerceAtLeast(0f)
        zzzEmitCooldown = (zzzEmitCooldown - safeDt).coerceAtLeast(0f)

        if (auraMode != BounzeSmartMascotMoodEngine.MascotAuraMode.CLEAN) {
            if (expression == BounzeSmartMascotMoodEngine.MascotExpressionMode.SLEEPY && zzzEmitCooldown <= 0f) {
                zzzEmitCooldown = 1.15f
                spawnParticle(
                    x = 0.72f + nextRand() * 0.08f,
                    y = 0.28f,
                    vx = 0.06f + nextRand() * 0.04f,
                    vy = -0.16f - nextRand() * 0.05f,
                    lifetime = 1.55f,
                    size = 0.042f,
                    rotSpeed = 12f,
                    kind = MascotParticleKind.ZZZ_GLYPH,
                    useAccent = true,
                )
            } else if (isPlaying) {
                // Bass-driven musical note emissions
                if ((bass > 0.50f || beatPulse > 0.44f) && noteEmitCooldown <= 0f) {
                    noteEmitCooldown = if (expression == BounzeSmartMascotMoodEngine.MascotExpressionMode.HYPED) 0.34f else 0.52f
                    val fromRight = nextRand() > 0.45f
                    val startX = if (fromRight) 0.80f + nextRand() * 0.06f else 0.14f + nextRand() * 0.06f
                    val kind = when {
                        expression == BounzeSmartMascotMoodEngine.MascotExpressionMode.SCRATCHING -> MascotParticleKind.VINYL_GLINT
                        nextRand() > 0.52f -> MascotParticleKind.DOUBLE_NOTE
                        else -> MascotParticleKind.EIGHTH_NOTE
                    }
                    spawnParticle(
                        x = startX,
                        y = 0.34f + nextRand() * 0.18f,
                        vx = (if (fromRight) 1f else -1f) * (0.08f + nextRand() * 0.08f),
                        vy = -0.22f - bass * 0.14f,
                        lifetime = 0.95f + nextRand() * 0.35f,
                        size = 0.042f + bass * 0.018f,
                        rotSpeed = (nextRand() - 0.5f) * 65f,
                        kind = kind,
                        useAccent = nextRand() > 0.35f,
                    )
                }

                // Treble-driven 4-point crisp sparkles
                if ((treble > 0.38f || trebleDelta > 0.08f) && sparkleEmitCooldown <= 0f) {
                    sparkleEmitCooldown = 0.24f + nextRand() * 0.16f
                    val angle = -PI.toFloat() * (0.12f + nextRand() * 0.76f)
                    spawnParticle(
                        x = 0.5f + cos(angle) * (0.34f + nextRand() * 0.08f),
                        y = 0.44f + sin(angle) * (0.28f + nextRand() * 0.08f),
                        vx = cos(angle) * (0.06f + treble * 0.12f),
                        vy = sin(angle) * (0.08f + treble * 0.12f) - 0.04f,
                        lifetime = 0.52f + nextRand() * 0.32f,
                        size = 0.028f + treble * 0.022f,
                        rotSpeed = 95f * (if (nextRand() > 0.5f) 1f else -1f),
                        kind = if (nextRand() > 0.25f) MascotParticleKind.SPARKLE_4PT else MascotParticleKind.SHOCK_DOT,
                        useAccent = nextRand() > 0.5f,
                    )
                }
            }
        }

        // 8. Step particles
        for (i in particles.indices) {
            val p = particles[i]
            if (!p.alive) continue
            p.age += safeDt
            p.x += p.vx * safeDt
            p.y += p.vy * safeDt
            p.vx *= (1f - safeDt * 1.1f).coerceAtLeast(0.8f)
            if (p.kind == MascotParticleKind.EIGHTH_NOTE || p.kind == MascotParticleKind.DOUBLE_NOTE) {
                p.x += sin(p.age * 7.5f) * 0.04f * safeDt
            }
            p.rotation += p.rotSpeed * safeDt
        }
    }
}

// =============================================================================
// MAIN AUDIO-REACTIVE MASCOT COMPOSABLE (100% BACKWARD-COMPATIBLE SIGNATURE)
// =============================================================================

@Composable
fun BounzeRedesignedSmartMascot(
    isPlaying: Boolean,
    bpm: Int = 120,
    bassEnergy: Float = 0.4f,
    vocalEnergy: Float = 0.35f,
    genre: String = "",
    title: String = "",
    activeLyricLine: String = "",
    karaokeActive: Boolean = false,
    sleepTimerActive: Boolean = false,
    bodyColor: Color = Color(0xFFCCFF00),
    accentColor: Color = Color(0xFFFF48B0),
    propOverride: BounzeSmartMascotMoodEngine.MascotPropOverride = BounzeSmartMascotMoodEngine.MascotPropOverride.AUTO,
    darkBackdrop: Boolean = true,
    size: Dp = 76.dp,
    onBoop: ((Int, BounzeSmartMascotMoodEngine.SmartMascotEmotion) -> Unit)? = null,
    modifier: Modifier = Modifier,
    finishStyle: BounzeSmartMascotMoodEngine.MascotFinishStyle = BounzeSmartMascotMoodEngine.MascotFinishStyle.MATTE_VINYL,
    auraMode: BounzeSmartMascotMoodEngine.MascotAuraMode = BounzeSmartMascotMoodEngine.MascotAuraMode.SPARK_NOTES,
    expressionOverride: BounzeSmartMascotMoodEngine.MascotExpressionMode? = null,
) {
    val haptic = LocalHapticFeedback.current
    val telemetry by AudioAnalysisBus.telemetry.collectAsState()

    // Merge real-time AudioAnalysisBus telemetry with caller-supplied baseline energies
    val fusedBassRaw = if (isPlaying) {
        max(bassEnergy.coerceIn(0f, 1f), max(telemetry.bassEnergy, telemetry.subBassEnergy * 0.92f).coerceIn(0f, 1f))
    } else 0f

    val fusedVocalRaw = if (isPlaying) {
        val centerVocal = if (telemetry.centerVocalEnergy >= 0f) telemetry.centerVocalEnergy else telemetry.midEnergy
        max(vocalEnergy.coerceIn(0f, 1f), centerVocal.coerceIn(0f, 1f))
    } else 0f

    val fusedTrebleRaw = if (isPlaying) {
        val liveTreb = telemetry.trebleEnergy.coerceIn(0f, 1f)
        if (liveTreb > 0.02f) liveTreb else (bassEnergy * 0.58f + vocalEnergy * 0.32f).coerceIn(0f, 0.85f)
    } else 0f

    val fusedBeatPulse = if (isPlaying) {
        telemetry.beatPulse.coerceIn(0f, 1f)
    } else 0f

    val stereoBalance = remember(telemetry.leftVu, telemetry.rightVu) {
        ((telemetry.rightVu - telemetry.leftVu) * 2.2f).coerceIn(-1f, 1f)
    }

    val emotion = remember(
        isPlaying, bpm, genre, title, activeLyricLine, karaokeActive, sleepTimerActive, fusedBassRaw,
    ) {
        BounzeSmartMascotMoodEngine.inferEmotion(
            isPlaying = isPlaying,
            bpm = bpm,
            genre = genre,
            title = title,
            karaokeActive = karaokeActive,
            sleepTimerActive = sleepTimerActive,
            activeLyricLine = activeLyricLine,
            bassEnergy = fusedBassRaw,
        )
    }

    val expression = remember(
        expressionOverride, emotion, isPlaying, fusedBassRaw, fusedVocalRaw, fusedTrebleRaw, karaokeActive,
    ) {
        expressionOverride ?: BounzeSmartMascotMoodEngine.resolveExpressionMode(
            emotion = emotion,
            isPlaying = isPlaying,
            bassEnergy = fusedBassRaw,
            vocalEnergy = fusedVocalRaw,
            trebleEnergy = fusedTrebleRaw,
            karaokeActive = karaokeActive,
        )
    }

    val effectiveProp = remember(propOverride, emotion, expression) {
        if (propOverride != BounzeSmartMascotMoodEngine.MascotPropOverride.AUTO) propOverride
        else when {
            expression == BounzeSmartMascotMoodEngine.MascotExpressionMode.SINGING -> BounzeSmartMascotMoodEngine.MascotPropOverride.MIC
            expression == BounzeSmartMascotMoodEngine.MascotExpressionMode.SLEEPY -> BounzeSmartMascotMoodEngine.MascotPropOverride.NIGHTCAP
            emotion == BounzeSmartMascotMoodEngine.SmartMascotEmotion.HYPE_DROP ||
                emotion == BounzeSmartMascotMoodEngine.SmartMascotEmotion.ROCK_HEADBANG -> BounzeSmartMascotMoodEngine.MascotPropOverride.SHADES
            emotion == BounzeSmartMascotMoodEngine.SmartMascotEmotion.CYBER_HYPERPOP -> BounzeSmartMascotMoodEngine.MascotPropOverride.CYBER_VISOR
            emotion == BounzeSmartMascotMoodEngine.SmartMascotEmotion.CLASSICAL_MAESTRO -> BounzeSmartMascotMoodEngine.MascotPropOverride.CROWN
            emotion == BounzeSmartMascotMoodEngine.SmartMascotEmotion.LOVE_ROMANTIC -> BounzeSmartMascotMoodEngine.MascotPropOverride.HEARTS
            else -> BounzeSmartMascotMoodEngine.MascotPropOverride.HEADPHONES_ONLY
        }
    }

    val rig = remember { MascotPhysicsRig() }
    var frameTick by remember { mutableIntStateOf(0) }
    var tapCount by remember { mutableIntStateOf(0) }
    val boopJump = remember { Animatable(0f) }
    val spinDeg = remember { Animatable(0f) }

    // Smooth expression morphing blend (0..1) whenever expression changes
    var lastExpression by remember { mutableStateOf(expression) }
    val exprTransition = remember { Animatable(1f) }
    LaunchedEffect(expression) {
        if (expression != lastExpression) {
            exprTransition.snapTo(0f)
            exprTransition.animateTo(1f, tween(durationMillis = 220, easing = FastOutSlowInEasing))
            lastExpression = expression
        }
    }

    // Smoothly animate body & accent color changes when swapping wardrobe finishes
    val animatedBodyColor by animateColorAsState(
        targetValue = bodyColor,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "mascot_body_color",
    )
    val animatedAccentColor by animateColorAsState(
        targetValue = accentColor,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "mascot_accent_color",
    )

    val liveBass by animateFloatAsState(
        targetValue = fusedBassRaw,
        animationSpec = spring(dampingRatio = 0.56f, stiffness = 360f),
        label = "mascot_bass",
    )
    val liveVocal by animateFloatAsState(
        targetValue = fusedVocalRaw,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 400f),
        label = "mascot_vocal",
    )
    val liveTreble by animateFloatAsState(
        targetValue = fusedTrebleRaw,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 460f),
        label = "mascot_treble",
    )
    val liveBeatPulse by animateFloatAsState(
        targetValue = fusedBeatPulse,
        animationSpec = spring(dampingRatio = 0.48f, stiffness = 480f),
        label = "mascot_beat_pulse",
    )

    // Tap spring jump + 360 spin every 3rd tap
    LaunchedEffect(tapCount) {
        if (tapCount > 0) {
            val isTriple = tapCount % 3 == 0
            rig.triggerTapBurst(isTripleSpin = isTriple)
            boopJump.snapTo(0f)
            boopJump.animateTo(1f, spring(dampingRatio = 0.46f, stiffness = 620f))
            boopJump.animateTo(0f, spring(dampingRatio = 0.38f, stiffness = 260f))
            if (isTriple) {
                spinDeg.snapTo(0f)
                spinDeg.animateTo(360f, spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessLow))
                spinDeg.snapTo(0f)
            }
        }
    }

    // Continuous 60fps+ physics loop (runs for both playing and gentle idle breathing/blinking)
    LaunchedEffect(isPlaying, bpm, expression, auraMode) {
        var lastNs = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNs != 0L) {
                    val dt = (now - lastNs) / 1_000_000_000f
                    rig.step(
                        dt = dt,
                        isPlaying = isPlaying,
                        bpm = bpm,
                        bass = liveBass,
                        treble = liveTreble,
                        beatPulse = liveBeatPulse,
                        stereoBalance = stereoBalance,
                        expression = expression,
                        auraMode = auraMode,
                    )
                    frameTick = (frameTick + 1) and 0x7FFFFFFF
                }
                lastNs = now
            }
        }
    }

    val interactionSource = remember { MutableInteractionSource() }

    Canvas(
        modifier = modifier
            .size(size)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                tapCount++
                onBoop?.invoke(tapCount, emotion)
            },
    ) {
        // Read frameTick to bind Canvas invalidation cleanly to the physics clock
        @Suppress("UNUSED_VARIABLE")
        val tick = frameTick

        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val ink = MascotInkDark

        val headbangBoost = when {
            emotion == BounzeSmartMascotMoodEngine.SmartMascotEmotion.ROCK_HEADBANG -> 1.48f
            expression == BounzeSmartMascotMoodEngine.MascotExpressionMode.HYPED -> 1.32f
            expression == BounzeSmartMascotMoodEngine.MascotExpressionMode.SLEEPY -> 0.25f
            expression == BounzeSmartMascotMoodEngine.MascotExpressionMode.CHILL -> 0.62f
            else -> 1f
        }

        // Physical bounce & squash-stretch computation
        val rhythmHop = if (isPlaying) abs(sin(rig.beatPhase)) * (h * 0.068f * headbangBoost) else sin(rig.breathPhase) * h * 0.012f
        val tapLift = boopJump.value * (h * 0.145f)
        val nodShiftY = rig.headNodPitch * (h * 0.024f)

        val squashX = (1f + rig.squashDisp * 0.28f + liveBass * 0.075f - boopJump.value * 0.095f).coerceIn(0.84f, 1.20f)
        val stretchY = (1f - rig.squashDisp * 0.22f - liveBass * 0.055f + boopJump.value * 0.115f).coerceIn(0.84f, 1.20f)
        val totalRotation = rig.headTiltDeg + spinDeg.value

        val bodyW = w * 0.54f * squashX
        val bodyH = h * 0.48f * stretchY
        val bodyTop = cy - bodyH * 0.40f - rhythmHop - tapLift + nodShiftY
        val bodyLeft = cx - bodyW * 0.5f
        val bodyCenterY = bodyTop + bodyH * 0.5f

        // 1. BACKGROUND AURA / SPECTRUM / VINYL HALO
        drawMascotStageAura(
            cx = cx,
            cy = bodyCenterY,
            w = w,
            h = h,
            isPlaying = isPlaying,
            bass = liveBass,
            treble = liveTreble,
            beatPulse = liveBeatPulse,
            beatPhase = rig.beatPhase,
            accentColor = animatedAccentColor,
            bodyColor = animatedBodyColor,
            auraMode = auraMode,
            fftBins = telemetry.fftBins,
        )

        // 2. GROUND CONTACT SHADOW (tightens and softens dynamically during jumps)
        val altitudeRatio = ((rhythmHop + tapLift) / (h * 0.34f)).coerceIn(0f, 1f)
        val shadowScale = (1f - altitudeRatio * 0.46f).coerceIn(0.46f, 1f)
        val shadowAlpha = (0.34f - altitudeRatio * 0.16f).coerceIn(0.12f, 0.34f)
        drawOval(
            color = Color.Black.copy(alpha = shadowAlpha),
            topLeft = Offset(cx - w * 0.26f * shadowScale, h * 0.875f),
            size = Size(w * 0.52f * shadowScale, h * 0.082f),
        )

        // 3. ARTICULATED CHARACTER RIG (Legs, Arms, Headphones, Body, Props, Face)
        rotate(degrees = totalRotation, pivot = Offset(cx, cy)) {
            val limbStroke = w * 0.042f

            // Articulated rhythmic legs
            drawMascotLegs(
                cx = cx,
                w = w,
                h = h,
                bodyW = bodyW,
                bodyTop = bodyTop,
                bodyH = bodyH,
                rhythmHop = rhythmHop,
                tapLift = tapLift,
                beatPhase = rig.beatPhase,
                isPlaying = isPlaying,
                expression = expression,
                limbStroke = limbStroke,
                ink = ink,
            )

            // Articulated expressive arms (and miniature DJ turntable when SCRATCHING!)
            drawMascotArmsAndDeck(
                cx = cx,
                w = w,
                h = h,
                bodyLeft = bodyLeft,
                bodyW = bodyW,
                bodyTop = bodyTop,
                bodyH = bodyH,
                beatPhase = rig.beatPhase,
                scratchPhase = rig.scratchPhase,
                isPlaying = isPlaying,
                tapJoyActive = rig.tapJoyTimer > 0f,
                expression = expression,
                limbStroke = limbStroke,
                ink = ink,
                accentColor = animatedAccentColor,
            )

            // Crisp die-cut outline halo when rendered over dark studio surfaces
            if (darkBackdrop) {
                val pad = w * 0.042f
                drawRoundRect(
                    color = Color(0xFFF6F4EE).copy(alpha = 0.92f),
                    topLeft = Offset(bodyLeft - pad, bodyTop - pad),
                    size = Size(bodyW + pad * 2f, bodyH + pad * 2f),
                    cornerRadius = CornerRadius(bodyW * 0.43f, bodyW * 0.43f),
                )
            }

            // Treble-twitching twin hardware antennas / acoustic ear-studs behind headband
            drawTrebleAntennas(
                cx = cx,
                w = w,
                h = h,
                bodyW = bodyW,
                bodyTop = bodyTop,
                twitchL = rig.earTwitchL,
                twitchR = rig.earTwitchR,
                treble = liveTreble,
                isPlaying = isPlaying,
                ink = ink,
                accentColor = animatedAccentColor,
            )

            // Over-ear studio headphone headband + beat-reactive glowing LED ear cups
            drawStudioHeadphonesWithLedRings(
                cx = cx,
                w = w,
                h = h,
                bodyLeft = bodyLeft,
                bodyW = bodyW,
                bodyTop = bodyTop,
                bodyH = bodyH,
                bass = liveBass,
                beatPulse = liveBeatPulse,
                twitchL = rig.earTwitchL,
                twitchR = rig.earTwitchR,
                isPlaying = isPlaying,
                ink = ink,
                accentColor = animatedAccentColor,
            )

            // Top accessories (Crown or Nightcap)
            drawTopHeadgearProp(
                cx = cx,
                w = w,
                h = h,
                bodyLeft = bodyLeft,
                bodyW = bodyW,
                bodyTop = bodyTop,
                bodyH = bodyH,
                beatPhase = rig.beatPhase,
                prop = effectiveProp,
                ink = ink,
            )

            // Main tactile BOUNZY chassis body with selectable hardware finish
            drawMascotChassisBody(
                w = w,
                h = h,
                bodyLeft = bodyLeft,
                bodyTop = bodyTop,
                bodyW = bodyW,
                bodyH = bodyH,
                bodyColor = animatedBodyColor,
                accentColor = animatedAccentColor,
                finishStyle = finishStyle,
                beatPulse = liveBeatPulse,
                ink = ink,
            )

            // Expressive face rig (7 expressions + smooth blink + tap joy + props)
            val isTapHappy = rig.tapJoyTimer > 0f
            drawMascotExpressiveFace(
                cx = cx,
                w = w,
                h = h,
                bodyLeft = bodyLeft,
                bodyTop = bodyTop,
                bodyW = bodyW,
                bodyH = bodyH,
                expression = expression,
                emotion = emotion,
                prop = effectiveProp,
                isPlaying = isPlaying,
                isTapHappy = isTapHappy,
                blinkClosure = (1f - abs(rig.blinkProgress - 1f)).coerceIn(0f, 1f).let {
                    if (expression == BounzeSmartMascotMoodEngine.MascotExpressionMode.SLEEPY) 1f
                    else if (rig.isBlinking) it else 0f
                },
                gazeX = rig.gazeOffsetX,
                gazeY = rig.gazeOffsetY,
                bass = liveBass,
                vocal = liveVocal,
                treble = liveTreble,
                beatPhase = rig.beatPhase,
                exprAlpha = exprTransition.value,
                fftBins = telemetry.fftBins,
                accentColor = animatedAccentColor,
                ink = ink,
            )
        }

        // 4. FOREGROUND MICRO-SPARKLES & MUSICAL NOTE PARTICLES
        drawMascotParticles(
            w = w,
            h = h,
            particles = rig.particles,
            bodyColor = animatedBodyColor,
            accentColor = animatedAccentColor,
            ink = ink,
        )
    }
}

// =============================================================================
// VECTOR DRAWING SUBSYSTEMS (MODULAR, HARDWARE-PRECISION CANVAS CRAFT)
// =============================================================================

private fun DrawScope.drawMascotStageAura(
    cx: Float,
    cy: Float,
    w: Float,
    h: Float,
    isPlaying: Boolean,
    bass: Float,
    treble: Float,
    beatPulse: Float,
    beatPhase: Float,
    accentColor: Color,
    bodyColor: Color,
    auraMode: BounzeSmartMascotMoodEngine.MascotAuraMode,
    fftBins: List<Float>,
) {
    if (auraMode == BounzeSmartMascotMoodEngine.MascotAuraMode.CLEAN) return

    when (auraMode) {
        BounzeSmartMascotMoodEngine.MascotAuraMode.PULSE_RING,
        BounzeSmartMascotMoodEngine.MascotAuraMode.SPARK_NOTES -> {
            if (isPlaying && (bass > 0.34f || beatPulse > 0.25f)) {
                val energy = max(bass, beatPulse)
                val innerR = w * (0.37f + energy * 0.085f)
                val outerR = w * (0.42f + energy * 0.115f)
                drawCircle(
                    color = accentColor.copy(alpha = (energy * 0.34f).coerceIn(0f, 0.36f)),
                    radius = innerR,
                    center = Offset(cx, cy),
                    style = Stroke(width = w * 0.022f),
                )
                drawCircle(
                    color = bodyColor.copy(alpha = (energy * 0.20f).coerceIn(0f, 0.22f)),
                    radius = outerR,
                    center = Offset(cx, cy),
                    style = Stroke(width = w * 0.012f),
                )
            }
        }
        BounzeSmartMascotMoodEngine.MascotAuraMode.VINYL_HALO -> {
            val haloR = w * 0.44f
            rotate(degrees = (beatPhase * 180f / PI.toFloat()) * 0.5f, pivot = Offset(cx, cy)) {
                drawCircle(
                    color = Color(0xFF1A1D24).copy(alpha = 0.72f),
                    radius = haloR,
                    center = Offset(cx, cy),
                )
                for (groove in 1..3) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.12f),
                        radius = haloR * (0.68f + groove * 0.08f),
                        center = Offset(cx, cy),
                        style = Stroke(width = w * 0.008f),
                    )
                }
                drawArc(
                    color = accentColor.copy(alpha = if (isPlaying) 0.55f else 0.22f),
                    startAngle = -35f,
                    sweepAngle = 55f,
                    useCenter = false,
                    topLeft = Offset(cx - haloR * 0.92f, cy - haloR * 0.92f),
                    size = Size(haloR * 1.84f, haloR * 1.84f),
                    style = Stroke(width = w * 0.022f, cap = StrokeCap.Round),
                )
            }
        }
        BounzeSmartMascotMoodEngine.MascotAuraMode.SPECTRUM_ARC -> {
            val barCount = 16
            val arcR = w * 0.43f
            for (i in 0 until barCount) {
                val angleDeg = 195f + (i.toFloat() / (barCount - 1)) * 150f
                val rad = angleDeg * PI.toFloat() / 180f
                val binVal = if (isPlaying && fftBins.isNotEmpty()) {
                    val idx = ((i.toFloat() / barCount) * fftBins.size).toInt().coerceIn(0, fftBins.lastIndex)
                    max(fftBins[idx], (bass * 0.5f + treble * 0.4f) * (0.4f + 0.6f * abs(sin(beatPhase + i * 0.4f))))
                } else if (isPlaying) {
                    (0.25f + bass * 0.55f) * abs(sin(beatPhase + i * 0.5f))
                } else 0.08f
                val len = w * (0.028f + binVal.coerceIn(0f, 1f) * 0.068f)
                val p0 = Offset(cx + cos(rad) * arcR, cy + sin(rad) * arcR)
                val p1 = Offset(cx + cos(rad) * (arcR + len), cy + sin(rad) * (arcR + len))
                val col = if (i % 2 == 0) accentColor else bodyColor
                drawLine(
                    color = col.copy(alpha = if (isPlaying) 0.78f else 0.25f),
                    start = p0,
                    end = p1,
                    strokeWidth = w * 0.020f,
                    cap = StrokeCap.Round,
                )
            }
        }
        BounzeSmartMascotMoodEngine.MascotAuraMode.CLEAN -> Unit
    }
}

private fun DrawScope.drawMascotLegs(
    cx: Float,
    w: Float,
    h: Float,
    bodyW: Float,
    bodyTop: Float,
    bodyH: Float,
    rhythmHop: Float,
    tapLift: Float,
    beatPhase: Float,
    isPlaying: Boolean,
    expression: BounzeSmartMascotMoodEngine.MascotExpressionMode,
    limbStroke: Float,
    ink: Color,
) {
    val legTop = bodyTop + bodyH * 0.94f
    val legBot = (h * 0.865f - rhythmHop * 0.58f - tapLift * 0.45f).coerceAtLeast(legTop + h * 0.05f)
    val swingAmp = when (expression) {
        BounzeSmartMascotMoodEngine.MascotExpressionMode.HYPED -> 0.065f
        BounzeSmartMascotMoodEngine.MascotExpressionMode.SLEEPY -> 0.01f
        else -> 0.044f
    }
    val swing = if (isPlaying) sin(beatPhase) * w * swingAmp else 0f
    val leftKneeX = cx - bodyW * 0.22f - swing * 0.4f
    val rightKneeX = cx + bodyW * 0.22f + swing * 0.4f
    val footLeft = Offset(cx - bodyW * 0.26f - swing, legBot)
    val footRight = Offset(cx + bodyW * 0.26f + swing, legBot)

    // Left leg + sneaker toe
    drawLine(ink, Offset(cx - bodyW * 0.19f, legTop), Offset(leftKneeX, (legTop + legBot) * 0.52f), strokeWidth = limbStroke, cap = StrokeCap.Round)
    drawLine(ink, Offset(leftKneeX, (legTop + legBot) * 0.52f), footLeft, strokeWidth = limbStroke, cap = StrokeCap.Round)
    drawLine(ink, footLeft, Offset(footLeft.x - w * 0.042f, footLeft.y), strokeWidth = limbStroke * 1.05f, cap = StrokeCap.Round)

    // Right leg + sneaker toe
    drawLine(ink, Offset(cx + bodyW * 0.19f, legTop), Offset(rightKneeX, (legTop + legBot) * 0.52f), strokeWidth = limbStroke, cap = StrokeCap.Round)
    drawLine(ink, Offset(rightKneeX, (legTop + legBot) * 0.52f), footRight, strokeWidth = limbStroke, cap = StrokeCap.Round)
    drawLine(ink, footRight, Offset(footRight.x + w * 0.042f, footRight.y), strokeWidth = limbStroke * 1.05f, cap = StrokeCap.Round)
}

private fun DrawScope.drawMascotArmsAndDeck(
    cx: Float,
    w: Float,
    h: Float,
    bodyLeft: Float,
    bodyW: Float,
    bodyTop: Float,
    bodyH: Float,
    beatPhase: Float,
    scratchPhase: Float,
    isPlaying: Boolean,
    tapJoyActive: Boolean,
    expression: BounzeSmartMascotMoodEngine.MascotExpressionMode,
    limbStroke: Float,
    ink: Color,
    accentColor: Color,
) {
    val armY = bodyTop + bodyH * 0.54f
    val leftShoulder = Offset(bodyLeft + w * 0.01f, armY)
    val rightShoulder = Offset(bodyLeft + bodyW - w * 0.01f, armY)

    when {
        tapJoyActive || expression == BounzeSmartMascotMoodEngine.MascotExpressionMode.HYPED -> {
            // Both arms raised cheering / pumping to the beat!
            val pump = if (isPlaying) abs(cos(beatPhase)) * h * 0.09f else h * 0.04f
            drawLine(ink, leftShoulder, Offset(bodyLeft - w * 0.12f, armY - h * 0.11f - pump), strokeWidth = limbStroke, cap = StrokeCap.Round)
            drawLine(ink, rightShoulder, Offset(bodyLeft + bodyW + w * 0.12f, armY - h * 0.11f - pump), strokeWidth = limbStroke, cap = StrokeCap.Round)
        }
        expression == BounzeSmartMascotMoodEngine.MascotExpressionMode.SCRATCHING -> {
            // Left arm holding headphone cup, right arm scratching a miniature vinyl platter!
            drawLine(ink, leftShoulder, Offset(bodyLeft - w * 0.07f, bodyTop + bodyH * 0.34f), strokeWidth = limbStroke, cap = StrokeCap.Round)

            val platterCenter = Offset(bodyLeft + bodyW + w * 0.08f, armY + h * 0.10f)
            val platterR = w * 0.115f
            val scratchShift = sin(scratchPhase) * w * 0.045f

            // Miniature turntable deck
            drawCircle(Color(0xFF141519), platterR, platterCenter)
            drawCircle(Color.White.copy(alpha = 0.22f), platterR * 0.72f, platterCenter, style = Stroke(w * 0.010f))
            drawCircle(accentColor, platterR * 0.34f, platterCenter)
            drawCircle(ink, platterR * 0.10f, platterCenter)

            // Scratching hand sliding across the record
            drawLine(
                ink,
                rightShoulder,
                Offset(platterCenter.x - w * 0.02f + scratchShift, platterCenter.y - platterR * 0.22f),
                strokeWidth = limbStroke,
                cap = StrokeCap.Round,
            )
        }
        expression == BounzeSmartMascotMoodEngine.MascotExpressionMode.SLEEPY -> {
            // Relaxed drooped arms
            drawLine(ink, leftShoulder, Offset(bodyLeft - w * 0.07f, armY + h * 0.11f), strokeWidth = limbStroke, cap = StrokeCap.Round)
            drawLine(ink, rightShoulder, Offset(bodyLeft + bodyW + w * 0.07f, armY + h * 0.11f), strokeWidth = limbStroke, cap = StrokeCap.Round)
        }
        else -> {
            // Signature BOUNZY stance: left arm relaxed, right arm grooving/waving on beat
            val waveLift = if (isPlaying) abs(cos(beatPhase)) * h * 0.14f else 0f
            val swayX = if (isPlaying) sin(beatPhase) * w * 0.025f else 0f
            drawLine(ink, leftShoulder, Offset(bodyLeft - w * 0.095f, armY + h * 0.075f), strokeWidth = limbStroke, cap = StrokeCap.Round)
            drawLine(
                ink,
                rightShoulder,
                Offset(bodyLeft + bodyW + w * 0.115f + swayX, armY - h * 0.085f - waveLift),
                strokeWidth = limbStroke,
                cap = StrokeCap.Round,
            )
        }
    }
}

private fun DrawScope.drawTrebleAntennas(
    cx: Float,
    w: Float,
    h: Float,
    bodyW: Float,
    bodyTop: Float,
    twitchL: Float,
    twitchR: Float,
    treble: Float,
    isPlaying: Boolean,
    ink: Color,
    accentColor: Color,
) {
    // Subtle twin hardware audio-receptor antennas perched on the upper headband shoulder
    val baseY = bodyTop - h * 0.045f
    val leftBase = Offset(cx - bodyW * 0.34f, baseY)
    val rightBase = Offset(cx + bodyW * 0.34f, baseY)

    val tipOffsetL = Offset(-w * 0.055f + twitchL * w * 0.055f, -h * (0.095f + treble * 0.022f))
    val tipOffsetR = Offset(w * 0.055f + twitchR * w * 0.055f, -h * (0.095f + treble * 0.022f))
    val leftTip = leftBase + tipOffsetL
    val rightTip = rightBase + tipOffsetR

    val stalkW = w * 0.026f
    val bulbR = w * (0.030f + if (isPlaying) treble * 0.014f else 0f)

    // Left antenna
    drawLine(ink, leftBase, leftTip, strokeWidth = stalkW, cap = StrokeCap.Round)
    if (isPlaying && treble > 0.38f) {
        drawCircle(accentColor.copy(alpha = (treble * 0.55f).coerceIn(0f, 0.55f)), bulbR * 1.85f, leftTip)
    }
    drawCircle(accentColor, bulbR, leftTip)
    drawCircle(ink, bulbR, leftTip, style = Stroke(w * 0.016f))

    // Right antenna
    drawLine(ink, rightBase, rightTip, strokeWidth = stalkW, cap = StrokeCap.Round)
    if (isPlaying && treble > 0.38f) {
        drawCircle(accentColor.copy(alpha = (treble * 0.55f).coerceIn(0f, 0.55f)), bulbR * 1.85f, rightTip)
    }
    drawCircle(accentColor, bulbR, rightTip)
    drawCircle(ink, bulbR, rightTip, style = Stroke(w * 0.016f))
}

private fun DrawScope.drawStudioHeadphonesWithLedRings(
    cx: Float,
    w: Float,
    h: Float,
    bodyLeft: Float,
    bodyW: Float,
    bodyTop: Float,
    bodyH: Float,
    bass: Float,
    beatPulse: Float,
    twitchL: Float,
    twitchR: Float,
    isPlaying: Boolean,
    ink: Color,
    accentColor: Color,
) {
    // Machined over-ear studio headband arc
    val bandRectTop = bodyTop - h * 0.108f
    val bandTL = Offset(bodyLeft - w * 0.062f, bandRectTop)
    val bandSize = Size(bodyW + w * 0.124f, bodyH * 0.78f)

    drawArc(
        color = ink,
        startAngle = 190f,
        sweepAngle = 160f,
        useCenter = false,
        topLeft = bandTL,
        size = bandSize,
        style = Stroke(width = w * 0.084f, cap = StrokeCap.Round),
    )
    // Inner metallic band highlight
    drawArc(
        color = Color(0xFF2B2F3A),
        startAngle = 196f,
        sweepAngle = 148f,
        useCenter = false,
        topLeft = bandTL,
        size = bandSize,
        style = Stroke(width = w * 0.052f, cap = StrokeCap.Round),
    )
    // Accent studio cable stripe
    drawArc(
        color = accentColor,
        startAngle = 204f,
        sweepAngle = 132f,
        useCenter = false,
        topLeft = bandTL,
        size = bandSize,
        style = Stroke(width = w * 0.024f, cap = StrokeCap.Round),
    )

    // Twin bass-expanding studio ear cups with treble micro-twitch & beat-reactive LED rings
    val energy = max(bass, beatPulse)
    val cupW = w * (0.126f + energy * 0.030f)
    val cupH = h * (0.232f + energy * 0.036f)
    val cupY = bodyTop + bodyH * 0.23f

    val leftCupCenter = Offset(bodyLeft - cupW * 0.22f, cupY + cupH * 0.5f + twitchL * h * 0.018f)
    val rightCupCenter = Offset(bodyLeft + bodyW + cupW * 0.22f, cupY + cupH * 0.5f + twitchR * h * 0.018f)

    // Beat-reactive glowing LED halo behind ear cups
    val ledGlowAlpha = if (isPlaying) (0.22f + energy * 0.52f).coerceIn(0.18f, 0.72f) else 0.12f
    val haloR = cupH * (0.64f + energy * 0.22f)
    val glowBrushL = Brush.radialGradient(
        colors = listOf(accentColor.copy(alpha = ledGlowAlpha), Color.Transparent),
        center = leftCupCenter,
        radius = haloR,
    )
    val glowBrushR = Brush.radialGradient(
        colors = listOf(accentColor.copy(alpha = ledGlowAlpha), Color.Transparent),
        center = rightCupCenter,
        radius = haloR,
    )
    drawCircle(brush = glowBrushL, radius = haloR, center = leftCupCenter)
    drawCircle(brush = glowBrushR, radius = haloR, center = rightCupCenter)

    // Draw Left & Right Ear Cups
    val leftCupTL = Offset(leftCupCenter.x - cupW * 0.5f, leftCupCenter.y - cupH * 0.5f)
    val rightCupTL = Offset(rightCupCenter.x - cupW * 0.5f, rightCupCenter.y - cupH * 0.5f)
    val cupRadius = CornerRadius(cupW * 0.46f, cupW * 0.46f)

    // Outer housing
    drawRoundRect(ink, leftCupTL, Size(cupW, cupH), cupRadius)
    drawRoundRect(ink, rightCupTL, Size(cupW, cupH), cupRadius)

    // Beat-reactive glowing LED ring inlay inside each cup
    val ledColor = if (isPlaying && energy > 0.55f) Color.White.copy(alpha = 0.28f).compositeOverSafe(accentColor) else accentColor
    val ledStroke = w * (0.018f + energy * 0.009f)
    val insetX = cupW * 0.22f
    val insetY = cupH * 0.18f

    drawRoundRect(
        color = Color(0xFF1F222A),
        topLeft = Offset(leftCupTL.x + insetX * 0.7f, leftCupTL.y + insetY * 0.7f),
        size = Size(cupW - insetX * 1.4f, cupH - insetY * 1.4f),
        cornerRadius = CornerRadius(cupW * 0.34f, cupW * 0.34f),
    )
    drawRoundRect(
        color = ledColor.copy(alpha = if (isPlaying) 0.72f + energy * 0.28f else 0.55f),
        topLeft = Offset(leftCupTL.x + insetX, leftCupTL.y + insetY),
        size = Size(cupW - insetX * 2f, cupH - insetY * 2f),
        cornerRadius = CornerRadius(cupW * 0.32f, cupW * 0.32f),
        style = Stroke(width = ledStroke),
    )

    drawRoundRect(
        color = Color(0xFF1F222A),
        topLeft = Offset(rightCupTL.x + insetX * 0.7f, rightCupTL.y + insetY * 0.7f),
        size = Size(cupW - insetX * 1.4f, cupH - insetY * 1.4f),
        cornerRadius = CornerRadius(cupW * 0.34f, cupW * 0.34f),
    )
    drawRoundRect(
        color = ledColor.copy(alpha = if (isPlaying) 0.72f + energy * 0.28f else 0.55f),
        topLeft = Offset(rightCupTL.x + insetX, rightCupTL.y + insetY),
        size = Size(cupW - insetX * 2f, cupH - insetY * 2f),
        cornerRadius = CornerRadius(cupW * 0.32f, cupW * 0.32f),
        style = Stroke(width = ledStroke),
    )
}

private fun Color.compositeOverSafe(base: Color): Color {
    val a = this.alpha
    return Color(
        red = (this.red * a + base.red * (1f - a)).coerceIn(0f, 1f),
        green = (this.green * a + base.green * (1f - a)).coerceIn(0f, 1f),
        blue = (this.blue * a + base.blue * (1f - a)).coerceIn(0f, 1f),
        alpha = 1f,
    )
}

private fun DrawScope.drawTopHeadgearProp(
    cx: Float,
    w: Float,
    h: Float,
    bodyLeft: Float,
    bodyW: Float,
    bodyTop: Float,
    bodyH: Float,
    beatPhase: Float,
    prop: BounzeSmartMascotMoodEngine.MascotPropOverride,
    ink: Color,
) {
    when (prop) {
        BounzeSmartMascotMoodEngine.MascotPropOverride.CROWN -> {
            val crownY = bodyTop - h * 0.045f
            val crownPath = Path().apply {
                moveTo(cx - bodyW * 0.25f, crownY)
                lineTo(cx - bodyW * 0.29f, crownY - h * 0.135f)
                lineTo(cx - bodyW * 0.10f, crownY - h * 0.055f)
                lineTo(cx, crownY - h * 0.175f)
                lineTo(cx + bodyW * 0.10f, crownY - h * 0.055f)
                lineTo(cx + bodyW * 0.29f, crownY - h * 0.135f)
                lineTo(cx + bodyW * 0.25f, crownY)
                close()
            }
            drawPath(
                crownPath,
                Brush.verticalGradient(listOf(Color(0xFFFFE57F), Color(0xFFFFC107))),
            )
            drawPath(crownPath, ink, style = Stroke(width = w * 0.025f, join = StrokeJoin.Round))
            // Precision crown jewel dots
            drawCircle(Color(0xFFFF48B0), w * 0.018f, Offset(cx, crownY - h * 0.048f))
            drawCircle(Color(0xFF00F5B8), w * 0.014f, Offset(cx - bodyW * 0.15f, crownY - h * 0.036f))
            drawCircle(Color(0xFF00F5B8), w * 0.014f, Offset(cx + bodyW * 0.15f, crownY - h * 0.036f))
        }
        BounzeSmartMascotMoodEngine.MascotPropOverride.NIGHTCAP -> {
            val pomBounce = sin(beatPhase) * h * 0.018f
            val capPath = Path().apply {
                moveTo(bodyLeft + bodyW * 0.09f, bodyTop + bodyH * 0.09f)
                quadraticTo(cx, bodyTop - h * 0.23f, bodyLeft + bodyW * 0.94f, bodyTop - h * 0.04f + pomBounce)
                lineTo(bodyLeft + bodyW * 0.85f, bodyTop + bodyH * 0.10f)
                close()
            }
            drawPath(capPath, Brush.linearGradient(listOf(Color(0xFF7CD4FF), Color(0xFF4F8FF7))))
            drawPath(capPath, ink, style = Stroke(width = w * 0.025f, join = StrokeJoin.Round))
            val pomPos = Offset(bodyLeft + bodyW * 0.95f, bodyTop - h * 0.035f + pomBounce)
            drawCircle(Color(0xFFFAF8F5), w * 0.052f, pomPos)
            drawCircle(ink, w * 0.052f, pomPos, style = Stroke(w * 0.020f))
        }
        else -> Unit
    }
}

private fun DrawScope.drawMascotChassisBody(
    w: Float,
    h: Float,
    bodyLeft: Float,
    bodyTop: Float,
    bodyW: Float,
    bodyH: Float,
    bodyColor: Color,
    accentColor: Color,
    finishStyle: BounzeSmartMascotMoodEngine.MascotFinishStyle,
    beatPulse: Float,
    ink: Color,
) {
    val bodyCorner = CornerRadius(bodyW * 0.40f, bodyW * 0.40f)

    // Crisp tactile neobrutalist offset depth shadow
    drawRoundRect(
        color = ink,
        topLeft = Offset(bodyLeft + w * 0.028f, bodyTop + h * 0.028f),
        size = Size(bodyW, bodyH),
        cornerRadius = bodyCorner,
    )

    // Body surface fill driven by hardware finish style
    when (finishStyle) {
        BounzeSmartMascotMoodEngine.MascotFinishStyle.MATTE_VINYL -> {
            drawRoundRect(
                color = bodyColor,
                topLeft = Offset(bodyLeft, bodyTop),
                size = Size(bodyW, bodyH),
                cornerRadius = bodyCorner,
            )
            // Subtle top specular capsule
            drawRoundRect(
                color = Color.White.copy(alpha = 0.46f),
                topLeft = Offset(bodyLeft + bodyW * 0.16f, bodyTop + bodyH * 0.10f),
                size = Size(bodyW * 0.30f, bodyH * 0.085f),
                cornerRadius = CornerRadius(bodyH * 0.045f, bodyH * 0.045f),
            )
        }
        BounzeSmartMascotMoodEngine.MascotFinishStyle.ANODIZED_METAL -> {
            val lightTop = Color.White.copy(alpha = 0.28f).compositeOverSafe(bodyColor)
            val darkBot = Color.Black.copy(alpha = 0.22f).compositeOverSafe(bodyColor)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(lightTop, bodyColor, darkBot),
                    startY = bodyTop,
                    endY = bodyTop + bodyH,
                ),
                topLeft = Offset(bodyLeft, bodyTop),
                size = Size(bodyW, bodyH),
                cornerRadius = bodyCorner,
            )
            // Machined horizontal hairline bevel
            drawLine(
                color = Color.White.copy(alpha = 0.55f),
                start = Offset(bodyLeft + bodyW * 0.18f, bodyTop + bodyH * 0.085f),
                end = Offset(bodyLeft + bodyW * 0.82f, bodyTop + bodyH * 0.085f),
                strokeWidth = w * 0.014f,
                cap = StrokeCap.Round,
            )
        }
        BounzeSmartMascotMoodEngine.MascotFinishStyle.STUDIO_SATIN -> {
            val highlight = Color.White.copy(alpha = 0.32f).compositeOverSafe(bodyColor)
            drawRoundRect(
                brush = Brush.radialGradient(
                    colors = listOf(highlight, bodyColor),
                    center = Offset(bodyLeft + bodyW * 0.35f, bodyTop + bodyH * 0.26f),
                    radius = bodyW * 0.85f,
                ),
                topLeft = Offset(bodyLeft, bodyTop),
                size = Size(bodyW, bodyH),
                cornerRadius = bodyCorner,
            )
        }
        BounzeSmartMascotMoodEngine.MascotFinishStyle.PHOSPHOR_GLOW -> {
            drawRoundRect(
                color = bodyColor,
                topLeft = Offset(bodyLeft, bodyTop),
                size = Size(bodyW, bodyH),
                cornerRadius = bodyCorner,
            )
            // Inner phosphor edge glow reacting to beat pulse
            drawRoundRect(
                color = accentColor.copy(alpha = (0.18f + beatPulse * 0.26f).coerceIn(0.14f, 0.44f)),
                topLeft = Offset(bodyLeft + w * 0.025f, bodyTop + w * 0.025f),
                size = Size(bodyW - w * 0.05f, bodyH - w * 0.05f),
                cornerRadius = CornerRadius(bodyW * 0.35f, bodyW * 0.35f),
                style = Stroke(width = w * 0.032f),
            )
        }
    }

    // Crisp outer chassis ink stroke
    drawRoundRect(
        color = ink,
        topLeft = Offset(bodyLeft, bodyTop),
        size = Size(bodyW, bodyH),
        cornerRadius = bodyCorner,
        style = Stroke(width = w * 0.040f),
    )
}

private fun DrawScope.drawMascotExpressiveFace(
    cx: Float,
    w: Float,
    h: Float,
    bodyLeft: Float,
    bodyTop: Float,
    bodyW: Float,
    bodyH: Float,
    expression: BounzeSmartMascotMoodEngine.MascotExpressionMode,
    emotion: BounzeSmartMascotMoodEngine.SmartMascotEmotion,
    prop: BounzeSmartMascotMoodEngine.MascotPropOverride,
    isPlaying: Boolean,
    isTapHappy: Boolean,
    blinkClosure: Float,
    gazeX: Float,
    gazeY: Float,
    bass: Float,
    vocal: Float,
    treble: Float,
    beatPhase: Float,
    exprAlpha: Float,
    fftBins: List<Float>,
    accentColor: Color,
    ink: Color,
) {
    val eyeY = bodyTop + bodyH * 0.42f
    val leftEyeX = cx - bodyW * 0.205f
    val rightEyeX = cx + bodyW * 0.205f
    val eyeR = w * 0.054f
    val gazeDx = gazeX * eyeR * 0.34f
    val gazeDy = gazeY * eyeR * 0.26f

    // 1. EYES & EYEWEAR RIG
    when {
        prop == BounzeSmartMascotMoodEngine.MascotPropOverride.SHADES -> {
            // Precision shutter shades with crisp diagonal specular gleam
            val lensW = bodyW * 0.35f
            val lensH = eyeR * 2.25f
            val leftLens = Offset(leftEyeX - lensW * 0.54f, eyeY - lensH * 0.5f)
            val rightLens = Offset(rightEyeX - lensW * 0.46f, eyeY - lensH * 0.5f)
            drawRoundRect(ink, leftLens, Size(lensW, lensH), CornerRadius(5f, 5f))
            drawRoundRect(ink, rightLens, Size(lensW, lensH), CornerRadius(5f, 5f))
            drawLine(ink, Offset(leftLens.x + lensW, eyeY - eyeR * 0.2f), Offset(rightLens.x, eyeY - eyeR * 0.2f), strokeWidth = w * 0.032f)
            // Specular gleam bars
            drawLine(
                Color.White.copy(alpha = 0.72f),
                Offset(leftLens.x + lensW * 0.24f, leftLens.y + lensH * 0.20f),
                Offset(leftLens.x + lensW * 0.44f, leftLens.y + lensH * 0.78f),
                strokeWidth = w * 0.020f,
                cap = StrokeCap.Round,
            )
            drawLine(
                Color.White.copy(alpha = 0.52f),
                Offset(rightLens.x + lensW * 0.24f, rightLens.y + lensH * 0.20f),
                Offset(rightLens.x + lensW * 0.44f, rightLens.y + lensH * 0.78f),
                strokeWidth = w * 0.020f,
                cap = StrokeCap.Round,
            )
        }
        prop == BounzeSmartMascotMoodEngine.MascotPropOverride.CYBER_VISOR -> {
            // Hardware LED Visor with live 8-bar audio-reactive equalizer across the lens!
            val visorSize = Size(bodyW * 0.78f, eyeR * 2.5f)
            val visorTL = Offset(cx - visorSize.width * 0.5f, eyeY - visorSize.height * 0.5f)
            drawRoundRect(Color(0xFF0A0F18), visorTL, visorSize, CornerRadius(visorSize.height * 0.42f, visorSize.height * 0.42f))
            val bars = 8
            val innerW = visorSize.width - w * 0.08f
            val barStep = innerW / bars
            for (i in 0 until bars) {
                val binEnergy = if (isPlaying && fftBins.isNotEmpty()) {
                    val idx = ((i.toFloat() / bars) * fftBins.size).toInt().coerceIn(0, fftBins.lastIndex)
                    max(fftBins[idx], 0.22f + bass * 0.5f * abs(sin(beatPhase + i * 0.55f)))
                } else if (isPlaying) {
                    0.25f + 0.65f * abs(sin(beatPhase + i * 0.6f))
                } else 0.16f
                val barH = (visorSize.height * 0.68f * binEnergy.coerceIn(0.15f, 1f))
                val bx = visorTL.x + w * 0.04f + i * barStep + barStep * 0.18f
                drawRoundRect(
                    color = if (i % 2 == 0) Color(0xFF00F5B8) else accentColor,
                    topLeft = Offset(bx, eyeY - barH * 0.5f),
                    size = Size(barStep * 0.64f, barH),
                    cornerRadius = CornerRadius(2f, 2f),
                )
            }
            drawRoundRect(ink, visorTL, visorSize, CornerRadius(visorSize.height * 0.42f, visorSize.height * 0.42f), style = Stroke(w * 0.024f))
        }
        isTapHappy -> {
            // Ecstatic happy "^ ^" arc eyes on tap!
            drawHappyArcEye(leftEyeX, eyeY, eyeR * 1.08f, ink, w * 0.038f)
            drawHappyArcEye(rightEyeX, eyeY, eyeR * 1.08f, ink, w * 0.038f)
        }
        expression == BounzeSmartMascotMoodEngine.MascotExpressionMode.SLEEPY || blinkClosure > 0.72f -> {
            // Peaceful downward-curved closed eyes
            drawArc(
                ink, 12f, 156f, false,
                Offset(leftEyeX - eyeR, eyeY - eyeR * 0.35f),
                Size(eyeR * 2f, eyeR * 1.45f),
                style = Stroke(w * 0.034f, cap = StrokeCap.Round),
            )
            drawArc(
                ink, 12f, 156f, false,
                Offset(rightEyeX - eyeR, eyeY - eyeR * 0.35f),
                Size(eyeR * 2f, eyeR * 1.45f),
                style = Stroke(w * 0.034f, cap = StrokeCap.Round),
            )
        }
        expression == BounzeSmartMascotMoodEngine.MascotExpressionMode.HYPED -> {
            // Wide sparkling hype eyes with beat-pulsing 4-point star glint!
            val starScale = 1f + bass * 0.22f
            drawCircle(ink, eyeR * 1.12f, Offset(leftEyeX + gazeDx, eyeY + gazeDy))
            drawCircle(ink, eyeR * 1.12f, Offset(rightEyeX + gazeDx, eyeY + gazeDy))
            drawFourPointStar(Offset(leftEyeX + gazeDx, eyeY + gazeDy), eyeR * 0.62f * starScale, Color.White)
            drawFourPointStar(Offset(rightEyeX + gazeDx, eyeY + gazeDy), eyeR * 0.62f * starScale, Color.White)
            // Energetic angled brows
            drawLine(ink, Offset(leftEyeX - eyeR * 1.1f, eyeY - eyeR * 1.55f), Offset(leftEyeX + eyeR * 0.7f, eyeY - eyeR * 1.15f), strokeWidth = w * 0.026f, cap = StrokeCap.Round)
            drawLine(ink, Offset(rightEyeX + eyeR * 1.1f, eyeY - eyeR * 1.55f), Offset(rightEyeX - eyeR * 0.7f, eyeY - eyeR * 1.15f), strokeWidth = w * 0.026f, cap = StrokeCap.Round)
        }
        expression == BounzeSmartMascotMoodEngine.MascotExpressionMode.SINGING -> {
            // Joyful singing arched eyes with vocal bounce
            val lift = vocal * eyeR * 0.25f
            drawHappyArcEye(leftEyeX, eyeY - lift, eyeR * 1.04f, ink, w * 0.038f)
            drawHappyArcEye(rightEyeX, eyeY - lift, eyeR * 1.04f, ink, w * 0.038f)
        }
        expression == BounzeSmartMascotMoodEngine.MascotExpressionMode.CHILL -> {
            // Half-lidded relaxed serene eyes
            val lidDrop = eyeR * 0.42f
            drawCircle(ink, eyeR * 0.94f, Offset(leftEyeX + gazeDx * 0.6f, eyeY + gazeDy * 0.5f))
            drawCircle(ink, eyeR * 0.94f, Offset(rightEyeX + gazeDx * 0.6f, eyeY + gazeDy * 0.5f))
            drawCircle(Color.White, eyeR * 0.30f, Offset(leftEyeX - eyeR * 0.20f, eyeY + eyeR * 0.08f))
            drawCircle(Color.White, eyeR * 0.30f, Offset(rightEyeX - eyeR * 0.20f, eyeY + eyeR * 0.08f))
            // Calm straight upper eyelid bar
            drawLine(ink, Offset(leftEyeX - eyeR * 1.15f, eyeY - lidDrop), Offset(leftEyeX + eyeR * 1.15f, eyeY - lidDrop), strokeWidth = w * 0.034f, cap = StrokeCap.Round)
            drawLine(ink, Offset(rightEyeX - eyeR * 1.15f, eyeY - lidDrop), Offset(rightEyeX + eyeR * 1.15f, eyeY - lidDrop), strokeWidth = w * 0.034f, cap = StrokeCap.Round)
        }
        expression == BounzeSmartMascotMoodEngine.MascotExpressionMode.SCRATCHING -> {
            // Focused DJ eyes glancing toward the turntable with cool slanted brows
            drawCircle(ink, eyeR * 0.96f, Offset(leftEyeX + eyeR * 0.25f, eyeY + eyeR * 0.14f))
            drawCircle(ink, eyeR * 0.96f, Offset(rightEyeX + eyeR * 0.25f, eyeY + eyeR * 0.14f))
            drawCircle(Color.White, eyeR * 0.34f, Offset(leftEyeX + eyeR * 0.05f, eyeY - eyeR * 0.12f))
            drawCircle(Color.White, eyeR * 0.34f, Offset(rightEyeX + eyeR * 0.05f, eyeY - eyeR * 0.12f))
            drawLine(ink, Offset(leftEyeX - eyeR * 1.0f, eyeY - eyeR * 1.30f), Offset(leftEyeX + eyeR * 0.95f, eyeY - eyeR * 1.05f), strokeWidth = w * 0.028f, cap = StrokeCap.Round)
            drawLine(ink, Offset(rightEyeX - eyeR * 0.95f, eyeY - eyeR * 1.05f), Offset(rightEyeX + eyeR * 1.0f, eyeY - eyeR * 1.30f), strokeWidth = w * 0.028f, cap = StrokeCap.Round)
        }
        expression == BounzeSmartMascotMoodEngine.MascotExpressionMode.LISTENING -> {
            // Attentive curious wide eyes tracking stereo L/R balance
            val squeezeY = (1f - blinkClosure * 0.85f).coerceIn(0.15f, 1f)
            drawOval(
                ink,
                Offset(leftEyeX + gazeDx - eyeR, eyeY + gazeDy - eyeR * squeezeY),
                Size(eyeR * 2f, eyeR * 2f * squeezeY),
            )
            drawOval(
                ink,
                Offset(rightEyeX + gazeDx - eyeR, eyeY + gazeDy - eyeR * squeezeY),
                Size(eyeR * 2f, eyeR * 2f * squeezeY),
            )
            if (squeezeY > 0.45f) {
                drawCircle(Color.White, eyeR * 0.40f, Offset(leftEyeX + gazeDx - eyeR * 0.28f, eyeY + gazeDy - eyeR * 0.28f))
                drawCircle(Color.White, eyeR * 0.40f, Offset(rightEyeX + gazeDx - eyeR * 0.28f, eyeY + gazeDy - eyeR * 0.28f))
                drawCircle(Color.White.copy(alpha = 0.72f), eyeR * 0.16f, Offset(leftEyeX + gazeDx + eyeR * 0.28f, eyeY + gazeDy + eyeR * 0.25f))
                drawCircle(Color.White.copy(alpha = 0.72f), eyeR * 0.16f, Offset(rightEyeX + gazeDx + eyeR * 0.28f, eyeY + gazeDy + eyeR * 0.25f))
            }
        }
        else -> {
            // GROOVING signature: sparkling left eye + joyful wink right eye!
            val squeezeY = (1f - blinkClosure * 0.85f).coerceIn(0.15f, 1f)
            drawOval(
                ink,
                Offset(leftEyeX + gazeDx - eyeR, eyeY + gazeDy - eyeR * squeezeY),
                Size(eyeR * 2f, eyeR * 2f * squeezeY),
            )
            if (squeezeY > 0.45f) {
                drawCircle(Color.White, eyeR * 0.38f, Offset(leftEyeX + gazeDx - eyeR * 0.25f, eyeY + gazeDy - eyeR * 0.25f))
            }
            if (isPlaying && emotion != BounzeSmartMascotMoodEngine.SmartMascotEmotion.HEARTBREAK_BALLAD) {
                drawHappyArcEye(rightEyeX, eyeY, eyeR * 1.05f, ink, w * 0.036f)
            } else {
                drawOval(
                    ink,
                    Offset(rightEyeX + gazeDx - eyeR, eyeY + gazeDy - eyeR * squeezeY),
                    Size(eyeR * 2f, eyeR * 2f * squeezeY),
                )
                if (squeezeY > 0.45f) {
                    drawCircle(Color.White, eyeR * 0.38f, Offset(rightEyeX + gazeDx - eyeR * 0.25f, eyeY + gazeDy - eyeR * 0.25f))
                }
            }
        }
    }

    // 2. FLOATING HEART PROP ACCENT
    if (prop == BounzeSmartMascotMoodEngine.MascotPropOverride.HEARTS) {
        val hx = bodyLeft + bodyW + w * 0.035f
        val hy = bodyTop + h * 0.015f - abs(sin(beatPhase)) * h * 0.055f
        drawMiniHeart(Offset(hx, hy), w * 0.055f, accentColor)
    }

    // 3. ROSY CHEEK BLUSHES (brighten slightly on tap joy or treble shimmer)
    val blushAlpha = (if (isTapHappy) 0.78f else 0.54f + treble * 0.14f).coerceIn(0.45f, 0.82f)
    drawOval(
        accentColor.copy(alpha = blushAlpha),
        Offset(leftEyeX - eyeR * 1.75f, eyeY + eyeR * 1.02f),
        Size(eyeR * 1.72f, eyeR * 0.86f),
    )
    drawOval(
        accentColor.copy(alpha = blushAlpha),
        Offset(rightEyeX + eyeR * 0.06f, eyeY + eyeR * 1.02f),
        Size(eyeR * 1.72f, eyeR * 0.86f),
    )

    // 4. MOUTH CHOREOGRAPHY (Vocal-reactive + expression-accurate)
    val mouthY = bodyTop + bodyH * 0.635f
    val mouthStroke = w * 0.034f
    when {
        isTapHappy || expression == BounzeSmartMascotMoodEngine.MascotExpressionMode.HYPED -> {
            // Big open joyful D-smile with tongue highlight
            val openH = bodyH * (0.165f + bass * 0.06f + if (isTapHappy) 0.04f else 0f) * exprAlpha.coerceAtLeast(0.6f)
            val mouthPath = Path().apply {
                moveTo(cx - bodyW * 0.17f, mouthY - openH * 0.18f)
                lineTo(cx + bodyW * 0.17f, mouthY - openH * 0.18f)
                quadraticTo(cx, mouthY + openH * 1.35f, cx - bodyW * 0.17f, mouthY - openH * 0.18f)
                close()
            }
            drawPath(mouthPath, ink)
            drawOval(
                accentColor,
                Offset(cx - bodyW * 0.085f, mouthY + openH * 0.24f),
                Size(bodyW * 0.17f, openH * 0.44f),
            )
        }
        prop == BounzeSmartMascotMoodEngine.MascotPropOverride.MIC ||
            expression == BounzeSmartMascotMoodEngine.MascotExpressionMode.SINGING -> {
            // Vocal-energy lip-sync mouth aperture + detailed handheld condenser mic
            val openScale = 0.68f + vocal * 0.68f
            val mW = eyeR * (1.85f + vocal * 0.55f)
            val mH = eyeR * (1.55f * openScale)
            drawOval(ink, Offset(cx - mW * 0.5f, mouthY - mH * 0.28f), Size(mW, mH))
            drawOval(accentColor, Offset(cx - mW * 0.28f, mouthY + mH * 0.20f), Size(mW * 0.56f, mH * 0.42f))

            // Studio handheld condenser mic
            val micHead = Offset(bodyLeft + bodyW * 0.96f, mouthY + h * 0.02f)
            val micTail = Offset(bodyLeft + bodyW * 0.85f, mouthY + h * 0.15f)
            drawLine(ink, micTail, micHead, strokeWidth = w * 0.032f, cap = StrokeCap.Round)
            drawCircle(Color(0xFFE2E8F0), w * 0.070f, micHead)
            drawLine(Color(0xFF94A3B8), Offset(micHead.x - w * 0.055f, micHead.y), Offset(micHead.x + w * 0.055f, micHead.y), strokeWidth = w * 0.014f)
            drawCircle(ink, w * 0.070f, micHead, style = Stroke(w * 0.022f))
        }
        expression == BounzeSmartMascotMoodEngine.MascotExpressionMode.SLEEPY -> {
            // Tiny gentle breathing "o" mouth
            val breathR = eyeR * (0.48f + 0.16f * sin(beatPhase * 0.5f))
            drawCircle(ink, breathR, Offset(cx, mouthY + eyeR * 0.25f))
        }
        expression == BounzeSmartMascotMoodEngine.MascotExpressionMode.SCRATCHING -> {
            // Confident asymmetrical DJ smirk
            val smirk = Path().apply {
                moveTo(cx - bodyW * 0.13f, mouthY + eyeR * 0.22f)
                quadraticTo(cx + bodyW * 0.04f, mouthY + eyeR * 0.45f, cx + bodyW * 0.16f, mouthY - eyeR * 0.14f)
            }
            drawPath(smirk, ink, style = Stroke(mouthStroke, cap = StrokeCap.Round))
        }
        emotion == BounzeSmartMascotMoodEngine.SmartMascotEmotion.HEARTBREAK_BALLAD -> {
            val sad = Path().apply {
                moveTo(cx - bodyW * 0.12f, mouthY + eyeR * 0.55f)
                quadraticTo(cx, mouthY - eyeR * 0.35f, cx + bodyW * 0.12f, mouthY + eyeR * 0.55f)
            }
            drawPath(sad, ink, style = Stroke(mouthStroke, cap = StrokeCap.Round))
        }
        expression == BounzeSmartMascotMoodEngine.MascotExpressionMode.LISTENING -> {
            // Subtle attentive smile
            val gentle = Path().apply {
                moveTo(cx - bodyW * 0.11f, mouthY + eyeR * 0.12f)
                quadraticTo(cx, mouthY + bodyH * 0.095f, cx + bodyW * 0.11f, mouthY + eyeR * 0.12f)
            }
            drawPath(gentle, ink, style = Stroke(mouthStroke, cap = StrokeCap.Round))
        }
        else -> {
            // Warm beat-reactive BOUNZY smile
            val smileDepth = bodyH * (0.14f + bass * 0.055f + vocal * 0.055f)
            val smile = Path().apply {
                moveTo(cx - bodyW * 0.16f, mouthY)
                quadraticTo(cx, mouthY + smileDepth, cx + bodyW * 0.16f, mouthY)
            }
            drawPath(smile, ink, style = Stroke(mouthStroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

private fun DrawScope.drawHappyArcEye(cx: Float, cy: Float, radius: Float, color: Color, strokeWidth: Float) {
    val p = Path().apply {
        moveTo(cx - radius, cy + radius * 0.28f)
        quadraticTo(cx, cy - radius * 1.05f, cx + radius, cy + radius * 0.28f)
    }
    drawPath(p, color, style = Stroke(width = strokeWidth, cap = StrokeCap.Round))
}

private fun DrawScope.drawFourPointStar(center: Offset, radius: Float, color: Color) {
    val inner = radius * 0.32f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawMiniHeart(center: Offset, size: Float, color: Color) {
    val r = size * 0.36f
    drawCircle(color, r, Offset(center.x - r * 0.72f, center.y - r * 0.2f))
    drawCircle(color, r, Offset(center.x + r * 0.72f, center.y - r * 0.2f))
    val tri = Path().apply {
        moveTo(center.x - r * 1.56f, center.y + r * 0.05f)
        lineTo(center.x, center.y + r * 1.75f)
        lineTo(center.x + r * 1.56f, center.y + r * 0.05f)
        close()
    }
    drawPath(tri, color)
}

private fun DrawScope.drawMascotParticles(
    w: Float,
    h: Float,
    particles: List<MascotParticle>,
    bodyColor: Color,
    accentColor: Color,
    ink: Color,
) {
    for (i in particles.indices) {
        val p = particles[i]
        if (!p.alive) continue
        val t = p.progress
        val alpha = when {
            t < 0.18f -> t / 0.18f
            t > 0.65f -> (1f - t) / 0.35f
            else -> 1f
        }.coerceIn(0f, 1f)
        val scaleFactor = (0.65f + (1f - abs(t - 0.35f)) * 0.45f).coerceIn(0.45f, 1.15f)
        val px = p.x * w
        val py = p.y * h
        val sz = p.size * w * scaleFactor
        val col = (if (p.useAccent) accentColor else bodyColor).copy(alpha = alpha)

        rotate(degrees = p.rotation, pivot = Offset(px, py)) {
            when (p.kind) {
                MascotParticleKind.SPARKLE_4PT -> {
                    drawFourPointStar(Offset(px, py), sz, col)
                }
                MascotParticleKind.SHOCK_DOT -> {
                    drawCircle(col, sz * 0.42f, Offset(px, py))
                }
                MascotParticleKind.HEART_MINI -> {
                    drawMiniHeart(Offset(px, py), sz * 1.15f, col)
                }
                MascotParticleKind.EIGHTH_NOTE -> {
                    // Crisp vector eighth note
                    val headR = sz * 0.42f
                    val stemH = sz * 1.45f
                    drawCircle(col, headR, Offset(px, py))
                    drawLine(col, Offset(px + headR * 0.72f, py), Offset(px + headR * 0.72f, py - stemH), strokeWidth = sz * 0.24f, cap = StrokeCap.Round)
                    drawLine(col, Offset(px + headR * 0.72f, py - stemH), Offset(px + headR * 1.75f, py - stemH * 0.62f), strokeWidth = sz * 0.26f, cap = StrokeCap.Round)
                }
                MascotParticleKind.DOUBLE_NOTE -> {
                    // Crisp vector beamed sixteenth/eighth pair
                    val headR = sz * 0.34f
                    val dx = sz * 0.88f
                    val stemH = sz * 1.25f
                    drawCircle(col, headR, Offset(px - dx * 0.5f, py))
                    drawCircle(col, headR, Offset(px + dx * 0.5f, py - sz * 0.16f))
                    drawLine(col, Offset(px - dx * 0.5f + headR * 0.65f, py), Offset(px - dx * 0.5f + headR * 0.65f, py - stemH), strokeWidth = sz * 0.20f, cap = StrokeCap.Round)
                    drawLine(col, Offset(px + dx * 0.5f + headR * 0.65f, py - sz * 0.16f), Offset(px + dx * 0.5f + headR * 0.65f, py - stemH - sz * 0.16f), strokeWidth = sz * 0.20f, cap = StrokeCap.Round)
                    drawLine(col, Offset(px - dx * 0.5f + headR * 0.65f, py - stemH), Offset(px + dx * 0.5f + headR * 0.65f, py - stemH - sz * 0.16f), strokeWidth = sz * 0.26f, cap = StrokeCap.Round)
                }
                MascotParticleKind.ZZZ_GLYPH -> {
                    val zPath = Path().apply {
                        moveTo(px - sz * 0.5f, py - sz * 0.48f)
                        lineTo(px + sz * 0.5f, py - sz * 0.48f)
                        lineTo(px - sz * 0.5f, py + sz * 0.48f)
                        lineTo(px + sz * 0.5f, py + sz * 0.48f)
                    }
                    drawPath(zPath, col, style = Stroke(width = sz * 0.24f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
                MascotParticleKind.VINYL_GLINT -> {
                    drawArc(
                        color = col,
                        startAngle = -55f,
                        sweepAngle = 110f,
                        useCenter = false,
                        topLeft = Offset(px - sz * 0.6f, py - sz * 0.6f),
                        size = Size(sz * 1.2f, sz * 1.2f),
                        style = Stroke(width = sz * 0.24f, cap = StrokeCap.Round),
                    )
                }
            }
        }
    }
}

// =============================================================================
// TACTILE HARDWARE WARDROBE STUDIO CARD (100% BACKWARD-COMPATIBLE SIGNATURE)
// =============================================================================

private enum class WardrobeSectionTab(val label: String) {
    COLOR("COLORWAY"),
    GEAR("HEADGEAR"),
    FINISH("FINISH"),
    MOOD("EXPRESSIONS"),
}

/**
 * Tactile Hardware Mascot Wardrobe & Live Reaction Studio Panel.
 * Allows users to audition Bounzy's colorway, headgear, hardware finish, aura,
 * and all 7 expressive rigs on a live audio-reactive stage preview.
 */
@Composable
fun BounzeSmartMascotWardrobeCard(
    isPlaying: Boolean,
    bpm: Int,
    trackTitle: String,
    artist: String,
    codec: String = "",
    genre: String = "",
    activeLyricLine: String = "",
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val tokens = LocalOrngTokens.current
    val haptic = LocalHapticFeedback.current
    val telemetry by AudioAnalysisBus.telemetry.collectAsState()

    val initial = remember { BounzeSmartMascotMoodEngine.loadExtendedWardrobe(context) }
    var bodyCol by remember { mutableStateOf(initial.bodyColor) }
    var accentCol by remember { mutableStateOf(initial.accentColor) }
    var propOverride by remember { mutableStateOf(initial.propOverride) }
    var finishStyle by remember { mutableStateOf(initial.finishStyle) }
    var auraMode by remember { mutableStateOf(initial.auraMode) }
    var auditionExpression by remember { mutableStateOf<BounzeSmartMascotMoodEngine.MascotExpressionMode?>(null) }
    var activeTab by remember { mutableStateOf(WardrobeSectionTab.COLOR) }
    var reactionText by remember { mutableStateOf("") }
    var totalTapCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(reactionText) {
        if (reactionText.isNotBlank()) {
            delay(3600L)
            reactionText = ""
        }
    }

    val emotion = remember(isPlaying, bpm, genre, trackTitle, activeLyricLine, telemetry.bassEnergy) {
        BounzeSmartMascotMoodEngine.inferEmotion(
            isPlaying = isPlaying,
            bpm = bpm,
            genre = genre,
            title = trackTitle,
            karaokeActive = false,
            sleepTimerActive = false,
            activeLyricLine = activeLyricLine,
            bassEnergy = if (isPlaying) max(0.45f, telemetry.bassEnergy) else 0.1f,
        )
    }

    val activeExpression = remember(auditionExpression, emotion, isPlaying, telemetry.bassEnergy, telemetry.midEnergy, telemetry.trebleEnergy) {
        auditionExpression ?: BounzeSmartMascotMoodEngine.resolveExpressionMode(
            emotion = emotion,
            isPlaying = isPlaying,
            bassEnergy = max(if (isPlaying) 0.50f else 0f, telemetry.bassEnergy),
            vocalEnergy = max(if (isPlaying) 0.40f else 0f, telemetry.midEnergy),
            trebleEnergy = telemetry.trebleEnergy,
            karaokeActive = false,
        )
    }

    val isDark = tokens.palette.isDark
    val chassisBg = if (isDark) MascotChassisDark else MascotChassisLight
    val stageBg = if (isDark) MascotChassisRecessed else MascotChassisLightRecessed
    val hairline = tokens.palette.ink.copy(alpha = if (isDark) 0.12f else 0.14f)
    val singleAccent = MascotAcidLime
    val onSingleAccent = MascotInkDark

    val activeSwatchName = remember(bodyCol, accentCol) {
        BounzeSmartMascotMoodEngine.wardrobeSwatches.firstOrNull { it.body == bodyCol && it.accent == accentCol }?.name ?: "Custom Spec"
    }

    fun persistWardrobe() {
        BounzeSmartMascotMoodEngine.saveExtendedWardrobe(
            context = context,
            bodyColor = bodyCol,
            accentColor = accentCol,
            prop = propOverride,
            finish = finishStyle,
            aura = auraMode,
        )
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(chassisBg)
            .border(1.dp, hairline, RoundedCornerShape(20.dp))
            .padding(14.dp),
    ) {
        // 1. TOP SILKSCREEN HARDWARE HEADER
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (isPlaying) singleAccent else tokens.palette.inkMuted.copy(alpha = 0.4f)),
                )
                Text(
                    text = "BOUNZY STUDIO RIG",
                    color = tokens.palette.ink,
                    fontFamily = tokens.monoFont,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WardrobeMicroReadoutPill(
                    text = activeExpression.label.uppercase(Locale.US),
                    bg = singleAccent,
                    fg = onSingleAccent,
                    monoFont = tokens.monoFont,
                )
                WardrobeMicroReadoutPill(
                    text = if (bpm > 0) "$bpm BPM" else "IDLE",
                    bg = stageBg,
                    fg = tokens.palette.inkMuted,
                    monoFont = tokens.monoFont,
                    borderColor = hairline,
                )
            }
        }

        // 2. RECESSED LIVE ANIMATED PREVIEW STAGE WITH AUDIO-REACTIVE FLOOR METER
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(stageBg)
                .border(1.dp, hairline, RoundedCornerShape(16.dp)),
        ) {
            // Precision dot-matrix backdrop + live 12-bar floor LED meter
            WardrobeStageBackdropCanvas(
                isDark = isDark,
                isPlaying = isPlaying,
                telemetry = telemetry,
                accentColor = singleAccent,
                modifier = Modifier.matchParentSize(),
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
            ) {
                // Interactive live animated BOUNZY
                BounzeRedesignedSmartMascot(
                    isPlaying = isPlaying || auditionExpression != null,
                    bpm = bpm.coerceAtLeast(96),
                    bassEnergy = if (isPlaying) max(0.58f, telemetry.bassEnergy) else if (auditionExpression != null) 0.56f else 0.10f,
                    vocalEnergy = if (isPlaying) max(0.50f, telemetry.midEnergy) else if (auditionExpression == BounzeSmartMascotMoodEngine.MascotExpressionMode.SINGING) 0.72f else 0.0f,
                    genre = genre,
                    title = trackTitle,
                    activeLyricLine = activeLyricLine,
                    bodyColor = bodyCol,
                    accentColor = accentCol,
                    propOverride = propOverride,
                    darkBackdrop = isDark,
                    size = 94.dp,
                    onBoop = { taps, emo ->
                        totalTapCount = taps
                        reactionText = BounzeSmartMascotMoodEngine.buildReactionLine(
                            emotion = emo,
                            trackTitle = trackTitle,
                            artist = artist,
                            bpm = bpm,
                            codec = codec,
                            tapCount = taps,
                        )
                    },
                    finishStyle = finishStyle,
                    auraMode = auraMode,
                    expressionOverride = auditionExpression,
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = activeSwatchName.uppercase(Locale.US),
                        color = tokens.palette.inkMuted,
                        fontFamily = tokens.monoFont,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    AnimatedContent(
                        targetState = reactionText.ifBlank { emotion.tagline },
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                        label = "wardrobe_reaction_text",
                    ) { line ->
                        Text(
                            text = line,
                            color = tokens.palette.ink,
                            fontFamily = tokens.displayFont,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = if (totalTapCount > 0) {
                            "Booped ${totalTapCount}x · Every 3rd tap triggers 360° spin"
                        } else {
                            "Tap BOUNZY for spring jump & reactions"
                        },
                        color = tokens.palette.inkMuted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )

                    // Compact live energy bars (BASS / TREB)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp),
                    ) {
                        WardrobeMiniSignalMeter(
                            label = "BASS",
                            level = if (isPlaying) max(0.32f, telemetry.bassEnergy) else 0.08f,
                            fillColor = singleAccent,
                            trackColor = tokens.palette.ink.copy(alpha = 0.12f),
                            labelColor = tokens.palette.inkMuted,
                            monoFont = tokens.monoFont,
                            modifier = Modifier.weight(1f),
                        )
                        WardrobeMiniSignalMeter(
                            label = "TREB",
                            level = if (isPlaying) max(0.24f, telemetry.trebleEnergy) else 0.06f,
                            fillColor = accentCol,
                            trackColor = tokens.palette.ink.copy(alpha = 0.12f),
                            labelColor = tokens.palette.inkMuted,
                            monoFont = tokens.monoFont,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // 3. SEGMENTED HARDWARE SELECTOR TABS
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
        ) {
            WardrobeSectionTab.entries.forEach { tab ->
                val selected = activeTab == tab
                val tabIcon = when (tab) {
                    WardrobeSectionTab.COLOR -> Icons.Rounded.Palette
                    WardrobeSectionTab.GEAR -> Icons.Rounded.Headphones
                    WardrobeSectionTab.FINISH -> Icons.Rounded.Tune
                    WardrobeSectionTab.MOOD -> Icons.Rounded.AutoAwesome
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) singleAccent else stageBg)
                        .border(1.dp, if (selected) onSingleAccent.copy(alpha = 0.25f) else hairline, RoundedCornerShape(10.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            activeTab = tab
                        }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                ) {
                    Icon(
                        imageVector = tabIcon,
                        contentDescription = null,
                        tint = if (selected) onSingleAccent else tokens.palette.inkMuted,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = tab.label,
                        color = if (selected) onSingleAccent else tokens.palette.ink,
                        fontFamily = tokens.monoFont,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // 4. ACTIVE HARDWARE SELECTOR DRAWER
        when (activeTab) {
            WardrobeSectionTab.COLOR -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                    ) {
                        BounzeSmartMascotMoodEngine.wardrobeSwatches.forEach { sw ->
                            val selected = sw.body == bodyCol && sw.accent == accentCol
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) singleAccent.copy(alpha = 0.24f) else Color.Transparent)
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) singleAccent else hairline,
                                        shape = CircleShape,
                                    )
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        bodyCol = sw.body
                                        accentCol = sw.accent
                                        persistWardrobe()
                                    }
                                    .padding(3.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(sw.body),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(sw.accent)
                                            .border(1.2.dp, MascotInkDark, CircleShape),
                                    )
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = if (sw.body.luminance() > 0.45f) MascotInkDark else Color.White,
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .size(14.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            WardrobeSectionTab.GEAR -> {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                ) {
                    BounzeSmartMascotMoodEngine.MascotPropOverride.entries.forEach { prop ->
                        val active = propOverride == prop
                        WardrobeKeycapChip(
                            label = prop.label,
                            selected = active,
                            accentBg = singleAccent,
                            accentFg = onSingleAccent,
                            idleBg = stageBg,
                            idleFg = tokens.palette.ink,
                            hairline = hairline,
                            monoFont = tokens.monoFont,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                propOverride = prop
                                persistWardrobe()
                            },
                        )
                    }
                }
            }

            WardrobeSectionTab.FINISH -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                    ) {
                        BounzeSmartMascotMoodEngine.MascotFinishStyle.entries.forEach { style ->
                            WardrobeKeycapChip(
                                label = style.label,
                                selected = finishStyle == style,
                                accentBg = singleAccent,
                                accentFg = onSingleAccent,
                                idleBg = stageBg,
                                idleFg = tokens.palette.ink,
                                hairline = hairline,
                                monoFont = tokens.monoFont,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    finishStyle = style
                                    persistWardrobe()
                                },
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                    ) {
                        BounzeSmartMascotMoodEngine.MascotAuraMode.entries.forEach { aura ->
                            WardrobeKeycapChip(
                                label = aura.label,
                                selected = auraMode == aura,
                                accentBg = singleAccent,
                                accentFg = onSingleAccent,
                                idleBg = stageBg,
                                idleFg = tokens.palette.ink,
                                hairline = hairline,
                                monoFont = tokens.monoFont,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    auraMode = aura
                                    persistWardrobe()
                                },
                            )
                        }
                    }
                }
            }

            WardrobeSectionTab.MOOD -> {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                ) {
                    WardrobeKeycapChip(
                        label = "Live Auto",
                        selected = auditionExpression == null,
                        accentBg = singleAccent,
                        accentFg = onSingleAccent,
                        idleBg = stageBg,
                        idleFg = tokens.palette.ink,
                        hairline = hairline,
                        monoFont = tokens.monoFont,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            auditionExpression = null
                        },
                    )
                    BounzeSmartMascotMoodEngine.MascotExpressionMode.entries.forEach { mode ->
                        WardrobeKeycapChip(
                            label = mode.label,
                            selected = auditionExpression == mode,
                            accentBg = singleAccent,
                            accentFg = onSingleAccent,
                            idleBg = stageBg,
                            idleFg = tokens.palette.ink,
                            hairline = hairline,
                            monoFont = tokens.monoFont,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                auditionExpression = mode
                                reactionText = "Auditioning ${mode.label} rig"
                            },
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = hairline, thickness = 0.75.dp)

        // 5. COMPACT FOOTER CONTROLS (Randomize & Reset)
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "${finishStyle.label.uppercase(Locale.US)} · ${propOverride.label.uppercase(Locale.US)}",
                color = tokens.palette.inkMuted,
                fontFamily = tokens.monoFont,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                WardrobeActionButton(
                    icon = Icons.Rounded.Shuffle,
                    label = "Shuffle",
                    bg = stageBg,
                    fg = tokens.palette.ink,
                    hairline = hairline,
                    monoFont = tokens.monoFont,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val sw = BounzeSmartMascotMoodEngine.wardrobeSwatches.random()
                        bodyCol = sw.body
                        accentCol = sw.accent
                        propOverride = BounzeSmartMascotMoodEngine.MascotPropOverride.entries.random()
                        finishStyle = BounzeSmartMascotMoodEngine.MascotFinishStyle.entries.random()
                        persistWardrobe()
                        reactionText = "Equipped ${sw.name}!"
                    },
                )
                WardrobeActionButton(
                    icon = Icons.Rounded.Refresh,
                    label = "Reset",
                    bg = stageBg,
                    fg = tokens.palette.inkMuted,
                    hairline = hairline,
                    monoFont = tokens.monoFont,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val def = BounzeSmartMascotMoodEngine.wardrobeSwatches.first()
                        bodyCol = def.body
                        accentCol = def.accent
                        propOverride = BounzeSmartMascotMoodEngine.MascotPropOverride.AUTO
                        finishStyle = BounzeSmartMascotMoodEngine.MascotFinishStyle.MATTE_VINYL
                        auraMode = BounzeSmartMascotMoodEngine.MascotAuraMode.SPARK_NOTES
                        auditionExpression = null
                        persistWardrobe()
                        reactionText = "Restored factory spec."
                    },
                )
            }
        }
    }
}

// =============================================================================
// WARDROBE HARDWARE SUBCOMPONENTS
// =============================================================================

@Composable
private fun WardrobeStageBackdropCanvas(
    isDark: Boolean,
    isPlaying: Boolean,
    telemetry: AudioTelemetry,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val dotColor = if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.07f)
        val step = 14.dp.toPx()

        // Precision silkscreen dot grid
        var y = step * 0.6f
        while (y < h - 8.dp.toPx()) {
            var x = step * 0.6f
            while (x < w - 6.dp.toPx()) {
                drawCircle(dotColor, 1.dp.toPx(), Offset(x, y))
                x += step
            }
            y += step
        }

        // Subtle 14-bar floor LED meter across the bottom edge of the stage
        val bars = 14
        val barMargin = 14.dp.toPx()
        val usableW = (w - barMargin * 2f).coerceAtLeast(1f)
        val cellW = usableW / bars
        val maxBarH = 10.dp.toPx()
        val baseY = h - 4.dp.toPx()

        for (i in 0 until bars) {
            val level = if (isPlaying && telemetry.fftBins.isNotEmpty()) {
                val idx = ((i.toFloat() / bars) * telemetry.fftBins.size).toInt().coerceIn(0, telemetry.fftBins.lastIndex)
                telemetry.fftBins[idx].coerceIn(0.06f, 1f)
            } else if (isPlaying) {
                (0.18f + (i % 3) * 0.14f)
            } else {
                0.08f
            }
            val barH = max(2.dp.toPx(), maxBarH * level)
            val bx = barMargin + i * cellW + cellW * 0.18f
            drawRoundRect(
                color = if (isPlaying) accentColor.copy(alpha = 0.28f + level * 0.42f) else dotColor,
                topLeft = Offset(bx, baseY - barH),
                size = Size(cellW * 0.64f, barH),
                cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
            )
        }
    }
}

@Composable
private fun WardrobeMicroReadoutPill(
    text: String,
    bg: Color,
    fg: Color,
    monoFont: androidx.compose.ui.text.font.FontFamily,
    borderColor: Color = Color.Transparent,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .then(
                if (borderColor != Color.Transparent) {
                    Modifier.border(1.dp, borderColor, RoundedCornerShape(6.dp))
                } else Modifier,
            )
            .padding(horizontal = 7.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            color = fg,
            fontFamily = monoFont,
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun WardrobeMiniSignalMeter(
    label: String,
    level: Float,
    fillColor: Color,
    trackColor: Color,
    labelColor: Color,
    monoFont: androidx.compose.ui.text.font.FontFamily,
    modifier: Modifier = Modifier,
) {
    val animLevel by animateFloatAsState(
        targetValue = level.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 420f),
        label = "wardrobe_meter_$label",
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier,
    ) {
        Text(
            text = label,
            color = labelColor,
            fontFamily = monoFont,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(4.dp)
                .clip(CircleShape)
                .background(trackColor),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animLevel.coerceIn(0.06f, 1f))
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(fillColor),
            )
        }
    }
}

@Composable
private fun WardrobeKeycapChip(
    label: String,
    selected: Boolean,
    accentBg: Color,
    accentFg: Color,
    idleBg: Color,
    idleFg: Color,
    hairline: Color,
    monoFont: androidx.compose.ui.text.font.FontFamily,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accentBg else idleBg)
            .border(1.dp, if (selected) accentFg.copy(alpha = 0.28f) else hairline, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 7.dp),
    ) {
        Text(
            text = label,
            color = if (selected) accentFg else idleFg,
            fontFamily = monoFont,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun WardrobeActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    bg: Color,
    fg: Color,
    hairline: Color,
    monoFont: androidx.compose.ui.text.font.FontFamily,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(1.dp, hairline, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = fg,
            modifier = Modifier.size(12.dp),
        )
        Text(
            text = label,
            color = fg,
            fontFamily = monoFont,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
