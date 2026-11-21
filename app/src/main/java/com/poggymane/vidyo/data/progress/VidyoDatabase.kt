package com.poggymane.vidyo.data.progress

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [PlaybackProgress::class], version = 1)
abstract class VidyoDatabase : RoomDatabase() {

    abstract fun playbackProgressDao(): PlaybackProgressDao

    companion object {
        fun create(context: Context): VidyoDatabase =
            Room.databaseBuilder(context, VidyoDatabase::class.java, "vidyo.db").build()
    }
}
