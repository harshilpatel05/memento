package com.memento.platform.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.memento.MementoApplication
import com.memento.service.ScreenshotMonitorService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_USER_PRESENT) return

        val app = context.applicationContext as? MementoApplication ?: return
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Reschedule any pending alarms / workers
                app.container.expirationCoordinator.checkExpirationsAndSchedule()

                // If permissions allow, start the screenshot monitor service
                if (app.container.permissionChecker.hasMediaImagesAccess()) {
                    ScreenshotMonitorWorker.enqueuePeriodic(context)
                    ScreenshotMonitorService.start(context)
                    // Check MediaStore immediately on unlock to catch any screenshots taken while locked
                    app.container.screenshotDetectionCoordinator.onCheckMediaStore()
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
