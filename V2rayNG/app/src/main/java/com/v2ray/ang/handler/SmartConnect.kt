package com.v2ray.ang.handler

/**
 * My VPN: smart connect ("اتصال هوشمند", the lightning button).
 *
 * v3 (faster, no user input):
 *  - Phase 1 (FAVORITES) tests the last working server, the favourites (سرورهای منتخب) and the hidden
 *    "recent working" list; phase 2 (ALL) tests every other server of the enabled subscriptions.
 *  - Results younger than [FRESH_MS] are reused: servers that failed recently are skipped and servers
 *    that worked recently are tested first.
 *  - First good wins: the first server answering under [GOOD_ENOUGH_MS] is used at once (the rest of
 *    the test is cancelled). Otherwise the fastest working server of the phase is used.
 * All functions here are pure (unit-tested).
 */
object SmartConnect {

    enum class Phase { FAVORITES, ALL }

    const val FRESH_MS = 30L * 60 * 1000
    const val GOOD_ENOUGH_MS = 1500L

    data class Cached(val delayMillis: Long, val timeMillis: Long)

    fun isFresh(c: Cached?, now: Long): Boolean =
        c != null && c.delayMillis != 0L && c.timeMillis > 0L && now - c.timeMillis in 0..FRESH_MS

    /** Phase-1 servers in priority order: last working, favourites, recent working (only existing ones). */
    fun priority(lastWorking: String?, favorites: List<String>, recent: List<String>, all: List<String>): List<String> {
        val allSet = all.toHashSet()
        return (listOfNotNull(lastWorking) + favorites + recent).filter { it in allSet }.distinct()
    }

    /** Phases to run, in order. */
    fun phases(priority: List<String>, all: List<String>): List<Phase> = buildList {
        val prioSet = priority.toHashSet()
        if (priority.any { it in all }) add(Phase.FAVORITES)
        if (all.any { it !in prioSet }) add(Phase.ALL)
    }

    /** Servers belonging to [phase]. */
    fun guidsFor(phase: Phase, priority: List<String>, all: List<String>): List<String> {
        val allSet = all.toHashSet()
        return when (phase) {
            Phase.FAVORITES -> priority.filter { it in allSet }.distinct()
            Phase.ALL -> {
                val prioSet = priority.toHashSet()
                all.filter { it !in prioSet }.distinct()
            }
        }
    }

    /**
     * Test order for one phase: recently working servers first (fastest first), then untested or
     * stale ones (original order). Recently failed servers are skipped - unless that would leave
     * nothing to test.
     */
    fun testOrder(guids: List<String>, cache: Map<String, Cached>, now: Long): List<String> {
        val freshGood = guids.filter { val c = cache[it]; isFresh(c, now) && c!!.delayMillis > 0L }
            .sortedBy { cache[it]!!.delayMillis }
        val freshBad = guids.filter { val c = cache[it]; isFresh(c, now) && c!!.delayMillis < 0L }.toHashSet()
        val goodSet = freshGood.toHashSet()
        val rest = guids.filter { it !in goodSet && it !in freshBad }
        val order = freshGood + rest
        return if (order.isEmpty()) guids.distinct() else order.distinct()
    }

    /** First-good-wins threshold. */
    fun isGoodEnough(delayMillis: Long): Boolean = delayMillis in 1..GOOD_ENOUGH_MS

    /** Fastest working server among [guids], or null. */
    fun pick(guids: List<String>, delays: Map<String, Long>): String? =
        ServerAutoSelect.pickFastest(delays.filterKeys { it in guids.toSet() })

    /** Full preference order: working favourites (fastest first), then other working servers. */
    fun candidateOrder(favorites: List<String>, all: List<String>, delays: Map<String, Long>): List<String> {
        val favSet = favorites.toSet()
        val fav = ServerAutoSelect.rankWorking(delays.filterKeys { it in favSet && it in all })
        val rest = ServerAutoSelect.rankWorking(delays.filterKeys { it !in favSet && it in all })
        return fav + rest
    }
}
