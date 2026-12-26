package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.db.TrafficRepository
import com.example.data.db.TrafficSampleEntity
import com.example.data.export.CsvExporter
import com.example.data.monitor.LiveSpeedPoint
import com.example.data.monitor.LiveSpeedSnapshot
import com.example.data.monitor.SpeedMonitorEngine
import com.example.data.prefs.DataLimitDisconnectAction
import com.example.data.prefs.IndicatorColorPreset
import com.example.data.prefs.LogRetentionDays
import com.example.data.prefs.PreferencesRepository
import com.example.data.prefs.RefreshIntervalOption
import com.example.data.prefs.UserPreferences
import com.example.data.prefs.ViewMode
import com.example.domain.DataLimitEvaluator
import com.example.domain.DataLimitStage
import com.example.domain.DataLimitStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class StatsTimeRange(val label: String, val durationMillis: Long?) {
    LIVE("Live", null),
    ONE_HOUR("1H", 60L * 60L * 1000L),
    ONE_DAY("24H", 24L * 60L * 60L * 1000L),
    SEVEN_DAYS("7D", 7L * 24L * 60L * 60L * 1000L)
}

enum class StatsChartMode(val label: String) {
    SPEED_RATE("Speed Rate"),
    DATA_USAGE("Data Usage")
}

enum class StatsSeriesFilter(val label: String) {
    COMBINED("Total"),
    BOTH("↓ / ↑"),
    DOWNLOAD("↓ DL"),
    UPLOAD("↑ UL")
}

enum class CsvExportScope {
    ALL_LOGS,
    SELECTED_RANGE
}

data class ChartSamplePoint(
    val timestampMillis: Long,
    val combinedBps: Double,
    val downloadBps: Double,
    val uploadBps: Double,
    val wifiBps: Double,
    val mobileBps: Double,
    val activeInterface: String,
    val deltaBytes: Long = 0L,
    val downloadBytes: Long = 0L,
    val uploadBytes: Long = 0L
)

data class UsageBucket(
    val bucketStartMillis: Long,
    val label: String,
    val shortLabel: String,
    val downloadBytes: Long,
    val uploadBytes: Long,
    val peakCombinedBps: Double
) {
    val totalBytes: Long get() = downloadBytes + uploadBytes
}

data class TrafficStatsSummary(
    val peakCombinedBps: Double = 0.0,
    val avgCombinedBps: Double = 0.0,
    val totalDownloadedBytes: Long = 0L,
    val totalUploadedBytes: Long = 0L,
    val rangeSampleCount: Int = 0,
    val wifiShareFraction: Float = 0.5f,
    val mobileShareFraction: Float = 0.5f,
    val hasInterfaceSplit: Boolean = false
) {
    val totalBytes: Long get() = totalDownloadedBytes + totalUploadedBytes
}

sealed interface UiEvent {
    data class Message(val text: String) : UiEvent
    data class ShareCsv(val uri: Uri) : UiEvent
    data class DataLimitAlert(
        val status: DataLimitStatus,
        val action: DataLimitDisconnectAction,
        val isPreview: Boolean = false
    ) : UiEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class SpeedMeterViewModel(
    private val engine: SpeedMonitorEngine,
    private val preferencesRepository: PreferencesRepository,
    private val trafficRepository: TrafficRepository
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserPreferences()
        )

    val snapshot: StateFlow<LiveSpeedSnapshot> = engine.snapshot
    val liveHistory: StateFlow<List<LiveSpeedPoint>> = engine.liveHistory

    private val _selectedRange = MutableStateFlow(StatsTimeRange.LIVE)
    val selectedRange: StateFlow<StatsTimeRange> = _selectedRange.asStateFlow()

    private val _selectedChartMode = MutableStateFlow(StatsChartMode.SPEED_RATE)
    val selectedChartMode: StateFlow<StatsChartMode> = _selectedChartMode.asStateFlow()

    private val _selectedSeries = MutableStateFlow(StatsSeriesFilter.BOTH)
    val selectedSeries: StateFlow<StatsSeriesFilter> = _selectedSeries.asStateFlow()

    private val _dismissedAlertStage = MutableStateFlow<DataLimitStage?>(null)
    val dismissedAlertStage: StateFlow<DataLimitStage?> = _dismissedAlertStage.asStateFlow()

    private val _previewAlertStatus = MutableStateFlow<DataLimitStatus?>(null)
    val previewAlertStatus: StateFlow<DataLimitStatus?> = _previewAlertStatus.asStateFlow()

    val dataLimitStatus: StateFlow<DataLimitStatus> = combine(snapshot, preferences) { snap, prefs ->
        DataLimitEvaluator.evaluate(
            enabled = prefs.dataLimitEnabled,
            usedBytes = snap.sessionTotalBytes,
            limitBytes = prefs.dataLimitBytes,
            downloadBps = snap.downloadBps,
            speedAware = prefs.dataLimitSpeedAware,
            warningPercent = prefs.dataLimitWarningPercent,
            leadSeconds = prefs.dataLimitLeadSeconds
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DataLimitEvaluator.evaluate(
            enabled = false,
            usedBytes = 0L,
            limitBytes = DataLimitEvaluator.DEFAULT_LIMIT_BYTES,
            downloadBps = 0.0,
            speedAware = true,
            warningPercent = 96,
            leadSeconds = 18
        )
    )

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    val savedLogCount: StateFlow<Int> = trafficRepository.observeLogCount()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    val recentLogs: StateFlow<List<TrafficSampleEntity>> = trafficRepository.observeRecentSamples(40)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val rawRangeSamples: StateFlow<List<TrafficSampleEntity>> = _selectedRange
        .flatMapLatest { range ->
            val duration = range.durationMillis ?: (15L * 60L * 1000L)
            trafficRepository.observeSamplesSince(System.currentTimeMillis() - duration)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val rangeLogCount: StateFlow<Int> = rawRangeSamples
        .map { it.size }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    val chartPoints: StateFlow<List<ChartSamplePoint>> = _selectedRange
        .flatMapLatest { range ->
            val duration = range.durationMillis
            if (duration == null) {
                combine(engine.liveHistory, preferencesRepository.preferences) { history, prefs ->
                    val intervalSec = prefs.refreshInterval.millis / 1000.0
                    history.map { point ->
                        val dlBytes = (point.downloadBps * intervalSec).toLong().coerceAtLeast(0L)
                        val ulBytes = (point.uploadBps * intervalSec).toLong().coerceAtLeast(0L)
                        ChartSamplePoint(
                            timestampMillis = point.timestampMillis,
                            combinedBps = point.combinedBps,
                            downloadBps = point.downloadBps,
                            uploadBps = point.uploadBps,
                            wifiBps = if (point.activeInterface == "Wi-Fi") point.combinedBps else 0.0,
                            mobileBps = if (point.activeInterface == "Mobile") point.combinedBps else 0.0,
                            activeInterface = point.activeInterface,
                            deltaBytes = dlBytes + ulBytes,
                            downloadBytes = dlBytes,
                            uploadBytes = ulBytes
                        )
                    }
                }
            } else {
                val since = System.currentTimeMillis() - duration
                combine(
                    trafficRepository.observeSamplesSince(since),
                    preferencesRepository.preferences
                ) { samples, prefs ->
                    downsample(samples, 96).map { sample ->
                        val (dl, ul, dlBytes, ulBytes, wifi, mobile) = extractFilteredSample(sample, prefs)
                        ChartSamplePoint(
                            timestampMillis = sample.timestampMillis,
                            combinedBps = dl + ul,
                            downloadBps = dl,
                            uploadBps = ul,
                            wifiBps = wifi,
                            mobileBps = mobile,
                            activeInterface = sample.activeInterface,
                            deltaBytes = dlBytes + ulBytes,
                            downloadBytes = dlBytes,
                            uploadBytes = ulBytes
                        )
                    }
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val usageBuckets: StateFlow<List<UsageBucket>> = combine(
        _selectedRange,
        rawRangeSamples,
        engine.liveHistory,
        preferencesRepository.preferences
    ) { range, samples, live, prefs ->
        if (range == StatsTimeRange.LIVE) {
            buildLiveBuckets(live, prefs.refreshInterval.millis / 1000.0)
        } else {
            buildHistoricalBuckets(samples, range, prefs)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val statsSummary: StateFlow<TrafficStatsSummary> = combine(
        _selectedRange,
        rawRangeSamples,
        chartPoints,
        snapshot,
        preferencesRepository.preferences
    ) { range, dbSamples, points, snap, prefs ->
        if (range == StatsTimeRange.LIVE) {
            val peak = maxOf(points.maxOfOrNull { it.combinedBps } ?: 0.0, snap.sessionPeakCombinedBps)
            val avg = if (points.isNotEmpty()) points.map { it.combinedBps }.average() else 0.0
            val wifiSum = points.sumOf { it.wifiBps }
            val mobileSum = points.sumOf { it.mobileBps }
            val totalInterface = wifiSum + mobileSum
            TrafficStatsSummary(
                peakCombinedBps = peak,
                avgCombinedBps = avg,
                totalDownloadedBytes = snap.sessionDownloadBytes,
                totalUploadedBytes = snap.sessionUploadBytes,
                rangeSampleCount = points.size,
                wifiShareFraction = if (totalInterface > 0) (wifiSum / totalInterface).toFloat() else 0.5f,
                mobileShareFraction = if (totalInterface > 0) (mobileSum / totalInterface).toFloat() else 0.5f,
                hasInterfaceSplit = totalInterface > 0
            )
        } else {
            var peak = 0.0
            var speedSum = 0.0
            var dlTotal = 0L
            var ulTotal = 0L
            var wifiSum = 0.0
            var mobileSum = 0.0

            dbSamples.forEach { sample ->
                val (dl, ul, dlB, ulB, wifi, mobile) = extractFilteredSample(sample, prefs)
                val comb = dl + ul
                if (comb > peak) peak = comb
                speedSum += comb
                dlTotal += dlB
                ulTotal += ulB
                wifiSum += wifi
                mobileSum += mobile
            }

            val totalInterface = wifiSum + mobileSum
            TrafficStatsSummary(
                peakCombinedBps = peak,
                avgCombinedBps = if (dbSamples.isNotEmpty()) speedSum / dbSamples.size else 0.0,
                totalDownloadedBytes = dlTotal,
                totalUploadedBytes = ulTotal,
                rangeSampleCount = dbSamples.size,
                wifiShareFraction = if (totalInterface > 0) (wifiSum / totalInterface).toFloat() else 0.5f,
                mobileShareFraction = if (totalInterface > 0) (mobileSum / totalInterface).toFloat() else 0.5f,
                hasInterfaceSplit = totalInterface > 0
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TrafficStatsSummary()
    )

    fun startIfAutoEnabled(autoStart: Boolean) {
        if (autoStart) {
            engine.startMonitoring()
        }
    }

    fun togglePause() = engine.togglePause()
    fun resetSession() = engine.resetSession()

    fun selectRange(range: StatsTimeRange) {
        _selectedRange.value = range
    }

    fun selectChartMode(mode: StatsChartMode) {
        _selectedChartMode.value = mode
    }

    fun selectSeries(series: StatsSeriesFilter) {
        _selectedSeries.value = series
    }

    fun setViewMode(mode: ViewMode) {
        viewModelScope.launch { preferencesRepository.setViewMode(mode) }
    }

    fun setQuickPanelEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setQuickPanelEnabled(enabled) }
    }

    fun setShowOnLockScreen(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setShowOnLockScreen(enabled) }
    }

    fun setAutoStartOnLaunch(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAutoStartOnLaunch(enabled) }
    }

    fun setDarkInstrumentTheme(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setDarkInstrumentTheme(enabled) }
    }

    fun setIndicatorColor(preset: IndicatorColorPreset) {
        viewModelScope.launch { preferencesRepository.setIndicatorColor(preset) }
    }

    fun setRefreshInterval(option: RefreshIntervalOption) {
        viewModelScope.launch { preferencesRepository.setRefreshInterval(option) }
    }

    fun setHideWifi(hide: Boolean) {
        viewModelScope.launch { preferencesRepository.setHideWifi(hide) }
    }

    fun setHideMobile(hide: Boolean) {
        viewModelScope.launch { preferencesRepository.setHideMobile(hide) }
    }

    fun setHideEthernet(hide: Boolean) {
        viewModelScope.launch { preferencesRepository.setHideEthernet(hide) }
    }

    fun setHideVpn(hide: Boolean) {
        viewModelScope.launch { preferencesRepository.setHideVpn(hide) }
    }

    fun setLogRetention(retention: LogRetentionDays) {
        viewModelScope.launch {
            preferencesRepository.setLogRetention(retention)
            trafficRepository.pruneOlderThanDays(retention.days)
        }
    }

    fun setDataLimitEnabled(enabled: Boolean) {
        _dismissedAlertStage.value = null
        _previewAlertStatus.value = null
        viewModelScope.launch { preferencesRepository.setDataLimitEnabled(enabled) }
    }

    fun setDataLimitBytes(bytes: Long) {
        _dismissedAlertStage.value = null
        viewModelScope.launch { preferencesRepository.setDataLimitBytes(bytes) }
    }

    fun setDataLimitSpeedAware(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setDataLimitSpeedAware(enabled) }
    }

    fun setDataLimitWarningPercent(percent: Int) {
        viewModelScope.launch { preferencesRepository.setDataLimitWarningPercent(percent) }
    }

    fun setDataLimitLeadSeconds(seconds: Int) {
        viewModelScope.launch { preferencesRepository.setDataLimitLeadSeconds(seconds) }
    }

    fun setDataLimitPopupEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setDataLimitPopupEnabled(enabled) }
    }

    fun setDataLimitDisconnectAction(action: DataLimitDisconnectAction) {
        viewModelScope.launch { preferencesRepository.setDataLimitDisconnectAction(action) }
    }

    fun setDataLimitAutoOpenPanel(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setDataLimitAutoOpenPanel(enabled) }
    }

    fun dismissLimitBanner() {
        _previewAlertStatus.value = null
        _dismissedAlertStage.value = dataLimitStatus.value.stage
    }

    fun triggerTestLimitAlert() {
        val prefs = preferences.value
        val limit = prefs.dataLimitBytes.coerceAtLeast(DataLimitEvaluator.ONE_GB_BYTES)
        // Simulate the exact ~90 Mbps approaching warning scenario (e.g., 4.80 GB on a 5 GB cap)
        val simSpeedBps = 90_000_000.0 / 8.0 // 90 Mbps = 11.25 MB/s
        val baseEval = DataLimitEvaluator.evaluate(
            enabled = true,
            usedBytes = 0L,
            limitBytes = limit,
            downloadBps = simSpeedBps,
            speedAware = prefs.dataLimitSpeedAware,
            warningPercent = prefs.dataLimitWarningPercent,
            leadSeconds = prefs.dataLimitLeadSeconds
        )
        val simulatedUsed = baseEval.warningThresholdBytes
        val preview = DataLimitEvaluator.evaluate(
            enabled = true,
            usedBytes = simulatedUsed,
            limitBytes = limit,
            downloadBps = simSpeedBps,
            speedAware = prefs.dataLimitSpeedAware,
            warningPercent = prefs.dataLimitWarningPercent,
            leadSeconds = prefs.dataLimitLeadSeconds
        )
        _previewAlertStatus.value = preview
        viewModelScope.launch {
            _events.emit(
                UiEvent.DataLimitAlert(
                    status = preview,
                    action = prefs.dataLimitDisconnectAction,
                    isPreview = true
                )
            )
        }
    }

    fun clearAllLogs() {
        viewModelScope.launch {
            trafficRepository.clearAllLogs()
            _events.emit(UiEvent.Message("Saved traffic logs cleared."))
        }
    }

    fun exportCsvToUri(
        context: Context,
        uri: Uri,
        scope: CsvExportScope = CsvExportScope.ALL_LOGS
    ) {
        viewModelScope.launch {
            val samples = withContext(Dispatchers.IO) {
                when (scope) {
                    CsvExportScope.ALL_LOGS -> trafficRepository.getAllForExport()
                    CsvExportScope.SELECTED_RANGE -> {
                        val range = _selectedRange.value
                        val duration = range.durationMillis
                        if (duration == null) {
                            rawRangeSamples.value.ifEmpty { trafficRepository.getAllForExport() }
                        } else {
                            val cutoff = System.currentTimeMillis() - duration
                            trafficRepository.getAllForExport().filter { it.timestampMillis >= cutoff }
                        }
                    }
                }
            }
            if (samples.isEmpty()) {
                _events.emit(UiEvent.Message("No logs available to export yet."))
                return@launch
            }
            val result = withContext(Dispatchers.IO) {
                CsvExporter.writeToUri(context.applicationContext, uri, samples)
            }
            result.onSuccess { count ->
                _events.emit(UiEvent.Message("Exported $count log entries to CSV."))
            }.onFailure {
                _events.emit(UiEvent.Message("Could not export CSV file."))
            }
        }
    }

    fun prepareShareCsv(context: Context) {
        viewModelScope.launch {
            val samples = withContext(Dispatchers.IO) {
                trafficRepository.getAllForExport()
            }
            if (samples.isEmpty()) {
                _events.emit(UiEvent.Message("No logs available to share yet."))
                return@launch
            }
            val result = withContext(Dispatchers.IO) {
                CsvExporter.createShareableCsvUri(context.applicationContext, samples)
            }
            result.onSuccess { uri ->
                _events.emit(UiEvent.ShareCsv(uri))
            }.onFailure {
                _events.emit(UiEvent.Message("Could not prepare CSV file for sharing."))
            }
        }
    }

    private data class FilteredSampleValues(
        val dlBps: Double,
        val ulBps: Double,
        val dlBytes: Long,
        val ulBytes: Long,
        val wifiBps: Double,
        val mobileBps: Double
    )

    private fun extractFilteredSample(
        sample: TrafficSampleEntity,
        prefs: UserPreferences
    ): FilteredSampleValues {
        val wifiRx = if (prefs.hideWifi) 0.0 else sample.wifiRxBps.toDouble()
        val wifiTx = if (prefs.hideWifi) 0.0 else sample.wifiTxBps.toDouble()
        val mobileRx = if (prefs.hideMobile) 0.0 else sample.mobileRxBps.toDouble()
        val mobileTx = if (prefs.hideMobile) 0.0 else sample.mobileTxBps.toDouble()

        val hasSplit = (sample.wifiRxBps + sample.wifiTxBps + sample.mobileRxBps + sample.mobileTxBps) > 0L
        val dl = if (hasSplit) wifiRx + mobileRx else sample.downloadBps.toDouble()
        val ul = if (hasSplit) wifiTx + mobileTx else sample.uploadBps.toDouble()
        val totalBps = dl + ul

        val effectiveDelta = if (hasSplit && sample.combinedBps > 0L) {
            (sample.deltaBytes.toDouble() * (totalBps / sample.combinedBps.toDouble())).toLong().coerceAtLeast(0L)
        } else {
            sample.deltaBytes.coerceAtLeast(0L)
        }

        val dlBytes = if (totalBps > 0.0) {
            (effectiveDelta.toDouble() * (dl / totalBps)).toLong().coerceAtLeast(0L)
        } else {
            0L
        }
        val ulBytes = (effectiveDelta - dlBytes).coerceAtLeast(0L)

        return FilteredSampleValues(
            dlBps = dl,
            ulBps = ul,
            dlBytes = dlBytes,
            ulBytes = ulBytes,
            wifiBps = wifiRx + wifiTx,
            mobileBps = mobileRx + mobileTx
        )
    }

    private fun buildLiveBuckets(
        live: List<LiveSpeedPoint>,
        intervalSec: Double
    ): List<UsageBucket> {
        if (live.isEmpty()) return emptyList()
        val groupSize = (live.size / 12).coerceAtLeast(1)
        val fmtFull = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        return live.chunked(groupSize).map { chunk ->
            val startTs = chunk.first().timestampMillis
            val dl = chunk.sumOf { (it.downloadBps * intervalSec).toLong().coerceAtLeast(0L) }
            val ul = chunk.sumOf { (it.uploadBps * intervalSec).toLong().coerceAtLeast(0L) }
            val peak = chunk.maxOf { it.combinedBps }
            val label = fmtFull.format(Date(startTs))
            UsageBucket(
                bucketStartMillis = startTs,
                label = label,
                shortLabel = label.takeLast(5),
                downloadBytes = dl,
                uploadBytes = ul,
                peakCombinedBps = peak
            )
        }
    }

    private fun buildHistoricalBuckets(
        samples: List<TrafficSampleEntity>,
        range: StatsTimeRange,
        prefs: UserPreferences
    ): List<UsageBucket> {
        if (samples.isEmpty()) return emptyList()
        val bucketMs = when (range) {
            StatsTimeRange.ONE_HOUR -> 5L * 60L * 1000L // 5-minute buckets
            StatsTimeRange.ONE_DAY -> 60L * 60L * 1000L // 1-hour buckets
            StatsTimeRange.SEVEN_DAYS -> 24L * 60L * 60L * 1000L // 1-day buckets
            StatsTimeRange.LIVE -> 10_000L
        }
        val labelFmt = when (range) {
            StatsTimeRange.SEVEN_DAYS -> SimpleDateFormat("EEE, MMM d", Locale.getDefault())
            StatsTimeRange.ONE_DAY -> SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
            else -> SimpleDateFormat("HH:mm", Locale.getDefault())
        }
        val shortFmt = when (range) {
            StatsTimeRange.SEVEN_DAYS -> SimpleDateFormat("EEE", Locale.getDefault())
            else -> SimpleDateFormat("HH:mm", Locale.getDefault())
        }

        return samples.groupBy { (it.timestampMillis / bucketMs) * bucketMs }
            .toSortedMap()
            .entries
            .toList()
            .takeLast(14)
            .map { (bucketStart, group) ->
                var dlTotal = 0L
                var ulTotal = 0L
                var peak = 0.0
                group.forEach { sample ->
                    val filtered = extractFilteredSample(sample, prefs)
                    dlTotal += filtered.dlBytes
                    ulTotal += filtered.ulBytes
                    val comb = filtered.dlBps + filtered.ulBps
                    if (comb > peak) peak = comb
                }
                val date = Date(bucketStart)
                UsageBucket(
                    bucketStartMillis = bucketStart,
                    label = labelFmt.format(date),
                    shortLabel = shortFmt.format(date),
                    downloadBytes = dlTotal,
                    uploadBytes = ulTotal,
                    peakCombinedBps = peak
                )
            }
    }

    private fun downsample(
        samples: List<TrafficSampleEntity>,
        maxPoints: Int
    ): List<TrafficSampleEntity> {
        if (samples.size <= maxPoints) return samples
        val step = samples.size.toDouble() / maxPoints.toDouble()
        return List(maxPoints) { i ->
            val index = (i * step).toInt().coerceIn(0, samples.lastIndex)
            samples[index]
        }
    }

    class Factory(
        private val engine: SpeedMonitorEngine,
        private val preferencesRepository: PreferencesRepository,
        private val trafficRepository: TrafficRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SpeedMeterViewModel(engine, preferencesRepository, trafficRepository) as T
        }
    }
}
