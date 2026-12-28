package com.v2ray.ang.handler

/**
 * My VPN: GitHub raw -> jsDelivr mirror mapping, and detection of "list of subscription URLs" bodies.
 * Pure functions (no Android deps) so they can be unit tested on the JVM.
 */
object SubscriptionMirror {
    private val RAW_REFS_HEADS = Regex("^https?://raw\\.githubusercontent\\.com/([^/]+)/([^/]+)/refs/heads/([^/]+)/(.+)$")
    private val RAW_REFS_TAGS = Regex("^https?://raw\\.githubusercontent\\.com/([^/]+)/([^/]+)/refs/tags/([^/]+)/(.+)$")
    private val RAW_PLAIN = Regex("^https?://raw\\.githubusercontent\\.com/([^/]+)/([^/]+)/([^/]+)/(.+)$")

    /** Returns the jsDelivr mirror URL for a raw.githubusercontent.com URL, or null if not applicable. */
    fun jsDelivrUrl(url: String): String? {
        val u = url.trim().substringBefore('#')
        val m = RAW_REFS_HEADS.find(u) ?: RAW_REFS_TAGS.find(u)
            ?: RAW_PLAIN.find(u)?.takeIf { it.groupValues[3] != "refs" }
            ?: return null
        val (owner, repo, branch, path) = m.destructured
        return "https://cdn.jsdelivr.net/gh/$owner/$repo@$branch/$path"
    }

    /**
     * If the body consists only of comment lines and http(s) URLs (e.g. an index of other subscriptions),
     * returns those URLs; otherwise returns an empty list.
     */
    fun nestedSubscriptionUrls(body: String, max: Int = 20): List<String> {
        val lines = body.lineSequence().map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") && !it.startsWith("//") }
            .toList()
        if (lines.isEmpty() || lines.size > max) return emptyList()
        if (!lines.all { it.startsWith("http://") || it.startsWith("https://") }) return emptyList()
        return lines
    }
}
