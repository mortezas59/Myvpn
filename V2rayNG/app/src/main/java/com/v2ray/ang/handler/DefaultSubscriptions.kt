package com.v2ray.ang.handler

import com.v2ray.ang.dto.entities.SubscriptionItem

/**
 * My VPN: built-in default subscription groups.
 * Added on first launch; re-added later if the user has none of them left.
 */
object DefaultSubscriptions {
    private const val KEY_ADDED = "myvpn_default_subs_added"

    private val DEFAULTS = listOf(
        // 1.0.1: Persian gem names (were MORTAZA_AZAD / MORTEZA_AZAD)
        SubBrand.NAME_ALMAS to SubBrand.URL_ALMAS,
        SubBrand.NAME_YAGHOOT to SubBrand.URL_YAGHOOT,
    )

    /** @return true if any subscription was added (caller should then trigger an update). */
    @Synchronized
    fun ensure(): Boolean {
        return try {
            val existingUrls = MmkvManager.decodeSubscriptions().map { it.subscription.url.trim() }.toSet()
            val alreadyAdded = MmkvManager.decodeSettingsBool(KEY_ADDED, false)
            val noneLeft = DEFAULTS.none { existingUrls.contains(it.second) }
            if (alreadyAdded && !noneLeft) return false

            var added = false
            DEFAULTS.forEach { (remarks, url) ->
                if (!existingUrls.contains(url)) {
                    MmkvManager.encodeSubscription(
                        "",
                        SubscriptionItem(
                            remarks = remarks,
                            url = url,
                            enabled = true,
                            autoUpdate = true,
                            updateInterval = MyVpnPrefs.SUB_UPDATE_INTERVAL_MIN,
                        )
                    )
                    added = true
                }
            }
            MmkvManager.encodeSettings(KEY_ADDED, true)
            added
        } catch (e: Exception) {
            false
        }
    }
}
