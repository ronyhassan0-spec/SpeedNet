package com.example.data.monitor

enum class NetworkInterfaceType(val displayName: String) {
    WIFI("Wi-Fi"),
    MOBILE("Mobile"),
    ETHERNET("Ethernet"),
    VPN("VPN"),
    NONE("Offline")
}

data class ActiveNetworkState(
    val primary: NetworkInterfaceType = NetworkInterfaceType.NONE,
    val hasWifi: Boolean = false,
    val hasMobile: Boolean = false,
    val hasEthernet: Boolean = false,
    val hasVpn: Boolean = false,
    val isConnected: Boolean = false
)

data class InterfaceSpeed(
    val type: NetworkInterfaceType,
    val isActive: Boolean,
    val isHidden: Boolean,
    val downloadBps: Double,
    val uploadBps: Double
) {
    val combinedBps: Double get() = downloadBps + uploadBps
}

data class LiveSpeedPoint(
    val timestampMillis: Long,
    val downloadBps: Double,
    val uploadBps: Double,
    val combinedBps: Double,
    val activeInterface: String
)

data class LiveSpeedSnapshot(
    val timestampMillis: Long = System.currentTimeMillis(),
    val combinedBps: Double = 0.0,
    val downloadBps: Double = 0.0,
    val uploadBps: Double = 0.0,
    val wifiDownloadBps: Double = 0.0,
    val wifiUploadBps: Double = 0.0,
    val mobileDownloadBps: Double = 0.0,
    val mobileUploadBps: Double = 0.0,
    val sessionDownloadBytes: Long = 0L,
    val sessionUploadBytes: Long = 0L,
    val sessionPeakCombinedBps: Double = 0.0,
    val sessionPeakDownloadBps: Double = 0.0,
    val sessionPeakUploadBps: Double = 0.0,
    val activeNetwork: ActiveNetworkState = ActiveNetworkState(),
    val interfaces: List<InterfaceSpeed> = emptyList(),
    val isMonitoring: Boolean = true,
    val isTrafficStatsSupported: Boolean = true,
    val allInterfacesHidden: Boolean = false
) {
    val sessionTotalBytes: Long get() = sessionDownloadBytes + sessionUploadBytes
}
