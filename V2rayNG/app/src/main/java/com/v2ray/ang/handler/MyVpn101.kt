package com.v2ray.ang.handler

import com.v2ray.ang.AppConfig
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Small key/value view of the settings store so the 1.0.1 migrations can be unit-tested. */
interface SettingsStore {
    fun getBool(key: String, default: Boolean): Boolean
    fun putBool(key: String, value: Boolean)
    fun getString(key: String): String?
    fun putString(key: String, value: String)
}

/** The real settings store (MMKV "SETTING"). */
object MmkvSettingsStore : SettingsStore {
    override fun getBool(key: String, default: Boolean) = MmkvManager.decodeSettingsBool(key, default)
    override fun putBool(key: String, value: Boolean) {
        MmkvManager.encodeSettings(key, value)
    }

    override fun getString(key: String): String? = MmkvManager.decodeSettingsString(key)
    override fun putString(key: String, value: String) {
        MmkvManager.encodeSettings(key, value)
    }
}

/**
 * My VPN 1.0.1: one-time settings migration (#1 Aparat / DNS, #2 auto test, #15 light theme).
 * Runs once per install (fresh install or upgrade from <= 1.0.0); later user choices are kept.
 */
object MyVpn101 {
    const val MIGRATION_KEY = "myvpn_migration_101"

    /** Iran-friendly domestic DNS (Shecan), replaces the Chinese AliDNS 223.5.5.5 default. */
    const val DOMESTIC_DNS_DEFAULT = AppConfig.DNS_DIRECT
    const val OLD_DOMESTIC_DNS = "223.5.5.5"

    const val UI_LIGHT = "1"
    const val UI_DARK = "2"

    /** Pure: the domestic DNS after the migration (the old Chinese default is replaced, a custom value kept). */
    fun migratedDomesticDns(current: String?): String {
        val c = current?.trim().orEmpty()
        if (c.isEmpty()) return DOMESTIC_DNS_DEFAULT
        val parts = c.split(',').map { it.trim() }.filter { it.isNotEmpty() }
        val chinese = setOf(OLD_DOMESTIC_DNS, "223.6.6.6", "2400:3200::1", "2400:3200:baba::1")
        return if (parts.isNotEmpty() && parts.all { it in chinese }) DOMESTIC_DNS_DEFAULT else c
    }

    /** @return true when the migration ran now (false when it already ran before). */
    fun migrate(store: SettingsStore): Boolean {
        if (store.getBool(MIGRATION_KEY, false)) return false
        // #1 Aparat: local DNS OFF by default, Iran-friendly domestic DNS
        store.putBool(AppConfig.PREF_LOCAL_DNS_ENABLED, false)
        store.putString(AppConfig.PREF_DOMESTIC_DNS, migratedDomesticDns(store.getString(AppConfig.PREF_DOMESTIC_DNS)))
        // #2 auto test after subscription update ON
        store.putBool(AppConfig.PREF_AUTO_TEST_AFTER_UPDATE_SUBSCRIPTION, true)
        // #15 the app starts in the light (sky) theme
        store.putString(AppConfig.PREF_UI_MODE_NIGHT, UI_LIGHT)
        store.putBool(MIGRATION_KEY, true)
        return true
    }

    fun migrate(): Boolean = try {
        migrate(MmkvSettingsStore)
    } catch (_: Exception) {
        false
    }

    /** Pure: theme mode stored after a tap on the header sun/moon switch. */
    fun toggledUiMode(current: String?): String = if (isDark(current)) UI_LIGHT else UI_DARK

    /** Pure: only "2" is the dark neon theme; anything else (missing, "0", "1") is light. */
    fun isDark(mode: String?): Boolean = mode == UI_DARK
}

/** #14: built-in subscriptions get Persian gem names (matched by URL, only while the user kept the old name). */
object SubBrand {
    const val URL_ALMAS = "https://raw.githubusercontent.com/4n0nymou3/multi-proxy-config-fetcher/refs/heads/main/configs/proxy_configs.txt"
    const val URL_YAGHOOT = "https://raw.githubusercontent.com/hiddify/hiddify-app/refs/heads/main/test.configs/mahsa"
    const val NAME_ALMAS = "الماس"
    const val NAME_YAGHOOT = "یاقوت"
    const val OLD_ALMAS = "MORTAZA_AZAD"
    const val OLD_YAGHOOT = "MORTEZA_AZAD"
    const val RENAME_KEY = "myvpn_sub_rename_101"

    enum class Gem { DIAMOND, RUBY }

    private data class Rule(val url: String, val oldName: String, val newName: String)

    private val RULES = listOf(
        Rule(URL_ALMAS, OLD_ALMAS, NAME_ALMAS),
        Rule(URL_YAGHOOT, OLD_YAGHOOT, NAME_YAGHOOT),
    )

    /** Pure: new remarks for a subscription, or null when it must stay as it is. */
    fun renamed(url: String?, remarks: String?): String? {
        val u = url?.trim() ?: return null
        val r = remarks?.trim() ?: return null
        return RULES.firstOrNull { it.url == u && r == it.oldName }?.newName
    }

    /** Pure: gem icon of a subscription (by URL, or by its Persian name). */
    fun gemOf(url: String?, remarks: String?): Gem? {
        val u = url?.trim().orEmpty()
        val r = remarks?.trim().orEmpty()
        return when {
            u == URL_ALMAS || r == NAME_ALMAS -> Gem.DIAMOND
            u == URL_YAGHOOT || r == NAME_YAGHOOT -> Gem.RUBY
            else -> null
        }
    }

    /** Pure: old names inside report texts written by 1.0.0 are shown with the new names. */
    fun displayText(text: String): String =
        text.replace(OLD_ALMAS, NAME_ALMAS).replace(OLD_YAGHOOT, NAME_YAGHOOT)

    /** One-time rename of existing installs' subscriptions. */
    fun migrate() {
        try {
            if (MmkvManager.decodeSettingsBool(RENAME_KEY, false)) return
            MmkvManager.decodeSubscriptions().forEach { sub ->
                val name = renamed(sub.subscription.url, sub.subscription.remarks) ?: return@forEach
                MmkvManager.encodeSubscription(sub.guid, sub.subscription.copy(remarks = name))
            }
            MmkvManager.encodeSettings(RENAME_KEY, true)
        } catch (_: Exception) {
        }
    }
}

/** #2: fast background test after a subscription update. */
object BackgroundTest {
    /** Only the first servers are tested in the background (the list is already sorted by the last test). */
    const val LIMIT = 100

    /** The test stops early once this many good servers were found. */
    const val ENOUGH_GOOD = 12

    const val GOOD_MS = 1500L

    fun select(guids: List<String>, limit: Int = LIMIT): List<String> = guids.take(limit)

    fun isGood(delayMillis: Long): Boolean = delayMillis in 1..GOOD_MS

    fun shouldStop(goodCount: Int): Boolean = goodCount >= ENOUGH_GOOD
}

/** #6: never start a connection without internet. */
object ConnectGuard {
    /** Pure: true when a connect attempt must be refused (only when starting, never when stopping). */
    fun blockConnect(isRunning: Boolean, hasInternet: Boolean): Boolean = !isRunning && !hasInternet

    /**
     * Pure: does the active network look usable? [hasInternetCap] = NET_CAPABILITY_INTERNET,
     * [isVpnTransport] = the network is a VPN (our own tunnel left over counts as no real network).
     */
    fun networkUsable(hasNetwork: Boolean, hasInternetCap: Boolean, isVpnTransport: Boolean, hasUnderlying: Boolean): Boolean =
        hasNetwork && hasInternetCap && (!isVpnTransport || hasUnderlying)

    fun hasInternet(context: android.content.Context): Boolean = try {
        val cm = context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        val all = cm.allNetworks
        var ok = false
        var underlying = false
        all.forEach { n ->
            val c = cm.getNetworkCapabilities(n) ?: return@forEach
            if (c.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                !c.hasTransport(android.net.NetworkCapabilities.TRANSPORT_VPN)
            ) underlying = true
        }
        val active = cm.activeNetwork
        val caps = active?.let { cm.getNetworkCapabilities(it) }
        ok = networkUsable(
            hasNetwork = active != null || underlying,
            hasInternetCap = caps?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) ?: underlying,
            isVpnTransport = caps?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_VPN) == true,
            hasUnderlying = underlying
        )
        ok
    } catch (_: Exception) {
        true // never block on an unexpected error
    }
}

/** #20: blocked-domain count of the ad-block rule file. */
object AdBlockStats {
    data class Count(val total: Int, val listsPresent: Int, val listsTotal: Int, val perList: Map<String, Int>)

    /** Pure: counts the domains of every blocker list in a geosite subset file. */
    fun count(data: ByteArray?, tags: List<String> = AdBlock.TAGS): Count {
        if (data == null || data.isEmpty()) return Count(0, 0, tags.size, emptyMap())
        val per = LinkedHashMap<String, Int>()
        tags.forEach { tag ->
            per[tag] = try {
                GeoSiteSubset.countDomains(data, tag)
            } catch (_: Exception) {
                0
            }
        }
        return Count(per.values.sum(), per.values.count { it > 0 }, tags.size, per)
    }
}

/** #25: settings-only backup (MMKV "SETTING" store only, no servers or subscriptions). */
object SettingsBackup {
    const val MMKV_ID = "SETTING"
    const val PREF_LAST_FULL = "myvpn_last_backup_full"
    const val PREF_LAST_SETTINGS = "myvpn_last_backup_settings"
    const val PREF_AUTO_WEEKLY = "myvpn_auto_backup_weekly"
    const val AUTO_KEEP = 3
    const val AUTO_PREFIX = "MyVPN-auto-"

    /** Pure: is [name] one of the files of the settings store? (MMKV writes "ID" and "ID.crc") */
    fun isSettingsFile(name: String): Boolean = name == MMKV_ID || name == "$MMKV_ID.crc"

    /** Pure: names (from a backup folder) that belong in a settings-only backup. */
    fun settingsOnly(names: Collection<String>): List<String> = names.filter { isSettingsFile(it) }.sorted()

    /** Pure: a restore archive is a settings backup only when it has the store and nothing else. */
    fun isValidSettingsArchive(names: Collection<String>): Boolean =
        names.contains(MMKV_ID) && names.all { isSettingsFile(it) }

    fun fileName(time: Long = System.currentTimeMillis()): String =
        "myvpn-settings-" + SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(time)) + ".zip"

    fun autoFileName(time: Long = System.currentTimeMillis()): String =
        AUTO_PREFIX + SimpleDateFormat("yyyy-MM-dd-HH-mm", Locale.US).format(Date(time)) + ".zip"

    /** Pure: auto-backup files to delete so only the newest [keep] stay (names sort by date). */
    fun autoToDelete(names: Collection<String>, keep: Int = AUTO_KEEP): List<String> =
        names.filter { it.startsWith(AUTO_PREFIX) && it.endsWith(".zip") }.sortedDescending().drop(keep)
}

/** #7f / #7b: cleaner server names and ping colour classes. */
object ServerName {
    private val FA_COUNTRIES = mapOf(
        "DE" to "آلمان", "NL" to "هلند", "GB" to "انگلیس", "UK" to "انگلیس", "US" to "آمریکا", "FR" to "فرانسه",
        "FI" to "فنلاند", "SE" to "سوئد", "TR" to "ترکیه", "CA" to "کانادا", "JP" to "ژاپن", "SG" to "سنگاپور",
        "IR" to "ایران", "AE" to "امارات", "RU" to "روسیه", "PL" to "لهستان", "IT" to "ایتالیا", "ES" to "اسپانیا",
        "CH" to "سوئیس", "AT" to "اتریش", "BE" to "بلژیک", "NO" to "نروژ", "DK" to "دانمارک", "IE" to "ایرلند",
        "HK" to "هنگ‌کنگ", "KR" to "کره جنوبی", "IN" to "هند", "AU" to "استرالیا", "BR" to "برزیل", "CZ" to "چک",
        "RO" to "رومانی", "BG" to "بلغارستان", "UA" to "اوکراین", "AM" to "ارمنستان", "GE" to "گرجستان",
        "LT" to "لیتوانی", "LV" to "لتونی", "EE" to "استونی", "HU" to "مجارستان", "PT" to "پرتغال", "GR" to "یونان",
        "CY" to "قبرس", "IL" to "اسرائیل", "SA" to "عربستان", "QA" to "قطر", "BH" to "بحرین", "KZ" to "قزاقستان",
        "TW" to "تایوان", "CN" to "چین", "VN" to "ویتنام", "TH" to "تایلند", "MY" to "مالزی", "ID" to "اندونزی",
        "MX" to "مکزیک", "AR" to "آرژانتین", "ZA" to "آفریقای جنوبی", "LU" to "لوکزامبورگ", "MD" to "مولداوی",
        "RS" to "صربستان", "SK" to "اسلواکی", "SI" to "اسلوونی", "HR" to "کرواسی", "IS" to "ایسلند",
        "AZ" to "آذربایجان", "OM" to "عمان", "KW" to "کویت", "PK" to "پاکستان", "AF" to "افغانستان", "IQ" to "عراق",
        "CL" to "شیلی", "CO" to "کلمبیا", "PH" to "فیلیپین", "NZ" to "نیوزیلند",
    )

    fun countryFa(code: String?): String? = code?.uppercase()?.let { FA_COUNTRIES[it] }

    /** Pure: Persian digits ("57" -> "۵۷"). */
    fun faDigits(s: String): String = buildString(s.length) {
        s.forEach { c -> append(if (c in '0'..'9') ('۰' + (c - '0')) else c) }
    }

    private val NUMBER = Regex("(?<![\\p{L}\\d])(\\d{1,5})(?![\\p{L}\\d])")
    private val CODE = Regex("(?<![A-Za-z])([A-Z]{2})(?![A-Za-z])")

    /** Country code of a server: its flag emoji, else a two-letter code token in the remarks. */
    fun countryCode(remarks: String): String? {
        ServerFlag.countryCode(ServerFlag.flagOf(remarks))?.let { return it }
        return CODE.findAll(ServerFlag.stripFlags(remarks)).map { it.groupValues[1] }.firstOrNull { FA_COUNTRIES.containsKey(it) }
    }

    /** Pure: «آلمان ۵۷» from "🇩🇪 57 - DE - VLESS"; the remarks without flags when no country is known. */
    fun display(remarks: String): String {
        val stripped = ServerFlag.stripFlags(remarks).ifBlank { remarks }
        val country = countryFa(countryCode(remarks)) ?: return stripped
        val number = NUMBER.find(stripped)?.groupValues?.get(1)
        return if (number != null) "$country ${faDigits(number)}" else country
    }

    /** Pure (#70): the server number in the remarks ("@chan 12" -> "12"), or null. */
    fun numberIn(remarks: String): String? =
        NUMBER.find(ServerFlag.stripFlags(remarks).ifBlank { remarks })?.groupValues?.get(1)

    /** Text the search box matches: original remarks + the Persian country name + protocol. */
    fun searchText(remarks: String, protocol: String): String =
        listOfNotNull(remarks, countryFa(countryCode(remarks)), countryCode(remarks), protocol).joinToString(" ")

    enum class Speed { UNTESTED, FAILED, FAST, MEDIUM, SLOW }

    /** Pure: #7b ping colour class: <200 green, 200-500 yellow, >500 orange. */
    fun speedOf(delayMillis: Long): Speed = when {
        delayMillis == 0L -> Speed.UNTESTED
        delayMillis < 0L -> Speed.FAILED
        delayMillis < 200L -> Speed.FAST
        delayMillis <= 500L -> Speed.MEDIUM
        else -> Speed.SLOW
    }

    /** #11b: a manually chosen, connected server is "slow" above this ping. */
    const val SLOW_SWITCH_MS = 500L

    fun shouldSuggestFastest(isRunning: Boolean, busy: Boolean, pingMillis: Long): Boolean =
        isRunning && !busy && pingMillis > SLOW_SWITCH_MS

    /** Pure: guid of the fastest tested server in a list (for the "⚡ بهترین" badge), or null. */
    fun <T> fastest(items: List<T>, delay: (T) -> Long, id: (T) -> String): String? =
        items.filter { delay(it) > 0L }.minByOrNull { delay(it) }?.let(id)

    /** Pure: "۰۰:۱۲:۳۴" connection timer. */
    fun timer(elapsedMillis: Long): String {
        val s = (elapsedMillis.coerceAtLeast(0L) / 1000L)
        return faDigits(String.format(Locale.US, "%02d:%02d:%02d", s / 3600, (s / 60) % 60, s % 60))
    }

    /** Pure: "۲٫۴ MB/s" style speed. */
    fun speed(bytesPerSecond: Long): String {
        val b = bytesPerSecond.coerceAtLeast(0L).toDouble()
        val txt = when {
            b >= 1024 * 1024 -> String.format(Locale.US, "%.1f MB/s", b / (1024 * 1024))
            b >= 1024 -> String.format(Locale.US, "%.0f KB/s", b / 1024)
            else -> String.format(Locale.US, "%.0f B/s", b)
        }
        return faDigits(txt).replace('.', '٫')
    }
}
