package com.example.ui.trainer

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.speech.tts.TextToSpeech
import android.util.Log
import com.example.data.AnimationTechnique
import java.util.Locale

class DojoAudioCoach(context: Context) {

    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var toneGenerator: ToneGenerator? = null

    init {
        try {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val result = tts?.setLanguage(Locale.US)
                    isTtsReady = result != TextToSpeech.LANG_MISSING_DATA &&
                        result != TextToSpeech.LANG_NOT_SUPPORTED
                    tts?.setSpeechRate(1.0f)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "TextToSpeech unavailable: ${e.message}")
        }

        try {
            toneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, 65)
        } catch (e: Exception) {
            Log.w(TAG, "ToneGenerator unavailable: ${e.message}")
        }
    }

    fun speakCue(text: String, enabled: Boolean, speechRate: Float = 1.0f) {
        if (!enabled || !isTtsReady || text.isBlank()) return
        try {
            tts?.setSpeechRate(speechRate.coerceIn(0.8f, 1.3f))
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "dojo_cue_${System.currentTimeMillis()}")
        } catch (e: Exception) {
            Log.w(TAG, "TTS speak failed: ${e.message}")
        }
    }

    /**
     * Speaks movement-phase voice coaching synchronized with the 3D athlete animation.
     * Phase codes: 0=GUARD, 1=PIVOT, 2=CHAMBER, 3=IMPACT, 4=RETRACT, 5=RETURN
     */
    fun speakMovementPhase(
        phaseCode: Int,
        technique: AnimationTechnique,
        tempoMs: Int,
        enabled: Boolean,
        detailedMode: Boolean,
    ) {
        if (!enabled || !isTtsReady) return
        // In Fast tempo (1200ms) only call out the impact strike word to keep cadence crisp.
        if (!detailedMode && tempoMs <= 1300 && phaseCode != 3) return

        val cue = when {
            detailedMode -> detailedCueFor(phaseCode, technique)
            tempoMs >= 2400 -> guidedSlowCueFor(phaseCode, technique)
            else -> crispTempoCueFor(phaseCode, technique)
        } ?: return

        val rate = when {
            detailedMode -> 0.96f
            tempoMs >= 2400 -> 1.04f
            else -> 1.18f
        }
        speakCue(cue, enabled = true, speechRate = rate)
    }

    fun playRepChime(enabled: Boolean, isComplete: Boolean = false) {
        if (!enabled) return
        try {
            val tone = if (isComplete) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_BEEP
            val duration = if (isComplete) 180 else 75
            toneGenerator?.startTone(tone, duration)
        } catch (e: Exception) {
            Log.w(TAG, "Tone failed: ${e.message}")
        }
    }

    fun release() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        try {
            toneGenerator?.release()
        } catch (_: Exception) {
        }
        tts = null
        toneGenerator = null
    }

    private fun crispTempoCueFor(phaseCode: Int, technique: AnimationTechnique): String? =
        when (phaseCode) {
            1 -> "Pivot!"
            2 -> "Chamber!"
            3 -> when (technique) {
                AnimationTechnique.BACK_KICK -> "Heel thrust!"
                AnimationTechnique.SIDE_KICK -> "Blade kick!"
                AnimationTechnique.ROUNDHOUSE_KICK -> "Whip snap!"
                AnimationTechnique.FRONT_KICK -> "Snap!"
                AnimationTechnique.AXE_KICK -> "Heel drop!"
                AnimationTechnique.CRESCENT_KICK -> "Sweep!"
                AnimationTechnique.STRAIGHT_PUNCH -> "Punch!"
                AnimationTechnique.HOOK_PUNCH -> "Hook!"
                AnimationTechnique.KNIFE_HAND_STRIKE -> "Strike!"
                AnimationTechnique.LOW_BLOCK -> "Low block!"
                AnimationTechnique.HIGH_BLOCK -> "High block!"
                AnimationTechnique.MIDDLE_BLOCK -> "Middle block!"
                AnimationTechnique.GUARD_BOUNCE, AnimationTechnique.SPLIT_STRETCH -> null
            }
            4 -> "Back!"
            else -> null
        }

    private fun guidedSlowCueFor(phaseCode: Int, technique: AnimationTechnique): String? =
        when (phaseCode) {
            0 -> "Guard ready."
            1 -> when (technique) {
                AnimationTechnique.BACK_KICK -> "Pivot and look over your shoulder."
                AnimationTechnique.SIDE_KICK -> "Pivot your standing foot."
                AnimationTechnique.ROUNDHOUSE_KICK -> "Turn your hips over."
                else -> "Load your stance."
            }
            2 -> when (technique) {
                AnimationTechnique.BACK_KICK,
                AnimationTechnique.SIDE_KICK,
                AnimationTechnique.FRONT_KICK,
                AnimationTechnique.ROUNDHOUSE_KICK -> "Chamber your knee tight."
                AnimationTechnique.AXE_KICK -> "Raise leg high."
                else -> "Chamber arm tight."
            }
            3 -> when (technique) {
                AnimationTechnique.BACK_KICK -> "Thrust your heel straight back!"
                AnimationTechnique.SIDE_KICK -> "Push straight out with your foot blade!"
                AnimationTechnique.ROUNDHOUSE_KICK -> "Snap your instep across!"
                AnimationTechnique.FRONT_KICK -> "Snap the ball of your foot!"
                AnimationTechnique.AXE_KICK -> "Drop your heel straight down!"
                AnimationTechnique.CRESCENT_KICK -> "Sweep cleanly across!"
                AnimationTechnique.STRAIGHT_PUNCH -> "Drive your knuckles straight!"
                AnimationTechnique.HOOK_PUNCH -> "Rotate hips and hook!"
                AnimationTechnique.KNIFE_HAND_STRIKE -> "Slice forward with knife edge!"
                AnimationTechnique.LOW_BLOCK -> "Sweep forearm low and firm!"
                AnimationTechnique.HIGH_BLOCK -> "Shield high above forehead!"
                AnimationTechnique.MIDDLE_BLOCK -> "Block sharp across your chest!"
                else -> null
            }
            4 -> "Re-chamber cleanly."
            5 -> "Back to guard."
            else -> null
        }

    private fun detailedCueFor(phaseCode: Int, technique: AnimationTechnique): String? =
        when (phaseCode) {
            0 -> "Step one, Guard. Stand balanced, knees soft, both fists up protecting your chin and ribs."
            1 -> when (technique) {
                AnimationTechnique.BACK_KICK -> "Step two, Pivot and Spot. Turn your back toward the target, pivot your standing foot, and look straight over your shoulder."
                AnimationTechnique.SIDE_KICK -> "Step two, Pivot. Rotate your standing foot away from the target to open your hips safely."
                AnimationTechnique.ROUNDHOUSE_KICK -> "Step two, Hip Turn. Pivot on the ball of your standing foot and rotate your hips sideways."
                AnimationTechnique.AXE_KICK -> "Step two, Rise High. Keep your chest upright and lift your kicking leg straight past head height."
                else -> "Step two, Load. Shift weight smoothly and load power in your hips and shoulders."
            }
            2 -> when (technique) {
                AnimationTechnique.BACK_KICK -> "Step three, Chamber. Pull your kicking knee tight beside your standing leg with the heel drawn back."
                AnimationTechnique.SIDE_KICK -> "Step three, Chamber. Fold your knee horizontally to your chest with the foot blade facing the target."
                AnimationTechnique.ROUNDHOUSE_KICK -> "Step three, Chamber. Tuck your heel close to your hip while pointing your knee at the target."
                AnimationTechnique.FRONT_KICK -> "Step three, Knee Lift. Drive your knee straight up above waist level and pull toes back."
                else -> "Step three, Chamber. Pull your striking limb tightly into ready position."
            }
            3 -> when (technique) {
                AnimationTechnique.BACK_KICK -> "Step four, Impact! Thrust your heel straight backward along the centerline and lean forward for balance."
                AnimationTechnique.SIDE_KICK -> "Step four, Impact! Drive the outer edge and heel straight out sideways into the target pad."
                AnimationTechnique.ROUNDHOUSE_KICK -> "Step four, Impact! Snap your lower leg across fast and strike firmly with the top instep."
                AnimationTechnique.FRONT_KICK -> "Step four, Impact! Snap forward sharply with the ball of your foot. Keep your guard up."
                AnimationTechnique.AXE_KICK -> "Step four, Impact! Chop your heel straight down with strong core tension."
                AnimationTechnique.CRESCENT_KICK -> "Step four, Impact! Sweep the inner edge of your foot across the target arc."
                AnimationTechnique.STRAIGHT_PUNCH -> "Step four, Impact! Extend straight along the centerline and pull your opposite fist back to your hip."
                AnimationTechnique.HOOK_PUNCH -> "Step four, Impact! Drive across with your elbow bent at ninety degrees."
                AnimationTechnique.KNIFE_HAND_STRIKE -> "Step four, Impact! Strike cleanly with the outer knife edge of your open hand."
                AnimationTechnique.LOW_BLOCK -> "Step four, Block! Drive your forearm firmly down across your front knee."
                AnimationTechnique.HIGH_BLOCK -> "Step four, Block! Shield upward one fist space above your forehead."
                AnimationTechnique.MIDDLE_BLOCK -> "Step four, Block! Sweep your forearm across the center of your chest."
                else -> null
            }
            4 -> "Step five, Re-chamber. Pull the kicking leg or arm back fast along the exact same line so you stay balanced."
            5 -> "Step six, Return to Guard. Plant softly on the mat, reset your fists high, and prepare for the next rep."
            else -> null
        }

    companion object {
        const val PHASE_GUARD = 0
        const val PHASE_PIVOT = 1
        const val PHASE_CHAMBER = 2
        const val PHASE_IMPACT = 3
        const val PHASE_RETRACT = 4
        const val PHASE_RETURN = 5
        private const val TAG = "DojoAudioCoach"
    }
}
