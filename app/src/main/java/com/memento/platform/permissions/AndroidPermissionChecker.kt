package com.memento.platform.permissions

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.ContextCompat

class AndroidPermissionChecker(
    private val context: Context,
) : PermissionChecker {

    override fun canDrawOverlays(): Boolean {
        return Settings.canDrawOverlays(context)
    }

    override fun hasAllFilesAccess(): Boolean {
        return Environment.isExternalStorageManager()
    }

    override fun hasMediaImagesAccess(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_MEDIA_IMAGES,
        ) == PackageManager.PERMISSION_GRANTED
    }

    override fun hasPostNotifications(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    override fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? android.app.AlarmManager
            alarmManager?.canScheduleExactAlarms() ?: true
        } else {
            true
        }
    }

    override fun getStatus(): PermissionStatus {
        val hasPartial = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ContextCompat.checkSelfPermission(
                context,
                "android.permission.READ_MEDIA_VISUAL_USER_SELECTED",
            ) == PackageManager.PERMISSION_GRANTED && !hasMediaImagesAccess()
        } else {
            false
        }

        return PermissionStatus(
            canDrawOverlays = canDrawOverlays(),
            hasAllFilesAccess = hasAllFilesAccess(),
            hasMediaImagesAccess = hasMediaImagesAccess(),
            hasPartialMediaOnly = hasPartial,
            hasPostNotifications = hasPostNotifications(),
            canScheduleExactAlarms = canScheduleExactAlarms(),
        )
    }
}
