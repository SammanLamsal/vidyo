package com.poggymane.vidyo.ui.player

import android.provider.Settings
import android.view.Window
import android.view.WindowManager

/** Screen brightness for one window only, so it doesn't change the system setting. */
class WindowBrightness(private val window: Window) : AdjustableLevel {

    override fun currentFraction(): Float {
        val windowBrightness = window.attributes.screenBrightness
        return if (windowBrightness >= 0) windowBrightness else systemBrightnessFraction()
    }

    override fun setFraction(fraction: Float) {
        // Zero turns the backlight fully off on some devices.
        updateScreenBrightness(fraction.coerceIn(MIN_BRIGHTNESS, 1f))
    }

    /** Hands brightness back to the system. */
    fun reset() = updateScreenBrightness(WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE)

    private fun updateScreenBrightness(brightness: Float) {
        window.attributes = window.attributes.apply { screenBrightness = brightness }
    }

    // Only a starting point for the swipe: with adaptive brightness on, the stored value may not match the screen.
    private fun systemBrightnessFraction(): Float =
        try {
            Settings.System.getInt(window.context.contentResolver, Settings.System.SCREEN_BRIGHTNESS) /
                MAX_SYSTEM_BRIGHTNESS
        } catch (_: Settings.SettingNotFoundException) {
            DEFAULT_BRIGHTNESS
        }

    private companion object {
        const val MIN_BRIGHTNESS = 0.01f
        const val MAX_SYSTEM_BRIGHTNESS = 255f
        const val DEFAULT_BRIGHTNESS = 0.5f
    }
}
