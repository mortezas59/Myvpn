package com.v2ray.ang.handler

/**
 * My VPN v3: "delete invalid configs after ping" (ON by default) with a safety guard, and
 * "sort after ping".
 *
 * Guard: when the internet itself is down every server fails the test. Deleting then would wipe the
 * whole list, so nothing is deleted unless enough servers passed.
 */
object AutoClean {
    /** At least this share of the tested servers must have passed before failed ones are deleted. */
    const val MIN_PASS_RATIO = 0.2

    /** Pure: delays > 0 passed, < 0 failed, 0 = not tested. */
    fun shouldRemoveInvalid(delays: Collection<Long>): Boolean {
        val passed = delays.count { it > 0L }
        val failed = delays.count { it < 0L }
        val tested = passed + failed
        if (tested == 0 || passed == 0 || failed == 0) return false
        return passed.toDouble() / tested >= MIN_PASS_RATIO
    }

    /** Pure: the ids to delete ([delayOf] gives the last test result, 0 = untested). Empty when the guard says no. */
    fun invalidToRemove(guids: List<String>, delayOf: (String) -> Long): List<String> {
        val delays = guids.associateWith(delayOf)
        if (!shouldRemoveInvalid(delays.values)) return emptyList()
        return guids.filter { (delays[it] ?: 0L) < 0L }
    }

    /** Pure: working servers fastest first, then untested, then failed; ties keep their order. */
    fun sortedByDelay(guids: List<String>, delayOf: (String) -> Long): List<String> =
        guids.withIndex().sortedWith(compareBy({ rank(delayOf(it.value)) }, { it.index })).map { it.value }

    private fun rank(delay: Long): Long = when {
        delay > 0L -> delay
        delay == 0L -> Long.MAX_VALUE - 1
        else -> Long.MAX_VALUE
    }
}
