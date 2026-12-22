package com.poggymane.vidyo.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.poggymane.vidyo.R
import com.poggymane.vidyo.player.Chapter

/** The chapter playing at [positionSeconds], or null before the first one starts. */
internal fun chapterAt(chapters: List<Chapter>, positionSeconds: Long): Chapter? {
    // The position has no fraction, so a chapter starting at 90.5s has to count as reached at 90s.
    // Otherwise jumping to it would show the previous chapter.
    return chapters.lastOrNull { chapter -> chapter.startSeconds.toLong() <= positionSeconds }
}

/** Where chapters split the seek bar, as fractions of its width. The bar's own ends are left out. */
internal fun chapterGapFractions(chapters: List<Chapter>, durationSeconds: Double): List<Float> {
    return chapters
        .filter { chapter -> chapter.startSeconds > 0 && chapter.startSeconds < durationSeconds }
        .map { chapter -> (chapter.startSeconds / durationSeconds).toFloat() }
}

@Composable
internal fun chapterLabel(chapter: Chapter): String =
    chapter.title ?: stringResource(R.string.player_chapter_number, chapter.index + 1)
