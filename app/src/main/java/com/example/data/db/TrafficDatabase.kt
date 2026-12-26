package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [TrafficSampleEntity::class],
    version = 1,
    exportSchema = false
)
abstract class TrafficDatabase : RoomDatabase() {
    abstract fun trafficSampleDao(): TrafficSampleDao

    companion object {
        @Volatile
        private var instance: TrafficDatabase? = null

        fun getInstance(context: Context): TrafficDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    TrafficDatabase::class.java,
                    "netpulse_traffic.db"
                ).build().also { instance = it }
            }
        }
    }
}
