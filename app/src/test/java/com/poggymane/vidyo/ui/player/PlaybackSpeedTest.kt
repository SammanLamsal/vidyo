package com.poggymane.vidyo.ui.player

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackSpeedTest {

    @Test
    fun `the first step from normal speed is faster`() {
        assertEquals(1.25f, nextPlaybackSpeed(NORMAL_PLAYBACK_SPEED))
    }

    @Test
    fun `the slowest speed follows the fastest`() {
        assertEquals(0.25f, nextPlaybackSpeed(2f))
    }

    @Test
    fun `stepping through every speed returns to normal`() {
        val speeds = generateSequence(NORMAL_PLAYBACK_SPEED, ::nextPlaybackSpeed).take(9).toList()
        assertEquals(listOf(1f, 1.25f, 1.5f, 1.75f, 2f, 0.25f, 0.5f, 0.75f, 1f), speeds)
    }
}
