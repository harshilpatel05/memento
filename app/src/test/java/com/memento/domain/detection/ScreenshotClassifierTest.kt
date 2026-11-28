package com.memento.domain.detection

import com.memento.core.model.ScreenshotCandidate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenshotClassifierTest {

    private val classifier = ScreenshotClassifier(maxAgeMs = 60_000L)
    private val now = 100_000L

    private fun createCandidate(
        id: Long = 1L,
        path: String = "/storage/emulated/0/Pictures/Screenshots/Screenshot_1.png",
        relPath: String = "Pictures/Screenshots/",
        displayName: String = "Screenshot_1.png",
        mimeType: String = "image/png",
        bucket: String = "Screenshots",
        size: Long = 1024L,
        dateAdded: Long = now - 5_000L,
        isPending: Int = 0,
        isTrashed: Int = 0,
    ) = ScreenshotCandidate(
        mediaStoreId = id,
        contentUri = "content://media/external/images/media/$id",
        filePath = path,
        relativePath = relPath,
        displayName = displayName,
        mimeType = mimeType,
        bucketDisplayName = bucket,
        sizeBytes = size,
        dateAddedEpochMs = dateAdded,
        dateModifiedEpochMs = dateAdded,
        isPending = isPending,
        isTrashed = isTrashed,
    )

    @Test
    fun testValidScreenshotAccepted() {
        val candidate = createCandidate()
        assertTrue(classifier.isScreenshot(candidate, now))
    }

    @Test
    fun testPendingOrTrashedRejected() {
        assertFalse(classifier.isScreenshot(createCandidate(isPending = 1), now))
        assertFalse(classifier.isScreenshot(createCandidate(isTrashed = 1), now))
    }

    @Test
    fun testCameraAndDownloadsExcluded() {
        assertFalse(classifier.isScreenshot(createCandidate(relPath = "DCIM/Camera/", bucket = "Camera"), now))
        assertFalse(classifier.isScreenshot(createCandidate(relPath = "Download/", bucket = "Download"), now))
    }

    @Test
    fun testZeroByteRejected() {
        assertFalse(classifier.isScreenshot(createCandidate(size = 0L), now))
    }

    @Test
    fun testAlreadyExcludedOrQueuedIgnored() {
        val candidate = createCandidate(id = 42L)
        assertFalse(classifier.isScreenshot(candidate, now, excludedIds = setOf(42L)))
        assertFalse(classifier.isScreenshot(candidate, now, activeQueueIds = setOf(42L)))
    }
}
