package com.v2ray.ang.handler

/** My VPN: turns technical core / network errors into a short plain-Persian explanation. */
object ErrorExplain {

    private val RULES: List<Pair<List<String>, String>> = listOf(
        listOf("context deadline exceeded", "deadline exceeded") to "زمان انتظار تمام شد؛ سرور در وقت مقرر جواب نداد",
        listOf("i/o timeout", "timeout", "timed out") to "زمان اتصال تمام شد؛ سرور در دسترس نیست یا خیلی کند است",
        listOf("connection refused") to "سرور اتصال را رد کرد (احتمالاً سرور خاموش است)",
        listOf("connection reset", "reset by peer") to "اتصال وسط کار قطع شد (احتمالاً فیلتر شده)",
        listOf("no such host", "lookup", "unknownhost", "unable to resolve") to "آدرس سرور پیدا نشد (مشکل DNS یا اینترنت)",
        listOf("network is unreachable", "no route to host") to "اینترنت در دسترس نیست",
        listOf("certificate", "x509") to "گواهی امنیتی سرور معتبر نیست",
        listOf("tls handshake", "handshake") to "دست‌دهی امن با سرور انجام نشد (احتمالاً فیلتر شده)",
        listOf("eof") to "سرور اتصال را بست",
        listOf("failed to start", "core start", "startloop") to "هسته VPN اجرا نشد؛ تنظیمات این سرور مشکل دارد",
        listOf("permission") to "اجازه لازم داده نشده است",
    )

    /** Pure: Persian explanation, or null when nothing matched. */
    fun explain(message: String?): String? {
        val m = message?.lowercase() ?: return null
        return RULES.firstOrNull { (keys, _) -> keys.any { m.contains(it) } }?.second
    }

    /** Pure: "explanation (original)" or just the original. */
    fun describe(message: String?): String {
        val original = message?.trim().orEmpty()
        val fa = explain(original) ?: return original
        return if (original.isEmpty()) fa else "$fa ($original)"
    }
}
