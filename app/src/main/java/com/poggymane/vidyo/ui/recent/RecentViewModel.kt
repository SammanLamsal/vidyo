package com.poggymane.vidyo.ui.recent

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.poggymane.vidyo.appContainer
import com.poggymane.vidyo.data.preferences.PreferencesRepository
import com.poggymane.vidyo.data.progress.PlaybackProgressRepository
import com.poggymane.vidyo.data.progress.WatchStatus
import com.poggymane.vidyo.data.progress.watchStatusOf
import com.poggymane.vidyo.data.storage.DocumentTreeRepository
import com.poggymane.vidyo.data.storage.FolderLocation
import com.poggymane.vidyo.data.storage.VideoFile
import com.poggymane.vidyo.data.thumbnail.VideoThumbnailLoader
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class VideoItem(val video: VideoFile, val watchStatus: WatchStatus)

sealed interface RecentUiState {
    data object Loading : RecentUiState
    data object NoFolderOpened : RecentUiState
    data class Loaded(val folderName: String, val videos: List<VideoItem>) : RecentUiState
}

class RecentViewModel(
    documentTreeRepository: DocumentTreeRepository,
    preferencesRepository: PreferencesRepository,
    private val playbackProgressRepository: PlaybackProgressRepository,
    val thumbnailLoader: VideoThumbnailLoader,
) : ViewModel() {

    private val lastFolderContents = preferencesRepository.lastOpenedFolder
        .distinctUntilChanged()
        .map { folder ->
            folder?.let { FolderContents(it, documentTreeRepository.listVideos(it)) }
        }

    val uiState: StateFlow<RecentUiState> = combine(
        lastFolderContents,
        playbackProgressRepository.observeProgressByUri(),
        preferencesRepository.watchedThresholdPercent,
    ) { folderContents, progressByUri, watchedThresholdPercent ->
        if (folderContents == null) {
            RecentUiState.NoFolderOpened
        } else {
            val videos = folderContents.videos.map { video ->
                VideoItem(video, watchStatusOf(progressByUri[video.uri], watchedThresholdPercent))
            }
            RecentUiState.Loaded(folderContents.folder.displayName, videos)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RecentUiState.Loading)

    fun toggleWatched(item: VideoItem) {
        val uri = item.video.uri
        viewModelScope.launch {
            if (item.watchStatus == WatchStatus.Watched) {
                playbackProgressRepository.markUnwatched(uri)
            } else {
                playbackProgressRepository.markWatched(listOf(uri))
            }
        }
    }

    fun markAllAboveWatched(item: VideoItem) {
        val state = uiState.value as? RecentUiState.Loaded ?: return
        val urisAbove = state.videos.map { it.video.uri }.takeWhile { it != item.video.uri }
        viewModelScope.launch {
            playbackProgressRepository.markWatched(urisAbove)
        }
    }

    private data class FolderContents(val folder: FolderLocation, val videos: List<VideoFile>)

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                RecentViewModel(
                    container.documentTreeRepository,
                    container.preferencesRepository,
                    container.playbackProgressRepository,
                    container.thumbnailLoader,
                )
            }
        }
    }
}
