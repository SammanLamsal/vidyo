package com.poggymane.vidyo.ui.home

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.poggymane.vidyo.data.storage.VideoFile
import com.poggymane.vidyo.ui.browse.BrowseScreen
import com.poggymane.vidyo.ui.recent.RecentScreen

@Composable
fun HomeScreen(onOpenSettings: () -> Unit, onPlayVideo: (VideoFile) -> Unit) {
    var selectedTab by rememberSaveable { mutableStateOf(HomeTab.Recent) }
    // Keeps each tab's scroll position while the other tab is shown.
    val tabStateHolder = rememberSaveableStateHolder()

    Scaffold(
        topBar = { VidyoTopBar(onOpenSettings = onOpenSettings) },
        bottomBar = {
            VidyoBottomBar(selectedTab = selectedTab, onTabSelected = { selectedTab = it })
        },
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding)
        tabStateHolder.SaveableStateProvider(selectedTab) {
            when (selectedTab) {
                HomeTab.Browse -> BrowseScreen(
                    onFolderOpened = { selectedTab = HomeTab.Recent },
                    modifier = contentModifier,
                )
                HomeTab.Recent -> RecentScreen(onVideoClick = onPlayVideo, modifier = contentModifier)
            }
        }
    }
}
