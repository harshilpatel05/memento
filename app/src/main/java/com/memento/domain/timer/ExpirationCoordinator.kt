package com.memento.domain.timer

import com.memento.core.model.DeletionMode
import com.memento.core.model.StorageStats
import com.memento.core.time.Clock
import com.memento.data.db.ScreenshotDao
import com.memento.data.db.StorageStatsEntity
import com.memento.data.settings.SettingsRepository
import com.memento.platform.notifications.NotificationDispatcher
import com.memento.platform.permissions.PermissionChecker
import com.memento.platform.scheduler.TimerScheduler
import com.memento.platform.storage.DeleteOutcome
import com.memento.platform.storage.SilentFileDeleter
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class ExpirationCoordinator(
    private val screenshotDao: ScreenshotDao,
    private val settingsRepository: SettingsRepository,
    private val silentFileDeleter: SilentFileDeleter,
    private val notificationDispatcher: NotificationDispatcher,
    private val permissionChecker: PermissionChecker,
    private val timerScheduler: TimerScheduler,
    private val clock: Clock,
) {
    private val mutex = Mutex()

    suspend fun checkExpirationsAndSchedule(): Boolean = mutex.withLock {
        val now = clock.nowEpochMs()
        val settings = settingsRepository.getCurrent()

        // 1. Process Pre-delete Warnings
        val pendingWarnings = screenshotDao.getPendingWarnings(now)
        if (pendingWarnings.isNotEmpty()) {
            val unexpiredWarnings = pendingWarnings.filter { it.expiresAtEpochMs > now }
            if (unexpiredWarnings.isNotEmpty()) {
                val minRemaining = unexpiredWarnings.minOf { it.expiresAtEpochMs - now }
                notificationDispatcher.showPreDeleteWarning(
                    items = unexpiredWarnings.map { it.toDomain() },
                    mode = settings.deletionMode,
                    remainingMs = minRemaining,
                )
            }
            // Mark all warningSent = true
            for (item in pendingWarnings) {
                screenshotDao.updateTemporary(item.copy(warningSent = true))
            }
        }

        // 2. Process Expired Items
        val expired = screenshotDao.getExpiredScreenshots(now)
        if (expired.isNotEmpty()) {
            if (!permissionChecker.hasAllFilesAccess()) {
                notificationDispatcher.showAllFilesPermissionNeededWarning(expired.size)
            } else {
                for (item in expired) {
                    val domainItem = item.toDomain()
                    val outcome = silentFileDeleter.deleteOrTrash(
                        screenshot = domainItem,
                        mode = settings.deletionMode,
                        nowEpochMs = now,
                    )

                    when (outcome) {
                        is DeleteOutcome.PermanentlyDeleted -> {
                            screenshotDao.deleteTemporary(item.id)
                            updateStats(deletedCountDelta = 1, bytesFreedDelta = outcome.bytesFreed)
                        }
                        is DeleteOutcome.MovedToTrash -> {
                            screenshotDao.deleteTemporary(item.id)
                            screenshotDao.insertTrashed(
                                com.memento.data.db.TrashedScreenshotEntity(
                                    id = outcome.trashedItem.id,
                                    originalMediaStoreId = outcome.trashedItem.originalMediaStoreId,
                                    originalFilePath = outcome.trashedItem.originalFilePath,
                                    originalRelativePath = outcome.trashedItem.originalRelativePath,
                                    trashFilePath = outcome.trashedItem.trashFilePath,
                                    displayName = outcome.trashedItem.displayName,
                                    mimeType = outcome.trashedItem.mimeType,
                                    sizeBytes = outcome.trashedItem.sizeBytes,
                                    trashedAtEpochMs = outcome.trashedItem.trashedAtEpochMs,
                                ),
                            )
                            updateStats(trashedCountDelta = 1, bytesTrashedDelta = outcome.trashedItem.sizeBytes)
                        }
                        is DeleteOutcome.AlreadyMissing -> {
                            screenshotDao.deleteTemporary(item.id)
                        }
                        is DeleteOutcome.PermissionMissing -> {
                            notificationDispatcher.showAllFilesPermissionNeededWarning(expired.size)
                            break
                        }
                        is DeleteOutcome.Failed -> {
                        }
                    }
                }
            }
        }

        // 3. Schedule next trigger (earliest of next warning or next expiration)
        scheduleNextWakeup()
        return true
    }

    suspend fun scheduleNextWakeup() {
        val nextWarning = screenshotDao.getNextWarningEpochMs()
        val nextExpiration = screenshotDao.getNextExpirationEpochMs()

        val nextTrigger = listOfNotNull(nextWarning, nextExpiration).minOrNull()
        if (nextTrigger != null) {
            timerScheduler.scheduleNext(nextTrigger)
        } else {
            timerScheduler.cancelAll()
        }
    }

    private suspend fun updateStats(
        deletedCountDelta: Int = 0,
        bytesFreedDelta: Long = 0L,
        trashedCountDelta: Int = 0,
        bytesTrashedDelta: Long = 0L,
    ) {
        val current = screenshotDao.getStats() ?: StorageStatsEntity()
        val updated = current.copy(
            deletedCount = (current.deletedCount + deletedCountDelta).coerceAtLeast(0),
            totalBytesFreed = (current.totalBytesFreed + bytesFreedDelta).coerceAtLeast(0L),
            trashedCount = (current.trashedCount + trashedCountDelta).coerceAtLeast(0),
            totalBytesInTrash = (current.totalBytesInTrash + bytesTrashedDelta).coerceAtLeast(0L),
        )
        screenshotDao.setStats(updated)
    }
}
