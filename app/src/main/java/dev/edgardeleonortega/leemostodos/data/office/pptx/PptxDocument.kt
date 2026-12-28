package dev.edgardeleonortega.leemostodos.data.office.pptx

import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.i18n.tr
import android.content.Context
import android.graphics.Bitmap
import kotlin.math.sin
import kotlin.math.cos
import kotlin.math.abs
import android.graphics.Shader
import android.graphics.RadialGradient
import android.graphics.LinearGradient
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.AbsoluteSizeSpan
import android.text.style.AlignmentSpan
import android.text.style.ForegroundColorSpan
import android.text.style.LeadingMarginSpan
import android.text.style.LineHeightSpan
import android.text.style.StrikethroughSpan
import android.text.style.StyleSpan
import android.text.style.TabStopSpan
import android.text.style.UnderlineSpan
import android.util.LruCache
import androidx.compose.ui.unit.IntSize
import androidx.core.graphics.withSave
import dev.edgardeleonortega.leemostodos.data.office.OfficeFiles
import dev.edgardeleonortega.leemostodos.data.office.OoxmlPackage
import dev.edgardeleonortega.leemostodos.data.page.PageSource
import dev.edgardeleonortega.leemostodos.data.page.toDisplayBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Each slide is drawn into a Bitmap at whatever width the page viewer asks for (same viewer as
 * PDFs and comics, with zoom and scroll).
 */
class PptxDocument private constructor(private val presentation: PptxPresentation) : PageSource {

    override val pageSizes: List<IntSize> = List(presentation.slideCount) {
        IntSize((presentation.width / EMU_PER_PX).toInt().coerceAtLeast(1), (presentation.height / EMU_PER_PX).toInt().coerceAtLeast(1))
    }

    // The zip and the model aren't thread-safe.
    private val mutex = Mutex()
    private val slides = LruCache<Int, Slide>(12)
    private val images = object : LruCache<String, Bitmap>((Runtime.getRuntime().maxMemory() / 10).toInt()) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    override suspend fun renderPage(index: Int, widthPx: Int, cache: Boolean): Bitmap? = withContext(Dispatchers.IO) {
        if (index !in 0 until presentation.slideCount || widthPx <= 0) return@withContext null
        mutex.withLock {
            try {
                val slide = slides.get(index) ?: presentation.loadSlide(index).also { slides.put(index, it) }
                draw(slide, widthPx).toDisplayBitmap()
            } catch (e: OutOfMemoryError) {
                images.evictAll()
                null
            } catch (e: Exception) {
                null
            }
        }
    }

    override fun close() = presentation.close()

    private fun draw(slide: Slide, widthPx: Int): Bitmap {
        val scale = widthPx.toFloat() / presentation.width
        val heightPx = (presentation.height * scale).roundToInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        when (val bg = slide.background) {
            is Background.Solid -> canvas.drawColor(bg.color)
            is Background.Image -> {
                canvas.drawColor(android.graphics.Color.WHITE)
                image(bg.imagePath, widthPx, heightPx)?.let {
                    canvas.drawBitmap(it, null, RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat()), imagePaint)
                }
            }
            is Background.Gradient -> {
                fillPaint.shader = shader(bg.gradient, RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat()))
                canvas.drawPaint(fillPaint)
                fillPaint.shader = null
            }
            null -> canvas.drawColor(android.graphics.Color.WHITE)
        }

        for (element in slide.elements) {
            val r = rect(element.box, scale)
            canvas.withSave {
                if (element.rotation != 0f) rotate(element.rotation, r.centerX(), r.centerY())
                when (element) {
                    is SlideElement.Shape -> drawShape(this, element, r, scale)
                    is SlideElement.Picture -> drawPicture(this, element, r)
                    is SlideElement.Line -> drawLine(this, element, r, scale)
                    is SlideElement.Table -> drawTable(this, element, scale)
                    is SlideElement.Chart -> ChartRenderer.draw(this, element.chart, r, scale)
                }
            }
        }
        return bitmap
    }

    private fun rect(box: Box, scale: Float) =
        RectF(box.x * scale, box.y * scale, (box.x + box.w) * scale, (box.y + box.h) * scale)

    private fun drawShape(canvas: Canvas, shape: SlideElement.Shape, r: RectF, scale: Float) {
        val custom = shape.customPaths
        val path = if (custom != null) customPath(custom, r, scale, shape.flipH, shape.flipV, filled = true)
        else geometry(shape.geometry, r, shape.flipH, shape.flipV)
        val outline = if (custom != null) customPath(custom, r, scale, shape.flipH, shape.flipV, filled = false) else path
        val gradient = shape.gradient
        if (gradient != null) {
            fillPaint.color = android.graphics.Color.BLACK // the gradient carries its own colors
            fillPaint.shader = shader(gradient, r)
            canvas.drawPath(path, fillPaint)
            fillPaint.shader = null
        } else {
            shape.fill?.let { fillPaint.color = it; canvas.drawPath(path, fillPaint) }
        }
        shape.imageFill?.let { imagePath ->
            image(imagePath, r.width().roundToInt(), r.height().roundToInt())?.let { bitmap ->
                canvas.withSave {
                    clipPath(path)
                    drawBitmap(bitmap, null, r, imagePaint)
                }
            }
        }
        shape.line?.let {
            strokePaint.color = it
            strokePaint.strokeWidth = max(1f, shape.lineWidth * scale)
            canvas.drawPath(outline, strokePaint)
        }
        shape.text?.let { drawText(canvas, it, r, scale) }
    }

    /** Gray box with a picture icon in place of an EMF/WMF image. */
    private fun drawImagePlaceholder(canvas: Canvas, r: RectF) {
        if (r.width() < 2f || r.height() < 2f) return
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = 0xFFF0F0F0.toInt()
        canvas.drawRect(r, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = max(1f, min(r.width(), r.height()) * 0.01f)
        paint.color = 0xFFC4C4C4.toInt()
        canvas.drawRect(r, paint)
        // Centered, a third of the short side.
        val size = min(r.width(), r.height()) * 0.33f
        if (size < 8f) return
        val icon = RectF(r.centerX() - size / 2f, r.centerY() - size * 0.4f, r.centerX() + size / 2f, r.centerY() + size * 0.4f)
        paint.strokeWidth = max(1f, size * 0.06f)
        paint.color = 0xFFA6A6A6.toInt()
        canvas.drawRoundRect(icon, size * 0.08f, size * 0.08f, paint)
        paint.style = Paint.Style.FILL
        canvas.drawCircle(icon.left + icon.width() * 0.3f, icon.top + icon.height() * 0.32f, size * 0.08f, paint)
        val mountain = Path().apply {
            moveTo(icon.left + icon.width() * 0.12f, icon.bottom - icon.height() * 0.15f)
            lineTo(icon.left + icon.width() * 0.42f, icon.top + icon.height() * 0.45f)
            lineTo(icon.left + icon.width() * 0.6f, icon.top + icon.height() * 0.65f)
            lineTo(icon.left + icon.width() * 0.72f, icon.top + icon.height() * 0.52f)
            lineTo(icon.right - icon.width() * 0.12f, icon.bottom - icon.height() * 0.15f)
            close()
        }
        canvas.drawPath(mountain, paint)
    }

    /** Linear (with its angle) or radial from the center, sized to [r]. */
    private fun shader(g: FillGradient, r: RectF): Shader {
        if (g.radial) {
            val radius = max(1f, max(r.width(), r.height()) / 2f)
            return RadialGradient(r.centerX(), r.centerY(), radius, g.colors, g.positions, Shader.TileMode.CLAMP)
        }
        val rad = Math.toRadians(g.angle.toDouble())
        val dx = cos(rad).toFloat()
        val dy = sin(rad).toFloat()
        // Half the gradient length = the rect's extent along that direction.
        val half = max(0.5f, (abs(r.width() * dx) + abs(r.height() * dy)) / 2f)
        return LinearGradient(
            r.centerX() - dx * half, r.centerY() - dy * half,
            r.centerX() + dx * half, r.centerY() + dy * half,
            g.colors, g.positions, Shader.TileMode.CLAMP,
        )
    }

    private fun drawPicture(canvas: Canvas, picture: SlideElement.Picture, r: RectF) {
        if (picture.unsupported) {
            drawImagePlaceholder(canvas, r)
            return
        }
        val bitmap = image(picture.imagePath, r.width().roundToInt(), r.height().roundToInt()) ?: return
        val (l, t, rr, b) = picture.crop.toList()
        val src = Rect(
            (bitmap.width * l).roundToInt(), (bitmap.height * t).roundToInt(),
            (bitmap.width * (1 - rr)).roundToInt(), (bitmap.height * (1 - b)).roundToInt(),
        ).takeIf { it.width() > 0 && it.height() > 0 }
        canvas.withSave {
            if (picture.flipH || picture.flipV) scale(if (picture.flipH) -1f else 1f, if (picture.flipV) -1f else 1f, r.centerX(), r.centerY())
            drawBitmap(bitmap, src, r, imagePaint)
        }
    }

    private fun drawLine(canvas: Canvas, line: SlideElement.Line, r: RectF, scale: Float) {
        strokePaint.color = line.color
        strokePaint.strokeWidth = max(1f, line.width * scale)
        val (x1, x2) = if (line.flipH) r.right to r.left else r.left to r.right
        val (y1, y2) = if (line.flipV) r.bottom to r.top else r.top to r.bottom
        canvas.drawLine(x1, y1, x2, y2, strokePaint)
    }

    private fun drawTable(canvas: Canvas, table: SlideElement.Table, scale: Float) {
        val xs = LongArray(table.columnWidths.size + 1).also { a ->
            a[0] = table.box.x
            table.columnWidths.forEachIndexed { i, w -> a[i + 1] = a[i] + w }
        }
        val ys = LongArray(table.rowHeights.size + 1).also { a ->
            a[0] = table.box.y
            table.rowHeights.forEachIndexed { i, h -> a[i + 1] = a[i] + h }
        }
        strokePaint.color = 0xFF9E9E9E.toInt()
        strokePaint.strokeWidth = max(1f, 9525f * scale)
        table.cells.forEachIndexed { row, cells ->
            cells.forEachIndexed { col, cell ->
                if (cell == null || row >= table.rowHeights.size || col >= table.columnWidths.size) return@forEachIndexed
                val right = xs[min(col + cell.colSpan, table.columnWidths.size)]
                val bottom = ys[min(row + cell.rowSpan, table.rowHeights.size)]
                val r = RectF(xs[col] * scale, ys[row] * scale, right * scale, bottom * scale)
                cell.fill?.let { fillPaint.color = it; canvas.drawRect(r, fillPaint) }
                canvas.drawRect(r, strokePaint)
                cell.text?.let { drawText(canvas, it, r, scale) }
            }
        }
    }

    private fun drawText(canvas: Canvas, body: TextBody, r: RectF, scale: Float) {
        // Vertical text: rotate the canvas and swap width and height.
        val vertical = body.rotation == 90f || body.rotation == 270f
        val box = if (vertical) {
            RectF(r.centerX() - r.height() / 2, r.centerY() - r.width() / 2, r.centerX() + r.height() / 2, r.centerY() + r.width() / 2)
        } else {
            r
        }
        val left = box.left + body.insetLeft * scale
        val top = box.top + body.insetTop * scale
        val width = (box.width() - (body.insetLeft + body.insetRight) * scale).coerceAtLeast(1f)
        val height = box.height() - (body.insetTop + body.insetBottom) * scale

        val text = buildText(body, scale)
        if (text.isEmpty()) return
        val layoutWidth = if (body.wrap) width.roundToInt() else max(width.roundToInt(), 20_000)
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, textPaint, layoutWidth.coerceAtLeast(1))
            .setIncludePad(false)
            .setBreakStrategy(Layout.BREAK_STRATEGY_SIMPLE)
            .build()
        val offsetY = when (body.anchor) {
            TextAnchor.TOP -> 0f
            TextAnchor.MIDDLE -> (height - layout.height) / 2f
            TextAnchor.BOTTOM -> height - layout.height
        }
        canvas.withSave {
            if (vertical) rotate(body.rotation, r.centerX(), r.centerY())
            // Without wrapping, center against the box rather than the 20,000 px layout width.
            val dx = if (!body.wrap && body.paragraphs.firstOrNull()?.align == TextAlign.CENTER) (width - layoutWidth) / 2f else 0f
            translate(left + dx, top + offsetY)
            layout.draw(this)
        }
    }

    private fun buildText(body: TextBody, scale: Float): SpannableStringBuilder {
        val sb = SpannableStringBuilder()
        val ptToPx = 12_700f * scale
        body.paragraphs.forEachIndexed { index, paragraph ->
            val start = sb.length
            val firstRun = paragraph.runs.firstOrNull()
            paragraph.bullet?.let { bullet ->
                val s = sb.length
                sb.append(bullet).append('\t')
                sb.setSpan(AbsoluteSizeSpan(((firstRun?.sizePt ?: paragraph.emptySizePt) * ptToPx).roundToInt().coerceAtLeast(1)), s, sb.length, SPAN)
                sb.setSpan(ForegroundColorSpan(paragraph.bulletColor ?: firstRun?.color ?: android.graphics.Color.BLACK), s, sb.length, SPAN)
            }
            if (paragraph.runs.isEmpty()) {
                // Empty paragraph: an invisible char so the line still gets its height.
                val s = sb.length
                sb.append('\u200B')
                sb.setSpan(AbsoluteSizeSpan((paragraph.emptySizePt * ptToPx).roundToInt().coerceAtLeast(1)), s, sb.length, SPAN)
            }
            paragraph.runs.forEach { run ->
                val s = sb.length
                sb.append(run.text)
                val e = sb.length
                if (e == s) return@forEach
                sb.setSpan(AbsoluteSizeSpan((run.sizePt * ptToPx).roundToInt().coerceAtLeast(1)), s, e, SPAN)
                sb.setSpan(ForegroundColorSpan(run.color), s, e, SPAN)
                val style = when {
                    run.bold && run.italic -> Typeface.BOLD_ITALIC
                    run.bold -> Typeface.BOLD
                    run.italic -> Typeface.ITALIC
                    else -> Typeface.NORMAL
                }
                if (style != Typeface.NORMAL) sb.setSpan(StyleSpan(style), s, e, SPAN)
                if (run.underline) sb.setSpan(UnderlineSpan(), s, e, SPAN)
                if (run.strike) sb.setSpan(StrikethroughSpan(), s, e, SPAN)
            }
            if (index < body.paragraphs.lastIndex) {
                val s = sb.length
                sb.append('\n')
                val size = (paragraph.runs.lastOrNull()?.sizePt ?: paragraph.emptySizePt) * ptToPx
                sb.setSpan(AbsoluteSizeSpan(size.roundToInt().coerceAtLeast(1)), s, sb.length, SPAN)
            }
            val end = sb.length
            if (end > start) {
                val alignment = when (paragraph.align) {
                    TextAlign.CENTER -> Layout.Alignment.ALIGN_CENTER
                    TextAlign.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
                    else -> Layout.Alignment.ALIGN_NORMAL
                }
                sb.setSpan(AlignmentSpan.Standard(alignment), start, end, PARAGRAPH)
                // Hanging indent: the first line (with the bullet) starts further left.
                val rest = (paragraph.marginLeft * scale).roundToInt().coerceAtLeast(0)
                val first = ((paragraph.marginLeft + paragraph.indent) * scale).roundToInt().coerceAtLeast(0)
                if (rest > 0 || first > 0) sb.setSpan(LeadingMarginSpan.Standard(first, rest), start, end, PARAGRAPH)
                // After the bullet, jump to where the other lines start.
                if (paragraph.bullet != null) {
                    val tab = (rest - first).takeIf { it > 0 } ?: (12_700f * 18 * scale).roundToInt()
                    sb.setSpan(TabStopSpan.Standard(tab), start, end, PARAGRAPH)
                }
                sb.setSpan(
                    ParagraphSpacing(
                        before = (paragraph.spaceBeforePt * ptToPx).roundToInt(),
                        after = (paragraph.spaceAfterPt * ptToPx).roundToInt(),
                        multiplier = paragraph.lineSpacing,
                    ),
                    start, end, PARAGRAPH,
                )
            }
        }
        return sb
    }

    private class ParagraphSpacing(private val before: Int, private val after: Int, private val multiplier: Float) : LineHeightSpan {
        override fun chooseHeight(text: CharSequence, start: Int, end: Int, spanstartv: Int, lineHeight: Int, fm: Paint.FontMetricsInt) {
            val spanned = text as? Spanned ?: return
            if (multiplier != 1f) {
                val extra = ((fm.descent - fm.ascent) * (multiplier - 1f)).roundToInt()
                fm.descent += extra
                fm.bottom += extra
            }
            if (start == spanned.getSpanStart(this) && before > 0) {
                fm.ascent -= before
                fm.top -= before
            }
            if (end >= spanned.getSpanEnd(this) && after > 0) {
                fm.descent += after
                fm.bottom += after
            }
        }
    }

    /** custGeom. [filled] picks the filled subpaths, otherwise the stroked ones. */
    private fun customPath(paths: List<CustomPath>, r: RectF, scale: Float, flipH: Boolean, flipV: Boolean, filled: Boolean): Path {
        val out = Path()
        for (cp in paths) {
            if (if (filled) !cp.filled else !cp.stroked) continue
            // Path's own coordinate space (w × h), or the shape's EMUs if it doesn't declare one.
            val sx = if (cp.w > 0) r.width() / cp.w else scale.toDouble()
            val sy = if (cp.h > 0) r.height() / cp.h else scale.toDouble()
            fun px(x: Double) = (r.left + x * sx).toFloat()
            fun py(y: Double) = (r.top + y * sy).toFloat()
            var curX = 0.0
            var curY = 0.0
            for (c in cp.commands) {
                when (c) {
                    is PathCommand.MoveTo -> { out.moveTo(px(c.x), py(c.y)); curX = c.x; curY = c.y }
                    is PathCommand.LineTo -> { out.lineTo(px(c.x), py(c.y)); curX = c.x; curY = c.y }
                    is PathCommand.CubicTo -> {
                        out.cubicTo(px(c.x1), py(c.y1), px(c.x2), py(c.y2), px(c.x3), py(c.y3)); curX = c.x3; curY = c.y3
                    }
                    is PathCommand.QuadTo -> { out.quadTo(px(c.x1), py(c.y1), px(c.x2), py(c.y2)); curX = c.x2; curY = c.y2 }
                    is PathCommand.ArcTo -> {
                        // The arc starts at the current point, which gives us the ellipse center.
                        val start = Math.toRadians(c.startDeg)
                        val cx = curX - c.wR * cos(start)
                        val cy = curY - c.hR * sin(start)
                        val oval = RectF(px(cx - c.wR), py(cy - c.hR), px(cx + c.wR), py(cy + c.hR))
                        out.arcTo(oval, c.startDeg.toFloat(), c.sweepDeg.toFloat(), false)
                        val end = Math.toRadians(c.startDeg + c.sweepDeg)
                        curX = cx + c.wR * cos(end)
                        curY = cy + c.hR * sin(end)
                    }
                    PathCommand.Close -> out.close()
                }
            }
        }
        if (flipH || flipV) {
            out.transform(android.graphics.Matrix().apply { setScale(if (flipH) -1f else 1f, if (flipV) -1f else 1f, r.centerX(), r.centerY()) })
        }
        return out
    }

    private fun geometry(name: String, r: RectF, flipH: Boolean, flipV: Boolean): Path {
        val p = Path()
        val (l, t, rr, b) = listOf(r.left, r.top, r.right, r.bottom)
        val w = r.width()
        val h = r.height()
        val cx = r.centerX()
        val cy = r.centerY()
        when (name) {
            "ellipse", "flowChartConnector" -> p.addOval(r, Path.Direction.CW)
            "flowChartTerminator" -> min(w, h).div(2f).let { p.addRoundRect(r, it, it, Path.Direction.CW) }
            "flowChartAlternateProcess" -> min(w, h).times(0.1667f).let { p.addRoundRect(r, it, it, Path.Direction.CW) }
            "flowChartDecision" -> { p.moveTo(cx, t); p.lineTo(rr, cy); p.lineTo(cx, b); p.lineTo(l, cy); p.close() }
            "round2SameRect" -> min(w, h).times(0.1667f).let { c ->
                p.addRoundRect(r, floatArrayOf(c, c, c, c, 0f, 0f, 0f, 0f), Path.Direction.CW)
            }
            "round1Rect" -> min(w, h).times(0.1667f).let { c ->
                p.addRoundRect(r, floatArrayOf(0f, 0f, c, c, 0f, 0f, 0f, 0f), Path.Direction.CW)
            }
            "snip1Rect" -> { val o = min(w, h) * 0.1667f; p.moveTo(l, t); p.lineTo(rr - o, t); p.lineTo(rr, t + o); p.lineTo(rr, b); p.lineTo(l, b); p.close() }
            "trapezoid" -> { val o = w * 0.25f; p.moveTo(l + o, t); p.lineTo(rr - o, t); p.lineTo(rr, b); p.lineTo(l, b); p.close() }
            "octagon" -> {
                val o = min(w, h) * 0.2929f
                p.moveTo(l + o, t); p.lineTo(rr - o, t); p.lineTo(rr, t + o); p.lineTo(rr, b - o)
                p.lineTo(rr - o, b); p.lineTo(l + o, b); p.lineTo(l, b - o); p.lineTo(l, t + o); p.close()
            }
            "pentagon" -> {
                p.moveTo(cx, t); p.lineTo(rr, t + h * 0.382f); p.lineTo(rr - w * 0.191f, b)
                p.lineTo(l + w * 0.191f, b); p.lineTo(l, t + h * 0.382f); p.close()
            }
            "star5", "star4", "star6", "star8" -> {
                val points = when (name) { "star4" -> 4; "star6" -> 6; "star8" -> 8; else -> 5 }
                val inner = if (points == 5) 0.382f else 0.5f
                for (k in 0 until points * 2) {
                    val radius = if (k % 2 == 0) 1f else inner
                    val angle = Math.toRadians(-90.0 + k * 180.0 / points)
                    val x = cx + (w / 2f) * radius * cos(angle).toFloat()
                    val y = cy + (h / 2f) * radius * sin(angle).toFloat()
                    if (k == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                p.close()
            }
            "plus", "mathPlus" -> {
                val a = min(w, h) * 0.25f
                p.moveTo(cx - a / 2, t); p.lineTo(cx + a / 2, t); p.lineTo(cx + a / 2, cy - a / 2); p.lineTo(rr, cy - a / 2)
                p.lineTo(rr, cy + a / 2); p.lineTo(cx + a / 2, cy + a / 2); p.lineTo(cx + a / 2, b); p.lineTo(cx - a / 2, b)
                p.lineTo(cx - a / 2, cy + a / 2); p.lineTo(l, cy + a / 2); p.lineTo(l, cy - a / 2); p.lineTo(cx - a / 2, cy - a / 2); p.close()
            }
            "donut" -> {
                val d = min(w, h) * 0.25f
                p.fillType = Path.FillType.EVEN_ODD
                p.addOval(r, Path.Direction.CW)
                p.addOval(RectF(l + d, t + d, rr - d, b - d), Path.Direction.CW)
            }
            "roundRect" -> min(w, h).times(0.1667f).let { p.addRoundRect(r, it, it, Path.Direction.CW) }
            "triangle" -> { p.moveTo(cx, t); p.lineTo(rr, b); p.lineTo(l, b); p.close() }
            "rtTriangle" -> { p.moveTo(l, t); p.lineTo(rr, b); p.lineTo(l, b); p.close() }
            "diamond" -> { p.moveTo(cx, t); p.lineTo(rr, cy); p.lineTo(cx, b); p.lineTo(l, cy); p.close() }
            "parallelogram" -> { val o = w * 0.25f; p.moveTo(l + o, t); p.lineTo(rr, t); p.lineTo(rr - o, b); p.lineTo(l, b); p.close() }
            "hexagon" -> { val o = w * 0.25f; p.moveTo(l + o, t); p.lineTo(rr - o, t); p.lineTo(rr, cy); p.lineTo(rr - o, b); p.lineTo(l + o, b); p.lineTo(l, cy); p.close() }
            "homePlate" -> { val o = min(w, h) * 0.5f; p.moveTo(l, t); p.lineTo(rr - o, t); p.lineTo(rr, cy); p.lineTo(rr - o, b); p.lineTo(l, b); p.close() }
            "chevron" -> { val o = min(w, h) * 0.5f; p.moveTo(l, t); p.lineTo(rr - o, t); p.lineTo(rr, cy); p.lineTo(rr - o, b); p.lineTo(l, b); p.lineTo(l + o, cy); p.close() }
            "rightArrow", "leftArrow" -> {
                val head = min(w * 0.5f, h)
                val shaftTop = t + h * 0.25f
                val shaftBottom = b - h * 0.25f
                p.moveTo(l, shaftTop); p.lineTo(rr - head, shaftTop); p.lineTo(rr - head, t); p.lineTo(rr, cy)
                p.lineTo(rr - head, b); p.lineTo(rr - head, shaftBottom); p.lineTo(l, shaftBottom); p.close()
                if (name == "leftArrow") p.transform(android.graphics.Matrix().apply { setScale(-1f, 1f, cx, cy) })
            }
            "upArrow", "downArrow" -> {
                val head = min(h * 0.5f, w)
                val shaftLeft = l + w * 0.25f
                val shaftRight = rr - w * 0.25f
                p.moveTo(shaftLeft, b); p.lineTo(shaftLeft, t + head); p.lineTo(l, t + head); p.lineTo(cx, t)
                p.lineTo(rr, t + head); p.lineTo(shaftRight, t + head); p.lineTo(shaftRight, b); p.close()
                if (name == "downArrow") p.transform(android.graphics.Matrix().apply { setScale(1f, -1f, cx, cy) })
            }
            else -> p.addRect(r, Path.Direction.CW)
        }
        if (flipH || flipV) p.transform(android.graphics.Matrix().apply { setScale(if (flipH) -1f else 1f, if (flipV) -1f else 1f, cx, cy) })
        return p
    }

    /** Downsampled to what [targetW]×[targetH] needs, cached. */
    private fun image(path: String, targetW: Int, targetH: Int): Bitmap? {
        val bytes = presentation.bytes(path) ?: return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= targetW.coerceAtLeast(1) && bounds.outHeight / (sample * 2) >= targetH.coerceAtLeast(1)) {
            sample *= 2
        }
        val key = "$path@$sample"
        images.get(key)?.let { return it }
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
            ?: return null
        images.put(key, bitmap)
        return bitmap
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val imagePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.BLACK
        textSize = 24f
    }

    companion object {
        private const val EMU_PER_PX = 9525L // 96 dpi
        private const val SPAN = Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        private const val PARAGRAPH = Spanned.SPAN_INCLUSIVE_EXCLUSIVE

        suspend fun open(context: Context, uri: Uri, sizeBytes: Long): PptxDocument = withContext(Dispatchers.IO) {
            val pkg = OfficeFiles.openPackage(context, uri, sizeBytes, "pptx")
            try {
                val presentation = PptxPresentation.open(pkg)
                if (presentation.slideCount == 0) throw java.io.IOException(tr(R.string.err_pptx_no_slides))
                PptxDocument(presentation)
            } catch (e: Exception) {
                pkg.close()
                throw e
            }
        }
    }
}
