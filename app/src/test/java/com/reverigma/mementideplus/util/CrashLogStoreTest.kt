package com.reverigma.mementideplus.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import kotlin.concurrent.thread

/** 崩溃日志文件的写入、滚动、并发与格式（不依赖 Android 运行时） */
class CrashLogStoreTest {

    private val dir: File = Files.createTempDirectory("crashlog").toFile()

    private fun newStore(maxBytes: Long = 64 * 1024, name: String = "crash.log") =
        CrashLogStore(dir, name, maxBytes)

    // ---------- 基础写入 ----------

    @Test
    fun `写入后可读回异常信息`() {
        val store = newStore()
        val error = IllegalStateException("boom-测试")

        store.append("===== 1 =====\nthread: main\n" + error.stackTraceToString())

        val text = store.read()
        assertTrue(text.contains("boom-测试"))
        assertTrue(text.contains("IllegalStateException"))
        assertTrue(text.contains("===== 1 ====="))
        assertTrue(store.sizeBytes() > 0)
    }

    @Test
    fun `重复追加不会覆盖已有记录`() {
        val store = newStore()
        store.append("first\n")
        store.append("second\n")

        val text = store.read()
        assertTrue(text.indexOf("first") < text.indexOf("second"))
    }

    @Test
    fun `sizeBytes 始终等于实际文件长度`() {
        val store = newStore()
        store.append("abc\n")

        assertEquals(File(dir, "crash.log").length(), store.sizeBytes())
    }

    // ---------- 文件系统边界 ----------

    @Test
    fun `文件不存在时读取为空且大小为 0`() {
        val store = newStore()

        assertEquals("", store.read())
        assertEquals(0L, store.sizeBytes())
    }

    @Test
    fun `多级目录不存在时自动创建`() {
        val nested = File(dir, "deep/a/b")
        val store = CrashLogStore(nested, "crash.log", 1024)

        store.append("hello\n")

        assertTrue(File(nested, "crash.log").exists())
        assertEquals("hello\n", store.read())
    }

    @Test
    fun `父路径是普通文件时静默失败`() {
        // 目录位置被同名普通文件占用：写入必须被吞掉，不能把崩溃处理流程带崩
        val notDir = File(dir, "not-a-dir").apply { writeText("x") }
        val store = CrashLogStore(notDir, "crash.log", 1024)

        store.append("ignored\n")

        assertEquals(0L, store.sizeBytes())
        assertEquals("", store.read())
    }

    @Test
    fun `清空不存在的文件不抛异常`() {
        val store = newStore()
        store.clear()
        store.clear()
        assertEquals(0L, store.sizeBytes())
    }

    // ---------- 内容边界 ----------

    @Test
    fun `追加空字符串不改变已有内容`() {
        val store = newStore()
        store.append("keep\n")
        val before = store.sizeBytes()

        store.append("")

        assertEquals(before, store.sizeBytes())
        assertEquals("keep\n", store.read())
    }

    @Test
    fun `清空后可重新写入`() {
        val store = newStore()
        store.append("old\n")
        store.clear()

        store.append("new\n")

        assertEquals("new\n", store.read())
    }

    // ---------- 滚动边界 ----------

    @Test
    fun `恰好达到上限时不触发滚动`() {
        val store = newStore(maxBytes = 1024)
        store.append("H".repeat(1000))
        store.append("T".repeat(24))

        // 1000 + 24 == 1024：不裁剪，首尾都在
        assertEquals(1024L, store.sizeBytes())
        val text = store.read()
        assertTrue(text.startsWith("H".repeat(10)))
        assertTrue(text.endsWith("T".repeat(10)))
    }

    @Test
    fun `超过上限时只保留尾部内容`() {
        val store = newStore(maxBytes = 4096)
        repeat(50) { store.append("OLD-${it}-" + "x".repeat(200) + "\n") }
        assertTrue(store.sizeBytes() > 0)

        store.append("NEWEST-ENTRY\n")

        val text = store.read()
        assertTrue("最新一条必须保留", text.contains("NEWEST-ENTRY"))
        assertTrue("滚动后不应超过上限太多", store.sizeBytes() <= 4096 + 64)
        assertTrue("旧内容应被裁掉大部分", !text.contains("OLD-0-"))
    }

    @Test
    fun `滚动后最新一条记录保持完整`() {
        val store = newStore(maxBytes = 2048)
        repeat(20) { store.append("OLD-$it-" + "x".repeat(100) + "\n") }

        store.append("NEWEST-ENTRY\n")

        assertTrue(store.read().endsWith("NEWEST-ENTRY\n"))
    }

    @Test
    fun `单条记录超过上限时不崩溃且内容可读`() {
        val store = newStore(maxBytes = 4096)
        store.append("OLD\n")

        // 超长堆栈：一次写入就超过上限，不能抛异常，也不能把新内容丢掉
        store.append("X".repeat(10_000) + "\n")

        assertTrue(store.read().contains("X".repeat(100)))
        assertTrue(store.sizeBytes() > 0)
    }

    @Test
    fun `多字节内容滚动后仍可读取`() {
        val store = newStore(maxBytes = 2048)
        repeat(40) { store.append("旧记录-$it-" + "汉".repeat(30) + "\n") }

        store.append("最新中文标记\n")

        // 按字节裁剪可能落在多字节字符中间，解码不应抛异常
        val text = store.read()
        assertTrue(text.contains("最新中文标记"))
    }

    // ---------- 并发 ----------

    @Test
    fun `并发追加不丢记录也不交错`() {
        val store = newStore(maxBytes = 1024 * 1024)
        val workers = (1..4).map { n ->
            thread {
                repeat(50) { i -> store.append("T$n-$i\n") }
            }
        }
        workers.forEach { it.join() }

        val lines = store.read().lines().filter { it.startsWith("T") }
        assertEquals(200, lines.size)
        assertEquals("不应出现重复或串行覆盖", 200, lines.toSet().size)
    }

    // ---------- 条目格式 ----------

    @Test
    fun `条目包含来源 线程 异常与堆栈`() {
        val entry = CrashLog.entry("error:settings.export", "worker-1", IllegalStateException("格式检查"))

        assertTrue(entry.startsWith("===== "))
        assertTrue(entry.contains("[error:settings.export]"))
        assertTrue(entry.contains("thread: worker-1"))
        assertTrue(entry.contains("java.lang.IllegalStateException: 格式检查"))
        assertTrue(entry.contains("CrashLogStoreTest"))
        assertTrue(entry.endsWith("\n"))
    }

    @Test
    fun `没有消息的异常不输出 null`() {
        val entry = CrashLog.entry("crash", "main", RuntimeException())
        val typeLine = entry.lines().first { it.startsWith("java.lang.RuntimeException") }

        assertEquals("java.lang.RuntimeException", typeLine)
    }

    @Test
    fun `cause 链完整写入`() {
        val error = RuntimeException("outer", IllegalArgumentException("inner"))
        val entry = CrashLog.entry("crash", "main", error)

        assertTrue(entry.contains("Caused by: java.lang.IllegalArgumentException: inner"))
    }
}
