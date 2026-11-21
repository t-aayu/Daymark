package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [CountdownEventEntity::class],
    version = 1,
    exportSchema = false
)
abstract class DaymarkDatabase : RoomDatabase() {
    abstract fun countdownEventDao(): CountdownEventDao

    companion object {
        @Volatile
        private var INSTANCE: DaymarkDatabase? = null

        fun getInstance(context: Context): DaymarkDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DaymarkDatabase::class.java,
                    "daymark_events.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
