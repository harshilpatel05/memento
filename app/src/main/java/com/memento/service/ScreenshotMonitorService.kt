package com.memento.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.provider.MediaStore
import androidx.core.app.NotificationCompat
import com.memento.MainActivity
import com.memento.MementoApplication
import com.memento.R
import com.memento.domain.diagnostics.AppDiagnostics
import com.memento.platform.notifications.AndroidNotificationDispatcher
import com.memento.platform.storage.ScreenshotFileObserver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class ScreenshotMonitorService : Service() {

    companion object {
        const val NOTIFICATION_ID_SERVICE = 101

        fun start(context: Context) {
            val intent = Intent(context, ScreenshotMonitorService::class.java)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
                AppDiagnostics.log("Service", "startForegroundService requested")
            } catch (e: Exception) {
                AppDiagnostics.log("Service", "Failed to start service: ${e.message}")
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, ScreenshotMonitorService::class.java)
            context.stopService(intent)
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var imagesObserver: MediaStoreScreenshotObserver? = null
    private var filesObserver: MediaStoreScreenshotObserver? = null
    private var fileObserver: ScreenshotFileObserver? = null
    private var unlockReceiver: BroadcastReceiver? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        AppDiagnostics.log("Service", "ScreenshotMonitorService onCreate")
        startForegroundServiceNotification()

        val app = applicationContext as? MementoApplication ?: return
        val coordinator = app.container.screenshotDetectionCoordinator

        val screenshotFileObs = ScreenshotFileObserver(
            onScreenshotFileCreated = {
                serviceScope.launch {
                    coordinator.onCheckMediaStore()
                }
            }
        )
        fileObserver = screenshotFileObs
        screenshotFileObs.startWatching()

        val observer = MediaStoreScreenshotObserver(
            scope = serviceScope,
            debounceMs = 200L,
            onMediaStoreChanged = {
                coordinator.onCheckMediaStore()
            },
        )
        imagesObserver = observer

        try {
            contentResolver.registerContentObserver(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                true,
                observer,
            )
            AppDiagnostics.log("Service", "Registered observer on MediaStore.Images.Media.EXTERNAL_CONTENT_URI")
        } catch (e: Exception) {
            AppDiagnostics.log("Service", "Error registering Images observer: ${e.message}")
        }

        try {
            val fileObs = MediaStoreScreenshotObserver(
                scope = serviceScope,
                debounceMs = 200L,
                onMediaStoreChanged = {
                    coordinator.onCheckMediaStore()
                },
            )
            filesObserver = fileObs
            contentResolver.registerContentObserver(
                Uri.parse("content://media/external/file"),
                true,
                fileObs,
            )
            AppDiagnostics.log("Service", "Registered observer on content://media/external/file")
        } catch (e: Exception) {
            AppDiagnostics.log("Service", "Error registering file observer: ${e.message}")
        }

        val unlockFilter = IntentFilter().apply {
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                AppDiagnostics.log("Service", "Received ${intent?.action}, triggering multi-stage MediaStore check")
                serviceScope.launch {
                    coordinator.onCheckMediaStore()
                    delay(1500L)
                    coordinator.onCheckMediaStore()
                }
            }
        }
        unlockReceiver = receiver
        try {
            registerReceiver(receiver, unlockFilter)
            AppDiagnostics.log("Service", "Registered dynamic unlock/screen-on receiver")
        } catch (e: Exception) {
            AppDiagnostics.log("Service", "Error registering unlock receiver: ${e.message}")
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        AppDiagnostics.log("Service", "ScreenshotMonitorService onStartCommand (flags=$flags, startId=$startId)")
        val app = applicationContext as? MementoApplication
        app?.let {
            serviceScope.launch {
                it.container.screenshotDetectionCoordinator.onCheckMediaStore()
            }
        }
        return START_STICKY
    }

    private fun startForegroundServiceNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                AndroidNotificationDispatcher.CHANNEL_SERVICE,
                getString(R.string.notification_channel_service),
                NotificationManager.IMPORTANCE_LOW,
            )
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }

        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification: Notification = NotificationCompat.Builder(this, AndroidNotificationDispatcher.CHANNEL_SERVICE)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Memento Running")
            .setContentText("Actively listening for screenshots")
            .setContentIntent(openPending)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID_SERVICE,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID_SERVICE, notification)
        }
    }

    override fun onDestroy() {
        fileObserver?.stopWatching()
        fileObserver = null
        unlockReceiver?.let {
            try {
                unregisterReceiver(it)
            } catch (_: Exception) {
            }
        }
        imagesObserver?.let {
            try {
                contentResolver.unregisterContentObserver(it)
            } catch (_: Exception) {
            }
        }
        filesObserver?.let {
            try {
                contentResolver.unregisterContentObserver(it)
            } catch (_: Exception) {
            }
        }
        serviceScope.cancel()
        AppDiagnostics.log("Service", "ScreenshotMonitorService onDestroy")
        super.onDestroy()
    }
}
