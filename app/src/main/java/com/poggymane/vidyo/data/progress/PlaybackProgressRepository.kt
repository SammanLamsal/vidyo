package com.poggymane.vidyo.data.progress

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PlaybackProgressRepository(private val dao: PlaybackProgressDao) {

    fun observeProgressByUri(): Flow<Map<String, PlaybackProgress>> =
        dao.observeAll().map { progressList -> progressList.associateBy { it.uri } }

    suspend fun progressFor(uri: String): PlaybackProgress? = dao.find(uri)

    /** Called by the player when playback stops, so the position can be resumed and shown later. */
    suspend fun save(uri: String, positionMs: Long, durationMs: Long) {
        dao.upsert(PlaybackProgress(uri, positionMs, durationMs))
    }

    suspend fun markWatched(uris: List<String>) {
        dao.upsertAll(uris.map(::finishedProgress))
    }

    suspend fun markUnwatched(uri: String) {
        dao.delete(uri)
    }
}
