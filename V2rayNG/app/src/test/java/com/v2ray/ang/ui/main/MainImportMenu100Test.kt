package com.v2ray.ang.ui.main

import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.ui.mobile.main.MainAction
import com.v2ray.ang.ui.mobile.main.component.ImportMenuAction
import com.v2ray.ang.ui.mobile.main.component.importMenuManualActions
import com.v2ray.ang.ui.mobile.main.component.importMenuQuickActions
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

/** My VPN 1.0.0 (#60): the phone «+» menu. */
class MainImportMenu100Test {

    @Test
    fun quickRowsOnTopAreQrClipboardLocal() {
        assertEquals(listOf(ImportMenuAction.QRCode, ImportMenuAction.Clipboard, ImportMenuAction.LocalFile), importMenuQuickActions)
    }

    @Test
    fun manualSubmenuHoldsTheSixProtocolsInOrder() {
        assertEquals(
            listOf(EConfigType.VMESS, EConfigType.VLESS, EConfigType.SHADOWSOCKS, EConfigType.TROJAN, EConfigType.WIREGUARD, EConfigType.HYSTERIA2).map { it.value },
            importMenuManualActions.map { (it.action as MainAction.ImportManually).type }
        )
    }

    @Test
    fun removedEntriesAreNotOffered() {
        val shown = importMenuQuickActions + importMenuManualActions
        listOf(ImportMenuAction.PolicyGroup, ImportMenuAction.ProxyChain, ImportMenuAction.Socks, ImportMenuAction.Http, ImportMenuAction.Masque)
            .forEach { assertFalse(it in shown, it.name) }
        assertEquals(9, shown.size)
    }
}
