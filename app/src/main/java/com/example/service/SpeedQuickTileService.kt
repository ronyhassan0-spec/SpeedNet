package com.example.service

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.NetPulseApp
import com.example.domain.SpeedFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class SpeedQuickTileService : TileService() {

    private val tileScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var observeJob: Job? = null

    override fun onStartListening() {
        super.onStartListening()
        val app = application as NetPulseApp
        observeJob?.cancel()
        observeJob = tileScope.launch {
            combine(
                app.container.preferencesRepository.preferences,
                app.container.speedMonitorEngine.snapshot
            ) { prefs, snapshot -> prefs.quickPanelEnabled to snapshot }
                .collect { (enabled, snapshot) ->
                    val tile = qsTile ?: return@collect
                    tile.state = if (enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
                    tile.label = if (enabled) {
                        SpeedFormatter.formatSpeed(snapshot.combinedBps).display
                    } else {
                        getString(com.example.R.string.quick_tile_label)
                    }
                    tile.updateTile()
                }
        }
    }

    override fun onStopListening() {
        observeJob?.cancel()
        observeJob = null
        super.onStopListening()
    }

    override fun onClick() {
        super.onClick()
        val app = application as NetPulseApp
        tileScope.launch {
            val currentlyEnabled = app.container.preferencesRepository.preferences.first().quickPanelEnabled
            val next = !currentlyEnabled
            app.container.preferencesRepository.setQuickPanelEnabled(next)
            if (next) {
                SpeedMonitorService.start(this@SpeedQuickTileService)
            } else {
                SpeedMonitorService.stop(this@SpeedQuickTileService)
            }
        }
    }

    override fun onDestroy() {
        tileScope.cancel()
        super.onDestroy()
    }
}
