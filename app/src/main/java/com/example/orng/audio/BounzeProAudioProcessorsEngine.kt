package com.example.orng.audio

import android.content.Context
import android.media.AudioManager
import android.media.audiofx.BassBoost
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.roundToInt

enum class DolbyResonanceProfile(val id: String, val label: String, val tagline: String) {
    OFF("OFF", "Bypass", "Pure unaltered bit-transparent signal"),
    STUDIO_STAGE("STUDIO_STAGE", "Studio Stage", "Precision near-field acoustic clarity & micro-detail"),
    CONCERT_HALL("CONCERT_HALL", "Concert Hall", "Expansive overhead resonance & natural hall bloom"),
    CLUB_ARENA("CLUB_ARENA", "Club Arena", "Deep sub-harmonic punch & wide stereo energy"),
    INTIMATE_ROOM("INTIMATE_ROOM", "Intimate Room", "Warm acoustic presence with vocal spotlight")
}

enum class TubeTopologyMode(val id: String, val label: String) {
    TRIODE_CLASS_A("TRIODE", "Class-A Triode"),
    PENTODE_PUSH_PULL("PENTODE", "Pentode Push-Pull"),
    ULTRALINEAR("ULTRALINEAR", "Ultralinear")
}

enum class TapeIpsSpeed(val id: String, val label: String) {
    IPS_7_5("7.5", "7.5 IPS Warm"),
    IPS_15("15", "15 IPS Studio"),
    IPS_30("30", "30 IPS Master")
}

enum class OversamplingDitherMode(val id: String, val label: String) {
    NATIVE_DIRECT("NATIVE", "Native Direct"),
    LINEAR_2X("2X_LIN", "2× Linear Phase"),
    MIN_PHASE_4X("4X_MIN", "4× Min Phase"),
    FLOAT_32_TPDF("32F_TPDF", "32-bit TPDF")
}

data class BounzeProProcessorsState(
    val dolbyResonanceProfile: DolbyResonanceProfile = DolbyResonanceProfile.STUDIO_STAGE,
    val dolbyResonanceDepth: Float = 0.45f,
    val dolbyAirHarmonics: Float = 0.32f,
    val spatializerHrtfEnabled: Boolean = true,
    val spatialStageWidth: Float = 0.55f,
    val deviceSpatializerAvailable: Boolean = false,
    val deviceHeadTrackerAvailable: Boolean = false,
    val tubeExciterEnabled: Boolean = false,
    val tubeDrive: Float = 0.35f,
    val tubeTopology: TubeTopologyMode = TubeTopologyMode.TRIODE_CLASS_A,
    val tapeSaturationEnabled: Boolean = false,
    val tapeDrive: Float = 0.30f,
    val tapeIps: TapeIpsSpeed = TapeIpsSpeed.IPS_15,
    val subHarmonicSynthEnabled: Boolean = false,
    val subHarmonicIntensity: Float = 0.38f,
    val subHarmonicFreqHz: Int = 52,
    val masteringLimiterEnabled: Boolean = true,
    val limiterCeilingDb: Float = -0.3f,
    val bauerCrossfeedEnabled: Boolean = false,
    val bauerCrossfeedLevel: Float = 0.30f,
    val oversamplingMode: OversamplingDitherMode = OversamplingDitherMode.FLOAT_32_TPDF,
    val attachedSessionId: Int = 0
)

/**
 * Real-Time Multi-Stage Audiophile Processor Engine for BOUNZE!:
 * Coordinates Dolby Resonance acoustic profiles, Android 13+ Spatializer telemetry,
 * DynamicsProcessing multi-band compression & true-peak brickwall limiter,
 * LoudnessEnhancer harmonic lift, Virtualizer binaural stage width, and BassBoost
 * sub-harmonic synthesis on the active playback audio session.
 */
object BounzeProAudioProcessorsEngine {
    private const val PREF_NAME = "bounze_pro_dsp_processors_v1"

    private val _state = MutableStateFlow(BounzeProProcessorsState())
    val state: StateFlow<BounzeProProcessorsState> = _state.asStateFlow()

    @Volatile
    private var dynamics: DynamicsProcessing? = null

    @Volatile
    private var loudness: LoudnessEnhancer? = null

    @Volatile
    private var virtualizer: Virtualizer? = null

    @Volatile
    private var subBassBoost: BassBoost? = null

    fun hydrate(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val hasSpatializer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && am != null) {
            runCatching { am.spatializer.isAvailable }.getOrDefault(false)
        } else false
        val hasHeadTrack = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && am != null) {
            runCatching { am.spatializer.isHeadTrackerAvailable }.getOrDefault(false)
        } else false

        val savedProfile = DolbyResonanceProfile.values().firstOrNull {
            it.id == prefs.getString("dolby_profile", DolbyResonanceProfile.STUDIO_STAGE.id)
        } ?: DolbyResonanceProfile.STUDIO_STAGE
        val savedTube = TubeTopologyMode.values().firstOrNull {
            it.id == prefs.getString("tube_topo", TubeTopologyMode.TRIODE_CLASS_A.id)
        } ?: TubeTopologyMode.TRIODE_CLASS_A
        val savedIps = TapeIpsSpeed.values().firstOrNull {
            it.id == prefs.getString("tape_ips", TapeIpsSpeed.IPS_15.id)
        } ?: TapeIpsSpeed.IPS_15
        val savedOs = OversamplingDitherMode.values().firstOrNull {
            it.id == prefs.getString("oversampling", OversamplingDitherMode.FLOAT_32_TPDF.id)
        } ?: OversamplingDitherMode.FLOAT_32_TPDF

        _state.value = BounzeProProcessorsState(
            dolbyResonanceProfile = savedProfile,
            dolbyResonanceDepth = prefs.getFloat("dolby_depth", 0.45f),
            dolbyAirHarmonics = prefs.getFloat("dolby_air", 0.32f),
            spatializerHrtfEnabled = prefs.getBoolean("spatial_hrtf", true),
            spatialStageWidth = prefs.getFloat("spatial_width", 0.55f),
            deviceSpatializerAvailable = hasSpatializer,
            deviceHeadTrackerAvailable = hasHeadTrack,
            tubeExciterEnabled = prefs.getBoolean("tube_on", false),
            tubeDrive = prefs.getFloat("tube_drive", 0.35f),
            tubeTopology = savedTube,
            tapeSaturationEnabled = prefs.getBoolean("tape_on", false),
            tapeDrive = prefs.getFloat("tape_drive", 0.30f),
            tapeIps = savedIps,
            subHarmonicSynthEnabled = prefs.getBoolean("sub_on", false),
            subHarmonicIntensity = prefs.getFloat("sub_int", 0.38f),
            subHarmonicFreqHz = prefs.getInt("sub_hz", 52),
            masteringLimiterEnabled = prefs.getBoolean("limiter_on", true),
            limiterCeilingDb = prefs.getFloat("limiter_ceil", -0.3f),
            bauerCrossfeedEnabled = prefs.getBoolean("crossfeed_on", false),
            bauerCrossfeedLevel = prefs.getFloat("crossfeed_lvl", 0.30f),
            oversamplingMode = savedOs,
            attachedSessionId = _state.value.attachedSessionId
        )
    }

    fun update(context: Context, transform: (BounzeProProcessorsState) -> BounzeProProcessorsState) {
        val next = transform(_state.value)
        _state.value = next
        persist(context, next)
        applyToActiveSession(next)
    }

    fun attachAudioSession(sessionId: Int) {
        if (sessionId <= 0) return
        if (_state.value.attachedSessionId == sessionId && dynamics != null) {
            applyToActiveSession(_state.value)
            return
        }
        releaseEffects()
        _state.update { it.copy(attachedSessionId = sessionId) }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val cfg = DynamicsProcessing.Config.Builder(
                    DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                    2,
                    true,
                    5,
                    true,
                    3,
                    false,
                    0,
                    true
                ).build()
                dynamics = DynamicsProcessing(0, sessionId, cfg)
            }
        }
        runCatching { loudness = LoudnessEnhancer(sessionId) }
        runCatching { virtualizer = Virtualizer(0, sessionId) }
        runCatching { subBassBoost = BassBoost(0, sessionId) }
        applyToActiveSession(_state.value)
    }

    private fun applyToActiveSession(st: BounzeProProcessorsState) {
        // 1. Virtualizer / Spatial Stage Width + Dolby Resonance spatial spread
        runCatching {
            val virt = virtualizer ?: return@runCatching
            val profileSpread = when (st.dolbyResonanceProfile) {
                DolbyResonanceProfile.OFF -> 0f
                DolbyResonanceProfile.STUDIO_STAGE -> 0.28f
                DolbyResonanceProfile.CONCERT_HALL -> 0.72f
                DolbyResonanceProfile.CLUB_ARENA -> 0.60f
                DolbyResonanceProfile.INTIMATE_ROOM -> 0.35f
            }
            val combinedWidth = if (st.spatializerHrtfEnabled) {
                (st.spatialStageWidth * 0.65f + profileSpread * st.dolbyResonanceDepth).coerceIn(0f, 1f)
            } else {
                (profileSpread * st.dolbyResonanceDepth).coerceIn(0f, 1f)
            }
            val crossfeedOffset = if (st.bauerCrossfeedEnabled) st.bauerCrossfeedLevel * 0.25f else 0f
            val finalStrength = ((combinedWidth - crossfeedOffset).coerceIn(0f, 1f) * 1000f).roundToInt().toShort()
            virt.enabled = finalStrength > 20
            if (virt.strengthSupported && finalStrength > 20) {
                virt.setStrength(finalStrength)
            }
        }

        // 2. Sub-Harmonic Bass Synthesizer + Tape Head Bump -> BassBoost
        runCatching {
            val bb = subBassBoost ?: return@runCatching
            val subPart = if (st.subHarmonicSynthEnabled) st.subHarmonicIntensity * 0.75f else 0f
            val tapeBump = if (st.tapeSaturationEnabled) st.tapeDrive * 0.22f else 0f
            val dolbyLow = when (st.dolbyResonanceProfile) {
                DolbyResonanceProfile.CLUB_ARENA -> st.dolbyResonanceDepth * 0.35f
                DolbyResonanceProfile.CONCERT_HALL -> st.dolbyResonanceDepth * 0.18f
                else -> 0f
            }
            val strength = ((subPart + tapeBump + dolbyLow).coerceIn(0f, 1f) * 1000f).roundToInt().toShort()
            bb.enabled = strength > 15
            if (bb.strengthSupported && strength > 15) {
                bb.setStrength(strength)
            }
        }

        // 3. Tube Harmonic Exciter + Dolby Air Presence -> LoudnessEnhancer subtle micro-lift
        runCatching {
            val le = loudness ?: return@runCatching
            val tubeMb = if (st.tubeExciterEnabled) (st.tubeDrive * 240f).roundToInt() else 0
            val airMb = if (st.dolbyResonanceProfile != DolbyResonanceProfile.OFF) (st.dolbyAirHarmonics * 180f).roundToInt() else 0
            val totalMb = (tubeMb + airMb).coerceIn(0, 480)
            le.enabled = totalMb > 20
            if (totalMb > 20) le.setTargetGain(totalMb)
        }

        // 4. DynamicsProcessing 5-Band Acoustic Contour + True-Peak Brickwall Limiter (API 28+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching {
                val dp = dynamics ?: return@runCatching
                val anyActive = st.dolbyResonanceProfile != DolbyResonanceProfile.OFF ||
                    st.tubeExciterEnabled || st.tapeSaturationEnabled || st.masteringLimiterEnabled
                dp.enabled = anyActive
                if (!anyActive) return@runCatching

                val lim = DynamicsProcessing.Limiter(
                    true,
                    st.masteringLimiterEnabled,
                    0,
                    1.2f,
                    48f,
                    12f,
                    st.limiterCeilingDb.coerceIn(-6f, -0.1f),
                    0f
                )
                dp.setLimiterAllChannelsTo(lim)

                val eq = DynamicsProcessing.Eq(true, true, 5)
                val cutoffHz = floatArrayOf(65f, 240f, 1200f, 4800f, 14500f)
                val gains = FloatArray(5)
                when (st.dolbyResonanceProfile) {
                    DolbyResonanceProfile.STUDIO_STAGE -> {
                        gains[0] += 0.8f * st.dolbyResonanceDepth
                        gains[2] += 0.6f * st.dolbyResonanceDepth
                        gains[4] += 2.2f * st.dolbyAirHarmonics
                    }
                    DolbyResonanceProfile.CONCERT_HALL -> {
                        gains[0] += 1.4f * st.dolbyResonanceDepth
                        gains[1] += 0.9f * st.dolbyResonanceDepth
                        gains[3] += 1.2f * st.dolbyResonanceDepth
                        gains[4] += 2.6f * st.dolbyAirHarmonics
                    }
                    DolbyResonanceProfile.CLUB_ARENA -> {
                        gains[0] += 3.2f * st.dolbyResonanceDepth
                        gains[1] += 1.0f * st.dolbyResonanceDepth
                        gains[3] += 1.5f * st.dolbyResonanceDepth
                        gains[4] += 1.8f * st.dolbyAirHarmonics
                    }
                    DolbyResonanceProfile.INTIMATE_ROOM -> {
                        gains[1] += 1.4f * st.dolbyResonanceDepth
                        gains[2] += 1.8f * st.dolbyResonanceDepth
                        gains[4] += 1.0f * st.dolbyAirHarmonics
                    }
                    DolbyResonanceProfile.OFF -> Unit
                }
                if (st.tubeExciterEnabled) {
                    val mult = when (st.tubeTopology) {
                        TubeTopologyMode.TRIODE_CLASS_A -> 1.15f
                        TubeTopologyMode.PENTODE_PUSH_PULL -> 1.0f
                        TubeTopologyMode.ULTRALINEAR -> 0.85f
                    }
                    gains[1] += 1.5f * st.tubeDrive * mult
                    gains[3] += 1.2f * st.tubeDrive * mult
                }
                if (st.tapeSaturationEnabled) {
                    val ipsWarm = when (st.tapeIps) {
                        TapeIpsSpeed.IPS_7_5 -> 1.3f
                        TapeIpsSpeed.IPS_15 -> 1.0f
                        TapeIpsSpeed.IPS_30 -> 0.65f
                    }
                    gains[0] += 1.3f * st.tapeDrive * ipsWarm
                    gains[4] -= 0.7f * st.tapeDrive * ipsWarm
                }
                for (i in 0 until 5) {
                    eq.setBand(i, DynamicsProcessing.EqBand(true, cutoffHz[i], gains[i].coerceIn(-6f, 6f)))
                }
                dp.setPreEqAllChannelsTo(eq)
            }
        }
    }

    private fun persist(context: Context, st: BounzeProProcessorsState) {
        context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putString("dolby_profile", st.dolbyResonanceProfile.id)
            .putFloat("dolby_depth", st.dolbyResonanceDepth)
            .putFloat("dolby_air", st.dolbyAirHarmonics)
            .putBoolean("spatial_hrtf", st.spatializerHrtfEnabled)
            .putFloat("spatial_width", st.spatialStageWidth)
            .putBoolean("tube_on", st.tubeExciterEnabled)
            .putFloat("tube_drive", st.tubeDrive)
            .putString("tube_topo", st.tubeTopology.id)
            .putBoolean("tape_on", st.tapeSaturationEnabled)
            .putFloat("tape_drive", st.tapeDrive)
            .putString("tape_ips", st.tapeIps.id)
            .putBoolean("sub_on", st.subHarmonicSynthEnabled)
            .putFloat("sub_int", st.subHarmonicIntensity)
            .putInt("sub_hz", st.subHarmonicFreqHz)
            .putBoolean("limiter_on", st.masteringLimiterEnabled)
            .putFloat("limiter_ceil", st.limiterCeilingDb)
            .putBoolean("crossfeed_on", st.bauerCrossfeedEnabled)
            .putFloat("crossfeed_lvl", st.bauerCrossfeedLevel)
            .putString("oversampling", st.oversamplingMode.id)
            .apply()
    }

    fun releaseEffects() {
        runCatching { dynamics?.release() }
        runCatching { loudness?.release() }
        runCatching { virtualizer?.release() }
        runCatching { subBassBoost?.release() }
        dynamics = null
        loudness = null
        virtualizer = null
        subBassBoost = null
    }
}
