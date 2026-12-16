package com.poggymane.vidyo.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.poggymane.vidyo.R
import com.poggymane.vidyo.player.Track

/**
 * Lets the user pick one of [tracks]. With [offOption], an extra "Off" entry selects null.
 * Picking an entry also closes the sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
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

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        LazyColumn {
            if (offOption) {
                item {
                    TrackOption(
                        label = stringResource(R.string.player_subtitles_off),
                        isSelected = selectedId == null,
                        onClick = { selectAndDismiss(null) },
                    )
                }
            }
            items(tracks, key = { it.id }) { track ->
                TrackOption(
                    label = trackLabel(track),
                    isSelected = track.id == selectedId,
                    onClick = { selectAndDismiss(track.id) },
                )
            }
        }
    }
}

@Composable
private fun TrackOption(label: String, isSelected: Boolean, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(label) },
        trailingContent = {
            if (isSelected) {
                Icon(Icons.Filled.Check, contentDescription = null)
            }
        },
        modifier = Modifier.clickable(onClick = onClick),
    )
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
