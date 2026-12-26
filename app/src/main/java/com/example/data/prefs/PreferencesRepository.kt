package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.DataLimitEvaluator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.netPulseDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "netpulse_preferences"
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val QUICK_PANEL_ENABLED = booleanPreferencesKey("quick_panel_enabled")
        val SHOW_ON_LOCK_SCREEN = booleanPreferencesKey("show_on_lock_screen")
        val AUTO_START_ON_LAUNCH = booleanPreferencesKey("auto_start_on_launch")
        val VIEW_MODE = stringPreferencesKey("view_mode")
        val DARK_INSTRUMENT_THEME = booleanPreferencesKey("dark_instrument_theme")
        val INDICATOR_COLOR = stringPreferencesKey("indicator_color")
        val REFRESH_INTERVAL_MS = longPreferencesKey("refresh_interval_ms")
        val HIDE_WIFI = booleanPreferencesKey("hide_wifi")
        val HIDE_MOBILE = booleanPreferencesKey("hide_mobile")
        val HIDE_ETHERNET = booleanPreferencesKey("hide_ethernet")
        val HIDE_VPN = booleanPreferencesKey("hide_vpn")
        val LOG_RETENTION_DAYS = intPreferencesKey("log_retention_days")

        // Data Limit & Alert keys
        val DATA_LIMIT_ENABLED = booleanPreferencesKey("data_limit_enabled")
        val DATA_LIMIT_BYTES = longPreferencesKey("data_limit_bytes")
        val DATA_LIMIT_SPEED_AWARE = booleanPreferencesKey("data_limit_speed_aware")
        val DATA_LIMIT_WARNING_PERCENT = intPreferencesKey("data_limit_warning_percent")
        val DATA_LIMIT_LEAD_SECONDS = intPreferencesKey("data_limit_lead_seconds")
        val DATA_LIMIT_POPUP_ENABLED = booleanPreferencesKey("data_limit_popup_enabled")
        val DATA_LIMIT_DISCONNECT_ACTION = stringPreferencesKey("data_limit_disconnect_action")
        val DATA_LIMIT_AUTO_OPEN_PANEL = booleanPreferencesKey("data_limit_auto_open_panel")
    }

    val preferences: Flow<UserPreferences> = context.netPulseDataStore.data.map { prefs ->
        UserPreferences(
            quickPanelEnabled = prefs[Keys.QUICK_PANEL_ENABLED] ?: false,
            showOnLockScreen = prefs[Keys.SHOW_ON_LOCK_SCREEN] ?: true,
            autoStartOnLaunch = prefs[Keys.AUTO_START_ON_LAUNCH] ?: true,
            viewMode = ViewMode.fromKey(prefs[Keys.VIEW_MODE]),
            darkInstrumentTheme = prefs[Keys.DARK_INSTRUMENT_THEME] ?: true,
            indicatorColor = IndicatorColorPreset.fromKey(prefs[Keys.INDICATOR_COLOR]),
            refreshInterval = RefreshIntervalOption.fromMillis(prefs[Keys.REFRESH_INTERVAL_MS]),
            hideWifi = prefs[Keys.HIDE_WIFI] ?: false,
            hideMobile = prefs[Keys.HIDE_MOBILE] ?: false,
            hideEthernet = prefs[Keys.HIDE_ETHERNET] ?: false,
            hideVpn = prefs[Keys.HIDE_VPN] ?: false,
            logRetention = LogRetentionDays.fromDays(prefs[Keys.LOG_RETENTION_DAYS]),
            dataLimitEnabled = prefs[Keys.DATA_LIMIT_ENABLED] ?: false,
            dataLimitBytes = prefs[Keys.DATA_LIMIT_BYTES] ?: DataLimitEvaluator.DEFAULT_LIMIT_BYTES,
            dataLimitSpeedAware = prefs[Keys.DATA_LIMIT_SPEED_AWARE] ?: true,
            dataLimitWarningPercent = prefs[Keys.DATA_LIMIT_WARNING_PERCENT] ?: 96,
            dataLimitLeadSeconds = prefs[Keys.DATA_LIMIT_LEAD_SECONDS] ?: 18,
            dataLimitPopupEnabled = prefs[Keys.DATA_LIMIT_POPUP_ENABLED] ?: true,
            dataLimitDisconnectAction = DataLimitDisconnectAction.fromKey(prefs[Keys.DATA_LIMIT_DISCONNECT_ACTION]),
            dataLimitAutoOpenPanel = prefs[Keys.DATA_LIMIT_AUTO_OPEN_PANEL] ?: false
        )
    }

    suspend fun setQuickPanelEnabled(enabled: Boolean) {
        context.netPulseDataStore.edit { it[Keys.QUICK_PANEL_ENABLED] = enabled }
    }

    suspend fun setShowOnLockScreen(enabled: Boolean) {
        context.netPulseDataStore.edit { it[Keys.SHOW_ON_LOCK_SCREEN] = enabled }
    }

    suspend fun setAutoStartOnLaunch(enabled: Boolean) {
        context.netPulseDataStore.edit { it[Keys.AUTO_START_ON_LAUNCH] = enabled }
    }

    suspend fun setViewMode(mode: ViewMode) {
        context.netPulseDataStore.edit { it[Keys.VIEW_MODE] = mode.storageKey }
    }

    suspend fun setDarkInstrumentTheme(enabled: Boolean) {
        context.netPulseDataStore.edit { it[Keys.DARK_INSTRUMENT_THEME] = enabled }
    }

    suspend fun setIndicatorColor(preset: IndicatorColorPreset) {
        context.netPulseDataStore.edit { it[Keys.INDICATOR_COLOR] = preset.storageKey }
    }

    suspend fun setRefreshInterval(option: RefreshIntervalOption) {
        context.netPulseDataStore.edit { it[Keys.REFRESH_INTERVAL_MS] = option.millis }
    }

    suspend fun setHideWifi(hide: Boolean) {
        context.netPulseDataStore.edit { it[Keys.HIDE_WIFI] = hide }
    }

    suspend fun setHideMobile(hide: Boolean) {
        context.netPulseDataStore.edit { it[Keys.HIDE_MOBILE] = hide }
    }

    suspend fun setHideEthernet(hide: Boolean) {
        context.netPulseDataStore.edit { it[Keys.HIDE_ETHERNET] = hide }
    }

    suspend fun setHideVpn(hide: Boolean) {
        context.netPulseDataStore.edit { it[Keys.HIDE_VPN] = hide }
    }

    suspend fun setLogRetention(retention: LogRetentionDays) {
        context.netPulseDataStore.edit { it[Keys.LOG_RETENTION_DAYS] = retention.days }
    }

    suspend fun setDataLimitEnabled(enabled: Boolean) {
        context.netPulseDataStore.edit { it[Keys.DATA_LIMIT_ENABLED] = enabled }
    }

    suspend fun setDataLimitBytes(bytes: Long) {
        context.netPulseDataStore.edit { it[Keys.DATA_LIMIT_BYTES] = bytes.coerceAtLeast(10L * DataLimitEvaluator.ONE_MB_BYTES) }
    }

    suspend fun setDataLimitSpeedAware(enabled: Boolean) {
        context.netPulseDataStore.edit { it[Keys.DATA_LIMIT_SPEED_AWARE] = enabled }
    }

    suspend fun setDataLimitWarningPercent(percent: Int) {
        context.netPulseDataStore.edit { it[Keys.DATA_LIMIT_WARNING_PERCENT] = percent.coerceIn(70, 99) }
    }

    suspend fun setDataLimitLeadSeconds(seconds: Int) {
        context.netPulseDataStore.edit { it[Keys.DATA_LIMIT_LEAD_SECONDS] = seconds.coerceIn(5, 60) }
    }

    suspend fun setDataLimitPopupEnabled(enabled: Boolean) {
        context.netPulseDataStore.edit { it[Keys.DATA_LIMIT_POPUP_ENABLED] = enabled }
    }

    suspend fun setDataLimitDisconnectAction(action: DataLimitDisconnectAction) {
        context.netPulseDataStore.edit { it[Keys.DATA_LIMIT_DISCONNECT_ACTION] = action.storageKey }
    }

    suspend fun setDataLimitAutoOpenPanel(enabled: Boolean) {
        context.netPulseDataStore.edit { it[Keys.DATA_LIMIT_AUTO_OPEN_PANEL] = enabled }
    }
}
