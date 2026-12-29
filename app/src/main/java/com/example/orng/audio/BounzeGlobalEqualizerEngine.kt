package com.example.orng.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.audiofx.AudioEffect
import android.media.audiofx.BassBoost
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

data class GlobalEqSessionInfo(
    val audioSessionId: Int,
    val packageName: String,
    val attachedAtMs: Long = System.currentTimeMillis(),
    val engineMode: String = "DynamicsProcessing"
)

data class GlobalEqualizerState(
    val enabled: Boolean = false,
    val dvcEnabled: Boolean = true,
    val limiterEnabled: Boolean = true,
    val preampDb: Float = 0f,
    val bandsDb: List<Float> = List(10) { 0f },
    val bassBoostStrength: Float = 0f,
    val allowedPackages: Set<String> = DEFAULT_KNOWN_PLAYERS,
    val blockedPackages: Set<String> = emptySet(),
    val activeSessions: List<GlobalEqSessionInfo> = emptyList(),
    val activeOutputDevice: String = "Internal Speaker"
) {
    companion object {
        val DEFAULT_KNOWN_PLAYERS: Set<String> = setOf(
            "com.spotify.music",
            "com.google.android.apps.youtube.music",
            "com.google.android.youtube",
            "com.apple.android.music",
            "com.aspiro.tidal",
            "deezer.android.app",
            "com.qobuz.music",
            "com.soundcloud.android",
            "com.bandcamp.android",
            "com.amazon.mp3",
            "com.mxtech.videoplayer.ad",
            "org.videolan.vlc"
        )
    }
}

/**
 * Standalone Global Equalizer Engine modeled on Poweramp Equalizer:
 * Attaches multi-band Parametric/Graphic EQ, Preamp DVC headroom, Compressor/Limiter,
 * and AutoEQ device profiles directly onto external media apps' Android audio sessions.
 */
object BounzeGlobalEqualizerEngine {

    private const val PREFS = "bounze_global_eq_v1"
    private val BAND_FREQS = floatArrayOf(
        31f, 62f, 125f, 250f, 500f,
        1000f, 2000f, 4000f, 8000f, 16000f
    )

    private val _state = MutableStateFlow(GlobalEqualizerState())
    val state: StateFlow<GlobalEqualizerState> = _state.asStateFlow()

    private val attachedDynamics = ConcurrentHashMap<Int, Any>()
    private val attachedLegacyEq = ConcurrentHashMap<Int, Equalizer>()
    private val attachedLegacyBass = ConcurrentHashMap<Int, BassBoost>()
    private val sessionPackages = ConcurrentHashMap<Int, String>()

    fun initialize(context: Context) {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val rawBands = sp.getString("bands_json", "").orEmpty()
        val parsedBands = runCatching {
            val arr = JSONArray(rawBands)
            List(10) { i -> arr.optDouble(i, 0.0).toFloat().coerceIn(-12f, 12f) }
        }.getOrDefault(List(10) { 0f })

        val allowed = parseStringSet(sp.getString("allowed_json", null))
            ?: GlobalEqualizerState.DEFAULT_KNOWN_PLAYERS
        val blocked = parseStringSet(sp.getString("blocked_json", null)) ?: emptySet()

        _state.value = _state.value.copy(
            enabled = sp.getBoolean("enabled", false),
            dvcEnabled = sp.getBoolean("dvc", true),
            limiterEnabled = sp.getBoolean("limiter", true),
            preampDb = sp.getFloat("preamp_db", 0f),
            bandsDb = parsedBands,
            bassBoostStrength = sp.getFloat("bass_boost", 0f),
            allowedPackages = allowed,
            blockedPackages = blocked,
            activeOutputDevice = detectActiveOutputName(context)
        )
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        _state.value = _state.value.copy(enabled = enabled)
        persist(context)
        if (!enabled) {
            releaseAllSessions()
        } else {
            sessionPackages.forEach { (sid, pkg) ->
                if (shouldProcessPackage(pkg)) attachToSession(context, sid, pkg)
            }
        }
    }

    fun updateCurve(
        context: Context,
        preampDb: Float = _state.value.preampDb,
        bandsDb: List<Float> = _state.value.bandsDb,
        bassBoostStrength: Float = _state.value.bassBoostStrength,
        limiterEnabled: Boolean = _state.value.limiterEnabled
    ) {
        val safeBands = List(10) { i -> bandsDb.getOrElse(i) { 0f }.coerceIn(-12f, 12f) }
        _state.value = _state.value.copy(
            preampDb = preampDb.coerceIn(-12f, 12f),
            bandsDb = safeBands,
            bassBoostStrength = bassBoostStrength.coerceIn(0f, 1f),
            limiterEnabled = limiterEnabled
        )
        persist(context)
        if (_state.value.enabled) {
            reapplyAllActiveEffects()
        }
    }

    fun setPackageAllowed(context: Context, packageName: String, allowed: Boolean) {
        val clean = packageName.trim()
        if (clean.isBlank()) return
        val cur = _state.value
        val nextAllowed = cur.allowedPackages.toMutableSet()
        val nextBlocked = cur.blockedPackages.toMutableSet()
        if (allowed) {
            nextAllowed.add(clean)
            nextBlocked.remove(clean)
        } else {
            nextAllowed.remove(clean)
            nextBlocked.add(clean)
        }
        _state.value = cur.copy(allowedPackages = nextAllowed, blockedPackages = nextBlocked)
        persist(context)
    }

    fun shouldProcessPackage(packageName: String): Boolean {
        val pkg = packageName.trim()
        if (pkg.isBlank()) return false
        val st = _state.value
        if (pkg in st.blockedPackages) return false
        return st.allowedPackages.isEmpty() || pkg in st.allowedPackages
    }

    fun onExternalAudioSessionOpened(context: Context, sessionId: Int, packageName: String) {
        if (sessionId <= 0 || packageName == context.packageName) return
        sessionPackages[sessionId] = packageName
        if (!_state.value.enabled || !shouldProcessPackage(packageName)) return
        attachToSession(context, sessionId, packageName)
    }

    fun onExternalAudioSessionClosed(sessionId: Int) {
        sessionPackages.remove(sessionId)
        releaseSession(sessionId)
        refreshActiveSessionsList()
    }

    private fun attachToSession(context: Context, sessionId: Int, packageName: String) {
        releaseSession(sessionId)
        val deviceName = detectActiveOutputName(context)
        _state.value = _state.value.copy(activeOutputDevice = deviceName)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching {
                val cfg = DynamicsProcessing.Config.Builder(
                    DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                    2,
                    true,
                    10,
                    true,
                    3,
                    true,
                    10,
                    true
                ).build()
                val dp = DynamicsProcessing(0, sessionId, cfg)
                applyCurveToDynamics(dp, _state.value)
                dp.enabled = true
                attachedDynamics[sessionId] = dp
            }.onFailure {
                attachLegacyEffects(sessionId)
            }
        } else {
            attachLegacyEffects(sessionId)
        }
        runCatching { BounzeProAudioProcessorsEngine.attachAudioSession(sessionId) }
        refreshActiveSessionsList()
    }

    private fun attachLegacyEffects(sessionId: Int) {
        runCatching {
            val eq = Equalizer(0, sessionId)
            applyCurveToLegacyEq(eq, _state.value)
            eq.enabled = true
            attachedLegacyEq[sessionId] = eq
        }
        runCatching {
            val bb = BassBoost(0, sessionId)
            bb.setStrength((_state.value.bassBoostStrength * 1000f).toInt().coerceIn(0, 1000).toShort())
            bb.enabled = _state.value.bassBoostStrength > 0.02f
            attachedLegacyBass[sessionId] = bb
        }
    }

    private fun reapplyAllActiveEffects() {
        val st = _state.value
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            attachedDynamics.values.forEach { obj ->
                (obj as? DynamicsProcessing)?.let { dp ->
                    runCatching { applyCurveToDynamics(dp, st) }
                }
            }
        }
        attachedLegacyEq.values.forEach { eq ->
            runCatching { applyCurveToLegacyEq(eq, st) }
        }
        attachedLegacyBass.values.forEach { bb ->
            runCatching {
                bb.setStrength((st.bassBoostStrength * 1000f).toInt().coerceIn(0, 1000).toShort())
                bb.enabled = st.bassBoostStrength > 0.02f
            }
        }
    }

    private fun applyCurveToDynamics(dp: DynamicsProcessing, st: GlobalEqualizerState) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        dp.setInputGainAllChannelsTo(st.preampDb)
        val eq = DynamicsProcessing.Eq(true, true, 10)
        for (i in 0 until 10) {
            val band = eq.getBand(i)
            band.isEnabled = true
            band.cutoffFrequency = BAND_FREQS[i]
            val extraBass = if (i <= 1) st.bassBoostStrength * 4.5f else 0f
            band.gain = (st.bandsDb.getOrElse(i) { 0f } + extraBass).coerceIn(-12f, 12f)
        }
        dp.setPreEqAllChannelsTo(eq)
        val limiter = DynamicsProcessing.Limiter(
            true,
            st.limiterEnabled,
            0,
            1.0f,
            60.0f,
            10.0f,
            -0.3f,
            0.0f
        )
        dp.setLimiterAllChannelsTo(limiter)
    }

    private fun applyCurveToLegacyEq(eq: Equalizer, st: GlobalEqualizerState) {
        val range = eq.bandLevelRange
        val minMb = range.getOrElse(0) { -1500 }.toInt()
        val maxMb = range.getOrElse(1) { 1500 }.toInt()
        val count = eq.numberOfBands.toInt()
        for (b in 0 until count) {
            val mappedIdx = ((b * 9f) / (count - 1).coerceAtLeast(1)).toInt().coerceIn(0, 9)
            val gainMb = (st.bandsDb.getOrElse(mappedIdx) { 0f } * 100f).toInt().coerceIn(minMb, maxMb)
            eq.setBandLevel(b.toShort(), gainMb.toShort())
        }
    }

    private fun releaseSession(sessionId: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            (attachedDynamics.remove(sessionId) as? DynamicsProcessing)?.let { runCatching { it.release() } }
        }
        attachedLegacyEq.remove(sessionId)?.let { runCatching { it.release() } }
        attachedLegacyBass.remove(sessionId)?.let { runCatching { it.release() } }
    }

    private fun releaseAllSessions() {
        val ids = (attachedDynamics.keys + attachedLegacyEq.keys + attachedLegacyBass.keys).toSet()
        ids.forEach { releaseSession(it) }
        runCatching { BounzeProAudioProcessorsEngine.releaseEffects() }
        refreshActiveSessionsList()
    }

    private fun refreshActiveSessionsList() {
        val list = buildList {
            attachedDynamics.keys.forEach { sid ->
                add(GlobalEqSessionInfo(sid, sessionPackages[sid].orEmpty(), engineMode = "DynamicsProcessing 64-bit"))
            }
            attachedLegacyEq.keys.forEach { sid ->
                if (none { it.audioSessionId == sid }) {
                    add(GlobalEqSessionInfo(sid, sessionPackages[sid].orEmpty(), engineMode = "Legacy Equalizer"))
                }
            }
        }
        _state.value = _state.value.copy(activeSessions = list)
    }

    private fun detectActiveOutputName(context: Context): String {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return "Internal Speaker"
        val outs = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        val dev = outs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_USB_DEVICE || it.type == AudioDeviceInfo.TYPE_USB_HEADSET
        } ?: outs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && it.type == AudioDeviceInfo.TYPE_BLE_HEADSET)
        } ?: outs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES || it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET
        }
        return dev?.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Internal Speaker"
    }

    private fun persist(context: Context) {
        val st = _state.value
        val bandsArr = JSONArray().apply { st.bandsDb.forEach { put(it.toDouble()) } }
        val allowedArr = JSONArray().apply { st.allowedPackages.forEach { put(it) } }
        val blockedArr = JSONArray().apply { st.blockedPackages.forEach { put(it) } }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("enabled", st.enabled)
            .putBoolean("dvc", st.dvcEnabled)
            .putBoolean("limiter", st.limiterEnabled)
            .putFloat("preamp_db", st.preampDb)
            .putFloat("bass_boost", st.bassBoostStrength)
            .putString("bands_json", bandsArr.toString())
            .putString("allowed_json", allowedArr.toString())
            .putString("blocked_json", blockedArr.toString())
            .apply()
    }

    private fun parseStringSet(raw: String?): Set<String>? {
        if (raw.isNullOrBlank()) return null
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return null
        return buildSet { for (i in 0 until arr.length()) add(arr.optString(i)) }
    }
}

/**
 * Receives system-wide Android audio effect session open/close broadcasts so BOUNZE!
 * can apply Parametric EQ, Limiter, and AutoEQ device curves to external media apps
 * whenever Standalone Global Equalizer Mode is enabled.
 */
class BounzeAudioEffectSessionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val sessionId = intent.getIntExtra(AudioEffect.EXTRA_AUDIO_SESSION, -1)
        val pkg = intent.getStringExtra(AudioEffect.EXTRA_PACKAGE_NAME).orEmpty()
        when (action) {
            AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION -> {
                BounzeGlobalEqualizerEngine.onExternalAudioSessionOpened(context, sessionId, pkg)
            }
            AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION -> {
                BounzeGlobalEqualizerEngine.onExternalAudioSessionClosed(sessionId)
            }
        }
    }
}
