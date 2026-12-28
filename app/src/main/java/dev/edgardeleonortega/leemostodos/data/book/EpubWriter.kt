package dev.edgardeleonortega.leemostodos.data.book

import java.io.InputStream
import java.io.ByteArrayInputStream
import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.i18n.tr
import android.net.Uri
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** [path] is unencoded and relative to the chapters ("images/photo 1.png"). */
class EpubImage(val path: String, val mediaType: String, val open: () -> InputStream) {
    /** FB2 images are already in memory (they come inside the XML). */
    constructor(path: String, bytes: ByteArray, mediaType: String) : this(path, mediaType, { ByteArrayInputStream(bytes) })
}

/** Book ready to be packaged as an EPUB (built from FB2 and DOCX). */
class BookContent(
    val title: String?,
    val author: String?,
    val language: String?,
    /** Full HTML documents. */
    val chapters: List<String>,
    val images: List<EpubImage>,
    val toc: List<TocEntry>,
)

/**
 * Minimal EPUB 3 for Readium: HTML chapters, images and a nav.xhtml TOC.
 * Chapters sit next to the images/ folder.
 */
object EpubWriter {

    fun chapterFileName(index: Int) = "chapter-$index.html"

    /** Each path segment encoded, ready for src/href. */
    fun hrefFor(path: String): String = path.split('/').joinToString("/") { Uri.encode(it) }

    fun write(target: File, book: BookContent, fallbackTitle: String, identifier: String) {
        val title = book.title?.takeIf { it.isNotBlank() } ?: fallbackTitle
        val chapters = book.chapters.ifEmpty { listOf(emptyChapter(title)) }
        ZipOutputStream(BufferedOutputStream(FileOutputStream(target))).use { zip ->
            // The spec requires "mimetype" first and uncompressed.
            val mime = "application/epub+zip".toByteArray(Charsets.US_ASCII)
            zip.putNextEntry(
                ZipEntry("mimetype").apply {
                    method = ZipEntry.STORED
                    size = mime.size.toLong()
                    compressedSize = mime.size.toLong()
                    crc = CRC32().apply { update(mime) }.value
                },
            )
            zip.write(mime)
            zip.closeEntry()

            zip.putText("META-INF/container.xml", CONTAINER)
            chapters.forEachIndexed { index, html -> zip.putText("OEBPS/${chapterFileName(index)}", html) }
            val written = HashSet<String>()
            val images = book.images.filter { written.add(it.path) }
            images.forEach { image ->
                zip.putNextEntry(ZipEntry("OEBPS/${image.path}"))
                // Streamed so a DOCX full of photos never sits in memory whole.
                image.open().use { it.copyTo(zip) }
                zip.closeEntry()
            }
            zip.putText("OEBPS/nav.xhtml", navDocument(title, book.toc, chapters.size))
            zip.putText("OEBPS/content.opf", packageDocument(title, book, identifier, chapters.size, images))
        }
    }

    private fun packageDocument(
        title: String,
        book: BookContent,
        identifier: String,
        chapterCount: Int,
        images: List<EpubImage>,
    ): String = buildString {
        append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        append("<package xmlns=\"http://www.idpf.org/2007/opf\" version=\"3.0\" unique-identifier=\"uid\">\n")
        append("<metadata xmlns:dc=\"http://purl.org/dc/elements/1.1/\">\n")
        append("<dc:identifier id=\"uid\">${escape(identifier)}</dc:identifier>\n")
        append("<dc:title>${escape(title)}</dc:title>\n")
        book.author?.takeIf { it.isNotBlank() }?.let { append("<dc:creator>${escape(it)}</dc:creator>\n") }
        append("<dc:language>${escape(book.language?.takeIf { it.isNotBlank() } ?: "es")}</dc:language>\n")
        append("<meta property=\"dcterms:modified\">2000-01-01T00:00:00Z</meta>\n")
        append("</metadata>\n<manifest>\n")
        append("<item id=\"nav\" href=\"nav.xhtml\" media-type=\"application/xhtml+xml\" properties=\"nav\"/>\n")
        for (i in 0 until chapterCount) {
            append("<item id=\"c$i\" href=\"${chapterFileName(i)}\" media-type=\"text/html\"/>\n")
        }
        images.forEachIndexed { i, image ->
            append("<item id=\"img$i\" href=\"${escape(hrefFor(image.path))}\" media-type=\"${escape(image.mediaType)}\"/>\n")
        }
        append("</manifest>\n<spine>\n")
        for (i in 0 until chapterCount) append("<itemref idref=\"c$i\"/>\n")
        append("</spine>\n</package>\n")
    }

    private fun navDocument(title: String, toc: List<TocEntry>, chapterCount: Int): String = buildString {
        append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        append("<html xmlns=\"http://www.w3.org/1999/xhtml\" xmlns:epub=\"http://www.idpf.org/2007/ops\">\n")
        append("<head><title>${escape(title)}</title></head>\n<body>\n<nav epub:type=\"toc\"><ol>\n")
        val entries = toc.filter { it.spineIndex in 0 until chapterCount }
            .ifEmpty { List(chapterCount) { TocEntry(if (chapterCount == 1) title else "Parte ${it + 1}", it, null, 0) } }
        var level = 0
        entries.forEachIndexed { index, entry ->
            // Depth can only grow one level at a time or the nested lists break.
            val depth = entry.depth.coerceIn(0, level + if (index == 0) 0 else 1)
            when {
                index == 0 -> Unit
                depth > level -> append("<ol>\n")
                else -> {
                    append("</li>\n")
                    repeat(level - depth) { append("</ol></li>\n") }
                }
            }
            level = depth
            val href = chapterFileName(entry.spineIndex) + (entry.fragment?.let { "#" + Uri.encode(it) } ?: "")
            append("<li><a href=\"${escape(href)}\">${escape(entry.title.ifBlank { tr(R.string.untitled) })}</a>")
        }
        append("</li>\n")
        repeat(level) { append("</ol></li>\n") }
        append("</ol></nav>\n</body>\n</html>\n")
    }

    private fun emptyChapter(title: String) =
        "<!DOCTYPE html><html><head><meta charset=\"utf-8\"/><title>${escape(title)}</title></head>" +
            "<body><p>${escape(tr(R.string.book_no_text))}</p></body></html>"

    private const val CONTAINER =
        "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n" +
            "<container version=\"1.0\" xmlns=\"urn:oasis:names:tc:opendocument:xmlns:container\">\n" +
            "<rootfiles><rootfile full-path=\"OEBPS/content.opf\" media-type=\"application/oebps-package+xml\"/></rootfiles>\n" +
            "</container>\n"

    private fun ZipOutputStream.putText(name: String, text: String) {
        putNextEntry(ZipEntry(name))
        write(text.toByteArray(Charsets.UTF_8))
        closeEntry()
    }

    /**
     * Link targets copied from a document into generated HTML: web and mail links, or relative ones
     * inside the book. Anything else (javascript:, data:, file:, intent:...) is dropped so a crafted
     * DOCX or FB2 can't put script into the reader.
     */
    fun safeHref(href: String): String? {
        // Browsers ignore control chars and spaces inside a scheme ("java\tscript:"), so check without them.
        val compact = href.filter { it > ' ' }
        val scheme = SCHEME.find(compact)?.groupValues?.get(1)?.lowercase() ?: return href.trim().ifEmpty { null }
        return if (scheme in SAFE_SCHEMES) href.trim() else null
    }

    private val SCHEME = Regex("^([A-Za-z][A-Za-z0-9+.-]*):")
    private val SAFE_SCHEMES = setOf("http", "https", "mailto")

    fun escape(text: String): String {
        val sb = StringBuilder(text.length + 16)
        for (c in text) {
            when (c) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&#39;")
                else -> if (c.code >= 0x20 || c == '\n' || c == '\t' || c == '\r') sb.append(c)
            }
        }
        return sb.toString()
    }

    /** Sniffs the image type from magic bytes when the file doesn't say. */
    fun guessImageType(bytes: ByteArray): String = when {
        bytes.size > 3 && bytes[0] == 0x89.toByte() && bytes[1] == 'P'.code.toByte() -> "image/png"
        bytes.size > 3 && bytes[0] == 'G'.code.toByte() && bytes[1] == 'I'.code.toByte() -> "image/gif"
        bytes.size > 11 && String(bytes, 8, 4, Charsets.US_ASCII) == "WEBP" -> "image/webp"
        bytes.size > 2 && bytes[0] == 'B'.code.toByte() && bytes[1] == 'M'.code.toByte() -> "image/bmp"
        else -> "image/jpeg"
    }
}
