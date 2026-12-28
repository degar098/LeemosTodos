package dev.edgardeleonortega.leemostodos.data.fb2

import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.i18n.tr
import android.content.Context
import android.net.Uri
import android.util.Base64
import android.util.Xml
import dev.edgardeleonortega.leemostodos.data.book.BookContent
import dev.edgardeleonortega.leemostodos.data.book.EpubImage
import dev.edgardeleonortega.leemostodos.data.book.EpubWriter
import dev.edgardeleonortega.leemostodos.data.book.TocEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest
import java.util.zip.ZipInputStream

/**
 * FB2 (FictionBook) converted to an EPUB for Readium.
 *
 * An FB2 is one XML file: a description (title, author, cover), one or more <body> elements with
 * nested <section>s, and base64 images in <binary>. Here:
 * - level 1 and 2 sections start a new chapter;
 * - deeper sections stay inside it with an anchor for the TOC;
 * - <body name="notes"> becomes a "Notes" chapter and note links point there;
 * - images go to images/<id>.
 */
class Fb2Book private constructor(
    private val chapters: List<String>,
    private val images: Map<String, Fb2Image>,
    private val toc: List<TocEntry>,
    /** From <title-info>; null when missing. */
    val title: String?,
    val author: String?,
    val language: String?,
) {

    class Fb2Image(val contentType: String?, val bytes: ByteArray)

    private fun writeEpub(target: File, fallbackTitle: String, identifier: String) {
        val content = BookContent(
            title = title,
            author = author,
            language = language,
            chapters = chapters,
            images = images.map { (id, image) ->
                EpubImage(
                    path = IMAGES_DIR + id,
                    bytes = image.bytes,
                    mediaType = image.contentType ?: EpubWriter.guessImageType(image.bytes),
                )
            },
            toc = toc,
        )
        EpubWriter.write(target, content, fallbackTitle, identifier)
    }

    companion object {
        private const val IMAGES_DIR = "images/"

        private const val EPUB_CACHE_DIR = "fb2epub"
        private const val MAX_CACHED_BOOKS = 3
        /** Bump when the conversion changes so stale cached EPUBs aren't used. */
        private const val CONVERSION_VERSION = 2

        /** Readium can't read FB2, so it gets this cached EPUB 3 (converted on first open). */
        suspend fun cachedEpub(context: Context, uri: Uri, sizeBytes: Long, fallbackTitle: String): File =
            withContext(Dispatchers.IO) {
                val dir = File(context.cacheDir, EPUB_CACHE_DIR).apply { mkdirs() }
                val key = MessageDigest.getInstance("SHA-1")
                    .digest("$uri|$sizeBytes|v$CONVERSION_VERSION".toByteArray())
                    .joinToString("") { "%02x".format(it) }
                val file = File(dir, "$key.epub")
                if (!file.exists() || file.length() == 0L) {
                    val book = open(context, uri)
                    val temp = File(dir, "$key.tmp")
                    try {
                        book.writeEpub(temp, fallbackTitle, identifier = "urn:leemostodos:fb2:$key")
                        if (!temp.renameTo(file)) throw IOException(tr(R.string.err_save_fb2))
                    } finally {
                        temp.delete()
                    }
                }
                file.setLastModified(System.currentTimeMillis())
                dir.listFiles { f -> f.name.endsWith(".epub") }
                    ?.sortedByDescending { it.lastModified() }
                    ?.drop(MAX_CACHED_BOOKS)
                    ?.forEach { it.delete() }
                file
            }

        private suspend fun open(context: Context, uri: Uri): Fb2Book = withContext(Dispatchers.IO) {
            val raw = context.contentResolver.openInputStream(uri) ?: throw IOException(tr(R.string.err_read_file))
            BufferedInputStream(raw, 64 * 1024).use { input ->
                // may be zipped (.fb2.zip)
                input.mark(4)
                val signature = ByteArray(2)
                val read = input.read(signature)
                input.reset()
                val isZip = read == 2 && signature[0] == 'P'.code.toByte() && signature[1] == 'K'.code.toByte()

                val xml: InputStream = if (isZip) {
                    val zip = ZipInputStream(input)
                    var entry = zip.nextEntry
                    while (entry != null && !entry.name.endsWith(".fb2", ignoreCase = true)) entry = zip.nextEntry
                    entry ?: throw IOException(tr(R.string.err_zip_no_fb2))
                    zip
                } else input

                Fb2Converter().convert(xml)
            }
        }

        /** FB2 has no CSS of its own; the reader theme goes on top of this. */
        private const val BASE_CSS = """
h1, h2, h3, h4 { text-align: center; margin: 1.2em 0 0.8em 0; }
p { text-indent: 1.5em; margin: 0 0 0.35em 0; text-align: justify; }
p.empty { text-indent: 0; }
p.subtitle { text-indent: 0; text-align: center; font-weight: bold; margin: 1em 0 0.5em 0; }
blockquote { margin: 1em 0 1em 2em; font-style: italic; }
blockquote.epigraph { margin-left: 30%; }
p.author { text-align: right; font-style: normal; font-weight: bold; text-indent: 0; }
.poem { margin: 1em 0 1em 2em; }
.stanza { margin-bottom: 0.8em; }
p.verse { text-indent: 0; text-align: left; margin: 0; }
.image { text-align: center; margin: 1em 0; text-indent: 0; }
.cover img { max-height: 90vh; }
a.note { font-size: 0.75em; vertical-align: super; text-decoration: none; }
table { border-collapse: collapse; margin: 1em auto; }
td, th { border: 1px solid #8888; padding: 0.2em 0.4em; }
"""

        private fun wrapChapter(body: String): String =
            "<!DOCTYPE html><html><head><meta charset=\"utf-8\"/>" +
                "<style>$BASE_CSS</style></head><body>$body</body></html>"

        /** Single-pass FB2 -> HTML chapters. */
        private class Fb2Converter {
            private val chapters = mutableListOf<StringBuilder>()
            private val chapterHasContent = mutableListOf<Boolean>()
            private val toc = mutableListOf<TocEntry>()
            private val images = HashMap<String, Fb2Image>()
            private val idToChapter = HashMap<String, Int>()

            private var inDescription = false
            private var inTitleInfo = false
            private var bookTitle: String? = null
            private var language: String? = null
            private val authors = mutableListOf<MutableList<String>>() // one author = their name parts
            private var inCoverPage = false
            private var coverId: String? = null

            private var inBody = false
            private var mainBodyDone = false
            private var inNotesBody = false
            private var sectionDepth = 0
            private var anchorCounter = 0

            private var inTitle = false
            private var titleLevel = 1
            private var titleLines = 0
            private val titleText = StringBuilder()
            private var pendingToc: Pair<Int, String?>? = null // (depth, anchor) of the current section

            private val current: StringBuilder? get() = chapters.lastOrNull()
            private val currentIndex: Int get() = chapters.lastIndex

            suspend fun convert(input: InputStream): Fb2Book {
                val parser = Xml.newPullParser().apply {
                    setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
                    runCatching { setFeature("http://xmlpull.org/v1/doc/features.html#relaxed", true) }
                    setInput(input, null) // picks up the encoding from the header (UTF-8, windows-1251...)
                }

                var events = 0
                while (parser.next() != XmlPullParser.END_DOCUMENT) {
                    if (++events % 5000 == 0) currentCoroutineContext().ensureActive()
                    when (parser.eventType) {
                        XmlPullParser.START_TAG -> startTag(parser)
                        XmlPullParser.END_TAG -> endTag(parser.localName())
                        XmlPullParser.TEXT -> text(parser.text)
                    }
                }

                if (chapters.isEmpty()) throw IOException(tr(R.string.err_fb2_empty))
                return Fb2Book(
                    chapters = chapters.mapIndexed { index, html -> wrapChapter(resolveLinks(html.toString(), index)) },
                    images = images,
                    toc = toc,
                    title = bookTitle,
                    author = authors.map { it.joinToString(" ") }.filter { it.isNotBlank() }
                        .joinToString(", ").takeIf { it.isNotBlank() },
                    language = language,
                )
            }

            private fun startTag(parser: XmlPullParser) {
                val id = parser.attr("id")
                when (parser.localName()) {
                    "description" -> inDescription = true
                    "title-info" -> if (inDescription) inTitleInfo = true
                    // nextText() leaves the parser on the end tag, so these never reach endTag.
                    "book-title" -> if (inTitleInfo && bookTitle == null) bookTitle = parser.nextText().trim()
                    "lang" -> if (inTitleInfo && language == null) language = parser.nextText().trim()
                    "author" -> if (inTitleInfo) authors += mutableListOf<String>()
                    "first-name", "middle-name", "last-name", "nickname" -> if (inTitleInfo) {
                        val part = parser.nextText().trim()
                        if (part.isNotEmpty()) authors.lastOrNull()?.add(part)
                    }
                    "coverpage" -> inCoverPage = true
                    "binary" -> {
                        // base64 content; nextText() leaves the parser on </binary>.
                        val contentType = parser.attr("content-type")
                        val data = parser.nextText().filterNot { it.isWhitespace() }
                        val bytes = runCatching { Base64.decode(data, Base64.DEFAULT) }.getOrNull()
                        if (id != null && bytes != null) images[id] = Fb2Image(contentType, bytes)
                    }
                    "body" -> startBody(parser.attr("name"))
                    "section" -> startSection(id)
                    "image" -> image(parser.attr("href"))
                    "title" -> if (inBody) {
                        inTitle = true
                        titleLines = 0
                        titleText.clear()
                        titleLevel = (sectionDepth + 1).coerceIn(1, 4)
                        write("<h$titleLevel>")
                    }
                    "p" -> when {
                        !inBody -> Unit
                        inTitle -> if (titleLines++ > 0) {
                            write("<br/>")
                            titleText.append(' ')
                        }
                        else -> write("<p${idAttr(id)}>")
                    }
                    "subtitle" -> open("<p class=\"subtitle\"${idAttr(id)}>")
                    "empty-line" -> open("<p class=\"empty\">&#160;</p>")
                    "strong" -> open("<strong>")
                    "emphasis" -> open("<em>")
                    "strikethrough" -> open("<s>")
                    "sub" -> open("<sub>")
                    "sup" -> open("<sup>")
                    "code" -> open("<code>")
                    "epigraph" -> open("<blockquote class=\"epigraph\">")
                    "cite" -> open("<blockquote${idAttr(id)}>")
                    "text-author" -> open("<p class=\"author\">")
                    "poem" -> open("<div class=\"poem\"${idAttr(id)}>")
                    "stanza" -> open("<div class=\"stanza\">")
                    "v" -> open("<p class=\"verse\">")
                    "table" -> open("<table>")
                    "tr" -> open("<tr>")
                    "td" -> open("<td>")
                    "th" -> open("<th>")
                    "a" -> if (inBody) {
                        val href = parser.attr("href")?.let(EpubWriter::safeHref)
                        val isNote = parser.attr("type") == "note"
                        val hrefAttr = if (href != null) " href=\"${escape(href)}\"" else ""
                        write("<a$hrefAttr${if (isNote) " class=\"note\"" else ""}>")
                    }
                }
            }

            private fun endTag(name: String) {
                when (name) {
                    "description" -> inDescription = false
                    "title-info" -> inTitleInfo = false
                    "coverpage" -> inCoverPage = false
                    "body" -> {
                        inBody = false
                        inNotesBody = false
                        sectionDepth = 0
                    }
                    "section" -> sectionDepth--
                    "title" -> if (inBody && inTitle) {
                        inTitle = false
                        write("</h$titleLevel>")
                        val title = titleText.toString().replace(WHITESPACE, " ").trim()
                        pendingToc?.let { (depth, anchor) ->
                            if (title.isNotEmpty()) toc += TocEntry(title, currentIndex, anchor, depth)
                        }
                        pendingToc = null
                    }
                    "p" -> if (inBody && !inTitle) write("</p>")
                    "subtitle", "text-author", "v" -> close("</p>")
                    "strong" -> close("</strong>")
                    "emphasis" -> close("</em>")
                    "strikethrough" -> close("</s>")
                    "sub" -> close("</sub>")
                    "sup" -> close("</sup>")
                    "code" -> close("</code>")
                    "epigraph", "cite" -> close("</blockquote>")
                    "poem", "stanza" -> close("</div>")
                    "table" -> close("</table>")
                    "tr" -> close("</tr>")
                    "td" -> close("</td>")
                    "th" -> close("</th>")
                    "a" -> close("</a>")
                }
            }

            private fun text(value: String) {
                if (!inBody) return
                if (inTitle) titleText.append(value)
                write(escape(value))
                if (value.isNotBlank()) markContent()
            }

            private fun startBody(name: String?) {
                inBody = true
                sectionDepth = 0
                if (!mainBodyDone) {
                    // Main body: the first chapter gets the cover and the book title.
                    mainBodyDone = true
                    newChapter()
                    coverId?.let { id ->
                        write("<div class=\"image cover\"><img src=\"$IMAGES_DIR${escape(Uri.encode(id))}\" alt=\"\"/></div>")
                        markContent()
                    }
                } else {
                    // Extra bodies (usually name="notes") get their own chapter.
                    inNotesBody = true
                    newChapter()
                    val title = if (name?.contains("note", ignoreCase = true) == true) tr(R.string.book_notes) else (name ?: tr(R.string.book_appendix))
                    toc += TocEntry(title, currentIndex, null, 0)
                }
            }

            private fun startSection(id: String?) {
                if (!inBody) return
                sectionDepth++
                // Level 1 and 2 sections start a chapter, unless the current one is still empty.
                val startsChapter = !inNotesBody && sectionDepth <= SPLIT_DEPTH && chapterHasContent.lastOrNull() == true
                if (startsChapter) newChapter()

                var anchor: String? = null
                if (!startsChapter) {
                    anchor = id ?: "s${anchorCounter++}"
                    write("<div id=\"${escape(anchor)}\"></div>")
                    idToChapter[anchor] = currentIndex
                } else if (id != null) {
                    write("<div id=\"${escape(id)}\"></div>")
                    idToChapter[id] = currentIndex
                }
                // Notes don't go into the TOC one by one.
                pendingToc = if (inNotesBody) null else (sectionDepth - 1) to anchor
            }

            private fun image(href: String?) {
                val id = href?.removePrefix("#") ?: return
                if (inDescription && inCoverPage) {
                    if (coverId == null) coverId = id
                    return
                }
                if (!inBody) return
                write("<div class=\"image\"><img src=\"$IMAGES_DIR${escape(Uri.encode(id))}\" alt=\"\"/></div>")
                markContent()
            }

            private fun newChapter() {
                chapters += StringBuilder()
                chapterHasContent += false
            }

            private fun markContent() {
                if (chapterHasContent.isNotEmpty()) chapterHasContent[chapterHasContent.lastIndex] = true
            }

            private fun write(html: String) {
                current?.append(html)
            }

            private fun open(html: String) {
                if (inBody) write(html)
            }

            private fun close(html: String) {
                if (inBody) write(html)
            }

            private fun idAttr(id: String?): String {
                if (id == null || !inBody) return ""
                idToChapter[id] = currentIndex
                return " id=\"${escape(id)}\""
            }

            /** href="#n1" -> "chapter-7.html#n1" when the note lives in another chapter. */
            private fun resolveLinks(html: String, chapterIndex: Int): String =
                INTERNAL_LINK.replace(html) { match ->
                    val target = match.groupValues[1]
                    val targetChapter = idToChapter[target]
                    if (targetChapter == null || targetChapter == chapterIndex) {
                        match.value
                    } else {
                        "href=\"${EpubWriter.chapterFileName(targetChapter)}#$target\""
                    }
                }

            companion object {
                private const val SPLIT_DEPTH = 2
                private val WHITESPACE = Regex("\\s+")
                private val INTERNAL_LINK = Regex("href=\"#([^\"]+)\"")

                fun escape(text: String): String = buildString(text.length) {
                    for (c in text) {
                        when (c) {
                            '&' -> append("&amp;")
                            '<' -> append("&lt;")
                            '>' -> append("&gt;")
                            '"' -> append("&quot;")
                            else -> append(c)
                        }
                    }
                }
            }
        }

        private fun XmlPullParser.localName(): String = name.substringAfter(':')

        /** Ignores the prefix: "l:href" and "xlink:href" both match "href". */
        private fun XmlPullParser.attr(localName: String): String? {
            for (i in 0 until attributeCount) {
                if (getAttributeName(i).substringAfter(':') == localName) return getAttributeValue(i)
            }
            return null
        }
    }
}
