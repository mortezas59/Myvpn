package com.v2ray.ang.handler

import com.v2ray.ang.enums.Language
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** My VPN 1.0.0 (versionCode 804, changes #50-#66) pure-logic tests. */
class MyVpn100Test {

    @Test
    fun emptyStateOnlyWhenFiltersHideEveryServer() {
        assertTrue(MyVpn100.showFilterEmptyState(totalServers = 20, shownServers = 0, favoritesOnly = true, readyOnly = true))
        assertTrue(MyVpn100.showFilterEmptyState(20, 0, favoritesOnly = false, readyOnly = true))
        assertTrue(MyVpn100.showFilterEmptyState(20, 0, favoritesOnly = true, readyOnly = false))
        // some servers still shown
        assertFalse(MyVpn100.showFilterEmptyState(20, 3, true, true))
        // the group itself is empty: not a filter problem
        assertFalse(MyVpn100.showFilterEmptyState(0, 0, true, true))
        // no filter on
        assertFalse(MyVpn100.showFilterEmptyState(20, 0, false, false))
    }

    @Test
    fun whatsNewCountsAsNewAfterGoingFrom102To100() {
        // 1.0.2 stored the bare version name
        assertTrue(MyVpn100.isNewWhatsNew("1.0.2", "1.0.0", 804))
        assertTrue(MyVpn100.isNewWhatsNew("", "1.0.0", 804))
        assertTrue(MyVpn100.isNewWhatsNew(null, "1.0.0", 804))
        val key = MyVpn100.whatsNewKey("1.0.0", 804)
        assertFalse(MyVpn100.isNewWhatsNew(key, "1.0.0", 804))
        // same name, newer code (a later 1.0.0 rebuild) is new again
        assertTrue(MyVpn100.isNewWhatsNew(key, "1.0.0", 805))
    }

    @Test
    fun languagePickerOffersOnlyPersianAndEnglish() {
        assertEquals(listOf(Language.PERSIAN, Language.ENGLISH), MyVpn100.pickerLanguages())
        assertEquals(listOf("fa", "en"), MyVpn100.pickerLanguages().map { it.code })
    }

    @Test
    fun supportReportAndDirectLink() {
        assertEquals("https://t.me/AIAppStudio?direct", MyVpn100.SUPPORT_DIRECT_URL)
        val r = MyVpn100.supportReport("1.0.0", 4000804, "13", "line1\nline2")
        assertTrue(r.startsWith("My VPN 1.0.0 (4000804)\nAndroid 13\n"))
        assertTrue(r.endsWith("line1\nline2"))
        assertTrue(MyVpn100.supportReport("1.0.0", 1, null, "").endsWith("-"))
    }

    @Test
    fun tabsShareSpareWidthOrKeepNaturalWidthAndScroll() {
        // fit: 100 + 120 + spacing 4 = 224 < 300 -> 76 spare, 38 each
        assertEquals(listOf(138, 158), MyVpn100.tabWidths(listOf(100, 120), 4, 300))
        // remainder goes to the first tabs, total equals the bar
        val w = MyVpn100.tabWidths(listOf(50, 50, 50), 2, 200)
        assertEquals(200, w.sum() + 2 * 2)
        // too wide -> natural widths (never squeezed)
        assertEquals(listOf(150, 160, 170), MyVpn100.tabWidths(listOf(150, 160, 170), 2, 300))
        assertEquals(emptyList<Int>(), MyVpn100.tabWidths(emptyList(), 2, 300))
    }

    @Test
    fun selectedTabScrollsIntoView() {
        // content fits: never scroll
        assertEquals(0, MyVpn100.tabScrollTarget(0, 100, 300, 300, rtl = false))
        // LTR: third tab at 400..550 in a 300 viewport of 700 content -> centred
        assertEquals(325, MyVpn100.tabScrollTarget(400, 150, 700, 300, rtl = false))
        // RTL: the scroll value counts from the right edge
        assertEquals(325, MyVpn100.tabScrollTarget(150, 150, 700, 300, rtl = true))
        // clamped
        assertEquals(0, MyVpn100.tabScrollTarget(0, 150, 700, 300, rtl = false))
        assertEquals(400, MyVpn100.tabScrollTarget(550, 150, 700, 300, rtl = false))
    }

    @Test
    fun tileTitleIsCleanedAndLongFlaglessNamesUseTwoLines() {
        assertEquals("Decoy222 @meliprc", MyVpn100.tileTitle("Decoy222\n @meliprc\u202B"))
        assertEquals("آلمان ۵۷", MyVpn100.tileTitle("  آلمان   ۵۷ "))
        assertEquals("می\u200Cشود", MyVpn100.tileTitle("می\u200Cشود"))
        assertEquals(2, MyVpn100.tileTitleLines("Decoy222 @meliprc", hasFlag = false))
        assertEquals(1, MyVpn100.tileTitleLines("Decoy222 @meliprc", hasFlag = true))
        assertEquals(1, MyVpn100.tileTitleLines("آلمان ۵۷", hasFlag = false))
    }

    @Test
    fun chipIsColouredWhileOnOrRunning() {
        val c = MyVpn100.Chip.entries
        assertEquals(listOf(MyVpn100.Chip.UPDATE, MyVpn100.Chip.PING, MyVpn100.Chip.FAVORITES, MyVpn100.Chip.READY), c)
        assertTrue(MyVpn100.chipColored(MyVpn100.Chip.UPDATE, updating = true, testing = false, favoritesOnly = false, readyOnly = false))
        assertFalse(MyVpn100.chipColored(MyVpn100.Chip.UPDATE, false, true, true, true))
        assertTrue(MyVpn100.chipColored(MyVpn100.Chip.PING, false, true, false, false))
        assertTrue(MyVpn100.chipColored(MyVpn100.Chip.FAVORITES, false, false, true, false))
        assertFalse(MyVpn100.chipColored(MyVpn100.Chip.READY, true, true, true, false))
    }

    @Test
    fun aboutWaveFlowsTopToBottomThenRests() {
        assertEquals(3 * 350L + 1400L + 5000L, AboutWave.periodMs(4))
        // card 0 starts first, card 1 after the stagger
        assertEquals(0f, AboutWave.progress(0L, 0))
        assertNull(AboutWave.progress(0L, 1))
        assertEquals(0f, AboutWave.progress(350L, 1))
        assertEquals(0.5f, AboutWave.progress(700L, 0))
        // rest at the end of the cycle: no card lit
        val restT = AboutWave.periodMs(4) - 100L
        assertTrue((0..3).all { AboutWave.progress(restT, it) == null })
        // streak moves from the start edge (right in RTL) to the end edge
        assertTrue(AboutWave.streakX(0f, 100f, rtl = true) > AboutWave.streakX(1f, 100f, rtl = true))
        assertTrue(AboutWave.streakX(0f, 100f, rtl = false) < AboutWave.streakX(1f, 100f, rtl = false))
        assertEquals(1f, AboutWave.flash(50f, 50f, 10f))
        assertEquals(0f, AboutWave.flash(80f, 50f, 10f))
    }
}
