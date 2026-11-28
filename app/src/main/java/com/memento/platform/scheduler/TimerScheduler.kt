package com.memento.platform.scheduler

interface TimerScheduler {
    fun scheduleNext(triggerAtEpochMs: Long)
    fun cancelAll()
}
