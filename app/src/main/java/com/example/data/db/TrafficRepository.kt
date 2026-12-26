package com.example.data.db

import kotlinx.coroutines.flow.Flow

class TrafficRepository(private val dao: TrafficSampleDao) {

    fun observeSamplesSince(sinceMillis: Long): Flow<List<TrafficSampleEntity>> =
        dao.observeSince(sinceMillis)

    fun observeRecentSamples(limit: Int = 60): Flow<List<TrafficSampleEntity>> =
        dao.observeRecent(limit)

    fun observeLogCount(): Flow<Int> = dao.observeCount()

    suspend fun recordSample(sample: TrafficSampleEntity) {
        dao.insert(sample)
    }

    suspend fun getAllForExport(): List<TrafficSampleEntity> = dao.getAllOrdered()

    suspend fun pruneOlderThanDays(days: Int) {
        val cutoff = System.currentTimeMillis() - (days.toLong() * 24L * 60L * 60L * 1000L)
        dao.deleteOlderThan(cutoff)
    }

    suspend fun clearAllLogs() {
        dao.clearAll()
    }
}
