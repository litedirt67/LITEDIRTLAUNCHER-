package com.litedirts.launcher.diagnostics

import com.litedirts.launcher.auth.MicrosoftAuth
import com.litedirts.launcher.core.model.LaunchLogEntry
import com.litedirts.launcher.core.model.LogLevel
import com.litedirts.launcher.core.storage.StorageManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ConsoleManager(private val storage: StorageManager? = null) {
    private val _logs = MutableStateFlow<List<LaunchLogEntry>>(emptyList())
    val logs: StateFlow<List<LaunchLogEntry>> = _logs.asStateFlow()

    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)

    fun log(level: LogLevel, tag: String, message: String) {
        val safeMessage = MicrosoftAuth.redactTokens(message)
        val entry = LaunchLogEntry(
            timestamp = System.currentTimeMillis(),
            level = level,
            tag = tag,
            message = safeMessage
        )
        _logs.update { current ->
            val updated = current + entry
            if (updated.size > 2000) updated.takeLast(1500) else updated
        }
        appendToLatestLogFile(entry)
    }

    fun info(tag: String, message: String) = log(LogLevel.INFO, tag, message)
    fun warn(tag: String, message: String) = log(LogLevel.WARN, tag, message)
    fun error(tag: String, message: String) = log(LogLevel.ERROR, tag, message)
    fun debug(tag: String, message: String) = log(LogLevel.DEBUG, tag, message)

    fun clear() {
        _logs.value = emptyList()
    }

    fun exportAsText(): String {
        return _logs.value.joinToString("\n") { entry ->
            "[${timeFormat.format(Date(entry.timestamp))}] [${entry.level}] [${entry.tag}] ${entry.message}"
        }
    }

    private fun appendToLatestLogFile(entry: LaunchLogEntry) {
        val logFile = storage?.getLatestLog() ?: return
        try {
            logFile.parentFile?.mkdirs()
            val line = "[${timeFormat.format(Date(entry.timestamp))}] [${entry.level}/${entry.tag}]: ${entry.message}\n"
            logFile.appendText(line)
        } catch (_: Exception) {
            // Avoid recursive logging on file write failure
        }
    }
}
