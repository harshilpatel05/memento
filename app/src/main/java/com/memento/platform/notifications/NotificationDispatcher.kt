package com.memento.platform.notifications

import com.memento.core.model.DeletionMode
import com.memento.core.model.TemporaryScreenshot

interface NotificationDispatcher {
    fun ensureChannels()
    fun showPreDeleteWarning(items: List<TemporaryScreenshot>, mode: DeletionMode, remainingMs: Long)
    fun showAllFilesPermissionNeededWarning(pendingCount: Int)
}
