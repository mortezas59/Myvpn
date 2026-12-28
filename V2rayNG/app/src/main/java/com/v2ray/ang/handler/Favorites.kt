package com.v2ray.ang.handler

import com.v2ray.ang.dto.entities.ProfileItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * My VPN: starred servers.
 *
 * Stored by a fingerprint of the server itself (protocol, address, port, credential, transport) and not
 * by the internal id, because a subscription update recreates every server with a new id. A server
 * that comes back in the next update with the same settings is therefore still a favourite.
 */
object Favorites {
    const val PREF_KEY = "myvpn_favorites"

    private val _state = MutableStateFlow<Set<String>>(emptySet())
    val state: StateFlow<Set<String>> = _state.asStateFlow()

    /** Pure. */
    fun fingerprint(p: ProfileItem): String = listOf(
        p.configType.name,
        p.server.orEmpty().trim().lowercase(),
        p.serverPort.orEmpty().trim(),
        p.password.orEmpty(),
        p.username.orEmpty(),
        p.network.orEmpty(),
        p.path.orEmpty(),
        p.host.orEmpty(),
        p.sni.orEmpty(),
    ).joinToString("|")

    /** Pure: guids (in [orderedGuids] order) whose profile matches a stored fingerprint. */
    fun resolve(fingerprints: Set<String>, orderedGuids: List<String>, profiles: (String) -> ProfileItem?): List<String> {
        if (fingerprints.isEmpty()) return emptyList()
        val seen = HashSet<String>()
        return orderedGuids.filter { guid ->
            val fp = profiles(guid)?.let { fingerprint(it) } ?: return@filter false
            fp in fingerprints && seen.add(fp)
        }
    }

    /** Pure: toggles [fp] in [current]. */
    fun toggled(current: Set<String>, fp: String): Set<String> =
        if (fp in current) current - fp else current + fp

    fun load(): Set<String> {
        val set = try {
            MmkvManager.decodeSettingsStringSet(PREF_KEY)?.toSet() ?: emptySet()
        } catch (_: Exception) {
            emptySet()
        }
        _state.value = set
        return set
    }

    fun isFavorite(profile: ProfileItem?): Boolean =
        profile != null && fingerprint(profile) in _state.value

    fun toggle(profile: ProfileItem) {
        val next = toggled(load(), fingerprint(profile))
        MmkvManager.encodeSettings(PREF_KEY, next.toMutableSet())
        _state.value = next
    }

    fun favoriteGuids(): List<String> =
        resolve(load(), MmkvManager.decodeEnabledServerList()) { MmkvManager.decodeServerConfig(it) }
}
