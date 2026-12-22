package com.poggymane.vidyo.data.progress

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "playback_progress")
data class PlaybackProgress(
    @PrimaryKey val uri: String,
    val positionMs: Long,
    val durationMs: Long,
)

/** Progress for a video marked as watched by hand. */
fun finishedProgress(uri: String): PlaybackProgress =
    // The real duration is unknown until a video is played, and only the ratio decides the watch status.
    PlaybackProgress(uri, positionMs = 1, durationMs = 1)
