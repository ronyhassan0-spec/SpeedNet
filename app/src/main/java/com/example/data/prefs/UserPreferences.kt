package com.example.data.prefs

import com.example.domain.DataLimitEvaluator

enum class ViewMode(val storageKey: String) {
    COMPACT("compact"),
    DETAIL("detail");

    companion object {
        fun fromKey(key: String?): ViewMode =
            entries.firstOrNull { it.storageKey == key } ?: DETAIL
    }
}

enum class IndicatorColorPreset(
    val storageKey: String,
    val label: String,
    val darkHex: Long,
    val lightHex: Long
) {
    CYAN("cyan", "Cyan", 0xFF00E5FF, 0xFF00838F),
    EMERALD("emerald", "Emerald", 0xFF00E676, 0xFF1B873F),
    AMBER("amber", "Amber", 0xFFFFB300, 0xFFD96B00),
    CORAL("coral", "Coral", 0xFFFF5A5F, 0xFFC62828),
    VIOLET("violet", "Violet", 0xFFB388FF, 0xFF5E35B1),
    FROST("frost", "Frost", 0xFFF1F5F9, 0xFF0F172A);

    companion object {
        fun fromKey(key: String?): IndicatorColorPreset =
            entries.firstOrNull { it.storageKey == key } ?: CYAN
    }
}

enum class RefreshIntervalOption(val millis: Long, val label: String) {
    FAST_500(500L, "0.5s"),
    STANDARD_1000(1000L, "1s"),
    BALANCED_2000(2000L, "2s"),
    SAVER_5000(5000L, "5s");

    companion object {
        fun fromMillis(millis: Long?): RefreshIntervalOption =
            entries.firstOrNull { it.millis == millis } ?: STANDARD_1000
    }
}

enum class LogRetentionDays(val days: Int, val label: String) {
    ONE_DAY(1, "1 Day"),
    SEVEN_DAYS(7, "7 Days"),
    THIRTY_DAYS(30, "30 Days");

    companion object {
        fun fromDays(days: Int?): LogRetentionDays =
            entries.firstOrNull { it.days == days } ?: SEVEN_DAYS
    }
}

enum class DataLimitDisconnectAction(
    val storageKey: String,
    val label: String,
    val description: String
) {
    ALERT_ONLY(
        storageKey = "alert_only",
        label = "Alert Only",
        description = "Popup notification & banner only"
    ),
    DISCONNECT_WIFI(
        storageKey = "disconnect_wifi",
        label = "Turn Off Wi-Fi",
        description = "Disable Wi-Fi (or open Wi-Fi panel on Android 10+)"
    ),
    INTERNET_PANEL(
        storageKey = "internet_panel",
        label = "Turn Off Internet",
        description = "Open Internet panel for Wi-Fi & mobile data"
    ),
    DATA_SETTINGS(
        storageKey = "data_settings",
        label = "Data Usage Cutoff",
        description = "Open system Data Usage controls"
    );

    companion object {
        fun fromKey(key: String?): DataLimitDisconnectAction =
            entries.firstOrNull { it.storageKey == key } ?: ALERT_ONLY
    }
}

data class UserPreferences(
    val quickPanelEnabled: Boolean = false,
    val showOnLockScreen: Boolean = true,
    val autoStartOnLaunch: Boolean = true,
    val viewMode: ViewMode = ViewMode.DETAIL,
    val darkInstrumentTheme: Boolean = true,
    val indicatorColor: IndicatorColorPreset = IndicatorColorPreset.CYAN,
    val refreshInterval: RefreshIntervalOption = RefreshIntervalOption.STANDARD_1000,
    val hideWifi: Boolean = false,
    val hideMobile: Boolean = false,
    val hideEthernet: Boolean = false,
    val hideVpn: Boolean = false,
    val logRetention: LogRetentionDays = LogRetentionDays.SEVEN_DAYS,
    // Smart speed-aware Data Limit & Disconnect options
    val dataLimitEnabled: Boolean = false,
    val dataLimitBytes: Long = DataLimitEvaluator.DEFAULT_LIMIT_BYTES,
    val dataLimitSpeedAware: Boolean = true,
    val dataLimitWarningPercent: Int = 96,
    val dataLimitLeadSeconds: Int = 18,
    val dataLimitPopupEnabled: Boolean = true,
    val dataLimitDisconnectAction: DataLimitDisconnectAction = DataLimitDisconnectAction.INTERNET_PANEL,
    val dataLimitAutoOpenPanel: Boolean = false
) {
    val allInterfacesHidden: Boolean
        get() = hideWifi && hideMobile && hideEthernet && hideVpn
}
