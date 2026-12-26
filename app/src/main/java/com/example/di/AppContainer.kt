package com.example.di

import android.content.Context
import com.example.data.db.TrafficDatabase
import com.example.data.db.TrafficRepository
import com.example.data.monitor.SpeedMonitorEngine
import com.example.data.monitor.TrafficStatsDataSource
import com.example.data.prefs.PreferencesRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val preferencesRepository: PreferencesRepository by lazy {
        PreferencesRepository(appContext)
    }

    private val trafficDatabase: TrafficDatabase by lazy {
        TrafficDatabase.getInstance(appContext)
    }

    val trafficRepository: TrafficRepository by lazy {
        TrafficRepository(trafficDatabase.trafficSampleDao())
    }

    private val trafficStatsDataSource: TrafficStatsDataSource by lazy {
        TrafficStatsDataSource(appContext)
    }

    val speedMonitorEngine: SpeedMonitorEngine by lazy {
        SpeedMonitorEngine(
            dataSource = trafficStatsDataSource,
            trafficRepository = trafficRepository,
            preferencesRepository = preferencesRepository
        )
    }
}
