package com.poggymane.vidyo.ui.recent

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.poggymane.vidyo.R
import com.poggymane.vidyo.data.storage.VideoFile
import com.poggymane.vidyo.data.thumbnail.VideoThumbnailLoader
import com.poggymane.vidyo.ui.components.EmptyMessage
import com.poggymane.vidyo.ui.components.LoadingIndicator

@Composable
fun RecentScreen(
    onVideoClick: (VideoFile) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RecentViewModel = viewModel(factory = RecentViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    when (val state = uiState) {
        RecentUiState.Loading -> LoadingIndicator(modifier = modifier)
        RecentUiState.NoFolderOpened ->
            EmptyMessage(text = stringResource(R.string.recent_no_folder), modifier = modifier)
        is RecentUiState.Loaded -> FolderVideos(
            state = state,
            thumbnailLoader = viewModel.thumbnailLoader,
            onVideoClick = onVideoClick,
            onToggleWatched = viewModel::toggleWatched,
            onMarkAllAboveWatched = viewModel::markAllAboveWatched,
            modifier = modifier,
        )
    }
}

@Composable
private fun FolderVideos(
    state: RecentUiState.Loaded,
    thumbnailLoader: VideoThumbnailLoader,
    onVideoClick: (VideoFile) -> Unit,
    onToggleWatched: (VideoItem) -> Unit,
    onMarkAllAboveWatched: (VideoItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Text(
            text = state.folderName,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        if (state.videos.isEmpty()) {
            EmptyMessage(text = stringResource(R.string.recent_no_videos))
        } else {
            LazyColumn(contentPadding = PaddingValues(bottom = 8.dp)) {
                itemsIndexed(state.videos, key = { _, item -> item.video.uri }) { index, item ->
                    VideoRow(
                        item = item,
                        hasVideosAbove = index > 0,
                        thumbnailLoader = thumbnailLoader,
                        onClick = { onVideoClick(item.video) },
                        onToggleWatched = { onToggleWatched(item) },
                        onMarkAllAboveWatched = { onMarkAllAboveWatched(item) },
                    )
                }
            }
        }
    }
}
