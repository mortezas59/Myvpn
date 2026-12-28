package com.v2ray.ang.handler

/**
 * My VPN v3: hidden "recent working" list + last working server for smart connect.
 * Stored by server fingerprint (like favourites) so it survives subscription updates.
 */
object RecentServers {
    const val PREF_LAST = "myvpn_last_working"
    const val PREF_RECENT = "myvpn_recent_working"
    const val MAX_RECENT = 10

    /** Pure: [fp] moved to the front, list capped at [max]. */
    fun pushed(current: List<String>, fp: String, max: Int = MAX_RECENT): List<String> =
        (listOf(fp) + current.filter { it != fp }).take(max)

    fun recordWorking(guid: String) {
        try {
            val profile = MmkvManager.decodeServerConfig(guid) ?: return
            val fp = Favorites.fingerprint(profile)
            MmkvManager.encodeSettings(PREF_LAST, fp)
            val current = MmkvManager.decodeSettingsString(PREF_RECENT, "").orEmpty()
                .split('\n').filter { it.isNotBlank() }
            MmkvManager.encodeSettings(PREF_RECENT, pushed(current, fp).joinToString("\n"))
        } catch (_: Exception) {
        }
    }

    /** guids (from [all]) of the last working server, or null. */
    fun lastWorkingGuid(all: List<String>): String? {
        val fp = MmkvManager.decodeSettingsString(PREF_LAST, "").orEmpty()
        if (fp.isBlank()) return null
        return Favorites.resolve(setOf(fp), all) { MmkvManager.decodeServerConfig(it) }.firstOrNull()
    }

    /** guids (from [all]) of the recent working servers, most recent first. */
    fun recentGuids(all: List<String>): List<String> {
        val fps = MmkvManager.decodeSettingsString(PREF_RECENT, "").orEmpty().split('\n').filter { it.isNotBlank() }
        if (fps.isEmpty()) return emptyList()
        val byFp = HashMap<String, String>()
        all.forEach { guid ->
            val p = MmkvManager.decodeServerConfig(guid) ?: return@forEach
            byFp.putIfAbsent(Favorites.fingerprint(p), guid)
        }
        return fps.mapNotNull { byFp[it] }
    }
}
