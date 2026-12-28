package com.v2ray.ang.dto

data class GroupMapItem(
    var id: String,
    var remarks: String,
    /** My VPN v3: last successful subscription update (ms), -1/0 = never. */
    var lastUpdated: Long = -1L,
)
