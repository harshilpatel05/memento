package com.memento.data.repository

import com.memento.core.model.DeletionMode
import com.memento.core.model.ExclusionReason
import com.memento.core.model.ScreenshotCandidate
import com.memento.core.model.StorageStats
import com.memento.core.model.TemporaryScreenshot
import com.memento.core.model.TrashedScreenshot
import com.memento.core.time.Clock
import com.memento.data.db.ExcludedScreenshotEntity
import com.memento.data.db.ScreenshotDao
import com.memento.data.db.StorageStatsEntity
import com.memento.data.db.TemporaryScreenshotEntity
import com.memento.data.settings.SettingsRepository
import com.memento.domain.timer.ExpirationCoordinator
import com.memento.domain.timer.TimerPolicy
import com.memento.platform.storage.DeleteOutcome
import com.memento.platform.storage.FileOperations
import com.memento.platform.storage.MediaScannerBridge
import com.memento.platform.storage.SilentFileDeleter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File

class DefaultScreenshotQueueRepository(
    private val screenshotDao: ScreenshotDao,
    private val settingsRepository: SettingsRepository,
    private val timerPolicy: TimerPolicy,
    private val expirationCoordinator: ExpirationCoordinator,
    private val silentFileDeleter: SilentFileDeleter,
    private val fileOps: FileOperations,
    private val mediaScanner: MediaScannerBridge,
    private val clock: Clock,
) : ScreenshotQueueRepository {

    override fun observeActiveQueue(): Flow<List<TemporaryScreenshot>> {
        return screenshotDao.observeActiveQueue().map { list ->
            list.map { it.toDomain() }
        }
    }

    override fun observeTrashedItems(): Flow<List<TrashedScreenshot>> {
        return screenshotDao.observeTrashedItems().map { list ->
            list.map { it.toDomain() }
        }
    }

    override suspend fun markTemporary(candidates: List<ScreenshotCandidate>): List<TemporaryScreenshot> {
        if (candidates.isEmpty()) return emptyList()

        val now = clock.nowEpochMs()
        val settings = settingsRepository.getCurrent()
        val (warningAt, expiresAt) = timerPolicy.calculateTimestamps(now, settings.autoDeleteDurationMs)

        val entities = candidates.map { candidate ->
            TemporaryScreenshotEntity(
                mediaStoreId = candidate.mediaStoreId,
                contentUri = candidate.contentUri,
                filePath = candidate.filePath,
                relativePath = candidate.relativePath,
                displayName = candidate.displayName,
                mimeType = candidate.mimeType ?: "image/png",
                sizeBytes = candidate.sizeBytes,
                capturedAtEpochMs = candidate.dateAddedEpochMs,
                markedTemporaryAtEpochMs = now,
                warningAtEpochMs = warningAt,
                expiresAtEpochMs = expiresAt,
                warningSent = false,
            )
        }

        val ids = screenshotDao.insertTemporaryAll(entities)
        expirationCoordinator.scheduleNextWakeup()

        return entities.mapIndexed { index, entity ->
            entity.copy(id = ids.getOrElse(index) { 0L }).toDomain()
        }
    }

    override suspend fun excludeScreenshots(candidates: List<ScreenshotCandidate>, reason: ExclusionReason) {
        if (candidates.isEmpty()) return
        val now = clock.nowEpochMs()
        val excluded = candidates.map {
            ExcludedScreenshotEntity(
                mediaStoreId = it.mediaStoreId,
                reason = reason.name,
                excludedAtEpochMs = now,
            )
        }
        screenshotDao.insertExcludedAll(excluded)
    }

    override suspend fun keepForever(id: Long) {
        val existing = screenshotDao.getTemporaryById(id)
        if (existing != null) {
            screenshotDao.deleteTemporary(id)
            screenshotDao.insertExcluded(
                ExcludedScreenshotEntity(
                    mediaStoreId = existing.mediaStoreId,
                    reason = ExclusionReason.KEPT_FOREVER.name,
                    excludedAtEpochMs = clock.nowEpochMs(),
                ),
            )
            expirationCoordinator.scheduleNextWakeup()
        }
    }

    override suspend fun resetOrExtendTimer(id: Long) {
        val existing = screenshotDao.getTemporaryById(id) ?: return
        val now = clock.nowEpochMs()
        val settings = settingsRepository.getCurrent()
        val (newWarningAt, newExpiresAt) = timerPolicy.calculateTimestamps(now, settings.autoDeleteDurationMs)

        screenshotDao.updateTemporary(
            existing.copy(
                markedTemporaryAtEpochMs = now,
                warningAtEpochMs = newWarningAt,
                expiresAtEpochMs = newExpiresAt,
                warningSent = false,
            ),
        )
        expirationCoordinator.scheduleNextWakeup()
    }

    override suspend fun deleteNow(id: Long): DeleteOutcome {
        val existing = screenshotDao.getTemporaryById(id) ?: return DeleteOutcome.AlreadyMissing
        val now = clock.nowEpochMs()
        val settings = settingsRepository.getCurrent()

        val outcome = silentFileDeleter.deleteOrTrash(
            screenshot = existing.toDomain(),
            mode = settings.deletionMode,
            nowEpochMs = now,
        )

        when (outcome) {
            is DeleteOutcome.PermanentlyDeleted -> {
                screenshotDao.deleteTemporary(id)
                updateStats(deletedCountDelta = 1, bytesFreedDelta = outcome.bytesFreed)
            }
            is DeleteOutcome.MovedToTrash -> {
                screenshotDao.deleteTemporary(id)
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
                screenshotDao.deleteTemporary(id)
            }
            is DeleteOutcome.PermissionMissing -> {
            }
            is DeleteOutcome.Failed -> {
            }
        }

        expirationCoordinator.scheduleNextWakeup()
        return outcome
    }

    override suspend fun restoreFromTrash(trashId: Long): Boolean {
        val trashed = screenshotDao.getTrashedById(trashId) ?: return false
        val destFile = File(trashed.originalFilePath)
        destFile.parentFile?.mkdirs()

        val moved = fileOps.moveAtomicInAppDir(trashed.trashFilePath, trashed.originalFilePath)
        return if (moved || fileOps.copyWithVerify(trashed.trashFilePath, trashed.originalFilePath)) {
            if (!moved) fileOps.delete(trashed.trashFilePath)
            mediaScanner.scanFile(trashed.originalFilePath, trashed.mimeType)
            screenshotDao.deleteTrashed(trashId)
            screenshotDao.insertExcluded(
                ExcludedScreenshotEntity(
                    mediaStoreId = trashed.originalMediaStoreId,
                    reason = ExclusionReason.RESTORED_FROM_TRASH.name,
                    excludedAtEpochMs = clock.nowEpochMs(),
                ),
            )
            updateStats(trashedCountDelta = -1, bytesTrashedDelta = -trashed.sizeBytes)
            true
        } else {
            false
        }
    }

    override suspend fun purgeFromTrash(trashId: Long): Boolean {
        val trashed = screenshotDao.getTrashedById(trashId) ?: return false
        fileOps.delete(trashed.trashFilePath)
        screenshotDao.deleteTrashed(trashId)
        updateStats(
            deletedCountDelta = 1,
            bytesFreedDelta = trashed.sizeBytes,
            trashedCountDelta = -1,
            bytesTrashedDelta = -trashed.sizeBytes,
        )
        return true
    }

    override suspend fun emptyTrash(): Int {
        val all = screenshotDao.getAllTrashed()
        var purged = 0
        var totalBytes = 0L
        for (item in all) {
            fileOps.delete(item.trashFilePath)
            screenshotDao.deleteTrashed(item.id)
            purged++
            totalBytes += item.sizeBytes
        }
        if (purged > 0) {
            updateStats(
                deletedCountDelta = purged,
                bytesFreedDelta = totalBytes,
                trashedCountDelta = -purged,
                bytesTrashedDelta = -totalBytes,
            )
        }
        return purged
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

class DefaultStatsRepository(
    private val screenshotDao: ScreenshotDao,
) : StatsRepository {

    override fun observeStats(): Flow<StorageStats> {
        return screenshotDao.observeStats().map { it?.toDomain() ?: StorageStats() }
    }

    override suspend fun recordPermanentDeletion(bytesFreed: Long) {
        val current = screenshotDao.getStats() ?: StorageStatsEntity()
        val updated = current.copy(
            deletedCount = current.deletedCount + 1,
            totalBytesFreed = current.totalBytesFreed + bytesFreed,
        )
        screenshotDao.setStats(updated)
    }

    override suspend fun getStats(): StorageStats {
        return screenshotDao.getStats()?.toDomain() ?: StorageStats()
    }
}
