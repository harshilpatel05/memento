package com.memento.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.memento.core.model.TemporaryScreenshot

@Entity(
    tableName = "temporary_screenshots",
    indices = [
        Index(value = ["mediaStoreId"], unique = true),
        Index(value = ["expiresAtEpochMs"]),
    ],
)
data class TemporaryScreenshotEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val mediaStoreId: Long,
    val contentUri: String,
    val filePath: String,
    val relativePath: String,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val capturedAtEpochMs: Long,
    val markedTemporaryAtEpochMs: Long,
    val warningAtEpochMs: Long,
    val expiresAtEpochMs: Long,
    val warningSent: Boolean = false,
) {
    fun toDomain(): TemporaryScreenshot = TemporaryScreenshot(
        id = id,
        mediaStoreId = mediaStoreId,
        contentUri = contentUri,
        filePath = filePath,
        relativePath = relativePath,
        displayName = displayName,
        mimeType = mimeType,
        sizeBytes = sizeBytes,
        capturedAtEpochMs = capturedAtEpochMs,
        markedTemporaryAtEpochMs = markedTemporaryAtEpochMs,
        warningAtEpochMs = warningAtEpochMs,
        expiresAtEpochMs = expiresAtEpochMs,
        warningSent = warningSent,
    )
}
