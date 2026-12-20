package com.example.ui.trainer

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.speech.tts.TextToSpeech
import android.util.Log
import com.example.data.AnimationTechnique
import java.util.Locale
import java.util.Random
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Low-latency offline Taekwondo dojo sound effects & energetic Ki-Hap shout engine.
 * Synthesizes authentic kicking-pad thwacks, mitt pops, dobok forearm block snaps,
 * and air-whoosh transients via PCM AudioTrack, paired with a dedicated TTS channel
 * for spirited Ki-Hap shouts that never interrupt voice coaching narration.
 */
class DojoSfxEngine(context: Context) {

    private val appContext = context.applicationContext
    private val executor = Executors.newSingleThreadExecutor()
    private var shoutTts: TextToSpeech? = null
    @Volatile private var shoutTtsReady = false
    @Volatile private var lastShoutTimeMs = 0L
    @Volatile private var released = false
    private var shoutCounter = 0

    // Pre-synthesized 16-bit mono PCM buffers (22.05 kHz, tiny footprint ~48 KB total)
    private val powerKickPcm: ShortArray
    private val snapKickPcm: ShortArray
    private val strikePopPcm: ShortArray
    private val blockSnapPcm: ShortArray

    init {
        val rng = Random(42L)
        powerKickPcm = buildKickPadSample(durationMs = 260, baseFreq = 185.0, endFreq = 44.0, slapGain = 0.85, boomGain = 0.95, whooshMs = 38, rng = rng)
        snapKickPcm = buildKickPadSample(durationMs = 195, baseFreq = 165.0, endFreq = 58.0, slapGain = 0.90, boomGain = 0.72, whooshMs = 26, rng = rng)
        strikePopPcm = buildKickPadSample(durationMs = 135, baseFreq = 240.0, endFreq = 86.0, slapGain = 0.95, boomGain = 0.56, whooshMs = 16, rng = rng)
        blockSnapPcm = buildBlockSnapSample(durationMs = 150, rng = rng)

        try {
            shoutTts = TextToSpeech(appContext) { status ->
                if (!released && status == TextToSpeech.SUCCESS) {
                    val res = shoutTts?.setLanguage(Locale.US)
                    shoutTtsReady = res != TextToSpeech.LANG_MISSING_DATA &&
                        res != TextToSpeech.LANG_NOT_SUPPORTED
                    shoutTts?.setPitch(1.18f)
                    shoutTts?.setSpeechRate(1.32f)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Ki-hap TTS unavailable: ${e.message}")
        }
    }

    /**
     * Triggers an authentic target-impact dojo sound effect and optional energetic Ki-Hap shout
     * synchronized with the 3D WebGL athlete's strike rising edge.
     */
    fun triggerTargetImpact(
        technique: AnimationTechnique,
        sfxEnabled: Boolean,
        kiHapEnabled: Boolean,
    ) {
        if (released) return
        if (technique == AnimationTechnique.GUARD_BOUNCE || technique == AnimationTechnique.SPLIT_STRETCH) return

        if (sfxEnabled) {
            val buffer = when (technique) {
                AnimationTechnique.BACK_KICK,
                AnimationTechnique.SIDE_KICK,
                AnimationTechnique.AXE_KICK -> powerKickPcm
                AnimationTechnique.FRONT_KICK,
                AnimationTechnique.ROUNDHOUSE_KICK,
                AnimationTechnique.CRESCENT_KICK -> snapKickPcm
                AnimationTechnique.STRAIGHT_PUNCH,
                AnimationTechnique.HOOK_PUNCH,
                AnimationTechnique.KNIFE_HAND_STRIKE -> strikePopPcm
                AnimationTechnique.LOW_BLOCK,
                AnimationTechnique.HIGH_BLOCK,
                AnimationTechnique.MIDDLE_BLOCK -> blockSnapPcm
                AnimationTechnique.GUARD_BOUNCE,
                AnimationTechnique.SPLIT_STRETCH -> return
            }
            executor.execute { playPcm(buffer) }
        }

        if (kiHapEnabled && shoutTtsReady) {
            val now = System.currentTimeMillis()
            val isPowerKick = technique in POWER_KICK_TECHS
            val minCooldownMs = if (isPowerKick) 1350L else 2100L
            if (now - lastShoutTimeMs >= minCooldownMs) {
                lastShoutTimeMs = now
                val shout = if (isPowerKick) {
                    POWER_KIHAPS[shoutCounter++ % POWER_KIHAPS.size]
                } else {
                    CRISP_KIHAPS[shoutCounter++ % CRISP_KIHAPS.size]
                }
                try {
                    val pitchJitter = if (shoutCounter % 2 == 0) 1.22f else 1.14f
                    shoutTts?.setPitch(pitchJitter)
                    shoutTts?.setSpeechRate(if (isPowerKick) 1.28f else 1.38f)
                    shoutTts?.speak(shout, TextToSpeech.QUEUE_FLUSH, null, "kihap_$now")
                } catch (e: Exception) {
                    Log.w(TAG, "Ki-hap shout failed: ${e.message}")
                }
            }
        }
    }

    fun release() {
        released = true
        try {
            shoutTts?.stop()
            shoutTts?.shutdown()
        } catch (_: Exception) {
        }
        shoutTts = null
        executor.shutdownNow()
    }

    private fun playPcm(samples: ShortArray) {
        if (released) return
        var track: AudioTrack? = null
        try {
            val byteSize = samples.size * 2
            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            )
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val format = AudioFormat.Builder()
                .setSampleRate(SAMPLE_RATE)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .build()
            track = AudioTrack.Builder()
                .setAudioAttributes(attrs)
                .setAudioFormat(format)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(max(byteSize, minBuf))
                .build()

            track.write(samples, 0, samples.size)
            track.play()
            val playDurationMs = ((samples.size * 1000L) / SAMPLE_RATE) + 35L
            Thread.sleep(playDurationMs)
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
        } catch (e: Exception) {
            Log.w(TAG, "SFX playback error: ${e.message}")
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun buildKickPadSample(
        durationMs: Int,
        baseFreq: Double,
        endFreq: Double,
        slapGain: Double,
        boomGain: Double,
        whooshMs: Int,
        rng: Random,
    ): ShortArray {
        val total = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(total)
        val whooshSamples = (SAMPLE_RATE * whooshMs) / 1000
        var phase = 0.0
        var prevNoise = 0.0

        for (i in 0 until total) {
            val tSec = i.toDouble() / SAMPLE_RATE
            val progress = i.toDouble() / total

            // Subtle rising air-cut whoosh right before leather impact
            val whoosh = if (i < whooshSamples) {
                val wEnv = sin((i.toDouble() / whooshSamples) * PI) * 0.24
                val white = rng.nextDouble() * 2.0 - 1.0
                prevNoise = prevNoise * 0.65 + white * 0.35
                prevNoise * wEnv
            } else 0.0

            val hitIdx = (i - whooshSamples).coerceAtLeast(0)
            val hitT = hitIdx.toDouble() / SAMPLE_RATE

            // Deep taut leather kicking-pad body boom
            val pitch = endFreq + (baseFreq - endFreq) * exp(-hitT * 28.0)
            phase += (2.0 * PI * pitch) / SAMPLE_RATE
            val bodyEnv = exp(-hitT * (14.5 + progress * 8.0))
            val boom = sin(phase) * bodyEnv * boomGain

            // Crisp leather crack / high-mid transient slap
            val white = rng.nextDouble() * 2.0 - 1.0
            val hpNoise = white - prevNoise * 0.52
            prevNoise = white
            val slapEnv = exp(-hitT * 62.0)
            val slap = hpNoise * slapEnv * slapGain

            // Soft saturation limiter for punchy loudness without harsh clipping
            val mixed = (whoosh + boom + slap) * 0.85
            val limited = mixed / (1.0 + kotlin.math.abs(mixed) * 0.35)
            val clamped = max(-1.0, min(1.0, limited))
            out[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun buildBlockSnapSample(durationMs: Int, rng: Random): ShortArray {
        val total = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(total)
        var phase = 0.0
        var lp = 0.0

        for (i in 0 until total) {
            val tSec = i.toDouble() / SAMPLE_RATE
            // Crisp dobok cloth whip + sharp forearm snap
            val white = rng.nextDouble() * 2.0 - 1.0
            lp = lp * 0.58 + white * 0.42
            val cloth = (white - lp * 0.4) * exp(-tSec * 24.0) * 0.72

            phase += (2.0 * PI * (310.0 - 140.0 * min(1.0, tSec * 12.0))) / SAMPLE_RATE
            val snap = sin(phase) * exp(-tSec * 48.0) * 0.55

            val mixed = max(-1.0, min(1.0, (cloth + snap) * 0.88))
            out[i] = (mixed * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private companion object {
        const val TAG = "DojoSfxEngine"
        const val SAMPLE_RATE = 22050
        val POWER_KIHAPS = arrayOf("Ki-hap!", "Hyaa!", "Yah!", "Aish!")
        val CRISP_KIHAPS = arrayOf("Yah!", "Hup!", "Tae!", "Ki-hap!")
        val POWER_KICK_TECHS = setOf(
            AnimationTechnique.BACK_KICK,
            AnimationTechnique.SIDE_KICK,
            AnimationTechnique.AXE_KICK,
            AnimationTechnique.ROUNDHOUSE_KICK,
            AnimationTechnique.FRONT_KICK,
            AnimationTechnique.CRESCENT_KICK,
        )
    }
}
