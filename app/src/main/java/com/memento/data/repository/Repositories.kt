package com.memento.data.repository

import com.memento.core.model.ExclusionReason
import com.memento.core.model.ScreenshotCandidate
import com.memento.core.model.StorageStats
import com.memento.core.model.TemporaryScreenshot
import com.memento.core.model.TrashedScreenshot
import com.memento.platform.storage.DeleteOutcome
import kotlinx.coroutines.flow.Flow

interface ScreenshotQueueRepository {
    fun observeActiveQueue(): Flow<List<TemporaryScreenshot>>
    fun observeTrashedItems(): Flow<List<TrashedScreenshot>>
    suspend fun markTemporary(candidates: List<ScreenshotCandidate>): List<TemporaryScreenshot>
    suspend fun excludeScreenshots(candidates: List<ScreenshotCandidate>, reason: ExclusionReason)
    suspend fun keepForever(id: Long)
    suspend fun resetOrExtendTimer(id: Long)
    suspend fun deleteNow(id: Long): DeleteOutcome
    suspend fun restoreFromTrash(trashId: Long): Boolean
    suspend fun purgeFromTrash(trashId: Long): Boolean
    suspend fun emptyTrash(): Int
}

interface StatsRepository {
    fun observeStats(): Flow<StorageStats>
    suspend fun recordPermanentDeletion(bytesFreed: Long)
    suspend fun getStats(): StorageStats
}
