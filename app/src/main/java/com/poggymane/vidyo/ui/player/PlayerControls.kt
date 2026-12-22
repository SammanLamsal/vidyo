package com.poggymane.vidyo.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.poggymane.vidyo.R
import com.poggymane.vidyo.data.preferences.PlayerGestureSettings
import com.poggymane.vidyo.player.Chapter
import com.poggymane.vidyo.player.PlaybackState
import kotlinx.coroutines.delay

private enum class PlayerSheet { Audio, Subtitle, Chapters }

@Composable
fun PlayerControls(
    state: PlaybackState,
    title: String,
    playbackSpeed: Float,
    gestureSettings: PlayerGestureSettings,
    gestureState: PlayerGestureState,
    onNavigateBack: () -> Unit,
    onTogglePause: () -> Unit,
    onSeekTo: (seconds: Double) -> Unit,
    onSelectAudioTrack: (id: Int) -> Unit,
    onSelectSubtitleTrack: (id: Int?) -> Unit,
    onCyclePlaybackSpeed: () -> Unit,
) {
    var controlsVisible by rememberSaveable { mutableStateOf(true) }
    var openSheet by rememberSaveable { mutableStateOf<PlayerSheet?>(null) }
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
                    playbackSpeed = playbackSpeed,
                    onNavigateBack = onNavigateBack,
                    onTogglePause = onTogglePause,
                    onCyclePlaybackSpeed = onCyclePlaybackSpeed,
                    swipeTargetSeconds = gestureState.swipeSeek?.targetSeconds,
                    onSeekTo = onSeekTo,
                    onOpenSheet = { sheet -> openSheet = sheet },
                    onInteraction = { interactionCount++ },
                )
            }
            GestureIndicators(gestureState, controlsVisible = controlsVisible)
        }
    }

    when (openSheet) {
        PlayerSheet.Audio -> TrackPickerSheet(
            title = stringResource(R.string.player_audio_track),
            tracks = state.audioTracks,
            selectedId = state.selectedAudioId,
            offOption = false,
            onTrackSelected = { id -> id?.let(onSelectAudioTrack) },
            onDismiss = { openSheet = null },
        )
        PlayerSheet.Subtitle -> TrackPickerSheet(
            title = stringResource(R.string.player_subtitles),
            tracks = state.subtitleTracks,
            selectedId = state.selectedSubtitleId,
            offOption = true,
            onTrackSelected = onSelectSubtitleTrack,
            onDismiss = { openSheet = null },
        )
        PlayerSheet.Chapters -> ChapterPickerSheet(
            chapters = state.chapters,
            currentChapter = chapterAt(state.chapters, state.positionSeconds),
            onChapterSelected = { chapter -> onSeekTo(chapter.startSeconds) },
            onDismiss = { openSheet = null },
        )
        null -> Unit
    }
}

@Composable
private fun ControlsOverlay(
    state: PlaybackState,
    title: String,
    playbackSpeed: Float,
    onNavigateBack: () -> Unit,
    onTogglePause: () -> Unit,
    onCyclePlaybackSpeed: () -> Unit,
    swipeTargetSeconds: Long?,
    onSeekTo: (seconds: Double) -> Unit,
    onOpenSheet: (PlayerSheet) -> Unit,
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
            playbackSpeed = playbackSpeed,
            onNavigateBack = onNavigateBack,
            onOpenSheet = onOpenSheet,
            onCyclePlaybackSpeed = {
                onCyclePlaybackSpeed()
                onInteraction()
            },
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
            chapters = state.chapters,
            swipeTargetSeconds = swipeTargetSeconds,
            onSeekTo = onSeekTo,
            onDrag = onInteraction,
            onOpenChapters = { onOpenSheet(PlayerSheet.Chapters) },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun TopBar(
    title: String,
    showAudioButton: Boolean,
    showSubtitleButton: Boolean,
    playbackSpeed: Float,
    onNavigateBack: () -> Unit,
    onOpenSheet: (PlayerSheet) -> Unit,
    onCyclePlaybackSpeed: () -> Unit,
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
            IconButton(onClick = { onOpenSheet(PlayerSheet.Audio) }) {
                Icon(
                    imageVector = Icons.Outlined.Audiotrack,
                    contentDescription = stringResource(R.string.player_audio_track),
                )
            }
        }
        if (showSubtitleButton) {
            IconButton(onClick = { onOpenSheet(PlayerSheet.Subtitle) }) {
                Icon(
                    imageVector = Icons.Outlined.Subtitles,
                    contentDescription = stringResource(R.string.player_subtitles),
                )
            }
        }
        PlaybackSpeedButton(speed = playbackSpeed, onClick = onCyclePlaybackSpeed)
    }
}

@Composable
private fun PlaybackSpeedButton(speed: Float, onClick: () -> Unit) {
    val speedText = formatSpeed(speed)
    val description = stringResource(R.string.player_playback_speed, speedText)
    TextButton(
        onClick = onClick,
        colors = ButtonDefaults.textButtonColors(contentColor = LocalContentColor.current),
        // Without padding, every speed fits the button's minimum width, so the top bar doesn't shift between them.
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier.semantics { contentDescription = description },
    ) {
        Text(text = speedText, style = MaterialTheme.typography.labelLarge)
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
    chapters: List<Chapter>,
    swipeTargetSeconds: Long?,
    onSeekTo: (seconds: Double) -> Unit,
    onDrag: () -> Unit,
    onOpenChapters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // While dragging, the thumb follows the finger; the seek happens once it is released.
    var draggedSeconds by remember { mutableStateOf<Float?>(null) }
    val hasDuration = durationSeconds > 0
    // A swipe on the video moves the thumb straight away, before mpv reports the new position.
    val shownSeconds = draggedSeconds ?: (swipeTargetSeconds ?: positionSeconds).toFloat()

    val currentChapter = chapterAt(chapters, shownSeconds.toLong())
    val chapterGaps = remember(chapters, durationSeconds) { chapterGapFractions(chapters, durationSeconds) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(text = formatPlaybackTime(shownSeconds.toLong()), style = MaterialTheme.typography.labelMedium)
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
        ) {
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
                track = { sliderState -> SeekBarTrack(sliderState, chapterGaps, enabled = hasDuration) },
            )
            if (chapters.isNotEmpty()) {
                ChapterButton(
                    currentChapter = currentChapter,
                    onClick = onOpenChapters,
                    modifier = Modifier
                        // The track starts half a thumb in from the slider's edge.
                        .padding(horizontal = SEEK_BAR_THUMB_SIZE / 2)
                        .offset(y = -CHAPTER_BUTTON_RAISE),
                )
            }
        }
        Text(
            text = if (hasDuration) formatPlaybackTime(durationSeconds.toLong()) else "",
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

/** Names the current chapter and opens the chapter list. Before the first chapter starts, it only offers the list. */
@Composable
private fun ChapterButton(currentChapter: Chapter?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.Black.copy(alpha = PILL_ALPHA),
        contentColor = Color.White,
        modifier = modifier,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            if (currentChapter != null) {
                Text(
                    text = formatPlaybackTime(currentChapter.startSeconds.toLong()),
                    color = CHAPTER_TIME_COLOR,
                    style = MaterialTheme.typography.labelLarge,
                )
                Text(text = "•", style = MaterialTheme.typography.labelLarge)
            }
            Text(
                text = currentChapter?.let { chapterLabel(it) } ?: stringResource(R.string.player_chapters),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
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
private fun SeekBarTrack(sliderState: SliderState, chapterGaps: List<Float>, enabled: Boolean) {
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
        modifier = Modifier
            .height(SEEK_BAR_TRACK_HEIGHT)
            .cutOutGaps(chapterGaps),
    )
}

/** Splits the drawn content into segments, with a see-through gap centered on each of [fractions] of its width. */
private fun Modifier.cutOutGaps(fractions: List<Float>): Modifier = this
    // Clearing pixels needs a layer of its own, or it would also erase the scrim behind the content.
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        val gapWidth = SEEK_BAR_CHAPTER_GAP_WIDTH.toPx()
        for (fraction in fractions) {
            val directedFraction = if (layoutDirection == LayoutDirection.Rtl) 1 - fraction else fraction
            drawRect(
                color = Color.Black,
                topLeft = Offset(x = directedFraction * size.width - gapWidth / 2, y = 0f),
                size = Size(gapWidth, size.height),
                blendMode = BlendMode.Clear,
            )
        }
    }

private const val CONTROLS_HIDE_DELAY_MS = 3_000L
private const val SCRIM_ALPHA = 0.4f
/** How far the chapter button sits above the seek bar: close to it, but clear of the thumb. */
private val CHAPTER_BUTTON_RAISE = 34.dp
private val CHAPTER_TIME_COLOR = Color(0xFFD0BCFF)
private val SEEK_BAR_THUMB_SIZE = 14.dp
private val SEEK_BAR_TRACK_HEIGHT = 4.dp
private val SEEK_BAR_CHAPTER_GAP_WIDTH = 2.dp
private const val SEEK_BAR_THUMB_LIGHTEN_FRACTION = 0.4f
private const val SEEK_BAR_PLAYED_DARKEN_FRACTION = 0.3f
private const val SEEK_BAR_UNPLAYED_ALPHA = 0.3f
