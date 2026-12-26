package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun SparklineRibbon(
    values: List<Double>,
    lineColor: Color,
    modifier: Modifier = Modifier,
    height: Dp = 64.dp,
    secondaryValues: List<Double>? = null,
    secondaryColor: Color = lineColor.copy(alpha = 0.55f)
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val w = size.width
        val h = size.height
        val topPad = 6.dp.toPx()
        val bottomPad = 4.dp.toPx()
        val usableH = (h - topPad - bottomPad).coerceAtLeast(1f)

        val maxPrimary = values.maxOrNull() ?: 0.0
        val maxSecondary = secondaryValues?.maxOrNull() ?: 0.0
        val maxVal = maxOf(maxPrimary, maxSecondary, 100.0)

        fun buildPaths(series: List<Double>): Pair<Path, Path> {
            val linePath = Path()
            val fillPath = Path()
            if (series.isEmpty()) return linePath to fillPath

            if (series.size == 1) {
                val y = topPad + usableH * (1f - (series[0] / maxVal).toFloat().coerceIn(0f, 1f))
                linePath.moveTo(0f, y)
                linePath.lineTo(w, y)
                fillPath.moveTo(0f, h)
                fillPath.lineTo(0f, y)
                fillPath.lineTo(w, y)
                fillPath.lineTo(w, h)
                fillPath.close()
                return linePath to fillPath
            }

            val stepX = w / (series.size - 1).toFloat()
            val pts = series.mapIndexed { idx, v ->
                val x = idx * stepX
                val y = topPad + usableH * (1f - (v / maxVal).toFloat().coerceIn(0f, 1f))
                x to y
            }

            linePath.moveTo(pts.first().first, pts.first().second)
            fillPath.moveTo(pts.first().first, h)
            fillPath.lineTo(pts.first().first, pts.first().second)

            for (i in 1 until pts.size) {
                val prev = pts[i - 1]
                val curr = pts[i]
                val midX = (prev.first + curr.first) / 2f
                linePath.cubicTo(midX, prev.second, midX, curr.second, curr.first, curr.second)
                fillPath.cubicTo(midX, prev.second, midX, curr.second, curr.first, curr.second)
            }

            fillPath.lineTo(pts.last().first, h)
            fillPath.close()
            return linePath to fillPath
        }

        // Subtle baseline
        drawLine(
            color = lineColor.copy(alpha = 0.16f),
            start = androidx.compose.ui.geometry.Offset(0f, h - 1.dp.toPx()),
            end = androidx.compose.ui.geometry.Offset(w, h - 1.dp.toPx()),
            strokeWidth = 1.dp.toPx()
        )

        if (secondaryValues != null && secondaryValues.isNotEmpty()) {
            val (secLine, secFill) = buildPaths(secondaryValues)
            drawPath(
                path = secFill,
                brush = Brush.verticalGradient(
                    colors = listOf(secondaryColor.copy(alpha = 0.18f), Color.Transparent)
                )
            )
            drawPath(
                path = secLine,
                color = secondaryColor,
                style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        if (values.isNotEmpty()) {
            val (primLine, primFill) = buildPaths(values)
            drawPath(
                path = primFill,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.28f), Color.Transparent)
                )
            )
            drawPath(
                path = primLine,
                color = lineColor,
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}
