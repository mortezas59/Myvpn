package com.v2ray.ang.handler

import com.v2ray.ang.AppConfig

/** My VPN: preference keys and one-time default migrations for v2. */
object MyVpnPrefs {
    const val PREF_AUTO_IP_REFRESH = "myvpn_auto_ip_refresh"
    const val PREF_BATTERY_ASKED = "myvpn_battery_asked"
    const val DEFAULTS_V2_KEY = "myvpn_defaults_v2"
    const val DEFAULTS_V3_KEY = "myvpn_defaults_v3"
    const val PREF_SHOW_PING = "myvpn_show_ping"
    const val PREF_SHOW_SMART_BUTTON = "myvpn_show_smart_button"

    /**
     * First-launch coach mark was shown. 1.0.0 / 807 (#75): new key so the single tip about the new smart
     * button is shown once more after the update (the old key "myvpn_coach_shown_101" covered power + lightning).
     */
    const val PREF_COACH_SHOWN = "myvpn_coach_shown_807"
    /** 1.0.1: version whose «تازه‌های این نسخه» card was already seen (open on first visit only). */
    const val PREF_WHATS_NEW_SEEN = "myvpn_whats_new_seen"
    /** 1.0.1: home filters «منتخب‌ها» and «آماده اتصال». */
    const val PREF_FILTER_FAVORITES = "myvpn_filter_favorites"
    const val PREF_FILTER_READY = "myvpn_filter_ready"

    /** v3: subscriptions auto-update every 3 hours (was 6). */
    const val SUB_UPDATE_INTERVAL_MIN = 180L
    const val OLD_SUB_UPDATE_INTERVAL_MIN = 360L

    /** GitHub repo "owner/name" of My VPN releases; empty until the repo is published. */
    const val GITHUB_REPO = "mortezas59/Myvpn"

    /**
     * v3 defaults (fresh install, upgrade from v2 once, and after reset).
     * Prefer-IPv6 stays OFF (many servers have no IPv6), FakeDNS stays OFF.
     */
    val V3_DEFAULTS_BOOL: Map<String, Boolean> = linkedMapOf(
        AppConfig.PREF_AUTO_REMOVE_INVALID_AFTER_TEST to true,
        AppConfig.PREF_AUTO_SORT_AFTER_TEST to true,
        AppConfig.PREF_IPV6_ENABLED to true,
        AppConfig.PREF_PREFER_IPV6 to false,
        AppConfig.PREF_LOCAL_DNS_ENABLED to false, // 1.0.1: OFF (Aparat fix)
        AppConfig.PREF_FAKE_DNS_ENABLED to false,
        AppConfig.PREF_SPEED_ENABLED to true,
        AppConfig.PREF_CONFIRM_REMOVE to true,
        AppConfig.PREF_DOUBLE_COLUMN_DISPLAY to true,
        PREF_SHOW_PING to true,
        PREF_SHOW_SMART_BUTTON to true,
    )

    /** Pure: new interval for a subscription (old 6h default -> 3h; a custom value is kept). */
    fun migratedInterval(current: Long): Long =
        if (current == OLD_SUB_UPDATE_INTERVAL_MIN) SUB_UPDATE_INTERVAL_MIN else current

    /** @return true when subscriptions were changed (caller should reschedule auto-update). */
    fun applyV3Defaults(): Boolean {
        if (MmkvManager.decodeSettingsBool(DEFAULTS_V3_KEY, false)) return false
        V3_DEFAULTS_BOOL.forEach { (k, v) -> MmkvManager.encodeSettings(k, v) }
        var changed = false
        try {
            MmkvManager.decodeSubscriptions().forEach { sub ->
                val next = migratedInterval(sub.subscription.updateInterval)
                if (next != sub.subscription.updateInterval) {
                    MmkvManager.encodeSubscription(sub.guid, sub.subscription.copy(updateInterval = next))
                    changed = true
                }
            }
        } catch (_: Exception) {
        }
        MmkvManager.encodeSettings(DEFAULTS_V3_KEY, true)
        return changed
    }

    /** "1" light (آسمانی), "2" dark (نئون). 1.0.1: the app starts in the light theme. */
    const val DEFAULT_UI_MODE = "1"

    const val TELEGRAM_URL = "https://t.me/AIAppStudio"

    /** Pure: maps any stored UI mode to one of the two supported themes. */
    fun normalizeUiMode(mode: String?): String = if (mode == "2") "2" else "1"

    fun applyV2Defaults() {
        if (MmkvManager.decodeSettingsBool(DEFAULTS_V2_KEY, false)) return
        // Only two themes now: anything but dark ("2") becomes the light sky theme (1.0.1).
        MmkvManager.encodeSettings(
            AppConfig.PREF_UI_MODE_NIGHT,
            normalizeUiMode(MmkvManager.decodeSettingsString(AppConfig.PREF_UI_MODE_NIGHT))
        )
        // Dynamic (wallpaper) colours would override the My VPN palettes.
        MmkvManager.encodeSettings(AppConfig.PREF_DYNAMIC_COLOR, false)
        MmkvManager.encodeSettings(PREF_AUTO_IP_REFRESH, true)
        MmkvManager.encodeSettings(AdBlock.PREF_ENABLED, false)
        MmkvManager.encodeSettings(DEFAULTS_V2_KEY, true)
    }
}
