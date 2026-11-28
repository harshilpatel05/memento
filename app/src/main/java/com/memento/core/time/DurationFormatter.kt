package com.memento.core.time

import java.util.Locale

object DurationFormatter {
    private const val SECOND_MS = 1_000L
    private const val MINUTE_MS = 60_000L
    private const val HOUR_MS = 3_600_000L
    private const val DAY_MS = 86_400_000L
    private const val BYTES_PER_MIB = 1024.0 * 1024.0

    fun formatShort(durationMs: Long): String {
        if (durationMs <= 0L) return "0s"
        val totalSeconds = durationMs / SECOND_MS
        if (totalSeconds < 60L) return "${totalSeconds}s"
        val totalMinutes = durationMs / MINUTE_MS
        if (totalMinutes < 60L) return "${totalMinutes}m"
        val totalHours = durationMs / HOUR_MS
        if (totalHours < 48L) return "${totalHours}h"
        val totalDays = durationMs / DAY_MS
        return "${totalDays}d"
    }

    fun formatRemaining(remainingMs: Long): String {
        if (remainingMs <= 0L) return "Expired"
        if (remainingMs < MINUTE_MS) return "< 1m left"
        if (remainingMs < HOUR_MS) {
            val minutes = remainingMs / MINUTE_MS
            return "${minutes}m left"
        }
        if (remainingMs < DAY_MS) {
            val hours = remainingMs / HOUR_MS
            val minutes = (remainingMs % HOUR_MS) / MINUTE_MS
            return if (minutes == 0L) "${hours}h left" else "${hours}h ${minutes}m left"
        }
        val days = remainingMs / DAY_MS
        val hours = (remainingMs % DAY_MS) / HOUR_MS
        return if (hours == 0L) "${days}d left" else "${days}d ${hours}h left"
    }

    fun formatMbFreed(bytes: Long): String {
        if (bytes <= 0L) return "0.0 MB"
        val mib = bytes / BYTES_PER_MIB
        return String.format(Locale.US, "%.1f MB", mib)
    }
}
