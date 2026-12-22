package com.poggymane.vidyo.data.progress

import org.junit.Assert.assertEquals
import org.junit.Test

class WatchStatusTest {

    private fun progress(positionMs: Long, durationMs: Long = 1_000) =
        PlaybackProgress(uri = "content://video", positionMs = positionMs, durationMs = durationMs)

    @Test
    fun `no saved progress is unwatched`() {
        assertEquals(WatchStatus.Unwatched, watchStatusOf(null, watchedThresholdPercent = 95))
    }

    @Test
    fun `progress at the very start is unwatched`() {
        assertEquals(WatchStatus.Unwatched, watchStatusOf(progress(0), watchedThresholdPercent = 95))
    }

    @Test
    fun `unknown duration is unwatched`() {
        val status = watchStatusOf(progress(positionMs = 500, durationMs = 0), watchedThresholdPercent = 95)
        assertEquals(WatchStatus.Unwatched, status)
    }

    @Test
    fun `halfway through reports half remaining`() {
        assertEquals(WatchStatus.InProgress(50), watchStatusOf(progress(500), watchedThresholdPercent = 95))
    }

    @Test
    fun `reaching the threshold is watched`() {
        assertEquals(WatchStatus.Watched, watchStatusOf(progress(950), watchedThresholdPercent = 95))
    }

    @Test
    fun `just below the threshold is still in progress`() {
        assertEquals(WatchStatus.InProgress(6), watchStatusOf(progress(949), watchedThresholdPercent = 95))
    }

    @Test
    fun `custom threshold is respected`() {
        assertEquals(WatchStatus.Watched, watchStatusOf(progress(800), watchedThresholdPercent = 80))
    }

    @Test
    fun `remaining percent rounds up so it never reads zero`() {
        assertEquals(WatchStatus.InProgress(1), watchStatusOf(progress(999), watchedThresholdPercent = 100))
    }

    @Test
    fun `no saved progress resumes from the beginning`() {
        assertEquals(0L, resumePositionMs(null, watchedThresholdPercent = 95))
    }

    @Test
    fun `in-progress video resumes at its saved position`() {
        assertEquals(500L, resumePositionMs(progress(500), watchedThresholdPercent = 95))
    }

    @Test
    fun `video marked as watched is watched at any threshold`() {
        assertEquals(WatchStatus.Watched, watchStatusOf(finishedProgress("video"), watchedThresholdPercent = 100))
    }

    @Test
    fun `video marked as watched restarts from the beginning`() {
        assertEquals(0L, resumePositionMs(finishedProgress("video"), watchedThresholdPercent = 100))
    }

    @Test
    fun `watched video restarts from the beginning`() {
        assertEquals(0L, resumePositionMs(progress(950), watchedThresholdPercent = 95))
    }

    @Test
    fun `unknown duration restarts from the beginning`() {
        assertEquals(0L, resumePositionMs(progress(positionMs = 500, durationMs = 0), watchedThresholdPercent = 95))
    }
}
