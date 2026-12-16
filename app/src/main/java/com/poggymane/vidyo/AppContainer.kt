package com.poggymane.vidyo

import android.content.Context
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import com.poggymane.vidyo.data.preferences.PreferencesRepository
import com.poggymane.vidyo.data.progress.PlaybackProgressRepository
import com.poggymane.vidyo.data.progress.VidyoDatabase
import com.poggymane.vidyo.data.storage.DocumentTreeRepository
import com.poggymane.vidyo.data.thumbnail.VideoThumbnailLoader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Creates and holds the app-wide singletons that ViewModels depend on. */
class AppContainer(context: Context) {

    private val database = VidyoDatabase.create(context)

    val documentTreeRepository = DocumentTreeRepository(context.contentResolver)
    val preferencesRepository = PreferencesRepository(context)
    val playbackProgressRepository = PlaybackProgressRepository(database.playbackProgressDao())
    val thumbnailLoader = VideoThumbnailLoader(context)

    /** For work that must finish even if the screen that started it goes away. */
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
}

fun CreationExtras.appContainer(): AppContainer =
    (checkNotNull(this[APPLICATION_KEY]) as VidyoApplication).container
