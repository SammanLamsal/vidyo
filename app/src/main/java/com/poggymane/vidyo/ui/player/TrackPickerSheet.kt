package com.poggymane.vidyo.ui.player

import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.poggymane.vidyo.R
import com.poggymane.vidyo.player.Track

/**
 * Lets the user pick one of [tracks]. With [offOption], an extra "Off" entry selects null.
 * Picking an entry also closes the sheet.
 */
@Composable
fun TrackPickerSheet(
    title: String,
    tracks: List<Track>,
    selectedId: Int?,
    offOption: Boolean,
    onTrackSelected: (id: Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    val selectAndDismiss = { id: Int? ->
        onTrackSelected(id)
        onDismiss()
    }

    PickerSheet(title = title, onDismiss = onDismiss) {
        if (offOption) {
            item {
                PickerOption(
                    label = stringResource(R.string.player_subtitles_off),
                    isSelected = selectedId == null,
                    onClick = { selectAndDismiss(null) },
                )
            }
        }
        items(tracks, key = { it.id }) { track ->
            PickerOption(
                label = trackLabel(track),
                isSelected = track.id == selectedId,
                onClick = { selectAndDismiss(track.id) },
            )
        }
    }
}

@Composable
private fun trackLabel(track: Track): String {
    val title = track.title?.takeIf { it.isNotBlank() }
    val language = track.language?.takeIf { it.isNotBlank() }
    return when {
        title != null && language != null -> stringResource(R.string.player_track_title_language, title, language)
        title != null -> title
        language != null -> language
        else -> stringResource(R.string.player_track_number, track.id)
    }
}
