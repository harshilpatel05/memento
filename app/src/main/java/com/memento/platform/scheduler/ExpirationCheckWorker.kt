package com.memento.platform.scheduler

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.memento.MementoApplication

class ExpirationCheckWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? MementoApplication ?: return Result.failure()
        return try {
            app.container.expirationCoordinator.checkExpirationsAndSchedule()
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
