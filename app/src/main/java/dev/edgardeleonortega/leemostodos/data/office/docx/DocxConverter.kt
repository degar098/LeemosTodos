package dev.edgardeleonortega.leemostodos.data.office.docx

import java.io.ByteArrayInputStream
import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.i18n.tr
import dev.edgardeleonortega.leemostodos.data.book.BookContent
import dev.edgardeleonortega.leemostodos.data.book.EpubImage
import dev.edgardeleonortega.leemostodos.data.book.EpubWriter
import dev.edgardeleonortega.leemostodos.data.book.EpubWriter.escape
import dev.edgardeleonortega.leemostodos.data.book.TocEntry
import dev.edgardeleonortega.leemostodos.data.office.OoxmlPackage
import dev.edgardeleonortega.leemostodos.data.office.XNode
import java.io.IOException

/**
 * Turns a Word document into HTML for the book reader.
 *
 * Keeps what matters for reading: paragraphs and alignment, bold, italic, underline, strike,
 * super/subscript, headings (they build the TOC), lists, tables, images, links, text boxes and
 * footnotes. Fonts, colors and margins are left to the reader.
 */
class DocxConverter private constructor(private val pkg: OoxmlPackage) {

    private val mainPath = pkg.mainPart() ?: "word/document.xml"
    private val mainRels = pkg.relationships(mainPath)

    private val styles = loadStyles()
    private val numbering = loadNumbering()
    private val footnotes = loadNotes("/footnotes", "footnote")
    private val endnotes = loadNotes("/endnotes", "endnote")

    private val blocks = mutableListOf<Block>()
    private val images = mutableListOf<EpubImage>()
    private val imagePathsByPart = HashMap<String, String?>()
    private val usedImageNames = HashSet<String>()
    private val noteOrder = LinkedHashMap<String, Int>() // "f3" / "e1" -> displayed number
    private val listCounters = HashMap<String, IntArray>() // numId -> counter per level
    private var headingCounter = 0

    /** A top-level block (paragraph, heading, table...) already in HTML. */
    private class Block(
        val html: String,
        val headingLevel: Int? = null,
        val headingText: String? = null,
        val headingId: String? = null,
        val anchors: List<String> = emptyList(),
    ) {
        /** Just a bookmark (<a id>) with nothing visible. */
        fun isAnchorOnly() = headingLevel == null && html.startsWith("<a id=") && html.endsWith("></a>")
    }

    private fun convert(): BookContent {
        val document = pkg.xml(mainPath) ?: throw IOException(tr(R.string.err_docx_empty))
        val body = document.child("body") ?: throw IOException(tr(R.string.err_docx_empty))
        body.children.forEach { convertBlock(it, blocks) }

        val core = pkg.xml("docProps/core.xml")
        val title = core?.child("title")?.allText()?.trim()?.takeIf { it.isNotEmpty() }
        val author = core?.child("creator")?.allText()?.trim()?.takeIf { it.isNotEmpty() }
        return assemble(title, author, styles.language)
    }

    private fun convertBlock(node: XNode, out: MutableList<Block>) {
        when (node.name) {
            "p" -> convertParagraph(node, out)
            "tbl" -> {
                val anchors = mutableListOf<String>()
                out += Block(convertTable(node, anchors), anchors = anchors)
            }
            "sdt" -> node.child("sdtContent")?.children?.forEach { convertBlock(it, out) }
            "customXml", "ins", "moveTo" -> node.children.forEach { convertBlock(it, out) }
            "bookmarkStart" -> node.attr("name")?.let { out += Block("<a id=\"${escape(anchorId(it))}\"></a>", anchors = listOf(it)) }
            else -> Unit // sectPr, del, comments...
        }
    }

    private fun convertParagraph(p: XNode, out: MutableList<Block>) {
        val pPr = p.child("pPr")
        val styleId = pPr?.child("pStyle")?.attr("val")
        val inline = InlineBuilder()
        p.children.forEach { if (it.name != "pPr") convertInline(it, inline, RunFormat()) }

        val heading = styles.headingLevel(styleId, pPr?.child("outlineLvl")?.attr("val")?.toIntOrNull())
        val text = inline.html.toString()
        val plain = inline.plain.toString().trim()
        val align = when (pPr?.child("jc")?.attr("val")) {
            "center" -> "center"
            "right", "end" -> "right"
            "both", "distribute" -> "justify"
            else -> null
        }
        val alignStyle = align?.let { " style=\"text-align:$it\"" }.orEmpty()

        when {
            heading != null && plain.isNotEmpty() -> {
                val id = "h${++headingCounter}"
                val tag = "h${heading.coerceIn(1, 6)}"
                out += Block(
                    html = "<$tag id=\"$id\"$alignStyle>$text</$tag>",
                    headingLevel = heading,
                    headingText = plain,
                    headingId = id,
                    anchors = inline.anchors,
                )
            }
            else -> {
                val list = listInfo(pPr, styleId)
                when {
                    list != null -> {
                        val (level, marker) = list
                        val indent = 1.6 * (level + 1)
                        out += Block(
                            "<p class=\"li\" style=\"margin-left:${indent}em\"><span class=\"mk\">${escape(marker)}</span>$text</p>",
                            anchors = inline.anchors,
                        )
                    }
                    plain.isEmpty() && !inline.hasContent ->
                        // Word uses empty paragraphs as spacing; collapse runs of them into one.
                        if (out.lastOrNull()?.html != EMPTY_PARAGRAPH) out += Block(EMPTY_PARAGRAPH, anchors = inline.anchors)
                    else -> out += Block("<p$alignStyle>$text</p>", anchors = inline.anchors)
                }
            }
        }
        // Text boxes inside the paragraph go after it as regular paragraphs.
        inline.floating.forEach { convertBlock(it, out) }
    }

    /** Bookmarks found in cells are added to [anchors]. */
    private fun convertTable(tbl: XNode, anchors: MutableList<String>): String = buildString {
        append("<table>")
        tbl.children("tr").forEach { tr ->
            append("<tr>")
            tr.children.forEach { cell ->
                // Cells can be wrapped in content controls (sdt).
                val cells = if (cell.name == "sdt") cell.child("sdtContent")?.children("tc").orEmpty() else listOf(cell)
                cells.filter { it.name == "tc" }.forEach { tc ->
                    val tcPr = tc.child("tcPr")
                    val span = tcPr?.child("gridSpan")?.attr("val")?.toIntOrNull() ?: 1
                    val continued = tcPr?.child("vMerge")?.let { it.attr("val") == null || it.attr("val") == "continue" } == true
                    append(if (span > 1) "<td colspan=\"$span\">" else "<td>")
                    if (!continued) {
                        val inner = mutableListOf<Block>()
                        tc.children.forEach { convertBlock(it, inner) }
                        inner.forEach {
                            append(it.html)
                            anchors += it.anchors
                        }
                    }
                    append("</td>")
                }
            }
            append("</tr>")
        }
        append("</table>")
    }

    private class RunFormat(
        val bold: Boolean = false,
        val italic: Boolean = false,
        val underline: Boolean = false,
        val strike: Boolean = false,
        val vertical: String? = null, // "sup" / "sub"
        val link: String? = null,
    )

    private class InlineBuilder {
        val html = StringBuilder()
        val plain = StringBuilder()
        val anchors = mutableListOf<String>()
        val floating = mutableListOf<XNode>()
        var hasContent = false // images and other non-text content
    }

    private fun convertInline(node: XNode, out: InlineBuilder, inherited: RunFormat) {
        when (node.name) {
            "r" -> convertRun(node, out, inherited)
            "hyperlink" -> {
                val target = node.attr("r:id")?.let { mainRels[it] }?.takeIf { it.external }?.target
                    ?.let(EpubWriter::safeHref)
                    ?: node.attr("anchor")?.let { "$ANCHOR_MARK$it$ANCHOR_END" }
                val format = RunFormat(inherited.bold, inherited.italic, inherited.underline, inherited.strike, inherited.vertical, target)
                node.children.forEach { convertInline(it, out, format) }
            }
            "bookmarkStart" -> node.attr("name")?.takeIf { !it.startsWith("_GoBack") }?.let {
                out.anchors += it
                out.html.append("<a id=\"${escape(anchorId(it))}\"></a>")
            }
            "ins", "moveTo", "smartTag", "customXml", "fldSimple", "dir", "bdo" ->
                node.children.forEach { convertInline(it, out, inherited) }
            "sdt" -> node.child("sdtContent")?.children?.forEach { convertInline(it, out, inherited) }
            else -> Unit // del, moveFrom, proofErr, comments...
        }
    }

    private fun convertRun(r: XNode, out: InlineBuilder, inherited: RunFormat) {
        val rPr = r.child("rPr")
        val format = RunFormat(
            bold = rPr.flag("b") ?: inherited.bold,
            italic = rPr.flag("i") ?: inherited.italic,
            underline = rPr?.child("u")?.attr("val")?.let { it != "none" } ?: inherited.underline,
            strike = (rPr.flag("strike") ?: false) || (rPr.flag("dstrike") ?: false) || inherited.strike,
            vertical = when (rPr?.child("vertAlign")?.attr("val")) {
                "superscript" -> "sup"
                "subscript" -> "sub"
                else -> inherited.vertical
            },
            link = inherited.link,
        )
        val text = StringBuilder()
        fun flush() {
            if (text.isEmpty()) return
            out.plain.append(text)
            out.html.append(wrap(escape(text.toString()), format))
            text.clear()
        }
        for (child in r.children) {
            when (child.name) {
                "t" -> text.append(child.text)
                "tab", "ptab" -> text.append('\u2003')
                "noBreakHyphen" -> text.append('\u2011')
                "br", "cr" -> if (child.attr("type") != "page" && child.attr("type") != "column") {
                    flush()
                    out.html.append("<br/>")
                }
                "drawing", "pict", "object" -> {
                    flush()
                    convertGraphic(child, out)
                }
                "footnoteReference", "endnoteReference" -> {
                    flush()
                    val id = child.attr("id") ?: continue
                    val key = (if (child.name == "footnoteReference") "f" else "e") + id
                    val number = noteOrder.getOrPut(key) { noteOrder.size + 1 }
                    val refName = "$REF_PREFIX$number"
                    out.anchors += refName
                    out.html.append("<sup><a href=\"$NOTES_MARK#n$number\" id=\"${anchorId(refName)}\">$number</a></sup>")
                    out.hasContent = true
                }
                "sym" -> child.attr("char")?.toIntOrNull(16)?.let { code ->
                    // Wingdings/Symbol glyphs live in the F0xx private use area; approximate them.
                    text.append(if (code in 0xF000..0xF0FF) SYMBOL_FALLBACK else code.toChar())
                }
                else -> Unit // instrText (field codes), delText, fldChar, lastRenderedPageBreak...
            }
        }
        flush()
    }

    private fun wrap(html: String, f: RunFormat): String {
        var s = html
        if (f.bold) s = "<b>$s</b>"
        if (f.italic) s = "<i>$s</i>"
        if (f.underline && f.link == null) s = "<u>$s</u>"
        if (f.strike) s = "<s>$s</s>"
        if (f.vertical != null) s = "<${f.vertical}>$s</${f.vertical}>"
        if (f.link != null) s = "<a href=\"${escape(f.link)}\">$s</a>"
        return s
    }

    /** <w:drawing>, <w:pict> or <w:object>. */
    private fun convertGraphic(node: XNode, out: InlineBuilder) {
        // Text box content is full paragraphs.
        node.findAll("txbxContent").forEach { box -> out.floating += box.children }

        val alt = node.find("docPr")?.let { it.attr("descr") ?: it.attr("title") }.orEmpty()
        val widthPx = node.find("extent")?.attr("cx")?.toLongOrNull()?.let { (it / EMU_PER_PX).toInt() }
        val relIds = node.findAll("blip").mapNotNull { it.attr("r:embed") } +
            node.findAll("imagedata").mapNotNull { it.attr("r:id") }
        relIds.distinct().forEach { relId ->
            val src = imagePath(relId) ?: return@forEach
            val size = widthPx?.takeIf { it > 0 }?.let { " style=\"width:${it}px\"" }.orEmpty()
            out.html.append("<img src=\"${escape(EpubWriter.hrefFor(src))}\" alt=\"${escape(alt)}\"$size/>")
            out.hasContent = true
        }
    }

    /** Adds the image to the EPUB once and returns its path, or null if it can't be shown. */
    private fun imagePath(relId: String): String? {
        val rel = mainRels[relId]?.takeIf { !it.external } ?: return null
        return imagePathsByPart.getOrPut(rel.target) {
            val type = OoxmlPackage.imageMediaType(rel.target) ?: return@getOrPut null
            if (!pkg.exists(rel.target)) return@getOrPut null
            val part = rel.target
            var name = rel.target.substringAfterLast('/')
            var n = 1
            while (!usedImageNames.add(name)) name = "${n++}-${rel.target.substringAfterLast('/')}"
            val path = "images/$name"
            // Only remember how to open it; the bytes are copied when the EPUB is written.
            images += EpubImage(path, type) { pkg.open(part) ?: ByteArrayInputStream(ByteArray(0)) }
            path
        }
    }

    /** (level, formatted bullet or number) if the paragraph is part of a list. */
    private fun listInfo(pPr: XNode?, styleId: String?): Pair<Int, String>? {
        val numPr = pPr?.child("numPr") ?: styles.numPr(styleId) ?: return null
        val numId = numPr.child("numId")?.attr("val") ?: return null
        if (numId == "0") return null
        val level = numPr.child("ilvl")?.attr("val")?.toIntOrNull() ?: 0
        val definition = numbering[numId] ?: return Pair(level, "•")
        val counters = listCounters.getOrPut(numId) { IntArray(9) { -1 } }
        for (l in 0 until 9) {
            when {
                l == level -> counters[l] = if (counters[l] < 0) definition.start(l) else counters[l] + 1
                l > level -> counters[l] = -1 // a higher level resets the ones below
                counters[l] < 0 -> counters[l] = definition.start(l)
            }
        }
        val lvl = definition.levels[level] ?: return Pair(level, "•")
        if (lvl.format == "bullet") return Pair(level, bulletFor(lvl.text, level))
        if (lvl.format == "none") return Pair(level, "")
        // lvlText "%1.%2." -> the number of each level.
        val marker = Regex("%([1-9])").replace(lvl.text) { m ->
            val l = m.groupValues[1].toInt() - 1
            val value = counters.getOrElse(l) { 1 }.coerceAtLeast(definition.start(l))
            formatNumber(value, definition.levels[l]?.format ?: "decimal")
        }
        return Pair(level, marker)
    }

    private fun bulletFor(text: String, level: Int): String {
        val c = text.firstOrNull()
        return when {
            c == null -> BULLETS[level % BULLETS.size]
            c.code in 0xF000..0xF0FF -> BULLETS[level % BULLETS.size] // Wingdings/Symbol glyph
            else -> text
        }
    }

    private fun assemble(title: String?, author: String?, language: String?): BookContent {
        // The whole document is one chapter so scroll mode covers all of it (Readium only scrolls
        // within a chapter). Only huge documents get split, in large chunks.
        val levels = blocks.mapNotNull { it.headingLevel }
        val chapters = mutableListOf<MutableList<Block>>(mutableListOf())
        for (block in blocks) {
            val current = chapters.last()
            val tooLong = current.size >= MAX_BLOCKS_PER_CHAPTER
            if (tooLong && current.any { it.html != EMPTY_PARAGRAPH }) {
                // Bookmarks right before a heading belong to it, so they move to the new chapter.
                val carried = ArrayDeque<Block>()
                while (current.isNotEmpty() && current.last().isAnchorOnly()) carried.addFirst(current.removeAt(current.lastIndex))
                chapters += carried.toMutableList()
            }
            chapters.last() += block
        }
        // Drop chapters that would only contain blank space.
        val nonEmpty = chapters.filter { ch -> ch.any { it.html != EMPTY_PARAGRAPH } }.ifEmpty { chapters.take(1) }

        // TOC: headings up to two levels below the top one.
        val minLevel = levels.minOrNull() ?: 1
        val toc = mutableListOf<TocEntry>()
        val anchorChapter = HashMap<String, Int>()
        nonEmpty.forEachIndexed { index, chapter ->
            chapter.forEach { block ->
                block.anchors.forEach { anchorChapter.putIfAbsent(it, index) }
                if (block.headingLevel != null && block.headingLevel <= minLevel + 2) {
                    toc += TocEntry(block.headingText.orEmpty(), index, block.headingId, block.headingLevel - minLevel)
                }
            }
        }

        // Notes go at the end of the last chapter.
        val notesIndex = nonEmpty.lastIndex
        val docTitle = title ?: toc.firstOrNull()?.title
        val htmlChapters = nonEmpty.mapIndexed { index, chapter ->
            val chapterTitle = toc.firstOrNull { it.spineIndex == index }?.title
                ?: toc.lastOrNull { it.spineIndex < index }?.title ?: docTitle.orEmpty()
            val notes = if (index == notesIndex && noteOrder.isNotEmpty()) "\n" + notesHtml() else ""
            page(chapterTitle, chapter.joinToString("\n") { it.html } + notes)
        }

        if (noteOrder.isNotEmpty()) {
            toc += TocEntry(tr(R.string.book_notes), notesIndex, NOTES_ID, 0)
        }

        // Internal links, now that every bookmark has a chapter.
        val finalChapters = htmlChapters.map { html ->
            var s = html.replace(NOTES_MARK, EpubWriter.chapterFileName(notesIndex))
            s = ANCHOR_REGEX.replace(s) { m ->
                val name = m.groupValues[1]
                val chapter = anchorChapter[name] ?: return@replace "#"
                EpubWriter.chapterFileName(chapter) + "#" + escape(anchorId(name))
            }
            s
        }
        return BookContent(docTitle, author, language, finalChapters, images, toc)
    }

    private fun notesHtml(): String = buildString {
        append("<h1 id=\"$NOTES_ID\">${escape(tr(R.string.book_notes))}</h1>\n")
        noteOrder.forEach { (key, number) ->
            val note = (if (key[0] == 'f') footnotes else endnotes)[key.substring(1)]
            // w:footnoteRef isn't converted; the number is added here instead.
            val inner = mutableListOf<Block>()
            note?.children?.forEach { convertBlock(it, inner) }
            // The number goes at the start of the first paragraph and links back to the reference.
            val back = "<a href=\"$ANCHOR_MARK$REF_PREFIX$number$ANCHOR_END\"><b>$number.</b></a> "
            var body = inner.joinToString("") { it.html }.trimStart()
            val firstP = Regex("^<p[^>]*>").find(body)
            body = if (firstP != null) body.substring(0, firstP.range.last + 1) + back + body.substring(firstP.range.last + 1).trimStart()
            else "<p>$back</p>$body"
            append("<div class=\"note\" id=\"n$number\">$body</div>\n")
        }
    }

    private fun page(title: String, body: String) = buildString {
        append("<!DOCTYPE html><html><head><meta charset=\"utf-8\"/><title>")
        append(escape(title))
        append("</title><style>")
        append(CSS)
        append("</style></head><body>\n")
        append(body)
        append("\n</body></html>")
    }

    private fun partByType(typeSuffix: String): String? =
        mainRels.values.firstOrNull { !it.external && it.type.endsWith(typeSuffix) }?.target

    private fun loadStyles(): Styles {
        val root = partByType("/styles")?.let { pkg.xml(it) } ?: return Styles(emptyMap(), null)
        val map = root.children("style").mapNotNull { s ->
            val id = s.attr("styleId") ?: return@mapNotNull null
            id to StyleInfo(
                name = s.child("name")?.attr("val")?.lowercase().orEmpty(),
                basedOn = s.child("basedOn")?.attr("val"),
                outlineLevel = s.path("pPr", "outlineLvl")?.attr("val")?.toIntOrNull(),
                numPr = s.path("pPr", "numPr"),
            )
        }.toMap()
        val language = root.path("docDefaults", "rPrDefault", "rPr", "lang")?.attr("val")
        return Styles(map, language)
    }

    private class StyleInfo(val name: String, val basedOn: String?, val outlineLevel: Int?, val numPr: XNode?)

    private class Styles(private val map: Map<String, StyleInfo>, val language: String?) {
        /** 1 = top level; null for body text. */
        fun headingLevel(styleId: String?, directOutline: Int?): Int? {
            if (directOutline != null && directOutline in 0..8) return directOutline + 1
            var id = styleId
            var guard = 0
            while (id != null && guard++ < 20) {
                val style = map[id] ?: return null
                HEADING_NAME.matchEntire(style.name)?.let { return it.groupValues[1].toInt() }
                if (style.name == "title") return 1
                if (style.outlineLevel != null && style.outlineLevel in 0..8) return style.outlineLevel + 1
                id = style.basedOn
            }
            return null
        }

        fun numPr(styleId: String?): XNode? {
            var id = styleId
            var guard = 0
            while (id != null && guard++ < 20) {
                val style = map[id] ?: return null
                style.numPr?.let { return it }
                id = style.basedOn
            }
            return null
        }
    }

    private class Level(val format: String, val text: String, val start: Int)

    private class NumberingDef(val levels: Map<Int, Level>, private val overrides: Map<Int, Int>) {
        fun start(level: Int) = overrides[level] ?: levels[level]?.start ?: 1
    }

    private fun loadNumbering(): Map<String, NumberingDef> {
        val root = partByType("/numbering")?.let { pkg.xml(it) } ?: return emptyMap()
        val abstracts = root.children("abstractNum").associate { a ->
            a.attr("abstractNumId").orEmpty() to a.children("lvl").associate { lvl ->
                (lvl.attr("ilvl")?.toIntOrNull() ?: 0) to Level(
                    format = lvl.child("numFmt")?.attr("val") ?: "decimal",
                    text = lvl.child("lvlText")?.attr("val") ?: "%${(lvl.attr("ilvl")?.toIntOrNull() ?: 0) + 1}.",
                    start = lvl.child("start")?.attr("val")?.toIntOrNull() ?: 1,
                )
            }
        }
        return root.children("num").mapNotNull { num ->
            val id = num.attr("numId") ?: return@mapNotNull null
            val abstract = abstracts[num.child("abstractNumId")?.attr("val")] ?: return@mapNotNull null
            val overrides = num.children("lvlOverride").mapNotNull { o ->
                val l = o.attr("ilvl")?.toIntOrNull() ?: return@mapNotNull null
                val start = o.child("startOverride")?.attr("val")?.toIntOrNull() ?: return@mapNotNull null
                l to start
            }.toMap()
            id to NumberingDef(abstract, overrides)
        }.toMap()
    }

    private fun loadNotes(typeSuffix: String, element: String): Map<String, XNode> {
        val root = partByType(typeSuffix)?.let { pkg.xml(it) } ?: return emptyMap()
        return root.children(element)
            .filter { it.attr("type") == null || it.attr("type") == "normal" } // skip separators
            .mapNotNull { n -> n.attr("id")?.let { it to n } }
            .toMap()
    }

    companion object {
        private const val EMU_PER_PX = 9525L
        private const val MAX_BLOCKS_PER_CHAPTER = 6000
        private const val NOTES_ID = "lt-notes"
        private const val EMPTY_PARAGRAPH = "<p class=\"empty\">&#160;</p>"
        private const val NOTES_MARK = "@@LT-NOTES@@"
        private const val REF_PREFIX = "__nota"
        private const val ANCHOR_MARK = "@@LT-ANCHOR:"
        private const val ANCHOR_END = "@@"
        private val ANCHOR_REGEX = Regex(Regex.escape(ANCHOR_MARK) + "(.*?)" + Regex.escape(ANCHOR_END))
        private val HEADING_NAME = Regex("heading ([1-9])")
        private val BULLETS = listOf("•", "◦", "▪")
        private const val SYMBOL_FALLBACK = '•'

        private const val CSS =
            "table{border-collapse:collapse;margin:.6em 0;max-width:100%}" +
                "td,th{border:1px solid rgba(128,128,128,.6);padding:.2em .4em;vertical-align:top}" +
                "td p{margin:.1em 0}" +
                "p.li{text-indent:-1.3em;margin-top:.15em;margin-bottom:.15em}" +
                "p.li .mk{display:inline-block;min-width:1.3em;text-indent:0}" +
                "p.empty{margin:0;line-height:.8}" +
                "img{max-width:100%;height:auto}" +
                ".note{margin-bottom:.8em}"

        /** Word bookmark names can contain characters that aren't valid in HTML ids. */
        private fun anchorId(name: String) = "bm-" + name.replace(Regex("[^A-Za-z0-9_-]"), "_")

        private fun XNode?.flag(name: String): Boolean? {
            val node = this?.child(name) ?: return null
            return when (node.attr("val")?.lowercase()) {
                null, "1", "true", "on" -> true
                else -> false
            }
        }

        fun formatNumber(value: Int, format: String): String = when (format) {
            "lowerLetter" -> letters(value).lowercase()
            "upperLetter" -> letters(value)
            "lowerRoman" -> roman(value).lowercase()
            "upperRoman" -> roman(value)
            "decimalZero" -> if (value < 10) "0$value" else value.toString()
            "ordinal" -> "$value.º"
            else -> value.toString()
        }

        private fun letters(value: Int): String {
            if (value <= 0) return value.toString()
            val letter = 'A' + (value - 1) % 26
            return letter.toString().repeat((value - 1) / 26 + 1)
        }

        private fun roman(value: Int): String {
            if (value <= 0 || value >= 4000) return value.toString()
            val numerals = listOf(1000 to "M", 900 to "CM", 500 to "D", 400 to "CD", 100 to "C", 90 to "XC",
                50 to "L", 40 to "XL", 10 to "X", 9 to "IX", 5 to "V", 4 to "IV", 1 to "I")
            var n = value
            return buildString { numerals.forEach { (v, s) -> while (n >= v) { append(s); n -= v } } }
        }

        fun convert(pkg: OoxmlPackage): BookContent = DocxConverter(pkg).convert()
    }
}
