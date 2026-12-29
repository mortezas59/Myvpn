package com.v2ray.ang.handler

import java.nio.ByteBuffer

/*
 * My VPN 1.0.0 (versionCode 805, changes #67-#72): pure logic, unit-tested in MyVpn105Test.
 */

/**
 * #70: display names for servers whose remarks carry no flag / country code.
 * The country comes from the server address (IP literal, or the host resolved to an IP) looked up in
 * geoip.dat. Cloudflare addresses get no flag and the name «کلادفلر N». Display only: remarks, configs and
 * the connection are never touched.
 */
object GeoName {
    /** Geo tag of a Cloudflare address (same as the geoip.dat tag). */
    const val CLOUDFLARE = "CLOUDFLARE"
    const val CLOUDFLARE_FA = "کلادفلر"

    /** A computed display name; [remarks] is the remarks it was computed from (to detect stale entries). */
    data class Named(val title: String, val flag: String?, val remarks: String)

    /** One server: [geo] = two-letter country code, [CLOUDFLARE], or null (not known / not resolved yet). */
    data class Item(val id: String, val remarks: String, val geo: String?)

    /** Pure: only servers whose remarks have no flag and no country code are named from their address. */
    fun needsGeo(remarks: String): Boolean = ServerName.countryCode(remarks) == null

    /** Pure: flag emoji of a two-letter country code ("DE" -> 🇩🇪), or null. */
    fun flagOf(code: String?): String? {
        val c = code?.uppercase() ?: return null
        if (c.length != 2 || !c.all { it in 'A'..'Z' }) return null
        return c.map { String(Character.toChars(0x1F1E6 + (it - 'A'))) }.joinToString("")
    }

    /**
     * Pure: names for the servers of one subscription, in list order. Number = the number in the remarks,
     * else a running index per country (Cloudflare counts as its own "country") within the list.
     * Servers that keep their original name (country in remarks, geo unknown, country without a Persian
     * name) are not in the result.
     */
    fun names(items: List<Item>): Map<String, Named> {
        val counters = HashMap<String, Int>()
        val out = LinkedHashMap<String, Named>()
        items.forEach { item ->
            if (!needsGeo(item.remarks)) return@forEach
            val geo = item.geo?.trim()?.uppercase()?.takeIf { it.isNotEmpty() } ?: return@forEach
            val cloudflare = geo == CLOUDFLARE
            val label = if (cloudflare) CLOUDFLARE_FA else ServerName.countryFa(geo) ?: return@forEach
            val index = (counters[geo] ?: 0) + 1
            counters[geo] = index
            val number = ServerName.numberIn(item.remarks) ?: index.toString()
            out[item.id] = Named("$label ${ServerName.faDigits(number)}", if (cloudflare) null else flagOf(geo), item.remarks)
        }
        return out
    }

    /** Pure: address bytes of an IPv4 literal ("1.2.3.4"), or null. */
    fun parseIpv4(host: String): ByteArray? {
        val parts = host.trim().split('.')
        if (parts.size != 4) return null
        val out = ByteArray(4)
        parts.forEachIndexed { i, p ->
            if (p.isEmpty() || p.length > 3 || !p.all { it in '0'..'9' }) return null
            val v = p.toInt()
            if (v > 255) return null
            out[i] = v.toByte()
        }
        return out
    }

    private val IPV6_CHARS = Regex("^[0-9A-Fa-f:.]+$")

    /** Address bytes of an IP literal (IPv4 or IPv6, brackets allowed), or null for a host name. Never uses DNS. */
    fun parseIpLiteral(host: String?): ByteArray? {
        val h = host?.trim()?.removePrefix("[")?.removeSuffix("]")?.substringBefore('%') ?: return null
        if (h.isEmpty()) return null
        parseIpv4(h)?.let { return it }
        if (!h.contains(':') || !IPV6_CHARS.matches(h)) return null
        return try {
            java.net.InetAddress.getByName(h).address // a literal: parsed, no lookup
        } catch (_: Exception) {
            null
        }
    }

    private class Range(val ip: ByteArray, val prefix: Int)

    /** Cloudflare's published ranges (cloudflare.com/ips-v4, /ips-v6), used together with geoip:cloudflare. */
    private val CLOUDFLARE_RANGES: List<Range> = listOf(
        "173.245.48.0/20", "103.21.244.0/22", "103.22.200.0/22", "103.31.4.0/22", "141.101.64.0/18",
        "108.162.192.0/18", "190.93.240.0/20", "188.114.96.0/20", "197.234.240.0/22", "198.41.128.0/17",
        "162.158.0.0/15", "104.16.0.0/13", "104.24.0.0/14", "172.64.0.0/13", "131.0.72.0/22",
        "2400:cb00::/32", "2606:4700::/32", "2803:f800::/32", "2405:b500::/32", "2405:8100::/32",
        "2a06:98c0::/29", "2c0f:f248::/32",
    ).mapNotNull { cidr ->
        val ip = parseIpLiteral(cidr.substringBefore('/')) ?: return@mapNotNull null
        Range(ip, cidr.substringAfter('/').toInt())
    }

    private val PRIVATE_RANGES: List<Range> = listOf(
        "0.0.0.0/8", "10.0.0.0/8", "100.64.0.0/10", "127.0.0.0/8", "169.254.0.0/16", "172.16.0.0/12",
        "192.168.0.0/16", "198.18.0.0/15", "224.0.0.0/3", "::/127", "fc00::/7", "fe80::/10", "ff00::/8",
    ).mapNotNull { cidr ->
        val ip = parseIpLiteral(cidr.substringBefore('/')) ?: return@mapNotNull null
        Range(ip, cidr.substringAfter('/').toInt())
    }

    /** Pure: is [ip] inside [base]/[prefix]? (same family only) */
    fun inRange(ip: ByteArray, base: ByteArray, prefix: Int): Boolean {
        if (ip.size != base.size) return false
        var bits = prefix
        var i = 0
        while (bits > 0 && i < ip.size) {
            val mask = if (bits >= 8) 0xFF else (0xFF shl (8 - bits)) and 0xFF
            if ((ip[i].toInt() and mask) != (base[i].toInt() and mask)) return false
            bits -= 8
            i++
        }
        return true
    }

    /** Pure: is [ip] in Cloudflare's published ranges? */
    fun isCloudflare(ip: ByteArray): Boolean = CLOUDFLARE_RANGES.any { inRange(ip, it.ip, it.prefix) }

    /** Pure: private / local / reserved addresses (e.g. a filtered DNS answer 10.10.34.x) have no country. */
    fun isPublic(ip: ByteArray): Boolean = PRIVATE_RANGES.none { inRange(ip, it.ip, it.prefix) }

    /** Pure: final geo tag of an address from its geoip.dat tag. */
    fun classify(ip: ByteArray, geoipTag: String?): String? = when {
        !isPublic(ip) -> null
        isCloudflare(ip) -> CLOUDFLARE
        geoipTag == null -> null
        geoipTag.equals(CLOUDFLARE, ignoreCase = true) -> CLOUDFLARE
        else -> geoipTag.uppercase()
    }
}

/**
 * #70: offline country lookup in a v2ray/Xray geoip.dat (protobuf GeoIPList) without loading it into an index:
 * one pass over the file, each CIDR checked against the sorted query addresses.
 * Only two-letter country tags and CLOUDFLARE are used; CLOUDFLARE wins over a country.
 */
object GeoIpScan {
    private class Q(val idx: Int, val hi: Long, val lo: Long)

    private fun isWanted(tag: String): Boolean =
        tag.equals(GeoName.CLOUDFLARE, ignoreCase = true) || (tag.length == 2 && tag.all { it.isLetter() })

    private fun longOf(b: ByteArray, from: Int, len: Int): Long {
        var v = 0L
        for (i in 0 until len) v = (v shl 8) or (b[from + i].toLong() and 0xFF)
        return v
    }

    /** @return index in [ips] -> tag (upper case) for the addresses found. */
    fun lookup(buf: ByteBuffer, ips: List<ByteArray>): Map<Int, String> {
        val v4 = ips.withIndex().filter { it.value.size == 4 }.map { Q(it.index, 0L, longOf(it.value, 0, 4)) }.sortedBy { it.lo }
        val v6 = ips.withIndex().filter { it.value.size == 16 }
            .map { Q(it.index, longOf(it.value, 0, 8), longOf(it.value, 8, 8)) }
            .sortedWith { a, b -> cmp(a.hi, a.lo, b.hi, b.lo) }
        val out = HashMap<Int, String>()
        if (v4.isEmpty() && v6.isEmpty()) return out
        val r = Reader(buf)
        var pos = 0
        val end = buf.limit()
        while (pos < end) {
            r.pos = pos
            val key = r.varint().toInt()
            if (key ushr 3 != 1 || key and 7 != 2) { // unknown field in GeoIPList: skip it
                pos = r.skipValue(key and 7)
                continue
            }
            val len = r.varint().toInt()
            val start = r.pos
            pos = start + len
            scanEntry(r, start, pos, v4, v6, out)
        }
        return out
    }

    private fun cmp(ah: Long, al: Long, bh: Long, bl: Long): Int {
        val c = java.lang.Long.compareUnsigned(ah, bh)
        return if (c != 0) c else java.lang.Long.compareUnsigned(al, bl)
    }

    private fun scanEntry(r: Reader, from: Int, to: Int, v4: List<Q>, v6: List<Q>, out: HashMap<Int, String>) {
        // pass 1: tag + inverse flag
        var tag: String? = null
        var inverse = false
        r.pos = from
        while (r.pos < to) {
            val key = r.varint().toInt()
            val field = key ushr 3
            when {
                field == 1 && key and 7 == 2 -> {
                    val l = r.varint().toInt()
                    tag = r.string(l)
                }
                field == 3 && key and 7 == 0 -> inverse = r.varint() != 0L
                else -> r.pos = r.skipValue(key and 7)
            }
        }
        val t = tag?.uppercase() ?: return
        if (inverse || !isWanted(t)) return
        val cloudflare = t == GeoName.CLOUDFLARE
        // pass 2: CIDRs
        r.pos = from
        while (r.pos < to) {
            val key = r.varint().toInt()
            if (key ushr 3 == 2 && key and 7 == 2) {
                val l = r.varint().toInt()
                val cEnd = r.pos + l
                var ipFrom = -1
                var ipLen = 0
                var prefix = -1
                while (r.pos < cEnd) {
                    val k = r.varint().toInt()
                    when {
                        k ushr 3 == 1 && k and 7 == 2 -> {
                            ipLen = r.varint().toInt(); ipFrom = r.pos; r.pos += ipLen
                        }
                        k ushr 3 == 2 && k and 7 == 0 -> prefix = r.varint().toInt()
                        else -> r.pos = r.skipValue(k and 7)
                    }
                }
                r.pos = cEnd
                if (ipFrom >= 0) {
                    if (prefix < 0) prefix = 0
                    if (ipLen == 4 && v4.isNotEmpty()) match4(r.buf, ipFrom, prefix.coerceAtMost(32), v4, t, cloudflare, out)
                    else if (ipLen == 16 && v6.isNotEmpty()) match6(r.buf, ipFrom, prefix.coerceAtMost(128), v6, t, cloudflare, out)
                }
            } else {
                r.pos = r.skipValue(key and 7)
            }
        }
    }

    private fun put(out: HashMap<Int, String>, idx: Int, tag: String, cloudflare: Boolean) {
        if (cloudflare) out[idx] = tag else out.putIfAbsent(idx, tag)
    }

    private fun match4(b: ByteBuffer, at: Int, prefix: Int, qs: List<Q>, tag: String, cf: Boolean, out: HashMap<Int, String>) {
        var ip = 0L
        for (i in 0 until 4) ip = (ip shl 8) or (b.get(at + i).toLong() and 0xFF)
        val mask = if (prefix == 0) 0L else (0xFFFFFFFFL shl (32 - prefix)) and 0xFFFFFFFFL
        val start = ip and mask
        val end = start or (mask.inv() and 0xFFFFFFFFL)
        var lo = 0
        var hi = qs.size
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (qs[mid].lo < start) lo = mid + 1 else hi = mid
        }
        var i = lo
        while (i < qs.size && qs[i].lo <= end) {
            put(out, qs[i].idx, tag, cf); i++
        }
    }

    private fun match6(b: ByteBuffer, at: Int, prefix: Int, qs: List<Q>, tag: String, cf: Boolean, out: HashMap<Int, String>) {
        var h = 0L
        var l = 0L
        for (i in 0 until 8) h = (h shl 8) or (b.get(at + i).toLong() and 0xFF)
        for (i in 8 until 16) l = (l shl 8) or (b.get(at + i).toLong() and 0xFF)
        val hMask = when {
            prefix >= 64 -> -1L
            prefix == 0 -> 0L
            else -> -1L shl (64 - prefix)
        }
        val lMask = when {
            prefix >= 128 -> -1L
            prefix <= 64 -> 0L
            else -> -1L shl (128 - prefix)
        }
        val sh = h and hMask
        val sl = l and lMask
        val eh = sh or hMask.inv()
        val el = sl or lMask.inv()
        var lo = 0
        var hi = qs.size
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (cmp(qs[mid].hi, qs[mid].lo, sh, sl) < 0) lo = mid + 1 else hi = mid
        }
        var i = lo
        while (i < qs.size && cmp(qs[i].hi, qs[i].lo, eh, el) <= 0) {
            put(out, qs[i].idx, tag, cf); i++
        }
    }

    private class Reader(val buf: ByteBuffer) {
        var pos = 0
        fun varint(): Long {
            var result = 0L
            var shift = 0
            while (true) {
                val b = buf.get(pos++).toInt()
                result = result or ((b and 0x7F).toLong() shl shift)
                if (b and 0x80 == 0) return result
                shift += 7
                if (shift > 63) throw IllegalStateException("bad varint")
            }
        }

        fun string(len: Int): String {
            val bytes = ByteArray(len)
            for (i in 0 until len) bytes[i] = buf.get(pos + i)
            pos += len
            return String(bytes, Charsets.UTF_8)
        }

        /** @return position after the value of a field of [wireType] starting at [pos]. */
        fun skipValue(wireType: Int): Int {
            when (wireType) {
                0 -> varint()
                1 -> pos += 8
                2 -> { val l = varint().toInt(); pos += l }
                5 -> pos += 4
                else -> throw IllegalStateException("bad wire type $wireType")
            }
            return pos
        }
    }
}

/** #71: the three mini-stats of the home subscription card. */
object SubCardStats {
    /** [bestMs] = lowest successful ping of the last delay test, null before any test («—»). */
    data class Stats(val total: Int, val ready: Int, val bestMs: Long?)

    /** Pure: from the servers' last test delays (>0 ok, 0 untested, <0 failed). */
    fun of(delays: List<Long>): Stats {
        val ok = delays.filter { it > 0L }
        return Stats(delays.size, ok.size, ok.minOrNull())
    }

    /** Pure: colour slot of a subscription without its own gem colour (fixed palette, by its order). */
    fun paletteIndex(order: Int, paletteSize: Int): Int = if (paletteSize <= 0) 0 else Math.floorMod(order, paletteSize)
}
