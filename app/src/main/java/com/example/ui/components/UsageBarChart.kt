package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.SpeedFormatter
import com.example.ui.theme.LocalNetPulseColors
import com.example.ui.theme.TabularNumberStyle
import com.example.ui.viewmodel.StatsSeriesFilter
import com.example.ui.viewmodel.UsageBucket
import kotlin.math.floor

/**
 * Interactive stacked/single vertical bar chart displaying historical data usage
 * in bytes/KB/MB/GB per time bucket with tap & drag scrubbing.
 */
@Composable
fun UsageBarChart(
    buckets: List<UsageBucket>,
    seriesFilter: StatsSeriesFilter,
    modifier: Modifier = Modifier
) {
    val customColors = LocalNetPulseColors.current
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    var selectedIndex by remember(buckets.size) { mutableStateOf<Int?>(null) }

    val maxBytes = remember(buckets, seriesFilter) {
        val rawMax = when (seriesFilter) {
            StatsSeriesFilter.DOWNLOAD -> buckets.maxOfOrNull { it.downloadBytes } ?: 0L
            StatsSeriesFilter.UPLOAD -> buckets.maxOfOrNull { it.uploadBytes } ?: 0L
            else -> buckets.maxOfOrNull { it.totalBytes } ?: 0L
        }
        maxOf((rawMax * 1.15).toLong(), 1000L)
    }

    val cdText = stringResource(R.string.cd_traffic_chart)

    Column(modifier = modifier.fillMaxWidth()) {
        val inspected = selectedIndex?.let { buckets.getOrNull(it) }
        if (inspected != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                    .border(1.dp, customColors.cardBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = inspected.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Σ ${SpeedFormatter.formatBytes(inspected.totalBytes).display}",
                        style = TabularNumberStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                        color = customColors.indicator
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text("↓ DL", style = MaterialTheme.typography.labelSmall, color = labelColor)
                        Text(
                            text = SpeedFormatter.formatBytes(inspected.downloadBytes).display,
                            style = TabularNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                            color = customColors.indicator
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("↑ UL", style = MaterialTheme.typography.labelSmall, color = labelColor)
                        Text(
                            text = SpeedFormatter.formatBytes(inspected.uploadBytes).display,
                            style = TabularNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                            color = customColors.uploadAccent
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .semantics { contentDescription = cdText },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .width(56.dp)
                    .height(190.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = SpeedFormatter.formatBytes(maxBytes).display,
                    style = TabularNumberStyle.copy(fontSize = 10.sp),
                    color = labelColor
                )
                Text(
                    text = SpeedFormatter.formatBytes(maxBytes / 2L).display,
                    style = TabularNumberStyle.copy(fontSize = 10.sp),
                    color = labelColor
                )
                Text(
                    text = "0 B",
                    style = TabularNumberStyle.copy(fontSize = 10.sp),
                    color = labelColor
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(190.dp)
                    .pointerInput(buckets) {
                        if (buckets.isEmpty()) return@pointerInput
                        detectTapGestures { offset ->
                            val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 0.9999f)
                            val idx = floor(frac * buckets.size).toInt().coerceIn(0, buckets.lastIndex)
                            selectedIndex = if (selectedIndex == idx) null else idx
                        }
                    }
                    .pointerInput(buckets) {
                        if (buckets.isEmpty()) return@pointerInput
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 0.9999f)
                            selectedIndex = floor(frac * buckets.size).toInt().coerceIn(0, buckets.lastIndex)
                        }
                    }
            ) {
                val w = size.width
                val h = size.height
                val topPad = 8.dp.toPx()
                val bottomPad = 4.dp.toPx()
                val usableH = (h - topPad - bottomPad).coerceAtLeast(1f)

                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                listOf(0f, 0.5f, 1f).forEach { level ->
                    val y = topPad + usableH * level
                    drawLine(
                        color = gridColor.copy(alpha = 0.6f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = if (level < 1f) dashEffect else null
                    )
                }

                if (buckets.isEmpty()) return@Canvas

                val slotW = w / buckets.size.toFloat()
                val barW = (slotW * 0.64f).coerceIn(4.dp.toPx(), 28.dp.toPx())
                val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())

                buckets.forEachIndexed { idx, bucket ->
                    val isSelected = selectedIndex == idx
                    val alpha = if (selectedIndex == null || isSelected) 1f else 0.38f
                    val left = idx * slotW + (slotW - barW) / 2f
                    val baseLineY = topPad + usableH

                    if (isSelected) {
                        drawRoundRect(
                            color = customColors.indicator.copy(alpha = 0.12f),
                            topLeft = Offset(idx * slotW, topPad),
                            size = Size(slotW, usableH),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                    }

                    when (seriesFilter) {
                        StatsSeriesFilter.BOTH -> {
                            val dlH = ((bucket.downloadBytes.toFloat() / maxBytes.toFloat()) * usableH)
                                .coerceIn(0f, usableH)
                            val ulH = ((bucket.uploadBytes.toFloat() / maxBytes.toFloat()) * usableH)
                                .coerceIn(0f, (usableH - dlH).coerceAtLeast(0f))

                            if (dlH > 0f) {
                                drawRoundRect(
                                    color = customColors.indicator.copy(alpha = alpha),
                                    topLeft = Offset(left, baseLineY - dlH),
                                    size = Size(barW, dlH),
                                    cornerRadius = corner
                                )
                            }
                            if (ulH > 0f) {
                                drawRoundRect(
                                    color = customColors.uploadAccent.copy(alpha = alpha),
                                    topLeft = Offset(left, baseLineY - dlH - ulH),
                                    size = Size(barW, ulH),
                                    cornerRadius = corner
                                )
                            }
                        }
                        StatsSeriesFilter.UPLOAD -> {
                            val ulH = ((bucket.uploadBytes.toFloat() / maxBytes.toFloat()) * usableH)
                                .coerceIn(0f, usableH)
                            if (ulH > 0f) {
                                drawRoundRect(
                                    color = customColors.uploadAccent.copy(alpha = alpha),
                                    topLeft = Offset(left, baseLineY - ulH),
                                    size = Size(barW, ulH),
                                    cornerRadius = corner
                                )
                            }
                        }
                        else -> {
                            val value = if (seriesFilter == StatsSeriesFilter.DOWNLOAD) {
                                bucket.downloadBytes
                            } else {
                                bucket.totalBytes
                            }
                            val barH = ((value.toFloat() / maxBytes.toFloat()) * usableH)
                                .coerceIn(0f, usableH)
                            if (barH > 0f) {
                                drawRoundRect(
                                    color = customColors.indicator.copy(alpha = alpha),
                                    topLeft = Offset(left, baseLineY - barH),
                                    size = Size(barW, barH),
                                    cornerRadius = corner
                                )
                            }
                        }
                    }
                }
            }
        }

        // First / last bucket labels
        if (buckets.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 64.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = buckets.first().shortLabel,
                    style = TabularNumberStyle.copy(fontSize = 10.sp),
                    color = labelColor
                )
                if (buckets.size > 2) {
                    Text(
                        text = buckets[buckets.size / 2].shortLabel,
                        style = TabularNumberStyle.copy(fontSize = 10.sp),
                        color = labelColor
                    )
                }
                Text(
                    text = buckets.last().shortLabel,
                    style = TabularNumberStyle.copy(fontSize = 10.sp),
                    color = labelColor
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)
        ) {
            if (seriesFilter == StatsSeriesFilter.COMBINED) {
                BarLegendDot(color = customColors.indicator, label = "Total Data")
            } else {
                if (seriesFilter == StatsSeriesFilter.BOTH || seriesFilter == StatsSeriesFilter.DOWNLOAD) {
                    BarLegendDot(color = customColors.indicator, label = "Downloaded")
                }
                if (seriesFilter == StatsSeriesFilter.BOTH || seriesFilter == StatsSeriesFilter.UPLOAD) {
                    BarLegendDot(color = customColors.uploadAccent, label = "Uploaded")
                }
            }
        }
    }
}

@Composable
private fun BarLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
