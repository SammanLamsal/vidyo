package com.poggymane.vidyo.data.progress

import kotlin.math.ceil

sealed interface WatchStatus {
    data object Unwatched : WatchStatus

    data class InProgress(val remainingPercent: Int) : WatchStatus {
        val watchedFraction: Float get() = (100 - remainingPercent) / 100f
    }

    data object Watched : WatchStatus
}

fun watchStatusOf(progress: PlaybackProgress?, watchedThresholdPercent: Int): WatchStatus {
    if (progress == null || progress.durationMs <= 0 || progress.positionMs <= 0) {
        return WatchStatus.Unwatched
    }
    val watchedPercent = progress.positionMs * 100.0 / progress.durationMs
    if (watchedPercent >= watchedThresholdPercent) {
        return WatchStatus.Watched
    }
    // Rounded up so an unfinished video never reads as "0% remaining".
    return WatchStatus.InProgress(remainingPercent = ceil(100 - watchedPercent).toInt())
}

/** Where playback should start: the saved position while in progress, otherwise the beginning. */
fun resumePositionMs(progress: PlaybackProgress?, watchedThresholdPercent: Int): Long =
    when (watchStatusOf(progress, watchedThresholdPercent)) {
        is WatchStatus.InProgress -> checkNotNull(progress).positionMs
        WatchStatus.Unwatched, WatchStatus.Watched -> 0
    }
