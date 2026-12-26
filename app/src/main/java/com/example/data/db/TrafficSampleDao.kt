package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TrafficSampleDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(sample: TrafficSampleEntity)

    @Query("SELECT * FROM traffic_samples WHERE timestampMillis >= :sinceMillis ORDER BY timestampMillis ASC")
    fun observeSince(sinceMillis: Long): Flow<List<TrafficSampleEntity>>

    @Query("SELECT * FROM traffic_samples ORDER BY timestampMillis DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<TrafficSampleEntity>>

    @Query("SELECT * FROM traffic_samples ORDER BY timestampMillis ASC")
    suspend fun getAllOrdered(): List<TrafficSampleEntity>

    @Query("SELECT COUNT(*) FROM traffic_samples")
    fun observeCount(): Flow<Int>

    @Query("DELETE FROM traffic_samples WHERE timestampMillis < :cutoffMillis")
    suspend fun deleteOlderThan(cutoffMillis: Long)

    @Query("DELETE FROM traffic_samples")
    suspend fun clearAll()
}
