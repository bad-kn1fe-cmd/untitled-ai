package com.example.util

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AppLogEntry(
    val timestamp: String,
    val level: String,
    val tag: String,
    val message: String,
    val throwableText: String? = null
)

object AppLogCollector {
    private const val MAX_ENTRIES = 500
    private val _entries = MutableStateFlow<List<AppLogEntry>>(emptyList())
    val entries: StateFlow<List<AppLogEntry>> = _entries.asStateFlow()
    private val fmt = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)

    private fun append(level: String, tag: String, message: String, throwable: Throwable? = null) {
        val ts = synchronized(fmt) { fmt.format(Date()) }
        val entry = AppLogEntry(
            timestamp = ts,
            level = level,
            tag = tag,
            message = message,
            throwableText = throwable?.stackTraceToString()
        )
        synchronized(_entries) {
            val updated = (_entries.value + entry).takeLast(MAX_ENTRIES)
            _entries.value = updated
        }
    }

    fun log(level: String, tag: String, message: String) {
        append(level, tag, message)
    }

    fun logInfo(tag: String, message: String) {
        append("INFO", tag, message)
    }

    fun logWarn(tag: String, message: String, throwable: Throwable? = null) {
        append("WARN", tag, message, throwable)
    }

    fun logError(tag: String, message: String, throwable: Throwable? = null) {
        append("ERROR", tag, message, throwable)
    }

    fun clear() {
        synchronized(_entries) {
            _entries.value = emptyList()
        }
    }

    fun exportText(): String {
        return _entries.value.joinToString("\n") { e ->
            buildString {
                append("[${e.timestamp}] [${e.level}] [${e.tag}] ${e.message}")
                if (!e.throwableText.isNullOrBlank()) {
                    append("\n").append(e.throwableText)
                }
            }
        }
    }
}
