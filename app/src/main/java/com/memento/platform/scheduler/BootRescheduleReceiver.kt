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
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return

        val app = context.applicationContext as? MementoApplication ?: return
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Reschedule any pending alarms / workers
                app.container.expirationCoordinator.checkExpirationsAndSchedule()

                // If permissions allow, start the screenshot monitor service
                if (app.container.permissionChecker.hasMediaImagesAccess()) {
                    ScreenshotMonitorService.start(context)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
