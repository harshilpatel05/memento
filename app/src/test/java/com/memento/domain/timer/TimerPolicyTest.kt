package com.memento.domain.timer

import org.junit.Assert.assertEquals
import org.junit.Test

class TimerPolicyTest {

    private val policy = TimerPolicy(defaultWarningLeadMs = 5 * 60_000L) // 5 min lead

    @Test
    fun testStandard24hDuration() {
        val now = 1_000_000L
        val duration = 24 * 60 * 60_000L // 24h
        val (warningAt, expiresAt) = policy.calculateTimestamps(now, duration)

        assertEquals(now + duration, expiresAt)
        assertEquals(expiresAt - 5 * 60_000L, warningAt)
    }

    @Test
    fun testShortDurationClamping() {
        val now = 1_000_000L
        val duration = 60_000L // 1 minute (less than 5 min lead)
        val (warningAt, expiresAt) = policy.calculateTimestamps(now, duration)

        assertEquals(now + duration, expiresAt)
        // Warning should be clamped to half of the duration
        assertEquals(expiresAt - 30_000L, warningAt)
    }
}
