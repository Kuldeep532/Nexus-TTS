package com.nexus.nivara

import android.content.Context
import android.os.Build
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Keeps a small, on-device diagnostic report for the next app launch.
 * It deliberately records exception types and stack frames only; it does not
 * collect profile, cycle, symptom, journal, or other personal information.
 */
object CrashReportManager {
    private const val REPORT_NAME = "nivara-app-problem-report.txt"
    @Volatile private var installed = false

    @Synchronized
    fun install(context: Context) {
        if (installed) return
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                writeReport(appContext, thread, error)
            } catch (_: Exception) {
                // Never let report saving interfere with Android's crash handling.
            }
            if (previous != null) {
                previous.uncaughtException(thread, error)
            } else {
                android.os.Process.killProcess(android.os.Process.myPid())
                kotlin.system.exitProcess(10)
            }
        }
        installed = true
    }

    fun hasReport(context: Context): Boolean = reportFile(context).isFile

    fun readReport(context: Context): ByteArray? {
        val file = reportFile(context)
        return if (file.isFile && file.length() <= 512 * 1024) file.readBytes() else null
    }

    fun clearReport(context: Context) {
        reportFile(context).delete()
    }

    private fun reportFile(context: Context) =
        File(context.filesDir, REPORT_NAME)

    private fun writeReport(context: Context, thread: Thread, error: Throwable) {
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.US).format(Date())
        val report = buildString {
            appendLine("Nivara app problem report")
            appendLine("Date: $stamp")
            appendLine("App version: ${BuildConfig.VERSION_NAME}")
            appendLine("Android version: ${Build.VERSION.RELEASE}")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Thread: ${thread.name}")
            appendLine()
            var current: Throwable? = error
            var depth = 0
            while (current != null && depth < 5) {
                appendLine("Cause ${depth + 1}: ${current.javaClass.name}")
                current.stackTrace.take(80).forEach { frame ->
                    appendLine("  at ${frame.className}.${frame.methodName}(${frame.fileName ?: "Unknown"}:${frame.lineNumber})")
                }
                current = current.cause
                depth++
                if (current != null) appendLine()
            }
            appendLine()
            appendLine("This report contains technical diagnostic details only.")
            appendLine("It does not include Nivara profile, cycle, symptom, or journal entries.")
        }
        val target = reportFile(context)
        val temporary = File(context.filesDir, "$REPORT_NAME.tmp")
        temporary.writeText(report, Charsets.UTF_8)
        if (!temporary.renameTo(target)) {
            target.writeText(report, Charsets.UTF_8)
            temporary.delete()
        }
    }
}
