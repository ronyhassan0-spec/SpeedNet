package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material.icons.rounded.VpnLock
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.prefs.DataLimitDisconnectAction
import com.example.data.prefs.IndicatorColorPreset
import com.example.data.prefs.LogRetentionDays
import com.example.data.prefs.RefreshIntervalOption
import com.example.data.prefs.UserPreferences
import com.example.data.prefs.ViewMode
import com.example.domain.DataLimitStatus
import com.example.domain.SpeedFormatter
import com.example.ui.components.DataLimitSettingsCard
import com.example.ui.components.SegmentedOptionRow
import com.example.ui.components.TelemetryCard
import com.example.ui.theme.LocalNetPulseColors
import com.example.ui.theme.TabularNumberStyle

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    currentSpeedBps: Double,
    savedLogCount: Int,
    onToggleQuickPanel: (Boolean) -> Unit,
    onToggleLockScreen: (Boolean) -> Unit,
    onToggleAutoStart: (Boolean) -> Unit,
    onSetViewMode: (ViewMode) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onSelectIndicatorColor: (IndicatorColorPreset) -> Unit,
    onSelectRefreshInterval: (RefreshIntervalOption) -> Unit,
    onToggleHideWifi: (Boolean) -> Unit,
    onToggleHideMobile: (Boolean) -> Unit,
    onToggleHideEthernet: (Boolean) -> Unit,
    onToggleHideVpn: (Boolean) -> Unit,
    onSelectRetention: (LogRetentionDays) -> Unit,
    onExportCsv: () -> Unit,
    onClearLogs: () -> Unit,
    dataLimitStatus: DataLimitStatus,
    onToggleDataLimit: (Boolean) -> Unit,
    onSelectDataLimitBytes: (Long) -> Unit,
    onToggleSpeedAware: (Boolean) -> Unit,
    onSelectLeadSeconds: (Int) -> Unit,
    onToggleLimitPopup: (Boolean) -> Unit,
    onSelectDisconnectAction: (DataLimitDisconnectAction) -> Unit,
    onToggleAutoOpenPanel: (Boolean) -> Unit,
    onTestLimitAlert: () -> Unit,
    onResetDataUsage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val customColors = LocalNetPulseColors.current
    var showClearDialog by remember { mutableStateOf(false) }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(stringResource(R.string.stats_clear_dialog_title)) },
            text = { Text(stringResource(R.string.stats_clear_dialog_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearLogs()
                    }
                ) {
                    Text(
                        text = stringResource(R.string.stats_confirm_clear),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(R.string.stats_cancel))
                }
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.settings_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Live Indicator Color Preview Banner
            item {
                val previewSpeed = SpeedFormatter.formatSpeed(
                    if (currentSpeedBps > 0.0) currentSpeedBps else 12_400_000.0
                )
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = customColors.indicatorSoft,
                    border = BorderStroke(1.dp, customColors.indicator.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "INDICATOR PREVIEW",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${preferences.indicatorColor.label} · ${preferences.viewMode.name.lowercase().replaceFirstChar { it.uppercase() }} · ${preferences.refreshInterval.label}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = previewSpeed.numberText,
                                style = TabularNumberStyle.copy(
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = customColors.indicator
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = previewSpeed.unit,
                                style = TabularNumberStyle.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = customColors.indicator.copy(alpha = 0.85f),
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                    }
                }
            }

            // Quick Panel & Notification Section
            item {
                SectionHeader(stringResource(R.string.settings_section_quick_panel))
                TelemetryCard {
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_quick_panel_toggle),
                        subtitle = stringResource(R.string.settings_quick_panel_desc),
                        checked = preferences.quickPanelEnabled,
                        onCheckedChange = onToggleQuickPanel,
                        testTag = "setting_quick_panel_switch"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SegmentedOptionRow(
                        options = listOf(false, true),
                        selected = preferences.quickPanelEnabled,
                        labelOf = { if (it) "Status Bar · ON" else "Status Bar · OFF" },
                        tagOf = { if (it) "settings_status_bar_on" else "settings_status_bar_off" },
                        onSelect = onToggleQuickPanel
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_lock_screen_toggle),
                        subtitle = stringResource(R.string.settings_lock_screen_desc),
                        checked = preferences.showOnLockScreen,
                        onCheckedChange = onToggleLockScreen,
                        testTag = "setting_lock_screen_switch"
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_auto_start_toggle),
                        subtitle = stringResource(R.string.settings_auto_start_desc),
                        checked = preferences.autoStartOnLaunch,
                        onCheckedChange = onToggleAutoStart,
                        testTag = "setting_auto_start_switch"
                    )
                }
            }

            // Data Limit & Smart Speed-Aware Alert Section
            item {
                SectionHeader(stringResource(R.string.limit_title))
                DataLimitSettingsCard(
                    preferences = preferences,
                    status = dataLimitStatus,
                    onToggleEnabled = onToggleDataLimit,
                    onSelectLimitBytes = onSelectDataLimitBytes,
                    onToggleSpeedAware = onToggleSpeedAware,
                    onSelectLeadSeconds = onSelectLeadSeconds,
                    onTogglePopupEnabled = onToggleLimitPopup,
                    onSelectDisconnectAction = onSelectDisconnectAction,
                    onToggleAutoOpenPanel = onToggleAutoOpenPanel,
                    onTestAlert = onTestLimitAlert,
                    onResetUsage = onResetDataUsage
                )
            }

            // Display & Custom Indicator Color Theme
            item {
                SectionHeader(stringResource(R.string.settings_section_display))
                TelemetryCard {
                    Text(
                        text = stringResource(R.string.settings_view_mode_label),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SegmentedOptionRow(
                        options = listOf(ViewMode.COMPACT, ViewMode.DETAIL),
                        selected = preferences.viewMode,
                        labelOf = { if (it == ViewMode.COMPACT) "Compact" else "Detail" },
                        tagOf = { "setting_view_mode_${it.storageKey}" },
                        onSelect = onSetViewMode
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)

                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_dark_theme_toggle),
                        subtitle = stringResource(R.string.settings_dark_theme_desc),
                        checked = preferences.darkInstrumentTheme,
                        onCheckedChange = onToggleDarkTheme,
                        testTag = "setting_dark_theme_switch"
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)

                    Text(
                        text = stringResource(R.string.settings_color_theme_label),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.settings_color_theme_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    IndicatorColorSwatchGrid(
                        selected = preferences.indicatorColor,
                        isDark = preferences.darkInstrumentTheme,
                        onSelect = onSelectIndicatorColor
                    )
                }
            }

            // Refresh Interval
            item {
                SectionHeader(stringResource(R.string.settings_section_sampling))
                TelemetryCard {
                    Text(
                        text = stringResource(R.string.settings_refresh_interval_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SegmentedOptionRow(
                        options = RefreshIntervalOption.entries,
                        selected = preferences.refreshInterval,
                        labelOf = { it.label },
                        tagOf = { "setting_refresh_${it.millis}" },
                        onSelect = onSelectRefreshInterval
                    )
                }
            }

            // Hide Specific Network Interfaces
            item {
                SectionHeader(stringResource(R.string.settings_section_interfaces))
                TelemetryCard {
                    Text(
                        text = stringResource(R.string.settings_interfaces_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    InterfaceSwitchRow(
                        icon = Icons.Rounded.Wifi,
                        title = stringResource(R.string.settings_hide_wifi),
                        checked = preferences.hideWifi,
                        onCheckedChange = onToggleHideWifi,
                        testTag = "setting_hide_wifi_switch"
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    InterfaceSwitchRow(
                        icon = Icons.Rounded.CellTower,
                        title = stringResource(R.string.settings_hide_mobile),
                        checked = preferences.hideMobile,
                        onCheckedChange = onToggleHideMobile,
                        testTag = "setting_hide_mobile_switch"
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    InterfaceSwitchRow(
                        icon = Icons.Rounded.SettingsEthernet,
                        title = stringResource(R.string.settings_hide_ethernet),
                        checked = preferences.hideEthernet,
                        onCheckedChange = onToggleHideEthernet,
                        testTag = "setting_hide_ethernet_switch"
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    InterfaceSwitchRow(
                        icon = Icons.Rounded.VpnLock,
                        title = stringResource(R.string.settings_hide_vpn),
                        checked = preferences.hideVpn,
                        onCheckedChange = onToggleHideVpn,
                        testTag = "setting_hide_vpn_switch"
                    )
                }
            }

            // Traffic Logs & Export
            item {
                SectionHeader(stringResource(R.string.settings_section_data))
                TelemetryCard {
                    Text(
                        text = stringResource(R.string.settings_retention_label),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SegmentedOptionRow(
                        options = LogRetentionDays.entries,
                        selected = preferences.logRetention,
                        labelOf = { it.label },
                        tagOf = { "setting_retention_${it.days}" },
                        onSelect = onSelectRetention
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)

                    SettingsActionRow(
                        icon = Icons.Rounded.FileDownload,
                        title = stringResource(R.string.settings_export_row_title),
                        subtitle = "$savedLogCount recorded samples ready",
                        onClick = onExportCsv,
                        tint = customColors.indicator,
                        testTag = "settings_export_csv_row"
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)

                    SettingsActionRow(
                        icon = Icons.Rounded.DeleteOutline,
                        title = stringResource(R.string.settings_clear_row_title),
                        subtitle = stringResource(R.string.settings_clear_row_desc),
                        onClick = { showClearDialog = true },
                        tint = MaterialTheme.colorScheme.error,
                        enabled = savedLogCount > 0,
                        testTag = "settings_clear_logs_row"
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
    )
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val customColors = LocalNetPulseColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = if (customColors.isDark) Color(0xFF06101B) else Color.White,
                checkedTrackColor = customColors.indicator
            )
        )
    }
}

@Composable
private fun InterfaceSwitchRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val customColors = LocalNetPulseColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) MaterialTheme.colorScheme.onSurfaceVariant else customColors.indicator,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = if (customColors.isDark) Color(0xFF06101B) else Color.White,
                checkedTrackColor = customColors.indicator
            )
        )
    }
}

@Composable
private fun IndicatorColorSwatchGrid(
    selected: IndicatorColorPreset,
    isDark: Boolean,
    onSelect: (IndicatorColorPreset) -> Unit
) {
    val rows = IndicatorColorPreset.entries.chunked(3)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { rowPresets ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowPresets.forEach { preset ->
                    val swatchColor = Color(if (isDark) preset.darkHex else preset.lightHex)
                    val isSelected = preset == selected
                    val cdText = stringResource(R.string.cd_color_swatch, preset.label)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isSelected) swatchColor.copy(alpha = 0.16f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            )
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) swatchColor else Color.Transparent,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable(role = Role.RadioButton) { onSelect(preset) }
                            .semantics { contentDescription = cdText }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("color_theme_${preset.storageKey}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(swatchColor),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = if (preset == IndicatorColorPreset.FROST && isDark) Color(0xFF06101B) else Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    tint: Color,
    testTag: String,
    enabled: Boolean = true
) {
    val alpha = if (enabled) 1f else 0.45f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled) { onClick() }
            .testTag(testTag)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint.copy(alpha = alpha),
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha)
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha)
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha)
        )
    }
}
