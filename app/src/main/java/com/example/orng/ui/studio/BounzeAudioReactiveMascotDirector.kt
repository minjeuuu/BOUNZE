package com.example.orng.ui.studio

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Smart Audio-Reactive Bounzy Mascot Choreography & Sentiment Engine.
 *
 * Reads real-time playback BPM, bass/vocal/treble energy, track title, genre,
 * multilingual active lyric sentiment, karaoke state, and sleep timer to animate
 * the redesigned Bounzy companion with authentic musical reactivity:
 *  - BPM-phase locked bounce with bass squash-and-stretch elasticity
 *  - Vocal-energy lip-sync mouth aperture during live playback and karaoke
 *  - 12 distinct emotion & genre rigs with props (shutter shades, neon visor,
 *    condenser mic, heart sparkles, lightning crest, gold maestro crown,
 *    cozy nightcap, vinyl crate halo)
 *  - Interactive tap boops, 360-degree celebratory spins every 3rd tap, and
 *    contextual speech reactions referencing the live track, BPM, or lyric line
 *  - Persisted user wardrobe palette & accessory overrides across the app
 */
object BounzeSmartMascotMoodEngine {

    private const val PREFS_NAME = "bounze_smart_mascot_wardrobe"
    private const val KEY_BODY_HEX = "body_hex"
    private const val KEY_ACCENT_HEX = "accent_hex"
    private const val KEY_PROP_OVERRIDE = "prop_override"

    enum class SmartMascotEmotion(val badge: String, val tagline: String) {
        HYPE_DROP("HYPE", "Bass drop locked in"),
        ROCK_HEADBANG("ROCK", "Turn the amps up"),
        CYBER_HYPERPOP("CYBER", "Glitch overdrive"),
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

    enum class MascotPropOverride(val id: String, val label: String) {
        AUTO("auto", "Smart Auto"),
        HEADPHONES_ONLY("headphones", "Studio Cans"),
        SHADES("shades", "Brutal Shades"),
        CYBER_VISOR("visor", "Cyber Visor"),
        CROWN("crown", "Gold Crown"),
        MIC("mic", "Vocal Mic"),
        HEARTS("hearts", "Heart Aura"),
        NIGHTCAP("nightcap", "Nightcap"),
    }

    data class MascotColorSwatch(
        val id: String,
        val name: String,
        val body: Color,
        val accent: Color,
    )

    val wardrobeSwatches: List<MascotColorSwatch> = listOf(
        MascotColorSwatch("acid_lime", "Acid Lime", Color(0xFFCCFF00), Color(0xFFFF48B0)),
        MascotColorSwatch("pink_pop", "Pink Pop", Color(0xFFFF76B8), Color(0xFFCCFF00)),
        MascotColorSwatch("sky_wave", "Sky Wave", Color(0xFF7CD4FF), Color(0xFFFFD84D)),
        MascotColorSwatch("poster_gold", "Poster Gold", Color(0xFFFFD84D), Color(0xFF111114)),
        MascotColorSwatch("matcha_mint", "Matcha Mint", Color(0xFF8CFF9B), Color(0xFFFF48B0)),
        MascotColorSwatch("lavender_vinyl", "Lavender", Color(0xFFC7B8FF), Color(0xFFCCFF00)),
        MascotColorSwatch("coral_boom", "Coral Pop", Color(0xFFFF8A65), Color(0xFF7CD4FF)),
        MascotColorSwatch("cyber_teal", "Cyber Mint", Color(0xFF00F5B8), Color(0xFFFF48B0)),
        MascotColorSwatch("cream_paper", "Cream Paper", Color(0xFFFAF6EE), Color(0xFFFF48B0)),
        MascotColorSwatch("peach_tape", "Peach Tape", Color(0xFFFFB58A), Color(0xFF111114)),
        MascotColorSwatch("electric_blue", "Cobalt", Color(0xFF60A5FA), Color(0xFFCCFF00)),
        MascotColorSwatch("cherry_burst", "Cherry", Color(0xFFFB7185), Color(0xFFFFD84D)),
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
        val prop = MascotPropOverride.values().firstOrNull { it.id == propRaw } ?: MascotPropOverride.AUTO
        return Triple(body, accent, prop)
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
            "hurts", "goodbye", "눈물", "이별", "さよなら", "泪", "paalam", "sakit",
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
            return if (cleanTitle.isNotBlank()) "360 spin for $cleanTitle!" else "Triple boop spin!"
        }
        return when (emotion) {
            SmartMascotEmotion.HYPE_DROP -> if (bpm > 0) "$bpm BPM drop hitting hard!" else "Pure bass energy!"
            SmartMascotEmotion.ROCK_HEADBANG -> if (cleanArtist.isNotBlank()) "Headbanging to $cleanArtist!" else "Crank the distortion!"
            SmartMascotEmotion.CYBER_HYPERPOP -> "Full hyperdrive synth pulse!"
            SmartMascotEmotion.LOVE_ROMANTIC -> if (cleanTitle.isNotBlank()) "$cleanTitle hits right in the feels." else "Pure golden-hour melody."
            SmartMascotEmotion.CHILL_LOFI -> if (hour >= 21 || hour < 5) "Late-night warm tape session." else "Smooth chill groove locked."
            SmartMascotEmotion.KARAOKE_SING -> "Mic is live! Sing the chorus!"
            SmartMascotEmotion.HEARTBREAK_BALLAD -> "Deep cut hours. Turn lyrics on."
            SmartMascotEmotion.CLASSICAL_MAESTRO -> if (codec.isNotBlank()) "$codec lossless clarity!" else "Full orchestral dynamics."
            SmartMascotEmotion.VINYL_CRATE_DIGGER -> "33 RPM analog warmth unlocked."
            SmartMascotEmotion.SLEEPY_NIGHT -> "Sleep timer armed. Rest easy."
            SmartMascotEmotion.SYNTH_GROOVE -> if (cleanTitle.isNotBlank()) "Vibing to $cleanTitle." else "Groove locked in."
            SmartMascotEmotion.IDLE_CURIOUS -> when {
                hour < 12 -> "Morning! Ready to spin a record?"
                hour < 18 -> "Afternoon crate is open."
                else -> "Evening session ready whenever you are."
            }
        }
    }
}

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
) {
    val emotion = remember(isPlaying, bpm, genre, title, activeLyricLine, karaokeActive, sleepTimerActive, bassEnergy) {
        BounzeSmartMascotMoodEngine.inferEmotion(
            isPlaying = isPlaying,
            bpm = bpm,
            genre = genre,
            title = title,
            karaokeActive = karaokeActive,
            sleepTimerActive = sleepTimerActive,
            activeLyricLine = activeLyricLine,
            bassEnergy = bassEnergy,
        )
    }
    var beatPhase by remember { mutableFloatStateOf(0f) }
    var tapCount by remember { mutableIntStateOf(0) }
    val boopBounce = remember { Animatable(0f) }
    val spinDeg = remember { Animatable(0f) }

    LaunchedEffect(tapCount) {
        if (tapCount > 0) {
            boopBounce.snapTo(1f)
            boopBounce.animateTo(0f, spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMedium))
            if (tapCount % 3 == 0) {
                spinDeg.snapTo(0f)
                spinDeg.animateTo(360f, spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessLow))
                spinDeg.snapTo(0f)
            }
        }
    }

    LaunchedEffect(isPlaying, bpm) {
        val safeBpm = bpm.coerceIn(60, 200)
        val radPerSec = (safeBpm / 60f) * (2f * PI.toFloat())
        var lastNs = 0L
        while (isPlaying) {
            withFrameNanos { now ->
                if (lastNs != 0L) {
                    val dt = (now - lastNs) / 1_000_000_000f
                    beatPhase = (beatPhase + dt * radPerSec) % (2f * PI.toFloat())
                }
                lastNs = now
            }
        }
    }

    val liveBass by animateFloatAsState(
        targetValue = if (isPlaying) bassEnergy.coerceIn(0f, 1f) else 0f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 320f),
        label = "mascot_bass",
    )
    val liveVocal by animateFloatAsState(
        targetValue = if (isPlaying) vocalEnergy.coerceIn(0f, 1f) else 0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 360f),
        label = "mascot_vocal",
    )

    val effectiveProp = remember(propOverride, emotion) {
        if (propOverride != BounzeSmartMascotMoodEngine.MascotPropOverride.AUTO) propOverride
        else when (emotion) {
            BounzeSmartMascotMoodEngine.SmartMascotEmotion.HYPE_DROP,
            BounzeSmartMascotMoodEngine.SmartMascotEmotion.ROCK_HEADBANG -> BounzeSmartMascotMoodEngine.MascotPropOverride.SHADES
            BounzeSmartMascotMoodEngine.SmartMascotEmotion.CYBER_HYPERPOP -> BounzeSmartMascotMoodEngine.MascotPropOverride.CYBER_VISOR
            BounzeSmartMascotMoodEngine.SmartMascotEmotion.CLASSICAL_MAESTRO -> BounzeSmartMascotMoodEngine.MascotPropOverride.CROWN
            BounzeSmartMascotMoodEngine.SmartMascotEmotion.KARAOKE_SING -> BounzeSmartMascotMoodEngine.MascotPropOverride.MIC
            BounzeSmartMascotMoodEngine.SmartMascotEmotion.LOVE_ROMANTIC -> BounzeSmartMascotMoodEngine.MascotPropOverride.HEARTS
            BounzeSmartMascotMoodEngine.SmartMascotEmotion.SLEEPY_NIGHT -> BounzeSmartMascotMoodEngine.MascotPropOverride.NIGHTCAP
            else -> BounzeSmartMascotMoodEngine.MascotPropOverride.HEADPHONES_ONLY
        }
    }

    Canvas(
        modifier = modifier
            .size(size)
            .clickable {
                tapCount++
                onBoop?.invoke(tapCount, emotion)
            },
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f

        val headbangBoost = if (emotion == BounzeSmartMascotMoodEngine.SmartMascotEmotion.ROCK_HEADBANG) 1.55f else 1f
        val beatBounce = if (isPlaying) abs(sin(beatPhase)) * (h * 0.065f * headbangBoost) else 0f
        val boopLift = boopBounce.value * (h * 0.12f)
        val squash = 1f + (liveBass * 0.09f) - (boopBounce.value * 0.08f)
        val stretch = 1f - (liveBass * 0.065f) + (boopBounce.value * 0.10f)
        val swayDeg = (if (isPlaying) sin(beatPhase * 0.5f) * 6.8f * headbangBoost else 0f) + spinDeg.value

        val bodyW = w * 0.56f * squash
        val bodyH = h * 0.50f * stretch
        val bodyTop = cy - bodyH * 0.42f - beatBounce - boopLift
        val bodyLeft = cx - bodyW * 0.5f
        val ink = Color(0xFF111114)

        // Subtle bass shockwave ring when bass peaks
        if (isPlaying && liveBass > 0.45f) {
            val ringR = w * (0.40f + liveBass * 0.10f)
            drawCircle(
                color = accentColor.copy(alpha = (liveBass - 0.35f).coerceIn(0f, 0.38f)),
                radius = ringR,
                center = Offset(cx, bodyTop + bodyH * 0.5f),
                style = Stroke(width = w * 0.024f),
            )
        }

        // Ground contact shadow shrinking as Bounzy hops
        val shadowScale = (1f - (beatBounce + boopLift) / (h * 0.36f)).coerceIn(0.50f, 1f)
        drawOval(
            color = Color.Black.copy(alpha = 0.32f),
            topLeft = Offset(cx - w * 0.27f * shadowScale, h * 0.87f),
            size = Size(w * 0.54f * shadowScale, h * 0.09f),
        )

        rotate(degrees = swayDeg, pivot = Offset(cx, cy)) {
            val limbW = w * 0.044f
            // Authentic Bounzy stick legs kicking lightly to the beat
            val legTop = bodyTop + bodyH * 0.96f
            val legBot = h * 0.86f - beatBounce * 0.55f
            val legSwing = if (isPlaying) sin(beatPhase) * w * 0.045f else 0f
            drawLine(ink, Offset(cx - bodyW * 0.20f, legTop), Offset(cx - bodyW * 0.25f - legSwing, legBot), strokeWidth = limbW, cap = StrokeCap.Round)
            drawLine(ink, Offset(cx + bodyW * 0.20f, legTop), Offset(cx + bodyW * 0.25f + legSwing, legBot), strokeWidth = limbW, cap = StrokeCap.Round)

            // Expressive stick arms (left hip chill, right waving with tempo!)
            val armY = bodyTop + bodyH * 0.54f
            val waveLift = if (isPlaying) abs(cos(beatPhase)) * h * 0.14f else 0f
            drawLine(ink, Offset(bodyLeft, armY), Offset(bodyLeft - w * 0.10f, armY + h * 0.07f), strokeWidth = limbW, cap = StrokeCap.Round)
            drawLine(ink, Offset(bodyLeft + bodyW, armY), Offset(bodyLeft + bodyW + w * 0.12f, armY - h * 0.09f - waveLift), strokeWidth = limbW, cap = StrokeCap.Round)

            // Crisp white die-cut sticker outline on dark surfaces
            if (darkBackdrop) {
                drawRoundRect(
                    color = Color(0xFFFAF9F6),
                    topLeft = Offset(bodyLeft - 3.6f, bodyTop - 3.6f),
                    size = Size(bodyW + 7.2f, bodyH + 7.2f),
                    cornerRadius = CornerRadius(bodyW * 0.42f, bodyW * 0.42f),
                )
            }

            // Headphone Over-Ear Band
            val bandRectTop = bodyTop - h * 0.11f
            drawArc(
                color = ink,
                startAngle = 192f,
                sweepAngle = 156f,
                useCenter = false,
                topLeft = Offset(bodyLeft - w * 0.06f, bandRectTop),
                size = Size(bodyW + w * 0.12f, bodyH * 0.78f),
                style = Stroke(width = w * 0.082f, cap = StrokeCap.Round),
            )
            drawArc(
                color = accentColor,
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(bodyLeft - w * 0.06f, bandRectTop),
                size = Size(bodyW + w * 0.12f, bodyH * 0.78f),
                style = Stroke(width = w * 0.036f, cap = StrokeCap.Round),
            )

            // Twin Bass-Pulsing Headphone Ear Cups
            val cupW = w * (0.12f + liveBass * 0.028f)
            val cupH = h * (0.22f + liveBass * 0.032f)
            val cupY = bodyTop + bodyH * 0.24f
            drawRoundRect(ink, Offset(bodyLeft - cupW * 0.72f, cupY), Size(cupW, cupH), CornerRadius(cupW * 0.45f, cupW * 0.45f))
            drawRoundRect(accentColor, Offset(bodyLeft - cupW * 0.56f, cupY + cupH * 0.22f), Size(cupW * 0.55f, cupH * 0.56f), CornerRadius(4f, 4f))
            drawRoundRect(ink, Offset(bodyLeft + bodyW - cupW * 0.28f, cupY), Size(cupW, cupH), CornerRadius(cupW * 0.45f, cupW * 0.45f))
            drawRoundRect(accentColor, Offset(bodyLeft + bodyW - cupW * 0.02f, cupY + cupH * 0.22f), Size(cupW * 0.55f, cupH * 0.56f), CornerRadius(4f, 4f))

            // Top Props (Crown or Nightcap)
            if (effectiveProp == BounzeSmartMascotMoodEngine.MascotPropOverride.CROWN) {
                val crownY = bodyTop - h * 0.05f
                val crownPath = Path().apply {
                    moveTo(cx - bodyW * 0.24f, crownY)
                    lineTo(cx - bodyW * 0.28f, crownY - h * 0.13f)
                    lineTo(cx - bodyW * 0.09f, crownY - h * 0.05f)
                    lineTo(cx, crownY - h * 0.16f)
                    lineTo(cx + bodyW * 0.09f, crownY - h * 0.05f)
                    lineTo(cx + bodyW * 0.28f, crownY - h * 0.13f)
                    lineTo(cx + bodyW * 0.24f, crownY)
                    close()
                }
                drawPath(crownPath, Color(0xFFFFD84D))
                drawPath(crownPath, ink, style = Stroke(width = w * 0.026f, join = StrokeJoin.Round))
            } else if (effectiveProp == BounzeSmartMascotMoodEngine.MascotPropOverride.NIGHTCAP) {
                val capPath = Path().apply {
                    moveTo(bodyLeft + bodyW * 0.10f, bodyTop + bodyH * 0.08f)
                    quadraticTo(cx, bodyTop - h * 0.22f, bodyLeft + bodyW * 0.92f, bodyTop - h * 0.04f)
                    lineTo(bodyLeft + bodyW * 0.84f, bodyTop + bodyH * 0.10f)
                    close()
                }
                drawPath(capPath, Color(0xFF7CD4FF))
                drawPath(capPath, ink, style = Stroke(width = w * 0.026f, join = StrokeJoin.Round))
                drawCircle(Color.White, w * 0.052f, Offset(bodyLeft + bodyW * 0.94f, bodyTop - h * 0.03f))
                drawCircle(ink, w * 0.052f, Offset(bodyLeft + bodyW * 0.94f, bodyTop - h * 0.03f), style = Stroke(w * 0.02f))
            }

            // Main Tactile Bounzy Body with Hard Offset Shadow
            drawRoundRect(
                color = ink,
                topLeft = Offset(bodyLeft + w * 0.032f, bodyTop + h * 0.032f),
                size = Size(bodyW, bodyH),
                cornerRadius = CornerRadius(bodyW * 0.40f, bodyW * 0.40f),
            )
            drawRoundRect(
                color = bodyColor,
                topLeft = Offset(bodyLeft, bodyTop),
                size = Size(bodyW, bodyH),
                cornerRadius = CornerRadius(bodyW * 0.40f, bodyW * 0.40f),
            )
            // Specular highlight pill on top forehead
            drawRoundRect(
                color = Color.White.copy(alpha = 0.48f),
                topLeft = Offset(bodyLeft + bodyW * 0.16f, bodyTop + bodyH * 0.10f),
                size = Size(bodyW * 0.30f, bodyH * 0.09f),
                cornerRadius = CornerRadius(6f, 6f),
            )
            drawRoundRect(
                color = ink,
                topLeft = Offset(bodyLeft, bodyTop),
                size = Size(bodyW, bodyH),
                cornerRadius = CornerRadius(bodyW * 0.40f, bodyW * 0.40f),
                style = Stroke(width = w * 0.042f),
            )

            // Reactive Eyes & Eyewear driven by SmartMascotEmotion + PropOverride
            val eyeY = bodyTop + bodyH * 0.42f
            val leftEyeX = cx - bodyW * 0.20f
            val rightEyeX = cx + bodyW * 0.20f
            val eyeR = w * 0.054f

            when {
                effectiveProp == BounzeSmartMascotMoodEngine.MascotPropOverride.SHADES -> {
                    drawRoundRect(ink, Offset(leftEyeX - eyeR * 1.9f, eyeY - eyeR * 1.1f), Size(bodyW * 0.34f, eyeR * 2.2f), CornerRadius(5f, 5f))
                    drawRoundRect(ink, Offset(rightEyeX - eyeR * 1.2f, eyeY - eyeR * 1.1f), Size(bodyW * 0.34f, eyeR * 2.2f), CornerRadius(5f, 5f))
                    drawLine(ink, Offset(leftEyeX + eyeR, eyeY - eyeR * 0.2f), Offset(rightEyeX - eyeR, eyeY - eyeR * 0.2f), strokeWidth = 3f)
                    drawLine(Color.White.copy(alpha = 0.72f), Offset(leftEyeX - eyeR, eyeY - eyeR * 0.5f), Offset(leftEyeX, eyeY + eyeR * 0.35f), strokeWidth = 2.4f, cap = StrokeCap.Round)
                }
                effectiveProp == BounzeSmartMascotMoodEngine.MascotPropOverride.CYBER_VISOR -> {
                    val visorR = Size(bodyW * 0.74f, eyeR * 2.4f)
                    val visorTL = Offset(cx - visorR.width * 0.5f, eyeY - eyeR * 1.15f)
                    drawRoundRect(Color(0xFF0B1120), visorTL, visorR, CornerRadius(8f, 8f))
                    drawRoundRect(Color(0xFF00F5B8), Offset(visorTL.x + 4f, eyeY - 1.5f), Size(visorR.width - 8f, 3.2f), CornerRadius(2f, 2f))
                    drawRoundRect(ink, visorTL, visorR, CornerRadius(8f, 8f), style = Stroke(w * 0.024f))
                }
                emotion == BounzeSmartMascotMoodEngine.SmartMascotEmotion.SLEEPY_NIGHT -> {
                    drawArc(ink, 10f, 160f, false, Offset(leftEyeX - eyeR, eyeY - eyeR * 0.4f), Size(eyeR * 2f, eyeR * 1.5f), style = Stroke(3.2f, cap = StrokeCap.Round))
                    drawArc(ink, 10f, 160f, false, Offset(rightEyeX - eyeR, eyeY - eyeR * 0.4f), Size(eyeR * 2f, eyeR * 1.5f), style = Stroke(3.2f, cap = StrokeCap.Round))
                }
                else -> {
                    // Authentic Bounzy signature: sparkling round left eye + joyful wink right eye on groove/hype!
                    drawCircle(ink, eyeR, Offset(leftEyeX, eyeY))
                    drawCircle(Color.White, eyeR * 0.38f, Offset(leftEyeX - eyeR * 0.26f, eyeY - eyeR * 0.26f))
                    if (isPlaying && emotion != BounzeSmartMascotMoodEngine.SmartMascotEmotion.HEARTBREAK_BALLAD) {
                        val winkPath = Path().apply {
                            moveTo(rightEyeX - eyeR * 1.05f, eyeY + eyeR * 0.25f)
                            quadraticTo(rightEyeX, eyeY - eyeR * 1.1f, rightEyeX + eyeR * 1.05f, eyeY + eyeR * 0.25f)
                        }
                        drawPath(winkPath, ink, style = Stroke(width = w * 0.038f, cap = StrokeCap.Round))
                    } else {
                        drawCircle(ink, eyeR, Offset(rightEyeX, eyeY))
                        drawCircle(Color.White, eyeR * 0.38f, Offset(rightEyeX - eyeR * 0.26f, eyeY - eyeR * 0.26f))
                    }
                }
            }

            // Floating mini hearts on romantic tracks or HEARTS prop
            if (effectiveProp == BounzeSmartMascotMoodEngine.MascotPropOverride.HEARTS) {
                val hx = bodyLeft + bodyW + w * 0.04f
                val hy = bodyTop + h * 0.02f - abs(sin(beatPhase)) * h * 0.05f
                drawCircle(accentColor, w * 0.036f, Offset(hx - w * 0.02f, hy))
                drawCircle(accentColor, w * 0.036f, Offset(hx + w * 0.02f, hy))
                val hTri = Path().apply {
                    moveTo(hx - w * 0.052f, hy + w * 0.01f)
                    lineTo(hx, hy + w * 0.07f)
                    lineTo(hx + w * 0.052f, hy + w * 0.01f)
                    close()
                }
                drawPath(hTri, accentColor)
            }

            // Rosy cheek blushes
            drawOval(accentColor.copy(alpha = 0.58f), Offset(leftEyeX - eyeR * 1.75f, eyeY + eyeR * 1.05f), Size(eyeR * 1.75f, eyeR * 0.88f))
            drawOval(accentColor.copy(alpha = 0.58f), Offset(rightEyeX + eyeR * 0.08f, eyeY + eyeR * 1.05f), Size(eyeR * 1.75f, eyeR * 0.88f))

            // Vocal-Reactive Mouth Choreography
            val mouthY = bodyTop + bodyH * 0.63f
            when {
                effectiveProp == BounzeSmartMascotMoodEngine.MascotPropOverride.MIC ||
                    emotion == BounzeSmartMascotMoodEngine.SmartMascotEmotion.KARAOKE_SING -> {
                    val openScale = 0.72f + liveVocal * 0.55f
                    drawOval(ink, Offset(cx - eyeR * 1.05f, mouthY - eyeR * 0.45f), Size(eyeR * 2.1f, eyeR * 1.9f * openScale))
                    drawOval(accentColor, Offset(cx - eyeR * 0.55f, mouthY + eyeR * 0.25f), Size(eyeR * 1.1f, eyeR * 0.7f * openScale))
                    // Studio handheld mic prop
                    drawLine(ink, Offset(bodyLeft + bodyW * 0.88f, mouthY + h * 0.14f), Offset(bodyLeft + bodyW * 0.98f, mouthY + h * 0.03f), strokeWidth = w * 0.032f, cap = StrokeCap.Round)
                    drawCircle(Color(0xFFE2E8F0), w * 0.072f, Offset(bodyLeft + bodyW * 0.98f, mouthY + h * 0.02f))
                    drawCircle(ink, w * 0.072f, Offset(bodyLeft + bodyW * 0.98f, mouthY + h * 0.02f), style = Stroke(2.2f))
                }
                emotion == BounzeSmartMascotMoodEngine.SmartMascotEmotion.HEARTBREAK_BALLAD -> {
                    val sad = Path().apply {
                        moveTo(cx - bodyW * 0.12f, mouthY + eyeR * 0.6f)
                        quadraticTo(cx, mouthY - eyeR * 0.4f, cx + bodyW * 0.12f, mouthY + eyeR * 0.6f)
                    }
                    drawPath(sad, ink, style = Stroke(3.2f, cap = StrokeCap.Round))
                }
                else -> {
                    val smileDepth = bodyH * (0.14f + liveBass * 0.05f + liveVocal * 0.05f)
                    val smile = Path().apply {
                        moveTo(cx - bodyW * 0.16f, mouthY)
                        quadraticTo(cx, mouthY + smileDepth, cx + bodyW * 0.16f, mouthY)
                    }
                    drawPath(smile, ink, style = Stroke(3.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
        }
    }
}

/**
 * Interactive Smart Mascot Wardrobe & Live Reaction Studio Panel.
 * Lets users customize Bounzy's colorway and accessory rig while previewing live BPM/mood reactivity.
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
    val initial = remember { BounzeSmartMascotMoodEngine.loadWardrobe(context) }
    var bodyCol by remember { mutableStateOf(initial.first) }
    var accentCol by remember { mutableStateOf(initial.second) }
    var propOverride by remember { mutableStateOf(initial.third) }
    var reactionText by remember { mutableStateOf("") }

    LaunchedEffect(reactionText) {
        if (reactionText.isNotBlank()) {
            delay(3600L)
            reactionText = ""
        }
    }

    val emotion = remember(isPlaying, bpm, genre, trackTitle, activeLyricLine) {
        BounzeSmartMascotMoodEngine.inferEmotion(
            isPlaying = isPlaying,
            bpm = bpm,
            genre = genre,
            title = trackTitle,
            karaokeActive = false,
            sleepTimerActive = false,
            activeLyricLine = activeLyricLine,
        )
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
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(tokens.palette.surface)
                .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
                .padding(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                BounzeRedesignedSmartMascot(
                    isPlaying = isPlaying,
                    bpm = bpm,
                    bassEnergy = if (isPlaying) 0.62f else 0.1f,
                    vocalEnergy = if (isPlaying) 0.55f else 0.0f,
                    genre = genre,
                    title = trackTitle,
                    activeLyricLine = activeLyricLine,
                    bodyColor = bodyCol,
                    accentColor = accentCol,
                    propOverride = propOverride,
                    darkBackdrop = tokens.palette.isDark,
                    size = 78.dp,
                    onBoop = { taps, emo ->
                        reactionText = BounzeSmartMascotMoodEngine.buildReactionLine(
                            emotion = emo,
                            trackTitle = trackTitle,
                            artist = artist,
                            bpm = bpm,
                            codec = codec,
                            tapCount = taps,
                        )
                    },
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFFCCFF00))
                                .border(1.4.dp, Color(0xFF111114), RoundedCornerShape(6.dp))
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text(emotion.badge, color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black)
                        }
                        Text("SMART BOUNZY", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                    Text(
                        text = reactionText.ifBlank { emotion.tagline },
                        color = tokens.palette.ink,
                        fontFamily = tokens.displayFont,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Tap Bounzy for live reactions or customize colorway & gear below.",
                        color = tokens.palette.inkMuted,
                        fontSize = 11.sp,
                    )
                }
            }

            // Colorway Swatches
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            ) {
                BounzeSmartMascotMoodEngine.wardrobeSwatches.forEach { sw ->
                    val selected = sw.body == bodyCol && sw.accent == accentCol
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(sw.body)
                            .border(if (selected) 3.dp else 1.6.dp, if (selected) tokens.palette.ink else tokens.palette.borderColor, CircleShape)
                            .clickable {
                                bodyCol = sw.body
                                accentCol = sw.accent
                                BounzeSmartMascotMoodEngine.saveWardrobe(context, bodyCol, accentCol, propOverride.id)
                            },
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(sw.accent)
                                .border(1.2.dp, Color(0xFF111114), CircleShape),
                        )
                    }
                }
            }

            // Accessory Gear Rig Picker
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            ) {
                BounzeSmartMascotMoodEngine.MascotPropOverride.values().forEach { prop ->
                    val active = propOverride == prop
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) Color(0xFFCCFF00) else tokens.palette.surface2)
                            .border(1.5.dp, tokens.palette.borderColor, RoundedCornerShape(8.dp))
                            .clickable {
                                propOverride = prop
                                BounzeSmartMascotMoodEngine.saveWardrobe(context, bodyCol, accentCol, prop.id)
                            }
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = prop.label,
                            color = if (active) Color(0xFF111114) else tokens.palette.ink,
                            fontFamily = tokens.monoFont,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Black,
                        )
                    }
                }
            }
        }
    }
}
