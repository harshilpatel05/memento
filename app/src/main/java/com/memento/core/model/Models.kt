package com.memento.core.model

enum class DeletionMode {
    TRASH,
    PERMANENT,
}

enum class PillPosition {
    BOTTOM,
    TOP,
    CENTER_EDGE,
}

enum class PillAlignment {
    LEFT,
    CENTER,
    RIGHT,
}

enum class AppThemeMode {
    SYSTEM,
    DARK,
    LIGHT,
}

enum class OverlayTestMode {
    STANDARD_APPLICATION_OVERLAY,
    EXPERIMENTAL_ACCESSIBILITY_OVERLAY,
}

enum class ExclusionReason {
    SLIDE_DOWN_EXCLUDED,
    KEPT_FOREVER,
    RESTORED_FROM_TRASH,
}

data class UserSettings(
    val autoDeleteDurationMs: Long = 24 * 60 * 60_000L,
    val deletionMode: DeletionMode = DeletionMode.TRASH,
    val autoHideDelayMs: Long? = null,
    val hapticsEnabled: Boolean = true,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val pillPosition: PillPosition = PillPosition.BOTTOM,
    val pillAlignment: PillAlignment = PillAlignment.CENTER,
    val bottomMarginDp: Int = 64,
    val pillWidthDp: Int = 332,
    val overlayTestMode: OverlayTestMode = OverlayTestMode.STANDARD_APPLICATION_OVERLAY,
)

data class StorageStats(
    val deletedCount: Int = 0,
    val totalBytesFreed: Long = 0L,
    val trashedCount: Int = 0,
    val totalBytesInTrash: Long = 0L,
)

data class ScreenshotCandidate(
    val mediaStoreId: Long,
    val contentUri: String,
    val filePath: String,
    val relativePath: String,
    val displayName: String,
    val mimeType: String?,
    val bucketDisplayName: String?,
    val sizeBytes: Long,
    val dateAddedEpochMs: Long,
    val dateModifiedEpochMs: Long,
    val isPending: Int,
    val isTrashed: Int,
)

data class TemporaryScreenshot(
    val id: Long,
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
    val warningSent: Boolean,
)

data class TrashedScreenshot(
    val id: Long,
    val originalMediaStoreId: Long,
    val originalFilePath: String,
    val originalRelativePath: String,
    val trashFilePath: String,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val trashedAtEpochMs: Long,
)
