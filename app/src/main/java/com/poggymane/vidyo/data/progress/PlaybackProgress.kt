package com.poggymane.vidyo.data.progress

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "playback_progress")
data class PlaybackProgress(
    @PrimaryKey val uri: String,
    val positionMs: Long,
    val durationMs: Long,
)
