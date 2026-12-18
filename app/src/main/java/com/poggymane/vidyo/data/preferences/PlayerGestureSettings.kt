package com.poggymane.vidyo.data.preferences

/** What a vertical swipe on the player adjusts. [Split] uses brightness on the left half and volume on the right. */
enum class VerticalSwipeAction { Off, Volume, Brightness, Split }

data class PlayerGestureSettings(
    /** How far each double-tap on either side of the video seeks. */
    val doubleTapSeekSeconds: Int = 10,
    val holdToSpeedUpEnabled: Boolean = true,
    val holdSpeed: Float = 2f,
    val swipeToSeekEnabled: Boolean = true,
    /** How far a swipe across the whole screen width seeks. */
    val swipeSeekSecondsPerScreenWidth: Int = 150,
    val verticalSwipeAction: VerticalSwipeAction = VerticalSwipeAction.Volume,
)
