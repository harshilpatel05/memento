package com.memento.service

import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import com.memento.domain.diagnostics.AppDiagnostics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MediaStoreScreenshotObserver(
    private val scope: CoroutineScope,
    private val debounceMs: Long = 200L,
    private val onMediaStoreChanged: suspend () -> Unit,
) : ContentObserver(Handler(Looper.getMainLooper())) {

    private var debounceJob: Job? = null

    override fun onChange(selfChange: Boolean, uri: Uri?) {
        super.onChange(selfChange, uri)
        AppDiagnostics.log("Observer", "onChange fired at ${System.currentTimeMillis()} ms! Uri: $uri")
        debounceJob?.cancel()
        debounceJob = scope.launch {
            delay(debounceMs)
            onMediaStoreChanged()
        }
    }
}
