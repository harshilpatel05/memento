package com.memento.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ScreenshotDao {
    @Query("SELECT * FROM temporary_screenshots ORDER BY expiresAtEpochMs ASC")
    fun observeActiveQueue(): Flow<List<TemporaryScreenshotEntity>>

    @Query("SELECT * FROM temporary_screenshots WHERE id = :id")
    suspend fun getTemporaryById(id: Long): TemporaryScreenshotEntity?

    @Query("SELECT * FROM temporary_screenshots WHERE mediaStoreId = :mediaStoreId")
    suspend fun getTemporaryByMediaStoreId(mediaStoreId: Long): TemporaryScreenshotEntity?

    @Query("SELECT * FROM temporary_screenshots WHERE expiresAtEpochMs <= :nowEpochMs")
    suspend fun getExpiredScreenshots(nowEpochMs: Long): List<TemporaryScreenshotEntity>

    @Query("SELECT * FROM temporary_screenshots WHERE warningSent = 0 AND warningAtEpochMs <= :nowEpochMs")
    suspend fun getPendingWarnings(nowEpochMs: Long): List<TemporaryScreenshotEntity>

    @Query("SELECT MIN(warningAtEpochMs) FROM temporary_screenshots WHERE warningSent = 0")
    suspend fun getNextWarningEpochMs(): Long?

    @Query("SELECT MIN(expiresAtEpochMs) FROM temporary_screenshots")
    suspend fun getNextExpirationEpochMs(): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemporary(entity: TemporaryScreenshotEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemporaryAll(entities: List<TemporaryScreenshotEntity>): List<Long>

    @Update
    suspend fun updateTemporary(entity: TemporaryScreenshotEntity)

    @Query("DELETE FROM temporary_screenshots WHERE id = :id")
    suspend fun deleteTemporary(id: Long)

    @Query("SELECT mediaStoreId FROM temporary_screenshots")
    suspend fun getAllActiveMediaStoreIds(): List<Long>

    // Trashed items
    @Query("SELECT * FROM trashed_screenshots ORDER BY trashedAtEpochMs DESC")
    fun observeTrashedItems(): Flow<List<TrashedScreenshotEntity>>

    @Query("SELECT * FROM trashed_screenshots WHERE id = :id")
    suspend fun getTrashedById(id: Long): TrashedScreenshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrashed(entity: TrashedScreenshotEntity)

    @Query("DELETE FROM trashed_screenshots WHERE id = :id")
    suspend fun deleteTrashed(id: Long)

    @Query("SELECT * FROM trashed_screenshots")
    suspend fun getAllTrashed(): List<TrashedScreenshotEntity>

    // Excluded items
    @Query("SELECT mediaStoreId FROM excluded_screenshots")
    suspend fun getAllExcludedMediaStoreIds(): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExcluded(entity: ExcludedScreenshotEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExcludedAll(entities: List<ExcludedScreenshotEntity>)

    // Stats
    @Query("SELECT * FROM storage_stats WHERE id = 1")
    fun observeStats(): Flow<StorageStatsEntity?>

    @Query("SELECT * FROM storage_stats WHERE id = 1")
    suspend fun getStats(): StorageStatsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setStats(entity: StorageStatsEntity)
}
