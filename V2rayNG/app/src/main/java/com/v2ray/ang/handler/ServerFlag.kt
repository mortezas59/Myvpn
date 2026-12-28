package com.v2ray.ang.handler

/** My VPN v3: country flag emoji shown on server cards and in the connect bar. Pure. */
object ServerFlag {
    private const val RI_FIRST = 0x1F1E6
    private const val RI_LAST = 0x1F1FF

    private fun isRegional(cp: Int) = cp in RI_FIRST..RI_LAST

    /** First flag emoji (two regional-indicator letters) in [text], or null. */
    fun flagOf(text: String?): String? {
        if (text.isNullOrEmpty()) return null
        var i = 0
        while (i < text.length) {
            val cp = text.codePointAt(i)
            val n = Character.charCount(cp)
            if (isRegional(cp) && i + n < text.length) {
                val cp2 = text.codePointAt(i + n)
                if (isRegional(cp2)) return String(Character.toChars(cp)) + String(Character.toChars(cp2))
            }
            i += n
        }
        return null
    }

    /** [text] without flag emojis, trimmed (and without a leading separator left behind). */
    fun stripFlags(text: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < text.length) {
            val cp = text.codePointAt(i)
            if (!isRegional(cp)) sb.appendCodePoint(cp)
            i += Character.charCount(cp)
        }
        return sb.toString().trim().trimStart('-', '|', '•', ' ').trim()
    }

    /** Two-letter country code of a flag emoji ("🇩🇪" -> "DE"), or null. */
    fun countryCode(flag: String?): String? {
        if (flag == null) return null
        val cps = flag.codePoints().toArray()
        if (cps.size != 2 || !cps.all(::isRegional)) return null
        return cps.joinToString("") { ('A'.code + (it - RI_FIRST)).toChar().toString() }
    }
}
