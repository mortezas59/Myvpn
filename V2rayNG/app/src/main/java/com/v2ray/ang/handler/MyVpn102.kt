package com.v2ray.ang.handler

import android.content.Context
import com.v2ray.ang.AppConfig
import com.v2ray.ang.dto.UrlContentRequest
import com.v2ray.ang.dto.entities.RulesetItem
import com.v2ray.ang.util.HttpUtil
import com.v2ray.ang.util.LogUtil
import com.v2ray.ang.util.Utils
import java.io.File

/**
 * My VPN 1.0.2 (#44 / #47): «سایت‌های ایرانی مستقیم».
 *
 * OFF by default. When ON, the "Bypass Iran" rules of the built-in Iran preset
 * (assets/custom_routing_white_iran: domain:ir + geosite:category-ir and geoip:ir -> direct) are put in
 * front of the user's own routing rules for the running config only; the saved rule list is never
 * changed. The ad blocker inserts its rules in front of these afterwards, so ads stay blocked (#45).
 */
object IranDirect {
    const val PREF_ENABLED = "myvpn_iran_direct_enabled"
    const val PREF_LAST_UPDATE = "myvpn_iran_direct_last_update"

    const val RULE_ID_DOMAIN = "myvpn-iran-direct-domain"
    const val RULE_ID_IP = "myvpn-iran-direct-ip"

    /** Same values as the "Bypass Iran" entries of custom_routing_white_iran. */
    val DOMAINS = listOf("domain:ir", "geosite:category-ir")
    val IPS = listOf("geoip:ir")

    fun isEnabled(): Boolean = try {
        MmkvManager.decodeSettingsBool(PREF_ENABLED, false)
    } catch (_: Exception) {
        false
    }

    /** Pure: the two direct rules. */
    fun rules(): List<RulesetItem> = listOf(
        RulesetItem(id = RULE_ID_DOMAIN, remarks = "My VPN: Iranian sites direct", domain = DOMAINS, outboundTag = AppConfig.TAG_DIRECT),
        RulesetItem(id = RULE_ID_IP, remarks = "My VPN: Iranian IPs direct", ip = IPS, outboundTag = AppConfig.TAG_DIRECT),
    )

    /**
     * Pure: the rule list the running config is built from. When [enabled] the Iran rules come first
     * (before every user rule); otherwise the stored list is returned unchanged.
     */
    fun withRules(stored: List<RulesetItem>?, enabled: Boolean): MutableList<RulesetItem>? {
        if (!enabled) return stored?.toMutableList()
        val rest = stored.orEmpty().filter { it.id != RULE_ID_DOMAIN && it.id != RULE_ID_IP }
        return (rules() + rest).toMutableList()
    }

    /** Routing rules for the config builder (stored rules + Iran-direct when on). */
    fun routingRulesets(): MutableList<RulesetItem>? = withRules(MmkvManager.decodeRoutingRulesets(), isEnabled())

    /** Time of the rule lists shown in the card footer («آماده • <date>»). */
    fun listsTime(context: Context): Long {
        val t = try {
            MmkvManager.decodeSettingsLong(PREF_LAST_UPDATE, 0L)
        } catch (_: Exception) {
            0L
        }
        if (t > 0L) return t
        return try {
            val f = File(Utils.userAssetPath(context), AppConfig.GEOSITE_DAT)
            if (f.exists()) f.lastModified() else 0L
        } catch (_: Exception) {
            0L
        }
    }

    /** Pure: a downloaded geosite file is usable only if it still holds the Iranian list. */
    fun geositeUsable(data: ByteArray): Boolean =
        data.size > 100_000 && GeoSiteSubset.countDomains(data, "category-ir") > 0

    /**
     * «به‌روزرسانی»: downloads geosite.dat + geoip.dat from the same source as «فایل‌های جغرافیایی»
     * (through the VPN when connected, else directly) and replaces them only if they are valid.
     */
    fun updateLists(context: Context): Boolean {
        val source = MmkvManager.decodeSettingsString(AppConfig.PREF_GEO_FILES_SOURCES) ?: AppConfig.GEO_FILES_SOURCES.first()
        val base = String.format(AppConfig.GITHUB_DOWNLOAD_URL, source)
        val dir = File(Utils.userAssetPath(context))
        var ok = 0
        for (name in listOf(AppConfig.GEOSITE_DAT, AppConfig.GEOIP_DAT)) {
            val tmp = File(dir, "$name.myvpn_tmp")
            var done = false
            for (viaProxy in listOf(true, false)) {
                try {
                    tmp.delete()
                    val req = if (viaProxy) UrlContentRequest(
                        url = "$base/$name", timeout = 60000,
                        httpPort = SettingsManager.getHttpPort(),
                        proxyUsername = SettingsManager.getSocksUsername(),
                        proxyPassword = SettingsManager.getSocksPassword()
                    ) else UrlContentRequest(url = "$base/$name", timeout = 60000)
                    if (HttpUtil.downloadToFile(req, tmp) != HttpUtil.DownloadResult.Success) continue
                    val valid = if (name == AppConfig.GEOSITE_DAT) geositeUsable(tmp.readBytes()) else tmp.length() > 100_000
                    if (!valid) continue
                    val target = File(dir, name)
                    if (!tmp.renameTo(target)) {
                        tmp.copyTo(target, overwrite = true)
                    }
                    done = true
                    break
                } catch (e: Exception) {
                    LogUtil.e(AppConfig.TAG, "IranDirect: update $name failed", e)
                } finally {
                    tmp.delete()
                }
            }
            if (done) ok++
        }
        if (ok == 2) {
            MmkvManager.encodeSettings(PREF_LAST_UPDATE, System.currentTimeMillis())
            return true
        }
        return false
    }
}

/** My VPN 1.0.2 (#32): readable notification speed text, e.g. «↓ ۱٫۲ MB/s  ↑ ۳۱۰ KB/s». */
object NotifySpeed {
    private const val LRI = '\u2066'
    private const val PDI = '\u2069'

    /** Pure: one direction, isolated left-to-right so the arrow, digits and unit never get mixed up. */
    fun one(arrow: String, bytesPerSecond: Long): String = "$LRI$arrow ${ServerName.speed(bytesPerSecond)}$PDI"

    /** Pure: the whole line. */
    fun line(down: Long, up: Long): String = one("↓", down) + "   " + one("↑", up)
}

/**
 * My VPN 1.0.2 (#40 / #49): servers just imported from the clipboard. They are shown first in their
 * list with a «جدید» badge for [KEEP_MS], before the «سریع‌ترین‌ها اول» order.
 */
object NewServers {
    const val PREF_KEY = "myvpn_new_servers"
    const val KEEP_MS = 24L * 60 * 60 * 1000

    /** Pure: "guid|time" entries -> guid -> time, dropping old or broken entries. */
    fun parse(entries: Set<String>?, now: Long): Map<String, Long> =
        entries.orEmpty().mapNotNull { e ->
            val i = e.lastIndexOf('|')
            if (i <= 0) return@mapNotNull null
            val t = e.substring(i + 1).toLongOrNull() ?: return@mapNotNull null
            if (now - t > KEEP_MS || t > now + 60_000) null else e.substring(0, i) to t
        }.toMap()

    /** Pure: newly added guids = after - before (in the order of [after]). */
    fun added(before: Collection<String>, after: List<String>): List<String> {
        val b = before.toHashSet()
        return after.filter { it !in b }
    }

    /** Pure: puts the new guids first (newest import first), the rest keep their order. */
    fun <T> pinFirst(items: List<T>, newGuids: Map<String, Long>, guid: (T) -> String): List<T> {
        if (newGuids.isEmpty()) return items
        val (fresh, rest) = items.partition { guid(it) in newGuids }
        return fresh.sortedByDescending { newGuids[guid(it)] ?: 0L } + rest
    }

    fun current(now: Long = System.currentTimeMillis()): Map<String, Long> = try {
        parse(MmkvManager.decodeSettingsStringSet(PREF_KEY), now)
    } catch (_: Exception) {
        emptyMap()
    }

    fun mark(guids: List<String>, now: Long = System.currentTimeMillis()) {
        if (guids.isEmpty()) return
        try {
            val keep = current(now).filterKeys { it !in guids }.map { "${it.key}|${it.value}" }
            MmkvManager.encodeSettings(PREF_KEY, (keep + guids.map { "$it|$now" }).toMutableSet())
        } catch (_: Exception) {
        }
    }
}

/** My VPN 1.0.2 (#43): what the home-screen widget shows. */
object WidgetState {
    data class View(val connected: Boolean, val statusFa: String, val detail: String?)

    /** Pure: status line + «server • timer» line (the timer itself is a live Chronometer). */
    fun of(connected: Boolean, serverTitle: String?): View =
        View(connected, if (connected) "متصل" else "قطع", serverTitle?.takeIf { it.isNotBlank() })

    /** Pure: Chronometer base (elapsedRealtime clock) for a connection that started at [since] (wall clock). */
    fun chronometerBase(since: Long, now: Long, elapsedRealtime: Long): Long =
        elapsedRealtime - (now - since).coerceAtLeast(0L)
}

/** My VPN 1.0.2 (#46): decorative animations pause in battery saver. */
object DecorAnimations {
    /** Pure. */
    fun allowed(batterySaverOn: Boolean): Boolean = !batterySaverOn
}

/** My VPN 1.0.2 (#33 / #34): shrink-to-fit step for labels that must never be cut. */
object TextFit {
    const val STEP = 0.5f

    /** Pure: next smaller font size while the text overflows, or null when it fits / reached [min]. */
    fun nextSize(current: Float, min: Float, overflows: Boolean): Float? =
        if (overflows && current - STEP >= min) current - STEP else null

    /** Pure: share of the chip row for a label (icon room + label length), so long labels get more width. */
    fun chipWeight(label: String): Float = 7f + label.length
}

/** My VPN 1.0.2 (#36): the first-launch tips, one at a time (smart button first, then power). */
object CoachSteps {
    enum class Step { BOLT, POWER }

    /** Pure. */
    fun steps(hasBolt: Boolean, hasPower: Boolean): List<Step> =
        listOfNotNull(Step.BOLT.takeIf { hasBolt }, Step.POWER.takeIf { hasPower })
}

/** My VPN 1.0.2 (#41): where the running light of the connected frame is. */
object GlowFrame {
    private const val SPOT = 0.16f
    const val STOPS = 24

    private fun circular(a: Float, b: Float): Float {
        val d = kotlin.math.abs(a - b) % 1f
        return minOf(d, 1f - d)
    }

    /** Pure: sweep-gradient stops (fraction, brightness 0..1): a bright spot at [phase], a softer one opposite. */
    fun stops(phase: Float): List<Pair<Float, Float>> = (0..STOPS).map { i ->
        val f = i.toFloat() / STOPS
        val main = (1f - circular(f, phase) / SPOT).coerceIn(0f, 1f)
        val second = 0.45f * (1f - circular(f, phase + 0.5f) / SPOT).coerceIn(0f, 1f)
        f to maxOf(main, second)
    }
}
