package com.memento.platform.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.memento.MementoApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_KEEP_ALL = "com.memento.ACTION_KEEP_ALL"
        const val ACTION_DELETE_NOW = "com.memento.ACTION_DELETE_NOW"
        const val EXTRA_IDS = "extra_ids"
    }

    override fun onReceive(context: Context, intent: Intent?) {
        val app = context.applicationContext as? MementoApplication ?: return
        val ids = intent?.getLongArrayExtra(EXTRA_IDS) ?: return
        val action = intent.action ?: return

        NotificationManagerCompat.from(context).cancel(AndroidNotificationDispatcher.NOTIFICATION_ID_WARNING)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (action) {
                    ACTION_KEEP_ALL -> {
                        for (id in ids) {
                            app.container.screenshotQueueRepository.keepForever(id)
                        }
                    }
                    ACTION_DELETE_NOW -> {
                        for (id in ids) {
                            app.container.screenshotQueueRepository.deleteNow(id)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
