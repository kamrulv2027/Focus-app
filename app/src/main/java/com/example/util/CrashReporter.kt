package com.example.util

import android.content.Context
import android.os.Build
import com.example.BuildConfig
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CrashReporter {

    private const val CRASH_FILE_NAME = "last_crash.txt"
    private const val MAX_LOG_CHARS = 64_000

    fun crashFile(context: Context): File = File(context.filesDir, CRASH_FILE_NAME)

    fun hasCrashReport(context: Context): Boolean {
        return runCatching {
            val file = crashFile(context)
            file.exists() && file.length() > 0L
        }.getOrDefault(false)
    }

    fun readCrashReport(context: Context): String? {
        return runCatching {
            val file = crashFile(context)
            if (file.exists() && file.length() > 0L) file.readText() else null
        }.getOrNull()
    }

    fun writeFatalCrash(
        context: Context,
        threadName: String,
        throwable: Throwable
    ): String {
        val report = formatReport(
            context = context,
            header = "=== FOCUS FATAL CRASH ===",
            label = "Thread: $threadName",
            throwable = throwable
        )
        runCatching {
            crashFile(context).writeText(report)
        }
        return report
    }

    fun logNonFatal(
        context: Context,
        message: String,
        throwable: Throwable? = null
    ) {
        runCatching {
            val entry = formatReport(
                context = context,
                header = "=== FOCUS STARTUP / NON-FATAL ERROR ===",
                label = message,
                throwable = throwable
            )
            val file = crashFile(context)
            val combined = if (file.exists() && file.length() > 0L) {
                val previous = file.readText()
                "$entry\n\n$previous".take(MAX_LOG_CHARS)
            } else {
                entry
            }
            file.writeText(combined)
        }
    }

    fun formatReport(
        context: Context,
        header: String,
        label: String,
        throwable: Throwable?
    ): String {
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS Z", Locale.US).format(Date())
        val appVersion = runCatching {
            "${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE}, ${context.packageName})"
        }.getOrDefault(context.packageName)
        val androidVersion = "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})"
        val deviceModel = "${Build.MANUFACTURER} ${Build.MODEL} (${Build.BRAND} / ${Build.DEVICE})"

        val stackTrace = if (throwable != null) {
            val sw = StringWriter()
            PrintWriter(sw).use { pw ->
                throwable.printStackTrace(pw)
            }
            sw.toString()
        } else {
            "(No exception stack trace)"
        }

        return buildString {
            appendLine(header)
            appendLine("Timestamp: $timestamp")
            appendLine("App Version: $appVersion")
            appendLine("Android Version: $androidVersion")
            appendLine("Device Model: $deviceModel")
            appendLine("Info: $label")
            appendLine()
            appendLine("--- Stack Trace ---")
            appendLine(stackTrace.trimEnd())
        }
    }
}
