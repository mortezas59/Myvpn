package com.v2ray.ang.handler

import com.v2ray.ang.AppConfig
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.ByteArrayOutputStream
import java.io.File

/** My VPN 1.0.1 unit tests (migrations, guards, parsers). */
class MyVpn101Test {

    private class FakeStore(init: Map<String, Any> = emptyMap()) : SettingsStore {
        val map = HashMap<String, Any>(init)
        override fun getBool(key: String, default: Boolean) = map[key] as? Boolean ?: default
        override fun putBool(key: String, value: Boolean) {
            map[key] = value
        }

        override fun getString(key: String) = map[key] as? String
        override fun putString(key: String, value: String) {
            map[key] = value
        }
    }

    // ---------- #1 DNS / local DNS ----------

    @Test
    fun localDnsDefaultIsOff() {
        assertEquals(false, MyVpnPrefs.V3_DEFAULTS_BOOL[AppConfig.PREF_LOCAL_DNS_ENABLED])
        assertEquals(false, ResetDefaults.DEFAULTS_BOOL[AppConfig.PREF_LOCAL_DNS_ENABLED])
    }

    @Test
    fun domesticDnsIsNoLongerChinese() {
        assertFalse(AppConfig.DNS_DIRECT.contains("223.5.5.5"))
        assertEquals(AppConfig.DNS_DIRECT, MyVpn101.migratedDomesticDns("223.5.5.5"))
        assertEquals(AppConfig.DNS_DIRECT, MyVpn101.migratedDomesticDns(" 223.5.5.5 , 223.6.6.6 "))
        assertEquals(AppConfig.DNS_DIRECT, MyVpn101.migratedDomesticDns(null))
        assertEquals(AppConfig.DNS_DIRECT, MyVpn101.migratedDomesticDns(""))
        // a value the user chose is kept
        assertEquals("1.1.1.1", MyVpn101.migratedDomesticDns("1.1.1.1"))
        assertEquals("223.5.5.5,8.8.8.8", MyVpn101.migratedDomesticDns("223.5.5.5,8.8.8.8"))
        assertEquals(AppConfig.DNS_DIRECT, ResetDefaults.DEFAULTS_STRING[AppConfig.PREF_DOMESTIC_DNS])
    }

    @Test
    fun migrationTurnsLocalDnsOffForUpgradesAndRunsOnce() {
        // an install upgraded from 1.0.0: local DNS was ON, Chinese DNS, auto test off, dark theme
        val store = FakeStore(
            mapOf(
                AppConfig.PREF_LOCAL_DNS_ENABLED to true,
                AppConfig.PREF_DOMESTIC_DNS to "223.5.5.5",
                AppConfig.PREF_AUTO_TEST_AFTER_UPDATE_SUBSCRIPTION to false,
                AppConfig.PREF_UI_MODE_NIGHT to "2",
            )
        )
        assertTrue(MyVpn101.migrate(store))
        assertEquals(false, store.map[AppConfig.PREF_LOCAL_DNS_ENABLED])
        assertEquals(AppConfig.DNS_DIRECT, store.map[AppConfig.PREF_DOMESTIC_DNS])
        assertEquals(true, store.map[AppConfig.PREF_AUTO_TEST_AFTER_UPDATE_SUBSCRIPTION])
        assertEquals(true, store.map[MyVpn101.MIGRATION_KEY])

        // the user turns local DNS back on: a second start must not undo it
        store.putBool(AppConfig.PREF_LOCAL_DNS_ENABLED, true)
        store.putString(AppConfig.PREF_DOMESTIC_DNS, "10.0.0.1")
        assertFalse(MyVpn101.migrate(store))
        assertEquals(true, store.map[AppConfig.PREF_LOCAL_DNS_ENABLED])
        assertEquals("10.0.0.1", store.map[AppConfig.PREF_DOMESTIC_DNS])
    }

    @Test
    fun resetKeepsTheMigrationFromRunningAgain() {
        assertEquals(true, ResetDefaults.DEFAULTS_BOOL[MyVpn101.MIGRATION_KEY])
        assertEquals(true, ResetDefaults.DEFAULTS_BOOL[SubBrand.RENAME_KEY])
        assertEquals(true, ResetDefaults.DEFAULTS_BOOL[AppConfig.PREF_AUTO_TEST_AFTER_UPDATE_SUBSCRIPTION])
    }

    // ---------- #15 default theme ----------

    @Test
    fun freshInstallStartsLight() {
        val store = FakeStore()
        MyVpn101.migrate(store)
        assertEquals(MyVpn101.UI_LIGHT, store.map[AppConfig.PREF_UI_MODE_NIGHT])
        assertEquals("1", MyVpnPrefs.DEFAULT_UI_MODE)
        assertEquals("1", MyVpnPrefs.normalizeUiMode(null))
        assertEquals("1", MyVpnPrefs.normalizeUiMode("0"))
        assertEquals("2", MyVpnPrefs.normalizeUiMode("2"))
        assertFalse(MyVpn101.isDark(null))
        assertFalse(MyVpn101.isDark("0"))
        assertTrue(MyVpn101.isDark("2"))
    }

    @Test
    fun upgradeStartsLightOnceThenUserChoiceIsRemembered() {
        val store = FakeStore(mapOf(AppConfig.PREF_UI_MODE_NIGHT to "2"))
        MyVpn101.migrate(store)
        assertEquals("1", store.map[AppConfig.PREF_UI_MODE_NIGHT])
        // the user picks dark with the header switch
        store.putString(AppConfig.PREF_UI_MODE_NIGHT, MyVpn101.toggledUiMode("1"))
        assertEquals("2", store.map[AppConfig.PREF_UI_MODE_NIGHT])
        MyVpn101.migrate(store) // next launch
        assertEquals("2", store.map[AppConfig.PREF_UI_MODE_NIGHT])
        assertEquals("1", MyVpn101.toggledUiMode("2"))
    }

    @Test
    fun resetStartsLight() {
        assertEquals("1", ResetDefaults.DEFAULTS_STRING[AppConfig.PREF_UI_MODE_NIGHT])
    }

    // ---------- #14 subscription rename ----------

    @Test
    fun builtInSubscriptionsRenamedByUrlOnlyWhenNotRenamedByUser() {
        assertEquals("الماس", SubBrand.renamed(SubBrand.URL_ALMAS, "MORTAZA_AZAD"))
        assertEquals("یاقوت", SubBrand.renamed(SubBrand.URL_YAGHOOT, "MORTEZA_AZAD"))
        assertEquals("یاقوت", SubBrand.renamed(" ${SubBrand.URL_YAGHOOT} ", "MORTEZA_AZAD "))
        // renamed by the user -> kept
        assertNull(SubBrand.renamed(SubBrand.URL_ALMAS, "My servers"))
        // old name but a different URL -> not ours
        assertNull(SubBrand.renamed("https://example.com/sub", "MORTAZA_AZAD"))
        // names are not swapped between the two URLs
        assertNull(SubBrand.renamed(SubBrand.URL_ALMAS, "MORTEZA_AZAD"))
        assertNull(SubBrand.renamed(null, "MORTAZA_AZAD"))
    }

    @Test
    fun gemIconsAndReportNames() {
        assertEquals(SubBrand.Gem.DIAMOND, SubBrand.gemOf(SubBrand.URL_ALMAS, "x"))
        assertEquals(SubBrand.Gem.RUBY, SubBrand.gemOf(null, "یاقوت"))
        assertNull(SubBrand.gemOf("https://e.com", "other"))
        assertEquals("الماس: 12 سرور", SubBrand.displayText("MORTAZA_AZAD: 12 سرور"))
        assertEquals("یاقوت", SubBrand.displayText("MORTEZA_AZAD"))
    }

    // ---------- #6 no internet ----------

    @Test
    fun noInternetBlocksConnectButNeverDisconnect() {
        assertTrue(ConnectGuard.blockConnect(isRunning = false, hasInternet = false))
        assertFalse(ConnectGuard.blockConnect(isRunning = false, hasInternet = true))
        assertFalse(ConnectGuard.blockConnect(isRunning = true, hasInternet = false))
    }

    @Test
    fun networkUsableRules() {
        assertTrue(ConnectGuard.networkUsable(hasNetwork = true, hasInternetCap = true, isVpnTransport = false, hasUnderlying = true))
        assertFalse(ConnectGuard.networkUsable(hasNetwork = false, hasInternetCap = false, isVpnTransport = false, hasUnderlying = false))
        assertFalse(ConnectGuard.networkUsable(hasNetwork = true, hasInternetCap = false, isVpnTransport = false, hasUnderlying = false))
        // only a VPN interface left, no real network under it
        assertFalse(ConnectGuard.networkUsable(hasNetwork = true, hasInternetCap = true, isVpnTransport = true, hasUnderlying = false))
        assertTrue(ConnectGuard.networkUsable(hasNetwork = true, hasInternetCap = true, isVpnTransport = true, hasUnderlying = true))
    }

    // ---------- #2 fast background test ----------

    @Test
    fun backgroundTestIsLimitedAndStopsEarly() {
        val many = (1..1068).map { "g$it" }
        assertEquals(100, BackgroundTest.select(many).size)
        assertEquals("g1", BackgroundTest.select(many).first())
        assertEquals(3, BackgroundTest.select(listOf("a", "b", "c")).size)
        assertTrue(BackgroundTest.isGood(300))
        assertFalse(BackgroundTest.isGood(-1))
        assertFalse(BackgroundTest.isGood(0))
        assertFalse(BackgroundTest.isGood(5000))
        assertFalse(BackgroundTest.shouldStop(BackgroundTest.ENOUGH_GOOD - 1))
        assertTrue(BackgroundTest.shouldStop(BackgroundTest.ENOUGH_GOOD))
    }

    // ---------- #25 settings-only backup ----------

    @Test
    fun settingsBackupContainsOnlyTheSettingsStore() {
        val snapshot = listOf("MAIN", "MAIN.crc", "SUB", "SUB.crc", "SERVER_RAW", "SERVER_AFF", "PROFILE_FULL_CONFIG", "SETTING", "SETTING.crc", "ASSET")
        assertEquals(listOf("SETTING", "SETTING.crc"), SettingsBackup.settingsOnly(snapshot))
        assertTrue(SettingsBackup.isValidSettingsArchive(listOf("SETTING", "SETTING.crc")))
        assertTrue(SettingsBackup.isValidSettingsArchive(listOf("SETTING")))
        // a full backup is rejected by «بازیابی تنظیمات برنامه» (it would replace servers too)
        assertFalse(SettingsBackup.isValidSettingsArchive(snapshot))
        assertFalse(SettingsBackup.isValidSettingsArchive(listOf("SETTING.crc")))
        assertFalse(SettingsBackup.isValidSettingsArchive(emptyList()))
        assertTrue(Regex("myvpn-settings-\\d{4}-\\d{2}-\\d{2}\\.zip").matches(SettingsBackup.fileName(1_766_900_000_000L)))
        assertTrue(SettingsBackup.PREF_LAST_FULL in ResetDefaults.PRESERVED_KEYS)
    }

    @Test
    fun autoBackupKeepsLastThree() {
        val names = listOf(
            "MyVPN-auto-2026-12-01-10-00.zip", "MyVPN-auto-2026-12-08-10-00.zip",
            "MyVPN-auto-2026-12-15-10-00.zip", "MyVPN-auto-2026-12-22-10-00.zip", "other.zip"
        )
        assertEquals(listOf("MyVPN-auto-2026-12-01-10-00.zip"), SettingsBackup.autoToDelete(names))
        assertEquals(emptyList<String>(), SettingsBackup.autoToDelete(names.take(3)))
    }

    // ---------- #20 ad-block domain count ----------

    private fun varint(out: ByteArrayOutputStream, v0: Long) {
        var v = v0
        while (v and 0x7fL.inv() != 0L) { out.write(((v and 0x7f) or 0x80).toInt()); v = v ushr 7 }
        out.write(v.toInt())
    }

    private fun field(out: ByteArrayOutputStream, num: Int, bytes: ByteArray) {
        varint(out, (num.toLong() shl 3) or 2); varint(out, bytes.size.toLong()); out.write(bytes)
    }

    private fun domain(value: String): ByteArray = ByteArrayOutputStream().also {
        varint(it, (1L shl 3) or 0); varint(it, 2)
        field(it, 2, value.toByteArray())
    }.toByteArray()

    private fun site(code: String, vararg domains: String): ByteArray = ByteArrayOutputStream().also { o ->
        field(o, 1, code.toByteArray())
        domains.forEach { field(o, 2, domain(it)) }
    }.toByteArray()

    @Test
    fun adblockCountParser() {
        val data = ByteArrayOutputStream().also {
            field(it, 1, site("CATEGORY-ADS-ALL", "doubleclick.net", "googlesyndication.com", "a.com"))
            field(it, 1, site("CATEGORY-ADS-IR", "yektanet.com"))
            field(it, 1, site("MALWARE", "evil.example", "bad.example"))
            field(it, 1, site("OTHER", "x.y"))
        }.toByteArray()
        val c = AdBlockStats.count(data)
        assertEquals(6, c.total)
        assertEquals(3, c.listsPresent)
        assertEquals(6, c.listsTotal)
        assertEquals(3, c.perList["category-ads-all"])
        assertEquals(0, c.perList["phishing"])
        assertEquals(0, AdBlockStats.count(null).total)
        assertEquals(0, AdBlockStats.count(ByteArray(0)).listsPresent)
    }

    @Test
    fun bundledRuleFileCount() {
        val f = listOf(File("src/main/assets/myvpn-adblock.dat"), File("app/src/main/assets/myvpn-adblock.dat")).firstOrNull { it.exists() }
            ?: return
        val c = AdBlockStats.count(AdBlock.filterAllowed(f.readBytes()))
        assertEquals(6, c.listsPresent)
        assertTrue(c.total > 100_000, "total ${c.total}")
    }

    // ---------- #7 names, ping colours, timer ----------

    @Test
    fun cleanServerNames() {
        assertEquals("آلمان ۵۷", ServerName.display("🇩🇪 57 - DE - VLESS"))
        assertEquals("انگلیس ۴۸", ServerName.display("🇬🇧 48 - GB - VLESS"))
        assertEquals("هلند ۱۲", ServerName.display("NL 12 | trojan"))
        assertEquals("فرانسه", ServerName.display("🇫🇷 Paris"))
        assertEquals("my own server", ServerName.display("my own server"))
        assertTrue(ServerName.searchText("🇩🇪 57", "vless").contains("آلمان"))
        assertEquals("۰۱۲۳۴۵۶۷۸۹", ServerName.faDigits("0123456789"))
    }

    @Test
    fun pingSpeedClasses() {
        assertEquals(ServerName.Speed.UNTESTED, ServerName.speedOf(0))
        assertEquals(ServerName.Speed.FAILED, ServerName.speedOf(-1))
        assertEquals(ServerName.Speed.FAST, ServerName.speedOf(199))
        assertEquals(ServerName.Speed.MEDIUM, ServerName.speedOf(200))
        assertEquals(ServerName.Speed.MEDIUM, ServerName.speedOf(500))
        assertEquals(ServerName.Speed.SLOW, ServerName.speedOf(501))
        assertTrue(ServerName.shouldSuggestFastest(isRunning = true, busy = false, pingMillis = 612))
        assertFalse(ServerName.shouldSuggestFastest(isRunning = true, busy = false, pingMillis = 150))
        assertFalse(ServerName.shouldSuggestFastest(isRunning = false, busy = false, pingMillis = 900))
        data class S(val id: String, val d: Long)
        assertEquals("b", ServerName.fastest(listOf(S("a", 300), S("b", 120), S("c", -1), S("d", 0)), { it.d }, { it.id }))
        assertNull(ServerName.fastest(listOf(S("a", -1)), { it.d }, { it.id }))
    }

    @Test
    fun timerAndSpeedText() {
        assertEquals("۰۰:۱۲:۳۴", ServerName.timer((12 * 60 + 34) * 1000L))
        assertEquals("۰۱:۰۰:۰۰", ServerName.timer(3600_000L))
        assertEquals("۲٫۴ MB/s", ServerName.speed((2.4 * 1024 * 1024).toLong()))
        assertEquals("۳۱۰ KB/s", ServerName.speed(310 * 1024L))
    }
}
