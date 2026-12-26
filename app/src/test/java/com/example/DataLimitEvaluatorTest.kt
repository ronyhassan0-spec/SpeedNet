package com.example

import com.example.domain.DataLimitEvaluator
import com.example.domain.DataLimitStage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DataLimitEvaluatorTest {

    @Test
    fun ninetyMbpsOnFiveGbWarnsNearFourPointEightZeroGb() {
        val fiveGb = 5L * DataLimitEvaluator.ONE_GB_BYTES
        val ninetyMbpsInBps = 90_000_000.0 / 8.0 // 11.25 MB/s

        val statusAt4_70 = DataLimitEvaluator.evaluate(
            enabled = true,
            usedBytes = 4_700_000_000L,
            limitBytes = fiveGb,
            downloadBps = ninetyMbpsInBps,
            speedAware = true,
            warningPercent = 96,
            leadSeconds = 18
        )
        assertEquals(DataLimitStage.SAFE, statusAt4_70.stage)
        // Warning threshold should be right around 4.80 GB (4,797,500,000 bytes -> formats as "4.80 GB")
        assertEquals("4.80 GB", DataLimitEvaluator.formatPreciseBytes(statusAt4_70.warningThresholdBytes))

        val statusAt4_80 = DataLimitEvaluator.evaluate(
            enabled = true,
            usedBytes = 4_800_000_000L,
            limitBytes = fiveGb,
            downloadBps = ninetyMbpsInBps,
            speedAware = true,
            warningPercent = 96,
            leadSeconds = 18
        )
        assertEquals(DataLimitStage.APPROACHING, statusAt4_80.stage)
        assertTrue(statusAt4_80.estimatedSecondsToLimit in 15L..22L)
    }

    @Test
    fun reachedStageTriggersAtOrAboveLimit() {
        val status = DataLimitEvaluator.evaluate(
            enabled = true,
            usedBytes = 5_000_000_000L,
            limitBytes = 5_000_000_000L,
            downloadBps = 10_000_000.0,
            speedAware = true,
            warningPercent = 96,
            leadSeconds = 18
        )
        assertEquals(DataLimitStage.REACHED, status.stage)
        assertEquals(0L, status.remainingBytes)
    }

    @Test
    fun disabledStageNeverAlerts() {
        val status = DataLimitEvaluator.evaluate(
            enabled = false,
            usedBytes = 9_000_000_000L,
            limitBytes = 5_000_000_000L,
            downloadBps = 12_000_000.0,
            speedAware = true,
            warningPercent = 96,
            leadSeconds = 18
        )
        assertEquals(DataLimitStage.DISABLED, status.stage)
    }
}
