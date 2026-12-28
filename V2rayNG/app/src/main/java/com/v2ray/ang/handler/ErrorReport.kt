package com.v2ray.ang.handler

import android.content.Context
import android.os.Build
import com.v2ray.ang.BuildConfig
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * My VPN: simple persistent error/crash log kept in filesDir.
 * Entries are separated by [SEPARATOR]; the file keeps at most [MAX_ENTRIES] entries / [MAX_BYTES].
 */
object ErrorReport {
    private const val FILE_NAME = "myvpn_error_report.log"
    const val SEPARATOR = "\n----------------------------------------\n"
    const val MAX_ENTRIES = 50
    const val MAX_BYTES = 200 * 1024

    @Volatile
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext ?: context
        EventLog.init(context)
    }

    private fun file(): File? = appContext?.let { File(it.filesDir, FILE_NAME) }

    /** Installs a global handler that records crashes, then chains to the previous handler. */
    fun installCrashHandler(context: Context) {
        init(context)
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                log("CRASH (thread: ${thread.name})", throwable)
            } catch (_: Throwable) {
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    fun log(message: String, throwable: Throwable? = null) {
        try {
            val f = file() ?: return
            val entry = buildEntry(message, throwable)
            synchronized(this) {
                val old = if (f.exists()) f.readText() else ""
                f.writeText(trim(old, entry))
            }
            // My VPN: also show it in the plain-Persian reports list
            val tech = listOfNotNull(throwable?.message, throwable?.cause?.message).firstOrNull().orEmpty()
            val explained = ErrorExplain.explain("$message $tech")
            EventLog.add(
                EventLog.Type.ERROR,
                "خطا: " + (explained ?: message.lineSequence().firstOrNull().orEmpty().take(120)),
                listOf(message.take(300), tech.take(300)).filter { it.isNotBlank() }.distinct().joinToString(" — ")
            )
        } catch (_: Throwable) {
        }
    }

    fun read(): String = try {
        synchronized(this) { file()?.takeIf { it.exists() }?.readText().orEmpty() }
    } catch (_: Throwable) {
        ""
    }

    fun clear() {
        try {
            synchronized(this) { file()?.delete() }
        } catch (_: Throwable) {
        }
    }

    fun buildEntry(message: String, throwable: Throwable?): String {
        val ts = SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US).format(Date())
        val sb = StringBuilder()
        sb.append("[").append(ts).append("] ").append(message).append('\n')
        sb.append("App: ").append(BuildConfig.APPLICATION_ID).append(' ')
            .append(BuildConfig.VERSION_NAME).append(" (").append(BuildConfig.VERSION_CODE).append(")\n")
        sb.append("Android: ").append(Build.VERSION.RELEASE).append(" (SDK ").append(Build.VERSION.SDK_INT).append(")\n")
        sb.append("Device: ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append('\n')
        if (throwable != null) {
            val sw = StringWriter()
            throwable.printStackTrace(PrintWriter(sw))
            sb.append(sw.toString())
        }
        return sb.toString().trimEnd()
    }

    /** Pure function (unit-testable): appends [entry] and enforces entry/size caps, keeping newest. */
    fun trim(old: String, entry: String): String {
        val entries = old.split(SEPARATOR).filter { it.isNotBlank() }.toMutableList()
        entries.add(entry)
        while (entries.size > MAX_ENTRIES) entries.removeAt(0)
        var text = entries.joinToString(SEPARATOR)
        while (text.toByteArray().size > MAX_BYTES && entries.size > 1) {
            entries.removeAt(0)
            text = entries.joinToString(SEPARATOR)
        }
        if (text.toByteArray().size > MAX_BYTES) {
            text = text.takeLast(MAX_BYTES / 2)
        }
        return text
    }
}
