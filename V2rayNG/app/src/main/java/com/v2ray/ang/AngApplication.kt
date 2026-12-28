package com.v2ray.ang

import android.app.Application
import android.content.Context
import androidx.work.Configuration
import androidx.work.WorkManager
import com.v2ray.ang.AppConfig.ANG_PACKAGE
import com.v2ray.ang.handler.AppLocaleManager
import com.v2ray.ang.handler.MmkvManager
import com.v2ray.ang.handler.SettingsManager
import com.v2ray.ang.ui.mobile.compose.ThemeManager

class AngApplication : Application() {
    companion object {
        lateinit var application: AngApplication
    }

    /**
     * Attaches the base context to the application.
     * @param base The base context.
     */
    override fun attachBaseContext(base: Context?) {
        // AppCompat reads the system locale from this context on Android 12 and earlier.
        super.attachBaseContext(base)
        application = this
    }

    private val workManagerConfiguration: Configuration = Configuration.Builder()
        .setDefaultProcessName("${ANG_PACKAGE}:bg")
        .build()

    /**
     * Initializes the application.
     */
    override fun onCreate() {
        super.onCreate()

        com.v2ray.ang.handler.ErrorReport.installCrashHandler(this)

        MmkvManager.initialize(this)
        com.v2ray.ang.handler.EventLog.init(this)
        com.v2ray.ang.handler.MyVpnPrefs.applyV2Defaults()
        val subsMigrated = com.v2ray.ang.handler.MyVpnPrefs.applyV3Defaults()
        // My VPN 1.0.1: local DNS off + Iran-friendly DNS, auto test on, light theme (once)
        com.v2ray.ang.handler.MyVpn101.migrate()
        // My VPN 1.0.1: built-in subscriptions renamed to الماس / یاقوت (only if not renamed by the user)
        com.v2ray.ang.handler.SubBrand.migrate()
        com.v2ray.ang.handler.AdBlock.installBundled(this)

        // My VPN: default UI language Persian on first launch (user can still change it later)
        if (!MmkvManager.decodeSettingsBool("myvpn_default_lang_applied", false)) {
            if (MmkvManager.decodeSettingsString(AppConfig.PREF_LANGUAGE).isNullOrEmpty()) {
                MmkvManager.encodeSettings(AppConfig.PREF_LANGUAGE, "fa")
            }
            MmkvManager.encodeSettings("myvpn_default_lang_applied", true)
        }
        // My VPN: background subscription update + test after update enabled by default
        if (!MmkvManager.decodeSettingsBool("myvpn_defaults_v1", false)) {
            MmkvManager.encodeSettings(AppConfig.PREF_UPDATE_SUBSCRIPTION, true)
            MmkvManager.encodeSettings(AppConfig.PREF_AUTO_TEST_AFTER_UPDATE_SUBSCRIPTION, true)
            MmkvManager.encodeSettings(AppConfig.PREF_AUTO_RECONNECT, true)
            MmkvManager.encodeSettings("myvpn_defaults_v1", true)
        }

        AppLocaleManager.initialize(this)

        // Initialize WorkManager with the custom configuration
        WorkManager.initialize(this, workManagerConfiguration)

        // My VPN v3: subscriptions moved from 6h to 3h auto-update -> reschedule once
        if (subsMigrated) {
            try {
                com.v2ray.ang.handler.SubscriptionUpdater.sync(this, forceReschedule = true)
            } catch (_: Exception) {
            }
        }

        // My VPN 1.0.1: weekly auto-backup worker follows its switch
        if (com.v2ray.ang.handler.AutoBackup.isEnabled()) com.v2ray.ang.handler.AutoBackup.sync(this)

        // Ensure critical preference defaults are present in MMKV early
        SettingsManager.initApp(this)

        // Initialize theme state from MMKV
        ThemeManager.refresh()
    }
}
