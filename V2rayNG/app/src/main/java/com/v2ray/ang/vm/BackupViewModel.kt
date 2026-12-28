package com.v2ray.ang.vm

import android.app.Application
import android.net.Uri
import androidx.lifecycle.viewModelScope
import com.tencent.mmkv.MMKV
import com.v2ray.ang.AppConfig
import com.v2ray.ang.R
import com.v2ray.ang.dto.entities.WebDavConfig
import com.v2ray.ang.handler.MmkvManager
import com.v2ray.ang.handler.SettingsChangeManager
import com.v2ray.ang.handler.WebDavManager
import com.v2ray.ang.util.LogUtil
import com.v2ray.ang.util.ZipUtil
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Locale

class BackupViewModel(application: Application) : BaseViewModel(application) {

    private val _webDavConfig = MutableStateFlow(MmkvManager.decodeWebDavConfig())
    val webDavConfig: StateFlow<WebDavConfig?> = _webDavConfig.asStateFlow()

    sealed interface BackupViewModelEvent : ViewModelEvent {
        data class ShareFile(val filePath: String) : BackupViewModelEvent
        object RestoreSuccess : BackupViewModelEvent
    }

    fun saveWebDavConfig(config: WebDavConfig) {
        viewModelScope.launch {
            try {
                val saved = withContext(Dispatchers.IO) { MmkvManager.encodeWebDavConfig(config) }
                if (saved) {
                    _webDavConfig.value = config
                    toastSuccess(R.string.toast_success)
                } else {
                    LogUtil.e(AppConfig.TAG, "WebDAV configuration write rejected")
                    toastError(R.string.toast_failure)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                LogUtil.e(AppConfig.TAG, "Failed to save WebDAV configuration", e)
                toastError(R.string.toast_failure)
            }
        }
    }

    fun cleanupProfileStorage() {
        if (isLoading.value) return
        launchLoading {
            try {
                val removed = withContext(Dispatchers.IO) {
                    MmkvManager.removeOrphanedServerProfiles()
                }
                if (removed == null) {
                    toastError(R.string.toast_profile_storage_cleanup_skipped)
                } else {
                    toastSuccess(getString(R.string.toast_profile_storage_cleanup, removed))
                }
            } catch (e: Exception) {
                LogUtil.e(AppConfig.TAG, "Failed to clean up profile storage", e)
                toastError(R.string.toast_failure)
            }
        }
    }

    fun generateBackupFileName(appName: String): String {
        val dateFormatted = SimpleDateFormat(
            "yyyy-MM-dd-HH-mm-ss",
            Locale.getDefault()
        ).format(System.currentTimeMillis())
        return "${appName}_${dateFormatted}.zip"
    }

    fun shareBackup(cacheDir: File, appName: String) {
        launchFileOperation("share backup") {
            val archive = backupConfigurationToCache(cacheDir, appName, forShare = true) ?: return@launchFileOperation
            markFullBackup()
            try {
                _viewModelEvent.send(BackupViewModelEvent.ShareFile(archive.absolutePath))
            } catch (e: CancellationException) {
                archive.delete()
                throw e
            }
        }
    }

    fun exportBackupToUri(cacheDir: File, appName: String, targetUri: Uri) {
        if (isLoading.value) return
        launchLoading {
            withContext(Dispatchers.IO) {
                var cacheFile: File? = null
                try {
                    cacheFile = backupConfigurationToCache(cacheDir, appName) ?: return@withContext
                    app.contentResolver.openOutputStream(targetUri)?.use { output ->
                        cacheFile.inputStream().use { input ->
                            input.copyTo(output)
                        }
                    } ?: throw IOException("Unable to open output stream for targetUri: $targetUri")

                    markFullBackup()
                    toastSuccess(R.string.toast_success)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    LogUtil.e(AppConfig.TAG, "Failed to copy backup to Uri", e)
                    toastError(R.string.toast_failure)
                } finally {
                    cacheFile?.delete()
                }
            }
        }
    }

    fun restoreFromUri(cacheDir: File, uri: Uri) {
        if (isLoading.value) return
        launchLoading {
            withContext(Dispatchers.IO) {
                var tempFile: File? = null
                try {
                    tempFile = File(cacheDir.absolutePath, "${System.currentTimeMillis()}.zip")
                    app.contentResolver.openInputStream(uri)?.use { input ->
                        tempFile.outputStream().use { fileOut ->
                            input.copyTo(fileOut)
                        }
                    } ?: throw IOException("Unable to open input stream for Uri: $uri")

                    val success = performRestore(cacheDir, tempFile)
                    if (success) {
                        toastSuccess(R.string.toast_success)
                        _viewModelEvent.send(BackupViewModelEvent.RestoreSuccess)
                    } else {
                        toastError(R.string.toast_failure)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    LogUtil.e(AppConfig.TAG, "Error during file restore from Uri", e)
                    toastError(R.string.toast_failure)
                } finally {
                    tempFile?.delete()
                }
            }
        }
    }

    fun backupViaWebDav(cacheDir: File, appName: String) {
        val config = _webDavConfig.value
        if (config == null || (config.baseUrl.isEmpty())) {
            toastError(R.string.title_webdav_config_setting_unknown)
            return
        }

        launchFileOperation("upload WebDAV backup") {
            val archive = backupConfigurationToCache(cacheDir, appName) ?: return@launchFileOperation
            try {
                WebDavManager.init(config)
                if (WebDavManager.uploadFile(archive, AppConfig.WEBDAV_BACKUP_FILE_NAME)) {
                    markFullBackup()
                    toastSuccess(R.string.toast_success)
                } else {
                    toastError(R.string.toast_failure)
                }
            } finally {
                archive.delete()
            }
        }
    }

    fun restoreViaWebDav(cacheDir: File) {
        val config = _webDavConfig.value
        if (config == null || (config.baseUrl.isEmpty())) {
            toastError(R.string.title_webdav_config_setting_unknown)
            return
        }

        launchFileOperation("download WebDAV backup") {
            val target = File.createTempFile("download_", ".zip", cacheDir)
            try {
                WebDavManager.init(config)
                val ok = WebDavManager.downloadFile(AppConfig.WEBDAV_BACKUP_FILE_NAME, target)
                if (ok && performRestore(cacheDir, target)) {
                    toastSuccess(R.string.toast_success)
                    _viewModelEvent.send(BackupViewModelEvent.RestoreSuccess)
                } else {
                    toastError(R.string.toast_failure)
                }
            } finally {
                target.delete()
            }
        }
    }

    // ---------- My VPN 1.0.1 (#25): settings-only backup / restore ----------

    private val _lastFull = MutableStateFlow(MmkvManager.decodeSettingsLong(com.v2ray.ang.handler.SettingsBackup.PREF_LAST_FULL, 0L))
    val lastFull: StateFlow<Long> = _lastFull.asStateFlow()
    private val _lastSettings = MutableStateFlow(MmkvManager.decodeSettingsLong(com.v2ray.ang.handler.SettingsBackup.PREF_LAST_SETTINGS, 0L))
    val lastSettings: StateFlow<Long> = _lastSettings.asStateFlow()

    private fun markFullBackup() {
        val now = System.currentTimeMillis()
        MmkvManager.encodeSettings(com.v2ray.ang.handler.SettingsBackup.PREF_LAST_FULL, now)
        _lastFull.value = now
    }

    /** Settings store only (no servers, no subscriptions) -> myvpn-settings-<date>.zip. */
    fun exportSettingsToUri(cacheDir: File, targetUri: Uri) {
        launchFileOperation("export settings backup") {
            val snapshot = File(cacheDir, "settings_${System.nanoTime()}")
            val archive = File(cacheDir, com.v2ray.ang.handler.SettingsBackup.fileName())
            try {
                snapshot.mkdirs()
                if (!MMKV.backupOneToDirectory(com.v2ray.ang.handler.SettingsBackup.MMKV_ID, snapshot.absolutePath, null)) {
                    toastError(R.string.toast_failure)
                    return@launchFileOperation
                }
                // keep only the settings store files (defensive: never ship servers / subscriptions)
                val names = snapshot.list()?.toList().orEmpty()
                val keep = com.v2ray.ang.handler.SettingsBackup.settingsOnly(names).toSet()
                names.filter { it !in keep }.forEach { File(snapshot, it).deleteRecursively() }
                if (keep.isEmpty() || !ZipUtil.zipFromFolder(snapshot.absolutePath, archive.absolutePath)) {
                    toastError(R.string.toast_failure)
                    return@launchFileOperation
                }
                app.contentResolver.openOutputStream(targetUri)?.use { out -> archive.inputStream().use { it.copyTo(out) } }
                    ?: throw IOException("Unable to open output stream")
                val now = System.currentTimeMillis()
                MmkvManager.encodeSettings(com.v2ray.ang.handler.SettingsBackup.PREF_LAST_SETTINGS, now)
                _lastSettings.value = now
                toastSuccess(R.string.toast_success)
            } finally {
                snapshot.deleteRecursively()
                archive.delete()
            }
        }
    }

    /** Restores ONLY the settings store from a settings backup (servers and subscriptions are kept). */
    fun restoreSettingsFromUri(cacheDir: File, uri: Uri) {
        launchFileOperation("restore settings backup") {
            val temp = File(cacheDir, "settings_restore_${System.nanoTime()}.zip")
            val dir = File(cacheDir, "settings_restore_${System.nanoTime()}")
            try {
                app.contentResolver.openInputStream(uri)?.use { input -> temp.outputStream().use { input.copyTo(it) } }
                    ?: throw IOException("Unable to open input stream")
                if (!ZipUtil.unzipToFolder(temp, dir.absolutePath)) {
                    toastError(R.string.toast_failure)
                    return@launchFileOperation
                }
                val names = dir.list()?.toList().orEmpty()
                if (!com.v2ray.ang.handler.SettingsBackup.isValidSettingsArchive(names)) {
                    toastError(R.string.myvpn_backup_not_settings)
                    return@launchFileOperation
                }
                // keep the backup dates of this device
                val keepFull = MmkvManager.decodeSettingsLong(com.v2ray.ang.handler.SettingsBackup.PREF_LAST_FULL, 0L)
                val keepSettings = MmkvManager.decodeSettingsLong(com.v2ray.ang.handler.SettingsBackup.PREF_LAST_SETTINGS, 0L)
                if (!MMKV.restoreOneMMKVFromDirectory(com.v2ray.ang.handler.SettingsBackup.MMKV_ID, dir.absolutePath, null)) {
                    toastError(R.string.toast_failure)
                    return@launchFileOperation
                }
                MmkvManager.encodeSettings(com.v2ray.ang.handler.SettingsBackup.PREF_LAST_FULL, keepFull)
                MmkvManager.encodeSettings(com.v2ray.ang.handler.SettingsBackup.PREF_LAST_SETTINGS, keepSettings)
                SettingsChangeManager.makeSetupGroupTab()
                SettingsChangeManager.makeRestartService()
                toastSuccess(R.string.toast_success)
                _viewModelEvent.send(BackupViewModelEvent.RestoreSuccess)
            } finally {
                temp.delete()
                dir.deleteRecursively()
            }
        }
    }

    private fun launchFileOperation(operation: String, block: suspend () -> Unit) {
        if (isLoading.value) return
        launchLoading {
            try {
                withContext(Dispatchers.IO) { block() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                LogUtil.e(AppConfig.TAG, "Failed to $operation", e)
                toastError(R.string.toast_failure)
            }
        }
    }

    private fun backupConfigurationToCache(cacheDir: File, appName: String, forShare: Boolean = false): File? {
        val snapshot = File(cacheDir, "backup_${System.nanoTime()}")
        try {
            if (MMKV.backupAllToDirectory(snapshot.absolutePath) > 0) {
                val archive = if (forShare) {
                    File(cacheDir, generateBackupFileName(appName))
                } else {
                    File.createTempFile(appName, ".zip", cacheDir)
                }
                if (ZipUtil.zipFromFolder(snapshot.absolutePath, archive.absolutePath)) return archive
                archive.delete()
            }
            toastError(R.string.toast_failure)
            return null
        } finally {
            snapshot.deleteRecursively()
        }
    }

    private suspend fun performRestore(cacheDir: File, zipFile: File): Boolean =
        withContext(Dispatchers.IO) {
            val backupDir = File(cacheDir, "restore_${System.nanoTime()}")
            try {
                if (!ZipUtil.unzipToFolder(zipFile, backupDir.absolutePath)) {
                    return@withContext false
                }

                if (MMKV.restoreAllFromDirectory(backupDir.absolutePath) <= 0) {
                    return@withContext false
                }

                _webDavConfig.value = MmkvManager.decodeWebDavConfig()
                SettingsChangeManager.makeSetupGroupTab()
                SettingsChangeManager.makeRestartService()
                true
            } finally {
                backupDir.deleteRecursively()
            }
        }
}
