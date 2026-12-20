package com.example.orng.audio

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.math.tanh

enum class StudioMasteringPreset(
    val id: String,
    val label: String,
    val bitPerfectBypass: Boolean,
    val subBassExciter: Float,
    val tubeWarmth: Float,
    val crystalAir: Float,
    val multibandClarity: Float,
    val vocalFocus: Float,
    val crossfeedBs2b: Float,
    val soundstageHaas: Float
) {
    AUDIOPHILE(
        id = "audiophile",
        label = "AUDIOPHILE",
        bitPerfectBypass = false,
        subBassExciter = 0.14f,
        tubeWarmth = 0.12f,
        crystalAir = 0.24f,
        multibandClarity = 0.22f,
        vocalFocus = 0.14f,
        crossfeedBs2b = 0.18f,
        soundstageHaas = 0.16f
    ),
    BIT_PERFECT(
        id = "bit_perfect",
        label = "BIT-PERFECT",
        bitPerfectBypass = true,
        subBassExciter = 0f,
        tubeWarmth = 0f,
        crystalAir = 0f,
        multibandClarity = 0f,
        vocalFocus = 0f,
        crossfeedBs2b = 0f,
        soundstageHaas = 0f
    ),
    TUBE_CONSOLE(
        id = "tube_console",
        label = "TUBE WARMTH",
        bitPerfectBypass = false,
        subBassExciter = 0.34f,
        tubeWarmth = 0.56f,
        crystalAir = 0.18f,
        multibandClarity = 0.28f,
        vocalFocus = 0.16f,
        crossfeedBs2b = 0.22f,
        soundstageHaas = 0.24f
    ),
    VOCAL_CRYSTAL(
        id = "vocal_crystal",
        label = "VOCAL CLARITY",
        bitPerfectBypass = false,
        subBassExciter = 0.10f,
        tubeWarmth = 0.14f,
        crystalAir = 0.44f,
        multibandClarity = 0.38f,
        vocalFocus = 0.52f,
        crossfeedBs2b = 0.12f,
        soundstageHaas = 0.20f
    ),
    SUB_PUNCH(
        id = "sub_punch",
        label = "SUB PUNCH",
        bitPerfectBypass = false,
        subBassExciter = 0.68f,
        tubeWarmth = 0.28f,
        crystalAir = 0.28f,
        multibandClarity = 0.46f,
        vocalFocus = 0.18f,
        crossfeedBs2b = 0.08f,
        soundstageHaas = 0.34f
    ),
    HEADPHONE_STAGE(
        id = "headphone_stage",
        label = "HEADPHONES",
        bitPerfectBypass = false,
        subBassExciter = 0.22f,
        tubeWarmth = 0.16f,
        crystalAir = 0.30f,
        multibandClarity = 0.20f,
        vocalFocus = 0.18f,
        crossfeedBs2b = 0.48f,
        soundstageHaas = 0.44f
    )
}

data class StudioMasteringConfig(
    val activePresetId: String = StudioMasteringPreset.AUDIOPHILE.id,
    val bitPerfectBypass: Boolean = false,
    val subBassExciter: Float = 0.14f,
    val tubeWarmth: Float = 0.12f,
    val crystalAir: Float = 0.24f,
    val multibandClarity: Float = 0.22f,
    val vocalFocus: Float = 0.14f,
    val crossfeedBs2b: Float = 0.18f,
    val soundstageHaas: Float = 0.16f
) {
    fun activeStageCount(): Int {
        if (bitPerfectBypass) return 0
        var c = 0
        if (subBassExciter > 0.02f) c++
        if (tubeWarmth > 0.02f) c++
        if (crystalAir > 0.02f) c++
        if (multibandClarity > 0.02f) c++
        if (vocalFocus > 0.02f) c++
        if (crossfeedBs2b > 0.02f) c++
        if (soundstageHaas > 0.02f) c++
        return c
    }

    fun activeSummaryLabel(): String {
        if (bitPerfectBypass) return "PURE BIT-PERFECT BYPASS"
        val tags = buildList {
            if (subBassExciter > 0.05f) add("Sub-Exciter")
            if (tubeWarmth > 0.05f) add("Class-A Tube")
            if (crystalAir > 0.05f) add("Air Sheen")
            if (multibandClarity > 0.05f) add("3-Band Glue")
            if (vocalFocus > 0.05f) add("Vocal Focus")
            if (crossfeedBs2b > 0.05f) add("BS2B")
            if (soundstageHaas > 0.05f) add("Haas Stage")
        }
        return if (tags.isEmpty()) "64-Bit Linear Unity" else tags.joinToString(" · ")
    }
}

/**
 * Global Persistent Store & Runtime Telemetry for BOUNZE's 64-Bit Studio Mastering Audio Pipeline.
 */
object BounzeStudioMasteringEngine {
    private const val PREFS_NAME = "bounze_studio_mastering_v1"

    private val _config = MutableStateFlow(StudioMasteringConfig())
    val config: StateFlow<StudioMasteringConfig> = _config.asStateFlow()

    @Volatile
    var liveInputEncodingLabel: String = "32-Bit Float"

    @Volatile
    var liveOutputEncodingLabel: String = "32-Bit Float"

    @Volatile
    var liveSampleRateHz: Int = 48000

    @Volatile
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        initialized = true
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val def = StudioMasteringConfig()
        _config.value = StudioMasteringConfig(
            activePresetId = sp.getString("preset_id", def.activePresetId) ?: def.activePresetId,
            bitPerfectBypass = sp.getBoolean("bit_perfect", def.bitPerfectBypass),
            subBassExciter = sp.getFloat("sub_bass", def.subBassExciter).coerceIn(0f, 1f),
            tubeWarmth = sp.getFloat("tube_warmth", def.tubeWarmth).coerceIn(0f, 1f),
            crystalAir = sp.getFloat("crystal_air", def.crystalAir).coerceIn(0f, 1f),
            multibandClarity = sp.getFloat("multiband", def.multibandClarity).coerceIn(0f, 1f),
            vocalFocus = sp.getFloat("vocal_focus", def.vocalFocus).coerceIn(0f, 1f),
            crossfeedBs2b = sp.getFloat("bs2b", def.crossfeedBs2b).coerceIn(0f, 1f),
            soundstageHaas = sp.getFloat("haas", def.soundstageHaas).coerceIn(0f, 1f)
        )
    }

    fun applyPreset(context: Context, preset: StudioMasteringPreset) {
        update(context) {
            StudioMasteringConfig(
                activePresetId = preset.id,
                bitPerfectBypass = preset.bitPerfectBypass,
                subBassExciter = preset.subBassExciter,
                tubeWarmth = preset.tubeWarmth,
                crystalAir = preset.crystalAir,
                multibandClarity = preset.multibandClarity,
                vocalFocus = preset.vocalFocus,
                crossfeedBs2b = preset.crossfeedBs2b,
                soundstageHaas = preset.soundstageHaas
            )
        }
    }

    fun update(context: Context, transform: (StudioMasteringConfig) -> StudioMasteringConfig) {
        val next = transform(_config.value)
        _config.value = next
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("preset_id", next.activePresetId)
            .putBoolean("bit_perfect", next.bitPerfectBypass)
            .putFloat("sub_bass", next.subBassExciter)
            .putFloat("tube_warmth", next.tubeWarmth)
            .putFloat("crystal_air", next.crystalAir)
            .putFloat("multiband", next.multibandClarity)
            .putFloat("vocal_focus", next.vocalFocus)
            .putFloat("bs2b", next.crossfeedBs2b)
            .putFloat("haas", next.soundstageHaas)
            .apply()
    }
}

/**
 * Zero-Allocation Real-Time 64-Bit Double-Precision Mastering DSP Core.
 * Runs sample-by-sample inside OrngDspAudioProcessor with zero heap allocations.
 */
class BounzeStudioMasteringCore {

    private var sr: Double = 48000.0

    // One-pole crossover & filter coefficients
    private var aSubLp = 0.012
    private var aSubHp = 0.005
    private var aLowSplit = 0.023
    private var aHighSplit = 0.33
    private var aAirHp = 0.58
    private var aVocLp = 0.30
    private var aVocHp = 0.09
    private var aBs2bLp = 0.085
    private var aEnvAtk = 0.015
    private var aEnvRel = 0.0005

    // Filter states
    private var subLpState = 0.0
    private var subHpState = 0.0
    private var lowLpL = 0.0; private var lowLpR = 0.0
    private var midLpL = 0.0; private var midLpR = 0.0
    private var airLpL = 0.0; private var airLpR = 0.0
    private var vocHpState = 0.0; private var vocLpState = 0.0
    private var bs2bLpL = 0.0; private var bs2bLpR = 0.0
    private var tubeDcL = 0.0; private var tubeDcR = 0.0

    // 3-band RMS envelopes
    private var envLow = 0.02
    private var envMid = 0.02
    private var envHigh = 0.02

    // Short Haas / BS2B micro-delay ring buffer (up to 6ms)
    private var delayBufL = DoubleArray(512)
    private var delayBufR = DoubleArray(512)
    private var delayIdx = 0
    private var haasDelaySamples = 18
    private var bs2bDelaySamples = 14

    private fun onePoleAlpha(cutoffHz: Double, sampleRate: Double): Double {
        val omega = 2.0 * PI * cutoffHz.coerceIn(10.0, sampleRate * 0.44)
        return (omega / (omega + sampleRate)).coerceIn(0.0002, 0.92)
    }

    fun configure(sampleRateHz: Double) {
        sr = sampleRateHz.coerceIn(8000.0, 384000.0)
        aSubLp = onePoleAlpha(95.0, sr)
        aSubHp = onePoleAlpha(38.0, sr)
        aLowSplit = onePoleAlpha(180.0, sr)
        aHighSplit = onePoleAlpha(3800.0, sr)
        aAirHp = onePoleAlpha(10500.0, sr)
        aVocHp = onePoleAlpha(750.0, sr)
        aVocLp = onePoleAlpha(3400.0, sr)
        aBs2bLp = onePoleAlpha(700.0, sr)
        aEnvAtk = (1.0 - exp(-1.0 / (sr * 0.008))).coerceIn(0.0005, 0.2)
        aEnvRel = (1.0 - exp(-1.0 / (sr * 0.140))).coerceIn(0.00005, 0.05)

        val needed = (sr * 0.008).toInt().coerceIn(256, 4096)
        if (delayBufL.size != needed) {
            delayBufL = DoubleArray(needed)
            delayBufR = DoubleArray(needed)
        } else {
            delayBufL.fill(0.0)
            delayBufR.fill(0.0)
        }
        delayIdx = 0
        haasDelaySamples = (sr * 0.00048).toInt().coerceIn(4, delayBufL.size - 2)
        bs2bDelaySamples = (sr * 0.00032).toInt().coerceIn(3, delayBufL.size - 2)
        resetStates()
    }

    fun resetStates() {
        subLpState = 0.0; subHpState = 0.0
        lowLpL = 0.0; lowLpR = 0.0
        midLpL = 0.0; midLpR = 0.0
        airLpL = 0.0; airLpR = 0.0
        vocHpState = 0.0; vocLpState = 0.0
        bs2bLpL = 0.0; bs2bLpR = 0.0
        tubeDcL = 0.0; tubeDcR = 0.0
        envLow = 0.02; envMid = 0.02; envHigh = 0.02
    }

    fun processStereoSample(
        inL: Double,
        inR: Double,
        cfg: StudioMasteringConfig,
        outPair: DoubleArray
    ) {
        if (cfg.bitPerfectBypass) {
            outPair[0] = inL
            outPair[1] = inR
            return
        }

        var l = inL
        var r = inR

        // 1. Psychoacoustic Sub-Bass Harmonic Exciter (38-95 Hz musical 2nd & 3rd harmonics)
        val subAmt = cfg.subBassExciter.toDouble()
        if (subAmt > 0.015) {
            val mono = (l + r) * 0.5
            subLpState += (mono - subLpState) * aSubLp
            subHpState += (subLpState - subHpState) * aSubHp
            val subBand = subLpState - subHpState
            val harm2 = subBand * abs(subBand) * 1.45
            val harm3 = (tanh(subBand * 2.4) - subBand * 0.72) * 0.55
            val excite = (harm2 + harm3) * (subAmt * 0.32)
            l += excite
            r += excite
        }

        // 2. 3-Band Multiband Studio Clarity Compressor (<180Hz / 180-3.8kHz / >3.8kHz)
        val mbAmt = cfg.multibandClarity.toDouble()
        if (mbAmt > 0.015) {
            lowLpL += (l - lowLpL) * aLowSplit
            lowLpR += (r - lowLpR) * aLowSplit
            midLpL += (l - midLpL) * aHighSplit
            midLpR += (r - midLpR) * aHighSplit

            val loL = lowLpL; val loR = lowLpR
            val mdL = midLpL - lowLpL; val mdR = midLpR - lowLpR
            val hiL = l - midLpL; val hiR = r - midLpR

            val pLo = max(abs(loL), abs(loR))
            val pMd = max(abs(mdL), abs(mdR))
            val pHi = max(abs(hiL), abs(hiR))

            envLow += (pLo - envLow) * (if (pLo > envLow) aEnvAtk else aEnvRel)
            envMid += (pMd - envMid) * (if (pMd > envMid) aEnvAtk else aEnvRel)
            envHigh += (pHi - envHigh) * (if (pHi > envHigh) aEnvAtk else aEnvRel)

            fun bandGain(env: Double, thresh: Double, makeup: Double): Double {
                val safe = max(env, 1e-4)
                val comp = if (safe > thresh) {
                    val over = safe / thresh
                    1.0 / (1.0 + (over - 1.0) * 0.42)
                } else {
                    // Subtle upward micro-detail lift on quiet passages
                    min(1.18, 1.0 + (thresh - safe) * 0.35)
                }
                return 1.0 + ((comp * makeup) - 1.0) * (mbAmt * 0.65)
            }

            val gLo = bandGain(envLow, 0.24, 1.06)
            val gMd = bandGain(envMid, 0.22, 1.05)
            val gHi = bandGain(envHigh, 0.14, 1.08)

            l = loL * gLo + mdL * gMd + hiL * gHi
            r = loR * gLo + mdR * gMd + hiR * gHi
        }

        // 3. Mid-Side Vocal Focus (750Hz - 3.4kHz center presence clarity)
        val vocAmt = cfg.vocalFocus.toDouble()
        if (vocAmt > 0.015) {
            val mid = (l + r) * 0.5
            vocHpState += (mid - vocHpState) * aVocHp
            val hp = mid - vocHpState
            vocLpState += (hp - vocLpState) * aVocLp
            val boost = vocLpState * (vocAmt * 0.34)
            l += boost
            r += boost
        }

        // 4. Crystal Air & Micro-Detail Exciter (10.5 kHz+ harmonic sheen)
        val airAmt = cfg.crystalAir.toDouble()
        if (airAmt > 0.015) {
            airLpL += (l - airLpL) * aAirHp
            airLpR += (r - airLpR) * aAirHp
            val airL = l - airLpL
            val airR = r - airLpR
            val sheenL = (airL + tanh(airL * 2.2) * 0.28) * (airAmt * 0.38)
            val sheenR = (airR + tanh(airR * 2.2) * 0.28) * (airAmt * 0.38)
            l += sheenL
            r += sheenR
        }

        // 5. Class-A Vacuum Tube & Analog Tape Warmth (Asymmetric Triode Even+Odd Harmonics)
        val tubeAmt = cfg.tubeWarmth.toDouble()
        if (tubeAmt > 0.015) {
            val drive = 1.0 + tubeAmt * 1.65
            val invNorm = 1.0 / tanh(drive)
            val asymL = tanh((l + 0.12 * l * l) * drive) * invNorm
            val asymR = tanh((r + 0.12 * r * r) * drive) * invNorm
            // Remove tiny even-harmonic DC offset smoothly
            tubeDcL += (asymL - tubeDcL) * 0.0004
            tubeDcR += (asymR - tubeDcR) * 0.0004
            val cleanL = asymL - tubeDcL
            val cleanR = asymR - tubeDcR
            val mix = tubeAmt * 0.42
            l = l * (1.0 - mix) + cleanL * mix
            r = r * (1.0 - mix) + cleanR * mix
        }

        // 6. BS2B Audiophile Headphone Crossfeed + Haas Acoustic Soundstage Depth
        val cfAmt = cfg.crossfeedBs2b.toDouble()
        val haasAmt = cfg.soundstageHaas.toDouble()
        val bufLen = delayBufL.size
        delayBufL[delayIdx] = l
        delayBufR[delayIdx] = r

        if (cfAmt > 0.015) {
            val readIdx = (delayIdx - bs2bDelaySamples + bufLen) % bufLen
            val delL = delayBufL[readIdx]
            val delR = delayBufR[readIdx]
            bs2bLpL += (delL - bs2bLpL) * aBs2bLp
            bs2bLpR += (delR - bs2bLpR) * aBs2bLp
            val bleed = cfAmt * 0.30
            val direct = 1.0 - bleed * 0.48
            val nl = l * direct + bs2bLpR * bleed
            val nr = r * direct + bs2bLpL * bleed
            l = nl
            r = nr
        }

        if (haasAmt > 0.015) {
            val hIdx = (delayIdx - haasDelaySamples + bufLen) % bufLen
            val side = (delayBufL[hIdx] - delayBufR[hIdx]) * 0.5
            val add = side * (haasAmt * 0.24)
            l += add
            r -= add
        }
        delayIdx = (delayIdx + 1) % bufLen

        // 7. Gentle True-Peak Safety Soft-Knee (-0.3 dBFS headroom preservation)
        val peak = max(abs(l), abs(r))
        if (peak > 0.94) {
            val scaled = (0.94 + tanh((peak - 0.94) * 4.0) * 0.045) / peak
            l *= scaled
            r *= scaled
        }

        outPair[0] = l
        outPair[1] = r
    }
}
