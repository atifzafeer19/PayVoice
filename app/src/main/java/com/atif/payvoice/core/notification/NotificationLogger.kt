package com.atif.payvoice.core.notification

import android.content.Context
import android.util.Log
import com.atif.payvoice.domain.model.Payment
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object NotificationLogger {
    private const val TAG = "PayVoiceNotification"
    const val FILE_NAME = "notification_logs.txt"
    private const val MAX_LOG_SIZE_BYTES = 500 * 1024 // 500 KB ceiling
    private val lock = Any()

    private val _logUpdateCounter = MutableStateFlow(0)
    val logUpdateCounter: StateFlow<Int> = _logUpdateCounter.asStateFlow()

    fun logEvent(context: Context?, eventMessage: String) {
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault()).format(Date())
        val formattedEntry = "[$timestamp] [SYSTEM] $eventMessage\n"
        appendLog(context, formattedEntry)
        logcat(formattedEntry)
    }

    fun logNotification(
        context: Context?,
        data: NotificationData,
        detectedPayment: Payment?,
        additionalInfo: String? = null
    ) {
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault()).format(Date())
        val sb = StringBuilder()
        sb.appendLine("==================================================")
        sb.appendLine("TIMESTAMP: $timestamp")
        sb.appendLine("APP ID (Package): ${data.packageName}")
        sb.appendLine("TITLE: ${data.title ?: "<null>"}")
        sb.appendLine("TEXT: ${data.text ?: "<null>"}")
        sb.appendLine("BIG_TEXT: ${data.bigText ?: "<null>"}")
        sb.appendLine("KEY: ${data.key}")
        if (detectedPayment != null) {
            sb.appendLine("RESULT: [DETECTED] Amount=₹${detectedPayment.amount}, Sender='${detectedPayment.senderName ?: "null"}', SourceApp='${detectedPayment.sourceApp}'")
        } else {
            val reason = if (!additionalInfo.isNullOrEmpty()) " - $additionalInfo" else ""
            sb.appendLine("RESULT: [IGNORED / NOT_DETECTED]$reason")
        }
        sb.appendLine("==================================================")

        val logText = sb.toString()
        appendLog(context, logText)
        logcat(logText)
    }

    fun readLogs(context: Context): String {
        synchronized(lock) {
            val file = getInternalLogFile(context)
            if (!file.exists()) {
                return "No notifications captured yet.\n\n" +
                    "1. Ensure Notification Access is enabled in phone settings.\n" +
                    "2. When any app (PhonePe, Google Pay, etc.) posts a notification, it will be logged here with its exact App ID, Title, and Text."
            }
            return try {
                file.readText()
            } catch (e: Exception) {
                "Error reading logs: ${e.message}"
            }
        }
    }

    fun clearLogs(context: Context) {
        synchronized(lock) {
            try {
                getInternalLogFile(context).delete()
                getExternalLogFile(context)?.delete()
            } catch (_: Exception) {}
            _logUpdateCounter.value += 1
        }
    }

    fun getLogFileForSharing(context: Context): File? {
        val file = getInternalLogFile(context)
        return if (file.exists() && file.length() > 0) file else null
    }

    fun getLogFilePath(context: Context): String {
        val ext = getExternalLogFile(context)
        return ext?.absolutePath ?: getInternalLogFile(context).absolutePath
    }

    private fun appendLog(context: Context?, text: String) {
        if (context == null) return
        synchronized(lock) {
            try {
                val internalFile = getInternalLogFile(context)
                ensureFileSizeLimit(internalFile)
                internalFile.appendText(text)

                // Also append to external files dir if available so user can view directly in file manager
                getExternalLogFile(context)?.let { extFile ->
                    ensureFileSizeLimit(extFile)
                    extFile.appendText(text)
                }

                _logUpdateCounter.value += 1
            } catch (e: Exception) {
                Log.e(TAG, "Failed to write notification log", e)
            }
        }
    }

    private fun getInternalLogFile(context: Context): File {
        return File(context.filesDir, FILE_NAME)
    }

    private fun getExternalLogFile(context: Context): File? {
        return try {
            val extDir = context.getExternalFilesDir(null)
            if (extDir != null) File(extDir, FILE_NAME) else null
        } catch (_: Exception) {
            null
        }
    }

    private fun ensureFileSizeLimit(file: File) {
        if (file.exists() && file.length() > MAX_LOG_SIZE_BYTES) {
            try {
                val text = file.readText()
                val trimmed = text.takeLast((MAX_LOG_SIZE_BYTES / 2))
                file.writeText("[LOG ROTATED - OLDER LOGS PRUNED]\n$trimmed")
            } catch (_: Exception) {}
        }
    }

    private fun logcat(msg: String) {
        try {
            Log.i(TAG, msg)
        } catch (_: Throwable) {
            // Ignored on JVM test runners
        }
    }
}
