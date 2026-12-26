package com.example

import com.example.domain.SpeedFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeedFormatterTest {

    private fun assertAtMostThreeDigits(numberText: String) {
        val digitCount = numberText.count { it.isDigit() }
        assertTrue(
            "Expected at most 3 digits in '$numberText', found $digitCount",
            digitCount <= 3
        )
    }

    @Test
    fun formatsBytesToKilobytesWithoutExceedingThreeDigits() {
        val zero = SpeedFormatter.formatSpeed(0.0)
        assertEquals("0", zero.numberText)
        assertEquals("B/s", zero.unit)
        assertAtMostThreeDigits(zero.numberText)

        val nine = SpeedFormatter.formatSpeed(9.0)
        assertEquals("9", nine.numberText)
        assertEquals("B/s", nine.unit)

        val maxBytes = SpeedFormatter.formatSpeed(999.0)
        assertEquals("999", maxBytes.numberText)
        assertEquals("B/s", maxBytes.unit)
        assertAtMostThreeDigits(maxBytes.numberText)

        val promoteToKb = SpeedFormatter.formatSpeed(999.6)
        assertEquals("1.0", promoteToKb.numberText)
        assertEquals("KB/s", promoteToKb.unit)
        assertAtMostThreeDigits(promoteToKb.numberText)

        val oneKb = SpeedFormatter.formatSpeed(1000.0)
        assertEquals("1.0", oneKb.numberText)
        assertEquals("KB/s", oneKb.unit)
        assertAtMostThreeDigits(oneKb.numberText)
    }

    @Test
    fun formatsKilobytesMegabytesGigabytesWithoutExceedingThreeDigits() {
        val kb99 = SpeedFormatter.formatSpeed(99_940.0)
        assertEquals("99.9", kb99.numberText)
        assertEquals("KB/s", kb99.unit)
        assertAtMostThreeDigits(kb99.numberText)

        val kb100 = SpeedFormatter.formatSpeed(99_950.0)
        assertEquals("100", kb100.numberText)
        assertEquals("KB/s", kb100.unit)
        assertAtMostThreeDigits(kb100.numberText)

        val kb999 = SpeedFormatter.formatSpeed(999_499.0)
        assertEquals("999", kb999.numberText)
        assertEquals("KB/s", kb999.unit)
        assertAtMostThreeDigits(kb999.numberText)

        val promoteToMb = SpeedFormatter.formatSpeed(999_500.0)
        assertEquals("1.0", promoteToMb.numberText)
        assertEquals("MB/s", promoteToMb.unit)
        assertAtMostThreeDigits(promoteToMb.numberText)

        val mb12 = SpeedFormatter.formatSpeed(12_400_000.0)
        assertEquals("12.4", mb12.numberText)
        assertEquals("MB/s", mb12.unit)
        assertAtMostThreeDigits(mb12.numberText)

        val mb125 = SpeedFormatter.formatSpeed(125_400_000.0)
        assertEquals("125", mb125.numberText)
        assertEquals("MB/s", mb125.unit)
        assertAtMostThreeDigits(mb125.numberText)

        val promoteToGb = SpeedFormatter.formatSpeed(999_500_000.0)
        assertEquals("1.0", promoteToGb.numberText)
        assertEquals("GB/s", promoteToGb.unit)
        assertAtMostThreeDigits(promoteToGb.numberText)

        val promoteToTb = SpeedFormatter.formatSpeed(999_500_000_000.0)
        assertEquals("1.0", promoteToTb.numberText)
        assertEquals("TB/s", promoteToTb.unit)
        assertAtMostThreeDigits(promoteToTb.numberText)
    }

    @Test
    fun handlesEdgeAndInvalidValuesSafely() {
        assertEquals("0 B/s", SpeedFormatter.formatSpeed(-42.0).display)
        assertEquals("0 B/s", SpeedFormatter.formatSpeed(Double.NaN).display)
        assertEquals("0 B/s", SpeedFormatter.formatSpeed(Double.POSITIVE_INFINITY).display)
    }

    @Test
    fun formatsByteTotalsWithinThreeDigits() {
        assertEquals("0 B", SpeedFormatter.formatBytes(0L).display)
        assertEquals("999 B", SpeedFormatter.formatBytes(999L).display)
        assertEquals("1.0 KB", SpeedFormatter.formatBytes(1000L).display)
        assertEquals("1.5 MB", SpeedFormatter.formatBytes(1_500_000L).display)
        assertEquals("2.3 GB", SpeedFormatter.formatBytes(2_300_000_000L).display)
    }
}
