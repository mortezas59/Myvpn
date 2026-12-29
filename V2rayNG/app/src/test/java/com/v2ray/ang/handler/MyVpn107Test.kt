package com.v2ray.ang.handler

import com.v2ray.ang.handler.SmartButton.SelectAction
import com.v2ray.ang.handler.SmartButton.TapAction
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** My VPN 1.0.0 (versionCode 807, change #75) pure-logic tests. */
class MyVpn107Test {

    @Test
    fun tapConnectsSelectedServerOrRunsSmartConnect() {
        assertEquals(TapAction.CONNECT_SELECTED, SmartButton.tapAction(false, false, false, "g1"))
        assertEquals(TapAction.SMART_CONNECT, SmartButton.tapAction(false, false, false, null))
        assertEquals(TapAction.SMART_CONNECT, SmartButton.tapAction(false, false, false, ""))
    }

    @Test
    fun tapWhileConnectedOrBusyStopsIt() {
        assertEquals(TapAction.DISCONNECT, SmartButton.tapAction(true, false, false, "g1"))
        assertEquals(TapAction.DISCONNECT, SmartButton.tapAction(true, false, false, null))
        assertEquals(TapAction.CANCEL_SMART, SmartButton.tapAction(false, true, false, null))
        assertEquals(TapAction.CANCEL_SMART, SmartButton.tapAction(true, true, true, "g1"))
        assertEquals(TapAction.STOP_CONNECTING, SmartButton.tapAction(false, false, true, "g1"))
    }

    @Test
    fun tappingAnotherServerSelectsIt() {
        assertEquals(SelectAction.SELECT, SmartButton.selectAction("g2", "g1", false, false, false))
        assertEquals(SelectAction.SELECT, SmartButton.selectAction("g2", null, false, false, false))
        assertEquals(SelectAction.SELECT, SmartButton.selectAction("g2", "g1", true, false, false))
    }

    @Test
    fun tappingSelectedServerAgainUnselectsOnlyWhenIdle() {
        assertEquals(SelectAction.UNSELECT, SmartButton.selectAction("g1", "g1", false, false, false))
        assertEquals(SelectAction.NONE, SmartButton.selectAction("g1", "g1", true, false, false))
        assertEquals(SelectAction.NONE, SmartButton.selectAction("g1", "g1", false, true, false))
        assertEquals(SelectAction.NONE, SmartButton.selectAction("g1", "g1", false, false, true))
    }

    @Test
    fun noSelectionIsKeptOnlyWhenUserClearedIt() {
        assertTrue(SmartButton.keepNoSelection(true, null))
        assertTrue(SmartButton.keepNoSelection(true, ""))
        assertFalse(SmartButton.keepNoSelection(true, "g1"))
        assertFalse(SmartButton.keepNoSelection(false, null))
    }
}
