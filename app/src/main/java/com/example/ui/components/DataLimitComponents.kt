package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.prefs.DataLimitDisconnectAction
import com.example.data.prefs.UserPreferences
import com.example.domain.DataLimitEvaluator
import com.example.domain.DataLimitStage
import com.example.domain.DataLimitStatus
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.LocalNetPulseColors
import com.example.ui.theme.TabularNumberStyle
import com.example.ui.theme.WarningAmber
import java.util.Locale

@Composable
fun DataLimitTopAlertBanner(
    status: DataLimitStatus?,
    isPreview: Boolean,
    disconnectAction: DataLimitDisconnectAction,
    onDisconnectClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visible = status != null &&
        (status.stage == DataLimitStage.APPROACHING || status.stage == DataLimitStage.REACHED)

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = modifier
    ) {
        if (status == null) return@AnimatedVisibility
        val isReached = status.stage == DataLimitStage.REACHED
        val accent = if (isReached) DangerCoral else WarningAmber
        val usedText = DataLimitEvaluator.formatPreciseBytes(status.usedBytes)
        val limitText = DataLimitEvaluator.formatPreciseBytes(status.limitBytes)
        val etaText = DataLimitEvaluator.formatEta(status.estimatedSecondsToLimit)
        val speedPart = if (status.downloadMbps >= 0.5) {
            String.format(Locale.US, " · ~%.0f Mbps", status.downloadMbps)
        } else {
            ""
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .testTag("data_limit_top_banner"),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, accent.copy(alpha = 0.75f)),
            shadowElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .background(accent.copy(alpha = 0.12f))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (isReached) Icons.Rounded.WifiOff else Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = when {
                                    isPreview -> "Preview: Approaching Data Limit"
                                    isReached -> "Data Limit Reached!"
                                    else -> "Approaching Data Limit"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = accent
                            )
                            Text(
                                text = "$usedText / $limitText$speedPart" +
                                    if (!isReached) " · $etaText left" else "",
                                style = TabularNumberStyle.copy(fontSize = 12.sp),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("dismiss_limit_banner_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.limit_action_dismiss),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onDisconnectClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = Color(0xFF0A0F18)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("banner_disconnect_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WifiOff,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when (disconnectAction) {
                                DataLimitDisconnectAction.DISCONNECT_WIFI -> "Turn Off Wi-Fi"
                                DataLimitDisconnectAction.DATA_SETTINGS -> "Data Settings"
                                else -> "Turn Off Internet"
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(stringResource(R.string.limit_action_dismiss))
                    }
                }
            }
        }
    }
}

@Composable
fun DataLimitProgressBar(
    status: DataLimitStatus,
    modifier: Modifier = Modifier
) {
    val customColors = LocalNetPulseColors.current
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val barColor = when (status.stage) {
        DataLimitStage.REACHED -> DangerCoral
        DataLimitStage.APPROACHING -> WarningAmber
        else -> customColors.indicator
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
    ) {
        val h = size.height
        val w = size.width
        val radius = CornerRadius(h / 2f, h / 2f)

        drawRoundRect(
            color = trackColor,
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = radius
        )

        val fillW = (w * status.progressFraction).coerceIn(0f, w)
        if (fillW > 0f) {
            drawRoundRect(
                color = barColor,
                topLeft = Offset.Zero,
                size = Size(fillW, h),
                cornerRadius = radius
            )
        }

        // Pre-warning marker tick (e.g., 4.80 GB on 5.00 GB)
        val warnX = (w * status.warningFraction).coerceIn(2.dp.toPx(), w - 2.dp.toPx())
        drawLine(
            color = WarningAmber,
            start = Offset(warnX, -2.dp.toPx()),
            end = Offset(warnX, h + 2.dp.toPx()),
            strokeWidth = 2.5.dp.toPx()
        )
    }
}

@Composable
fun MeterDataLimitSummaryCard(
    status: DataLimitStatus,
    preferences: UserPreferences,
    onOpenSettings: () -> Unit,
    onResetUsage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val customColors = LocalNetPulseColors.current
    val accent = when (status.stage) {
        DataLimitStage.REACHED -> DangerCoral
        DataLimitStage.APPROACHING -> WarningAmber
        DataLimitStage.SAFE -> customColors.indicator
        DataLimitStage.DISABLED -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    TelemetryCard(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable { onOpenSettings() }
            .testTag("meter_data_limit_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.DataUsage,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Data Limit",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = accent.copy(alpha = 0.14f)
            ) {
                Text(
                    text = when (status.stage) {
                        DataLimitStage.REACHED -> "REACHED"
                        DataLimitStage.APPROACHING -> "ALERT"
                        DataLimitStage.SAFE -> "ACTIVE"
                        DataLimitStage.DISABLED -> "OFF"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = accent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (!preferences.dataLimitEnabled) {
            Text(
                text = "Tap to configure a data cap, speed-aware alert & disconnect action.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            val usedText = DataLimitEvaluator.formatPreciseBytes(status.usedBytes)
            val limitText = DataLimitEvaluator.formatPreciseBytes(status.limitBytes)
            val warnText = DataLimitEvaluator.formatPreciseBytes(status.warningThresholdBytes)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = "$usedText / $limitText",
                    style = TabularNumberStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                    color = accent
                )
                Text(
                    text = "Alert @ $warnText",
                    style = TabularNumberStyle.copy(fontSize = 12.sp),
                    color = WarningAmber
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            DataLimitProgressBar(status = status)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (status.estimatedSecondsToLimit != null) {
                        "ETA ${DataLimitEvaluator.formatEta(status.estimatedSecondsToLimit)} · ${preferences.dataLimitDisconnectAction.label}"
                    } else {
                        "Action: ${preferences.dataLimitDisconnectAction.label}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(
                    onClick = onResetUsage,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.limit_reset_usage), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
fun DataLimitSettingsCard(
    preferences: UserPreferences,
    status: DataLimitStatus,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectLimitBytes: (Long) -> Unit,
    onToggleSpeedAware: (Boolean) -> Unit,
    onSelectLeadSeconds: (Int) -> Unit,
    onTogglePopupEnabled: (Boolean) -> Unit,
    onSelectDisconnectAction: (DataLimitDisconnectAction) -> Unit,
    onToggleAutoOpenPanel: (Boolean) -> Unit,
    onTestAlert: () -> Unit,
    onResetUsage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val customColors = LocalNetPulseColors.current
    var showCustomDialog by remember { mutableStateOf(false) }
    var submenuExpanded by remember { mutableStateOf(true) }

    if (showCustomDialog) {
        CustomDataLimitDialog(
            currentLimitBytes = preferences.dataLimitBytes,
            onDismiss = { showCustomDialog = false },
            onConfirm = { newBytes ->
                showCustomDialog = false
                onSelectLimitBytes(newBytes)
            }
        )
    }

    // Example calculation preview at ~90 Mbps so user immediately understands the smart pre-warning!
    val example90Mbps = DataLimitEvaluator.evaluate(
        enabled = true,
        usedBytes = status.usedBytes,
        limitBytes = preferences.dataLimitBytes,
        downloadBps = 90_000_000.0 / 8.0,
        speedAware = preferences.dataLimitSpeedAware,
        warningPercent = preferences.dataLimitWarningPercent,
        leadSeconds = preferences.dataLimitLeadSeconds
    )

    TelemetryCard(modifier = modifier) {
        // Master ON / OFF toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clickable(role = Role.Switch) { onToggleEnabled(!preferences.dataLimitEnabled) }
                .testTag("setting_data_limit_switch"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = stringResource(R.string.limit_enable_toggle),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.limit_enable_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = preferences.dataLimitEnabled,
                onCheckedChange = onToggleEnabled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = if (customColors.isDark) Color(0xFF06101B) else Color.White,
                    checkedTrackColor = customColors.indicator
                )
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Live preview bar showing 5.00 GB cap -> warns at 4.80 GB @ 90 Mbps
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = customColors.indicatorSoft,
            border = BorderStroke(1.dp, customColors.indicator.copy(alpha = 0.35f))
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                val limitText = DataLimitEvaluator.formatPreciseBytes(preferences.dataLimitBytes)
                val warn90Text = DataLimitEvaluator.formatPreciseBytes(example90Mbps.warningThresholdBytes)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Cap: $limitText",
                        style = TabularNumberStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                        color = customColors.indicator
                    )
                    Text(
                        text = "Warns @ $warn90Text (~90 Mbps)",
                        style = TabularNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                        color = WarningAmber
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                DataLimitProgressBar(status = status)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Preset limit selector chips (2 rows of 3)
        DataLimitEvaluator.PRESET_LIMITS_BYTES.chunked(3).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { (bytes, label) ->
                    val selected = preferences.dataLimitBytes == bytes
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) customColors.indicator
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                            )
                            .clickable(role = Role.RadioButton) { onSelectLimitBytes(bytes) }
                            .testTag("data_limit_preset_${label.replace(" ", "_").lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) {
                                if (customColors.isDark) Color(0xFF06101B) else Color.White
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { showCustomDialog = true },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, customColors.cardBorder),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("custom_data_limit_button")
            ) {
                Text(stringResource(R.string.limit_set_custom))
            }
            OutlinedButton(
                onClick = onResetUsage,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, customColors.cardBorder),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("reset_data_limit_used_button")
            ) {
                Text(stringResource(R.string.limit_reset_usage))
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)

        // Speed-Aware Pre-Warning toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clickable(role = Role.Switch) { onToggleSpeedAware(!preferences.dataLimitSpeedAware) }
                .testTag("setting_speed_aware_switch"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = stringResource(R.string.limit_speed_aware_toggle),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.limit_speed_aware_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = preferences.dataLimitSpeedAware,
                onCheckedChange = onToggleSpeedAware,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = if (customColors.isDark) Color(0xFF06101B) else Color.White,
                    checkedTrackColor = customColors.indicator
                )
            )
        }

        if (preferences.dataLimitSpeedAware) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Early Warning Lead Time",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            SegmentedOptionRow(
                options = listOf(10, 18, 25, 35),
                selected = preferences.dataLimitLeadSeconds,
                labelOf = { "${it}s" },
                tagOf = { "limit_lead_${it}s" },
                onSelect = onSelectLeadSeconds
            )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)

        // Top Heads-Up Notification toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clickable(role = Role.Switch) { onTogglePopupEnabled(!preferences.dataLimitPopupEnabled) }
                .testTag("setting_limit_popup_switch"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = stringResource(R.string.limit_popup_toggle),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.limit_popup_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = preferences.dataLimitPopupEnabled,
                onCheckedChange = onTogglePopupEnabled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = if (customColors.isDark) Color(0xFF06101B) else Color.White,
                    checkedTrackColor = customColors.indicator
                )
            )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)

        // Expandable Submenu: When Data Limit Reached (Disconnect Wi-Fi / Internet)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { submenuExpanded = !submenuExpanded }
                .testTag("limit_disconnect_submenu_header"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = Icons.Rounded.WifiOff,
                    contentDescription = null,
                    tint = customColors.indicator,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(R.string.limit_action_submenu_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = preferences.dataLimitDisconnectAction.label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = customColors.indicator
                    )
                }
            }
            Icon(
                imageVector = if (submenuExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        AnimatedVisibility(visible = submenuExpanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DataLimitDisconnectAction.entries.forEach { action ->
                    val isSelected = preferences.dataLimitDisconnectAction == action
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isSelected) customColors.indicatorSoft
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            )
                            .border(
                                width = 1.dp,
                                color = if (isSelected) customColors.indicator.copy(alpha = 0.6f) else Color.Transparent,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable(role = Role.RadioButton) { onSelectDisconnectAction(action) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("limit_action_${action.storageKey}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (isSelected) 5.dp else 1.8.dp,
                                    color = if (isSelected) customColors.indicator else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape
                                )
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = action.label,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = action.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (preferences.dataLimitDisconnectAction != DataLimitDisconnectAction.ALERT_ONLY) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clickable(role = Role.Switch) {
                                onToggleAutoOpenPanel(!preferences.dataLimitAutoOpenPanel)
                            }
                            .testTag("setting_auto_open_panel_switch"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = stringResource(R.string.limit_auto_open_toggle),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.limit_auto_open_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = preferences.dataLimitAutoOpenPanel,
                            onCheckedChange = onToggleAutoOpenPanel,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = if (customColors.isDark) Color(0xFF06101B) else Color.White,
                                checkedTrackColor = customColors.indicator
                            )
                        )
                    }

                    Text(
                        text = stringResource(R.string.limit_android10_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Button(
            onClick = onTestAlert,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = WarningAmber,
                contentColor = Color(0xFF0A0F18)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("test_data_limit_alert_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.limit_test_alert),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun CustomDataLimitDialog(
    currentLimitBytes: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val initialGb = currentLimitBytes >= DataLimitEvaluator.ONE_GB_BYTES
    var isGb by remember { mutableStateOf(initialGb) }
    var textValue by remember {
        mutableStateOf(
            if (initialGb) {
                String.format(Locale.US, "%.1f", currentLimitBytes.toDouble() / DataLimitEvaluator.ONE_GB_BYTES)
            } else {
                (currentLimitBytes / DataLimitEvaluator.ONE_MB_BYTES).toString()
            }
        )
    }

    val parsed = textValue.toDoubleOrNull()
    val isValid = parsed != null && parsed > 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.limit_set_custom)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SegmentedOptionRow(
                    options = listOf(false, true),
                    selected = isGb,
                    labelOf = { if (it) "GB" else "MB" },
                    tagOf = { if (it) "custom_limit_unit_gb" else "custom_limit_unit_mb" },
                    onSelect = { isGb = it }
                )
                OutlinedTextField(
                    value = textValue,
                    onValueChange = { textValue = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text(if (isGb) "Limit in Gigabytes (GB)" else "Limit in Megabytes (MB)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_limit_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = isValid,
                onClick = {
                    val value = parsed ?: return@TextButton
                    val bytes = if (isGb) {
                        (value * DataLimitEvaluator.ONE_GB_BYTES).toLong()
                    } else {
                        (value * DataLimitEvaluator.ONE_MB_BYTES).toLong()
                    }
                    onConfirm(bytes.coerceAtLeast(10L * DataLimitEvaluator.ONE_MB_BYTES))
                },
                modifier = Modifier.testTag("custom_limit_save_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.stats_cancel))
            }
        }
    )
}
