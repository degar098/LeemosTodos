package dev.edgardeleonortega.leemostodos.data.storage

import java.io.BufferedInputStream
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.ByteBuffer
import java.nio.CharBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

/** Text split into small blocks, ready to display. */
data class TextContent(
    val blocks: List<String>,
    val truncated: Boolean,
)

/**
 * Reads .txt files guessing the encoding: BOM (UTF-8 / UTF-16), then UTF-8, then Windows-1252
 * (common for Spanish text saved on Windows).
 *
 * Streams line by line, so only the displayed blocks are kept in memory.
 */
object TextDecoder {

    /** ~24 MB in memory, thousands of pages. */
    private const val MAX_CHARS = 12_000_000L
    private const val MAX_BLOCK_CHARS = 3_000
    /** How much of the start is checked to choose between UTF-8 and Windows-1252. */
    private const val SNIFF_BYTES = 256 * 1024
    private const val BUFFER = 64 * 1024

    fun load(input: InputStream): TextContent {
        val stream = BufferedInputStream(input, BUFFER)
        stream.mark(SNIFF_BYTES + 1)
        val head = ByteArray(SNIFF_BYTES)
        val headSize = stream.readUpTo(head)
        stream.reset()

        val (charset, bomSize) = detect(head, headSize)
        stream.skipFully(bomSize)

        val decoder = charset.newDecoder()
            .onMalformedInput(CodingErrorAction.REPLACE)
            .onUnmappableCharacter(CodingErrorAction.REPLACE)
        val reader = BufferedReader(InputStreamReader(stream, decoder), BUFFER)

        val blocks = ArrayList<String>()
        var chars = 0L
        var truncated = false
        while (true) {
            val line = reader.readLine() ?: break // handles \n, \r\n and \r
            if (chars + line.length > MAX_CHARS) {
                truncated = true
                break
            }
            chars += line.length
            addLine(blocks, line)
        }
        // Drop trailing blank lines.
        while (blocks.size > 1 && blocks.last().isBlank()) blocks.removeAt(blocks.lastIndex)
        return TextContent(blocks = blocks, truncated = truncated)
    }

    /** Charset and BOM length, if any. */
    private fun detect(bytes: ByteArray, size: Int): Pair<Charset, Int> {
        fun bom(vararg b: Int) = size >= b.size && b.indices.all { bytes[it] == b[it].toByte() }
        return when {
            bom(0xEF, 0xBB, 0xBF) -> Charsets.UTF_8 to 3
            bom(0xFF, 0xFE) -> Charsets.UTF_16LE to 2
            bom(0xFE, 0xFF) -> Charsets.UTF_16BE to 2
            looksLikeUtf8(bytes, size) -> Charsets.UTF_8 to 0
            else -> Charset.forName("windows-1252") to 0
        }
    }

    /** Tolerates a char cut in half at the end of the sample. */
    private fun looksLikeUtf8(bytes: ByteArray, size: Int): Boolean {
        val decoder = Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
        val input = ByteBuffer.wrap(bytes, 0, size)
        val output = CharBuffer.allocate(8 * 1024)
        while (true) {
            val result = decoder.decode(input, output, false)
            if (result.isError) return false
            if (result.isOverflow) {
                output.clear()
                continue
            }
            return true // underflow: all consumed (leftover is a partial char)
        }
    }

    /**
     * One line per block. Very long lines are split on spaces so the LazyColumn doesn't have to
     * measure one giant Text.
     */
    private fun addLine(blocks: MutableList<String>, line: String) {
        if (line.length <= MAX_BLOCK_CHARS) {
            blocks += line
            return
        }
        var start = 0
        while (start < line.length) {
            var end = minOf(start + MAX_BLOCK_CHARS, line.length)
            if (end < line.length) {
                val space = line.lastIndexOf(' ', end)
                if (space > start) end = space + 1
            }
            blocks += line.substring(start, end)
            start = end
        }
    }

    private fun InputStream.readUpTo(buffer: ByteArray): Int {
        var total = 0
        while (total < buffer.size) {
            val n = read(buffer, total, buffer.size - total)
            if (n < 0) break
            total += n
        }
        return total
    }

    private fun InputStream.skipFully(count: Int) {
        var left = count.toLong()
        while (left > 0) {
            val skipped = skip(left)
            if (skipped <= 0) {
                if (read() < 0) return
                left--
            } else {
                left -= skipped
            }
        }
    }
}
