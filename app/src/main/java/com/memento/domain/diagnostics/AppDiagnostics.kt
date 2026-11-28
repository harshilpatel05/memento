package com.memento.domain.diagnostics

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AppDiagnostics {
    private val timeFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault())
    private val _logs = MutableStateFlow<List<String>>(emptyList())
    val logs: StateFlow<List<String>> = _logs.asStateFlow()

    fun log(tag: String, message: String) {
        val entry = "${timeFormat.format(Date())} [$tag] $message"
        android.util.Log.d(tag, message)
        val current = _logs.value
        _logs.value = (listOf(entry) + current).take(100)
    }

    fun clear() {
        _logs.value = emptyList()
    }
}
