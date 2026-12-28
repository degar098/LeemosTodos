package dev.edgardeleonortega.leemostodos.data.cover

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.util.Base64
import android.util.Xml
import dev.edgardeleonortega.leemostodos.data.comic.NaturalOrder
import dev.edgardeleonortega.leemostodos.data.epub.EpubFiles
import dev.edgardeleonortega.leemostodos.data.comic.ArchiveData
import dev.edgardeleonortega.leemostodos.domain.model.DocumentFormat
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import me.zhanghai.android.libarchive.Archive
import me.zhanghai.android.libarchive.ArchiveEntry
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.util.zip.ZipInputStream

/**
 * Pulls a cover out of each format:
 * - PDF: render page 1.
 * - CBZ/CBR: the image named like a cover, otherwise the first in natural order.
 * - EPUB: the cover declared in the .opf.
 * - FB2: the <coverpage> image, base64 inside the XML.
 * - DOCX/XLSX/PPTX: docProps/thumbnail.* when present.
 * - TXT: none.
 *
 * Returns a bitmap about [TARGET_WIDTH] px wide, or null.
 */
object CoverExtractor {

    const val TARGET_WIDTH = 300

    private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp")
    private val COVER_HINTS = listOf("cover", "portada", "front")
    private const val BUFFER_SIZE = 64 * 1024

    suspend fun extract(context: Context, uri: Uri, format: DocumentFormat): Bitmap? = when (format) {
        DocumentFormat.PDF -> pdf(context, uri)
        DocumentFormat.CBR, DocumentFormat.CBZ -> comic(context, uri)
        DocumentFormat.EPUB -> epub(context, uri)
        DocumentFormat.FB2 -> fb2(context, uri)
        DocumentFormat.DOCX, DocumentFormat.XLSX, DocumentFormat.PPTX -> office(context, uri)
        DocumentFormat.TXT -> null
    }

    private fun pdf(context: Context, uri: Uri): Bitmap? {
        val fd = context.contentResolver.openFileDescriptor(uri, "r") ?: return null
        // PdfRenderer owns the descriptor and closes it.
        val renderer = try {
            PdfRenderer(fd)
        } catch (e: Exception) {
            runCatching { fd.close() }
            return null // password, broken, or not seekable (some cloud providers)
        }
        try {
            if (renderer.pageCount == 0) return null
            val page = renderer.openPage(0)
            try {
                val width = TARGET_WIDTH
                val height = (width.toLong() * page.height / page.width.coerceAtLeast(1))
                    .toInt().coerceIn(1, width * 3)
                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                bitmap.eraseColor(Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                return bitmap
            } finally {
                page.close()
            }
        } finally {
            renderer.close()
        }
    }

    /**
     * Single pass that only reads an entry's data if it beats the current candidate. Comics are
     * almost always in order, so in practice only page 1 gets decompressed.
     */
    private suspend fun comic(context: Context, uri: Uri): Bitmap? {
        val pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: return null
        var bestName: String? = null
        var bestIsHint = false
        var bestBytes: ByteArray? = null

        pfd.use {
            val archive = Archive.readNew()
            try {
                Archive.setCharset(archive, "UTF-8".toByteArray())
                Archive.readSupportFilterAll(archive)
                Archive.readSupportFormatAll(archive)
                Archive.readOpenFd(archive, pfd.fd, BUFFER_SIZE.toLong())

                while (true) {
                    currentCoroutineContext().ensureActive()
                    val entry = Archive.readNextHeader(archive)
                    if (entry == 0L) break
                    val path = ArchiveEntry.pathnameUtf8(entry)
                        ?: ArchiveEntry.pathname(entry)?.toString(Charsets.UTF_8)
                        ?: continue
                    if (ArchiveEntry.filetype(entry) != ArchiveEntry.AE_IFREG || !isImage(path)) continue

                    val isHint = hasCoverHint(path)
                    val current = bestName
                    val isBetter = current == null ||
                        (isHint && !bestIsHint) ||
                        (isHint == bestIsHint && NaturalOrder.compare(path, current) < 0)
                    if (!isBetter) continue

                    bestBytes = ArchiveData.readBytes(archive, context.cacheDir)
                    bestName = path
                    bestIsHint = isHint
                }
            } finally {
                Archive.free(archive)
            }
        }
        return bestBytes?.let(::decodeScaled)
    }

    /**
     * EPUB generators declare covers in different ways, so try in order:
     * 1. Image flagged in the .opf (EPUB 3 properties="cover-image", EPUB 2 <meta name="cover">).
     * 2. Cover page (<meta name="cover"> pointing to XHTML, or <guide><reference type="cover">),
     *    then its first image.
     * 3. An image with "cover" in its name.
     * 4. First image of the first spine item.
     * 5. First image in the book.
     *
     * Read with libarchive because it accepts zips java.util.zip rejects.
     */
    private suspend fun epub(context: Context, uri: Uri): Bitmap? {
        val meta = collectEntries(context, uri, wanted = { name ->
            name.equals("META-INF/container.xml", ignoreCase = true) || name.endsWith(".opf", ignoreCase = true)
        })
        val opfPath = meta.findIgnoringCase("META-INF/container.xml")?.let(::parseContainer)
            ?: meta.keys.firstOrNull { it.endsWith(".opf", ignoreCase = true) }
            ?: return null
        val opfXml = meta.findIgnoringCase(opfPath) ?: return null
        val opf = parseOpf(opfXml, baseDir = opfPath.substringBeforeLast('/', ""))

        var imagePath = opf.coverImage
        if (imagePath == null) {
            val page = opf.coverPage ?: opf.firstPage
            if (page != null) {
                val html = collectEntries(context, uri, maxCount = 1, wanted = { it.equals(page, ignoreCase = true) })
                    .values.firstOrNull()
                imagePath = html?.let { findFirstImage(it.toString(Charsets.UTF_8), page.substringBeforeLast('/', "")) }
            }
        }
        imagePath = imagePath ?: opf.namedCoverImage ?: opf.firstImage ?: return null

        val target = imagePath
        val bytes = collectEntries(context, uri, maxCount = 1, wanted = { it.equals(target, ignoreCase = true) })
            .values.firstOrNull() ?: return null
        return decodeScaled(bytes)
    }

    private fun parseContainer(xml: ByteArray): String? {
        val parser = newParser(ByteArrayInputStream(xml))
        while (parser.next() != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType == XmlPullParser.START_TAG && parser.localName() == "rootfile") {
                return parser.attr("full-path")
            }
        }
        return null
    }

    private class OpfCoverInfo(
        val coverImage: String?,
        val coverPage: String?,
        val namedCoverImage: String?,
        val firstPage: String?,
        val firstImage: String?,
    )

    private class ManifestItem(val id: String, val path: String, val mediaType: String?, val properties: String?) {
        val isImage: Boolean get() = mediaType?.startsWith("image/") == true
    }

    private fun parseOpf(xml: ByteArray, baseDir: String): OpfCoverInfo {
        val parser = newParser(ByteArrayInputStream(xml))
        var coverId: String? = null
        var guideCover: String? = null
        val items = mutableListOf<ManifestItem>()
        val spineIds = mutableListOf<String>()

        while (parser.next() != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType != XmlPullParser.START_TAG) continue
            when (parser.localName()) {
                "meta" -> {
                    if (parser.attr("name") == "cover") coverId = parser.attr("content")
                }
                "item" -> {
                    val id = parser.attr("id")
                    val href = parser.attr("href")
                    if (id != null && href != null) {
                        items += ManifestItem(
                            id = id,
                            path = EpubFiles.resolvePath(baseDir, href),
                            mediaType = parser.attr("media-type"),
                            properties = parser.attr("properties"),
                        )
                    }
                }
                "itemref" -> {
                    parser.attr("idref")?.let { spineIds += it }
                }
                "reference" -> {
                    if (parser.attr("type")?.equals("cover", ignoreCase = true) == true) {
                        parser.attr("href")?.let { guideCover = EpubFiles.resolvePath(baseDir, it) }
                    }
                }
            }
        }

        val byId = items.associateBy { it.id }
        val metaCover = coverId?.let { byId[it] }
        return OpfCoverInfo(
            coverImage = items.firstOrNull { it.isImage && it.properties?.split(' ')?.contains("cover-image") == true }?.path
                ?: metaCover?.takeIf { it.isImage }?.path,
            // Some generators point <meta name="cover"> at the XHTML page instead of the image.
            coverPage = metaCover?.takeIf { !it.isImage }?.path ?: guideCover,
            namedCoverImage = items.firstOrNull { item ->
                item.isImage && (item.id.contains("cover", ignoreCase = true) ||
                    item.path.substringAfterLast('/').contains("cover", ignoreCase = true))
            }?.path,
            firstPage = spineIds.firstOrNull()?.let { byId[it]?.path },
            firstImage = items.firstOrNull { it.isImage }?.path,
        )
    }

    private val IMG_SRC = Regex("<img\\b[^>]*?\\bsrc\\s*=\\s*[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
    private val SVG_IMAGE_HREF = Regex("<image\\b[^>]*?href\\s*=\\s*[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)

    /** <img src> or <svg><image href>. */
    private fun findFirstImage(html: String, pageDir: String): String? {
        val match = listOfNotNull(IMG_SRC.find(html), SVG_IMAGE_HREF.find(html))
            .minByOrNull { it.range.first } ?: return null
        return EpubFiles.resolvePath(pageDir, match.groupValues[1])
    }

    private suspend fun fb2(context: Context, uri: Uri): Bitmap? {
        // Byte scanner first (fast, survives broken XML), then the XML parser.
        val context2 = currentCoroutineContext()
        val base64 = withFb2Stream(context, uri) { input ->
            Fb2CoverScanner(input) { context2.ensureActive() }.findCoverBase64()
        }
        val bytes = base64?.let { runCatching { Base64.decode(it, Base64.DEFAULT) }.getOrNull() }
            ?: runCatching { withFb2Stream(context, uri) { parseFb2Cover(it) } }.getOrNull()
        return bytes?.let(::decodeScaled)
    }

    /** Handles .fb2.zip too. */
    private suspend fun <T> withFb2Stream(context: Context, uri: Uri, block: suspend (InputStream) -> T?): T? {
        val raw = context.contentResolver.openInputStream(uri) ?: return null
        BufferedInputStream(raw, BUFFER_SIZE).use { input ->
            input.mark(4)
            val signature = ByteArray(2)
            val read = input.read(signature)
            input.reset()
            val isZip = read == 2 && signature[0] == 'P'.code.toByte() && signature[1] == 'K'.code.toByte()
            if (!isZip) return block(input)
            val zip = ZipInputStream(input)
            var entry = zip.nextEntry
            while (entry != null && !entry.name.endsWith(".fb2", ignoreCase = true)) entry = zip.nextEntry
            if (entry == null) return null
            return block(zip)
        }
    }

    private suspend fun parseFb2Cover(input: InputStream): ByteArray? {
        val parser = newParser(input) // picks up the encoding (UTF-8, windows-1251...) from the XML header
        var coverId: String? = null
        var inCoverPage = false
        var events = 0
        while (parser.next() != XmlPullParser.END_DOCUMENT) {
            if (++events % 2000 == 0) currentCoroutineContext().ensureActive()
            when (parser.eventType) {
                XmlPullParser.START_TAG -> when (parser.localName()) {
                    "coverpage" -> inCoverPage = true
                    "image" -> if (inCoverPage && coverId == null) {
                        coverId = parser.attr("href")?.removePrefix("#")
                    }
                    "binary" -> if (coverId != null && parser.attr("id") == coverId) {
                        val base64 = parser.nextText().filterNot { it.isWhitespace() }
                        return runCatching { Base64.decode(base64, Base64.DEFAULT) }.getOrNull()
                    }
                }
                XmlPullParser.END_TAG -> if (parser.localName() == "coverpage") inCoverPage = false
            }
        }
        return null
    }

    private suspend fun office(context: Context, uri: Uri): Bitmap? {
        val bytes = collectEntries(context, uri, maxCount = 1, wanted = { name ->
            val lower = name.lowercase()
            lower.startsWith("docprops/thumbnail.") && lower.substringAfterLast('.') in IMAGE_EXTENSIONS
        }).values.firstOrNull() ?: return null
        return decodeScaled(bytes)
    }

    /** Returns the contents of the entries matching [wanted], stopping after [maxCount]. */
    private suspend fun collectEntries(
        context: Context,
        uri: Uri,
        maxCount: Int = Int.MAX_VALUE,
        wanted: (String) -> Boolean,
    ): Map<String, ByteArray> {
        val result = LinkedHashMap<String, ByteArray>()
        val pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: return result
        pfd.use {
            val archive = Archive.readNew()
            try {
                Archive.setCharset(archive, "UTF-8".toByteArray())
                Archive.readSupportFilterAll(archive)
                Archive.readSupportFormatAll(archive)
                Archive.readOpenFd(archive, pfd.fd, BUFFER_SIZE.toLong())
                while (result.size < maxCount) {
                    currentCoroutineContext().ensureActive()
                    val entry = Archive.readNextHeader(archive)
                    if (entry == 0L) break
                    if (ArchiveEntry.filetype(entry) != ArchiveEntry.AE_IFREG) continue
                    val name = ArchiveEntry.pathnameUtf8(entry)
                        ?: ArchiveEntry.pathname(entry)?.toString(Charsets.UTF_8)
                        ?: continue
                    if (wanted(name)) result[name] = ArchiveData.readBytes(archive, context.cacheDir)
                }
            } finally {
                Archive.free(archive)
            }
        }
        return result
    }

    private fun Map<String, ByteArray>.findIgnoringCase(name: String): ByteArray? =
        get(name) ?: entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value

    private fun decodeScaled(bytes: ByteArray): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (bounds.outWidth / (sample * 2) >= TARGET_WIDTH) sample *= 2
        val decoded = BitmapFactory.decodeByteArray(
            bytes, 0, bytes.size,
            BitmapFactory.Options().apply { inSampleSize = sample },
        ) ?: return null

        if (decoded.width <= TARGET_WIDTH * 3 / 2) return decoded
        val height = (decoded.height.toLong() * TARGET_WIDTH / decoded.width).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(decoded, TARGET_WIDTH, height, true)
    }

    private fun isImage(path: String): Boolean {
        val name = path.substringAfterLast('/').substringAfterLast('\\')
        if (name.startsWith(".") || path.contains("__MACOSX")) return false
        return name.substringAfterLast('.', "").lowercase() in IMAGE_EXTENSIONS
    }

    private fun hasCoverHint(path: String): Boolean {
        val name = path.substringAfterLast('/').substringAfterLast('\\').lowercase()
        return COVER_HINTS.any { it in name }
    }

    private fun newParser(input: InputStream): XmlPullParser =
        Xml.newPullParser().apply {
            setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            // Relaxed mode: lots of EPUB/FB2 files use HTML entities (&nbsp;) that strict XML
            // rejects.
            runCatching { setFeature("http://xmlpull.org/v1/doc/features.html#relaxed", true) }
            setInput(input, null)
        }

    private fun XmlPullParser.localName(): String = name.substringAfter(':')

    /** Ignores the prefix: "xlink:href" and "l:href" both match "href". */
    private fun XmlPullParser.attr(localName: String): String? {
        for (i in 0 until attributeCount) {
            if (getAttributeName(i).substringAfter(':') == localName) return getAttributeValue(i)
        }
        return null
    }
}
