package dev.edgardeleonortega.leemostodos.data.storage

import android.content.ContentResolver
import android.net.Uri
import dev.edgardeleonortega.leemostodos.domain.model.DocumentFormat
import java.io.BufferedInputStream
import java.io.InputStream
import java.util.zip.ZipInputStream

/**
 * Detection order:
 * 1. File extension (fast, almost always right).
 * 2. Content: magic bytes, and for zips, the entries inside.
 * 3. MIME type reported by the provider.
 */
object FormatDetector {

    private const val HEADER_SIZE = 512
    private const val MAX_ZIP_ENTRIES_TO_SCAN = 60

    private val PDF_MAGIC = "%PDF".toByteArray()
    private val RAR_MAGIC = byteArrayOf(0x52, 0x61, 0x72, 0x21, 0x1A, 0x07)
    private val ZIP_MAGIC = byteArrayOf(0x50, 0x4B, 0x03, 0x04)

    private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "avif")

    fun detect(
        resolver: ContentResolver,
        uri: Uri,
        displayName: String?,
        mimeType: String?,
    ): DocumentFormat? {
        DocumentFormat.fromFileName(displayName)?.let { return it }
        sniff(resolver, uri)?.let { return it }
        return DocumentFormat.fromMimeType(mimeType)
    }

    private fun sniff(resolver: ContentResolver, uri: Uri): DocumentFormat? = runCatching {
        resolver.openInputStream(uri)?.use { raw ->
            val input = BufferedInputStream(raw)
            input.mark(HEADER_SIZE)
            val header = ByteArray(HEADER_SIZE)
            val read = input.readFully(header)
            input.reset()
            when {
                header.startsWith(PDF_MAGIC, read) -> DocumentFormat.PDF
                header.startsWith(RAR_MAGIC, read) -> DocumentFormat.CBR
                header.startsWith(ZIP_MAGIC, read) -> sniffZip(input)
                else -> sniffText(header, read)
            }
        }
    }.getOrNull()

    /** DOCX, XLSX, PPTX, EPUB and CBZ are all zips; tell them apart by their contents. */
    private fun sniffZip(input: InputStream): DocumentFormat? {
        var images = 0
        ZipInputStream(input).use { zip ->
            var scanned = 0
            while (scanned < MAX_ZIP_ENTRIES_TO_SCAN) {
                val entry = zip.nextEntry ?: break
                scanned++
                val name = entry.name.lowercase()
                when {
                    name == "mimetype" -> {
                        // "mimetype" is ~20 bytes; never read more, whatever the entry header
                        // claims.
                        val head = ByteArray(64)
                        var n = 0
                        while (n < head.size) {
                            val r = zip.read(head, n, head.size - n)
                            if (r <= 0) break
                            n += r
                        }
                        val mime = String(head, 0, n, Charsets.US_ASCII).trim()
                        if (mime == "application/epub+zip") return DocumentFormat.EPUB
                    }
                    name.startsWith("word/") -> return DocumentFormat.DOCX
                    name.startsWith("xl/") -> return DocumentFormat.XLSX
                    name.startsWith("ppt/") -> return DocumentFormat.PPTX
                    name.endsWith(".fb2") -> return DocumentFormat.FB2 // .fb2.zip
                    name.substringAfterLast('.') in IMAGE_EXTENSIONS -> images++
                }
            }
        }
        return if (images > 0) DocumentFormat.CBZ else null
    }

    private fun sniffText(header: ByteArray, read: Int): DocumentFormat? {
        if (read <= 0) return null
        val text = String(header, 0, read, Charsets.ISO_8859_1)
        if (text.contains("<FictionBook")) return DocumentFormat.FB2
        // No null bytes -> assume plain text (UTF-16 with BOM counts too).
        val isUtf16Bom = read >= 2 &&
            ((header[0] == 0xFF.toByte() && header[1] == 0xFE.toByte()) ||
                (header[0] == 0xFE.toByte() && header[1] == 0xFF.toByte()))
        val hasNull = (0 until read).any { header[it] == 0.toByte() }
        return if (isUtf16Bom || !hasNull) DocumentFormat.TXT else null
    }

    private fun ByteArray.startsWith(prefix: ByteArray, length: Int): Boolean {
        if (length < prefix.size) return false
        return prefix.indices.all { this[it] == prefix[it] }
    }

    /** Returns the number of bytes read. */
    private fun InputStream.readFully(buffer: ByteArray): Int {
        var total = 0
        while (total < buffer.size) {
            val n = read(buffer, total, buffer.size - total)
            if (n < 0) break
            total += n
        }
        return total
    }
}
