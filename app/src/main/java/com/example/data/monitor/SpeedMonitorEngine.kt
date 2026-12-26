package com.example.data.monitor

import android.os.SystemClock
import com.example.data.db.TrafficRepository
import com.example.data.db.TrafficSampleEntity
import com.example.data.prefs.PreferencesRepository
import com.example.data.prefs.UserPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class SpeedMonitorEngine(
    private val dataSource: TrafficStatsDataSource,
    private val trafficRepository: TrafficRepository,
    private val preferencesRepository: PreferencesRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _snapshot = MutableStateFlow(LiveSpeedSnapshot())
    val snapshot: StateFlow<LiveSpeedSnapshot> = _snapshot.asStateFlow()

    private val _liveHistory = MutableStateFlow<List<LiveSpeedPoint>>(emptyList())
    val liveHistory: StateFlow<List<LiveSpeedPoint>> = _liveHistory.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    @Volatile
    private var currentPrefs = UserPreferences()

    private var samplingJob: Job? = null
    private var lastCounters: RawTrafficCounters? = null
    private var lastElapsedMs: Long = 0L
    private var lastPersistMs: Long = 0L
    private var accumPersistDeltaBytes: Long = 0L
    private var sessionDownloadBytes: Long = 0L
    private var sessionUploadBytes: Long = 0L
    private var peakCombinedBps: Double = 0.0
    private var peakDownloadBps: Double = 0.0
    private var peakUploadBps: Double = 0.0
    private var ticksSincePrune: Int = 0

    init {
        scope.launch {
            preferencesRepository.preferences.collect { prefs ->
                val intervalChanged = prefs.refreshInterval != currentPrefs.refreshInterval
                currentPrefs = prefs
                if (intervalChanged && samplingJob?.isActive == true) {
                    restartLoop()
                }
            }
        }
    }

    fun startMonitoring() {
        _isPaused.value = false
        if (samplingJob?.isActive == true) return
        resetBaseline()
        restartLoop()
    }

    fun pauseMonitoring() {
        _isPaused.value = true
        samplingJob?.cancel()
        samplingJob = null
        _snapshot.update { it.copy(isMonitoring = false) }
    }

    fun togglePause() {
        if (_isPaused.value) startMonitoring() else pauseMonitoring()
    }

    fun resetSession() {
        sessionDownloadBytes = 0L
        sessionUploadBytes = 0L
        peakCombinedBps = 0.0
        peakDownloadBps = 0.0
        peakUploadBps = 0.0
        _liveHistory.value = emptyList()
        resetBaseline()
        _snapshot.update {
            it.copy(
                combinedBps = 0.0,
                downloadBps = 0.0,
                uploadBps = 0.0,
                sessionDownloadBytes = 0L,
                sessionUploadBytes = 0L,
                sessionPeakCombinedBps = 0.0,
                sessionPeakDownloadBps = 0.0,
                sessionPeakUploadBps = 0.0
            )
        }
    }

    private fun resetBaseline() {
        lastCounters = dataSource.readCounters()
        lastElapsedMs = SystemClock.elapsedRealtime()
        lastPersistMs = lastElapsedMs
    }

    private fun restartLoop() {
        samplingJob?.cancel()
        samplingJob = scope.launch {
            if (lastCounters == null) resetBaseline()
            while (isActive && !_isPaused.value) {
                val intervalMs = currentPrefs.refreshInterval.millis.coerceAtLeast(250L)
                delay(intervalMs)
                if (!_isPaused.value) {
                    sampleOnce()
                }
            }
        }
    }

    private suspend fun sampleOnce() {
        val nowElapsed = SystemClock.elapsedRealtime()
        val nowWall = System.currentTimeMillis()
        val counters = dataSource.readCounters()
        val activeNetwork = dataSource.readActiveNetworkState()
        val prefs = currentPrefs

        val prev = lastCounters
        val dtMs = (nowElapsed - lastElapsedMs).coerceAtLeast(1L)
        lastCounters = counters
        lastElapsedMs = nowElapsed

        if (prev == null || !counters.isSupported) {
            _snapshot.update {
                it.copy(
                    timestampMillis = nowWall,
                    activeNetwork = activeNetwork,
                    isMonitoring = true,
                    isTrafficStatsSupported = counters.isSupported,
                    allInterfacesHidden = prefs.allInterfacesHidden
                )
            }
            return
        }

        val dtSeconds = dtMs / 1000.0
        val totalRxDelta = (counters.totalRxBytes - prev.totalRxBytes).coerceAtLeast(0L)
        val totalTxDelta = (counters.totalTxBytes - prev.totalTxBytes).coerceAtLeast(0L)
        val mobileRxDelta = (counters.mobileRxBytes - prev.mobileRxBytes).coerceAtLeast(0L)
            .coerceAtMost(totalRxDelta)
        val mobileTxDelta = (counters.mobileTxBytes - prev.mobileTxBytes).coerceAtLeast(0L)
            .coerceAtMost(totalTxDelta)

        val nonMobileRxDelta = (totalRxDelta - mobileRxDelta).coerceAtLeast(0L)
        val nonMobileTxDelta = (totalTxDelta - mobileTxDelta).coerceAtLeast(0L)

        // Attribute non-mobile delta based on active transport priority.
        val ethRxDelta = if (activeNetwork.hasEthernet && !activeNetwork.hasWifi) nonMobileRxDelta else 0L
        val ethTxDelta = if (activeNetwork.hasEthernet && !activeNetwork.hasWifi) nonMobileTxDelta else 0L
        val wifiRxDelta = if (!activeNetwork.hasEthernet || activeNetwork.hasWifi) nonMobileRxDelta else 0L
        val wifiTxDelta = if (!activeNetwork.hasEthernet || activeNetwork.hasWifi) nonMobileTxDelta else 0L

        val wifiRxBps = wifiRxDelta / dtSeconds
        val wifiTxBps = wifiTxDelta / dtSeconds
        val mobileRxBps = mobileRxDelta / dtSeconds
        val mobileTxBps = mobileTxDelta / dtSeconds
        val ethRxBps = ethRxDelta / dtSeconds
        val ethTxBps = ethTxDelta / dtSeconds
        // VPN wraps the underlying transport; when VPN is hidden and active we suppress VPN-only traffic
        val vpnSuppress = prefs.hideVpn && activeNetwork.hasVpn && !activeNetwork.hasWifi && !activeNetwork.hasMobile && !activeNetwork.hasEthernet

        val effectiveRxBps = if (vpnSuppress) {
            0.0
        } else {
            (if (!prefs.hideWifi) wifiRxBps else 0.0) +
                (if (!prefs.hideMobile) mobileRxBps else 0.0) +
                (if (!prefs.hideEthernet) ethRxBps else 0.0)
        }
        val effectiveTxBps = if (vpnSuppress) {
            0.0
        } else {
            (if (!prefs.hideWifi) wifiTxBps else 0.0) +
                (if (!prefs.hideMobile) mobileTxBps else 0.0) +
                (if (!prefs.hideEthernet) ethTxBps else 0.0)
        }

        val combinedBps = effectiveRxBps + effectiveTxBps
        val effectiveRxDelta = if (vpnSuppress) 0L else {
            (if (!prefs.hideWifi) wifiRxDelta else 0L) +
                (if (!prefs.hideMobile) mobileRxDelta else 0L) +
                (if (!prefs.hideEthernet) ethRxDelta else 0L)
        }
        val effectiveTxDelta = if (vpnSuppress) 0L else {
            (if (!prefs.hideWifi) wifiTxDelta else 0L) +
                (if (!prefs.hideMobile) mobileTxDelta else 0L) +
                (if (!prefs.hideEthernet) ethTxDelta else 0L)
        }

        sessionDownloadBytes += effectiveRxDelta
        sessionUploadBytes += effectiveTxDelta
        accumPersistDeltaBytes += (effectiveRxDelta + effectiveTxDelta)

        if (combinedBps > peakCombinedBps) peakCombinedBps = combinedBps
        if (effectiveRxBps > peakDownloadBps) peakDownloadBps = effectiveRxBps
        if (effectiveTxBps > peakUploadBps) peakUploadBps = effectiveTxBps

        val interfaces = listOf(
            InterfaceSpeed(
                type = NetworkInterfaceType.WIFI,
                isActive = activeNetwork.hasWifi,
                isHidden = prefs.hideWifi,
                downloadBps = wifiRxBps,
                uploadBps = wifiTxBps
            ),
            InterfaceSpeed(
                type = NetworkInterfaceType.MOBILE,
                isActive = activeNetwork.hasMobile,
                isHidden = prefs.hideMobile,
                downloadBps = mobileRxBps,
                uploadBps = mobileTxBps
            ),
            InterfaceSpeed(
                type = NetworkInterfaceType.ETHERNET,
                isActive = activeNetwork.hasEthernet,
                isHidden = prefs.hideEthernet,
                downloadBps = ethRxBps,
                uploadBps = ethTxBps
            ),
            InterfaceSpeed(
                type = NetworkInterfaceType.VPN,
                isActive = activeNetwork.hasVpn,
                isHidden = prefs.hideVpn,
                downloadBps = if (activeNetwork.hasVpn) effectiveRxBps else 0.0,
                uploadBps = if (activeNetwork.hasVpn) effectiveTxBps else 0.0
            )
        )

        val liveSnapshot = LiveSpeedSnapshot(
            timestampMillis = nowWall,
            combinedBps = combinedBps,
            downloadBps = effectiveRxBps,
            uploadBps = effectiveTxBps,
            wifiDownloadBps = wifiRxBps,
            wifiUploadBps = wifiTxBps,
            mobileDownloadBps = mobileRxBps,
            mobileUploadBps = mobileTxBps,
            sessionDownloadBytes = sessionDownloadBytes,
            sessionUploadBytes = sessionUploadBytes,
            sessionPeakCombinedBps = peakCombinedBps,
            sessionPeakDownloadBps = peakDownloadBps,
            sessionPeakUploadBps = peakUploadBps,
            activeNetwork = activeNetwork,
            interfaces = interfaces,
            isMonitoring = true,
            isTrafficStatsSupported = counters.isSupported,
            allInterfacesHidden = prefs.allInterfacesHidden
        )
        _snapshot.value = liveSnapshot

        val point = LiveSpeedPoint(
            timestampMillis = nowWall,
            downloadBps = effectiveRxBps,
            uploadBps = effectiveTxBps,
            combinedBps = combinedBps,
            activeInterface = activeNetwork.primary.displayName
        )
        _liveHistory.update { list ->
            val updated = list + point
            if (updated.size > MAX_LIVE_POINTS) updated.takeLast(MAX_LIVE_POINTS) else updated
        }

        // Persist to Room at most every 2 seconds (or immediately when activity occurs after idle)
        // so CSV logs and historical charts stay rich without hammering SQLite.
        val sincePersist = nowElapsed - lastPersistMs
        if (sincePersist >= 2000L) {
            trafficRepository.recordSample(
                TrafficSampleEntity(
                    timestampMillis = nowWall,
                    combinedBps = combinedBps.toLong(),
                    downloadBps = effectiveRxBps.toLong(),
                    uploadBps = effectiveTxBps.toLong(),
                    wifiRxBps = wifiRxBps.toLong(),
                    wifiTxBps = wifiTxBps.toLong(),
                    mobileRxBps = mobileRxBps.toLong(),
                    mobileTxBps = mobileTxBps.toLong(),
                    activeInterface = activeNetwork.primary.displayName,
                    deltaBytes = accumPersistDeltaBytes
                )
            )
            lastPersistMs = nowElapsed
            accumPersistDeltaBytes = 0L

            ticksSincePrune++
            if (ticksSincePrune >= 150) {
                ticksSincePrune = 0
                trafficRepository.pruneOlderThanDays(prefs.logRetention.days)
            }
        }
    }

    companion object {
        const val MAX_LIVE_POINTS = 60
    }
}
