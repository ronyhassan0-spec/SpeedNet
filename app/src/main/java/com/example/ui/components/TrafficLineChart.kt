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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.ui.viewmodel.ChartSamplePoint
import com.example.ui.viewmodel.StatsSeriesFilter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun TrafficLineChart(
    points: List<ChartSamplePoint>,
    seriesFilter: StatsSeriesFilter,
    modifier: Modifier = Modifier
) {
    val customColors = LocalNetPulseColors.current
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    var selectedIndex by remember(points.size) { mutableStateOf<Int?>(null) }

    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    val maxSpeed = remember(points, seriesFilter) {
        val rawMax = when (seriesFilter) {
            StatsSeriesFilter.COMBINED -> points.maxOfOrNull { it.combinedBps } ?: 0.0
            StatsSeriesFilter.DOWNLOAD -> points.maxOfOrNull { it.downloadBps } ?: 0.0
            StatsSeriesFilter.UPLOAD -> points.maxOfOrNull { it.uploadBps } ?: 0.0
            StatsSeriesFilter.BOTH -> maxOf(
                points.maxOfOrNull { it.downloadBps } ?: 0.0,
                points.maxOfOrNull { it.uploadBps } ?: 0.0
            )
        }
        maxOf(rawMax * 1.15, 1000.0)
    }

    val cdText = stringResource(R.string.cd_traffic_chart)

    Column(modifier = modifier.fillMaxWidth()) {
        // Selected point readout pill (or latest legend)
        val inspected = selectedIndex?.let { idx -> points.getOrNull(idx) }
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
                        text = "${timeFormat.format(Date(inspected.timestampMillis))} · ${inspected.activeInterface}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Σ ${SpeedFormatter.formatSpeed(inspected.combinedBps).display}",
                        style = TabularNumberStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                        color = customColors.indicator
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "↓ DL",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = SpeedFormatter.formatSpeed(inspected.downloadBps).display,
                            style = TabularNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                            color = customColors.indicator
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "↑ UL",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = SpeedFormatter.formatSpeed(inspected.uploadBps).display,
                            style = TabularNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                            color = customColors.uploadAccent
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        // Chart canvas + Y-axis labels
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
                    text = SpeedFormatter.formatSpeed(maxSpeed).display,
                    style = TabularNumberStyle.copy(fontSize = 10.sp),
                    color = labelColor
                )
                Text(
                    text = SpeedFormatter.formatSpeed(maxSpeed * 0.5).display,
                    style = TabularNumberStyle.copy(fontSize = 10.sp),
                    color = labelColor
                )
                Text(
                    text = "0 B/s",
                    style = TabularNumberStyle.copy(fontSize = 10.sp),
                    color = labelColor
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(190.dp)
                    .pointerInput(points) {
                        if (points.isEmpty()) return@pointerInput
                        detectTapGestures { offset ->
                            val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            val idx = (frac * (points.size - 1)).roundToInt()
                            selectedIndex = if (selectedIndex == idx) null else idx
                        }
                    }
                    .pointerInput(points) {
                        if (points.isEmpty()) return@pointerInput
                        detectHorizontalDragGestures(
                            onDragEnd = { },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                selectedIndex = (frac * (points.size - 1)).roundToInt()
                            }
                        )
                    }
            ) {
                val w = size.width
                val h = size.height
                val topPad = 8.dp.toPx()
                val bottomPad = 6.dp.toPx()
                val usableH = (h - topPad - bottomPad).coerceAtLeast(1f)

                // Dashed horizontal grid lines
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

                if (points.isEmpty()) return@Canvas

                fun drawSeries(values: List<Double>, color: Color, fillAlpha: Float, strokeDp: Float) {
                    val linePath = Path()
                    val fillPath = Path()
                    val stepX = if (values.size > 1) w / (values.size - 1).toFloat() else w

                    val pts = values.mapIndexed { idx, v ->
                        val x = if (values.size > 1) idx * stepX else w / 2f
                        val y = topPad + usableH * (1f - (v / maxSpeed).toFloat().coerceIn(0f, 1f))
                        x to y
                    }

                    linePath.moveTo(pts.first().first, pts.first().second)
                    fillPath.moveTo(pts.first().first, topPad + usableH)
                    fillPath.lineTo(pts.first().first, pts.first().second)

                    for (i in 1 until pts.size) {
                        val prev = pts[i - 1]
                        val curr = pts[i]
                        val midX = (prev.first + curr.first) / 2f
                        linePath.cubicTo(midX, prev.second, midX, curr.second, curr.first, curr.second)
                        fillPath.cubicTo(midX, prev.second, midX, curr.second, curr.first, curr.second)
                    }

                    fillPath.lineTo(pts.last().first, topPad + usableH)
                    fillPath.close()

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(color.copy(alpha = fillAlpha), Color.Transparent),
                            startY = topPad,
                            endY = topPad + usableH
                        )
                    )
                    drawPath(
                        path = linePath,
                        color = color,
                        style = Stroke(width = strokeDp.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                when (seriesFilter) {
                    StatsSeriesFilter.COMBINED -> {
                        drawSeries(points.map { it.combinedBps }, customColors.indicator, 0.28f, 2.6f)
                    }
                    StatsSeriesFilter.DOWNLOAD -> {
                        drawSeries(points.map { it.downloadBps }, customColors.indicator, 0.28f, 2.6f)
                    }
                    StatsSeriesFilter.UPLOAD -> {
                        drawSeries(points.map { it.uploadBps }, customColors.uploadAccent, 0.28f, 2.6f)
                    }
                    StatsSeriesFilter.BOTH -> {
                        drawSeries(points.map { it.uploadBps }, customColors.uploadAccent, 0.16f, 2.0f)
                        drawSeries(points.map { it.downloadBps }, customColors.indicator, 0.24f, 2.5f)
                    }
                }

                // Scrubber indicator
                selectedIndex?.takeIf { it in points.indices }?.let { idx ->
                    val x = if (points.size > 1) idx * (w / (points.size - 1).toFloat()) else w / 2f
                    drawLine(
                        color = labelColor.copy(alpha = 0.65f),
                        start = Offset(x, topPad),
                        end = Offset(x, topPad + usableH),
                        strokeWidth = 1.2.dp.toPx(),
                        pathEffect = dashEffect
                    )

                    val primaryValue = when (seriesFilter) {
                        StatsSeriesFilter.UPLOAD -> points[idx].uploadBps
                        StatsSeriesFilter.COMBINED -> points[idx].combinedBps
                        else -> points[idx].downloadBps
                    }
                    val dotColor = if (seriesFilter == StatsSeriesFilter.UPLOAD) {
                        customColors.uploadAccent
                    } else {
                        customColors.indicator
                    }
                    val dotY = topPad + usableH * (1f - (primaryValue / maxSpeed).toFloat().coerceIn(0f, 1f))
                    drawCircle(color = dotColor.copy(alpha = 0.3f), radius = 9.dp.toPx(), center = Offset(x, dotY))
                    drawCircle(color = dotColor, radius = 4.5.dp.toPx(), center = Offset(x, dotY))
                }
            }
        }

        // Start / End timestamps + legend
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 64.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (points.isNotEmpty()) {
                Text(
                    text = timeFormat.format(Date(points.first().timestampMillis)),
                    style = TabularNumberStyle.copy(fontSize = 10.sp),
                    color = labelColor
                )
                Text(
                    text = timeFormat.format(Date(points.last().timestampMillis)),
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
                LegendDot(color = customColors.indicator, label = "Combined")
            } else {
                if (seriesFilter == StatsSeriesFilter.BOTH || seriesFilter == StatsSeriesFilter.DOWNLOAD) {
                    LegendDot(color = customColors.indicator, label = "Download")
                }
                if (seriesFilter == StatsSeriesFilter.BOTH || seriesFilter == StatsSeriesFilter.UPLOAD) {
                    LegendDot(color = customColors.uploadAccent, label = "Upload")
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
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
