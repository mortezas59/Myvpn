package com.v2ray.ang.handler

import java.io.ByteArrayOutputStream

/**
 * My VPN: minimal protobuf walker for geosite.dat (GeoSiteList { repeated GeoSite entry = 1; }).
 * Used to keep only the ad-blocker lists from a full downloaded geosite file.
 */
object GeoSiteSubset {

    private class Reader(val b: ByteArray, var i: Int = 0, val end: Int = b.size) {
        fun varint(): Long {
            var r = 0L
            var s = 0
            while (true) {
                if (i >= end) throw IllegalArgumentException("truncated varint")
                val c = b[i++].toInt() and 0xff
                r = r or ((c and 0x7f).toLong() shl s)
                if (c < 0x80) return r
                s += 7
                if (s > 63) throw IllegalArgumentException("bad varint")
            }
        }
    }

    /** Calls [onField] for each length-delimited field; skips varints, fails on other wire types. */
    private fun forEachField(b: ByteArray, from: Int, to: Int, onField: (field: Int, start: Int, len: Int) -> Unit) {
        val r = Reader(b, from, to)
        while (r.i < to) {
            val key = r.varint()
            val field = (key ushr 3).toInt()
            when ((key and 7).toInt()) {
                0 -> r.varint()
                2 -> {
                    val len = r.varint().toInt()
                    if (len < 0 || r.i + len > to) throw IllegalArgumentException("bad length")
                    onField(field, r.i, len)
                    r.i += len
                }

                else -> throw IllegalArgumentException("unsupported wire type")
            }
        }
    }

    private fun entryCode(b: ByteArray, start: Int, len: Int): String? {
        var code: String? = null
        forEachField(b, start, start + len) { f, s, l ->
            if (f == 1 && code == null) code = String(b, s, l, Charsets.UTF_8)
        }
        return code
    }

    fun listCodes(data: ByteArray): List<String> {
        val out = ArrayList<String>()
        forEachField(data, 0, data.size) { f, s, l ->
            if (f == 1) entryCode(data, s, l)?.let { out.add(it) }
        }
        return out
    }

    /** Returns a new geosite.dat holding only the entries named in [tags] (case-insensitive). */
    fun extract(data: ByteArray, tags: Collection<String>): ByteArray? {
        val wanted = tags.map { it.uppercase() }.toSet()
        val out = ByteArrayOutputStream()
        var found = 0
        forEachField(data, 0, data.size) { f, s, l ->
            if (f == 1) {
                val code = entryCode(data, s, l)?.uppercase()
                if (code != null && code in wanted) {
                    out.write(0x0a)
                    writeVarint(out, l.toLong())
                    out.write(data, s, l)
                    found++
                }
            }
        }
        return if (found == 0) null else out.toByteArray()
    }

    fun countDomains(data: ByteArray, tag: String): Int {
        var count = 0
        forEachField(data, 0, data.size) { f, s, l ->
            if (f == 1 && entryCode(data, s, l).equals(tag, ignoreCase = true)) {
                forEachField(data, s, s + l) { g, _, _ -> if (g == 2) count++ }
            }
        }
        return count
    }

    /** One raw protobuf field: [start, end) covers key + payload; payload is [pStart, pStart + pLen). */
    private class RawField(val field: Int, val wire: Int, val start: Int, val end: Int, val pStart: Int, val pLen: Int)

    private fun rawFields(b: ByteArray, from: Int, to: Int): List<RawField> {
        val out = ArrayList<RawField>()
        val r = Reader(b, from, to)
        while (r.i < to) {
            val start = r.i
            val key = r.varint()
            val field = (key ushr 3).toInt()
            when (val wire = (key and 7).toInt()) {
                0 -> { r.varint(); out.add(RawField(field, wire, start, r.i, r.i, 0)) }
                1 -> { r.i += 8; if (r.i > to) throw IllegalArgumentException("truncated"); out.add(RawField(field, wire, start, r.i, r.i - 8, 8)) }
                5 -> { r.i += 4; if (r.i > to) throw IllegalArgumentException("truncated"); out.add(RawField(field, wire, start, r.i, r.i - 4, 4)) }
                2 -> {
                    val len = r.varint().toInt()
                    if (len < 0 || r.i + len > to) throw IllegalArgumentException("bad length")
                    val p = r.i
                    r.i += len
                    out.add(RawField(field, wire, start, r.i, p, len))
                }
                else -> throw IllegalArgumentException("unsupported wire type")
            }
        }
        return out
    }

    /** Domain value (Domain.value = field 2) of a GeoSite.domain entry. */
    private fun domainValue(b: ByteArray, start: Int, len: Int): String? {
        var v: String? = null
        forEachField(b, start, start + len) { f, s, l -> if (f == 2 && v == null) v = String(b, s, l, Charsets.UTF_8) }
        return v
    }

    /**
     * Returns a copy of [data] (a GeoSiteList) without the domains for which [drop] is true.
     * Everything else is copied byte for byte.
     */
    fun filterDomains(data: ByteArray, drop: (String) -> Boolean): ByteArray {
        val out = ByteArrayOutputStream(data.size)
        for (entry in rawFields(data, 0, data.size)) {
            if (entry.field != 1 || entry.wire != 2) {
                out.write(data, entry.start, entry.end - entry.start)
                continue
            }
            val body = ByteArrayOutputStream(entry.pLen)
            var removed = 0
            for (f in rawFields(data, entry.pStart, entry.pStart + entry.pLen)) {
                if (f.field == 2 && f.wire == 2) {
                    val value = domainValue(data, f.pStart, f.pLen)
                    if (value != null && drop(value)) {
                        removed++
                        continue
                    }
                }
                body.write(data, f.start, f.end - f.start)
            }
            if (removed == 0) {
                out.write(data, entry.start, entry.end - entry.start)
            } else {
                val bytes = body.toByteArray()
                out.write(0x0a)
                writeVarint(out, bytes.size.toLong())
                out.write(bytes, 0, bytes.size)
            }
        }
        return out.toByteArray()
    }

    /** All domain values of [tag] (for tests and checks). */
    fun domains(data: ByteArray, tag: String): List<String> {
        val out = ArrayList<String>()
        forEachField(data, 0, data.size) { f, s, l ->
            if (f == 1 && entryCode(data, s, l).equals(tag, ignoreCase = true)) {
                forEachField(data, s, s + l) { g, gs, gl -> if (g == 2) domainValue(data, gs, gl)?.let { out.add(it) } }
            }
        }
        return out
    }

    private fun writeVarint(out: ByteArrayOutputStream, value: Long) {
        var v = value
        while (true) {
            if (v and 0x7fL.inv() == 0L) {
                out.write(v.toInt()); return
            }
            out.write(((v and 0x7f) or 0x80).toInt())
            v = v ushr 7
        }
    }
}
