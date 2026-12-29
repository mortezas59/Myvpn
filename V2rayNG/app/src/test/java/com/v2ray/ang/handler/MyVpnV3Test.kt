package com.v2ray.ang.handler

import com.v2ray.ang.AppConfig
import com.v2ray.ang.dto.V2rayConfig
import com.v2ray.ang.ui.mobile.main.component.AgeUnit
import com.v2ray.ang.ui.mobile.main.component.ageOf
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.ByteArrayOutputStream
import java.io.File

/** My VPN 1.0.0 (v3) pure-function tests. */
class MyVpnV3Test {

    // ---------- 1. ad blocker allow-list (Aparat) ----------

    private fun config(): V2rayConfig = V2rayConfig(
        log = V2rayConfig.LogBean(),
        inbounds = arrayListOf(V2rayConfig.InboundBean(tag = "socks", port = 10808, protocol = "socks")),
        outbounds = arrayListOf(
            V2rayConfig.OutboundBean(tag = AppConfig.TAG_PROXY, protocol = "vless"),
        ),
        routing = V2rayConfig.RoutingBean(
            domainStrategy = "AsIs",
            rules = arrayListOf(
                V2rayConfig.RoutingBean.RulesBean(domain = listOf("geosite:ir"), outboundTag = AppConfig.TAG_DIRECT)
            )
        ),
    )

    // 1.0.2 (#30 / #45, assertion changed on the user's request): every block rule now comes BEFORE the
    // Aparat allow (direct) rule, and sabaidea.cloud (Saba Idea ad / telemetry domain) is blocked, not allowed.
    @Test
    fun adblockBlockRulesComeBeforeAllowRule() {
        val c = config()
        AdBlock.apply(c, enabled = true, datAvailable = true, vpnMode = false, useHevTun = true)
        val rules = c.routing.rules
        val forceBlock = rules.indexOfFirst { it.domain?.contains("domain:dsp.aparat.com") == true }
        val allow = rules.indexOfFirst { it.domain?.contains("domain:aparat.com") == true }
        val sabaidea = rules.indexOfFirst { it.domain?.contains("domain:sabaidea.cloud") == true }
        val block = rules.indexOfFirst { it.domain?.contains("ext:${AdBlock.DAT_NAME}:category-ads-all") == true }
        val user = rules.indexOfFirst { it.domain?.contains("geosite:ir") == true }
        assertTrue(forceBlock >= 0 && allow >= 0 && block >= 0)
        assertEquals(forceBlock, sabaidea)
        assertTrue(forceBlock < block, "Aparat ad hosts blocked first")
        assertTrue(block < allow, "ads lists before the Aparat allow-list")
        assertTrue(allow < user, "blocker rules before user rules")
        assertEquals(AppConfig.TAG_BLOCKED, rules[forceBlock].outboundTag)
        assertEquals(AppConfig.TAG_DIRECT, rules[allow].outboundTag)
        assertEquals(AppConfig.TAG_BLOCKED, rules[block].outboundTag)
        assertTrue(rules[forceBlock].domain!!.contains("domain:ads.cdn.asset.aparat.com"))
        assertTrue(rules[forceBlock].domain!!.contains("domain:ads.asset.aparat.com"))
        assertTrue(rules[forceBlock].domain!!.contains("domain:sabavision.com"))
        assertTrue(c.outbounds.any { it.tag == AppConfig.TAG_DIRECT && it.protocol == "freedom" })
        assertTrue(c.outbounds.any { it.tag == AppConfig.TAG_BLOCKED && it.protocol == "blackhole" })
    }

    @Test
    fun adblockOffLeavesConfigUntouched() {
        val c = config()
        AdBlock.apply(c, enabled = false, datAvailable = true, vpnMode = true, useHevTun = true)
        assertEquals(1, c.routing.rules.size)
        assertEquals(1, c.outbounds.size)
    }

    @Test
    fun adblockAllowListMatching() {
        assertTrue(AdBlock.isAllowed("aparat.com"))
        assertTrue(AdBlock.isAllowed("www.aparat.com"))
        assertTrue(AdBlock.isAllowed("static.cdn.asset.aparat.com"))
        // 1.0.2 (changed): sabaidea.cloud is an ad / telemetry domain and is no longer allowed
        assertFalse(AdBlock.isAllowed("sabaidea.cloud"))
        assertFalse(AdBlock.isAllowed("x.y.sabaidea.cloud"))
        assertFalse(AdBlock.isAllowed("ads.asset.aparat.com"))
        assertTrue(AdBlock.isAllowed("sabaidea.com"))
        assertFalse(AdBlock.isAllowed("ads.cdn.asset.aparat.com"))
        assertFalse(AdBlock.isAllowed("dsp.aparat.com"))
        assertFalse(AdBlock.isAllowed("a.dsp.aparat.com"))
        assertFalse(AdBlock.isAllowed("notaparat.com"))
        assertFalse(AdBlock.isAllowed("doubleclick.net"))
    }

    private fun varint(out: ByteArrayOutputStream, v0: Long) {
        var v = v0
        while (v and 0x7fL.inv() != 0L) { out.write(((v and 0x7f) or 0x80).toInt()); v = v ushr 7 }
        out.write(v.toInt())
    }

    private fun field(out: ByteArrayOutputStream, num: Int, bytes: ByteArray) {
        varint(out, (num.toLong() shl 3) or 2); varint(out, bytes.size.toLong()); out.write(bytes)
    }

    private fun domain(value: String): ByteArray = ByteArrayOutputStream().also {
        varint(it, (1L shl 3) or 0); varint(it, 2) // type = Domain
        field(it, 2, value.toByteArray())
    }.toByteArray()

    private fun site(code: String, vararg domains: String): ByteArray = ByteArrayOutputStream().also { o ->
        field(o, 1, code.toByteArray())
        domains.forEach { field(o, 2, domain(it)) }
    }.toByteArray()

    @Test
    fun geositeFilterRemovesAllowedDomainsOnly() {
        val list = ByteArrayOutputStream().also {
            field(it, 1, site("CATEGORY-ADS-ALL", "doubleclick.net", "sabaidea.cloud", "ads.cdn.asset.aparat.com", "dsp.aparat.com"))
            field(it, 1, site("MALWARE", "evil.example"))
        }.toByteArray()
        val filtered = AdBlock.filterAllowed(list)
        val ads = GeoSiteSubset.domains(filtered, "category-ads-all")
        // 1.0.2 (changed): sabaidea.cloud stays in the list (blocked)
        assertEquals(listOf("doubleclick.net", "sabaidea.cloud", "ads.cdn.asset.aparat.com", "dsp.aparat.com"), ads)
        assertEquals(listOf("evil.example"), GeoSiteSubset.domains(filtered, "malware"))
        assertEquals(listOf("CATEGORY-ADS-ALL", "MALWARE"), GeoSiteSubset.listCodes(filtered))
    }

    @Test
    fun bundledRuleFileNoLongerBlocksAparat() {
        val f = listOf(File("src/main/assets/myvpn-adblock.dat"), File("app/src/main/assets/myvpn-adblock.dat")).firstOrNull { it.exists() }
            ?: return
        val original = f.readBytes()
        val filtered = AdBlock.filterAllowed(original)
        val before = GeoSiteSubset.domains(original, "category-ads-all")
        val after = GeoSiteSubset.domains(filtered, "category-ads-all")
        assertTrue(before.contains("sabaidea.cloud"))
        assertFalse(after.any { AdBlock.isAllowed(it) })
        assertTrue(after.contains("ads.cdn.asset.aparat.com"))
        assertTrue(after.contains("dsp.aparat.com"))
        assertTrue(after.contains("sabaidea.cloud"))
        assertTrue(after.size > 1000)
        assertEquals(before.size - before.count { AdBlock.isAllowed(it) }, after.size)
    }

    // ---------- 2/3. smart connect ----------

    @Test
    fun smartPriorityPutsLastWorkingThenFavouritesThenRecent() {
        val all = listOf("a", "b", "c", "d", "e")
        val prio = SmartConnect.priority("c", listOf("b", "c", "x"), listOf("e", "b"), all)
        assertEquals(listOf("c", "b", "e"), prio)
        assertEquals(listOf(SmartConnect.Phase.FAVORITES, SmartConnect.Phase.ALL), SmartConnect.phases(prio, all))
        assertEquals(listOf("c", "b", "e"), SmartConnect.guidsFor(SmartConnect.Phase.FAVORITES, prio, all))
        assertEquals(listOf("a", "d"), SmartConnect.guidsFor(SmartConnect.Phase.ALL, prio, all))
    }

    @Test
    fun smartWithoutFavouritesTestsAll() {
        val all = listOf("a", "b")
        val prio = SmartConnect.priority(null, emptyList(), emptyList(), all)
        assertEquals(listOf(SmartConnect.Phase.ALL), SmartConnect.phases(prio, all))
        assertEquals(emptyList<SmartConnect.Phase>(), SmartConnect.phases(emptyList(), emptyList()))
    }

    @Test
    fun smartTestOrderReusesFreshResults() {
        val now = 10_000_000L
        val fresh = now - 5 * 60_000L
        val stale = now - 40 * 60_000L
        val cache = mapOf(
            "a" to SmartConnect.Cached(-1, fresh),   // failed recently -> skipped
            "b" to SmartConnect.Cached(900, fresh),  // worked recently -> first
            "c" to SmartConnect.Cached(300, fresh),  // worked recently, faster -> very first
            "d" to SmartConnect.Cached(-1, stale),   // old failure -> tested again
        )
        assertEquals(listOf("c", "b", "d", "e"), SmartConnect.testOrder(listOf("a", "b", "c", "d", "e"), cache, now))
        // everything failed recently -> still test everything
        assertEquals(listOf("a"), SmartConnect.testOrder(listOf("a"), cache, now))
    }

    @Test
    fun smartFirstGoodWinsThreshold() {
        assertTrue(SmartConnect.isGoodEnough(1))
        assertTrue(SmartConnect.isGoodEnough(1500))
        assertFalse(SmartConnect.isGoodEnough(1501))
        assertFalse(SmartConnect.isGoodEnough(0))
        assertFalse(SmartConnect.isGoodEnough(-1))
        assertFalse(SmartConnect.isFresh(SmartConnect.Cached(100, 0), 1000))
        assertEquals("b", SmartConnect.pick(listOf("a", "b"), mapOf("a" to 900L, "b" to 200L, "c" to 50L)))
    }

    @Test
    fun recentListIsCappedAndDeduplicated() {
        val l = RecentServers.pushed(listOf("x", "y", "z"), "y", max = 3)
        assertEquals(listOf("y", "x", "z"), l)
        assertEquals(listOf("n", "y", "x"), RecentServers.pushed(l, "n", max = 3))
    }

    // ---------- 4. subscription toggle ----------

    @Test
    fun disabledSubscriptionServersAreFilteredOut() {
        val servers = mapOf("default" to listOf("d1"), "s1" to listOf("a", "b"), "s2" to listOf("c"))
        val enabled = SubscriptionFilter.enabledServers(
            subsOrder = listOf("s1", "s2"),
            isEnabled = { it != "s1" },
            includeOrphanDefault = true,
            defaultId = "default",
            serversOf = { servers[it].orEmpty() }
        )
        assertEquals(listOf("d1", "c"), enabled)
        val all = SubscriptionFilter.enabledServers(listOf("s1", "s2"), { true }, false, "default") { servers[it].orEmpty() }
        assertEquals(listOf("a", "b", "c"), all)
    }

    @Test
    fun hiddenGroups() {
        val g = SubscriptionFilter.Group("x", enabled = false, serverCount = 5, isDefault = false, hasUrl = true)
        assertFalse(SubscriptionFilter.isVisibleOnMain(g))
        assertTrue(SubscriptionFilter.isVisibleOnMain(g.copy(enabled = true)))
        val def = SubscriptionFilter.Group("default", enabled = true, serverCount = 0, isDefault = true, hasUrl = false)
        assertTrue(SubscriptionFilter.isHiddenEmptyDefault(def))
        assertFalse(SubscriptionFilter.isVisibleOnMain(def))
        assertTrue(SubscriptionFilter.isVisibleOnMain(def.copy(serverCount = 2)))
    }

    // ---------- 11. auto delete guard + ping sort ----------

    @Test
    fun autoDeleteGuardSkipsWhenInternetDown() {
        assertFalse(AutoClean.shouldRemoveInvalid(listOf(-1L, -1L, -1L)))       // nothing passed
        assertFalse(AutoClean.shouldRemoveInvalid(List(9) { -1L } + 100L + List(5) { 0L })) // 10% passed
        assertTrue(AutoClean.shouldRemoveInvalid(List(8) { -1L } + listOf(100L, 200L)))     // 20% passed
        assertFalse(AutoClean.shouldRemoveInvalid(emptyList()))
        assertFalse(AutoClean.shouldRemoveInvalid(listOf(100L, 0L)))            // nothing failed
    }

    @Test
    fun invalidToRemoveUsesGuard() {
        val d = mapOf("a" to -1L, "b" to 120L, "c" to -1L, "d" to 0L)
        assertEquals(listOf("a", "c"), AutoClean.invalidToRemove(listOf("a", "b", "c", "d")) { d.getValue(it) })
        val down = mapOf("a" to -1L, "b" to -1L)
        assertEquals(emptyList<String>(), AutoClean.invalidToRemove(listOf("a", "b")) { down.getValue(it) })
    }

    @Test
    fun pingSortFastestFirstUntestedThenFailed() {
        val d = mapOf("a" to -1L, "b" to 300L, "c" to 0L, "d" to 100L, "e" to 300L, "f" to -1L)
        assertEquals(listOf("d", "b", "e", "c", "a", "f"), AutoClean.sortedByDelay(listOf("a", "b", "c", "d", "e", "f")) { d.getValue(it) })
    }

    // ---------- defaults ----------

    @Test
    fun v3DefaultsMatchTheSpec() {
        val d = MyVpnPrefs.V3_DEFAULTS_BOOL
        listOf(
            AppConfig.PREF_AUTO_REMOVE_INVALID_AFTER_TEST, AppConfig.PREF_AUTO_SORT_AFTER_TEST,
            AppConfig.PREF_IPV6_ENABLED, AppConfig.PREF_SPEED_ENABLED,
            AppConfig.PREF_CONFIRM_REMOVE, AppConfig.PREF_DOUBLE_COLUMN_DISPLAY,
            MyVpnPrefs.PREF_SHOW_PING, MyVpnPrefs.PREF_SHOW_SMART_BUTTON,
        ).forEach { assertEquals(true, d[it], it) }
        assertEquals(false, d[AppConfig.PREF_PREFER_IPV6])
        assertEquals(false, d[AppConfig.PREF_FAKE_DNS_ENABLED])
        // 1.0.1 (#1 Aparat fix): local DNS is now OFF by default
        assertEquals(false, d[AppConfig.PREF_LOCAL_DNS_ENABLED])
        // reset writes the same defaults
        d.forEach { (k, v) -> assertEquals(v, ResetDefaults.DEFAULTS_BOOL[k], k) }
        assertTrue(RecentServers.PREF_RECENT in ResetDefaults.PRESERVED_KEYS)
    }

    @Test
    fun subscriptionIntervalMigratesTo3h() {
        assertEquals(180L, MyVpnPrefs.migratedInterval(360L))
        assertEquals(720L, MyVpnPrefs.migratedInterval(720L))
        assertEquals(180L, MyVpnPrefs.SUB_UPDATE_INTERVAL_MIN)
    }

    // ---------- UI helpers ----------

    @Test
    fun flagsFromRemarks() {
        assertEquals("🇬🇧", ServerFlag.flagOf("🇬🇧 48 - GB - VLESS"))
        assertNull(ServerFlag.flagOf("plain"))
        assertEquals("48 - GB - VLESS", ServerFlag.stripFlags("🇬🇧 48 - GB - VLESS"))
        assertEquals("DE", ServerFlag.countryCode("🇩🇪"))
    }

    @Test
    fun ageBuckets() {
        val now = 100L * 24 * 3600_000L
        assertEquals(AgeUnit.NEVER to 0, ageOf(-1, now))
        assertEquals(AgeUnit.NOW to 0, ageOf(now - 10_000, now))
        assertEquals(AgeUnit.MINUTES to 5, ageOf(now - 5 * 60_000, now))
        assertEquals(AgeUnit.HOURS to 2, ageOf(now - 2 * 3600_000L - 60_000, now))
        assertEquals(AgeUnit.DAYS to 3, ageOf(now - 3 * 24 * 3600_000L, now))
    }

    @Test
    fun updateVersionCompare() {
        assertTrue(MyVpnUpdate.compareVersions("v1.0.1", "1.0.0") > 0)
        assertEquals(0, MyVpnUpdate.compareVersions("1.0.0", "1.0.0"))
        assertTrue(MyVpnUpdate.compareVersions("1.0.0", "1.2") < 0)
        assertEquals("https://api.github.com/repos/o/r/releases/latest", MyVpnUpdate.apiUrl("o/r"))
    }
}
