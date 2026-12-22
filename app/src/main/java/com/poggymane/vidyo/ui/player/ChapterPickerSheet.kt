package com.poggymane.vidyo.ui.player

import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.poggymane.vidyo.R
import com.poggymane.vidyo.player.Chapter

/** Lists [chapters] with their start times. Picking one also closes the sheet. */
@Composable
fun ChapterPickerSheet(
    chapters: List<Chapter>,
    currentChapter: Chapter?,
    onChapterSelected: (Chapter) -> Unit,
    onDismiss: () -> Unit,
) {
    PickerSheet(
        title = stringResource(R.string.player_chapters),
        onDismiss = onDismiss,
        initialOptionIndex = chapters.indexOf(currentChapter).coerceAtLeast(0),
        opensFully = true,
    ) {
        items(chapters, key = { it.index }) { chapter ->
            PickerOption(
                label = chapterLabel(chapter),
                supportingText = formatPlaybackTime(chapter.startSeconds.toLong()),
                isSelected = chapter == currentChapter,
                onClick = {
                    onChapterSelected(chapter)
                    onDismiss()
                },
            )
        }
    }
}
