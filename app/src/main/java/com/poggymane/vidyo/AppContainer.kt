package com.poggymane.vidyo

import android.content.Context
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import com.poggymane.vidyo.data.preferences.PreferencesRepository
import com.poggymane.vidyo.data.progress.PlaybackProgressRepository
import com.poggymane.vidyo.data.progress.VidyoDatabase
import com.poggymane.vidyo.data.storage.DocumentTreeRepository
import com.poggymane.vidyo.data.thumbnail.VideoThumbnailLoader

/** Creates and holds the app-wide singletons that ViewModels depend on. */
class AppContainer(context: Context) {

    private val database = VidyoDatabase.create(context)

    val documentTreeRepository = DocumentTreeRepository(context.contentResolver)
    val preferencesRepository = PreferencesRepository(context)
    val playbackProgressRepository = PlaybackProgressRepository(database.playbackProgressDao())
    val thumbnailLoader = VideoThumbnailLoader(context)
}

fun CreationExtras.appContainer(): AppContainer =
    (checkNotNull(this[APPLICATION_KEY]) as VidyoApplication).container
