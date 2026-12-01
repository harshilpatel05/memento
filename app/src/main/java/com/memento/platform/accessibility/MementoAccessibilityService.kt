package com.memento.platform.accessibility

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import com.memento.domain.diagnostics.AppDiagnostics

class MementoAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: MementoAccessibilityService? = null
            private set

        val isConnected: Boolean
            get() = instance != null
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        AppDiagnostics.log("AccessibilityService", "MementoAccessibilityService connected at ${System.currentTimeMillis()} ms")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Strict Zero-Content-Retrieval policy:
        // No screen text inspection, no node scanning, no window content tracking.
    }

    override fun onInterrupt() {
        AppDiagnostics.log("AccessibilityService", "MementoAccessibilityService onInterrupt")
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        AppDiagnostics.log("AccessibilityService", "MementoAccessibilityService onUnbind")
        instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        AppDiagnostics.log("AccessibilityService", "MementoAccessibilityService onDestroy")
        instance = null
        super.onDestroy()
    }
}
