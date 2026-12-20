package com.example.ui.trainer

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.data.ExerciseCategory

class DojoHaptics(context: Context) {

    private val appContext = context.applicationContext
    private val vibrator: Vibrator? = resolveVibrator(appContext)
    private var lastImpactElapsedMs: Long = 0L
    private var lastCadenceElapsedMs: Long = 0L

    fun isAvailable(): Boolean = runCatching { vibrator?.hasVibrator() == true }.getOrDefault(false)

    fun triggerImpact(category: ExerciseCategory, enabled: Boolean) {
        if (!enabled) return
        val vib = vibrator ?: return
        if (!isAvailable()) return

        val now = SystemClock.elapsedRealtime()
        if (now - lastImpactElapsedMs < MIN_IMPACT_INTERVAL_MS) return
        lastImpactElapsedMs = now

        when (category) {
            ExerciseCategory.KICKS -> playHeavyKickImpact(vib)
            ExerciseCategory.PUNCHES, ExerciseCategory.STRIKES -> playSharpStrikeImpact(vib)
            ExerciseCategory.BLOCKS -> playBlockImpact(vib)
            ExerciseCategory.STANCES, ExerciseCategory.STRETCH -> return
        }
    }

    /**
     * Crisp pulse on every rep increment. Every 5th or final rep emits a distinct
     * double-pulse milestone cue so athletes can track pacing eyes-free.
     */
    fun triggerRepTick(enabled: Boolean, isMilestone: Boolean = false) {
        if (!enabled) return
        val vib = vibrator ?: return
        if (!isAvailable()) return

        val now = SystemClock.elapsedRealtime()
        if (now - lastCadenceElapsedMs < MIN_CADENCE_INTERVAL_MS) return
        lastCadenceElapsedMs = now

        runCatching {
            if (isMilestone) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                    vib.areAllPrimitivesSupported(
                        VibrationEffect.Composition.PRIMITIVE_CLICK,
                        VibrationEffect.Composition.PRIMITIVE_CLICK,
                    )
                ) {
                    val effect = VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.85f)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1.0f, 65)
                        .compose()
                    vib.vibrate(effect)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val timings = longArrayOf(0L, 28L, 55L, 42L)
                    if (vib.hasAmplitudeControl()) {
                        vib.vibrate(VibrationEffect.createWaveform(timings, intArrayOf(0, 190, 0, 255), -1))
                    } else {
                        vib.vibrate(VibrationEffect.createWaveform(timings, -1))
                    }
                } else {
                    @Suppress("DEPRECATION")
                    vib.vibrate(longArrayOf(0L, 28L, 55L, 42L), -1)
                }
            } else {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                    vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK)
                ) {
                    val effect = VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.8f)
                        .compose()
                    vib.vibrate(effect)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val amp = if (vib.hasAmplitudeControl()) 175 else VibrationEffect.DEFAULT_AMPLITUDE
                    vib.vibrate(VibrationEffect.createOneShot(22L, amp))
                } else {
                    @Suppress("DEPRECATION")
                    vib.vibrate(22L)
                }
            }
        }
    }

    /**
     * Escalating countdown cues for the final 3-2-1 seconds or 10-second sparring warning.
     */
    fun triggerCountdownCue(secondsLeft: Int, enabled: Boolean) {
        if (!enabled) return
        val vib = vibrator ?: return
        if (!isAvailable()) return

        runCatching {
            if (secondsLeft == 10) {
                // Distinct urgent double-warning pulse at 10 seconds remaining
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val timings = longArrayOf(0L, 45L, 70L, 45L)
                    if (vib.hasAmplitudeControl()) {
                        vib.vibrate(VibrationEffect.createWaveform(timings, intArrayOf(0, 210, 0, 235), -1))
                    } else {
                        vib.vibrate(VibrationEffect.createWaveform(timings, -1))
                    }
                } else {
                    @Suppress("DEPRECATION")
                    vib.vibrate(longArrayOf(0L, 45L, 70L, 45L), -1)
                }
            } else if (secondsLeft in 1..3) {
                val intensity = when (secondsLeft) {
                    3 -> 0.65f
                    2 -> 0.82f
                    else -> 1.0f
                }
                val amp = (intensity * 255).toInt().coerceIn(120, 255)
                val dur = when (secondsLeft) {
                    3 -> 28L
                    2 -> 38L
                    else -> 56L
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                    vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK)
                ) {
                    val effect = VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, intensity)
                        .compose()
                    vib.vibrate(effect)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val resolvedAmp = if (vib.hasAmplitudeControl()) amp else VibrationEffect.DEFAULT_AMPLITUDE
                    vib.vibrate(VibrationEffect.createOneShot(dur, resolvedAmp))
                } else {
                    @Suppress("DEPRECATION")
                    vib.vibrate(dur)
                }
            }
        }
    }

    /**
     * Distinct interval transition feedback:
     * - Starting active round / next exercise: rising double burst ("GO / SIJAK!")
     * - Entering rest / recovery interval: single calming longer pulse ("REST")
     */
    fun triggerIntervalTransition(isStartingActive: Boolean, enabled: Boolean) {
        if (!enabled) return
        val vib = vibrator ?: return
        if (!isAvailable()) return

        runCatching {
            if (isStartingActive) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                    vib.areAllPrimitivesSupported(
                        VibrationEffect.Composition.PRIMITIVE_QUICK_RISE,
                        VibrationEffect.Composition.PRIMITIVE_THUD,
                    )
                ) {
                    val effect = VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.85f)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 1.0f, 75)
                        .compose()
                    vib.vibrate(effect)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val timings = longArrayOf(0L, 48L, 65L, 110L)
                    if (vib.hasAmplitudeControl()) {
                        vib.vibrate(VibrationEffect.createWaveform(timings, intArrayOf(0, 185, 0, 255), -1))
                    } else {
                        vib.vibrate(VibrationEffect.createWaveform(timings, -1))
                    }
                } else {
                    @Suppress("DEPRECATION")
                    vib.vibrate(longArrayOf(0L, 48L, 65L, 110L), -1)
                }
            } else {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                    vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_QUICK_FALL)
                ) {
                    val effect = VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_FALL, 0.78f)
                        .compose()
                    vib.vibrate(effect)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val amp = if (vib.hasAmplitudeControl()) 155 else VibrationEffect.DEFAULT_AMPLITUDE
                    vib.vibrate(VibrationEffect.createOneShot(95L, amp))
                } else {
                    @Suppress("DEPRECATION")
                    vib.vibrate(95L)
                }
            }
        }
    }

    /**
     * Strong triple horn-buzz pattern marking round end, match finish, or workout complete.
     */
    fun triggerRoundComplete(enabled: Boolean) {
        if (!enabled) return
        val vib = vibrator ?: return
        if (!isAvailable()) return

        runCatching {
            val timings = longArrayOf(0L, 95L, 65L, 95L, 65L, 160L)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (vib.hasAmplitudeControl()) {
                    val amps = intArrayOf(0, 235, 0, 245, 0, 255)
                    vib.vibrate(VibrationEffect.createWaveform(timings, amps, -1))
                } else {
                    vib.vibrate(VibrationEffect.createWaveform(timings, -1))
                }
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(timings, -1)
            }
        }
    }

    private fun playHeavyKickImpact(vib: Vibrator) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                vib.areAllPrimitivesSupported(
                    VibrationEffect.Composition.PRIMITIVE_THUD,
                    VibrationEffect.Composition.PRIMITIVE_QUICK_FALL,
                )
            ) {
                val effect = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 1.0f)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_FALL, 0.72f, 28)
                    .compose()
                vib.vibrate(effect)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0L, 48L, 26L, 28L)
                if (vib.hasAmplitudeControl()) {
                    val amplitudes = intArrayOf(0, 255, 0, 150)
                    vib.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
                } else {
                    vib.vibrate(VibrationEffect.createWaveform(timings, -1))
                }
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(60L)
            }
        }
    }

    private fun playSharpStrikeImpact(vib: Vibrator) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK)
            ) {
                val effect = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.92f)
                    .compose()
                vib.vibrate(effect)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amp = if (vib.hasAmplitudeControl()) 220 else VibrationEffect.DEFAULT_AMPLITUDE
                vib.vibrate(VibrationEffect.createOneShot(34L, amp))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(34L)
            }
        }
    }

    private fun playBlockImpact(vib: Vibrator) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK)
            ) {
                val effect = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.75f)
                    .compose()
                vib.vibrate(effect)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amp = if (vib.hasAmplitudeControl()) 150 else VibrationEffect.DEFAULT_AMPLITUDE
                vib.vibrate(VibrationEffect.createOneShot(22L, amp))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(22L)
            }
        }
    }

    fun cancel() {
        runCatching { vibrator?.cancel() }
    }

    private companion object {
        const val MIN_IMPACT_INTERVAL_MS = 320L
        const val MIN_CADENCE_INTERVAL_MS = 180L

        fun resolveVibrator(context: Context): Vibrator? =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
    }
}
