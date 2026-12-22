package com.poggymane.vidyo.ui.browse

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.poggymane.vidyo.R
import com.poggymane.vidyo.data.storage.FolderLocation
import com.poggymane.vidyo.ui.components.EmptyMessage
import com.poggymane.vidyo.ui.components.LoadingIndicator
import com.poggymane.vidyo.ui.components.LongPressMenuBox
import com.poggymane.vidyo.ui.components.LongPressMenuItem

@Composable
fun BrowseScreen(
    onFolderOpened: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BrowseViewModel = viewModel(factory = BrowseViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pickFolder = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        treeUri?.let(viewModel::addRoot)
    }

    BackHandler(enabled = uiState.currentFolder != null, onBack = viewModel::goUp)

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (uiState.currentFolder != null) {
                FolderPathHeader(path = uiState.path, onGoUp = viewModel::goUp)
            }
            FolderList(
                uiState = uiState,
                onFolderClick = viewModel::openSubfolder,
                onRemoveRoot = viewModel::removeRoot,
                modifier = Modifier.weight(1f),
            )
        }

        val fabModifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(16.dp)
        if (uiState.currentFolder == null) {
            ExtendedFloatingActionButton(
                onClick = { pickFolder.launch(null) },
                icon = { Icon(Icons.Outlined.CreateNewFolder, contentDescription = null) },
                text = { Text(stringResource(R.string.add_folder)) },
                modifier = fabModifier,
            )
        } else {
            ExtendedFloatingActionButton(
                onClick = {
                    viewModel.openCurrentFolder()
                    onFolderOpened()
                },
                icon = { Icon(Icons.Outlined.PlayArrow, contentDescription = null) },
                text = { Text(stringResource(R.string.open_this_folder)) },
                modifier = fabModifier,
            )
        }
    }
}

@Composable
private fun FolderPathHeader(path: List<FolderLocation>, onGoUp: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = 16.dp),
    ) {
        IconButton(onClick = onGoUp) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = stringResource(R.string.navigate_back),
            )
        }
        Text(
            text = path.joinToString(separator = " / ") { it.displayName },
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.StartEllipsis,
        )
    }
}

@Composable
private fun FolderList(
    uiState: BrowseUiState,
    onFolderClick: (FolderLocation) -> Unit,
    onRemoveRoot: (FolderLocation) -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        uiState.isLoading -> LoadingIndicator(modifier = modifier)
        uiState.folders.isEmpty() -> {
            val messageRes = if (uiState.currentFolder == null) {
                R.string.browse_empty_roots
            } else {
                R.string.browse_empty_folder
            }
            EmptyMessage(text = stringResource(messageRes), modifier = modifier)
        }
        else -> LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = FAB_CLEARANCE),
        ) {
            items(uiState.folders, key = { it.treeUri + it.documentId }) { folder ->
                if (uiState.currentFolder == null) {
                    RootFolderRow(
                        folder = folder,
                        onClick = { onFolderClick(folder) },
                        onRemove = { onRemoveRoot(folder) },
                    )
                } else {
                    FolderRow(folder = folder, modifier = Modifier.clickable { onFolderClick(folder) })
                }
            }
        }
    }
}

@Composable
private fun RootFolderRow(folder: FolderLocation, onClick: () -> Unit, onRemove: () -> Unit) {
    LongPressMenuBox(
        onClick = onClick,
        menuItems = listOf(LongPressMenuItem(stringResource(R.string.remove_folder), onRemove)),
    ) {
        FolderRow(folder = folder)
    }
}

@Composable
private fun FolderRow(folder: FolderLocation, modifier: Modifier = Modifier) {
    ListItem(
        headlineContent = { Text(folder.displayName) },
        leadingContent = { Icon(Icons.Outlined.Folder, contentDescription = null) },
        modifier = modifier,
    )
}

private val FAB_CLEARANCE = 88.dp
