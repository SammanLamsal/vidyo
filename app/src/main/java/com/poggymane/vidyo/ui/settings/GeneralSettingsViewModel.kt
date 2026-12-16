package com.poggymane.vidyo.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.poggymane.vidyo.appContainer
import com.poggymane.vidyo.data.preferences.PreferencesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GeneralSettingsViewModel(private val preferencesRepository: PreferencesRepository) : ViewModel() {

    /** Null until the stored value has been read, so the slider doesn't jump from the default. */
    val watchedThresholdPercent: StateFlow<Int?> = preferencesRepository.watchedThresholdPercent
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setWatchedThresholdPercent(percent: Int) {
        viewModelScope.launch {
            preferencesRepository.setWatchedThresholdPercent(percent)
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                GeneralSettingsViewModel(appContainer().preferencesRepository)
            }
        }
    }
}
