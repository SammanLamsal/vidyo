package com.poggymane.vidyo.data.progress

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaybackProgressDao {

    @Query("SELECT * FROM playback_progress")
    fun observeAll(): Flow<List<PlaybackProgress>>

    @Query("SELECT * FROM playback_progress WHERE uri = :uri")
    suspend fun find(uri: String): PlaybackProgress?

    @Upsert
    suspend fun upsert(progress: PlaybackProgress)

    @Upsert
    suspend fun upsertAll(progressList: List<PlaybackProgress>)

    @Query("DELETE FROM playback_progress WHERE uri = :uri")
    suspend fun delete(uri: String)
}
