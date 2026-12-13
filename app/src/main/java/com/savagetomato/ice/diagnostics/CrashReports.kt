package com.savagetomato.ice.diagnostics

import android.content.Context
import android.os.Build
import com.savagetomato.ice.BuildConfig
import com.savagetomato.ice.domain.model.AppLinks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URLEncoder
import java.time.Instant
import java.util.concurrent.atomic.AtomicBoolean

internal data class CrashReport(val time: Long, val text: String, val fresh: Boolean) {
    fun issueUrl(): String {
        fun encode(value: String) = URLEncoder.encode(value, Charsets.UTF_8)
        val title = "[Crash] ${text.lineSequence().first().take(100)}"
        val base = "${AppLinks.GITHUB_ISSUES_URL}/new?template=crash_report.yml&title=${encode(title)}&report="
        val full = base + encode(text)
        return if (full.length <= 1900) full else base + encode(
            text.take(300) + "\n\nPaste the full report from your clipboard here."
        )
    }
}

internal object CrashReports {
    private fun directory(context: Context) = File(context.noBackupFilesDir, "crashes")

    // Only collect code locations: messages, thread names and file names may contain private input.
    fun trace(error: Throwable) = buildString {
        generateSequence(error) { it.cause }.take(5).forEachIndexed { index, cause ->
            if (index > 0) append("Caused by: ")
            appendLine(cause.javaClass.name)
            cause.stackTrace.take(32).forEach {
                appendLine("  at ${it.className}.${it.methodName}(:${it.lineNumber})")
            }
        }
    }.take(12_000)

    fun install(context: Context, enabled: () -> Boolean) {
        val previous = Thread.getDefaultUncaughtExceptionHandler() ?: return
        val saving = AtomicBoolean()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                if (enabled() && saving.compareAndSet(false, true)) {
                    val dir = directory(context).apply { mkdirs() }
                    val now = System.currentTimeMillis()
                    val report = buildString {
                        appendLine(error.javaClass.name)
                        appendLine("Ice ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}, ${BuildConfig.BUILD_TYPE})")
                        appendLine("${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                        appendLine(Instant.ofEpochMilli(now))
                        appendLine()
                        append(trace(error))
                    }
                    File(dir, "$now.new").writeText(report)
                }
            } catch (_: Throwable) {
                // Even an out-of-memory error must reach Android's original handler.
            } finally {
                previous.uncaughtException(thread, error)
            }
        }
    }

    suspend fun delete(context: Context, item: CrashReport) = withContext(Dispatchers.IO) {
        val file = File(directory(context), "${item.time}.txt")
        !file.exists() || file.delete()
    }

    suspend fun load(context: Context, clear: Boolean = false) = withContext(Dispatchers.IO) {
        val cutoff = System.currentTimeMillis() - 7 * 86400_000L
        directory(context).listFiles().orEmpty().sortedByDescending { it.name }.mapIndexedNotNull { i, file ->
            val time = file.nameWithoutExtension.toLongOrNull() ?: 0
            if (clear || time < cutoff || i >= 5) {
                file.delete()
                null
            } else {
                val text = runCatching { file.readText() }.getOrNull() ?: return@mapIndexedNotNull null
                val fresh = file.extension == "new"
                if (fresh) file.renameTo(File(file.parentFile, "$time.txt"))
                CrashReport(time, text, fresh)
            }
        }
    }
}
