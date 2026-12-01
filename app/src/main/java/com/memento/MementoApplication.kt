package com.memento

import android.app.Application
import com.memento.di.AppContainer
import com.memento.platform.scheduler.ScreenshotMonitorWorker

class MementoApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        ScreenshotMonitorWorker.enqueuePeriodic(this)
    }

    fun setContainerForTesting(testContainer: AppContainer) {
        container = testContainer
    }
}
