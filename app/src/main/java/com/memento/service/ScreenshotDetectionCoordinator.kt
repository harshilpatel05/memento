package com.memento.service

import com.memento.core.model.ExclusionReason
import com.memento.core.time.Clock
import com.memento.core.time.DurationFormatter
import com.memento.data.db.ScreenshotDao
import com.memento.data.repository.ScreenshotQueueRepository
import com.memento.data.settings.SettingsRepository
import com.memento.domain.diagnostics.AppDiagnostics
import com.memento.domain.detection.BurstSession
import com.memento.domain.detection.BurstSessionManager
import com.memento.domain.detection.ScreenshotClassifier
import com.memento.domain.detection.ScreenshotDetectionSink
import com.memento.domain.detection.SeenDetectionCache
import com.memento.platform.permissions.PermissionChecker
import com.memento.platform.storage.MediaStoreScreenshotDataSource
import com.memento.ui.overlay.OverlayCallbacks
import com.memento.ui.overlay.OverlayController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class ScreenshotDetectionCoordinator(
    private val dataSource: MediaStoreScreenshotDataSource,
    private val classifier: ScreenshotClassifier,
    private val seenCache: SeenDetectionCache,
    private val burstManager: BurstSessionManager,
    private val screenshotDao: ScreenshotDao,
    private val queueRepository: ScreenshotQueueRepository,
    private val settingsRepository: SettingsRepository,
    private val permissionChecker: PermissionChecker,
    private val overlayController: OverlayController,
    private val clock: Clock,
    private val scope: CoroutineScope,
) : ScreenshotDetectionSink {

    suspend fun onCheckMediaStore() {
        val hasMedia = permissionChecker.hasMediaImagesAccess()
        val canOverlay = permissionChecker.canDrawOverlays()
        val checkTime = System.currentTimeMillis()
        AppDiagnostics.log("Coordinator", "Checking MediaStore at $checkTime ms (hasMediaAccess=$hasMedia, canDrawOverlays=$canOverlay)")

        if (!hasMedia) {
            AppDiagnostics.log("Coordinator", "Aborted check: missing media permission")
            return
        }

        val now = clock.nowEpochMs()
        val candidates = dataSource.queryRecentCandidates()
        if (candidates.isEmpty()) {
            AppDiagnostics.log("Coordinator", "No candidates returned from query")
            return
        }

        val excluded = screenshotDao.getAllExcludedMediaStoreIds().toSet()
        val active = screenshotDao.getAllActiveMediaStoreIds().toSet()

        var hasPendingCandidate = false
        for (candidate in candidates) {
            val seen = seenCache.isSeen(candidate.mediaStoreId)

            if (classifier.isScreenshotPath(candidate) && (candidate.isPending != 0 || candidate.sizeBytes <= 0L) && !seen) {
                hasPendingCandidate = true
            }

            val isScreenshot = classifier.isScreenshot(
                candidate = candidate,
                nowEpochMs = now,
                excludedIds = excluded,
                activeQueueIds = active,
            )

            AppDiagnostics.log(
                "Coordinator",
                "Item #${candidate.mediaStoreId}: name='${candidate.displayName}', path='${candidate.filePath}', rel='${candidate.relativePath}', isPending=${candidate.isPending}, size=${candidate.sizeBytes}, isScreenshot=$isScreenshot, alreadySeen=$seen",
            )

            if (isScreenshot && !seen) {
                seenCache.markSeen(candidate.mediaStoreId)
                AppDiagnostics.log("Coordinator", "Triggering burst manager with candidate #${candidate.mediaStoreId}")
                burstManager.onNewScreenshot(candidate, now)
            }
        }

        if (hasPendingCandidate) {
            AppDiagnostics.log("Coordinator", "Pending screenshot candidate detected; scheduling delayed re-check in 1.5s")
            scope.launch {
                delay(1500L)
                onCheckMediaStore()
            }
        }
    }

    override suspend fun onBurstUpdated(session: BurstSession) {
        val canOverlay = permissionChecker.canDrawOverlays()
        AppDiagnostics.log("Coordinator", "onBurstUpdated with ${session.items.size} item(s). canDrawOverlays=$canOverlay")

        if (!canOverlay) {
            AppDiagnostics.log("Coordinator", "Cannot show overlay: SYSTEM_ALERT_WINDOW permission missing")
            return
        }

        val settings = settingsRepository.getCurrent()
        val durationLabel = DurationFormatter.formatShort(settings.autoDeleteDurationMs)

        overlayController.showOrUpdate(
            screenshotCount = session.items.size,
            durationLabel = durationLabel,
            autoHideDelayMs = settings.autoHideDelayMs,
            hapticsEnabled = settings.hapticsEnabled,
            pillPosition = settings.pillPosition,
            pillAlignment = settings.pillAlignment,
            bottomMarginDp = settings.bottomMarginDp,
            pillWidthDp = settings.pillWidthDp,
            callbacks = OverlayCallbacks(
                onMarkTemporary = {
                    scope.launch {
                        AppDiagnostics.log("Coordinator", "Mark temporary clicked")
                        queueRepository.markTemporary(session.items)
                        burstManager.closeSession()
                    }
                },
                onExclude = {
                    scope.launch {
                        AppDiagnostics.log("Coordinator", "Exclude clicked")
                        queueRepository.excludeScreenshots(session.items, ExclusionReason.SLIDE_DOWN_EXCLUDED)
                        burstManager.closeSession()
                    }
                },
                onDismissKeep = {
                    scope.launch {
                        AppDiagnostics.log("Coordinator", "Dismiss keep clicked")
                        queueRepository.excludeScreenshots(session.items, ExclusionReason.KEPT_FOREVER)
                        burstManager.closeSession()
                    }
                },
            ),
        )
    }

    override suspend fun onSessionClosed() {
        AppDiagnostics.log("Coordinator", "Session closed, hiding overlay")
        overlayController.hide()
    }
}
