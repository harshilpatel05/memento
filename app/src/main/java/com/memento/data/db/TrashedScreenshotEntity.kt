package com.memento.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.memento.core.model.TrashedScreenshot

@Entity(
    tableName = "trashed_screenshots",
    indices = [
        Index(value = ["originalMediaStoreId"]),
        Index(value = ["trashedAtEpochMs"]),
    ],
)
data class TrashedScreenshotEntity(
    @PrimaryKey
    val id: Long,
    val originalMediaStoreId: Long,
    val originalFilePath: String,
    val originalRelativePath: String,
    val trashFilePath: String,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val trashedAtEpochMs: Long,
) {
    fun toDomain(): TrashedScreenshot = TrashedScreenshot(
        id = id,
        originalMediaStoreId = originalMediaStoreId,
        originalFilePath = originalFilePath,
        originalRelativePath = originalRelativePath,
        trashFilePath = trashFilePath,
        displayName = displayName,
        mimeType = mimeType,
        sizeBytes = sizeBytes,
        trashedAtEpochMs = trashedAtEpochMs,
    )
}
