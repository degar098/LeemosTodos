package dev.edgardeleonortega.leemostodos.data.storage

import java.text.Normalizer
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** Match in block [block], range [start, end). */
data class TextMatch(val block: Int, val start: Int, val end: Int)

/**
 * Case- and accent-insensitive TXT search ("cancion" finds "Canción"). Each char is folded
 * (lowercase, no accent) without changing the text length, so match offsets map straight back
 * onto the original.
 */
object TextSearch {

    suspend fun find(blocks: List<String>, query: String, limit: Int): List<TextMatch> {
        val needle = fold(query.trim())
        if (needle.isEmpty()) return emptyList()
        val out = ArrayList<TextMatch>()
        var scanned = 0
        for ((index, block) in blocks.withIndex()) {
            if (block.length < needle.length) continue
            val hay = fold(block)
            var from = 0
            while (true) {
                val at = hay.indexOf(needle, from)
                if (at < 0) break
                out += TextMatch(index, at, at + needle.length)
                if (out.size >= limit) return out
                from = at + needle.length
            }
            scanned += block.length
            if (scanned > CHECK_EVERY) {
                scanned = 0
                currentCoroutineContext().ensureActive()
            }
        }
        return out
    }

    /** Same length as the input. */
    fun fold(text: String): String {
        val chars = CharArray(text.length)
        for (i in text.indices) chars[i] = foldChar(text[i])
        return String(chars)
    }

    private fun foldChar(c: Char): Char {
        if (c.code < 128) return c.lowercaseChar()
        if (c.code < TABLE_SIZE) return TABLE[c.code]
        return c.lowercaseChar()
    }

    /** Lookup table for Latin (á, ñ, ü, ç, ø...), fast on big texts. */
    private const val TABLE_SIZE = 0x250
    private val TABLE = CharArray(TABLE_SIZE) { code ->
        val lower = code.toChar().lowercaseChar()
        val base = Normalizer.normalize(lower.toString(), Normalizer.Form.NFD).firstOrNull() ?: lower
        if (base.code < 128 || base.isLetter()) base else lower
    }

    private const val CHECK_EVERY = 256 * 1024
}
