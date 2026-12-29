package com.v2ray.ang.handler

import android.content.Context
import com.v2ray.ang.AngApplication
import com.v2ray.ang.AppConfig
import com.v2ray.ang.util.Utils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.RandomAccessFile
import java.net.InetAddress
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.util.concurrent.ConcurrentHashMap

/**
 * My VPN 1.0.0 (#70): country of a server address, for display names only.
 * Hosts are resolved off the main thread (system DNS, a few at a time), looked up in the app's geoip.dat and
 * cached (memory + a small private prefs file). Nothing here touches configs, remarks or the connection.
 */
object ServerGeo {
    private const val PREFS = "myvpn_geo_cache"
    private const val TTL_KNOWN = 3L * 24 * 3600 * 1000
    private const val TTL_UNKNOWN = 6L * 3600 * 1000
    private const val CHUNK = 48
    private const val PARALLEL = 8
    private const val DNS_TIMEOUT_MS = 6000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private val pending: MutableSet<String> = ConcurrentHashMap.newKeySet()

    /** host -> country code / CLOUDFLARE, or "" when unknown. */
    private val _hostGeo = MutableStateFlow<Map<String, String>>(emptyMap())
    val hostGeo: StateFlow<Map<String, String>> = _hostGeo.asStateFlow()

    /** guid -> display name computed by the server list (also used by the bottom bar, widget and tile). */
    private val _names = MutableStateFlow<Map<String, GeoName.Named>>(emptyMap())
    val names: StateFlow<Map<String, GeoName.Named>> = _names.asStateFlow()

    fun hostOf(server: String?): String? =
        server?.trim()?.removePrefix("[")?.removeSuffix("]")?.lowercase()?.takeIf { it.isNotEmpty() }

    /** Geo tag of a host already known, null when not (yet) known. */
    fun geoOf(host: String?): String? = host?.let { _hostGeo.value[it] }?.takeIf { it.isNotEmpty() }

    fun publishNames(map: Map<String, GeoName.Named>) {
        if (map.isEmpty()) return
        _names.update { old -> if (map.all { old[it.key] == it.value }) old else old + map }
    }

    /** Display name of a server outside the list (widget, quick tile): the list's name while it still matches. */
    fun titleFor(guid: String?, remarks: String): String =
        guid?.let { _names.value[it] }?.takeIf { it.remarks == remarks }?.title ?: ServerName.display(remarks)

    /** Ask for the countries of [hosts]; returns at once, results arrive in [hostGeo]. */
    fun request(hosts: Collection<String>) {
        val known = _hostGeo.value
        val todo = hosts.filter { it.isNotEmpty() && !known.containsKey(it) && pending.add(it) }
        if (todo.isEmpty()) return
        scope.launch {
            try {
                mutex.withLock { resolve(AngApplication.application, todo) }
            } catch (_: Throwable) {
            } finally {
                pending.removeAll(todo.toSet())
            }
        }
    }

    private suspend fun resolve(ctx: Context, hosts: List<String>) {
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val cached = HashMap<String, String>()
        val left = ArrayList<String>()
        hosts.forEach { h ->
            val v = prefs.getString(h, null)
            val tag = v?.substringBefore('|')
            val time = v?.substringAfter('|', "0")?.toLongOrNull() ?: 0L
            val ttl = if (tag.isNullOrEmpty()) TTL_UNKNOWN else TTL_KNOWN
            if (v != null && now - time < ttl) cached[h] = tag.orEmpty() else left.add(h)
        }
        if (cached.isNotEmpty()) _hostGeo.update { it + cached }
        if (left.isEmpty()) return
        val gate = Semaphore(PARALLEL)
        left.chunked(CHUNK).forEach { chunk ->
            val ips: List<ByteArray?> = kotlinx.coroutines.coroutineScope {
                chunk.map { h -> async { gate.withPermit { addressOf(h) } } }.awaitAll()
            }
            val tags = lookup(ctx, ips)
            val result = HashMap<String, String>()
            val edit = prefs.edit()
            chunk.forEachIndexed { i, h ->
                val ip = ips[i]
                val tag = if (ip == null) "" else GeoName.classify(ip, tags[i]).orEmpty()
                result[h] = tag
                edit.putString(h, "$tag|$now")
            }
            edit.apply()
            _hostGeo.update { it + result }
        }
    }

    /** First public address of a host (IPv4 preferred); an IP literal is used as it is. */
    private suspend fun addressOf(host: String): ByteArray? {
        GeoName.parseIpLiteral(host)?.let { return it }
        // the system lookup blocks and cannot be cancelled: wait for it at most DNS_TIMEOUT_MS
        val lookup = scope.async {
            try {
                val all = InetAddress.getAllByName(host).map { it.address }.filter { GeoName.isPublic(it) }
                all.firstOrNull { it.size == 4 } ?: all.firstOrNull()
            } catch (_: Exception) {
                null
            }
        }
        return withTimeoutOrNull(DNS_TIMEOUT_MS) { lookup.await() }
    }

    private fun lookup(ctx: Context, ips: List<ByteArray?>): Map<Int, String> {
        val list = ips.withIndex().filter { it.value != null }
        if (list.isEmpty()) return emptyMap()
        val buf = openGeoIp(ctx) ?: return emptyMap()
        val found = try {
            GeoIpScan.lookup(buf, list.map { it.value!! })
        } catch (_: Exception) {
            emptyMap()
        }
        return found.mapKeys { list[it.key].index }
    }

    /** The geoip.dat Xray uses (user-updatable copy), else the one bundled in the APK. */
    private fun openGeoIp(ctx: Context): ByteBuffer? = try {
        val f = File(Utils.userAssetPath(ctx), AppConfig.GEOIP_DAT)
        if (f.isFile && f.length() > 0) {
            RandomAccessFile(f, "r").use { raf -> raf.channel.map(FileChannel.MapMode.READ_ONLY, 0, raf.length()) }
        } else {
            ByteBuffer.wrap(ctx.assets.open(AppConfig.GEOIP_DAT).use { it.readBytes() })
        }
    } catch (_: Exception) {
        null
    }
}
