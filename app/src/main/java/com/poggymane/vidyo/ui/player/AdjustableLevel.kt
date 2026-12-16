package com.poggymane.vidyo.ui.player

/** A device setting that a vertical swipe can turn up or down, as a fraction from 0 to 1. */
interface AdjustableLevel {
    fun currentFraction(): Float

    fun setFraction(fraction: Float)
}
