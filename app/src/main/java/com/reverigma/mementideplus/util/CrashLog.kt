package com.reverigma.mementideplus.util

import android.content.Context
import android.os.Build
import com.reverigma.mementideplus.BuildConfig
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 崩溃 / 异常本地收敛。
 *
 * - 未捕获异常：写入 filesDir/logs/crash.log，再交还给原处理器（不改变系统崩溃行为）
 * - 关键 catch：调用 [record] 主动记一条，避免「静默失败」
 * - 单文件滚动：超过 [MAX_BYTES] 时只保留尾部，避免无限增长
 *
 * 日志仅存本机，设置页「诊断日志」可导出或清空。
 */
object CrashLog {
    private const val DIR_NAME = "logs"
    private const val FILE_NAME = "crash.log"
    private const val MAX_BYTES = 512 * 1024L

    @Volatile
    private var store: CrashLogStore? = null

    /** 设备与版本信息：崩溃发生时的上下文，便于复现 */
    @Volatile
    private var appInfo: String = ""

    /** 在 Application.onCreate 中调用一次，安装全局未捕获异常处理器 */
    fun install(context: Context) {
        val app = context.applicationContext
        if (store != null) return
        appInfo = buildString {
            append("version=${BuildConfig.VERSION_NAME}(${BuildConfig.VERSION_CODE})")
            append(", sdk=${Build.VERSION.SDK_INT}")
            append(", device=${Build.MANUFACTURER} ${Build.MODEL}")
        }
        val logStore = CrashLogStore(File(app.filesDir, DIR_NAME), FILE_NAME, MAX_BYTES)
        store = logStore

        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            // 日志写失败不能影响原有崩溃流程
            runCatching { logStore.append(entry("crash", thread.name, error)) }
            if (previous != null) {
                previous.uncaughtException(thread, error)
            } else {
                android.os.Process.killProcess(android.os.Process.myPid())
            }
        }
    }

    /** 记录一次已被捕获的异常（tag 用于区分来源，如 settings.backup-export） */
    fun record(tag: String, error: Throwable) {
        val logStore = store ?: return
        runCatching { logStore.append(entry("error:$tag", Thread.currentThread().name, error)) }
    }

    fun read(context: Context): String =
        (store ?: CrashLogStore(File(context.filesDir, DIR_NAME), FILE_NAME, MAX_BYTES)).read()

    fun sizeBytes(context: Context): Long =
        (store ?: CrashLogStore(File(context.filesDir, DIR_NAME), FILE_NAME, MAX_BYTES)).sizeBytes()

    fun clear(context: Context) {
        (store ?: CrashLogStore(File(context.filesDir, DIR_NAME), FILE_NAME, MAX_BYTES)).clear()
    }

    /** 单条日志文本（internal 以便单元测试固定格式） */
    internal fun entry(kind: String, threadName: String, error: Throwable): String = buildString {
        append("===== ")
        append(SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date()))
        append(" [")
        append(kind)
        append("] =====")
        append('\n')
        append("app: ")
        append(appInfo)
        append('\n')
        append("thread: ")
        append(threadName)
        append('\n')
        append(error.javaClass.name)
        if (error.message != null) {
            append(": ")
            append(error.message)
        }
        append('\n')
        val stack = StringWriter()
        error.printStackTrace(PrintWriter(stack))
        append(stack.toString())
        append('\n')
    }
}

/**
 * 日志文件读写与滚动（不依赖 Android API，便于单元测试）。
 * 写入按行追加；超过上限时丢弃前半段，只留尾部内容。
 */
internal class CrashLogStore(
    private val dir: File,
    private val fileName: String,
    private val maxBytes: Long
) {
    private val file: File get() = File(dir, fileName)

    fun append(text: String) {
        synchronized(this) {
            runCatching {
                dir.mkdirs()
                val target = file
                rotateIfNeeded(target, text)
                target.appendText(text)
            }
        }
    }

    fun read(): String = synchronized(this) {
        runCatching { if (file.exists()) file.readText() else "" }.getOrDefault("")
    }

    fun sizeBytes(): Long = synchronized(this) {
        runCatching { if (file.exists()) file.length() else 0L }.getOrDefault(0L)
    }

    fun clear() {
        synchronized(this) {
            runCatching {
                if (file.exists()) file.delete()
            }
        }
    }

    private fun rotateIfNeeded(target: File, incoming: String) {
        if (!target.exists()) return
        val incomingBytes = incoming.toByteArray(Charsets.UTF_8).size
        if (target.length() + incomingBytes <= maxBytes) return
        val bytes = target.readBytes()
        val keep = minOf(bytes.size, (maxBytes / 2).toInt())
        target.writeBytes(bytes.copyOfRange(bytes.size - keep, bytes.size))
    }
}
