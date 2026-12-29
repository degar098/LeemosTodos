package dev.edgardeleonortega.leemostodos.data.office.xlsx

import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.i18n.tr
import android.util.Xml
import dev.edgardeleonortega.leemostodos.data.office.OoxmlPackage
import org.xmlpull.v1.XmlPullParser
import java.io.Closeable
import java.io.IOException
import java.io.InputStream

data class SheetInfo(val name: String, val path: String?)

/** Cell already formatted as text, with the bit of styling we show. */
class XlsxCell(val text: String, val numeric: Boolean, val bold: Boolean, val align: CellAlign)

enum class CellAlign { DEFAULT, LEFT, CENTER, RIGHT }

/** Columns (0 = A) and their cells, in order. */
class XlsxRow(val index: Int, val columns: IntArray, val cells: Array<XlsxCell>) {
    fun cellAt(column: Int): XlsxCell? {
        val i = columns.binarySearch(column)
        return if (i >= 0) cells[i] else null
    }
}

/**
 * [rows] only holds rows with data; the screen draws the empty ones in between.
 * Rows and columns hidden in Excel are already removed.
 */
class XlsxSheet(
    val name: String,
    val rows: List<XlsxRow>,
    /** Visible columns, in order (real indices, 0 = A). */
    val columns: IntArray,
    /** In Excel "characters". */
    val columnWidths: FloatArray,
    /** Last row with data + 1, minus hidden rows. */
    val rowCount: Int,
    private val visibleRowIndex: IntArray,
    val truncated: Boolean,
    val message: String? = null,
) {
    /** Real index (0 = Excel row 1) of visible row [position]. */
    fun realRowAt(position: Int): Int = visibleRowIndex[position]

    private val rowsByIndex: Map<Int, XlsxRow> = rows.associateBy { it.index }
    fun row(realIndex: Int): XlsxRow? = rowsByIndex[realIndex]
}

/**
 * Sheets are parsed on demand and streamed instead of built as a tree, since a sheet can have
 * hundreds of thousands of cells.
 */
class XlsxWorkbook private constructor(private val pkg: OoxmlPackage) : Closeable {

    private val workbookPath = pkg.mainPart() ?: "xl/workbook.xml"
    private val rels = pkg.relationships(workbookPath)
    private val workbook = pkg.xml(workbookPath) ?: throw IOException(tr(R.string.err_xlsx_no_sheets))

    val sheets: List<SheetInfo> = workbook.child("sheets")?.children("sheet").orEmpty()
        .filter { it.attr("state").let { s -> s == null || s == "visible" } }
        .map { s ->
            val rel = s.attr("r:id")?.let { rels[it] }
            // Chartsheets have no cells.
            val path = rel?.takeIf { !it.external && it.type.endsWith("/worksheet") }?.target
            SheetInfo(s.attr("name") ?: tr(R.string.sheet_default_name), path)
        }

    private val date1904 = workbook.child("workbookPr")?.attr("date1904")
        ?.let { it == "1" || it.equals("true", ignoreCase = true) } == true
    private val numberFormat = XlsxNumberFormat(date1904)
    private val sharedStrings: List<String> by lazy { loadSharedStrings() }
    private val styles: Styles by lazy { loadStyles() }

    fun loadSheet(index: Int): XlsxSheet {
        val info = sheets[index]
        val path = info.path
            ?: return emptySheet(info.name, tr(R.string.sheet_is_chart))
        val input = pkg.open(path) ?: return emptySheet(info.name, tr(R.string.sheet_not_found))
        return input.use { parseSheet(info.name, it) }
    }

    override fun close() = pkg.close()

    private fun parseSheet(name: String, input: InputStream): XlsxSheet {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
        parser.setInput(input, null)

        val rows = ArrayList<XlsxRow>()
        val hiddenRows = HashSet<Int>()
        val hiddenColumns = HashSet<Int>()
        val widths = HashMap<Int, Float>()
        var defaultWidth = DEFAULT_COLUMN_WIDTH
        var maxColumn = -1
        var truncated = false

        var rowIndex = -1
        var rowColumns = ArrayList<Int>()
        var rowCells = ArrayList<XlsxCell>()
        var nextColumn = 0
        var cellColumn = 0
        var cellType: String? = null
        var cellStyle = 0
        var value: String? = null
        var formula: String? = null
        var readingFormula = false
        val inline = StringBuilder()
        var inInline = false
        var inPhonetic = false
        var readingValue = false
        var readingInlineText = false

        loop@ while (true) {
            when (parser.next()) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "sheetFormatPr" -> parser.getAttributeValue(null, "defaultColWidth")?.toFloatOrNull()?.let { defaultWidth = it }
                        ?: parser.getAttributeValue(null, "baseColWidth")?.toFloatOrNull()?.let { defaultWidth = it + 0.71f }
                    "col" -> {
                        val min = parser.getAttributeValue(null, "min")?.toIntOrNull() ?: continue@loop
                        val max = (parser.getAttributeValue(null, "max")?.toIntOrNull() ?: min).coerceAtMost(min + MAX_COLUMNS)
                        val width = parser.getAttributeValue(null, "width")?.toFloatOrNull()
                        val hidden = parser.getAttributeValue(null, "hidden").isTrue()
                        for (c in min - 1 until max) {
                            if (hidden) hiddenColumns += c
                            if (width != null) widths[c] = width
                        }
                    }
                    "row" -> {
                        rowIndex = parser.getAttributeValue(null, "r")?.toIntOrNull()?.minus(1) ?: (rowIndex + 1)
                        if (parser.getAttributeValue(null, "hidden").isTrue()) hiddenRows += rowIndex
                        rowColumns = ArrayList()
                        rowCells = ArrayList()
                        nextColumn = 0
                    }
                    "c" -> {
                        cellColumn = parser.getAttributeValue(null, "r")?.let(::columnOf) ?: nextColumn
                        nextColumn = cellColumn + 1
                        cellType = parser.getAttributeValue(null, "t")
                        cellStyle = parser.getAttributeValue(null, "s")?.toIntOrNull() ?: 0
                        value = null
                        formula = null
                        inline.clear()
                        inInline = false
                    }
                    "v" -> readingValue = true
                    "f" -> readingFormula = true
                    "is" -> inInline = true
                    "rPh" -> inPhonetic = true
                    "t" -> readingInlineText = inInline && !inPhonetic
                }
                XmlPullParser.TEXT -> when {
                    readingValue -> value = (value ?: "") + parser.text
                    readingFormula -> formula = (formula ?: "") + parser.text
                    readingInlineText -> inline.append(parser.text)
                }
                XmlPullParser.END_TAG -> when (parser.name) {
                    "v" -> readingValue = false
                    "f" -> readingFormula = false
                    "t" -> readingInlineText = false
                    "rPh" -> inPhonetic = false
                    "c" -> {
                        val raw = if (cellType == "inlineStr") inline.toString() else value
                        // No cached result (some apps don't write one): show the formula.
                        val cell = if (raw == null && !formula.isNullOrBlank()) {
                            XlsxCell("=$formula", false, false, CellAlign.DEFAULT)
                        } else {
                            makeCell(raw, cellType, cellStyle)
                        }
                        if (cell != null && cellColumn < MAX_COLUMNS) {
                            rowColumns += cellColumn
                            rowCells += cell
                            if (cellColumn > maxColumn) maxColumn = cellColumn
                        }
                    }
                    "row" -> {
                        if (rowCells.isNotEmpty()) {
                            // In case cells weren't in order.
                            val order = rowColumns.indices.sortedBy { rowColumns[it] }
                            rows += XlsxRow(
                                rowIndex,
                                IntArray(order.size) { rowColumns[order[it]] },
                                Array(order.size) { rowCells[order[it]] },
                            )
                        }
                        if (rows.size >= MAX_ROWS_WITH_DATA) {
                            truncated = true
                            break@loop
                        }
                    }
                    "sheetData" -> Unit
                }
                XmlPullParser.END_DOCUMENT -> break@loop
            }
        }

        val lastRow = rows.maxOfOrNull { it.index } ?: -1
        // No intermediate lists, a sheet with rows down to 1,048,576 would allocate a million
        // objects.
        val visibleRows = IntArray(lastRow + 1 - hiddenRows.count { it in 0..lastRow })
        var next = 0
        for (row in 0..lastRow) if (row !in hiddenRows) visibleRows[next++] = row
        val columns = (0..maxOf(maxColumn, 0)).filter { it !in hiddenColumns }.toIntArray()
        return XlsxSheet(
            name = name,
            rows = rows.filter { it.index !in hiddenRows },
            columns = columns,
            columnWidths = FloatArray(columns.size) { widths[columns[it]] ?: defaultWidth },
            rowCount = visibleRows.size,
            visibleRowIndex = visibleRows,
            truncated = truncated,
            message = if (rows.isEmpty()) tr(R.string.sheet_empty) else null,
        )
    }

    private fun makeCell(raw: String?, type: String?, styleIndex: Int): XlsxCell? {
        if (raw == null) return null
        val style = styles.xfs.getOrNull(styleIndex)
        val bold = style?.bold == true
        val align = style?.align ?: CellAlign.DEFAULT
        return when (type) {
            "s" -> sharedStrings.getOrNull(raw.trim().toIntOrNull() ?: -1)?.let { XlsxCell(it, false, bold, align) }
            "inlineStr", "str" -> XlsxCell(raw, false, bold, align)
            "b" -> XlsxCell(if (raw.trim() == "1") "VERDADERO" else "FALSO", false, bold, align.or(CellAlign.CENTER))
            "e" -> XlsxCell(raw, false, bold, align.or(CellAlign.CENTER))
            else -> {
                val number = raw.trim().toDoubleOrNull() ?: return XlsxCell(raw, false, bold, align)
                XlsxCell(numberFormat.format(number, style?.formatCode), true, bold, align)
            }
        }.takeIf { it == null || it.text.isNotEmpty() }
    }

    private fun CellAlign.or(fallback: CellAlign) = if (this == CellAlign.DEFAULT) fallback else this

    private fun emptySheet(name: String, message: String) = XlsxSheet(
        name, emptyList(), IntArray(0), FloatArray(0), 0, IntArray(0), truncated = false, message = message,
    )

    private fun partByType(typeSuffix: String): String? =
        rels.values.firstOrNull { !it.external && it.type.endsWith(typeSuffix) }?.target

    private fun loadSharedStrings(): List<String> {
        val input = partByType("/sharedStrings")?.let { pkg.open(it) } ?: return emptyList()
        return input.use { stream ->
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
            parser.setInput(stream, null)
            val strings = ArrayList<String>()
            val current = StringBuilder()
            var inPhonetic = false
            var inText = false
            while (true) {
                when (parser.next()) {
                    XmlPullParser.START_TAG -> when (parser.name) {
                        "si" -> current.clear()
                        "rPh" -> inPhonetic = true
                        "t" -> inText = !inPhonetic
                    }
                    XmlPullParser.TEXT -> if (inText) current.append(parser.text)
                    XmlPullParser.END_TAG -> when (parser.name) {
                        "t" -> inText = false
                        "rPh" -> inPhonetic = false
                        "si" -> strings += current.toString()
                    }
                    XmlPullParser.END_DOCUMENT -> break
                }
            }
            strings
        }
    }

    private class Xf(val formatCode: String?, val bold: Boolean, val align: CellAlign)
    private class Styles(val xfs: List<Xf>)

    private fun loadStyles(): Styles {
        val root = partByType("/styles")?.let { pkg.xml(it) } ?: return Styles(emptyList())
        val custom = root.child("numFmts")?.children("numFmt").orEmpty().associate {
            (it.attr("numFmtId")?.toIntOrNull() ?: -1) to it.attr("formatCode").orEmpty()
        }
        val boldFonts = root.child("fonts")?.children("font").orEmpty().map { font ->
            font.child("b")?.let { b -> b.attr("val").let { it == null || it == "1" || it == "true" } } == true
        }
        val xfs = root.child("cellXfs")?.children("xf").orEmpty().map { xf ->
            val numFmtId = xf.attr("numFmtId")?.toIntOrNull() ?: 0
            Xf(
                formatCode = custom[numFmtId] ?: XlsxNumberFormat.BUILT_IN[numFmtId],
                bold = boldFonts.getOrNull(xf.attr("fontId")?.toIntOrNull() ?: 0) == true,
                align = when (xf.child("alignment")?.attr("horizontal")) {
                    "left" -> CellAlign.LEFT
                    "center", "centerContinuous" -> CellAlign.CENTER
                    "right" -> CellAlign.RIGHT
                    else -> CellAlign.DEFAULT
                },
            )
        }
        return Styles(xfs)
    }

    companion object {
        const val DEFAULT_COLUMN_WIDTH = 8.43f
        private const val MAX_COLUMNS = 16_384
        /** Cap so giant sheets don't exhaust memory. */
        private const val MAX_ROWS_WITH_DATA = 100_000

        fun open(pkg: OoxmlPackage): XlsxWorkbook = XlsxWorkbook(pkg)

        private fun String?.isTrue() = this == "1" || this.equals("true", ignoreCase = true)

        /** "B12" -> 1 (column B) */
        fun columnOf(ref: String): Int {
            var column = 0
            for (c in ref) {
                if (c !in 'A'..'Z' && c !in 'a'..'z') break
                column = column * 26 + (c.uppercaseChar() - 'A' + 1)
            }
            return column - 1
        }

        /** 1 -> "B" */
        fun columnName(index: Int): String {
            var n = index + 1
            val sb = StringBuilder()
            while (n > 0) {
                val rem = (n - 1) % 26
                sb.append('A' + rem)
                n = (n - 1) / 26
            }
            return sb.reverse().toString()
        }
    }
}
