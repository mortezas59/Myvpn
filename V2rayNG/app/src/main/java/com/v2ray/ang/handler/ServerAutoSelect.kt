package com.v2ray.ang.handler

/**
 * My VPN: picks the fastest working server from the stored real-delay test results.
 */
object ServerAutoSelect {

    /** Pure (unit-testable): guid with the smallest positive delay, ignoring [exclude]. */
    fun pickFastest(delays: Map<String, Long>, exclude: Set<String> = emptySet()): String? =
        delays.filter { it.value > 0L && it.key !in exclude }.minByOrNull { it.value }?.key

    /** Pure: servers with a positive delay, fastest first, ignoring [exclude]. */
    fun rankWorking(delays: Map<String, Long>, exclude: Set<String> = emptySet()): List<String> =
        delays.filter { it.value > 0L && it.key !in exclude }.entries.sortedBy { it.value }.map { it.key }

    fun currentDelays(): Map<String, Long> {
        val map = LinkedHashMap<String, Long>()
        MmkvManager.decodeEnabledServerList().forEach { guid ->
            map[guid] = MmkvManager.decodeServerAffiliationInfo(guid)?.testDelayMillis ?: 0L
        }
        return map
    }

    /**
     * Selects the fastest working server.
     * When the VPN is running, the selection is only changed if the current server is gone or
     * did not pass the last test (so a working connection is not interrupted needlessly).
     * @return the newly selected guid, or null if nothing changed.
     */
    fun selectFastest(isRunning: Boolean): String? {
        return try {
            val delays = currentDelays()
            val best = pickFastest(delays) ?: return null
            val current = MmkvManager.getSelectServer()
            if (best == current) return null
            // My VPN #75: the user un-selected the server himself -> keep it (smart button runs smart connect)
            if (MmkvManager.isNoSelectionKept()) return null
            if (isRunning && current != null) {
                val stillExists = MmkvManager.decodeServerConfig(current) != null
                val currentDelay = delays[current] ?: 0L
                if (stillExists && currentDelay > 0L) return null
            }
            MmkvManager.setSelectServer(best)
            best
        } catch (e: Exception) {
            ErrorReport.log("Auto-select fastest server failed", e)
            null
        }
    }
}
