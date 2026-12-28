package dev.edgardeleonortega.leemostodos.data.cover

import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream

/**
 * Finds an FB2 cover by scanning bytes instead of parsing XML:
 * 1. the first `<coverpage>` and its `href="#id"`;
 * 2. the `<binary id="id">` and its base64.
 *
 * Tags are ASCII in both UTF-8 and windows-1251, and broken XML (unknown entities, invalid
 * characters) doesn't stop it. Returns the base64 undecoded.
 */
internal class Fb2CoverScanner(input: InputStream, private val checkCancelled: () -> Unit = {}) {

    private val input = BufferedInputStream(input, 64 * 1024)
    private var readSinceCheck = 0

    fun findCoverBase64(): String? {
        if (!skipPast("<coverpage")) return null
        val cover = readUntil("</coverpage", MAX_COVERPAGE) ?: return null
        val id = HREF.find(cover)?.groupValues?.get(1)?.trim()?.removePrefix("#")?.takeIf { it.isNotEmpty() } ?: return null
        while (skipPast("<binary")) {
            val attrs = readUntil(">", MAX_TAG) ?: return null
            if (ID.find(attrs)?.groupValues?.get(1)?.trim() != id) continue
            return readUntil("</binary", MAX_BASE64)?.filterNot { it.isWhitespace() }?.takeIf { it.isNotEmpty() }
        }
        return null
    }

    private fun skipPast(marker: String): Boolean = scan(marker, null, Int.MAX_VALUE)

    /** Read as Latin-1 so one byte = one char. */
    private fun readUntil(marker: String, limit: Int): String? {
        val sink = ByteArrayOutputStream()
        if (!scan(marker, sink, limit)) return null
        val bytes = sink.toByteArray()
        return String(bytes, 0, bytes.size - marker.length, Charsets.ISO_8859_1)
    }

    /** KMP search, byte by byte. Copies what it reads into [sink]. */
    private fun scan(marker: String, sink: ByteArrayOutputStream?, limit: Int): Boolean {
        val m = marker.toByteArray(Charsets.ISO_8859_1)
        val fail = IntArray(m.size)
        var k = 0
        for (i in 1 until m.size) {
            while (k > 0 && m[i] != m[k]) k = fail[k - 1]
            if (m[i] == m[k]) k++
            fail[i] = k
        }
        var matched = 0
        var count = 0
        while (true) {
            val b = input.read()
            if (b < 0) return false
            if (++readSinceCheck >= CHECK_EVERY) {
                readSinceCheck = 0
                checkCancelled()
            }
            if (sink != null) {
                sink.write(b)
                if (++count > limit) return false
            }
            val byte = b.toByte()
            while (matched > 0 && m[matched] != byte) matched = fail[matched - 1]
            if (m[matched] == byte) matched++
            if (matched == m.size) return true
        }
    }

    private companion object {
        val HREF = Regex("""href\s*=\s*["']([^"']+)["']""")
        val ID = Regex("""\bid\s*=\s*["']([^"']+)["']""")
        const val MAX_COVERPAGE = 8 * 1024
        const val MAX_TAG = 2 * 1024
        /** ~15 MB of image. */
        const val MAX_BASE64 = 20 * 1024 * 1024
        const val CHECK_EVERY = 256 * 1024
    }
}
