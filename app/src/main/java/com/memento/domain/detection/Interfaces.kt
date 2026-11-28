package com.memento.domain.detection

import com.memento.core.model.ScreenshotCandidate

data class BurstSession(
    val sessionId: Long,
    val items: List<ScreenshotCandidate>,
    val openedAtEpochMs: Long,
    val lastAddedAtEpochMs: Long,
)

interface ScreenshotDetectionSink {
    suspend fun onBurstUpdated(session: BurstSession)
    suspend fun onSessionClosed()
}
