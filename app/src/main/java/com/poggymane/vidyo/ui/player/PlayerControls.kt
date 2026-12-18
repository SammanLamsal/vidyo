package com.poggymane.vidyo.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Audiotrack
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.poggymane.vidyo.R
import com.poggymane.vidyo.data.preferences.PlayerGestureSettings
import com.poggymane.vidyo.player.PlaybackState
import kotlinx.coroutines.delay

private enum class TrackKind { Audio, Subtitle }

@Composable
fun PlayerControls(
    state: PlaybackState,
    title: String,
    gestureSettings: PlayerGestureSettings,
    gestureState: PlayerGestureState,
    onNavigateBack: () -> Unit,
    onTogglePause: () -> Unit,
    onSeekTo: (seconds: Double) -> Unit,
    onSelectAudioTrack: (id: Int) -> Unit,
    onSelectSubtitleTrack: (id: Int?) -> Unit,
) {
    var controlsVisible by rememberSaveable { mutableStateOf(true) }
    var openTrackPicker by rememberSaveable { mutableStateOf<TrackKind?>(null) }
    // Bumped on every interaction so the hide timer starts over.
    var interactionCount by remember { mutableIntStateOf(0) }

    val isSwipeSeeking = gestureState.swipeSeek != null
    // The hold and volume/brightness indicators would sit on top of the controls.
    val gestureHidesControls = gestureState.activeHoldSpeed != null || gestureState.levelAdjustment != null

    LaunchedEffect(controlsVisible, state.isPaused, interactionCount, isSwipeSeeking) {
        if (controlsVisible && !state.isPaused && !isSwipeSeeking) {
            delay(CONTROLS_HIDE_DELAY_MS)
            controlsVisible = false
        }
    }
    LaunchedEffect(gestureHidesControls) {
        if (gestureHidesControls) controlsVisible = false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .playerGestures(
                settings = gestureSettings,
                gestureState = gestureState,
                systemGestureZones = WindowInsets.systemGestures,
                onTap = { controlsVisible = !controlsVisible },
            ),
    ) {
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            AnimatedVisibility(visible = controlsVisible, enter = fadeIn(), exit = fadeOut()) {
                ControlsOverlay(
                    state = state,
                    title = title,
                    onNavigateBack = onNavigateBack,
                    onTogglePause = onTogglePause,
                    swipeTargetSeconds = gestureState.swipeSeek?.targetSeconds,
                    onSeekTo = onSeekTo,
                    onOpenTrackPicker = { kind -> openTrackPicker = kind },
                    onInteraction = { interactionCount++ },
                )
            }
            GestureIndicators(gestureState, controlsVisible = controlsVisible)
        }
    }

    when (openTrackPicker) {
        TrackKind.Audio -> TrackPickerSheet(
            title = stringResource(R.string.player_audio_track),
            tracks = state.audioTracks,
            selectedId = state.selectedAudioId,
            offOption = false,
            onTrackSelected = { id -> id?.let(onSelectAudioTrack) },
            onDismiss = { openTrackPicker = null },
        )
        TrackKind.Subtitle -> TrackPickerSheet(
            title = stringResource(R.string.player_subtitles),
            tracks = state.subtitleTracks,
            selectedId = state.selectedSubtitleId,
            offOption = true,
            onTrackSelected = onSelectSubtitleTrack,
            onDismiss = { openTrackPicker = null },
        )
        null -> Unit
    }
}

@Composable
private fun ControlsOverlay(
    state: PlaybackState,
    title: String,
    onNavigateBack: () -> Unit,
    onTogglePause: () -> Unit,
    swipeTargetSeconds: Long?,
    onSeekTo: (seconds: Double) -> Unit,
    onOpenTrackPicker: (TrackKind) -> Unit,
    onInteraction: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = SCRIM_ALPHA))
            .windowInsetsPadding(WindowInsets.displayCutout),
    ) {
        TopBar(
            title = title,
            showAudioButton = state.audioTracks.isNotEmpty(),
            showSubtitleButton = state.subtitleTracks.isNotEmpty(),
            onNavigateBack = onNavigateBack,
            onOpenTrackPicker = onOpenTrackPicker,
            modifier = Modifier.align(Alignment.TopCenter),
        )
        PlayPauseButton(
            isPaused = state.isPaused,
            onClick = {
                onTogglePause()
                onInteraction()
            },
            modifier = Modifier.align(Alignment.Center),
        )
        SeekBar(
            positionSeconds = state.positionSeconds,
            durationSeconds = state.durationSeconds,
            swipeTargetSeconds = swipeTargetSeconds,
            onSeekTo = onSeekTo,
            onDrag = onInteraction,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun TopBar(
    title: String,
    showAudioButton: Boolean,
    showSubtitleButton: Boolean,
    onNavigateBack: () -> Unit,
    onOpenTrackPicker: (TrackKind) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(8.dp),
    ) {
        IconButton(onClick = onNavigateBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = stringResource(R.string.navigate_back),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (showAudioButton) {
            IconButton(onClick = { onOpenTrackPicker(TrackKind.Audio) }) {
                Icon(
                    imageVector = Icons.Outlined.Audiotrack,
                    contentDescription = stringResource(R.string.player_audio_track),
                )
            }
        }
        if (showSubtitleButton) {
            IconButton(onClick = { onOpenTrackPicker(TrackKind.Subtitle) }) {
                Icon(
                    imageVector = Icons.Outlined.Subtitles,
                    contentDescription = stringResource(R.string.player_subtitles),
                )
            }
        }
    }
}

@Composable
private fun PlayPauseButton(isPaused: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = onClick, modifier = modifier.size(72.dp)) {
        Icon(
            imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
            contentDescription = stringResource(if (isPaused) R.string.player_play else R.string.player_pause),
            modifier = Modifier.size(56.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SeekBar(
    positionSeconds: Long,
    durationSeconds: Double,
    swipeTargetSeconds: Long?,
    onSeekTo: (seconds: Double) -> Unit,
    onDrag: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // While dragging, the thumb follows the finger; the seek happens once it is released.
    var draggedSeconds by remember { mutableStateOf<Float?>(null) }
    val hasDuration = durationSeconds > 0
    // A swipe on the video moves the thumb straight away, before mpv reports the new position.
    val shownSeconds = draggedSeconds ?: (swipeTargetSeconds ?: positionSeconds).toFloat()

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(text = formatPlaybackTime(shownSeconds.toLong()), style = MaterialTheme.typography.labelMedium)
        Slider(
            value = shownSeconds,
            onValueChange = { seconds ->
                draggedSeconds = seconds
                onDrag()
            },
            onValueChangeFinished = {
                draggedSeconds?.let { onSeekTo(it.toDouble()) }
                draggedSeconds = null
            },
            valueRange = 0f..durationSeconds.toFloat().coerceAtLeast(1f),
            enabled = hasDuration,
            thumb = { SeekBarThumb() },
            track = { sliderState -> SeekBarTrack(sliderState, enabled = hasDuration) },
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
        )
        Text(
            text = if (hasDuration) formatPlaybackTime(durationSeconds.toLong()) else "",
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

/** A round thumb, quieter than Material 3's tall bar, in a lighter shade than the played part of the track. */
@Composable
private fun SeekBarThumb() {
    val color = lerp(MaterialTheme.colorScheme.primary, Color.White, SEEK_BAR_THUMB_LIGHTEN_FRACTION)
    Box(
        modifier = Modifier
            // The slider stretches its thumb slot to its own default track height; requiredSize keeps
            // the dot round and centered in that slot instead of pinned to its top.
            .requiredSize(SEEK_BAR_THUMB_SIZE)
            .background(color, CircleShape),
    )
}

/** A thin track in a darker shade of the theme color, without Material 3's gaps around the thumb or end dot. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SeekBarTrack(sliderState: SliderState, enabled: Boolean) {
    val playedColor = lerp(MaterialTheme.colorScheme.primary, Color.Black, SEEK_BAR_PLAYED_DARKEN_FRACTION)
    SliderDefaults.Track(
        sliderState = sliderState,
        enabled = enabled,
        colors = SliderDefaults.colors(
            activeTrackColor = playedColor,
            inactiveTrackColor = Color.White.copy(alpha = SEEK_BAR_UNPLAYED_ALPHA),
        ),
        drawStopIndicator = null,
        thumbTrackGapSize = 0.dp,
        modifier = Modifier.height(SEEK_BAR_TRACK_HEIGHT),
    )
}

private const val CONTROLS_HIDE_DELAY_MS = 3_000L
private const val SCRIM_ALPHA = 0.4f
private val SEEK_BAR_THUMB_SIZE = 14.dp
private val SEEK_BAR_TRACK_HEIGHT = 4.dp
private const val SEEK_BAR_THUMB_LIGHTEN_FRACTION = 0.4f
private const val SEEK_BAR_PLAYED_DARKEN_FRACTION = 0.3f
private const val SEEK_BAR_UNPLAYED_ALPHA = 0.3f
