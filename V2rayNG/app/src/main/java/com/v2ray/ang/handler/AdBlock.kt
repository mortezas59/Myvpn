package com.v2ray.ang.handler

import android.content.Context
import com.v2ray.ang.AppConfig
import com.v2ray.ang.dto.UrlContentRequest
import com.v2ray.ang.dto.V2rayConfig
import com.v2ray.ang.util.HttpUtil
import com.v2ray.ang.util.LogUtil
import com.v2ray.ang.util.Utils
import java.io.File

/**
 * My VPN: ad & tracker blocker.
 *
 * OFF by default. When ON it only adds routing / DNS configuration through the normal config builder:
 *  - a "block" routing rule for the ad/tracker/malware/phishing geosite lists (first rule),
 *  - the same lists mapped to 127.0.0.1 in the core DNS hosts,
 *  - port-53 traffic sent to the core DNS module (VPN mode) so ad domains resolve to nothing,
 *  - sniffing forced on (http, tls, quic) so apps that connect by IP are still matched by domain.
 * When OFF nothing is added and the config is exactly what it was before.
 */
object AdBlock {
    const val PREF_ENABLED = "myvpn_adblock_enabled"
    const val PREF_LAST_UPDATE = "myvpn_adblock_last_update"
    const val PREF_BUNDLED_VERSION = "myvpn_adblock_bundled_version"

    /** Bump when assets/myvpn-adblock.dat is replaced, so the newer bundled copy is installed. */
    const val BUNDLED_VERSION = 3
    const val DAT_NAME = "myvpn-adblock.dat"

    /** Bump when [ALLOW_DOMAINS] changes, so an already installed/downloaded rule file is re-filtered. */
    const val FILTER_VERSION = 2
    const val PREF_FILTER_VERSION = "myvpn_adblock_filter_version"

    /**
     * v3: sites that must keep working with the blocker on (Aparat and its owner Sabaidea / CDNs).
     * They are removed from the rule file and get a "direct" rule placed BEFORE the block rule.
     */
    val ALLOW_DOMAINS = listOf("aparat.com", "aparat.cloud", "aparatcdn.com", "sabaidea.com")

    /**
     * Ad hosts of Aparat / Saba Idea that stay blocked (placed before the allow rule).
     * 1.0.2: 1.0.1 allow-listed sabaidea.cloud (Saba Idea's ad/telemetry domain, listed as ads by
     * Iran-v2ray-rules and PersianBlocker) and missed ads.asset.aparat.com, so Aparat ads went direct.
     * Sources: Iran-v2ray-rules category-ads-all, PersianBlocker hosts / AdGuard IRN list.
     */
    val FORCE_BLOCK_DOMAINS = listOf(
        "ads.cdn.asset.aparat.com", "ads.asset.aparat.com", "dsp.aparat.com",
        "sabavision.com", "sabaidea.cloud", "ads.saba-e.com",
    )

    /** Pure: true if [domain] is an allowed site or one of its subdomains (and not a forced-block host). */
    fun isAllowed(domain: String): Boolean {
        val d = domain.trim().lowercase().removePrefix("full:").removePrefix("domain:").trimEnd('.')
        if (d.isEmpty()) return false
        if (FORCE_BLOCK_DOMAINS.any { d == it || d.endsWith(".$it") }) return false
        return ALLOW_DOMAINS.any { d == it || d.endsWith(".$it") }
    }

    /** geosite lists taken from Chocolate4U/Iran-v2ray-rules (includes Iranian ad networks). */
    val TAGS = listOf("category-ads-all", "category-ads", "category-ads-ir", "malware", "phishing", "cryptominers")

    val UPDATE_URLS = listOf(
        "https://github.com/Chocolate4U/Iran-v2ray-rules/releases/latest/download/geosite.dat",
        "https://cdn.jsdelivr.net/gh/Chocolate4U/Iran-v2ray-rules@release/geosite.dat"
    )
    const val UPDATE_INTERVAL_MS = 3L * 24 * 60 * 60 * 1000
    private const val MIN_ADS_DOMAINS = 1000

    val SNIFF_PROTOCOLS = listOf("http", "tls", "quic")

    fun isEnabled(): Boolean = MmkvManager.decodeSettingsBool(PREF_ENABLED, false)

    fun domainRules(): ArrayList<String> = ArrayList(TAGS.map { "ext:$DAT_NAME:$it" })

    fun datFile(context: Context): File = File(Utils.userAssetPath(context), DAT_NAME)

    /**
     * Pure (unit-testable): applies the blocker to a built config.
     * Does nothing when [enabled] is false or the rule file is missing (so the core never fails to start).
     */
    internal fun apply(
        config: V2rayConfig,
        enabled: Boolean,
        datAvailable: Boolean,
        vpnMode: Boolean,
        useHevTun: Boolean,
    ) {
        if (!enabled || !datAvailable) return

        // 1) sniffing on for every inbound that carries app traffic
        config.inbounds.forEach { inbound ->
            if (inbound.protocol == "socks" || inbound.protocol == "tun" || inbound.tag == "tun" || inbound.protocol == "http") {
                val sniff = inbound.sniffing
                if (sniff == null) {
                    inbound.sniffing = V2rayConfig.InboundBean.SniffingBean(
                        enabled = true,
                        destOverride = ArrayList(SNIFF_PROTOCOLS)
                    )
                } else {
                    sniff.enabled = true
                    SNIFF_PROTOCOLS.forEach { if (!sniff.destOverride.contains(it)) sniff.destOverride.add(it) }
                }
            }
        }

        // 2) rules first, so they win over every user rule and over Iran-direct. Order (1.0.2):
        //    a) Aparat / Saba Idea ad hosts -> block
        //    b) the ad/tracker lists -> block (allow-listed sites are already removed from the file)
        //    c) Aparat / Saba Idea (allow-list) -> direct
        config.routing.rules.addAll(0, ruleSet())
        if (config.outbounds.none { it.tag == AppConfig.TAG_BLOCKED }) {
            config.outbounds.add(
                V2rayConfig.OutboundBean(tag = AppConfig.TAG_BLOCKED, protocol = "blackhole")
            )
        }
        if (config.outbounds.none { it.tag == AppConfig.TAG_DIRECT }) {
            config.outbounds.add(
                V2rayConfig.OutboundBean(tag = AppConfig.TAG_DIRECT, protocol = "freedom")
            )
        }

        // 3) DNS: ad domains resolve to loopback
        config.dns?.let { dns ->
            val hosts = LinkedHashMap<String, Any>()
            domainRules().forEach { hosts[it] = AppConfig.LOOPBACK }
            FORCE_BLOCK_DOMAINS.forEach { hosts["domain:$it"] = AppConfig.LOOPBACK }
            dns.hosts?.let { hosts.putAll(it) }
            dns.hosts = hosts
        }

        // 4) VPN mode: send raw DNS (port 53) to the core DNS module so the hosts above apply
        if (vpnMode && config.dns != null) {
            val inboundTag = if (useHevTun) "socks" else "tun"
            val exists = config.routing.rules.any {
                it.outboundTag == "dns-out" && it.port == "53" && it.inboundTag?.contains(inboundTag) == true
            }
            if (!exists) {
                config.routing.rules.add(
                    0,
                    V2rayConfig.RoutingBean.RulesBean(
                        inboundTag = arrayListOf(inboundTag),
                        outboundTag = "dns-out",
                        port = "53",
                    )
                )
            }
            if (config.outbounds.none { it.protocol == "dns" && it.tag == "dns-out" }) {
                config.outbounds.add(
                    V2rayConfig.OutboundBean(protocol = "dns", tag = "dns-out", settings = null, streamSettings = null)
                )
            }
        }
    }

    /**
     * Pure: the blocker's routing rules in the order they must appear (before any user rule).
     * 1.0.2: every block rule comes before the Aparat allow (direct) rule.
     */
    fun ruleSet(): List<V2rayConfig.RoutingBean.RulesBean> = listOf(
        V2rayConfig.RoutingBean.RulesBean(
            domain = ArrayList(FORCE_BLOCK_DOMAINS.map { "domain:$it" }),
            outboundTag = AppConfig.TAG_BLOCKED
        ),
        V2rayConfig.RoutingBean.RulesBean(
            domain = domainRules(),
            outboundTag = AppConfig.TAG_BLOCKED
        ),
        V2rayConfig.RoutingBean.RulesBean(
            domain = ArrayList(ALLOW_DOMAINS.map { "domain:$it" }),
            outboundTag = AppConfig.TAG_DIRECT
        ),
    )

    /** Pure: removes the allow-listed sites from a geosite rule file (so DNS never maps them to 127.0.0.1). */
    fun filterAllowed(data: ByteArray): ByteArray = GeoSiteSubset.filterDomains(data) { isAllowed(it) }

    private fun writeAtomically(target: File, bytes: ByteArray) {
        val tmp = File(target.parentFile, "$DAT_NAME.tmp")
        tmp.writeBytes(bytes)
        if (!tmp.renameTo(target)) {
            tmp.copyTo(target, overwrite = true); tmp.delete()
        }
    }

    /** Copies the bundled rule file into the core asset folder when missing or older. */
    fun installBundled(context: Context) {
        try {
            val target = datFile(context)
            val installed = MmkvManager.decodeSettingsInt(PREF_BUNDLED_VERSION, 0)
            val downloadedNewer = MmkvManager.decodeSettingsLong(PREF_LAST_UPDATE, 0L) > 0L
            val filtered = MmkvManager.decodeSettingsInt(PREF_FILTER_VERSION, 0) >= FILTER_VERSION
            if (target.exists() && target.length() > 0 && (installed >= BUNDLED_VERSION || downloadedNewer)) {
                // v3: a file installed/downloaded by an older version may still block Aparat
                if (!filtered) {
                    writeAtomically(target, filterAllowed(target.readBytes()))
                    MmkvManager.encodeSettings(PREF_FILTER_VERSION, FILTER_VERSION)
                }
                return
            }
            val bytes = context.assets.open(DAT_NAME).use { it.readBytes() }
            writeAtomically(target, filterAllowed(bytes))
            MmkvManager.encodeSettings(PREF_BUNDLED_VERSION, BUNDLED_VERSION)
            MmkvManager.encodeSettings(PREF_FILTER_VERSION, FILTER_VERSION)
        } catch (e: Exception) {
            LogUtil.e(AppConfig.TAG, "AdBlock: bundled rules install failed", e)
        }
    }

    /** 1.0.1: blocked-domain count of the installed rule file (counted at runtime). */
    fun stats(context: Context): AdBlockStats.Count = try {
        val f = datFile(context)
        AdBlockStats.count(if (f.exists()) f.readBytes() else null)
    } catch (e: Exception) {
        AdBlockStats.count(null)
    }

    /** 1.0.1: time of the last list update (download), else when the bundled list was installed. */
    fun lastUpdateTime(context: Context): Long {
        val t = MmkvManager.decodeSettingsLong(PREF_LAST_UPDATE, 0L)
        if (t > 0L) return t
        return try {
            datFile(context).takeIf { it.exists() }?.lastModified() ?: 0L
        } catch (_: Exception) {
            0L
        }
    }

    fun isDue(now: Long = System.currentTimeMillis()): Boolean =
        now - MmkvManager.decodeSettingsLong(PREF_LAST_UPDATE, 0L) > UPDATE_INTERVAL_MS

    /**
     * Downloads the latest full geosite, keeps only the blocker lists and replaces the rule file.
     * Only runs while the blocker is on and the last update is older than [UPDATE_INTERVAL_MS].
     */
    fun updateIfDue(context: Context, force: Boolean = false, requireEnabled: Boolean = true): Boolean {
        // 1.0.1: the manual «به‌روزرسانی» button on the ad-block page works even while the blocker is off
        if (requireEnabled && !isEnabled()) return false
        if (!force && !isDue()) return false
        val tmpFull = File(context.cacheDir, "myvpn-geosite-full.tmp")
        try {
            for (url in UPDATE_URLS) {
                for (viaProxy in listOf(true, false)) {
                    val request = if (viaProxy) UrlContentRequest(
                        url = url, timeout = 60000,
                        httpPort = SettingsManager.getHttpPort(),
                        proxyUsername = SettingsManager.getSocksUsername(),
                        proxyPassword = SettingsManager.getSocksPassword()
                    ) else UrlContentRequest(url = url, timeout = 60000)
                    tmpFull.delete()
                    if (HttpUtil.downloadToFile(request, tmpFull) != HttpUtil.DownloadResult.Success) continue
                    val subset = try {
                        GeoSiteSubset.extract(tmpFull.readBytes(), TAGS)?.let { filterAllowed(it) }
                    } catch (e: Exception) {
                        null
                    } ?: continue
                    if (GeoSiteSubset.countDomains(subset, "category-ads-all") < MIN_ADS_DOMAINS) continue
                    writeAtomically(datFile(context), subset)
                    MmkvManager.encodeSettings(PREF_FILTER_VERSION, FILTER_VERSION)
                    MmkvManager.encodeSettings(PREF_LAST_UPDATE, System.currentTimeMillis())
                    EventLog.add(EventLog.Type.INFO, "فهرست مسدودسازی تبلیغات به‌روز شد", "")
                    return true
                }
            }
        } catch (e: Exception) {
            LogUtil.e(AppConfig.TAG, "AdBlock: update failed", e)
        } finally {
            tmpFull.delete()
        }
        return false
    }
}
