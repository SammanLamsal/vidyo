package com.poggymane.vidyo.ui.player

import android.content.Context
import android.media.AudioManager
import kotlin.math.roundToInt

/** The system media volume, the same one the volume keys change. */
class SystemVolume(context: Context) : AdjustableLevel {

    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val maxIndex = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)

    override fun currentFraction(): Float =
        audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxIndex

    override fun setFraction(fraction: Float) {
        val index = (fraction * maxIndex).roundToInt().coerceIn(0, maxIndex)
        // No flags, so the system volume panel stays hidden behind the player's own indicator.
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, index, 0)
    }
}
