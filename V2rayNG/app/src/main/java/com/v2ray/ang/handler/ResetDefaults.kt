package com.v2ray.ang.handler

import com.v2ray.ang.AppConfig

/**
 * My VPN: "بازگشت به تنظیمات اولیه".
 * Clears the settings store back to the app defaults. Subscriptions and servers live in their own
 * stores and are never touched; favourites and one-time prompts are kept as well.
 */
object ResetDefaults {

    /** Settings keys that survive a reset. */
    val PRESERVED_KEYS = setOf(
        Favorites.PREF_KEY,
        "myvpn_battery_asked",
        "myvpn_default_lang_applied",
        AdBlock.PREF_BUNDLED_VERSION,
        AdBlock.PREF_LAST_UPDATE,
        AdBlock.PREF_FILTER_VERSION,
        RecentServers.PREF_LAST,
        RecentServers.PREF_RECENT,
        SettingsBackup.PREF_LAST_FULL,
        SettingsBackup.PREF_LAST_SETTINGS,
        SettingsBackup.PREF_AUTO_WEEKLY,
        MyVpnPrefs.PREF_WHATS_NEW_SEEN,
        AppConfig.PREF_RUNTIME_SOCKS_PORT,
    )

    /** Defaults written after the reset (the same ones a fresh install gets). */
    val DEFAULTS_BOOL = linkedMapOf(
        AppConfig.PREF_UPDATE_SUBSCRIPTION to true,
        AppConfig.PREF_AUTO_TEST_AFTER_UPDATE_SUBSCRIPTION to true,
        AppConfig.PREF_AUTO_RECONNECT to true,
        AppConfig.PREF_DYNAMIC_COLOR to false,
        AdBlock.PREF_ENABLED to false,
        MyVpnPrefs.PREF_AUTO_IP_REFRESH to true,
        "myvpn_defaults_v1" to true,
        MyVpnPrefs.DEFAULTS_V2_KEY to true,
        MyVpnPrefs.DEFAULTS_V3_KEY to true,
        MyVpn101.MIGRATION_KEY to true,
        SubBrand.RENAME_KEY to true,
        MyVpnPrefs.PREF_COACH_SHOWN to true,
    ) + MyVpnPrefs.V3_DEFAULTS_BOOL
    val DEFAULTS_STRING = linkedMapOf(
        AppConfig.PREF_LANGUAGE to "fa",
        AppConfig.PREF_UI_MODE_NIGHT to MyVpnPrefs.DEFAULT_UI_MODE,
        AppConfig.PREF_DOMESTIC_DNS to AppConfig.DNS_DIRECT,
    )

    /** Pure: keys to delete from the settings store. */
    fun keysToRemove(allKeys: Collection<String>): List<String> = allKeys.filter { it !in PRESERVED_KEYS }

    fun reset() {
        val keys = keysToRemove(MmkvManager.settingsAllKeys().toList())
        MmkvManager.removeSettingsKeys(keys)
        DEFAULTS_BOOL.forEach { (k, v) -> MmkvManager.encodeSettings(k, v) }
        DEFAULTS_STRING.forEach { (k, v) -> MmkvManager.encodeSettings(k, v) }
        // Make sure the two built-in subscriptions are still there (they normally are).
        DefaultSubscriptions.ensure()
        EventLog.add(EventLog.Type.INFO, "تنظیمات به حالت اولیه برگشت", "")
    }
}
