package com.v2ray.ang.handler

/**
 * My VPN v3: the subscription "enabled" toggle.
 * OFF = the subscription's tab and servers are hidden on the main screen and left out of smart
 * connect, tests and auto-update. Servers are never deleted, so turning it back ON restores them.
 */
object SubscriptionFilter {

    data class Group(val id: String, val enabled: Boolean, val serverCount: Int, val isDefault: Boolean, val hasUrl: Boolean)

    /** Pure: server ids of enabled subscriptions, in subscription order. */
    fun enabledServers(
        subsOrder: List<String>,
        isEnabled: (String) -> Boolean,
        includeOrphanDefault: Boolean,
        defaultId: String,
        serversOf: (String) -> List<String>,
    ): List<String> = buildList {
        if (includeOrphanDefault) addAll(serversOf(defaultId))
        subsOrder.forEach { id -> if (isEnabled(id)) addAll(serversOf(id)) }
    }

    /** Pure: whether a subscription group gets a tab / row. Disabled groups and an empty "Default" group are hidden. */
    fun isVisibleOnMain(group: Group): Boolean = group.enabled && !isHiddenEmptyDefault(group)

    /** Pure: the built-in "Default" group is hidden while it holds no servers (it has no URL to update). */
    fun isHiddenEmptyDefault(group: Group): Boolean = group.isDefault && !group.hasUrl && group.serverCount == 0
}
