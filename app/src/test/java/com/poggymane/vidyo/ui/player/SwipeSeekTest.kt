package com.poggymane.vidyo.ui.player

import org.junit.Assert.assertEquals
import org.junit.Test

class SwipeSeekTest {

    @Test
    fun `no movement stays at the start`() {
        assertEquals(100L, swipeSeekTargetSeconds(startSeconds = 100, dragFraction = 0f, durationSeconds = 600.0, secondsPerScreenWidth = 150))
    }

    @Test
    fun `swiping right moves forward`() {
        assertEquals(175L, swipeSeekTargetSeconds(startSeconds = 100, dragFraction = 0.5f, durationSeconds = 600.0, secondsPerScreenWidth = 150))
    }

    @Test
    fun `swiping left moves backward`() {
        assertEquals(25L, swipeSeekTargetSeconds(startSeconds = 100, dragFraction = -0.5f, durationSeconds = 600.0, secondsPerScreenWidth = 150))
    }

    @Test
    fun `swiping past the start stops at zero`() {
        assertEquals(0L, swipeSeekTargetSeconds(startSeconds = 10, dragFraction = -1f, durationSeconds = 600.0, secondsPerScreenWidth = 150))
    }

    @Test
    fun `swiping past the end stops at the duration`() {
        assertEquals(600L, swipeSeekTargetSeconds(startSeconds = 590, dragFraction = 1f, durationSeconds = 600.5, secondsPerScreenWidth = 150))
    }

    @Test
    fun `offset is negative when the target is before the start`() {
        assertEquals(-15L, SwipeSeek(startSeconds = 100, targetSeconds = 85).offsetSeconds)
    }

    @Test
    fun `offset formats with its sign`() {
        assertEquals("+0:15", formatSeekOffset(15))
        assertEquals("-1:02", formatSeekOffset(-62))
    }
}
