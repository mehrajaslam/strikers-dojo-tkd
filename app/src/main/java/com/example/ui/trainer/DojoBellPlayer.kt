package com.example.ui.trainer

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import com.example.R

/**
 * Offline round bell, 10-second wooden clapper warning, and countdown cue player
 * backed by Android MediaPlayer for sparring and heavy bag training rounds.
 */
class DojoBellPlayer(context: Context) {

    private val appContext = context.applicationContext
    private var activePlayer: MediaPlayer? = null
    @Volatile private var released = false

    fun playRoundStartBell(enabled: Boolean) {
        if (!enabled || released) return
        playRawResource(R.raw.bell_round_start, volume = 1.0f)
    }

    fun playRoundEndTripleBell(enabled: Boolean) {
        if (!enabled || released) return
        playRawResource(R.raw.bell_round_end, volume = 1.0f)
    }

    fun playTenSecondClapper(enabled: Boolean) {
        if (!enabled || released) return
        playRawResource(R.raw.clack_ten_seconds, volume = 0.95f)
    }

    fun playCountdownBeep(enabled: Boolean, finalSecond: Boolean = false) {
        if (!enabled || released) return
        playRawResource(R.raw.beep_countdown, volume = if (finalSecond) 1.0f else 0.78f)
    }

    private fun playRawResource(rawResId: Int, volume: Float) {
        releaseActivePlayer()
        runCatching {
            val afd = appContext.resources.openRawResourceFd(rawResId) ?: return
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                setVolume(volume, volume)
                setOnCompletionListener { mp ->
                    if (activePlayer === mp) {
                        activePlayer = null
                    }
                    safeRelease(mp)
                }
                setOnErrorListener { mp, what, extra ->
                    Log.w(TAG, "MediaPlayer error what=$what extra=$extra")
                    if (activePlayer === mp) {
                        activePlayer = null
                    }
                    safeRelease(mp)
                    true
                }
                prepare()
                start()
            }
            activePlayer = player
        }.onFailure { err ->
            Log.w(TAG, "Unable to play bell asset: ${err.message}")
        }
    }

    private fun releaseActivePlayer() {
        val current = activePlayer
        activePlayer = null
        if (current != null) {
            safeRelease(current)
        }
    }

    private fun safeRelease(mp: MediaPlayer) {
        runCatching {
            if (mp.isPlaying) {
                mp.stop()
            }
        }
        runCatching { mp.reset() }
        runCatching { mp.release() }
    }

    fun release() {
        released = true
        releaseActivePlayer()
    }

    private companion object {
        const val TAG = "DojoBellPlayer"
    }
}
