package com.v2ray.ang.handler

import com.v2ray.ang.dto.entities.SubscriptionItem
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MyVpnFeaturesTest {

    @Test
    fun jsDelivrMapsRefsHeadsUrl() {
        assertEquals(
            "https://cdn.jsdelivr.net/gh/4n0nymou3/multi-proxy-config-fetcher@main/configs/proxy_configs.txt",
            SubscriptionMirror.jsDelivrUrl("https://raw.githubusercontent.com/4n0nymou3/multi-proxy-config-fetcher/refs/heads/main/configs/proxy_configs.txt")
        )
        assertEquals(
            "https://cdn.jsdelivr.net/gh/hiddify/hiddify-app@main/test.configs/mahsa",
            SubscriptionMirror.jsDelivrUrl("https://raw.githubusercontent.com/hiddify/hiddify-app/refs/heads/main/test.configs/mahsa")
        )
    }

    @Test
    fun jsDelivrMapsPlainBranchUrlAndIgnoresOthers() {
        assertEquals(
            "https://cdn.jsdelivr.net/gh/a/b@dev/x/y.txt",
            SubscriptionMirror.jsDelivrUrl("https://raw.githubusercontent.com/a/b/dev/x/y.txt")
        )
        assertNull(SubscriptionMirror.jsDelivrUrl("https://example.com/a/b/c/d"))
        assertNull(SubscriptionMirror.jsDelivrUrl("https://raw.githubusercontent.com/a/b/refs"))
    }

    @Test
    fun nestedSubscriptionUrlDetection() {
        val index = "#profile-title: Mahsa\n\nhttps://x/1.txt\nhttps://x/2.txt\n"
        assertEquals(listOf("https://x/1.txt", "https://x/2.txt"), SubscriptionMirror.nestedSubscriptionUrls(index))
        assertTrue(SubscriptionMirror.nestedSubscriptionUrls("vless://abc@h:443#n\nhttps://x/1").isEmpty())
        assertTrue(SubscriptionMirror.nestedSubscriptionUrls("//comment\nss://abc").isEmpty())
    }

    @Test
    fun pickFastestIgnoresFailedUntestedAndExcluded() {
        val delays = mapOf("a" to 300L, "b" to -1L, "c" to 0L, "d" to 120L, "e" to 90L)
        assertEquals("e", ServerAutoSelect.pickFastest(delays))
        assertEquals("d", ServerAutoSelect.pickFastest(delays, exclude = setOf("e")))
        assertEquals(listOf("e", "d", "a"), ServerAutoSelect.rankWorking(delays))
        assertNull(ServerAutoSelect.pickFastest(mapOf("b" to -1L, "c" to 0L)))
    }

    @Test
    fun errorReportTrimKeepsLast50() {
        var text = ""
        for (i in 1..60) text = ErrorReport.trim(text, "entry $i")
        val entries = text.split(ErrorReport.SEPARATOR)
        assertEquals(ErrorReport.MAX_ENTRIES, entries.size)
        assertEquals("entry 11", entries.first())
        assertEquals("entry 60", entries.last())
    }

    @Test
    fun errorReportTrimCapsSize() {
        var text = ""
        val big = "x".repeat(30 * 1024)
        for (i in 1..20) text = ErrorReport.trim(text, "$i:$big")
        assertTrue(text.toByteArray().size <= ErrorReport.MAX_BYTES)
        assertTrue(text.endsWith(big))
    }

    @Test
    fun subscriptionDefaultsAreAutoUpdateEvery3h() {
        val item = SubscriptionItem()
        assertTrue(item.autoUpdate)
        assertEquals(180L, item.updateInterval)
    }
}
