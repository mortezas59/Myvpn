package com.v2ray.ang.handler

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer

/** My VPN 1.0.0 (versionCode 805, changes #67-#72) pure-logic tests. */
class MyVpn105Test {

    private fun ip(s: String): ByteArray = GeoName.parseIpLiteral(s)!!

    @Test
    fun namesFromCountryWithRemarkNumberOrRunningIndex() {
        val names = GeoName.names(
            listOf(
                GeoName.Item("a", "@ghand_sheken", "FR"),
                GeoName.Item("b", "@ghand_sheken 12", "FR"),
                GeoName.Item("c", "@ghand_sheken", "fr"),
                GeoName.Item("d", "@other", "DE"),
            )
        )
        assertEquals("فرانسه ۱", names["a"]!!.title)
        assertEquals("فرانسه ۱۲", names["b"]!!.title)
        assertEquals("فرانسه ۳", names["c"]!!.title)
        assertEquals("آلمان ۱", names["d"]!!.title)
        assertEquals("\uD83C\uDDEB\uD83C\uDDF7", names["a"]!!.flag)
        assertEquals("@ghand_sheken 12", names["b"]!!.remarks)
    }

    @Test
    fun cloudflareHasNoFlagAndItsOwnCounter() {
        val names = GeoName.names(
            listOf(
                GeoName.Item("a", "@chan", GeoName.CLOUDFLARE),
                GeoName.Item("b", "@chan", "NL"),
                GeoName.Item("c", "@chan 12", GeoName.CLOUDFLARE),
                GeoName.Item("d", "@chan", GeoName.CLOUDFLARE),
            )
        )
        assertEquals("کلادفلر ۱", names["a"]!!.title)
        assertNull(names["a"]!!.flag)
        assertEquals("کلادفلر ۱۲", names["c"]!!.title)
        assertEquals("کلادفلر ۳", names["d"]!!.title)
        assertEquals("هلند ۱", names["b"]!!.title)
    }

    @Test
    fun remarksWithCountryOrUnknownGeoKeepTheirName() {
        val names = GeoName.names(
            listOf(
                GeoName.Item("flag", "\uD83C\uDDE9\uD83C\uDDEA 665 - DE", "FR"),
                GeoName.Item("code", "NL-12 vless", "FR"),
                GeoName.Item("unresolved", "@chan", null),
                GeoName.Item("noFaName", "@chan", "ZZ"),
            )
        )
        assertTrue(names.isEmpty())
        assertTrue(GeoName.needsGeo("@ghand_sheken"))
        assertFalse(GeoName.needsGeo("\uD83C\uDDE9\uD83C\uDDEA 665"))
    }

    @Test
    fun ipLiteralsAndRanges() {
        assertEquals(4, ip("104.16.1.2").size)
        assertEquals(16, ip("[2606:4700::1]").size)
        assertNull(GeoName.parseIpLiteral("example.com"))
        assertNull(GeoName.parseIpLiteral("1.2.3"))
        assertNull(GeoName.parseIpLiteral("1.2.3.256"))
        assertTrue(GeoName.isCloudflare(ip("104.16.1.2")))
        assertTrue(GeoName.isCloudflare(ip("172.67.10.10")))
        assertTrue(GeoName.isCloudflare(ip("2606:4700:3030::1")))
        assertFalse(GeoName.isCloudflare(ip("8.8.8.8")))
        assertFalse(GeoName.isPublic(ip("10.10.34.35")))
        assertFalse(GeoName.isPublic(ip("192.168.1.1")))
        assertTrue(GeoName.isPublic(ip("5.6.7.8")))
        assertEquals(GeoName.CLOUDFLARE, GeoName.classify(ip("104.17.0.1"), "US"))
        assertEquals("DE", GeoName.classify(ip("5.6.7.8"), "de"))
        assertEquals(GeoName.CLOUDFLARE, GeoName.classify(ip("5.6.7.8"), "cloudflare"))
        assertNull(GeoName.classify(ip("10.10.34.35"), "IR"))
        assertNull(GeoName.classify(ip("5.6.7.8"), null))
    }

    // --- a tiny geoip.dat (protobuf GeoIPList) ---
    private fun varint(o: ByteArrayOutputStream, v: Long) {
        var x = v
        while (x and 0x7F.inv().toLong() != 0L) {
            o.write(((x and 0x7F) or 0x80).toInt()); x = x ushr 7
        }
        o.write(x.toInt())
    }

    private fun lenField(o: ByteArrayOutputStream, field: Int, bytes: ByteArray) {
        varint(o, ((field shl 3) or 2).toLong()); varint(o, bytes.size.toLong()); o.write(bytes)
    }

    private fun entry(code: String, vararg cidrs: String, inverse: Boolean = false): ByteArray {
        val e = ByteArrayOutputStream()
        lenField(e, 1, code.toByteArray())
        cidrs.forEach { c ->
            val m = ByteArrayOutputStream()
            lenField(m, 1, ip(c.substringBefore('/')))
            varint(m, 0x10); varint(m, c.substringAfter('/').toLong())
            lenField(e, 2, m.toByteArray())
        }
        if (inverse) { varint(e, 0x18); varint(e, 1) }
        return e.toByteArray()
    }

    private fun dat(vararg entries: ByteArray): ByteBuffer {
        val o = ByteArrayOutputStream()
        entries.forEach { lenField(o, 1, it) }
        return ByteBuffer.wrap(o.toByteArray())
    }

    @Test
    fun geoipScanFindsCountriesAndPrefersCloudflare() {
        val buf = dat(
            entry("DE", "5.6.0.0/16", "2a01:4f8::/32"),
            entry("US", "104.16.0.0/12", "8.8.8.0/24"),
            entry("CLOUDFLARE", "104.16.0.0/13"),
            entry("PRIVATE", "10.0.0.0/8"),
            entry("NL", "9.9.9.0/24", inverse = true),
        )
        val ips = listOf(ip("5.6.7.8"), ip("104.17.1.1"), ip("8.8.8.8"), ip("10.1.1.1"), ip("2a01:4f8:1::1"), ip("1.1.1.1"), ip("9.9.9.9"))
        val found = GeoIpScan.lookup(buf, ips)
        assertEquals("DE", found[0])
        assertEquals("CLOUDFLARE", found[1])
        assertEquals("US", found[2])
        assertNull(found[3]) // non-country tags are ignored
        assertEquals("DE", found[4])
        assertNull(found[5])
        assertNull(found[6]) // inverse entries are ignored
    }

    @Test
    fun cardStatsFromLastTest() {
        val s = SubCardStats.of(listOf(120L, -1L, 0L, 62L, 300L))
        assertEquals(5, s.total)
        assertEquals(3, s.ready)
        assertEquals(62L, s.bestMs)
        val untested = SubCardStats.of(listOf(0L, 0L, -1L))
        assertEquals(0, untested.ready)
        assertNull(untested.bestMs)
        assertEquals(SubCardStats.Stats(0, 0, null), SubCardStats.of(emptyList()))
        // best ping is the same server as the «بهترین» tile badge
        val delays = mapOf("a" to 120L, "b" to 62L, "c" to -1L)
        val best = ServerName.fastest(delays.entries.toList(), { it.value }, { it.key })
        assertEquals(delays[best], SubCardStats.of(delays.values.toList()).bestMs)
    }

    @Test
    fun paletteByOrder() {
        assertEquals(0, SubCardStats.paletteIndex(0, 6))
        assertEquals(5, SubCardStats.paletteIndex(5, 6))
        assertEquals(1, SubCardStats.paletteIndex(7, 6))
        assertEquals(0, SubCardStats.paletteIndex(3, 0))
    }

    @Test
    fun numberInRemarks() {
        assertEquals("12", ServerName.numberIn("@ghand_sheken 12"))
        assertNull(ServerName.numberIn("@ghand_sheken"))
        assertEquals("665", ServerName.numberIn("\uD83C\uDDE9\uD83C\uDDEA 665 - DE"))
    }
}
