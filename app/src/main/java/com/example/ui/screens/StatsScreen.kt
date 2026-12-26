package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.db.TrafficSampleEntity
import com.example.domain.SpeedFormatter
import com.example.ui.components.SegmentedOptionRow
import com.example.ui.components.TelemetryCard
import com.example.ui.components.TrafficLineChart
import com.example.ui.components.UsageBarChart
import com.example.ui.theme.LocalNetPulseColors
import com.example.ui.theme.TabularNumberStyle
import com.example.ui.viewmodel.ChartSamplePoint
import com.example.ui.viewmodel.CsvExportScope
import com.example.ui.viewmodel.StatsChartMode
import com.example.ui.viewmodel.StatsSeriesFilter
import com.example.ui.viewmodel.StatsTimeRange
import com.example.ui.viewmodel.TrafficStatsSummary
import com.example.ui.viewmodel.UsageBucket
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun StatsScreen(
    chartPoints: List<ChartSamplePoint>,
    usageBuckets: List<UsageBucket>,
    recentLogs: List<TrafficSampleEntity>,
    summary: TrafficStatsSummary,
    savedLogCount: Int,
    rangeLogCount: Int,
    selectedRange: StatsTimeRange,
    selectedChartMode: StatsChartMode,
    selectedSeries: StatsSeriesFilter,
    onSelectRange: (StatsTimeRange) -> Unit,
    onSelectChartMode: (StatsChartMode) -> Unit,
    onSelectSeries: (StatsSeriesFilter) -> Unit,
    onExportCsv: (CsvExportScope) -> Unit,
    onShareCsv: () -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val customColors = LocalNetPulseColors.current
    var showClearDialog by remember { mutableStateOf(false) }
    var showExportScopeDialog by remember { mutableStateOf(false) }
    val timeFmt = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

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
                    },
                    modifier = Modifier.testTag("confirm_clear_logs_button")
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

    if (showExportScopeDialog) {
        AlertDialog(
            onDismissRequest = { showExportScopeDialog = false },
            title = { Text(stringResource(R.string.stats_export_dialog_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.stats_export_dialog_message,
                        savedLogCount,
                        selectedRange.label,
                        rangeLogCount
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExportScopeDialog = false
                        onExportCsv(CsvExportScope.ALL_LOGS)
                    },
                    modifier = Modifier.testTag("export_all_logs_confirm")
                ) {
                    Text(
                        text = stringResource(R.string.stats_export_all_csv),
                        color = customColors.indicator,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { showExportScopeDialog = false }) {
                        Text(stringResource(R.string.stats_cancel))
                    }
                    TextButton(
                        onClick = {
                            showExportScopeDialog = false
                            onExportCsv(CsvExportScope.SELECTED_RANGE)
                        },
                        enabled = rangeLogCount > 0,
                        modifier = Modifier.testTag("export_range_logs_confirm")
                    ) {
                        Text(stringResource(R.string.stats_export_range_csv, selectedRange.label))
                    }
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
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.stats_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "$savedLogCount saved log samples · ${selectedRange.label} view",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { showClearDialog = true },
                        enabled = savedLogCount > 0,
                        modifier = Modifier.testTag("stats_clear_logs_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.stats_clear_logs),
                            tint = if (savedLogCount > 0) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }

            // Historical Total Data Used Hero Banner
            item {
                val totalUsedFmt = SpeedFormatter.formatBytes(summary.totalBytes)
                val dlUsedFmt = SpeedFormatter.formatBytes(summary.totalDownloadedBytes)
                val ulUsedFmt = SpeedFormatter.formatBytes(summary.totalUploadedBytes)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = customColors.indicatorSoft,
                    border = BorderStroke(1.dp, customColors.indicator.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.stats_historical_total_label, selectedRange.label.uppercase()),
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 1.4.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = totalUsedFmt.numberText,
                                    style = TabularNumberStyle.copy(
                                        fontSize = 40.sp,
                                        lineHeight = 42.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = customColors.indicator
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = totalUsedFmt.unit,
                                    style = TabularNumberStyle.copy(
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = customColors.indicator.copy(alpha = 0.85f),
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowDownward,
                                        contentDescription = stringResource(R.string.cd_download_arrow),
                                        tint = customColors.indicator,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = dlUsedFmt.display,
                                        style = TabularNumberStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                                        color = customColors.indicator
                                    )
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowUpward,
                                        contentDescription = stringResource(R.string.cd_upload_arrow),
                                        tint = customColors.uploadAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = ulUsedFmt.display,
                                        style = TabularNumberStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                                        color = customColors.uploadAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Export & Share CSV Actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            if (selectedRange == StatsTimeRange.LIVE || rangeLogCount == savedLogCount || savedLogCount == 0) {
                                onExportCsv(CsvExportScope.ALL_LOGS)
                            } else {
                                showExportScopeDialog = true
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("export_csv_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = customColors.indicator,
                            contentColor = if (customColors.isDark) Color(0xFF06101B) else Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileDownload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.stats_export_csv))
                    }

                    OutlinedButton(
                        onClick = onShareCsv,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("share_csv_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, customColors.cardBorder)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.stats_share_csv))
                    }
                }
            }

            // Time range selector
            item {
                SegmentedOptionRow(
                    options = StatsTimeRange.entries,
                    selected = selectedRange,
                    labelOf = { it.label },
                    tagOf = { "stats_range_${it.name.lowercase()}_chip" },
                    onSelect = onSelectRange
                )
            }

            // Chart Mode toggle: Speed Rate (Line) vs Historical Data Usage (Bars)
            item {
                SegmentedOptionRow(
                    options = StatsChartMode.entries,
                    selected = selectedChartMode,
                    labelOf = { it.label },
                    tagOf = { "stats_mode_${it.name.lowercase()}_button" },
                    onSelect = onSelectChartMode
                )
            }

            // Main Interactive Graph Card
            item {
                TelemetryCard {
                    SegmentedOptionRow(
                        options = StatsSeriesFilter.entries,
                        selected = selectedSeries,
                        labelOf = { it.label },
                        tagOf = { "stats_series_${it.name.lowercase()}_chip" },
                        onSelect = onSelectSeries
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    val isEmpty = if (selectedChartMode == StatsChartMode.SPEED_RATE) {
                        chartPoints.isEmpty()
                    } else {
                        usageBuckets.isEmpty()
                    }

                    if (isEmpty) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ShowChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.stats_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.stats_empty_message),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    } else {
                        AnimatedContent(
                            targetState = selectedChartMode,
                            transitionSpec = {
                                fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(150))
                            },
                            label = "stats_chart_mode_transition"
                        ) { mode ->
                            when (mode) {
                                StatsChartMode.SPEED_RATE -> TrafficLineChart(
                                    points = chartPoints,
                                    seriesFilter = selectedSeries
                                )
                                StatsChartMode.DATA_USAGE -> UsageBarChart(
                                    buckets = usageBuckets,
                                    seriesFilter = selectedSeries
                                )
                            }
                        }
                    }
                }
            }

            // 2x2 KPI Summary Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiTile(
                            label = stringResource(R.string.stats_kpi_peak),
                            value = SpeedFormatter.formatSpeed(summary.peakCombinedBps).display,
                            accent = customColors.indicator,
                            modifier = Modifier.weight(1f)
                        )
                        KpiTile(
                            label = stringResource(R.string.stats_kpi_average),
                            value = SpeedFormatter.formatSpeed(summary.avgCombinedBps).display,
                            accent = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiTile(
                            label = stringResource(R.string.stats_kpi_downloaded),
                            value = SpeedFormatter.formatBytes(summary.totalDownloadedBytes).display,
                            accent = customColors.indicator,
                            modifier = Modifier.weight(1f)
                        )
                        KpiTile(
                            label = stringResource(R.string.stats_kpi_uploaded),
                            value = SpeedFormatter.formatBytes(summary.totalUploadedBytes).display,
                            accent = customColors.uploadAccent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Interface Breakdown bar
            if (summary.hasInterfaceSplit) {
                item {
                    TelemetryCard {
                        val wifiPct = (summary.wifiShareFraction * 100f).roundToInt()
                        val mobilePct = (100 - wifiPct).coerceAtLeast(0)
                        Text(
                            text = stringResource(R.string.stats_interface_breakdown),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            if (summary.wifiShareFraction > 0f) {
                                Box(
                                    modifier = Modifier
                                        .weight(summary.wifiShareFraction.coerceAtLeast(0.01f))
                                        .height(10.dp)
                                        .background(customColors.indicator)
                                )
                            }
                            if (summary.mobileShareFraction > 0f) {
                                Box(
                                    modifier = Modifier
                                        .weight(summary.mobileShareFraction.coerceAtLeast(0.01f))
                                        .height(10.dp)
                                        .background(customColors.uploadAccent)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Wi-Fi  $wifiPct%",
                                style = MaterialTheme.typography.labelMedium,
                                color = customColors.indicator
                            )
                            Text(
                                text = "Mobile  $mobilePct%",
                                style = MaterialTheme.typography.labelMedium,
                                color = customColors.uploadAccent
                            )
                        }
                    }
                }
            }

            // Historical Data Buckets Breakdown
            if (usageBuckets.isNotEmpty() && selectedRange != StatsTimeRange.LIVE) {
                item {
                    Text(
                        text = stringResource(R.string.stats_usage_breakdown_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(usageBuckets.reversed(), key = { "bucket_${it.bucketStartMillis}" }) { bucket ->
                    UsageBucketRow(bucket = bucket)
                }
            }

            // Recent logs header
            item {
                Text(
                    text = stringResource(R.string.stats_recent_logs_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (recentLogs.isEmpty()) {
                item {
                    TelemetryCard {
                        Text(
                            text = stringResource(R.string.meter_no_data_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(recentLogs.take(20), key = { it.id }) { log ->
                    LogEntryRow(
                        log = log,
                        timeText = timeFmt.format(Date(log.timestampMillis))
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun UsageBucketRow(bucket: UsageBucket) {
    val customColors = LocalNetPulseColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, customColors.cardBorder.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = bucket.label,
                    style = TabularNumberStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Peak ${SpeedFormatter.formatSpeed(bucket.peakCombinedBps).display}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = SpeedFormatter.formatBytes(bucket.totalBytes).display,
                    style = TabularNumberStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                    color = customColors.indicator
                )
                Text(
                    text = "↓ ${SpeedFormatter.formatBytes(bucket.downloadBytes).display}  ↑ ${SpeedFormatter.formatBytes(bucket.uploadBytes).display}",
                    style = TabularNumberStyle.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun KpiTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val customColors = LocalNetPulseColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, customColors.cardBorder.copy(alpha = 0.75f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = TabularNumberStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun LogEntryRow(
    log: TrafficSampleEntity,
    timeText: String
) {
    val customColors = LocalNetPulseColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, customColors.cardBorder.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = timeText,
                    style = TabularNumberStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = log.activeInterface,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = SpeedFormatter.formatSpeed(log.combinedBps.toDouble()).display,
                    style = TabularNumberStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                    color = customColors.indicator
                )
                Text(
                    text = "↓ ${SpeedFormatter.formatSpeed(log.downloadBps.toDouble()).display}  ↑ ${SpeedFormatter.formatSpeed(log.uploadBps.toDouble()).display}",
                    style = TabularNumberStyle.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
