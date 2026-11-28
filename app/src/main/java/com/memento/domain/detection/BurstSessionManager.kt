package com.memento.domain.detection

import com.memento.core.model.ScreenshotCandidate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class BurstSessionManager(
    private val burstWindowMs: Long = 5_000L,
    private val sink: ScreenshotDetectionSink,
    private val scope: CoroutineScope,
) {
    private val mutex = Mutex()
    private val currentItems = mutableListOf<ScreenshotCandidate>()
    private var sessionOpenEpochMs = 0L
    private var lastAddedEpochMs = 0L
    private var autoCloseJob: Job? = null
    private var currentSessionId = 0L

    suspend fun onNewScreenshot(candidate: ScreenshotCandidate, nowEpochMs: Long) {
        mutex.withLock {
            autoCloseJob?.cancel()
            val existing = currentItems.find { it.mediaStoreId == candidate.mediaStoreId }
            if (existing == null) {
                if (currentItems.isEmpty()) {
                    currentSessionId = nowEpochMs
                    sessionOpenEpochMs = nowEpochMs
                }
                currentItems.add(candidate)
                lastAddedEpochMs = nowEpochMs
            }

            val session = BurstSession(
                sessionId = currentSessionId,
                items = currentItems.toList(),
                openedAtEpochMs = sessionOpenEpochMs,
                lastAddedAtEpochMs = lastAddedEpochMs,
            )
            sink.onBurstUpdated(session)

            if (burstWindowMs > 0) {
                autoCloseJob = scope.launch {
                    delay(burstWindowMs)
                    closeSession()
                }
            }
        }
    }

    suspend fun closeSession() {
        mutex.withLock {
            autoCloseJob?.cancel()
            autoCloseJob = null
            currentItems.clear()
            sessionOpenEpochMs = 0L
            lastAddedEpochMs = 0L
            sink.onSessionClosed()
        }
    }
}
