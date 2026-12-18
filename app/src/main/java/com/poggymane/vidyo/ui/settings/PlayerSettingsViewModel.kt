package com.poggymane.vidyo.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.poggymane.vidyo.appContainer
import com.poggymane.vidyo.data.preferences.PlayerGestureSettings
import com.poggymane.vidyo.data.preferences.PreferencesRepository
import com.poggymane.vidyo.data.preferences.VerticalSwipeAction
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlayerSettingsViewModel(private val preferencesRepository: PreferencesRepository) : ViewModel() {

    /** Null until the stored values have been read, so the controls don't jump from the defaults. */
    val gestureSettings: StateFlow<PlayerGestureSettings?> = preferencesRepository.playerGestureSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setDoubleTapSeekSeconds(seconds: Int) {
        viewModelScope.launch {
            preferencesRepository.setDoubleTapSeekSeconds(seconds)
        }
    }

    fun setHoldToSpeedUpEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setHoldToSpeedUpEnabled(enabled)
        }
    }

    fun setHoldSpeed(speed: Float) {
        viewModelScope.launch {
            preferencesRepository.setHoldSpeed(speed)
        }
    }

    fun setSwipeToSeekEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setSwipeToSeekEnabled(enabled)
        }
    }

    fun setSwipeSeekSecondsPerScreenWidth(seconds: Int) {
        viewModelScope.launch {
            preferencesRepository.setSwipeSeekSecondsPerScreenWidth(seconds)
        }
    }

    fun setVerticalSwipeAction(action: VerticalSwipeAction) {
        viewModelScope.launch {
            preferencesRepository.setVerticalSwipeAction(action)
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                PlayerSettingsViewModel(appContainer().preferencesRepository)
            }
        }
    }
}
