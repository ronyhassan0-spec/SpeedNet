package com.example.util

import android.content.Context
import android.content.Intent
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.Settings
import com.example.data.prefs.DataLimitDisconnectAction

sealed interface DisconnectExecutionResult {
    data object WifiTurnedOffDirectly : DisconnectExecutionResult
    data class OpenedSystemPanel(val label: String) : DisconnectExecutionResult
    data class Failed(val reason: String) : DisconnectExecutionResult
}

object NetworkControlHelper {

    fun buildDisconnectIntent(context: Context, action: DataLimitDisconnectAction): Intent {
        return when (action) {
            DataLimitDisconnectAction.DISCONNECT_WIFI -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    Intent(Settings.Panel.ACTION_WIFI)
                } else {
                    Intent(Settings.ACTION_WIFI_SETTINGS)
                }
            }
            DataLimitDisconnectAction.INTERNET_PANEL -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
                } else {
                    Intent(Settings.ACTION_WIRELESS_SETTINGS)
                }
            }
            DataLimitDisconnectAction.DATA_SETTINGS -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    Intent(Settings.ACTION_DATA_USAGE_SETTINGS)
                } else {
                    Intent(Settings.ACTION_WIRELESS_SETTINGS)
                }
            }
            DataLimitDisconnectAction.ALERT_ONLY -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
                } else {
                    Intent(Settings.ACTION_WIFI_SETTINGS)
                }
            }
        }.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    @Suppress("DEPRECATION")
    fun executeDisconnectAction(
        context: Context,
        action: DataLimitDisconnectAction
    ): DisconnectExecutionResult {
        if (action == DataLimitDisconnectAction.DISCONNECT_WIFI && Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            if (wifiManager != null) {
                val turnedOff = runCatching { wifiManager.setWifiEnabled(false) }.getOrDefault(false)
                if (turnedOff) {
                    return DisconnectExecutionResult.WifiTurnedOffDirectly
                }
            }
        }

        val intent = buildDisconnectIntent(context, action)
        return runCatching {
            context.startActivity(intent)
            val label = when (action) {
                DataLimitDisconnectAction.DISCONNECT_WIFI -> "Wi-Fi Panel"
                DataLimitDisconnectAction.DATA_SETTINGS -> "Data Usage Settings"
                else -> "Internet Panel"
            }
            DisconnectExecutionResult.OpenedSystemPanel(label)
        }.getOrElse {
            runCatching {
                val fallback = Intent(Settings.ACTION_WIRELESS_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
                DisconnectExecutionResult.OpenedSystemPanel("Network Settings")
            }.getOrElse {
                DisconnectExecutionResult.Failed("Could not open network disconnect settings.")
            }
        }
    }
}
