package com.memento.domain.detection

import com.memento.core.model.ScreenshotCandidate

class ScreenshotClassifier(
    private val maxAgeMs: Long = 1_800_000L, // 30 minutes lookback window
) {
    fun isScreenshotPath(candidate: ScreenshotCandidate): Boolean {
        val relPath = candidate.relativePath.lowercase()
        val filePath = candidate.filePath.lowercase()
        val bucket = candidate.bucketDisplayName?.lowercase().orEmpty()
        val name = candidate.displayName.lowercase()

        // Exclude common non-screenshot folders
        if (relPath.contains("camera") || filePath.contains("/dcim/camera/") || bucket == "camera") {
            return false
        }
        if (relPath.contains("download") || filePath.contains("/download/") || bucket == "download" || bucket == "downloads") {
            return false
        }
        if (relPath.contains("whatsapp") || filePath.contains("/whatsapp/")) {
            return false
        }

        return relPath.contains("screenshot") ||
            relPath.contains("screencap") ||
            filePath.contains("screenshot") ||
            filePath.contains("screencap") ||
            bucket.contains("screenshot") ||
            bucket.contains("screencap") ||
            name.contains("screenshot") ||
            name.contains("screencap") ||
            name.startsWith("img_screen") ||
            name.startsWith("sc_") ||
            name.startsWith("capture_")
    }

    fun isScreenshot(
        candidate: ScreenshotCandidate,
        nowEpochMs: Long,
        excludedIds: Set<Long> = emptySet(),
        activeQueueIds: Set<Long> = emptySet(),
    ): Boolean {
        if (candidate.isPending != 0) return false
        if (candidate.isTrashed != 0) return false
        if (candidate.sizeBytes <= 0L) return false

        // Check mime type (image only)
        val mime = candidate.mimeType?.lowercase()
        if (mime != null && !mime.startsWith("image/")) return false

        if (!isScreenshotPath(candidate)) return false

        // Check age: allow up to 30 minutes or slight future clock skew
        val age = nowEpochMs - candidate.dateAddedEpochMs
        if (age < -60_000L || (maxAgeMs > 0 && age > maxAgeMs)) {
            return false
        }

        // Exclude already handled items
        if (candidate.mediaStoreId in excludedIds) return false
        if (candidate.mediaStoreId in activeQueueIds) return false

        return true
    }
}
