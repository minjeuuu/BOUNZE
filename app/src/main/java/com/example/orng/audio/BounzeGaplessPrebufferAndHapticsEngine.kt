package com.example.orng.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import kotlin.math.min
import kotlin.math.pow

/**
 * Gapless Lookahead Pre-Buffer Queue Director, ReplayGain / True-Peak Loudness Normalizer,
 * and 4-Tier Precision Tactile Haptic Engine.
 */
object BounzeGaplessPrebufferAndHapticsEngine {

    enum class HapticSensitivityTier(val id: String, val label: String, val amplitudeScale: Float) {
        OFF("off", "Off", 0f),
        SUBTLE("subtle", "Subtle Studio Click", 0.45f),
        BALANCED("balanced", "Balanced Mechanical", 0.78f),
        CRISP_HEAVY("crisp_heavy", "Heavy Vinyl & Detent", 1.0f),
    }

    enum class TactileEvent(val durationMs: Long, val baseAmplitude: Int) {
        WHEEL_TICK(8L, 75),
        BUTTON_PRESS(14L, 120),
        TONEARM_DROP(24L, 175),
        BEAT_DROP(32L, 210),
        CONFIRM_SUCCESS(28L, 190),
    }

    @Volatile
    var activeHapticTier: HapticSensitivityTier = HapticSensitivityTier.BALANCED

    fun performTactile(view: View?, context: Context?, event: TactileEvent) {
        val tier = activeHapticTier
        if (tier == HapticSensitivityTier.OFF) return
        if (view != null) {
            runCatching {
                val code = when (event) {
                    TactileEvent.WHEEL_TICK -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) HapticFeedbackConstants.TEXT_HANDLE_MOVE else HapticFeedbackConstants.CLOCK_TICK
                    TactileEvent.BUTTON_PRESS -> HapticFeedbackConstants.KEYBOARD_TAP
                    TactileEvent.CONFIRM_SUCCESS -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS
                    else -> HapticFeedbackConstants.LONG_PRESS
                }
                view.performHapticFeedback(code)
            }
            return
        }
        val ctx = context ?: return
        runCatching {
            val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return
            if (!vib.hasVibrator()) return
            val amp = (event.baseAmplitude * tier.amplitudeScale).toInt().coerceIn(1, 255)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(event.durationMs, amp))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(event.durationMs)
            }
        }
    }

    /**
     * Computes true-peak safe linear playback gain from ReplayGain dB + Preamp dB so quiet masters
     * stay warm and hot masters never digitally clip above -0.5 dBFS.
     */
    fun computeSafeLinearReplayGain(
        replayGainDb: Float,
        preampDb: Float,
        peakLinear: Float = 0.95f,
        preventClipping: Boolean = true,
    ): Float {
        val totalDb = (replayGainDb + preampDb).coerceIn(-18f, 12f)
        var gain = 10.0.pow(totalDb / 20.0).toFloat()
        if (preventClipping && peakLinear > 0.05f) {
            val maxSafeGain = 0.944f / peakLinear // -0.5 dBFS ceiling
            gain = min(gain, maxSafeGain)
        }
        return gain.coerceIn(0.05f, 3.0f)
    }

    /** Calculates optimal lookahead pre-buffer trigger timestamp (ms before track end) for gapless handoff. */
    fun computePrebufferTriggerMs(durationMs: Long, crossfadeSeconds: Float): Long {
        if (durationMs <= 12_000L) return (durationMs / 2L).coerceAtLeast(1_000L)
        val crossfadeMs = (crossfadeSeconds * 1000f).toLong().coerceIn(0L, 12_000L)
        val leadMs = (crossfadeMs + 8_500L).coerceAtMost(durationMs - 3_000L)
        return (durationMs - leadMs).coerceAtLeast(2_000L)
    }
}
