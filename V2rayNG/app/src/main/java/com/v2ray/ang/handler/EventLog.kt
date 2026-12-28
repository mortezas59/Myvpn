package com.v2ray.ang.handler

import android.content.Context
import com.v2ray.ang.util.JsonUtil
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * My VPN: the "گزارشات" (reports) list: short, timestamped, plain-Persian events
 * (connected / disconnected / errors / subscription updates). One JSON object per line in filesDir.
 */
object EventLog {
    enum class Type { CONNECT, DISCONNECT, ERROR, SUB_UPDATE, INFO }

    data class Entry(
        val time: Long = 0L,
        val type: String = Type.INFO.name,
        val title: String = "",
        val detail: String = "",
    ) {
        val typeEnum: Type get() = runCatching { Type.valueOf(type) }.getOrDefault(Type.INFO)
    }

    private const val FILE_NAME = "myvpn_events.jsonl"
    const val MAX_ENTRIES = 300

    @Volatile
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext ?: context
    }

    private fun file(): File? = appContext?.let { File(it.filesDir, FILE_NAME) }

    /** Single background writer, so logging never blocks connect / disconnect or the UI. */
    private val writer = java.util.concurrent.Executors.newSingleThreadExecutor { r ->
        Thread(r, "myvpn-eventlog").apply { isDaemon = true; priority = Thread.MIN_PRIORITY }
    }

    fun add(type: Type, title: String, detail: String) {
        val time = System.currentTimeMillis()
        try {
            writer.execute { write(time, type, title, detail) }
        } catch (_: Throwable) {
        }
    }

    private fun write(time: Long, type: Type, title: String, detail: String) {
        try {
            val f = file() ?: return
            val line = JsonUtil.toJson(Entry(time, type.name, title, detail.take(2000)))
                .replace("\n", " ")
            synchronized(this) {
                val lines = if (f.exists()) f.readLines().filter { it.isNotBlank() }.toMutableList() else mutableListOf()
                lines.add(line)
                f.writeText(trim(lines).joinToString("\n"))
            }
        } catch (_: Throwable) {
        }
    }

    /** Pure: keeps the newest [MAX_ENTRIES]. */
    fun trim(lines: List<String>): List<String> =
        if (lines.size > MAX_ENTRIES) lines.takeLast(MAX_ENTRIES) else lines

    /** Newest first. */
    fun read(): List<Entry> = try {
        synchronized(this) {
            file()?.takeIf { it.exists() }?.readLines().orEmpty()
                .mapNotNull { runCatching { JsonUtil.fromJson(it, Entry::class.java) }.getOrNull() }
                .reversed()
        }
    } catch (_: Throwable) {
        emptyList()
    }

    fun clear() {
        try {
            synchronized(this) { file()?.delete() }
        } catch (_: Throwable) {
        }
    }

    fun formatTime(time: Long): String = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(time))
    fun formatDateTime(time: Long): String = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(time))

    /** Plain-text export for copy / share. */
    fun export(entries: List<Entry>): String = entries.joinToString("\n") {
        "[${formatDateTime(it.time)}] ${it.title}" + if (it.detail.isNotBlank()) "\n    ${it.detail}" else ""
    }
}
