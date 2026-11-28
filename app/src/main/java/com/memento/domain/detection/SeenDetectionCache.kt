package com.memento.domain.detection

import com.memento.core.model.ScreenshotCandidate

class SeenDetectionCache(
    private val capacity: Int = 200,
) {
    private val seenIds = LinkedHashSet<Long>()

    @Synchronized
    fun isSeen(mediaStoreId: Long): Boolean = mediaStoreId in seenIds

    @Synchronized
    fun markSeen(mediaStoreId: Long) {
        if (seenIds.size >= capacity) {
            val first = seenIds.iterator().next()
            seenIds.remove(first)
        }
        seenIds.add(mediaStoreId)
    }

    @Synchronized
    fun clear() {
        seenIds.clear()
    }
}
