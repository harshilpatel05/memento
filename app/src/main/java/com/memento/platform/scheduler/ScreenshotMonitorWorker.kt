package com.memento.platform.scheduler

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.memento.MementoApplication
import com.memento.service.ScreenshotMonitorService
import java.util.concurrent.TimeUnit

class ScreenshotMonitorWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    companion object {
        const val WORK_NAME = "memento_screenshot_monitor_heartbeat"

        fun enqueuePeriodic(context: Context) {
            val workRequest = PeriodicWorkRequestBuilder<ScreenshotMonitorWorker>(
                15, TimeUnit.MINUTES,
            ).build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                workRequest,
            )
        }
    }

    override suspend fun doWork(): Result {
        val app = applicationContext as? MementoApplication ?: return Result.failure()
        return try {
            if (app.container.permissionChecker.hasMediaImagesAccess()) {
                ScreenshotMonitorService.start(applicationContext)
                app.container.screenshotDetectionCoordinator.onCheckMediaStore()
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
