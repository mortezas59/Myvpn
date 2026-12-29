package com.v2ray.ang.handler

/**
 * My VPN 1.0.0 (versionCode 807, change #75): ONE smart button on the home connection card
 * (replaces the power + lightning buttons) and tap-again-to-unselect on the server tiles.
 * Pure decisions only; the Activity carries them out with the existing connect / smart-connect code.
 */
object SmartButton {

    enum class TapAction {
        /** Smart connect is testing servers -> cancel it. */
        CANCEL_SMART,
        /** VPN is up -> disconnect. */
        DISCONNECT,
        /** A connect was just started (not up yet) -> stop it. */
        STOP_CONNECTING,
        /** Not connected and a server is selected -> connect that server. */
        CONNECT_SELECTED,
        /** Not connected and no server selected -> smart connect picks the best server. */
        SMART_CONNECT,
    }

    /** Pure: what one tap on the smart button does. */
    fun tapAction(
        isRunning: Boolean,
        isSmartConnecting: Boolean,
        connecting: Boolean,
        selectedGuid: String?,
    ): TapAction = when {
        isSmartConnecting -> TapAction.CANCEL_SMART
        isRunning -> TapAction.DISCONNECT
        connecting -> TapAction.STOP_CONNECTING
        !selectedGuid.isNullOrBlank() -> TapAction.CONNECT_SELECTED
        else -> TapAction.SMART_CONNECT
    }

    enum class SelectAction { SELECT, UNSELECT, NONE }

    /**
     * Pure: a tap on a server tile. Another server -> select it (as before). The already selected
     * server -> unselect it, but only while nothing is connected / connecting (otherwise nothing changes).
     */
    fun selectAction(
        tappedGuid: String,
        selectedGuid: String?,
        isRunning: Boolean,
        isSmartConnecting: Boolean,
        connecting: Boolean,
    ): SelectAction = when {
        tappedGuid != selectedGuid -> SelectAction.SELECT
        isRunning || isSmartConnecting || connecting -> SelectAction.NONE
        else -> SelectAction.UNSELECT
    }

    /**
     * Pure: true when automatic selection (first server after an import, fastest after a test) must
     * keep the user's own "no server selected" choice instead of picking a server by itself.
     */
    fun keepNoSelection(clearedByUser: Boolean, currentSelection: String?): Boolean =
        clearedByUser && currentSelection.isNullOrBlank()
}
