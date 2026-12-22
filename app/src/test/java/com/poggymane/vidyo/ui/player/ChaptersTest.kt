package com.poggymane.vidyo.ui.player

import com.poggymane.vidyo.player.Chapter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChaptersTest {

    private val opening = Chapter(index = 0, title = "Opening", startSeconds = 10.0)
    private val middle = Chapter(index = 1, title = "Middle", startSeconds = 90.5)
    private val ending = Chapter(index = 2, title = "Ending", startSeconds = 150.0)
    private val chapters = listOf(opening, middle, ending)

    @Test
    fun `no chapter before the first one starts`() {
        assertNull(chapterAt(chapters, positionSeconds = 9))
    }

    @Test
    fun `no chapter when the video has none`() {
        assertNull(chapterAt(emptyList(), positionSeconds = 9))
    }

    @Test
    fun `a chapter begins exactly at its start`() {
        assertEquals(opening, chapterAt(chapters, positionSeconds = 10))
    }

    @Test
    fun `a chapter lasts until the next one`() {
        assertEquals(opening, chapterAt(chapters, positionSeconds = 89))
    }

    @Test
    fun `a chapter with a fractional start begins at the whole second`() {
        assertEquals(middle, chapterAt(chapters, positionSeconds = 90))
    }

    @Test
    fun `the last chapter lasts until the end`() {
        assertEquals(ending, chapterAt(chapters, positionSeconds = 10_000))
    }

    @Test
    fun `gaps sit at each chapter start`() {
        assertEquals(listOf(0.05f, 0.4525f, 0.75f), chapterGapFractions(chapters, durationSeconds = 200.0))
    }

    @Test
    fun `no gap at the start of the video`() {
        val chapterAtZero = Chapter(index = 0, title = null, startSeconds = 0.0)
        assertEquals(listOf(0.5f), chapterGapFractions(listOf(chapterAtZero, opening), durationSeconds = 20.0))
    }

    @Test
    fun `no gap at or past the end of the video`() {
        assertEquals(listOf(0.1f), chapterGapFractions(listOf(opening, ending), durationSeconds = 100.0))
        assertEquals(emptyList<Float>(), chapterGapFractions(listOf(opening), durationSeconds = 10.0))
    }

    @Test
    fun `no gaps while the duration is unknown`() {
        assertEquals(emptyList<Float>(), chapterGapFractions(chapters, durationSeconds = 0.0))
    }
}
