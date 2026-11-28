package com.memento.platform.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.memento.MementoApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TimerAlarmReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_TIMER_EXPIRED = "com.memento.ACTION_TIMER_EXPIRED"
    }

    override fun onReceive(context: Context, intent: Intent?) {
        val app = context.applicationContext as? MementoApplication ?: return
        val coordinator = app.container.expirationCoordinator

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                coordinator.checkExpirationsAndSchedule()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
