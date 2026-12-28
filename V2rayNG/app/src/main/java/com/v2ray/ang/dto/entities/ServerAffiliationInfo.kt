package com.v2ray.ang.dto.entities

/**
 * @param testTimeMillis My VPN v3: when [testDelayMillis] was measured (0 = unknown), so smart connect
 * can reuse recent results.
 */
data class ServerAffiliationInfo(var testDelayMillis: Long = 0L, var testTimeMillis: Long = 0L)
