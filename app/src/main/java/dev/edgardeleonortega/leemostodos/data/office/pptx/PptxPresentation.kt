package dev.edgardeleonortega.leemostodos.data.office.pptx

import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.i18n.tr
import dev.edgardeleonortega.leemostodos.data.office.OoxmlPackage
import dev.edgardeleonortega.leemostodos.data.office.Relationship
import dev.edgardeleonortega.leemostodos.data.office.XNode
import java.io.Closeable
import java.io.IOException

// Slide model. All measurements in EMU (914,400 per inch).

data class Box(val x: Long, val y: Long, val w: Long, val h: Long)

enum class TextAlign { LEFT, CENTER, RIGHT, JUSTIFY }
enum class TextAnchor { TOP, MIDDLE, BOTTOM }

class TextRun(
    val text: String,
    val sizePt: Float,
    val bold: Boolean,
    val italic: Boolean,
    val underline: Boolean,
    val strike: Boolean,
    val color: Int,
)

class TextParagraph(
    val runs: List<TextRun>,
    val align: TextAlign,
    /** Formatted bullet or number ("•", "3.", "b)"), or null. */
    val bullet: String?,
    val bulletColor: Int?,
    val marginLeft: Long,
    val indent: Long,
    /** Height of the line when the paragraph has no text. */
    val emptySizePt: Float,
    /** 1.0 = single. */
    val lineSpacing: Float,
    val spaceBeforePt: Float,
    val spaceAfterPt: Float,
)

class TextBody(
    val paragraphs: List<TextParagraph>,
    val anchor: TextAnchor,
    val insetLeft: Long,
    val insetTop: Long,
    val insetRight: Long,
    val insetBottom: Long,
    val wrap: Boolean,
    /** Degrees; 90/270 for vertical text. */
    val rotation: Float,
)

sealed interface SlideElement {
    val box: Box
    val rotation: Float
    val flipH: Boolean
    val flipV: Boolean

    class Shape(
        override val box: Box,
        override val rotation: Float,
        override val flipH: Boolean,
        override val flipV: Boolean,
        val geometry: String,
        val fill: Int?,
        val line: Int?,
        val lineWidth: Long,
        val text: TextBody?,
        /** Replaces [fill]. */
        val gradient: FillGradient? = null,
        /** Clipped to the shape outline. */
        val imageFill: String? = null,
        /** custGeom, replaces [geometry]. */
        val customPaths: List<CustomPath>? = null,
    ) : SlideElement

    class Picture(
        override val box: Box,
        override val rotation: Float,
        override val flipH: Boolean,
        override val flipV: Boolean,
        val imagePath: String,
        /** Fractions (0..1) of each side: left, top, right, bottom. */
        val crop: FloatArray,
        /** EMF, WMF, TIFF: drawn as a placeholder box. */
        val unsupported: Boolean = false,
    ) : SlideElement

    class Line(
        override val box: Box,
        override val rotation: Float,
        override val flipH: Boolean,
        override val flipV: Boolean,
        val color: Int,
        val width: Long,
    ) : SlideElement

    class Chart(
        override val box: Box,
        val chart: ChartModel,
    ) : SlideElement {
        override val rotation = 0f
        override val flipH = false
        override val flipV = false
    }

    class Table(
        override val box: Box,
        val columnWidths: List<Long>,
        val rowHeights: List<Long>,
        /** Row by row; null = covered by a merged cell. */
        val cells: List<List<TableCell?>>,
    ) : SlideElement {
        override val rotation = 0f
        override val flipH = false
        override val flipV = false
    }
}

class TableCell(val text: TextBody?, val fill: Int?, val colSpan: Int, val rowSpan: Int)

/** Subpath in its own [w] × [h] space (0 = use the shape size in EMU). */
class CustomPath(val w: Double, val h: Double, val commands: List<PathCommand>, val filled: Boolean, val stroked: Boolean)

sealed interface PathCommand {
    class MoveTo(val x: Double, val y: Double) : PathCommand
    class LineTo(val x: Double, val y: Double) : PathCommand
    class CubicTo(val x1: Double, val y1: Double, val x2: Double, val y2: Double, val x3: Double, val y3: Double) : PathCommand
    class QuadTo(val x1: Double, val y1: Double, val x2: Double, val y2: Double) : PathCommand
    /** From the current point. Radii, plus start and sweep angles in degrees. */
    class ArcTo(val wR: Double, val hR: Double, val startDeg: Double, val sweepDeg: Double) : PathCommand
    object Close : PathCommand
}

/** Stops at 0..1. Linear with an angle in degrees (0 = left to right), or radial. */
class FillGradient(val colors: IntArray, val positions: FloatArray, val angle: Float, val radial: Boolean)

sealed interface Background {
    class Solid(val color: Int) : Background
    class Image(val imagePath: String) : Background
    class Gradient(val gradient: FillGradient) : Background
}

class Slide(val background: Background?, val elements: List<SlideElement>)

/**
 * A PPTX parsed into a drawable model: positions, text with formatting already resolved
 * (including what's inherited from layout and master), images and backgrounds.
 */
class PptxPresentation private constructor(private val pkg: OoxmlPackage) : Closeable {

    private val presentationPath = pkg.mainPart() ?: "ppt/presentation.xml"
    private val presentation = pkg.xml(presentationPath) ?: throw IOException(tr(R.string.err_pptx_empty))
    private val presentationRels = pkg.relationships(presentationPath)

    val width: Long = presentation.child("sldSz")?.attr("cx")?.toLongOrNull() ?: DEFAULT_WIDTH
    val height: Long = presentation.child("sldSz")?.attr("cy")?.toLongOrNull() ?: DEFAULT_HEIGHT

    private val slidePaths: List<String> = presentation.child("sldIdLst")?.children("sldId").orEmpty()
        .mapNotNull { id -> id.attr("r:id")?.let { presentationRels[it] }?.takeIf { !it.external }?.target }
        .filter { pkg.exists(it) }

    val slideCount: Int get() = slidePaths.size

    private val defaultTextStyle = presentation.child("defaultTextStyle")
    private val parts = HashMap<String, Part?>()

    override fun close() = pkg.close()

    fun bytes(path: String): ByteArray? = pkg.bytes(path)

    // Inheritance chain: slide -> layout -> master -> theme.

    private inner class Part(val path: String, val root: XNode) {
        val rels = pkg.relationships(path)
        private fun related(typeSuffix: String) =
            rels.values.firstOrNull { !it.external && it.type.endsWith(typeSuffix) }?.target
        val layout: Part? by lazy { related("/slideLayout")?.let(::part) }
        val master: Part? by lazy { related("/slideMaster")?.let(::part) ?: layout?.master }
        val theme: Theme by lazy { related("/theme")?.let { p -> pkg.xml(p)?.let { Theme(it, p) } } ?: master?.theme ?: Theme(null, null) }
        val spTree: XNode? get() = root.path("cSld", "spTree")

        /** Matching placeholder, by idx first, then by type. */
        fun placeholder(type: String, idx: String?): XNode? {
            val withPh = spTree?.children.orEmpty()
                .filter { it.name == "sp" || it.name == "pic" }
                .mapNotNull { s -> (s.path("nvSpPr", "nvPr", "ph") ?: s.path("nvPicPr", "nvPr", "ph"))?.let { s to it } }
            if (idx != null) withPh.firstOrNull { it.second.attr("idx") == idx }?.let { return it.first }
            val normalized = normalizeType(type)
            return withPh.firstOrNull { normalizeType(it.second.attr("type") ?: "body") == normalized }?.first
        }
    }

    private fun part(path: String): Part? = parts.getOrPut(path) { pkg.xml(path)?.let { Part(path, it) } }

    private inner class Theme(root: XNode?, path: String?) {
        val colors: Map<String, Int> = root?.path("themeElements", "clrScheme")?.children.orEmpty()
            .mapNotNull { c -> c.children.firstOrNull()?.let { colorValue(it) }?.let { c.name to it } }
            .toMap()
        /** Theme fill styles referenced by fillRef and bgRef (solid, gradient, picture). */
        val fillStyles: List<XNode> = root?.path("themeElements", "fmtScheme", "fillStyleLst")?.children.orEmpty()
        val bgFillStyles: List<XNode> = root?.path("themeElements", "fmtScheme", "bgFillStyleLst")?.children.orEmpty()
        val rels = path?.let { pkg.relationships(it) }.orEmpty()
    }

    fun loadSlide(index: Int): Slide {
        val slide = part(slidePaths[index]) ?: return Slide(null, emptyList())
        val ctx = Context(slide)
        val elements = mutableListOf<SlideElement>()
        // Template decorations (logos, bars, ornaments): master first, then layout, without their
        // placeholders. showMasterSp="0" hides them.
        val slideShowsTemplate = slide.root.attr("showMasterSp") != "0"
        val layout = slide.layout
        val master = slide.master
        if (slideShowsTemplate && layout?.root?.attr("showMasterSp") != "0" && master != null) {
            master.spTree?.let { readTree(it, ctx, Transform.IDENTITY, elements, master, skipPlaceholders = true) }
        }
        if (slideShowsTemplate && layout != null) {
            layout.spTree?.let { readTree(it, ctx, Transform.IDENTITY, elements, layout, skipPlaceholders = true) }
        }
        slide.spTree?.let { readTree(it, ctx, Transform.IDENTITY, elements, slide, skipPlaceholders = false) }
        return Slide(background(slide), elements)
    }

    private inner class Context(val slide: Part) {
        val layout get() = slide.layout
        val master get() = slide.master
        val theme get() = slide.theme
        /** Master color mapping (bg1 -> lt1, tx1 -> dk1...). */
        val colorMap: Map<String, String> = (slide.root.path("clrMapOvr", "overrideClrMapping")
            ?: slide.master?.root?.child("clrMap"))?.attrs ?: DEFAULT_COLOR_MAP

        fun color(node: XNode?): Int? = node?.let { resolveColor(it, this) }
    }

    private class Transform(val dx: Double, val dy: Double, val sx: Double, val sy: Double) {
        fun apply(b: Box) = Box(
            x = (dx + b.x * sx).toLong(), y = (dy + b.y * sy).toLong(),
            w = (b.w * sx).toLong(), h = (b.h * sy).toLong(),
        )
        companion object { val IDENTITY = Transform(0.0, 0.0, 1.0, 1.0) }
    }

    /**
     * [owner]: the part this tree belongs to (slide, layout or master), to resolve its images.
     * [skipPlaceholders]: in layouts and masters placeholders are just guides.
     */
    private fun readTree(
        tree: XNode,
        ctx: Context,
        t: Transform,
        out: MutableList<SlideElement>,
        owner: Part,
        skipPlaceholders: Boolean,
    ) {
        for (node in tree.children) {
            try {
                if (skipPlaceholders && isPlaceholder(node)) continue
                when (node.name) {
                    "sp" -> out += readShape(node, ctx, owner, t)
                    "pic" -> readPicture(node, ctx, owner, t)?.let { out += it }
                    "cxnSp" -> readLine(node, ctx, t)?.let { out += it }
                    "graphicFrame" -> readGraphicFrame(node, ctx, owner, t, out)
                    "grpSp" -> {
                        val xfrm = node.path("grpSpPr", "xfrm")
                        val off = xfrm?.child("off"); val ext = xfrm?.child("ext")
                        val chOff = xfrm?.child("chOff"); val chExt = xfrm?.child("chExt")
                        val sx = ratio(ext?.attr("cx"), chExt?.attr("cx"))
                        val sy = ratio(ext?.attr("cy"), chExt?.attr("cy"))
                        val inner = Transform(
                            dx = (off.long("x") - chOff.long("x") * sx) * t.sx + t.dx,
                            dy = (off.long("y") - chOff.long("y") * sy) * t.sy + t.dy,
                            sx = sx * t.sx, sy = sy * t.sy,
                        )
                        readTree(node, ctx, inner, out, owner, skipPlaceholders)
                    }
                    "AlternateContent" -> (node.child("Fallback") ?: node.child("Choice"))?.let {
                        readTree(it, ctx, t, out, owner, skipPlaceholders)
                    }
                }
            } catch (e: Exception) {
                // One weird object shouldn't take the whole slide down.
            }
        }
    }

    private fun isPlaceholder(node: XNode): Boolean =
        (node.path("nvSpPr", "nvPr", "ph") ?: node.path("nvPicPr", "nvPr", "ph")
            ?: node.path("nvGraphicFramePr", "nvPr", "ph")) != null

    private fun ratio(a: String?, b: String?): Double {
        val x = a?.toDoubleOrNull() ?: return 1.0
        val y = b?.toDoubleOrNull()?.takeIf { it != 0.0 } ?: return 1.0
        return x / y
    }

    private fun XNode?.long(name: String): Long = this?.attr(name)?.toLongOrNull() ?: 0L

    private class Placement(val box: Box, val rotation: Float, val flipH: Boolean, val flipV: Boolean)

    private fun placement(xfrm: XNode?): Placement? {
        val off = xfrm?.child("off") ?: return null
        val ext = xfrm.child("ext") ?: return null
        return Placement(
            Box(off.long("x"), off.long("y"), ext.long("cx"), ext.long("cy")),
            rotation = (xfrm.attr("rot")?.toLongOrNull() ?: 0L) / 60000f,
            flipH = xfrm.attr("flipH") == "1",
            flipV = xfrm.attr("flipV") == "1",
        )
    }

    /** Matching placeholders in the layout and master, to inherit position and style. */
    private fun inherited(node: XNode, ctx: Context): Pair<XNode?, XNode?> {
        val ph = (node.path("nvSpPr", "nvPr", "ph") ?: node.path("nvPicPr", "nvPr", "ph")) ?: return null to null
        val type = ph.attr("type") ?: "body"
        val idx = ph.attr("idx")
        val fromLayout = ctx.layout?.placeholder(type, idx)
        val fromMaster = ctx.master?.placeholder(type, if (fromLayout != null) null else idx)
            ?: ctx.master?.placeholder(type, null)
        return fromLayout to fromMaster
    }

    private fun readShape(sp: XNode, ctx: Context, owner: Part, t: Transform): List<SlideElement> {
        val (layoutPh, masterPh) = inherited(sp, ctx)
        val place = placement(sp.path("spPr", "xfrm"))
            ?: placement(layoutPh?.path("spPr", "xfrm"))
            ?: placement(masterPh?.path("spPr", "xfrm"))
            ?: return emptyList()
        val spPr = sp.child("spPr")
        val style = sp.child("style")
        val geometry = spPr?.child("prstGeom")?.attr("prst") ?: "rect"
        val customPaths = spPr?.child("custGeom")?.let(::customPaths)?.takeIf { it.isNotEmpty() }
        // Own fill, otherwise the style's (fillRef points to a theme fill).
        val fillSpec = fillOf(spPr, ctx, owner)
            ?: style?.child("fillRef")?.let { ref -> themeFill(ref.attr("idx")?.toIntOrNull() ?: 0, ctx.color(ref), ctx) }
        val fill = fillSpec?.color
        val gradient = fillSpec?.gradient
        val imageFill = fillSpec?.image
        val ln = spPr?.child("ln")
        val lineColor = when {
            ln?.child("noFill") != null -> null
            ln?.child("solidFill") != null -> ctx.color(ln.child("solidFill"))
            else -> style?.child("lnRef")?.takeIf { (it.attr("idx")?.toIntOrNull() ?: 0) > 0 }?.let { ctx.color(it) }
        }
        val lineWidth = ln?.attr("w")?.toLongOrNull() ?: 12700L
        val isTitle = sp.path("nvSpPr", "nvPr", "ph")?.attr("type").let { it == "title" || it == "ctrTitle" }
        val isPlaceholder = sp.path("nvSpPr", "nvPr", "ph") != null
        val fontRefColor = style?.child("fontRef")?.let { ctx.color(it) }
        val text = sp.child("txBody")?.let {
            readText(it, layoutPh?.child("txBody"), masterPh?.child("txBody"), ctx,
                if (isTitle) "title" else if (isPlaceholder) "body" else "other", fontRefColor)
        }
        if (fill == null && gradient == null && imageFill == null && lineColor == null && text == null) return emptyList()
        // SmartArt can put the text in a different box than the shape (txXfrm).
        val textPlace = sp.child("txXfrm")?.let(::placement)
        val shape = SlideElement.Shape(t.apply(place.box), place.rotation, place.flipH, place.flipV,
            geometry, fill, lineColor, lineWidth, if (textPlace == null) text else null, gradient, imageFill, customPaths)
        if (textPlace == null || text == null) return listOf(shape)
        val label = SlideElement.Shape(t.apply(textPlace.box), textPlace.rotation, false, false,
            "rect", null, null, 0L, text)
        return listOf(shape, label)
    }

    private fun readPicture(pic: XNode, ctx: Context, owner: Part, t: Transform): SlideElement? {
        val (layoutPh, masterPh) = inherited(pic, ctx)
        val place = placement(pic.path("spPr", "xfrm"))
            ?: placement(layoutPh?.path("spPr", "xfrm"))
            ?: placement(masterPh?.path("spPr", "xfrm"))
            ?: return null
        val blipFill = pic.child("blipFill") ?: return null
        val embed = blipFill.child("blip")?.attr("r:embed") ?: return null
        val path = owner.rels[embed]?.takeIf { !it.external }?.target ?: return null
        // EMF/WMF/TIFF can't be drawn; leave a box so it doesn't look like a hole.
        val unsupported = OoxmlPackage.imageMediaType(path) == null
        val src = blipFill.child("srcRect")
        val crop = FloatArray(4) { i ->
            (src?.attr(listOf("l", "t", "r", "b")[i])?.toFloatOrNull() ?: 0f) / 100_000f
        }
        return SlideElement.Picture(t.apply(place.box), place.rotation, place.flipH, place.flipV, path, crop, unsupported)
    }

    private fun readLine(cxn: XNode, ctx: Context, t: Transform): SlideElement? {
        val place = placement(cxn.path("spPr", "xfrm")) ?: return null
        val ln = cxn.path("spPr", "ln")
        if (ln?.child("noFill") != null) return null
        val color = ln?.child("solidFill")?.let { ctx.color(it) }
            ?: cxn.path("style", "lnRef")?.let { ctx.color(it) }
            ?: 0xFF000000.toInt()
        return SlideElement.Line(t.apply(place.box), place.rotation, place.flipH, place.flipV, color,
            ln?.attr("w")?.toLongOrNull() ?: 12700L)
    }

    /** Tables, charts and SmartArt all live in a graphicFrame. */
    private fun readGraphicFrame(frame: XNode, ctx: Context, owner: Part, t: Transform, out: MutableList<SlideElement>) {
        val place = placement(frame.child("xfrm")) ?: return
        val data = frame.path("graphic", "graphicData") ?: return
        when {
            data.child("tbl") != null -> readTable(frame, place, ctx, t)?.let { out += it }
            data.child("chart") != null -> {
                val path = data.child("chart")?.attr("r:id")?.let { owner.rels[it] }?.takeIf { !it.external }?.target ?: return
                readChart(path, ctx)?.let { out += SlideElement.Chart(t.apply(place.box), it) }
            }
            data.child("relIds") != null -> readSmartArt(data.child("relIds")!!, place, ctx, owner, t, out)
        }
    }

    /**
     * Besides the data, PowerPoint stores a pre-rendered drawing (ppt/diagrams/drawingN.xml) made
     * of
     * plain shapes. We draw that.
     */
    private fun readSmartArt(relIds: XNode, place: Placement, ctx: Context, owner: Part, t: Transform, out: MutableList<SlideElement>) {
        val dataPath = relIds.attr("r:dm")?.let { owner.rels[it] }?.target
        // The data part says which of the slide's relationships is the drawing.
        val drawingId = dataPath?.let { pkg.xml(it) }?.find("dataModelExt")?.attr("relId")
        val drawingPath = drawingId?.let { owner.rels[it]?.target }
            ?: owner.rels.values.filter { it.type.endsWith("/diagramDrawing") }.singleOrNull()?.target
            ?: return
        val drawing = part(drawingPath) ?: return
        val tree = drawing.root.child("spTree") ?: drawing.root.find("spTree") ?: return
        // Drawing positions are relative to the SmartArt frame.
        val inner = Transform(
            dx = t.dx + place.box.x * t.sx,
            dy = t.dy + place.box.y * t.sy,
            sx = t.sx, sy = t.sy,
        )
        readTree(tree, ctx, inner, out, drawing, skipPlaceholders = false)
    }

    private fun readTable(frame: XNode, place: Placement, ctx: Context, t: Transform): SlideElement? {
        val table = frame.path("graphic", "graphicData", "tbl") ?: return null
        val columns = table.child("tblGrid")?.children("gridCol").orEmpty().map { it.long("w") }
        val rows = table.children("tr")
        // Approximates PowerPoint's default table style: header in the theme's accent with white
        // text, banded rows in a light tint.
        val tblPr = table.child("tblPr")
        val styled = tblPr?.child("tableStyleId") != null
        val firstRow = styled && tblPr?.attr("firstRow") == "1"
        val banded = styled && tblPr?.attr("bandRow") == "1"
        val accent = themeColor("accent1", ctx) ?: 0xFF4F81BD.toInt()
        val cells = rows.mapIndexed { rowIndex, tr ->
            val header = firstRow && rowIndex == 0
            val styleFill = when {
                !styled -> null
                header -> accent
                banded && (rowIndex - (if (firstRow) 1 else 0)) % 2 == 0 -> tint(accent, 0.2f)
                else -> tint(accent, 0.1f)
            }
            tr.children("tc").map { tc ->
                if (tc.attr("hMerge") == "1" || tc.attr("vMerge") == "1") {
                    null
                } else {
                    TableCell(
                        text = tc.child("txBody")?.let {
                            readText(it, null, null, ctx, "other", null, tableCell = tc.child("tcPr"),
                                tableTextColor = if (header) themeColor("lt1", ctx) ?: 0xFFFFFFFF.toInt() else null,
                                tableTextBold = header)
                        },
                        fill = fillColor(tc.child("tcPr"), ctx) ?: styleFill,
                        colSpan = tc.attr("gridSpan")?.toIntOrNull() ?: 1,
                        rowSpan = tc.attr("rowSpan")?.toIntOrNull() ?: 1,
                    )
                }
            }
        }
        return SlideElement.Table(t.apply(place.box), columns.map { (it * t.sx).toLong() },
            rows.map { (it.long("h") * t.sy).toLong() }, cells)
    }

    private fun readText(
        txBody: XNode,
        layoutBody: XNode?,
        masterBody: XNode?,
        ctx: Context,
        styleKind: String, // "title" | "body" | "other"
        fontRefColor: Int?,
        tableCell: XNode? = null,
        tableTextColor: Int? = null,
        tableTextBold: Boolean = false,
    ): TextBody? {
        val bodyPrs = listOfNotNull(txBody.child("bodyPr"), layoutBody?.child("bodyPr"), masterBody?.child("bodyPr"))
        fun bodyAttr(name: String) = bodyPrs.firstNotNullOfOrNull { it.attr(name) }

        val masterStyles = ctx.master?.root?.child("txStyles")
        val classStyle = when (styleKind) {
            "title" -> masterStyles?.child("titleStyle")
            "body" -> masterStyles?.child("bodyStyle")
            else -> masterStyles?.child("otherStyle") ?: defaultTextStyle
        }
        // Per-level styles, most specific first.
        val styleChain = listOfNotNull(
            txBody.child("lstStyle"), layoutBody?.child("lstStyle"), masterBody?.child("lstStyle"), classStyle,
            if (styleKind == "other") defaultTextStyle else null,
        )
        val autofit = bodyPrs.firstNotNullOfOrNull { it.child("normAutofit") }
        val fontScale = (autofit?.attr("fontScale")?.toFloatOrNull() ?: 100_000f) / 100_000f
        val spacingReduction = (autofit?.attr("lnSpcReduction")?.toFloatOrNull() ?: 0f) / 100_000f

        val numbering = HashMap<Int, Int>()
        val paragraphs = txBody.children("p").map { p ->
            val pPr = p.child("pPr")
            val level = pPr?.attr("lvl")?.toIntOrNull()?.coerceIn(0, 8) ?: 0
            val levelStyles = styleChain.mapNotNull { it.child("lvl${level + 1}pPr") }
            fun pAttr(name: String) = pPr?.attr(name) ?: levelStyles.firstNotNullOfOrNull { it.attr(name) }
            fun pChild(name: String) = pPr?.child(name) ?: levelStyles.firstNotNullOfOrNull { it.child(name) }
            val defRPrs = levelStyles.mapNotNull { it.child("defRPr") }
            // The text box's own color (its lstStyle) wins over the shape's (fontRef).
            val ownColor = txBody.child("lstStyle")?.child("lvl${level + 1}pPr")?.path("defRPr", "solidFill")?.let { ctx.color(it) }
            val runColor = ownColor ?: fontRefColor ?: tableTextColor

            val runs = mutableListOf<TextRun>()
            p.children.forEach { child ->
                when (child.name) {
                    "r", "fld" -> {
                        val rPr = child.child("rPr")
                        val text = child.child("t")?.text.orEmpty()
                        if (text.isNotEmpty()) runs += makeRun(text, rPr, defRPrs, ctx, fontScale, runColor, tableTextBold)
                    }
                    "br" -> runs += makeRun("\n", child.child("rPr"), defRPrs, ctx, fontScale, runColor, tableTextBold)
                }
            }
            val emptySize = (p.child("endParaRPr")?.attr("sz")?.toFloatOrNull()
                ?: defRPrs.firstNotNullOfOrNull { it.attr("sz")?.toFloatOrNull() } ?: DEFAULT_SIZE) / 100f * fontScale

            val hasText = runs.any { it.text.isNotBlank() }
            // Closest bullet definition: the paragraph's or the inherited style's.
            fun hasBulletSpec(n: XNode) = n.child("buNone") != null || n.child("buChar") != null || n.child("buAutoNum") != null
            val bulletSpec = pPr?.takeIf(::hasBulletSpec) ?: levelStyles.firstOrNull(::hasBulletSpec)
            val autoNum = bulletSpec?.child("buAutoNum")
            val bullet = when {
                !hasText || bulletSpec == null || bulletSpec.child("buNone") != null -> null
                autoNum != null -> {
                    val start = autoNum.attr("startAt")?.toIntOrNull() ?: 1
                    val n = numbering.merge(level, start) { old, _ -> old + 1 }!!
                    (level + 1 until 9).forEach { numbering.remove(it) }
                    autoNumber(n, autoNum.attr("type") ?: "arabicPeriod")
                }
                else -> bulletSpec.child("buChar")?.attr("char")?.let { normalizeBullet(it) }
            }
            if (autoNum == null && hasText) numbering.remove(level)

            val lineSpacing = pChild("lnSpc")?.child("spcPct")?.attr("val")?.toFloatOrNull()?.div(100_000f)
            TextParagraph(
                runs = runs,
                align = when (pAttr("algn")) {
                    "ctr" -> TextAlign.CENTER
                    "r" -> TextAlign.RIGHT
                    "just", "dist" -> TextAlign.JUSTIFY
                    else -> TextAlign.LEFT
                },
                bullet = bullet,
                bulletColor = pChild("buClr")?.let { ctx.color(it) },
                marginLeft = pAttr("marL")?.toLongOrNull() ?: 0L,
                indent = pAttr("indent")?.toLongOrNull() ?: 0L,
                emptySizePt = emptySize,
                lineSpacing = ((lineSpacing ?: 1f) - spacingReduction).coerceAtLeast(0.5f),
                spaceBeforePt = (pChild("spcBef")?.child("spcPts")?.attr("val")?.toFloatOrNull() ?: 0f) / 100f * fontScale,
                spaceAfterPt = (pChild("spcAft")?.child("spcPts")?.attr("val")?.toFloatOrNull() ?: 0f) / 100f * fontScale,
            )
        }
        if (paragraphs.none { p -> p.runs.any { it.text.isNotBlank() } }) return null

        val vert = bodyAttr("vert")
        val anchorAttr = tableCell?.attr("anchor") ?: bodyAttr("anchor")
        return TextBody(
            paragraphs = paragraphs,
            anchor = when (anchorAttr) {
                "ctr" -> TextAnchor.MIDDLE
                "b" -> TextAnchor.BOTTOM
                else -> TextAnchor.TOP
            },
            insetLeft = (tableCell?.attr("marL") ?: bodyAttr("lIns"))?.toLongOrNull() ?: 91_440L,
            insetTop = (tableCell?.attr("marT") ?: bodyAttr("tIns"))?.toLongOrNull() ?: 45_720L,
            insetRight = (tableCell?.attr("marR") ?: bodyAttr("rIns"))?.toLongOrNull() ?: 91_440L,
            insetBottom = (tableCell?.attr("marB") ?: bodyAttr("bIns"))?.toLongOrNull() ?: 45_720L,
            wrap = bodyAttr("wrap") != "none",
            rotation = when (vert) {
                "vert", "eaVert" -> 90f
                "vert270" -> 270f
                else -> 0f
            },
        )
    }

    private fun makeRun(
        text: String,
        rPr: XNode?,
        defRPrs: List<XNode>,
        ctx: Context,
        fontScale: Float,
        preferredColor: Int?,
        defaultBold: Boolean = false,
    ): TextRun {
        fun attr(name: String) = rPr?.attr(name) ?: defRPrs.firstNotNullOfOrNull { it.attr(name) }
        fun on(name: String) = attr(name).let { it == "1" || it == "true" } || (name == "b" && defaultBold && rPr?.attr("b") == null)
        val runColor = rPr?.child("solidFill")?.let { ctx.color(it) }
        val inheritedColor = defRPrs.firstNotNullOfOrNull { it.child("solidFill") }?.let { ctx.color(it) }
        val size = (attr("sz")?.toFloatOrNull() ?: DEFAULT_SIZE) / 100f * fontScale
        return TextRun(
            text = text,
            sizePt = size,
            bold = on("b"),
            italic = on("i"),
            underline = attr("u").let { it != null && it != "none" },
            strike = attr("strike").let { it != null && it != "noStrike" },
            color = runColor ?: preferredColor ?: inheritedColor ?: themeColor("tx1", ctx) ?: 0xFF000000.toInt(),
        )
    }

    private fun customPaths(custGeom: XNode): List<CustomPath> {
        // Only constant guides ("val 1234"); full formulas are rare in freeform shapes.
        val guides = HashMap<String, Double>()
        (custGeom.child("avLst")?.children("gd").orEmpty() + custGeom.child("gdLst")?.children("gd").orEmpty()).forEach { gd ->
            val name = gd.attr("name") ?: return@forEach
            val formula = gd.attr("fmla") ?: return@forEach
            if (formula.startsWith("val ")) formula.substring(4).trim().toDoubleOrNull()?.let { guides[name] = it }
        }
        return custGeom.path("pathLst")?.children("path").orEmpty().map { path ->
            val w = path.attr("w")?.toDoubleOrNull() ?: 0.0
            val h = path.attr("h")?.toDoubleOrNull() ?: 0.0
            fun v(s: String?): Double = s?.toDoubleOrNull() ?: guides[s] ?: when (s) {
                "w", "r" -> w
                "h", "b" -> h
                "wd2", "hc" -> w / 2
                "hd2", "vc" -> h / 2
                "wd4" -> w / 4
                "hd4" -> h / 4
                else -> 0.0
            }
            fun pts(n: XNode) = n.children("pt").map { v(it.attr("x")) to v(it.attr("y")) }
            val commands = path.children.mapNotNull { c ->
                when (c.name) {
                    "moveTo" -> pts(c).firstOrNull()?.let { PathCommand.MoveTo(it.first, it.second) }
                    "lnTo" -> pts(c).firstOrNull()?.let { PathCommand.LineTo(it.first, it.second) }
                    "cubicBezTo" -> pts(c).takeIf { it.size >= 3 }?.let {
                        PathCommand.CubicTo(it[0].first, it[0].second, it[1].first, it[1].second, it[2].first, it[2].second)
                    }
                    "quadBezTo" -> pts(c).takeIf { it.size >= 2 }?.let {
                        PathCommand.QuadTo(it[0].first, it[0].second, it[1].first, it[1].second)
                    }
                    "arcTo" -> PathCommand.ArcTo(v(c.attr("wR")), v(c.attr("hR")), v(c.attr("stAng")) / 60_000.0, v(c.attr("swAng")) / 60_000.0)
                    "close" -> PathCommand.Close
                    else -> null
                }
            }
            CustomPath(
                w = w, h = h, commands = commands,
                filled = path.attr("fill") != "none",
                stroked = path.attr("stroke").let { it != "0" && it != "false" },
            )
        }
    }

    /** Uses the values PowerPoint caches next to the chart, so no embedded workbook is needed. */
    private fun readChart(path: String, ctx: Context): ChartModel? {
        val root = pkg.xml(path) ?: return null
        val chart = root.child("chart") ?: return null
        val plot = chart.child("plotArea") ?: return null
        val typeNode = plot.children.firstOrNull { it.name in CHART_TYPES } ?: return null
        val kind = when (typeNode.name) {
            "barChart", "bar3DChart" -> ChartKind.BAR
            "areaChart", "area3DChart" -> ChartKind.AREA
            "pieChart", "pie3DChart", "ofPieChart" -> ChartKind.PIE
            "doughnutChart" -> ChartKind.DOUGHNUT
            "scatterChart", "bubbleChart" -> ChartKind.SCATTER
            else -> ChartKind.LINE // lineChart, line3DChart, radarChart, stockChart
        }
        val stacking = when (typeNode.child("grouping")?.attr("val")) {
            "stacked" -> ChartStacking.STACKED
            "percentStacked" -> ChartStacking.PERCENT
            else -> ChartStacking.NONE
        }
        val chartPart = Part(path, root) // for the chart's own images and fills
        fun accent(i: Int): Int {
            val base = themeColor("accent${i % 6 + 1}", ctx) ?: DEFAULT_ACCENTS[i % 6]
            // From the 7th series on, colors repeat darker.
            return if (i >= 6) applyShade(base, 0.6) else base
        }
        val series = typeNode.children("ser").mapIndexed { i, ser ->
            val spPr = ser.child("spPr")
            val own = spPr?.let { fillOf(it, ctx, chartPart)?.color }
                ?: spPr?.path("ln", "solidFill")?.let { ctx.color(it) }
            val values = cachedValues(ser.child("val") ?: ser.child("yVal")).map { it?.toDoubleOrNull() }
            val pointCount = values.size
            val pointColors = if (kind == ChartKind.PIE || kind == ChartKind.DOUGHNUT) {
                val custom = ser.children("dPt").mapNotNull { dPt ->
                    val idx = dPt.child("idx")?.attr("val")?.toIntOrNull() ?: return@mapNotNull null
                    dPt.child("spPr")?.let { fillOf(it, ctx, chartPart)?.color }?.let { idx to it }
                }.toMap()
                List(pointCount) { p -> custom[p] ?: accent(p) }
            } else {
                null
            }
            ChartSeries(
                name = ser.child("tx")?.find("v")?.text?.takeIf { it.isNotBlank() } ?: tr(R.string.chart_series_n, i + 1),
                values = values,
                xValues = ser.child("xVal")?.let { x -> cachedValues(x).map { it?.toDoubleOrNull() } },
                color = own ?: accent(i),
                pointColors = pointColors,
            )
        }
        if (series.isEmpty()) return null
        val categories = cachedValues(typeNode.children("ser").firstNotNullOfOrNull { it.child("cat") ?: it.child("xVal") })
            .map { it.orEmpty() }
        val titleNode = chart.child("title")
        val title = titleNode?.let { tn ->
            tn.find("rich")?.findAll("t")?.joinToString("") { it.text }?.takeIf { it.isNotBlank() }
                ?: tn.find("v")?.text?.takeIf { it.isNotBlank() }
                ?: series.singleOrNull()?.name // no title text: fall back to the only series' name
        } ?: if (chart.child("autoTitleDeleted")?.attr("val") != "1" && series.size == 1 &&
            (kind == ChartKind.PIE || kind == ChartKind.DOUGHNUT)) series[0].name else null
        val legendPos = chart.child("legend")?.let { it.child("legendPos")?.attr("val") ?: "r" }
        return ChartModel(
            kind = kind,
            horizontal = typeNode.child("barDir")?.attr("val") == "bar",
            stacking = stacking,
            title = title,
            categories = categories,
            series = series,
            legend = when (legendPos) {
                null -> null
                "b" -> ChartLegend.BOTTOM
                "t" -> ChartLegend.TOP
                "l" -> ChartLegend.LEFT
                else -> ChartLegend.RIGHT
            },
            holeSize = ((typeNode.child("holeSize")?.attr("val")?.toFloatOrNull() ?: 50f) / 100f).coerceIn(0.1f, 0.9f),
            gapWidth = ((typeNode.child("gapWidth")?.attr("val")?.toFloatOrNull() ?: 150f) / 100f).coerceIn(0f, 5f),
            scatterLines = typeNode.child("scatterStyle")?.attr("val")?.let { it.contains("line", true) || it.contains("smooth", true) } ?: true,
            textColor = themeColor("tx1", ctx) ?: 0xFF404040.toInt(),
            gridColor = 0xFFD9D9D9.toInt(),
        )
    }

    /**
     * Cached values of a reference (strCache, numCache, multiLvlStrCache or literals), by index.
     */
    private fun cachedValues(ref: XNode?): List<String?> {
        ref ?: return emptyList()
        val cache = ref.find("strCache") ?: ref.find("numCache") ?: ref.find("multiLvlStrCache")?.child("lvl")
            ?: ref.find("strLit") ?: ref.find("numLit") ?: return emptyList()
        val points = cache.children("pt")
        val count = maxOf(cache.child("ptCount")?.attr("val")?.toIntOrNull() ?: 0,
            (points.maxOfOrNull { it.attr("idx")?.toIntOrNull() ?: 0 } ?: -1) + 1)
        val out = arrayOfNulls<String>(count.coerceAtMost(10_000))
        points.forEach { pt ->
            val idx = pt.attr("idx")?.toIntOrNull() ?: return@forEach
            if (idx in out.indices) out[idx] = pt.child("v")?.text
        }
        return out.toList()
    }

    private fun fillColor(spPr: XNode?, ctx: Context): Int? {
        spPr ?: return null
        spPr.child("solidFill")?.let { return ctx.color(it) }
        spPr.child("gradFill")?.let { grad ->
            return grad.path("gsLst")?.children("gs")?.firstOrNull()?.let { ctx.color(it) }
        }
        return null
    }

    /** Resolved fill; all null = no fill. */
    private class FillSpec(val color: Int? = null, val gradient: FillGradient? = null, val image: String? = null)

    /** Fill declared in [props] (spPr, bgPr...); null if unspecified, i.e. inherited. */
    private fun fillOf(props: XNode?, ctx: Context, owner: Part, ph: Int? = null): FillSpec? {
        props ?: return null
        props.child("noFill")?.let { return FillSpec() }
        props.child("solidFill")?.let { return FillSpec(color = resolveColor(it, ctx, ph)) }
        props.child("gradFill")?.let { grad ->
            val g = gradientOf(grad, ctx, ph) ?: return null
            return FillSpec(color = g.colors.first(), gradient = g)
        }
        props.child("blipFill")?.let { blip -> imageOf(blip, owner.rels)?.let { return FillSpec(image = it) } }
        // Patterns (pattFill): use the foreground color.
        props.child("pattFill")?.let { patt -> resolveColor(patt.child("fgClr") ?: patt, ctx, ph)?.let { return FillSpec(color = it) } }
        return null
    }

    /**
     * Theme fill by index (fillRef/bgRef): 1-999 regular fills, 1001+ background fills. phClr =
     * [ph].
     */
    private fun themeFill(idx: Int, ph: Int?, ctx: Context): FillSpec? {
        if (idx <= 0) return null
        val list = if (idx >= 1001) ctx.theme.bgFillStyles else ctx.theme.fillStyles
        val styleNode = list.getOrNull(if (idx >= 1001) idx - 1001 else idx - 1) ?: return ph?.let { FillSpec(color = it) }
        return when (styleNode.name) {
            "noFill" -> FillSpec()
            "solidFill" -> FillSpec(color = resolveColor(styleNode, ctx, ph) ?: ph)
            "gradFill" -> gradientOf(styleNode, ctx, ph)?.let { FillSpec(color = it.colors.first(), gradient = it) }
            "blipFill" -> imageOf(styleNode, ctx.theme.rels)?.let { FillSpec(image = it) }
            else -> ph?.let { FillSpec(color = it) }
        } ?: ph?.let { FillSpec(color = it) }
    }

    private fun imageOf(blipFill: XNode, rels: Map<String, Relationship>): String? {
        val id = blipFill.child("blip")?.attr("r:embed") ?: return null
        return rels[id]?.takeIf { !it.external && OoxmlPackage.imageMediaType(it.target) != null }?.target
    }

    private fun gradientOf(grad: XNode, ctx: Context, ph: Int?): FillGradient? {
        val stops = grad.path("gsLst")?.children("gs").orEmpty().mapNotNull { gs ->
            val color = resolveColor(gs, ctx, ph) ?: return@mapNotNull null
            ((gs.attr("pos")?.toFloatOrNull() ?: 0f) / 100_000f).coerceIn(0f, 1f) to color
        }.sortedBy { it.first }
        if (stops.isEmpty()) return null
        val all = if (stops.size == 1) listOf(0f to stops[0].second, 1f to stops[0].second) else stops
        return FillGradient(
            colors = all.map { it.second }.toIntArray(),
            positions = all.map { it.first }.toFloatArray(),
            angle = (grad.child("lin")?.attr("ang")?.toFloatOrNull() ?: 0f) / 60_000f,
            radial = grad.child("path") != null,
        )
    }

    private fun background(slide: Part): Background? {
        val ctx = Context(slide)
        for (p in listOfNotNull(slide, slide.layout, slide.master)) {
            val bg = p.root.path("cSld", "bg") ?: continue
            val spec = bg.child("bgPr")?.let { fillOf(it, ctx, p) }
                ?: bg.child("bgRef")?.let { ref -> themeFill(ref.attr("idx")?.toIntOrNull() ?: 0, ctx.color(ref), ctx) }
                ?: continue
            return when {
                spec.image != null -> Background.Image(spec.image)
                spec.gradient != null -> Background.Gradient(spec.gradient)
                spec.color != null -> Background.Solid(spec.color)
                else -> null
            }
        }
        return Background.Solid(themeColor("bg1", ctx) ?: 0xFFFFFFFF.toInt())
    }

    /** First color inside [node] (srgbClr, schemeClr...) with its modifiers applied. */
    private fun resolveColor(node: XNode, ctx: Context, ph: Int? = null): Int? {
        val colorNode = if (node.name in COLOR_TAGS) node else node.children.firstOrNull { it.name in COLOR_TAGS } ?: return null
        val base = when (colorNode.name) {
            // phClr = "the color of whoever uses this style" (from fillRef/bgRef).
            "schemeClr" -> if (colorNode.attr("val") == "phClr" && ph != null) ph else themeColor(colorNode.attr("val") ?: return null, ctx)
            else -> colorValue(colorNode)
        } ?: return null
        return applyModifiers(base, colorNode)
    }

    private fun themeColor(name: String, ctx: Context): Int? {
        val mapped = when (name) {
            "bg1", "tx1", "bg2", "tx2" -> ctx.colorMap[name] ?: DEFAULT_COLOR_MAP[name]
            "phClr" -> "tx1".let { ctx.colorMap[it] ?: "dk1" }
            else -> name
        } ?: name
        return ctx.theme.colors[mapped]
    }

    companion object {
        private const val DEFAULT_WIDTH = 12_192_000L // 16:9
        private const val DEFAULT_HEIGHT = 6_858_000L
        private const val DEFAULT_SIZE = 1800f
        private val COLOR_TAGS = setOf("srgbClr", "schemeClr", "sysClr", "prstClr", "scrgbClr", "hslClr")
        private val DEFAULT_COLOR_MAP = mapOf("bg1" to "lt1", "tx1" to "dk1", "bg2" to "lt2", "tx2" to "dk2")

        fun open(pkg: OoxmlPackage): PptxPresentation = PptxPresentation(pkg)

        private val CHART_TYPES = setOf(
            "barChart", "bar3DChart", "lineChart", "line3DChart", "areaChart", "area3DChart", "pieChart", "pie3DChart",
            "ofPieChart", "doughnutChart", "scatterChart", "bubbleChart", "radarChart", "stockChart",
        )
        /** Office defaults, for themes that don't define them. */
        private val DEFAULT_ACCENTS = intArrayOf(
            0xFF4472C4.toInt(), 0xFFED7D31.toInt(), 0xFFA5A5A5.toInt(), 0xFFFFC000.toInt(), 0xFF5B9BD5.toInt(), 0xFF70AD47.toInt(),
        )

        private fun applyShade(argb: Int, factor: Double): Int {
            fun ch(shift: Int) = ((argb shr shift and 0xFF) * factor).toInt().coerceIn(0, 255)
            return (argb and 0xFF000000.toInt()) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
        }

        private fun normalizeType(type: String) = when (type) {
            "ctrTitle", "title" -> "title"
            "subTitle", "body", "obj" -> "body"
            else -> type
        }

        /** Base color, before modifiers. */
        private fun colorValue(node: XNode): Int? = when (node.name) {
            "srgbClr" -> node.attr("val")?.toLongOrNull(16)?.let { (0xFF000000 or it).toInt() }
            "sysClr" -> (node.attr("lastClr") ?: if (node.attr("val") == "window") "FFFFFF" else "000000")
                .toLongOrNull(16)?.let { (0xFF000000 or it).toInt() }
            "prstClr" -> when (node.attr("val")) {
                "white" -> 0xFFFFFFFF.toInt()
                "black" -> 0xFF000000.toInt()
                "red" -> 0xFFFF0000.toInt()
                "green" -> 0xFF008000.toInt()
                "blue" -> 0xFF0000FF.toInt()
                "yellow" -> 0xFFFFFF00.toInt()
                "gray", "grey" -> 0xFF808080.toInt()
                else -> 0xFF000000.toInt()
            }
            "scrgbClr" -> {
                fun c(n: String) = ((node.attr(n)?.toFloatOrNull() ?: 0f) / 100_000f * 255).toInt().coerceIn(0, 255)
                (0xFF shl 24) or (c("r") shl 16) or (c("g") shl 8) or c("b")
            }
            else -> null
        }

        /** lumMod/lumOff (Office's lighter/darker variants), tint, shade and alpha. */
        private fun applyModifiers(argb: Int, node: XNode): Int {
            var r = (argb shr 16 and 0xFF) / 255.0
            var g = (argb shr 8 and 0xFF) / 255.0
            var b = (argb and 0xFF) / 255.0
            var alpha = 1.0
            for (m in node.children) {
                val v = (m.attr("val")?.toDoubleOrNull() ?: continue) / 100_000.0
                when (m.name) {
                    "lumMod", "lumOff" -> {
                        val hsl = rgbToHsl(r, g, b)
                        val l = if (m.name == "lumMod") hsl[2] * v else hsl[2] + v
                        val rgb = hslToRgb(hsl[0], hsl[1], l.coerceIn(0.0, 1.0))
                        r = rgb[0]; g = rgb[1]; b = rgb[2]
                    }
                    "tint" -> { r += (1 - r) * (1 - v); g += (1 - g) * (1 - v); b += (1 - b) * (1 - v) }
                    "shade" -> { r *= v; g *= v; b *= v }
                    "alpha" -> alpha = v
                }
            }
            fun ch(x: Double) = (x.coerceIn(0.0, 1.0) * 255 + 0.5).toInt()
            return (ch(alpha) shl 24) or (ch(r) shl 16) or (ch(g) shl 8) or ch(b)
        }

        private fun rgbToHsl(r: Double, g: Double, b: Double): DoubleArray {
            val max = maxOf(r, g, b); val min = minOf(r, g, b)
            val l = (max + min) / 2
            if (max == min) return doubleArrayOf(0.0, 0.0, l)
            val d = max - min
            val s = if (l > 0.5) d / (2 - max - min) else d / (max + min)
            val h = when (max) {
                r -> ((g - b) / d + (if (g < b) 6 else 0)) / 6
                g -> ((b - r) / d + 2) / 6
                else -> ((r - g) / d + 4) / 6
            }
            return doubleArrayOf(h, s, l)
        }

        private fun hslToRgb(h: Double, s: Double, l: Double): DoubleArray {
            if (s == 0.0) return doubleArrayOf(l, l, l)
            val q = if (l < 0.5) l * (1 + s) else l + s - l * s
            val p = 2 * l - q
            fun hue(t0: Double): Double {
                var t = t0
                if (t < 0) t += 1.0
                if (t > 1) t -= 1.0
                return when {
                    t < 1.0 / 6 -> p + (q - p) * 6 * t
                    t < 1.0 / 2 -> q
                    t < 2.0 / 3 -> p + (q - p) * (2.0 / 3 - t) * 6
                    else -> p
                }
            }
            return doubleArrayOf(hue(h + 1.0 / 3), hue(h), hue(h - 1.0 / 3))
        }

        /** Blends toward white. [amount] = how much of the color stays (0.2 = very light). */
        private fun tint(argb: Int, amount: Float): Int {
            fun ch(shift: Int): Int {
                val c = argb shr shift and 0xFF
                return (255 - (255 - c) * amount).toInt().coerceIn(0, 255)
            }
            return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
        }

        /** Wingdings/Symbol bullets (private use area) -> a regular bullet. */
        private fun normalizeBullet(char: String): String {
            val c = char.firstOrNull() ?: return "•"
            return when {
                c.code in 0xF000..0xF0FF -> when (c.code and 0xFF) {
                    0xA7 -> "▪"
                    0xD8 -> "➢"
                    0xFC -> "✓"
                    0x76 -> "❖"
                    0x6E -> "■"
                    else -> "•"
                }
                c == 'Ø' -> "➢" // Wingdings without a font declared
                c == '§' -> "▪"
                c == 'ü' -> "✓"
                else -> char
            }
        }

        private fun autoNumber(n: Int, type: String): String {
            val body = when {
                type.startsWith("alphaLc") -> letters(n).lowercase()
                type.startsWith("alphaUc") -> letters(n)
                type.startsWith("romanLc") -> roman(n).lowercase()
                type.startsWith("romanUc") -> roman(n)
                else -> n.toString()
            }
            return when {
                type.endsWith("ParenBoth") -> "($body)"
                type.endsWith("ParenR") -> "$body)"
                type.endsWith("Plain") -> body
                else -> "$body."
            }
        }

        private fun letters(n: Int): String = if (n <= 0) n.toString() else (('A' + (n - 1) % 26).toString()).repeat((n - 1) / 26 + 1)

        private fun roman(value: Int): String {
            if (value <= 0 || value >= 4000) return value.toString()
            val numerals = listOf(1000 to "M", 900 to "CM", 500 to "D", 400 to "CD", 100 to "C", 90 to "XC",
                50 to "L", 40 to "XL", 10 to "X", 9 to "IX", 5 to "V", 4 to "IV", 1 to "I")
            var n = value
            return buildString { numerals.forEach { (v, s) -> while (n >= v) { append(s); n -= v } } }
        }
    }
}
