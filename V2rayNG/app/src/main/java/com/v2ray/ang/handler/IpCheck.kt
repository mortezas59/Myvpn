package com.v2ray.ang.handler

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.v2ray.ang.dto.UrlContentRequest
import com.v2ray.ang.util.HttpUtil
import java.util.Locale

/**
 * My VPN: exit-IP and leak test.
 *
 * - Exit IP: requested through the app's local proxy port (what apps see through the VPN).
 * - Real IP: requested directly (this app itself is always outside the VPN tunnel).
 * - DNS: a resolver-echo service queried through the proxy shows which DNS resolver is used.
 */
object IpCheck {

    data class IpInfo(
        val ip: String,
        val countryCode: String = "",
        val country: String = "",
        val city: String = "",
        val isp: String = "",
        val latencyMs: Long = 0L,
    )

    data class DnsInfo(val resolverIp: String, val geo: String)

    enum class Leak { NONE, LEAK, UNKNOWN }

    data class Result(
        val exit: IpInfo?,
        val real: IpInfo?,
        val dns: DnsInfo?,
        val ipLeak: Leak,
        val dnsLeak: Leak,
    )

    private val IP_URLS = listOf("https://ipwho.is/", "http://ip-api.com/json/?fields=status,country,countryCode,city,isp,query")
    private const val DNS_URL = "http://edns.ip-api.com/json"

    private fun fetch(url: String, viaProxy: Boolean, timeout: Int = 10000): String? = try {
        val req = if (viaProxy) UrlContentRequest(
            url = url, timeout = timeout,
            httpPort = SettingsManager.getHttpPort(),
            proxyUsername = SettingsManager.getSocksUsername(),
            proxyPassword = SettingsManager.getSocksPassword()
        ) else UrlContentRequest(url = url, timeout = timeout)
        HttpUtil.getUrlContent(req)
    } catch (_: Exception) {
        null
    }

    /** Pure: parses ipwho.is or ip-api.com JSON. */
    fun parseIpJson(json: String?, latencyMs: Long = 0L): IpInfo? {
        if (json.isNullOrBlank()) return null
        val o: JsonObject = try {
            JsonParser.parseString(json).asJsonObject
        } catch (_: Exception) {
            return null
        }
        fun s(obj: JsonObject?, k: String) = obj?.get(k)?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
        val ip = s(o, "ip").ifEmpty { s(o, "query") }
        if (ip.isEmpty()) return null
        if (o.has("success") && o.get("success").asBoolean.not()) return null
        val conn = o.get("connection")?.takeIf { it.isJsonObject }?.asJsonObject
        return IpInfo(
            ip = ip,
            countryCode = s(o, "country_code").ifEmpty { s(o, "countryCode") }.uppercase(),
            country = s(o, "country"),
            city = s(o, "city"),
            isp = s(conn, "isp").ifEmpty { s(conn, "org") }.ifEmpty { s(o, "isp") },
            latencyMs = latencyMs,
        )
    }

    /** Pure: parses edns.ip-api.com JSON. */
    fun parseDnsJson(json: String?): DnsInfo? {
        if (json.isNullOrBlank()) return null
        return try {
            val dns = JsonParser.parseString(json).asJsonObject.getAsJsonObject("dns") ?: return null
            DnsInfo(dns.get("ip")?.asString.orEmpty(), dns.get("geo")?.asString.orEmpty())
        } catch (_: Exception) {
            null
        }
    }

    /** Pure. */
    fun ipLeak(exit: IpInfo?, real: IpInfo?): Leak = when {
        exit == null || real == null -> Leak.UNKNOWN
        exit.ip == real.ip -> Leak.LEAK
        else -> Leak.NONE
    }

    /**
     * Pure: a DNS leak means the resolver is in the user's real country / network while the exit is elsewhere.
     * The resolver "geo" text looks like "Germany - Hetzner Online GmbH".
     */
    fun dnsLeak(dns: DnsInfo?, exit: IpInfo?, real: IpInfo?): Leak {
        if (dns == null || real == null) return Leak.UNKNOWN
        if (dns.resolverIp.isNotEmpty() && dns.resolverIp == real.ip) return Leak.LEAK
        val realCountry = real.country.trim()
        val exitCountry = exit?.country?.trim().orEmpty()
        if (realCountry.isEmpty()) return Leak.UNKNOWN
        val geo = dns.geo.lowercase()
        val inRealCountry = geo.startsWith(realCountry.lowercase())
        return if (inRealCountry && !realCountry.equals(exitCountry, ignoreCase = true)) Leak.LEAK else Leak.NONE
    }

    fun exitInfo(): IpInfo? {
        for (url in IP_URLS) {
            val t0 = System.currentTimeMillis()
            val info = parseIpJson(fetch(url, viaProxy = true), 0L)
            if (info != null) return info.copy(latencyMs = System.currentTimeMillis() - t0)
        }
        return null
    }

    fun realInfo(): IpInfo? {
        for (url in IP_URLS) {
            parseIpJson(fetch(url, viaProxy = false))?.let { return it }
        }
        return null
    }

    fun dnsInfo(): DnsInfo? = parseDnsJson(fetch(DNS_URL, viaProxy = true))

    /** Runs the full test (blocking; call from a background dispatcher). */
    fun runFull(connected: Boolean): Result {
        val real = realInfo()
        if (!connected) return Result(null, real, null, Leak.UNKNOWN, Leak.UNKNOWN)
        val exit = exitInfo()
        val dns = dnsInfo()
        return Result(exit, real, dns, ipLeak(exit, real), dnsLeak(dns, exit, real))
    }

    /** Country name in Persian when Android knows it, else the English name from the service. */
    fun countryName(info: IpInfo): String {
        if (info.countryCode.length == 2) {
            val name = Locale("", info.countryCode).getDisplayCountry(Locale("fa"))
            if (name.isNotBlank() && !name.equals(info.countryCode, ignoreCase = true)) return name
        }
        return info.country
    }

    /** Pure: flag emoji for a 2-letter country code. */
    fun flag(countryCode: String): String {
        if (countryCode.length != 2 || !countryCode.all { it in 'A'..'Z' || it in 'a'..'z' }) return ""
        val cc = countryCode.uppercase()
        return String(Character.toChars(0x1F1E6 + (cc[0] - 'A'))) + String(Character.toChars(0x1F1E6 + (cc[1] - 'A')))
    }
}
