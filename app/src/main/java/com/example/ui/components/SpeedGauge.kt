package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.FormattedSpeed
import com.example.ui.theme.LocalNetPulseColors
import com.example.ui.theme.TabularNumberStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.sin

/**
 * Computes a smooth logarithmic normalized fraction (0f..1f) from bytes/second
 * so both small byte/KB activity and high MB/GB bursts animate clearly.
 */
fun speedToGaugeFraction(bytesPerSecond: Double): Float {
    if (bytesPerSecond <= 1.0) return 0f
    // Maps 1 B/s -> 0.0, 1 KB/s -> ~0.33, 1 MB/s -> ~0.66, 1 GB/s -> 1.0
    val normalized = log10(bytesPerSecond) / 9.0
    return normalized.toFloat().coerceIn(0f, 1f)
}

@Composable
fun SpeedGauge(
    combinedSpeed: FormattedSpeed,
    bytesPerSecond: Double,
    activeInterfaceLabel: String,
    isMonitoring: Boolean,
    modifier: Modifier = Modifier
) {
    val customColors = LocalNetPulseColors.current
    val trackColor = MaterialTheme.colorScheme.outlineVariant
    val labelMuted = MaterialTheme.colorScheme.onSurfaceVariant
    val targetFraction = if (isMonitoring) speedToGaugeFraction(bytesPerSecond) else 0f
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessLow
        ),
        label = "speed_gauge_fraction"
    )

    val cdText = stringResource(R.string.cd_speed_gauge) + ": " + combinedSpeed.display

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.18f)
            .semantics { contentDescription = cdText },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
            val strokeWidth = size.minDimension * 0.068f
            val inset = strokeWidth * 1.15f
            val diameter = size.minDimension - inset * 2f
            val arcSize = Size(diameter, diameter)
            val topLeft = Offset(
                x = (size.width - diameter) / 2f,
                y = (size.height - diameter) / 2f + size.minDimension * 0.06f
            )
            val center = Offset(topLeft.x + diameter / 2f, topLeft.y + diameter / 2f)
            val radius = diameter / 2f

            val startAngle = 145f
            val sweepTotal = 250f

            // Outer precision tick marks
            val tickCount = 36
            val tickOuterR = radius + strokeWidth * 0.92f
            val tickInnerBase = radius + strokeWidth * 0.62f
            for (i in 0..tickCount) {
                val frac = i.toFloat() / tickCount
                val angleDeg = startAngle + frac * sweepTotal
                val rad = angleDeg * (PI / 180.0)
                val isMajor = i % 6 == 0
                val innerR = if (isMajor) tickInnerBase - 4.dp.toPx() else tickInnerBase
                val start = Offset(
                    center.x + (innerR * cos(rad)).toFloat(),
                    center.y + (innerR * sin(rad)).toFloat()
                )
                val end = Offset(
                    center.x + (tickOuterR * cos(rad)).toFloat(),
                    center.y + (tickOuterR * sin(rad)).toFloat()
                )
                val tickActive = frac <= animatedFraction && animatedFraction > 0.01f
                drawLine(
                    color = when {
                        tickActive -> customColors.indicator.copy(alpha = 0.9f)
                        isMajor -> labelMuted.copy(alpha = 0.5f)
                        else -> labelMuted.copy(alpha = 0.2f)
                    },
                    start = start,
                    end = end,
                    strokeWidth = if (isMajor) 2.2.dp.toPx() else 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Track arc
            drawArc(
                color = trackColor.copy(alpha = if (customColors.isDark) 0.55f else 0.7f),
                startAngle = startAngle,
                sweepAngle = sweepTotal,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // Active glowing arc
            val activeSweep = (sweepTotal * animatedFraction).coerceAtLeast(if (animatedFraction > 0f) 4f else 0f)
            if (activeSweep > 0f) {
                val sweepBrush = Brush.linearGradient(
                    colors = listOf(
                        customColors.indicator.copy(alpha = 0.55f),
                        customColors.indicator,
                        customColors.uploadAccent.copy(alpha = 0.95f)
                    ),
                    start = Offset(topLeft.x, topLeft.y + diameter),
                    end = Offset(topLeft.x + diameter, topLeft.y)
                )

                // Soft outer halo
                drawArc(
                    color = customColors.indicator.copy(alpha = if (customColors.isDark) 0.18f else 0.12f),
                    startAngle = startAngle,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth * 1.9f, cap = StrokeCap.Round)
                )

                drawArc(
                    brush = sweepBrush,
                    startAngle = startAngle,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                // Glowing tip dot
                val tipRad = (startAngle + activeSweep) * (PI / 180.0)
                val tip = Offset(
                    center.x + (radius * cos(tipRad)).toFloat(),
                    center.y + (radius * sin(tipRad)).toFloat()
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.95f),
                    radius = strokeWidth * 0.28f,
                    center = tip
                )
            }
        }

        // Center hero readout (strictly <= 3 digits)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(top = 18.dp)
        ) {
            Text(
                text = stringResource(R.string.meter_combined_label),
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 1.6.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = combinedSpeed.numberText,
                    style = TabularNumberStyle.copy(
                        fontSize = 62.sp,
                        lineHeight = 64.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-2.0).sp
                    ),
                    color = customColors.indicator,
                    maxLines = 1
                )
            }
            Text(
                text = combinedSpeed.unit,
                style = TabularNumberStyle.copy(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                ),
                color = customColors.indicator.copy(alpha = 0.86f)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = activeInterfaceLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Scale markers at bottom of arc
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 42.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "0 B",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
            Text(
                text = "1G",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
        }
    }
}
