package com.v2ray.ang.handler

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.multiprocess.RemoteWorkManager
import androidx.work.WorkerParameters
import com.tencent.mmkv.MMKV
import com.v2ray.ang.AppConfig
import com.v2ray.ang.util.LogUtil
import com.v2ray.ang.util.ZipUtil
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * My VPN 1.0.1 (#25): weekly automatic full backup (servers + subscriptions + settings) into
 * Download/MyVPN; only the newest [SettingsBackup.AUTO_KEEP] auto backups are kept.
 */
object AutoBackup {
    private const val WORK_NAME = "myvpn_auto_backup_weekly"
    private const val FOLDER = "MyVPN"

    fun isEnabled(): Boolean = MmkvManager.decodeSettingsBool(SettingsBackup.PREF_AUTO_WEEKLY, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        MmkvManager.encodeSettings(SettingsBackup.PREF_AUTO_WEEKLY, enabled)
        sync(context)
    }

    /** Schedules / cancels the weekly worker to match the switch. */
    fun sync(context: Context) {
        try {
            val wm = RemoteWorkManager.getInstance(context.applicationContext)
            if (isEnabled()) {
                val request = PeriodicWorkRequestBuilder<Task>(7, TimeUnit.DAYS)
                    .setInitialDelay(10, TimeUnit.MINUTES)
                    .build()
                wm.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
            } else {
                wm.cancelUniqueWork(WORK_NAME)
            }
        } catch (e: Exception) {
            LogUtil.e(AppConfig.TAG, "AutoBackup: schedule failed", e)
        }
    }

    /** Runs one backup now. @return true on success. */
    fun runOnce(context: Context): Boolean {
        val cache = context.cacheDir
        val snapshot = File(cache, "auto_backup_${System.nanoTime()}")
        val name = SettingsBackup.autoFileName()
        val archive = File(cache, name)
        return try {
            if (MMKV.backupAllToDirectory(snapshot.absolutePath) <= 0) return false
            if (!ZipUtil.zipFromFolder(snapshot.absolutePath, archive.absolutePath)) return false
            val ok = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) saveToDownloadsQ(context, archive, name) else saveLegacy(context, archive, name)
            if (ok) MmkvManager.encodeSettings(SettingsBackup.PREF_LAST_FULL, System.currentTimeMillis())
            ok
        } catch (e: Exception) {
            LogUtil.e(AppConfig.TAG, "AutoBackup: failed", e)
            false
        } finally {
            snapshot.deleteRecursively()
            archive.delete()
        }
    }

    @androidx.annotation.RequiresApi(Build.VERSION_CODES.Q)
    private fun saveToDownloadsQ(context: Context, file: File, name: String): Boolean {
        val resolver = context.contentResolver
        val relative = Environment.DIRECTORY_DOWNLOADS + "/" + FOLDER + "/"
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, name)
            put(MediaStore.Downloads.MIME_TYPE, "application/zip")
            put(MediaStore.Downloads.RELATIVE_PATH, relative)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return false
        resolver.openOutputStream(uri)?.use { out -> file.inputStream().use { it.copyTo(out) } } ?: return false
        // prune: keep only the newest auto backups this app created
        val found = LinkedHashMap<String, android.net.Uri>()
        resolver.query(
            MediaStore.Downloads.EXTERNAL_CONTENT_URI,
            arrayOf(MediaStore.Downloads._ID, MediaStore.Downloads.DISPLAY_NAME),
            "${MediaStore.Downloads.RELATIVE_PATH}=?",
            arrayOf(relative),
            null
        )?.use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                val n = c.getString(1) ?: continue
                found[n] = android.content.ContentUris.withAppendedId(MediaStore.Downloads.EXTERNAL_CONTENT_URI, id)
            }
        }
        SettingsBackup.autoToDelete(found.keys).forEach { n -> found[n]?.let { runCatching { resolver.delete(it, null, null) } } }
        return true
    }

    private fun saveLegacy(context: Context, file: File, name: String): Boolean {
        val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: return false, FOLDER)
        dir.mkdirs()
        file.copyTo(File(dir, name), overwrite = true)
        val names = dir.list()?.toList().orEmpty()
        SettingsBackup.autoToDelete(names).forEach { File(dir, it).delete() }
        return true
    }

    class Task(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result {
            if (!isEnabled()) return Result.success()
            return if (runOnce(applicationContext)) Result.success() else Result.retry()
        }
    }
}
