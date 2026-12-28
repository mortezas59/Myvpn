package com.v2ray.ang.handler

import com.v2ray.ang.AppConfig
import com.v2ray.ang.dto.V2rayConfig
import com.v2ray.ang.util.JsonUtil
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/**
 * My VPN 1.0.1 (#21): writes the routing produced by the app's own [AdBlock.apply] (plus the
 * filtered rule file exactly as the app installs it) into build/myvpn-adblock-test/, so a real
 * xray core can be run against it outside the app (socks inbound -> freedom instead of a VPN server).
 */
class AdBlockRealConfigTest {

    @Test
    fun writeRealCoreTestConfig() {
        val dat = listOf(File("src/main/assets/myvpn-adblock.dat"), File("app/src/main/assets/myvpn-adblock.dat")).firstOrNull { it.exists() }
            ?: return
        val outDir = File(dat.parentFile.parentFile.parentFile.parentFile, "build/myvpn-adblock-test").apply { mkdirs() }

        val c = V2rayConfig(
            log = V2rayConfig.LogBean(loglevel = "warning"),
            inbounds = arrayListOf(
                V2rayConfig.InboundBean(
                    tag = "socks", port = 10808, protocol = "socks", listen = "127.0.0.1",
                    settings = V2rayConfig.InboundBean.InSettingsBean(auth = "noauth", udp = true)
                )
            ),
            outbounds = arrayListOf(
                // the VPN server outbound of the app; in this test it goes straight out
                V2rayConfig.OutboundBean(tag = AppConfig.TAG_PROXY, protocol = "freedom"),
            ),
            routing = V2rayConfig.RoutingBean(domainStrategy = "AsIs", rules = arrayListOf()),
        )
        AdBlock.apply(c, enabled = true, datAvailable = true, vpnMode = false, useHevTun = true)
        File(outDir, "config.json").writeText(JsonUtil.toJsonPretty(c) ?: JsonUtil.toJson(c))
        File(outDir, AdBlock.DAT_NAME).writeBytes(AdBlock.filterAllowed(dat.readBytes()))
        // the domain list (for the d3ward coverage check)
        val data = AdBlock.filterAllowed(dat.readBytes())
        val all = AdBlock.TAGS.flatMap { GeoSiteSubset.domains(data, it) }.map { it.lowercase() }.toSortedSet()
        File(outDir, "domains.txt").writeText(all.joinToString("\n"))
        assertTrue(c.routing.rules.isNotEmpty())
    }
}
