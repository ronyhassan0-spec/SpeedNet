package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VpnLock
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.monitor.InterfaceSpeed
import com.example.data.monitor.LiveSpeedPoint
import com.example.data.monitor.LiveSpeedSnapshot
import com.example.data.monitor.NetworkInterfaceType
import com.example.data.prefs.UserPreferences
import com.example.data.prefs.ViewMode
import com.example.domain.DataLimitStatus
import com.example.domain.SpeedFormatter
import com.example.ui.components.LiveStatusBadge
import com.example.ui.components.MeterDataLimitSummaryCard
import com.example.ui.components.SegmentedOptionRow
import com.example.ui.components.SparklineRibbon
import com.example.ui.components.SpeedGauge
import com.example.ui.components.TelemetryCard
import com.example.ui.theme.LocalNetPulseColors
import com.example.ui.theme.TabularNumberStyle
import com.example.ui.theme.WarningAmber

@Composable
fun MeterScreen(
    snapshot: LiveSpeedSnapshot,
    liveHistory: List<LiveSpeedPoint>,
    preferences: UserPreferences,
    onSetViewMode: (ViewMode) -> Unit,
    onTogglePause: () -> Unit,
    onResetSession: () -> Unit,
    onSetQuickPanelEnabled: (Boolean) -> Unit,
    onOpenStats: () -> Unit,
    dataLimitStatus: DataLimitStatus,
    onOpenLimitSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val customColors = LocalNetPulseColors.current
    val combinedFmt = SpeedFormatter.formatSpeed(snapshot.combinedBps)
    val downFmt = SpeedFormatter.formatSpeed(snapshot.downloadBps)
    val upFmt = SpeedFormatter.formatSpeed(snapshot.uploadBps)
    val peakFmt = SpeedFormatter.formatSpeed(snapshot.sessionPeakCombinedBps)
    val totalFmt = SpeedFormatter.formatBytes(snapshot.sessionTotalBytes)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                if (customColors.isDark) {
                    Brush.verticalGradient(
                        colors = listOf(
                            customColors.indicator.copy(alpha = 0.08f),
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.background
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(
                            customColors.indicator.copy(alpha = 0.06f),
                            MaterialTheme.colorScheme.background
                        )
                    )
                }
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${snapshot.activeNetwork.primary.displayName} · ${preferences.refreshInterval.label} refresh",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LiveStatusBadge(
                        isLive = snapshot.isMonitoring,
                        label = stringResource(
                            if (snapshot.isMonitoring) R.string.meter_live_badge else R.string.meter_paused_badge
                        )
                    )
                }
            }

            // Compact / Detail view toggle
            item {
                SegmentedOptionRow(
                    options = listOf(ViewMode.COMPACT, ViewMode.DETAIL),
                    selected = preferences.viewMode,
                    labelOf = { mode ->
                        if (mode == ViewMode.COMPACT) "Compact" else "Detail"
                    },
                    tagOf = { mode -> "view_mode_${mode.storageKey}_button" },
                    onSelect = onSetViewMode
                )
            }

            // Explicit Status Bar Speed Meter ON / OFF Toggle Card
            item {
                val qpEnabled = preferences.quickPanelEnabled
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("meter_status_bar_card"),
                    shape = RoundedCornerShape(18.dp),
                    color = if (qpEnabled) customColors.indicatorSoft else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (qpEnabled) customColors.indicator.copy(alpha = 0.5f) else customColors.cardBorder
                    )
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (qpEnabled) customColors.indicator.copy(alpha = 0.2f)
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (qpEnabled) {
                                            Icons.Rounded.NotificationsActive
                                        } else {
                                            Icons.Rounded.NotificationsOff
                                        },
                                        contentDescription = null,
                                        tint = if (qpEnabled) customColors.indicator else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = stringResource(R.string.meter_status_bar_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(
                                            if (qpEnabled) R.string.meter_status_bar_on_desc
                                            else R.string.meter_status_bar_off_desc
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            androidx.compose.material3.Switch(
                                checked = qpEnabled,
                                onCheckedChange = onSetQuickPanelEnabled,
                                colors = androidx.compose.material3.SwitchDefaults.colors(
                                    checkedThumbColor = if (customColors.isDark) Color(0xFF06101B) else Color.White,
                                    checkedTrackColor = customColors.indicator
                                ),
                                modifier = Modifier.testTag("meter_status_bar_switch")
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        SegmentedOptionRow(
                            options = listOf(false, true),
                            selected = qpEnabled,
                            labelOf = { enabled ->
                                if (enabled) "Show · ON" else "Hide · OFF"
                            },
                            tagOf = { enabled ->
                                if (enabled) "status_bar_on_button" else "status_bar_off_button"
                            },
                            onSelect = onSetQuickPanelEnabled
                        )
                    }
                }
            }

            // Warning when all interfaces hidden
            if (preferences.allInterfacesHidden) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = WarningAmber.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VisibilityOff,
                                contentDescription = null,
                                tint = WarningAmber,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = stringResource(R.string.meter_all_interfaces_hidden),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Animated Compact vs Detail content
            item {
                AnimatedContent(
                    targetState = preferences.viewMode,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(180))
                    },
                    label = "meter_view_mode_transition"
                ) { mode ->
                    if (mode == ViewMode.COMPACT) {
                        CompactMeterContent(
                            combinedFmt = combinedFmt,
                            downFmt = downFmt,
                            upFmt = upFmt,
                            peakFmt = peakFmt,
                            totalFmt = totalFmt,
                            snapshot = snapshot,
                            liveHistory = liveHistory,
                            onOpenStats = onOpenStats
                        )
                    } else {
                        DetailMeterContent(
                            combinedFmt = combinedFmt,
                            downFmt = downFmt,
                            upFmt = upFmt,
                            peakFmt = peakFmt,
                            totalFmt = totalFmt,
                            snapshot = snapshot,
                            liveHistory = liveHistory,
                            onOpenStats = onOpenStats
                        )
                    }
                }
            }

            // Action Controls Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onTogglePause,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("meter_pause_resume_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = customColors.indicator,
                            contentColor = if (customColors.isDark) Color(0xFF06101B) else Color.White
                        )
                    ) {
                        Icon(
                            imageVector = if (snapshot.isMonitoring) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(
                                if (snapshot.isMonitoring) R.string.meter_pause else R.string.meter_resume
                            ),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    OutlinedButton(
                        onClick = onResetSession,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("meter_reset_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, customColors.cardBorder)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.meter_reset_session),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            // Smart Data Limit Progress Card
            item {
                MeterDataLimitSummaryCard(
                    status = dataLimitStatus,
                    preferences = preferences,
                    onOpenSettings = onOpenLimitSettings,
                    onResetUsage = onResetSession
                )
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun CompactMeterContent(
    combinedFmt: com.example.domain.FormattedSpeed,
    downFmt: com.example.domain.FormattedSpeed,
    upFmt: com.example.domain.FormattedSpeed,
    peakFmt: com.example.domain.FormattedSpeed,
    totalFmt: com.example.domain.FormattedSpeed,
    snapshot: LiveSpeedSnapshot,
    liveHistory: List<LiveSpeedPoint>,
    onOpenStats: () -> Unit
) {
    val customColors = LocalNetPulseColors.current
    TelemetryCard(
        modifier = Modifier
            .clickable { onOpenStats() }
            .testTag("compact_meter_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.meter_combined_label),
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 1.4.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = snapshot.activeNetwork.primary.displayName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = combinedFmt.numberText,
                    style = TabularNumberStyle.copy(
                        fontSize = 68.sp,
                        lineHeight = 70.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-2.0).sp
                    ),
                    color = customColors.indicator,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = combinedFmt.unit,
                    style = TabularNumberStyle.copy(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = customColors.indicator.copy(alpha = 0.85f),
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }

            Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(bottom = 8.dp)) {
                Text(
                    text = "↓ ${downFmt.display}",
                    style = TabularNumberStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                    color = customColors.indicator
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "↑ ${upFmt.display}",
                    style = TabularNumberStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                    color = customColors.uploadAccent
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        SparklineRibbon(
            values = liveHistory.map { it.combinedBps },
            lineColor = customColors.indicator,
            height = 56.dp
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Peak ${peakFmt.display}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Total ${totalFmt.display}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DetailMeterContent(
    combinedFmt: com.example.domain.FormattedSpeed,
    downFmt: com.example.domain.FormattedSpeed,
    upFmt: com.example.domain.FormattedSpeed,
    peakFmt: com.example.domain.FormattedSpeed,
    totalFmt: com.example.domain.FormattedSpeed,
    snapshot: LiveSpeedSnapshot,
    liveHistory: List<LiveSpeedPoint>,
    onOpenStats: () -> Unit
) {
    val customColors = LocalNetPulseColors.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Hero Precision Gauge Card
        TelemetryCard(modifier = Modifier.testTag("detail_meter_gauge_card")) {
            SpeedGauge(
                combinedSpeed = combinedFmt,
                bytesPerSecond = snapshot.combinedBps,
                activeInterfaceLabel = snapshot.activeNetwork.primary.displayName,
                isMonitoring = snapshot.isMonitoring
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                MiniStatColumn(
                    label = stringResource(R.string.meter_peak_label),
                    value = peakFmt.display,
                    valueColor = MaterialTheme.colorScheme.onSurface
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(34.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
                MiniStatColumn(
                    label = stringResource(R.string.meter_total_label),
                    value = totalFmt.display,
                    valueColor = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Dual Download / Upload cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SpeedDirectionCard(
                label = stringResource(R.string.meter_download_label),
                speed = downFmt,
                total = SpeedFormatter.formatBytes(snapshot.sessionDownloadBytes).display,
                accentColor = customColors.indicator,
                icon = Icons.Rounded.ArrowDownward,
                iconDesc = stringResource(R.string.cd_download_arrow),
                modifier = Modifier.weight(1f)
            )
            SpeedDirectionCard(
                label = stringResource(R.string.meter_upload_label),
                speed = upFmt,
                total = SpeedFormatter.formatBytes(snapshot.sessionUploadBytes).display,
                accentColor = customColors.uploadAccent,
                icon = Icons.Rounded.ArrowUpward,
                iconDesc = stringResource(R.string.cd_upload_arrow),
                modifier = Modifier.weight(1f)
            )
        }

        // Live Dual Sparkline Card
        TelemetryCard(
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .clickable { onOpenStats() }
                .testTag("meter_live_sparkline_card")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Live Bandwidth Pulse",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FilledTonalButton(
                    onClick = onOpenStats,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BarChart,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Graph", style = MaterialTheme.typography.labelLarge)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            SparklineRibbon(
                values = liveHistory.map { it.downloadBps },
                secondaryValues = liveHistory.map { it.uploadBps },
                lineColor = customColors.indicator,
                secondaryColor = customColors.uploadAccent,
                height = 72.dp
            )
        }

        // Active Interfaces Breakdown
        val visibleInterfaces = snapshot.interfaces.filter { !it.isHidden }
        if (visibleInterfaces.isNotEmpty()) {
            TelemetryCard {
                Text(
                    text = stringResource(R.string.meter_interfaces_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    visibleInterfaces.forEach { iface ->
                        InterfaceRow(iface = iface)
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStatColumn(label: String, value: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = TabularNumberStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
            color = valueColor
        )
    }
}

@Composable
private fun SpeedDirectionCard(
    label: String,
    speed: com.example.domain.FormattedSpeed,
    total: String,
    accentColor: Color,
    icon: ImageVector,
    iconDesc: String,
    modifier: Modifier = Modifier
) {
    TelemetryCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = iconDesc,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = speed.numberText,
                style = TabularNumberStyle.copy(
                    fontSize = 30.sp,
                    lineHeight = 32.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = accentColor,
                maxLines = 1
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = speed.unit,
                style = TabularNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Total $total",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun InterfaceRow(iface: InterfaceSpeed) {
    val customColors = LocalNetPulseColors.current
    val icon = when (iface.type) {
        NetworkInterfaceType.WIFI -> Icons.Rounded.Wifi
        NetworkInterfaceType.MOBILE -> Icons.Rounded.CellTower
        NetworkInterfaceType.ETHERNET -> Icons.Rounded.SettingsEthernet
        NetworkInterfaceType.VPN -> Icons.Rounded.VpnLock
        NetworkInterfaceType.NONE -> Icons.Rounded.Wifi
    }
    val combined = SpeedFormatter.formatSpeed(iface.combinedBps)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (iface.isActive) 0.75f else 0.35f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = iface.type.displayName,
                tint = if (iface.isActive) customColors.indicator else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = iface.type.displayName,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (iface.isActive) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = if (iface.isActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (iface.isActive) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(customColors.liveGreen)
                )
            }
        }
        Text(
            text = combined.display,
            style = TabularNumberStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            color = if (iface.isActive) customColors.indicator else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
