package com.poggymane.vidyo.ui.player

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import com.poggymane.vidyo.data.preferences.PlayerGestureSettings
import com.poggymane.vidyo.data.preferences.VerticalSwipeAction
import kotlin.math.absoluteValue

private enum class SwipeAxis { Horizontal, Vertical }

/**
 * Tap, double-tap, hold and swipe handling for the video area, as allowed by [settings].
 *
 * The swipe detector comes first in the chain so the tap detector sees each event before it: once a
 * hold starts, the tap detector consumes the rest of the gesture, so moving the held finger doesn't
 * seek. A swipe consumes its moves in turn, which cancels the pending tap.
 */
fun Modifier.playerGestures(
    settings: PlayerGestureSettings,
    gestureState: PlayerGestureState,
    onTap: () -> Unit,
): Modifier = this
    .pointerInput(settings, gestureState) { detectSwipes(settings, gestureState) }
    .pointerInput(settings, gestureState, onTap) { detectTaps(settings, gestureState, onTap) }

private suspend fun PointerInputScope.detectTaps(
    settings: PlayerGestureSettings,
    gestureState: PlayerGestureState,
    onTap: () -> Unit,
) {
    detectTapGestures(
        onTap = { onTap() },
        onDoubleTap = { tap ->
            val direction = if (tap.x < size.width / 2) SeekDirection.Backward else SeekDirection.Forward
            gestureState.doubleTap(direction)
        },
        onLongPress = if (settings.holdToSpeedUpEnabled) { _ -> gestureState.startHold() } else null,
        onPress = {
            // finally, so a gesture cut short (e.g. the app going to the background) can't leave playback sped up.
            try {
                tryAwaitRelease()
            } finally {
                gestureState.endHold()
            }
        },
    )
}

private suspend fun PointerInputScope.detectSwipes(
    settings: PlayerGestureSettings,
    gestureState: PlayerGestureState,
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        var axis = SwipeAxis.Horizontal
        val slopChange = awaitTouchSlopOrCancellation(down.id) { change, overSlop ->
            axis = if (overSlop.x.absoluteValue > overSlop.y.absoluteValue) SwipeAxis.Horizontal else SwipeAxis.Vertical
            change.consume()
        } ?: return@awaitEachGesture

        when (axis) {
            SwipeAxis.Horizontal -> {
                if (!settings.swipeToSeekEnabled) return@awaitEachGesture
                gestureState.startSwipeSeek()
                try {
                    followSwipe(slopChange.id) { move -> gestureState.updateSwipeSeek(move.x / size.width) }
                } finally {
                    gestureState.endSwipeSeek()
                }
            }
            SwipeAxis.Vertical -> {
                val isLeftHalf = down.position.x < size.width / 2
                val kind = levelKindFor(settings.verticalSwipeAction, isLeftHalf) ?: return@awaitEachGesture
                gestureState.startLevelAdjustment(kind)
                try {
                    // Screen y grows downwards, but swiping up should turn the level up.
                    followSwipe(slopChange.id) { move -> gestureState.updateLevelAdjustment(-move.y / size.height) }
                } finally {
                    gestureState.endLevelAdjustment()
                }
            }
        }
    }
}

/** Calls [onMove] with each movement of the pointer until it is lifted. */
private suspend fun AwaitPointerEventScope.followSwipe(pointerId: PointerId, onMove: (Offset) -> Unit) {
    drag(pointerId) { change ->
        onMove(change.positionChange())
        change.consume()
    }
}

private fun levelKindFor(action: VerticalSwipeAction, isLeftHalf: Boolean): LevelKind? = when (action) {
    VerticalSwipeAction.Off -> null
    VerticalSwipeAction.Volume -> LevelKind.Volume
    VerticalSwipeAction.Brightness -> LevelKind.Brightness
    VerticalSwipeAction.Split -> if (isLeftHalf) LevelKind.Brightness else LevelKind.Volume
}
