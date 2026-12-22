package com.poggymane.vidyo.ui.player

import android.view.Surface
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.poggymane.vidyo.appContainer
import com.poggymane.vidyo.data.preferences.PlayerGestureSettings
import com.poggymane.vidyo.data.preferences.PreferencesRepository
import com.poggymane.vidyo.data.progress.PlaybackProgressRepository
import com.poggymane.vidyo.data.progress.resumePositionMs
import com.poggymane.vidyo.player.MpvPlayer
import com.poggymane.vidyo.player.PlaybackState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Owns the mpv player, so playback survives configuration changes while the screen is shown. */
class PlayerViewModel(
    private val videoUri: String,
    private val player: MpvPlayer,
    private val playbackProgressRepository: PlaybackProgressRepository,
    private val preferencesRepository: PreferencesRepository,
    private val applicationScope: CoroutineScope,
) : ViewModel() {

    val playbackState: StateFlow<PlaybackState> = player.state

    val gestureSettings: StateFlow<PlayerGestureSettings> = preferencesRepository.playerGestureSettings
        .stateIn(viewModelScope, SharingStarted.Eagerly, PlayerGestureSettings())

    private val _playbackSpeed = MutableStateFlow(NORMAL_PLAYBACK_SPEED)

    /** The speed the user picked, which holding the screen overrides only until it is released. */
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    init {
        player.initialize()
        viewModelScope.launch {
            player.play(videoUri, startSeconds = startPositionMs() / 1000.0)
        }
    }

    fun attachSurface(surface: Surface) = player.attachSurface(surface)

    fun setSurfaceSize(width: Int, height: Int) = player.setSurfaceSize(width, height)

    fun detachSurface() = player.detachSurface()

    fun togglePause() = player.togglePause()

    fun seekTo(seconds: Double) = player.seekTo(seconds)

    fun seekToKeyframe(seconds: Double) = player.seekToKeyframe(seconds)

    fun seekBy(seconds: Double) = player.seekBy(seconds)

    fun cyclePlaybackSpeed() {
        val nextSpeed = nextPlaybackSpeed(_playbackSpeed.value)
        _playbackSpeed.value = nextSpeed
        player.setSpeed(nextSpeed.toDouble())
    }

    fun startSpeedUp() = player.setSpeed(gestureSettings.value.holdSpeed.toDouble())

    fun stopSpeedUp() = player.setSpeed(_playbackSpeed.value.toDouble())

    fun selectAudioTrack(id: Int) = player.selectAudioTrack(id)

    fun selectSubtitleTrack(id: Int?) = player.selectSubtitleTrack(id)

    fun pauseAndSaveProgress() {
        player.pause()
        // Nothing to save if the file never loaded.
        val durationMs = player.durationMs() ?: return
        val positionMs = player.positionMs() ?: return
        // The screen may be closing, which cancels viewModelScope before the write finishes.
        applicationScope.launch {
            playbackProgressRepository.save(videoUri, positionMs, durationMs)
        }
    }

    override fun onCleared() {
        player.release()
    }

    private suspend fun startPositionMs(): Long {
        val savedProgress = playbackProgressRepository.progressFor(videoUri)
        val watchedThresholdPercent = preferencesRepository.watchedThresholdPercent.first()
        return resumePositionMs(savedProgress, watchedThresholdPercent)
    }

    companion object {
        fun factory(videoUri: String): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                PlayerViewModel(
                    videoUri,
                    MpvPlayer(checkNotNull(this[APPLICATION_KEY])),
                    container.playbackProgressRepository,
                    container.preferencesRepository,
                    container.applicationScope,
                )
            }
        }
    }
}
