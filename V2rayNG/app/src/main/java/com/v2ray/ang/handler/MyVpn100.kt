package com.v2ray.ang.handler

import com.v2ray.ang.enums.Language

/**
 * My VPN 1.0.0 (versionCode 804, changes #50-#66): small pure helpers used by the UI, kept here so they
 * can be unit-tested without Android.
 */
object MyVpn100 {

    /** #59: the channel's Direct Messages, where users paste and send a copied report. */
    const val SUPPORT_DIRECT_URL = "https://t.me/AIAppStudio?direct"

    /**
     * #50: show «با فیلترهای فعلی سروری نیست» + «نمایش همه» only when the group HAS servers but the
     * «منتخب‌ها» / «آماده اتصال» filters hide all of them.
     */
    fun showFilterEmptyState(totalServers: Int, shownServers: Int, favoritesOnly: Boolean, readyOnly: Boolean): Boolean =
        totalServers > 0 && shownServers == 0 && (favoritesOnly || readyOnly)

    /** #63: the language picker offers only فارسی and English. */
    fun pickerLanguages(): List<Language> = listOf(Language.PERSIAN, Language.ENGLISH)

    /**
     * #62: key stored when the «تازه‌های نسخه» card was seen. It includes the versionCode, so going from
     * 1.0.2 (803) to 1.0.0 (804) still counts as a new version (no string ordering is involved).
     */
    fun whatsNewKey(versionName: String, versionCode: Int): String = "$versionName ($versionCode)"

    /** #62: true on the first About visit after an update (any change of name or code). */
    fun isNewWhatsNew(seen: String?, versionName: String, versionCode: Int): Boolean =
        seen != whatsNewKey(versionName, versionCode)

    /** #59: text copied to the clipboard before Telegram opens. */
    fun supportReport(versionName: String, versionCode: Int, androidRelease: String?, events: String): String = buildString {
        append("My VPN ").append(versionName).append(" (").append(versionCode).append(")\n")
        append("Android ").append(androidRelease ?: "?").append('\n')
        append('\n')
        append(events.ifBlank { "-" })
    }

    /**
     * #54: widths of the subscription tabs. Each tab keeps at least its natural width; when they are
     * narrower than [available] together, the spare width is shared out equally (the remainder goes to the
     * first tabs), so the bar stays full. Wider than [available] -> natural widths, the row scrolls.
     */
    fun tabWidths(natural: List<Int>, spacing: Int, available: Int): List<Int> {
        if (natural.isEmpty()) return emptyList()
        val total = natural.sum() + spacing * (natural.size - 1)
        if (total >= available) return natural
        val spare = available - total
        val each = spare / natural.size
        val rest = spare % natural.size
        return natural.mapIndexed { i, w -> w + each + if (i < rest) 1 else 0 }
    }

    /**
     * #54: scroll value that centres the selected tab (clamped at 0). [tabLeft] is the tab's physical
     * left edge; in RTL the scroll value counts from the right edge.
     */
    fun tabScrollTarget(tabLeft: Int, tabWidth: Int, contentWidth: Int, viewportWidth: Int, rtl: Boolean): Int {
        if (contentWidth <= viewportWidth) return 0
        val fromStart = if (rtl) contentWidth - tabLeft - tabWidth else tabLeft
        val target = fromStart - (viewportWidth - tabWidth) / 2
        return target.coerceIn(0, contentWidth - viewportWidth)
    }

    /**
     * #55: a server name made safe for a one/two-line tile: line breaks / tabs become spaces, bidi
     * control marks are dropped (they flip or stretch the line), runs of spaces collapse. ZWNJ is kept.
     */
    fun tileTitle(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            when {
                ch == '\n' || ch == '\r' || ch == '\t' -> sb.append(' ')
                ch in '\u202A'..'\u202E' || ch in '\u2066'..'\u2069' || ch == '\u200E' || ch == '\u200F' || ch == '\uFEFF' -> Unit
                ch.isISOControl() -> Unit
                else -> sb.append(ch)
            }
        }
        return sb.toString().replace(Regex(" {2,}"), " ").trim()
    }

    /** #55: long names without a flag may use two smaller lines (same tile height). */
    fun tileTitleLines(title: String, hasFlag: Boolean): Int = if (!hasFlag && title.length > 12) 2 else 1

    /** #61: the 4 home capsules, in order (RTL: right to left). */
    enum class Chip { UPDATE, PING, FAVORITES, READY }

    /** #61: a capsule is coloured while its toggle is ON or while its action runs. */
    fun chipColored(chip: Chip, updating: Boolean, testing: Boolean, favoritesOnly: Boolean, readyOnly: Boolean): Boolean =
        when (chip) {
            Chip.UPDATE -> updating
            Chip.PING -> testing
            Chip.FAVORITES -> favoritesOnly
            Chip.READY -> readyOnly
        }
}

/**
 * My VPN 1.0.0 (#65): the About light wave. The streak sweeps card 0 (top), then card 1 a short moment
 * later, and so on; after the last card the cards rest ~5 s, then it repeats.
 */
object AboutWave {
    const val SWEEP_MS = 1400L
    const val STAGGER_MS = 350L
    const val REST_MS = 5000L

    /** Pure: length of one cycle for [cards] cards. */
    fun periodMs(cards: Int): Long = (cards - 1).coerceAtLeast(0) * STAGGER_MS + SWEEP_MS + REST_MS

    /** Pure: 0..1 progress of the streak over card [index] at time [t] in the cycle, or null when it is not on that card. */
    fun progress(t: Long, index: Int): Float? {
        val local = t - index * STAGGER_MS
        if (local < 0L || local > SWEEP_MS) return null
        return local.toFloat() / SWEEP_MS
    }

    /** Pure: x of the streak centre; it starts just outside the start edge (the icon side) and leaves past the end edge. */
    fun streakX(progress: Float, width: Float, rtl: Boolean): Float {
        val fromStart = width * (-0.2f + 1.4f * progress)
        return if (rtl) width - fromStart else fromStart
    }

    /** Pure: 0..1 brightness of the icon flash when the streak at [x] is near the icon centre [iconX]. */
    fun flash(x: Float, iconX: Float, reach: Float): Float {
        if (reach <= 0f) return 0f
        val d = kotlin.math.abs(x - iconX)
        return if (d >= reach) 0f else 1f - d / reach
    }
}
