package com.v2ray.ang.handler

import com.v2ray.ang.AppConfig
import com.v2ray.ang.core.CoreConfigManager
import com.v2ray.ang.dto.V2rayConfig
import com.v2ray.ang.dto.entities.RulesetItem
import com.v2ray.ang.util.JsonUtil
import com.v2ray.ang.vm.SUB_AUTO_UPDATE_ON_SAVE
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/** My VPN 1.0.2 (changes #29-#49) pure-logic tests. */
class MyVpn102Test {

    private fun userRules(): ArrayList<V2rayConfig.RoutingBean.RulesBean> = arrayListOf(
        V2rayConfig.RoutingBean.RulesBean(port = "443", network = "udp", outboundTag = AppConfig.TAG_BLOCKED),
        V2rayConfig.RoutingBean.RulesBean(ip = listOf("geoip:private"), outboundTag = AppConfig.TAG_DIRECT),
    )

    /** Config built the way CoreConfigManager does: user rules (with Iran-direct first when on), then AdBlock. */
    private fun build(iranDirect: Boolean, adBlock: Boolean = true): V2rayConfig {
        val stored = listOf(
            RulesetItem(id = "u1", port = "443", network = "udp", outboundTag = AppConfig.TAG_BLOCKED),
            RulesetItem(id = "u2", ip = listOf("geoip:private"), outboundTag = AppConfig.TAG_DIRECT),
        )
        val c = V2rayConfig(
            log = V2rayConfig.LogBean(),
            inbounds = arrayListOf(V2rayConfig.InboundBean(tag = "socks", port = 10808, protocol = "socks")),
            outbounds = arrayListOf(V2rayConfig.OutboundBean(tag = AppConfig.TAG_PROXY, protocol = "vless")),
            routing = V2rayConfig.RoutingBean(domainStrategy = "AsIs", rules = arrayListOf()),
        )
        IranDirect.withRules(stored, iranDirect)!!.forEach { item ->
            CoreConfigManager.buildUserRule(item) { emptyList() }?.let { c.routing.rules.add(it) }
        }
        AdBlock.apply(c, enabled = adBlock, datAvailable = true, vpnMode = false, useHevTun = true)
        return c
    }

    // ---------- #45: ad-block first, before Aparat allow-list and Iran-direct ----------

    @Test
    fun adBlockRulesComeBeforeAparatAllowAndIranDirect() {
        val rules = build(iranDirect = true).routing.rules
        val firstBlock = rules.indexOfFirst { it.outboundTag == AppConfig.TAG_BLOCKED && it.domain?.contains("domain:sabaidea.cloud") == true }
        val listBlock = rules.indexOfFirst { it.domain?.contains("ext:${AdBlock.DAT_NAME}:category-ads-ir") == true }
        val aparatAllow = rules.indexOfFirst { it.domain?.contains("domain:aparat.com") == true }
        val iranDomains = rules.indexOfFirst { it.domain?.contains("geosite:category-ir") == true }
        val iranIps = rules.indexOfFirst { it.ip?.contains("geoip:ir") == true }
        val user = rules.indexOfFirst { it.port == "443" }
        assertTrue(listOf(firstBlock, listBlock, aparatAllow, iranDomains, iranIps, user).all { it >= 0 })
        assertTrue(firstBlock < listBlock)
        assertTrue(listBlock < aparatAllow)
        assertTrue(aparatAllow < iranDomains)
        assertTrue(iranDomains < iranIps)
        assertTrue(iranIps < user)
        assertEquals(AppConfig.TAG_DIRECT, rules[iranDomains].outboundTag)
        assertEquals(AppConfig.TAG_DIRECT, rules[iranIps].outboundTag)
    }

    @Test
    fun aparatAdHostsAreForceBlocked() {
        listOf("ads.cdn.asset.aparat.com", "ads.asset.aparat.com", "dsp.aparat.com", "sabavision.com", "sabaidea.cloud", "ads.saba-e.com")
            .forEach { assertTrue(it in AdBlock.FORCE_BLOCK_DOMAINS, it) }
        // Aparat itself (and its video / static CDNs) still allowed
        listOf("aparat.com", "www.aparat.com", "static.cdn.asset.aparat.com", "live.cdn.asset.aparat.com", "static.cdn.asset.aparat.cloud")
            .forEach { assertTrue(AdBlock.isAllowed(it), it) }
        listOf("sabaidea.cloud", "sentry.sabaidea.cloud", "plus.sabavision.com", "ads.asset.aparat.com")
            .forEach { assertFalse(AdBlock.isAllowed(it), it) }
    }

    @Test
    fun adBlockDnsHostsMapAparatAdHostsToLoopback() {
        val c = build(iranDirect = false).also { it.dns = V2rayConfig.DnsBean(servers = arrayListOf(), hosts = mutableMapOf()) }
        AdBlock.apply(c, enabled = true, datAvailable = true, vpnMode = true, useHevTun = true)
        val hosts = c.dns!!.hosts!!
        AdBlock.FORCE_BLOCK_DOMAINS.forEach { assertEquals(AppConfig.LOOPBACK, hosts["domain:$it"]) }
        assertEquals(AppConfig.LOOPBACK, hosts["ext:${AdBlock.DAT_NAME}:category-ads-all"])
    }

    @Test
    fun allDomainRulesUsePrefixesXrayUnderstands() {
        val rules = build(iranDirect = true).routing.rules
        rules.flatMap { it.domain.orEmpty() }.forEach {
            assertTrue(it.startsWith("domain:") || it.startsWith("ext:") || it.startsWith("geosite:"), it)
        }
    }

    // ---------- #44 / #47: Iran-direct ----------

    @Test
    fun iranDirectDefaultOffLeavesRoutingUnchanged() {
        val stored = listOf(RulesetItem(id = "a", outboundTag = "proxy", port = "0-65535"))
        assertEquals(stored, IranDirect.withRules(stored, enabled = false))
        assertNull(IranDirect.withRules(null, enabled = false))
        assertEquals(build(iranDirect = false, adBlock = false).routing.rules.size, 2)
        assertEquals("myvpn_iran_direct_enabled", IranDirect.PREF_ENABLED)
    }

    @Test
    fun iranDirectOnPrependsPresetRulesOnce() {
        val stored = listOf(RulesetItem(id = "a", outboundTag = "proxy", port = "0-65535"))
        val on = IranDirect.withRules(stored, enabled = true)!!
        assertEquals(3, on.size)
        assertEquals(IranDirect.RULE_ID_DOMAIN, on[0].id)
        assertEquals(IranDirect.RULE_ID_IP, on[1].id)
        assertEquals("a", on[2].id)
        // applying twice never duplicates
        assertEquals(3, IranDirect.withRules(on, enabled = true)!!.size)
        assertEquals(listOf("domain:ir", "geosite:category-ir"), on[0].domain)
        assertEquals(listOf("geoip:ir"), on[1].ip)
        assertTrue(on[0].appliesToAllApps && on[1].appliesToAllApps)
    }

    @Test
    fun iranDirectRulesMatchBuiltInIranPreset() {
        val f = listOf(File("src/main/assets/custom_routing_white_iran"), File("app/src/main/assets/custom_routing_white_iran")).firstOrNull { it.exists() }
            ?: return
        val preset = JsonUtil.fromJsonSafe(f.readText(), Array<RulesetItem>::class.java)!!.toList()
        assertTrue(preset.any { it.outboundTag == AppConfig.TAG_DIRECT && it.domain == IranDirect.DOMAINS })
        assertTrue(preset.any { it.outboundTag == AppConfig.TAG_DIRECT && it.ip == IranDirect.IPS })
    }

    // ---------- #39 ----------

    @Test
    fun subscriptionsAlwaysSavedWithAutoUpdate() {
        assertTrue(SUB_AUTO_UPDATE_ON_SAVE)
    }

    // ---------- #40 / #49 ----------

    @Test
    fun newServersArePinnedFirstNewestFirst() {
        val now = 10_000_000L
        val marks = NewServers.parse(setOf("g7|${now - 1000}", "g9|${now - 10}", "old|${now - NewServers.KEEP_MS - 1}", "broken", "x|nan"), now)
        assertEquals(setOf("g7", "g9"), marks.keys)
        val items = listOf("g1", "g2", "g7", "g3", "g9")
        assertEquals(listOf("g9", "g7", "g1", "g2", "g3"), NewServers.pinFirst(items, marks) { it })
        assertEquals(items, NewServers.pinFirst(items, emptyMap()) { it })
    }

    @Test
    fun newServersAddedIsTheDifference() {
        assertEquals(listOf("c", "d"), NewServers.added(listOf("a", "b"), listOf("a", "c", "b", "d")))
        assertTrue(NewServers.added(listOf("a"), listOf("a")).isEmpty())
    }

    // ---------- #32 ----------

    @Test
    fun notificationSpeedIsReadable() {
        val line = NotifySpeed.line(1258291, 317440)
        assertTrue(line.contains("↓ ۱٫۲ MB/s"), line)
        assertTrue(line.contains("↑ ۳۱۰ KB/s"), line)
        val zero = NotifySpeed.line(0, 0)
        assertTrue(zero.contains("↓ ۰ B/s"), zero)
        assertFalse(zero.contains("٫۰ B/s"), zero) // no more «·/· B/s»
        assertTrue(line.startsWith("\u2066") && line.endsWith("\u2069"))
    }

    // ---------- #43 ----------

    @Test
    fun widgetStateTexts() {
        val on = WidgetState.of(true, "آلمان ۵۷")
        assertTrue(on.connected); assertEquals("متصل", on.statusFa); assertEquals("آلمان ۵۷", on.detail)
        val off = WidgetState.of(false, " ")
        assertFalse(off.connected); assertEquals("قطع", off.statusFa); assertNull(off.detail)
        assertEquals(5_000L, WidgetState.chronometerBase(since = 1_000L, now = 61_000L, elapsedRealtime = 65_000L))
        assertEquals(65_000L, WidgetState.chronometerBase(since = 90_000L, now = 61_000L, elapsedRealtime = 65_000L))
    }

    // ---------- #33 / #34 / #36 / #41 / #46 ----------

    @Test
    fun textFitShrinksUntilItFits() {
        assertEquals(13.5f, TextFit.nextSize(14f, 9f, overflows = true))
        assertNull(TextFit.nextSize(14f, 9f, overflows = false))
        assertNull(TextFit.nextSize(9f, 9f, overflows = true))
        assertTrue(TextFit.chipWeight("آزمایش تاخیر") > TextFit.chipWeight("منتخب‌ها"))
    }

    @Test
    fun coachTipsOneAtATime() {
        assertEquals(listOf(CoachSteps.Step.BOLT, CoachSteps.Step.POWER), CoachSteps.steps(hasBolt = true, hasPower = true))
        assertEquals(listOf(CoachSteps.Step.POWER), CoachSteps.steps(hasBolt = false, hasPower = true))
    }

    @Test
    fun glowFrameHasOneBrightSpotAtPhase() {
        val stops = GlowFrame.stops(0.25f)
        assertEquals(GlowFrame.STOPS + 1, stops.size)
        assertEquals(0f, stops.first().first); assertEquals(1f, stops.last().first)
        val brightest = stops.maxByOrNull { it.second }!!
        assertEquals(0.25f, brightest.first, 0.05f)
        assertEquals(1f, brightest.second, 0.001f)
        assertTrue(stops.all { it.second in 0f..1f })
    }

    @Test
    fun decorativeAnimationsPauseInBatterySaver() {
        assertTrue(DecorAnimations.allowed(batterySaverOn = false))
        assertFalse(DecorAnimations.allowed(batterySaverOn = true))
    }

    // ---------- real-core config for work/adtest102 (Iran-direct on and off) ----------

    @Test
    fun writeRealCoreTestConfigs() {
        val dat = listOf(File("src/main/assets/myvpn-adblock.dat"), File("app/src/main/assets/myvpn-adblock.dat")).firstOrNull { it.exists() }
            ?: return
        val assets = dat.parentFile
        val outDir = File(assets.parentFile.parentFile.parentFile, "build/myvpn-adblock-test-102").apply { mkdirs() }
        val template = JsonUtil.fromJson(File(assets, "v2ray_config_with_tun.json").readText(), V2rayConfig::class.java)!!
        val stored = JsonUtil.fromJsonSafe(File(assets, "custom_routing_white").readText(), Array<RulesetItem>::class.java)!!.toList()
        for (iran in listOf(false, true)) {
            val c = JsonUtil.fromJson(JsonUtil.toJson(template), V2rayConfig::class.java)!!
            c.inbounds.removeAll { it.tag == "tun" }
            c.inbounds.forEach { it.listen = "127.0.0.1" }
            c.routing.rules.clear()
            IranDirect.withRules(stored, iran)!!.forEach { item ->
                val rule = CoreConfigManager.buildUserRule(item) { emptyList() } ?: return@forEach
                rule.ip = rule.ip?.map {
                    when (it) {
                        AppConfig.GEOIP_CN -> "ext:${AppConfig.GEOIP_ONLY_CN_PRIVATE_DAT}:cn"
                        AppConfig.GEOIP_PRIVATE -> "ext:${AppConfig.GEOIP_ONLY_CN_PRIVATE_DAT}:private"
                        else -> it
                    }
                }
                c.routing.rules.add(rule)
            }
            c.dns = V2rayConfig.DnsBean(servers = arrayListOf<Any>("1.1.1.1"), hosts = mutableMapOf())
            AdBlock.apply(c, enabled = true, datAvailable = true, vpnMode = true, useHevTun = true)
            // the VPN-server outbound goes straight out in the sandbox test
            c.outbounds.removeAll { it.tag == AppConfig.TAG_PROXY }
            c.outbounds.add(0, V2rayConfig.OutboundBean(tag = AppConfig.TAG_PROXY, protocol = "freedom"))
            File(outDir, if (iran) "config_iran_on.json" else "config_iran_off.json").writeText(JsonUtil.toJsonPretty(c) ?: JsonUtil.toJson(c))
        }
        File(outDir, AdBlock.DAT_NAME).writeBytes(AdBlock.filterAllowed(dat.readBytes()))
        val data = AdBlock.filterAllowed(dat.readBytes())
        File(outDir, "domains.txt").writeText(AdBlock.TAGS.flatMap { GeoSiteSubset.domains(data, it) }.map { it.lowercase() }.toSortedSet().joinToString("\n"))
        assertTrue(File(outDir, "config_iran_on.json").length() > 0)
    }
}
