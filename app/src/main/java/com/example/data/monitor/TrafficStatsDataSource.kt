package com.example.data.monitor

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.TrafficStats

data class RawTrafficCounters(
    val totalRxBytes: Long,
    val totalTxBytes: Long,
    val mobileRxBytes: Long,
    val mobileTxBytes: Long,
    val isSupported: Boolean
)

class TrafficStatsDataSource(private val context: Context) {

    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    fun readCounters(): RawTrafficCounters {
        val totalRx = TrafficStats.getTotalRxBytes()
        val totalTx = TrafficStats.getTotalTxBytes()
        val mobileRx = TrafficStats.getMobileRxBytes()
        val mobileTx = TrafficStats.getMobileTxBytes()

        val supported = totalRx != TrafficStats.UNSUPPORTED.toLong() &&
            totalTx != TrafficStats.UNSUPPORTED.toLong()

        return RawTrafficCounters(
            totalRxBytes = if (totalRx >= 0L) totalRx else 0L,
            totalTxBytes = if (totalTx >= 0L) totalTx else 0L,
            mobileRxBytes = if (mobileRx >= 0L) mobileRx else 0L,
            mobileTxBytes = if (mobileTx >= 0L) mobileTx else 0L,
            isSupported = supported
        )
    }

    fun readActiveNetworkState(): ActiveNetworkState {
        val cm = connectivityManager ?: return ActiveNetworkState()
        val activeNetwork = cm.activeNetwork
        val capabilities = activeNetwork?.let { cm.getNetworkCapabilities(it) }

        val hasWifi = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val hasMobile = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
        val hasEthernet = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true
        val hasVpn = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        val hasInternet = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true

        val primary = when {
            hasWifi -> NetworkInterfaceType.WIFI
            hasEthernet -> NetworkInterfaceType.ETHERNET
            hasMobile -> NetworkInterfaceType.MOBILE
            hasVpn -> NetworkInterfaceType.VPN
            hasInternet -> NetworkInterfaceType.WIFI
            else -> NetworkInterfaceType.NONE
        }

        return ActiveNetworkState(
            primary = primary,
            hasWifi = hasWifi,
            hasMobile = hasMobile,
            hasEthernet = hasEthernet,
            hasVpn = hasVpn,
            isConnected = capabilities != null && (hasInternet || hasWifi || hasMobile || hasEthernet || hasVpn)
        )
    }
}
