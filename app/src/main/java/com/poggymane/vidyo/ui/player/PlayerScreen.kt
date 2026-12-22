package com.poggymane.vidyo.ui.player

import android.content.pm.ActivityInfo
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun PlayerScreen(
    videoUri: String,
    videoTitle: String,
    onNavigateBack: () -> Unit,
    viewModel: PlayerViewModel = viewModel(factory = PlayerViewModel.factory(videoUri)),
) {
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val playbackSpeed by viewModel.playbackSpeed.collectAsStateWithLifecycle()
    val gestureSettings by viewModel.gestureSettings.collectAsStateWithLifecycle()
    val gestureState = rememberPlayerGestureState(viewModel)

    val leavePlayer = {
        viewModel.pauseAndSaveProgress()
        onNavigateBack()
    }
    // Handling back here replaces the predictive-back preview, which shrinks the screen while the
    // video keeps playing, with an immediate stop and exit.
    BackHandler(onBack = leavePlayer)

    LandscapeFullScreenEffect()
    // Covers leaving the player, switching apps and turning the screen off.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        viewModel.pauseAndSaveProgress()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        VideoSurface(
            viewModel = viewModel,
            keepScreenOn = !playbackState.isPaused,
            modifier = Modifier.fillMaxSize(),
        )
        PlayerControls(
            state = playbackState,
            title = videoTitle,
            playbackSpeed = playbackSpeed,
            gestureSettings = gestureSettings,
            gestureState = gestureState,
            onNavigateBack = leavePlayer,
            onTogglePause = viewModel::togglePause,
            onSeekTo = viewModel::seekTo,
            onSelectAudioTrack = viewModel::selectAudioTrack,
            onSelectSubtitleTrack = viewModel::selectSubtitleTrack,
            onCyclePlaybackSpeed = viewModel::cyclePlaybackSpeed,
        )
    }
}

@Composable
private fun VideoSurface(
    viewModel: PlayerViewModel,
    keepScreenOn: Boolean,
    modifier: Modifier = Modifier,
) {
    val surfaceCallback = remember(viewModel) {
        object : SurfaceHolder.Callback {
            override fun surfaceCreated(holder: SurfaceHolder) = viewModel.attachSurface(holder.surface)

            override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) =
                viewModel.setSurfaceSize(width, height)

            override fun surfaceDestroyed(holder: SurfaceHolder) = viewModel.detachSurface()
        }
    }
    AndroidView(
        factory = { context -> SurfaceView(context).apply { holder.addCallback(surfaceCallback) } },
        update = { surfaceView -> surfaceView.keepScreenOn = keepScreenOn },
        modifier = modifier,
    )
}

/** Turns the screen sideways and hides the system bars while the player is shown. */
@Composable
private fun LandscapeFullScreenEffect() {
    val activity = LocalActivity.current ?: return
    DisposableEffect(activity) {
        val window = activity.window
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        val previousOrientation = activity.requestedOrientation

        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController.hide(WindowInsetsCompat.Type.systemBars())

        onDispose {
            activity.requestedOrientation = previousOrientation
            insetsController.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}
