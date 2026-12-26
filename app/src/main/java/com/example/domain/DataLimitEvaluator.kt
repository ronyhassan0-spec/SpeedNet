package com.example.domain

import kotlin.math.roundToLong

enum class DataLimitStage {
    DISABLED,
    SAFE,
    APPROACHING,
    REACHED
}

data class DataLimitStatus(
    val stage: DataLimitStage,
    val usedBytes: Long,
    val limitBytes: Long,
    val warningThresholdBytes: Long,
    val remainingBytes: Long,
    val progressFraction: Float,
    val warningFraction: Float,
    val estimatedSecondsToLimit: Long?,
    val downloadMbps: Double,
    val dynamicBufferBytes: Long
)

/**
 * Evaluates data limit thresholds with speed-aware pre-warning.
 *
 * Example:
 * - Data limit = 5.00 GB (5,000,000,000 bytes)
 * - Download speed ≈ 90 Mbps (11.25 MB/s)
 * - Lead buffer = max(limit * (100 - warningPercent)%, downloadBps * leadSeconds)
 *   At default warningPercent = 96% and leadSeconds = 18s:
 *   - 4% of 5 GB = 200 MB
 *   - 11.25 MB/s * 18s = 202.5 MB
 *   - Warning triggers at ~4.80 GB, giving the user ~18s heads-up before hitting 5.00 GB.
 */
object DataLimitEvaluator {

    const val ONE_MB_BYTES = 1_000_000L
    const val ONE_GB_BYTES = 1_000_000_000L
    const val DEFAULT_LIMIT_BYTES = 5L * ONE_GB_BYTES

    val PRESET_LIMITS_BYTES = listOf(
        500L * ONE_MB_BYTES to "500 MB",
        1L * ONE_GB_BYTES to "1 GB",
        2L * ONE_GB_BYTES to "2 GB",
        5L * ONE_GB_BYTES to "5 GB",
        10L * ONE_GB_BYTES to "10 GB",
        20L * ONE_GB_BYTES to "20 GB"
    )

    fun evaluate(
        enabled: Boolean,
        usedBytes: Long,
        limitBytes: Long,
        downloadBps: Double,
        speedAware: Boolean,
        warningPercent: Int,
        leadSeconds: Int
    ): DataLimitStatus {
        val safeLimit = limitBytes.coerceAtLeast(10L * ONE_MB_BYTES)
        val safeUsed = usedBytes.coerceAtLeast(0L)
        val safeDlBps = downloadBps.coerceAtLeast(0.0)
        val dlMbps = (safeDlBps * 8.0) / 1_000_000.0

        val clampedPct = warningPercent.coerceIn(70, 99)
        val baseBufferBytes = ((safeLimit * (100 - clampedPct)) / 100.0).roundToLong()

        val speedBufferBytes = if (speedAware && safeDlBps > 0.0) {
            (safeDlBps * leadSeconds.coerceIn(5, 60)).roundToLong()
        } else {
            0L
        }

        // Cap the dynamic pre-warning buffer at 25% of the limit so warnings remain meaningful on tiny caps.
        val maxBufferBytes = (safeLimit * 0.25).roundToLong()
        val effectiveBufferBytes = maxOf(baseBufferBytes, speedBufferBytes).coerceIn(0L, maxBufferBytes)
        val warningThresholdBytes = (safeLimit - effectiveBufferBytes).coerceAtLeast(1L)

        val remainingBytes = (safeLimit - safeUsed).coerceAtLeast(0L)
        val progressFraction = (safeUsed.toDouble() / safeLimit.toDouble()).toFloat().coerceIn(0f, 1f)
        val warningFraction = (warningThresholdBytes.toDouble() / safeLimit.toDouble()).toFloat().coerceIn(0.1f, 0.99f)

        val etaSeconds = if (safeDlBps >= 1_000.0 && remainingBytes > 0L) {
            (remainingBytes.toDouble() / safeDlBps).roundToLong().coerceAtLeast(1L)
        } else {
            null
        }

        val stage = when {
            !enabled -> DataLimitStage.DISABLED
            safeUsed >= safeLimit -> DataLimitStage.REACHED
            safeUsed >= warningThresholdBytes -> DataLimitStage.APPROACHING
            else -> DataLimitStage.SAFE
        }

        return DataLimitStatus(
            stage = stage,
            usedBytes = safeUsed,
            limitBytes = safeLimit,
            warningThresholdBytes = warningThresholdBytes,
            remainingBytes = remainingBytes,
            progressFraction = progressFraction,
            warningFraction = warningFraction,
            estimatedSecondsToLimit = etaSeconds,
            downloadMbps = dlMbps,
            dynamicBufferBytes = effectiveBufferBytes
        )
    }

    /** Formats exact GB/MB values for precise threshold display (e.g., "4.80 GB" / "5.00 GB"). */
    fun formatPreciseBytes(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L).toDouble()
        return when {
            safe >= ONE_GB_BYTES -> String.format(java.util.Locale.US, "%.2f GB", safe / ONE_GB_BYTES)
            safe >= ONE_MB_BYTES -> {
                val mb = safe / ONE_MB_BYTES
                if (mb >= 100.0) String.format(java.util.Locale.US, "%.0f MB", mb)
                else String.format(java.util.Locale.US, "%.1f MB", mb)
            }
            else -> SpeedFormatter.formatBytes(bytes).display
        }
    }

    fun formatEta(seconds: Long?): String {
        if (seconds == null || seconds <= 0L) return "—"
        return when {
            seconds < 60L -> "~${seconds}s"
            seconds < 3600L -> "~${seconds / 60L}m ${seconds % 60L}s"
            else -> "~${seconds / 3600L}h ${(seconds % 3600L) / 60L}m"
        }
    }
}
