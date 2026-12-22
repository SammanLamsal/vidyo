package com.poggymane.vidyo.ui.browse

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.poggymane.vidyo.appContainer
import com.poggymane.vidyo.data.preferences.PreferencesRepository
import com.poggymane.vidyo.data.storage.DocumentTreeRepository
import com.poggymane.vidyo.data.storage.FolderLocation
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class BrowseUiState(
    /** Folders from a granted root down to the current folder; empty at the top level. */
    val path: List<FolderLocation> = emptyList(),
    val folders: List<FolderLocation> = emptyList(),
    val isLoading: Boolean = true,
) {
    val currentFolder: FolderLocation? get() = path.lastOrNull()
}

class BrowseViewModel(
    private val documentTreeRepository: DocumentTreeRepository,
    private val preferencesRepository: PreferencesRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(BrowseUiState())
    val uiState: StateFlow<BrowseUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        showPath(emptyList())
    }

    fun openSubfolder(folder: FolderLocation) {
        showPath(uiState.value.path + folder)
    }

    fun goUp() {
        showPath(uiState.value.path.dropLast(1))
    }

    fun addRoot(treeUri: Uri) {
        viewModelScope.launch {
            val added = documentTreeRepository.addRoot(treeUri)
            if (added) {
                reloadRootsIfShown()
            }
        }
    }

    fun removeRoot(root: FolderLocation) {
        viewModelScope.launch {
            preferencesRepository.clearLastOpenedFolderIn(root.treeUri)
            documentTreeRepository.removeRoot(root)
            reloadRootsIfShown()
        }
    }

    fun openCurrentFolder() {
        val folder = uiState.value.currentFolder ?: return
        viewModelScope.launch {
            preferencesRepository.setLastOpenedFolder(folder)
        }
    }

    private fun reloadRootsIfShown() {
        if (uiState.value.currentFolder == null) {
            showPath(emptyList())
        }
    }

    private fun showPath(path: List<FolderLocation>) {
        loadJob?.cancel()
        _uiState.value = BrowseUiState(path = path, isLoading = true)
        loadJob = viewModelScope.launch {
            val currentFolder = path.lastOrNull()
            val folders = if (currentFolder == null) {
                documentTreeRepository.rootFolders()
            } else {
                documentTreeRepository.listSubfolders(currentFolder)
            }
            _uiState.value = BrowseUiState(path = path, folders = folders, isLoading = false)
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                BrowseViewModel(container.documentTreeRepository, container.preferencesRepository)
            }
        }
    }
}
