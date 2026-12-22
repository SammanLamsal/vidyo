package com.poggymane.vidyo.ui.player

internal const val NORMAL_PLAYBACK_SPEED = 1f

private const val MIN_PLAYBACK_SPEED = 0.25f
private const val MAX_PLAYBACK_SPEED = 2f
private const val PLAYBACK_SPEED_STEP = 0.25f

/** The speed one step above [currentSpeed], starting over from the slowest after the fastest. */
internal fun nextPlaybackSpeed(currentSpeed: Float): Float =
    if (currentSpeed >= MAX_PLAYBACK_SPEED) MIN_PLAYBACK_SPEED else currentSpeed + PLAYBACK_SPEED_STEP
