package com.example.domain

import kotlin.math.roundToLong

data class FormattedSpeed(
    val numberText: String,
    val unit: String,
    val shortUnit: String
) {
    val display: String get() = "$numberText $unit"
    val compactDisplay: String get() = "$numberText$shortUnit"
}

/**
 * Formats network speeds and byte totals using decimal SI prefixes (base 1000)
 * with a strict invariant: the formatted number NEVER displays more than 3 digits.
 *
 * Examples:
 * - 0 B/s        -> "0"   "B/s"
 * - 9 B/s        -> "9"   "B/s"
 * - 999 B/s      -> "999" "B/s"
 * - 999.6 B/s    -> "1.0" "KB/s"  (promotes instead of showing 1000)
 * - 1000 B/s     -> "1.0" "KB/s"
 * - 9940 B/s     -> "9.9" "KB/s"
 * - 9950 B/s     -> "10.0" "KB/s"
 * - 99940 B/s    -> "99.9" "KB/s"
 * - 99950 B/s    -> "100" "KB/s"
 * - 999499 B/s   -> "999" "KB/s"
 * - 999500 B/s   -> "1.0" "MB/s"
 * - 12500000 B/s -> "12.5" "MB/s"
 * - 125400000    -> "125" "MB/s"
 * - 999500000    -> "1.0" "GB/s"
 */
object SpeedFormatter {

    private val SPEED_UNITS = arrayOf("B/s", "KB/s", "MB/s", "GB/s", "TB/s", "PB/s")
    private val SHORT_SPEED_UNITS = arrayOf("B", "K", "M", "G", "T", "P")
    private val BYTE_UNITS = arrayOf("B", "KB", "MB", "GB", "TB", "PB")

    fun formatSpeed(bytesPerSecond: Double): FormattedSpeed {
        val safeValue = if (bytesPerSecond.isNaN() || bytesPerSecond.isInfinite() || bytesPerSecond < 0.0) {
            0.0
        } else {
            bytesPerSecond
        }

        if (safeValue < 999.5) {
            val rounded = safeValue.roundToLong().coerceIn(0L, 999L)
            return FormattedSpeed(
                numberText = rounded.toString(),
                unit = SPEED_UNITS[0],
                shortUnit = SHORT_SPEED_UNITS[0]
            )
        }

        var value = safeValue / 1000.0
        var unitIndex = 1

        while (unitIndex < SPEED_UNITS.lastIndex) {
            // Check if rounding at 0 decimal places would hit 1000
            if (value >= 999.5) {
                value /= 1000.0
                unitIndex++
            } else {
                break
            }
        }

        val numberText = formatScaledValue(value, unitIndex == SPEED_UNITS.lastIndex)
        return FormattedSpeed(
            numberText = numberText,
            unit = SPEED_UNITS[unitIndex],
            shortUnit = SHORT_SPEED_UNITS[unitIndex]
        )
    }

    fun formatBytes(bytes: Long): FormattedSpeed {
        val safeBytes = bytes.coerceAtLeast(0L).toDouble()
        if (safeBytes < 999.5) {
            val rounded = safeBytes.roundToLong().coerceIn(0L, 999L)
            return FormattedSpeed(
                numberText = rounded.toString(),
                unit = BYTE_UNITS[0],
                shortUnit = BYTE_UNITS[0]
            )
        }

        var value = safeBytes / 1000.0
        var unitIndex = 1

        while (unitIndex < BYTE_UNITS.lastIndex && value >= 999.5) {
            value /= 1000.0
            unitIndex++
        }

        val numberText = formatScaledValue(value, unitIndex == BYTE_UNITS.lastIndex)
        return FormattedSpeed(
            numberText = numberText,
            unit = BYTE_UNITS[unitIndex],
            shortUnit = BYTE_UNITS[unitIndex]
        )
    }

    private fun formatScaledValue(value: Double, isLastUnit: Boolean): String {
        val capped = if (isLastUnit && value > 999.0) 999.0 else value
        return when {
            capped < 99.95 -> {
                val tenths = (capped * 10.0).roundToLong()
                val whole = tenths / 10L
                val frac = tenths % 10L
                if (whole >= 100L) {
                    whole.toString()
                } else {
                    "$whole.$frac"
                }
            }
            else -> {
                capped.roundToLong().coerceIn(0L, 999L).toString()
            }
        }
    }
}
