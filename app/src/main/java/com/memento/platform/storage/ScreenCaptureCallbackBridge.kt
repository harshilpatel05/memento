package com.memento.platform.storage

import android.annotation.SuppressLint
import android.app.Activity
import android.os.Build
import com.memento.domain.diagnostics.AppDiagnostics

class ScreenCaptureCallbackBridge(
    private val onScreenCaptured: () -> Unit,
) {
    private var isRegistered = false
    private var registeredCallback: Any? = null

    @SuppressLint("RequiresPermission")
    fun register(activity: Activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            if (isRegistered) return
            try {
                val callback = Activity.ScreenCaptureCallback {
                    AppDiagnostics.log("ScreenCaptureAPI", "Hardware ScreenCaptureCallback fired")
                    onScreenCaptured()
                }
                activity.registerScreenCaptureCallback(activity.mainExecutor, callback)
                registeredCallback = callback
                isRegistered = true
                AppDiagnostics.log("ScreenCaptureAPI", "Registered Android 14+ ScreenCaptureCallback")
            } catch (e: Exception) {
                AppDiagnostics.log("ScreenCaptureAPI", "Failed to register ScreenCaptureCallback: ${e.message}")
            }
        }
    }

    @SuppressLint("RequiresPermission")
    fun unregister(activity: Activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            if (!isRegistered) return
            try {
                (registeredCallback as? Activity.ScreenCaptureCallback)?.let {
                    activity.unregisterScreenCaptureCallback(it)
                }
                registeredCallback = null
                isRegistered = false
                AppDiagnostics.log("ScreenCaptureAPI", "Unregistered ScreenCaptureCallback")
            } catch (e: Exception) {
                AppDiagnostics.log("ScreenCaptureAPI", "Failed to unregister ScreenCaptureCallback: ${e.message}")
            }
        }
    }
}
