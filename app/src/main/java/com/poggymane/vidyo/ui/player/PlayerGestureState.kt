package com.poggymane.vidyo.ui.player

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.delay
import kotlin.math.roundToLong

enum class SeekDirection(val sign: Int) { Backward(-1), Forward(1) }

data class DoubleTapSeek(val direction: SeekDirection, val seconds: Int)

data class SwipeSeek(val startSeconds: Long, val targetSeconds: Long) {
    val offsetSeconds: Long get() = targetSeconds - startSeconds
}

enum class LevelKind { Volume, Brightness }

data class LevelAdjustment(val kind: LevelKind, val fraction: Float)

/**
 * Carries out the player's touch gestures and holds what their on-screen indicators show.
 * At most one of [activeHoldSpeed], [swipeSeek] and [levelAdjustment] is set at a time.
 */
@Stable
class PlayerGestureState(
    private val viewModel: PlayerViewModel,
    private val volume: AdjustableLevel,
    private val brightness: AdjustableLevel,
    private val haptics: HapticFeedback,
) {
    var doubleTapSeek by mutableStateOf<DoubleTapSeek?>(null)
        private set

    /** The speed while the screen is held, or null when it isn't. */
    var activeHoldSpeed by mutableStateOf<Float?>(null)
        private set

    var swipeSeek by mutableStateOf<SwipeSeek?>(null)
        private set

    var levelAdjustment by mutableStateOf<LevelAdjustment?>(null)
        private set

    private var swipeSeekDragFraction = 0f
    private var requestedLevelFraction = 0f

    /** Repeated double-taps on the same side add up while the indicator is still showing. */
    fun doubleTap(direction: SeekDirection) {
        val seekSeconds = viewModel.gestureSettings.value.doubleTapSeekSeconds
        val previousSeconds = doubleTapSeek?.takeIf { it.direction == direction }?.seconds ?: 0
        doubleTapSeek = DoubleTapSeek(direction, previousSeconds + seekSeconds)
        viewModel.seekBy(direction.sign * seekSeconds.toDouble())
    }

    fun clearDoubleTapSeek() {
        doubleTapSeek = null
    }

    fun startHold() {
        viewModel.startSpeedUp()
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        activeHoldSpeed = viewModel.gestureSettings.value.holdSpeed
    }

    fun endHold() {
        if (activeHoldSpeed == null) return
        viewModel.stopSpeedUp()
        activeHoldSpeed = null
    }

    fun startSwipeSeek() {
        val playback = viewModel.playbackState.value
        // Nothing to seek through until the file's length is known.
        if (playback.durationSeconds <= 0) return
        swipeSeekDragFraction = 0f
        swipeSeek = SwipeSeek(playback.positionSeconds, playback.positionSeconds)
    }

    /** [dragFraction] is how far the finger moved, as a fraction of the screen width. */
    fun updateSwipeSeek(dragFraction: Float) {
        val seek = swipeSeek ?: return
        swipeSeekDragFraction += dragFraction
        val targetSeconds = swipeSeekTargetSeconds(
            startSeconds = seek.startSeconds,
            dragFraction = swipeSeekDragFraction,
            durationSeconds = viewModel.playbackState.value.durationSeconds,
            secondsPerScreenWidth = viewModel.gestureSettings.value.swipeSeekSecondsPerScreenWidth,
        )
        if (targetSeconds != seek.targetSeconds) {
            swipeSeek = seek.copy(targetSeconds = targetSeconds)
            viewModel.seekToKeyframe(targetSeconds.toDouble())
        }
    }

    fun endSwipeSeek() {
        val seek = swipeSeek ?: return
        // Keyframe seeks keep up with the finger while dragging; the final seek lands on the time shown.
        viewModel.seekTo(seek.targetSeconds.toDouble())
        swipeSeek = null
    }

    fun startLevelAdjustment(kind: LevelKind) {
        requestedLevelFraction = levelFor(kind).currentFraction()
        levelAdjustment = LevelAdjustment(kind, requestedLevelFraction)
    }

    /** [dragFraction] is how far the finger moved up, as a fraction of the screen height. */
    fun updateLevelAdjustment(dragFraction: Float) {
        val adjustment = levelAdjustment ?: return
        val level = levelFor(adjustment.kind)
        requestedLevelFraction = (requestedLevelFraction + dragFraction).coerceIn(0f, 1f)
        level.setFraction(requestedLevelFraction)
        // Volume moves in steps, so show the level it actually landed on.
        levelAdjustment = adjustment.copy(fraction = level.currentFraction())
    }

    fun endLevelAdjustment() {
        levelAdjustment = null
    }

    private fun levelFor(kind: LevelKind): AdjustableLevel = when (kind) {
        LevelKind.Volume -> volume
        LevelKind.Brightness -> brightness
    }
}

@Composable
fun rememberPlayerGestureState(viewModel: PlayerViewModel): PlayerGestureState {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val window = checkNotNull(LocalActivity.current).window
    val brightness = remember(window) { WindowBrightness(window) }
    val gestureState = remember(viewModel, context, brightness, haptics) {
        PlayerGestureState(viewModel, SystemVolume(context), brightness, haptics)
    }

    DisposableEffect(brightness) {
        onDispose { brightness.reset() }
    }
    LaunchedEffect(gestureState.doubleTapSeek) {
        if (gestureState.doubleTapSeek != null) {
            delay(DOUBLE_TAP_INDICATOR_DURATION_MS)
            gestureState.clearDoubleTapSeek()
        }
    }
    return gestureState
}

/** Where a swipe that started at [startSeconds] lands, kept within the video. */
internal fun swipeSeekTargetSeconds(
    startSeconds: Long,
    dragFraction: Float,
    durationSeconds: Double,
    secondsPerScreenWidth: Int,
): Long {
    val offsetSeconds = (dragFraction * secondsPerScreenWidth).roundToLong()
    return (startSeconds + offsetSeconds).coerceIn(0, durationSeconds.toLong())
}

private const val DOUBLE_TAP_INDICATOR_DURATION_MS = 800L
