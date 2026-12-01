package com.memento.platform.storage

import android.os.Build
import android.os.Environment
import android.os.FileObserver
import com.memento.domain.diagnostics.AppDiagnostics
import java.io.File

class ScreenshotFileObserver(
    private val onScreenshotFileCreated: () -> Unit,
) {
    private var observers: List<FileObserver> = emptyList()

    fun startWatching() {
        val pathsToWatch = listOf(
            File(Environment.getExternalStorageDirectory(), "Pictures/Screenshots"),
            File(Environment.getExternalStorageDirectory(), "DCIM/Screenshots"),
            File(Environment.getExternalStorageDirectory(), "Pictures/ScreenCapture"),
        )

        val activeObservers = mutableListOf<FileObserver>()

        for (dir in pathsToWatch) {
            if (!dir.exists()) {
                try {
                    dir.mkdirs()
                } catch (_: Exception) {
                }
            }

            try {
                val observer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    object : FileObserver(dir, CLOSE_WRITE or CREATE) {
                        override fun onEvent(event: Int, path: String?) {
                            if (path != null) {
                                AppDiagnostics.log("FileObserver", "Inotify kernel event on file '$path'")
                                onScreenshotFileCreated()
                            }
                        }
                    }
                } else {
                    @Suppress("DEPRECATION")
                    object : FileObserver(dir.absolutePath, CLOSE_WRITE or CREATE) {
                        override fun onEvent(event: Int, path: String?) {
                            if (path != null) {
                                AppDiagnostics.log("FileObserver", "Inotify kernel event on file '$path'")
                                onScreenshotFileCreated()
                            }
                        }
                    }
                }
                observer.startWatching()
                activeObservers.add(observer)
                AppDiagnostics.log("FileObserver", "Watching directory: ${dir.absolutePath}")
            } catch (e: Exception) {
                AppDiagnostics.log("FileObserver", "Failed to watch directory ${dir.absolutePath}: ${e.message}")
            }
        }

        observers = activeObservers
    }

    fun stopWatching() {
        for (observer in observers) {
            try {
                observer.stopWatching()
            } catch (_: Exception) {
            }
        }
        observers = emptyList()
        AppDiagnostics.log("FileObserver", "Stopped watching screenshot directories")
    }
}
