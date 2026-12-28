package com.v2ray.ang.ui.mobile

import com.v2ray.ang.R
import com.v2ray.ang.handler.EventLog
import com.v2ray.ang.ui.mobile.main.component.myVpnDrawerItems
import com.v2ray.ang.ui.mobile.main.component.myVpnMoreDrawerItems
import com.v2ray.ang.ui.mobile.main.component.myVpnPrimaryDrawerItems
import com.v2ray.ang.ui.mobile.main.component.MainDestination
import com.v2ray.ang.ui.mobile.main.component.trafficLevel
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** My VPN 1.0.1 pure UI helpers. */
class MyVpn101UiTest {

    @Test
    fun adblockHostMatchingUsesParentDomains() {
        val domains = setOf("doubleclick.net", "googlesyndication.com", "yektanet.com")
        assertTrue(hostListed("googleads.g.doubleclick.net", domains))
        assertTrue(hostListed("pagead2.googlesyndication.com", domains))
        assertTrue(hostListed("YEKTANET.com", domains))
        assertFalse(hostListed("google.com", domains))
        assertFalse(hostListed("notdoubleclick.net", domains))
    }

    @Test
    fun persianGroupedNumber() {
        assertEquals("۱۲۰٬۴۰۳", faGrouped(120403))
        assertEquals("۷", faGrouped(7))
    }

    @Test
    fun drawerHasTwoCardsWithoutFavourites() {
        assertEquals(
            listOf(MainDestination.Subscriptions, MainDestination.IpTest, MainDestination.PerAppProxy, MainDestination.GeneralSettings),
            myVpnPrimaryDrawerItems
        )
        assertEquals(
            listOf(MainDestination.Reports, MainDestination.BackupRestore, MainDestination.AdBlock, MainDestination.About),
            myVpnMoreDrawerItems
        )
        assertFalse(MainDestination.Favorites in myVpnDrawerItems)
    }

    @Test
    fun reportRowIconsByType() {
        fun e(t: EventLog.Type) = EventLog.Entry(time = 0L, type = t.name, title = "", detail = "")
        assertEquals(R.drawable.ic_refresh_24dp, reportIcon(e(EventLog.Type.SUB_UPDATE)).first)
        assertEquals(R.drawable.ic_mv_check, reportIcon(e(EventLog.Type.CONNECT)).first)
        assertEquals(R.drawable.ic_mv_plug, reportIcon(e(EventLog.Type.DISCONNECT)).first)
        assertEquals(R.drawable.ic_mv_warning, reportIcon(e(EventLog.Type.ERROR)).first)
    }

    @Test
    fun trafficRingLevel() {
        assertEquals(0f, trafficLevel(0))
        assertTrue(trafficLevel(1024L * 1024) > 0.8f)
        assertTrue(trafficLevel(50L * 1024) < trafficLevel(500L * 1024))
        assertEquals(1f, trafficLevel(100L * 1024 * 1024))
    }
}
