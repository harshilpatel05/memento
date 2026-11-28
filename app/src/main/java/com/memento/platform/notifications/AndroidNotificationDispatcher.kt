package com.memento.platform.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.memento.MainActivity
import com.memento.R
import com.memento.core.model.DeletionMode
import com.memento.core.model.TemporaryScreenshot
import com.memento.core.time.DurationFormatter

class AndroidNotificationDispatcher(
    private val context: Context,
) : NotificationDispatcher {

    companion object {
        const val CHANNEL_WARNING = "memento_pre_delete_warning"
        const val CHANNEL_SERVICE = "memento_monitor_service"
        const val NOTIFICATION_ID_WARNING = 2001
        const val NOTIFICATION_ID_PERM_WARNING = 2002
    }

    private val notificationManager by lazy {
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }

    override fun ensureChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val warningChannel = NotificationChannel(
                CHANNEL_WARNING,
                context.getString(R.string.notification_channel_warning),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Notifies before screenshots are deleted"
            }

            val serviceChannel = NotificationChannel(
                CHANNEL_SERVICE,
                context.getString(R.string.notification_channel_service),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Background screenshot detection service"
            }

            notificationManager.createNotificationChannel(warningChannel)
            notificationManager.createNotificationChannel(serviceChannel)
        }
    }

    override fun showPreDeleteWarning(
        items: List<TemporaryScreenshot>,
        mode: DeletionMode,
        remainingMs: Long,
    ) {
        if (items.isEmpty()) return
        ensureChannels()

        val count = items.size
        val durationStr = DurationFormatter.formatRemaining(remainingMs)
        val title = if (count == 1) {
            context.getString(R.string.pre_delete_title_single)
        } else {
            context.getString(R.string.pre_delete_title_multiple, count)
        }

        val modeAction = if (mode == DeletionMode.TRASH) "moved to Trash" else "permanently deleted"
        val message = "Will be $modeAction in $durationStr."

        // Content intent: open Dashboard
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        // Action: Keep Forever for all items in warning
        val keepIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_KEEP_ALL
            putExtra(NotificationActionReceiver.EXTRA_IDS, items.map { it.id }.toLongArray())
        }
        val keepPending = PendingIntent.getBroadcast(
            context,
            1,
            keepIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        // Action: Delete Now
        val deleteIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_DELETE_NOW
            putExtra(NotificationActionReceiver.EXTRA_IDS, items.map { it.id }.toLongArray())
        }
        val deletePending = PendingIntent.getBroadcast(
            context,
            2,
            deleteIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_WARNING)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(message)
            .setContentIntent(openPending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .addAction(R.drawable.ic_launcher_foreground, "Keep Forever", keepPending)
            .addAction(R.drawable.ic_launcher_foreground, "Delete Now", deletePending)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_WARNING, notification)
        } catch (_: SecurityException) {
        }
    }

    override fun showAllFilesPermissionNeededWarning(pendingCount: Int) {
        ensureChannels()

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_WARNING)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Permission Needed to Delete Screenshots")
            .setContentText("Memento needs All Files Access to delete $pendingCount expired screenshots.")
            .setContentIntent(openPending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_PERM_WARNING, notification)
        } catch (_: SecurityException) {
        }
    }
}
