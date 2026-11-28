package com.memento.core

import com.memento.core.time.DurationFormatter
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class DurationFormatterTest {

    @Test
    fun formatShortHandlesZeroNegativeSecondsMinutesHoursAndDays() {
        assertEquals("0s", DurationFormatter.formatShort(-5_000L))
        assertEquals("0s", DurationFormatter.formatShort(0L))
        assertEquals("0s", DurationFormatter.formatShort(999L))
        assertEquals("1s", DurationFormatter.formatShort(1_000L))
        assertEquals("30s", DurationFormatter.formatShort(30_000L))
        assertEquals("59s", DurationFormatter.formatShort(59_999L))

        assertEquals("1m", DurationFormatter.formatShort(60_000L))
        assertEquals("15m", DurationFormatter.formatShort(15 * 60_000L))
        assertEquals("59m", DurationFormatter.formatShort(59 * 60_000L + 59_000L))

        assertEquals("1h", DurationFormatter.formatShort(3_600_000L))
        assertEquals("6h", DurationFormatter.formatShort(6 * 3_600_000L))
        assertEquals("24h", DurationFormatter.formatShort(24 * 3_600_000L))
        assertEquals("36h", DurationFormatter.formatShort(36 * 3_600_000L))
        assertEquals("47h", DurationFormatter.formatShort(47 * 3_600_000L))

        assertEquals("2d", DurationFormatter.formatShort(48 * 3_600_000L))
        assertEquals("3d", DurationFormatter.formatShort(3 * 86_400_000L))
        assertEquals("7d", DurationFormatter.formatShort(7 * 86_400_000L))
    }

    @Test
    fun formatRemainingHandlesExpiredSubMinuteMinutesHoursAndDays() {
        assertEquals("Expired", DurationFormatter.formatRemaining(-1L))
        assertEquals("Expired", DurationFormatter.formatRemaining(0L))

        assertEquals("< 1m left", DurationFormatter.formatRemaining(1L))
        assertEquals("< 1m left", DurationFormatter.formatRemaining(30_000L))
        assertEquals("< 1m left", DurationFormatter.formatRemaining(59_999L))

        assertEquals("1m left", DurationFormatter.formatRemaining(60_000L))
        assertEquals("15m left", DurationFormatter.formatRemaining(15 * 60_000L))
        assertEquals("59m left", DurationFormatter.formatRemaining(59 * 60_000L + 59_000L))

        assertEquals("1h left", DurationFormatter.formatRemaining(3_600_000L))
        assertEquals("6h left", DurationFormatter.formatRemaining(6 * 3_600_000L))
        assertEquals(
            "23h 14m left",
            DurationFormatter.formatRemaining(23 * 3_600_000L + 14 * 60_000L + 45_000L),
        )

        assertEquals("1d left", DurationFormatter.formatRemaining(86_400_000L))
        assertEquals(
            "2d 3h left",
            DurationFormatter.formatRemaining(2 * 86_400_000L + 3 * 3_600_000L + 50 * 60_000L),
        )
    }

    @Test
    fun formatMbFreedUsesBinaryMibAndLocaleUs() {
        assertEquals("0.0 MB", DurationFormatter.formatMbFreed(-1_048_576L))
        assertEquals("0.0 MB", DurationFormatter.formatMbFreed(0L))
        assertEquals("0.0 MB", DurationFormatter.formatMbFreed(1L))
        assertEquals("0.5 MB", DurationFormatter.formatMbFreed(512L * 1024L))
        assertEquals("1.0 MB", DurationFormatter.formatMbFreed(1024L * 1024L))
        assertEquals("1.5 MB", DurationFormatter.formatMbFreed(1536L * 1024L))
        // 10_000_000 decimal bytes = 9.5367 MiB -> proves binary MiB (not 10.0 MB)
        assertEquals("9.5 MB", DurationFormatter.formatMbFreed(10_000_000L))
        // >= 1024 MiB stays formatted in MB per contract
        assertEquals("1024.0 MB", DurationFormatter.formatMbFreed(1024L * 1024L * 1024L))
        assertEquals("1536.0 MB", DurationFormatter.formatMbFreed(1536L * 1024L * 1024L))

        val previousLocale = Locale.getDefault()
        try {
            Locale.setDefault(Locale.FRANCE)
            assertEquals("1.5 MB", DurationFormatter.formatMbFreed(1536L * 1024L))
        } finally {
            Locale.setDefault(previousLocale)
        }
    }
}
