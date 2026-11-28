package com.memento.domain.timer

class TimerPolicy(
    private val defaultWarningLeadMs: Long = 5 * 60_000L,
) {
    fun calculateTimestamps(nowEpochMs: Long, durationMs: Long): Pair<Long, Long> {
        val expiresAt = nowEpochMs + durationMs
        // If duration is short (<= warning lead time), warning fires after 1/2 of duration
        val warningLead = if (durationMs <= defaultWarningLeadMs) {
            durationMs / 2
        } else {
            defaultWarningLeadMs
        }
        val warningAt = expiresAt - warningLead
        return Pair(warningAt, expiresAt)
    }
}
