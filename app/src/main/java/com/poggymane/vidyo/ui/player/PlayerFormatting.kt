package com.poggymane.vidyo.ui.player

import java.text.DecimalFormat
import kotlin.math.absoluteValue

/** Formats as m:ss, or h:mm:ss once the time reaches an hour. */
internal fun formatPlaybackTime(totalSeconds: Long): String {
    val hours = totalSeconds / 3600
    val minutes = totalSeconds % 3600 / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}

/** Formats a seek offset with its sign, such as +0:15 or -1:02. */
internal fun formatSeekOffset(offsetSeconds: Long): String {
    val sign = if (offsetSeconds < 0) "-" else "+"
    return sign + formatPlaybackTime(offsetSeconds.absoluteValue)
}

/** Formats a playback speed without needless decimals, such as 2x or 1.25x. */
internal fun formatSpeed(speed: Float): String = DecimalFormat("0.##").format(speed) + "x"
