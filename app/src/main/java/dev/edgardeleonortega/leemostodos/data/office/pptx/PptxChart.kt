package dev.edgardeleonortega.leemostodos.data.office.pptx

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.text.TextPaint
import android.text.TextUtils
import java.text.NumberFormat
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

// Chart model with the values already read from the file.

enum class ChartKind { BAR, LINE, AREA, PIE, DOUGHNUT, SCATTER }
enum class ChartStacking { NONE, STACKED, PERCENT }
enum class ChartLegend { RIGHT, BOTTOM, TOP, LEFT }

class ChartSeries(
    val name: String,
    val values: List<Double?>,
    /** Scatter only. Missing values default to 1, 2, 3... */
    val xValues: List<Double?>?,
    val color: Int,
    /** Pie and doughnut: one color per slice. */
    val pointColors: List<Int>?,
)

class ChartModel(
    val kind: ChartKind,
    /** Bars instead of columns. */
    val horizontal: Boolean,
    val stacking: ChartStacking,
    val title: String?,
    val categories: List<String>,
    val series: List<ChartSeries>,
    val legend: ChartLegend?,
    /** Fraction of the radius. */
    val holeSize: Float,
    /** Gap between groups in bar widths (1.5 is Office's default). */
    val gapWidth: Float,
    val scatterLines: Boolean,
    val textColor: Int,
    val gridColor: Int,
)

/**
 * Draws a chart into [r], mimicking Office's default look: title on top, legend, light
 * gridlines and axes with rounded values.
 */
internal object ChartRenderer {

    private const val EMU_PER_PT = 12_700f

    fun draw(canvas: Canvas, chart: ChartModel, r: RectF, scale: Float) {
        // ~10 pt (Office's default chart font), capped to what fits.
        val font = (10f * EMU_PER_PT * scale).coerceIn(6f, max(6f, r.height() / 10f))
        val text = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = chart.textColor; textSize = font }
        val pad = font * 0.6f
        val area = RectF(r.left + pad, r.top + pad, r.right - pad, r.bottom - pad)
        if (area.width() <= 0f || area.height() <= 0f) return

        chart.title?.let { title ->
            val tp = TextPaint(text).apply { textSize = font * 1.4f }
            val line = TextUtils.ellipsize(title, tp, area.width(), TextUtils.TruncateAt.END).toString()
            canvas.drawText(line, area.centerX() - tp.measureText(line) / 2f, area.top - tp.ascent(), tp)
            area.top += tp.descent() - tp.ascent() + pad
        }

        val pie = chart.kind == ChartKind.PIE || chart.kind == ChartKind.DOUGHNUT
        val entries: List<Pair<String, Int>> = if (pie) {
            val s = chart.series.first()
            s.values.indices.map { i -> (chart.categories.getOrNull(i)?.takeIf { it.isNotBlank() } ?: "${i + 1}") to (s.pointColors?.getOrNull(i) ?: s.color) }
        } else {
            chart.series.map { it.name to it.color }
        }
        chart.legend?.let { drawLegend(canvas, entries, it, area, text, pad) }
        if (area.width() < 8f || area.height() < 8f) return

        val stroke = max(1.5f, 2.25f * EMU_PER_PT * scale)
        when {
            pie -> drawPie(canvas, chart, area)
            chart.kind == ChartKind.SCATTER -> drawScatter(canvas, chart, area, text, pad, stroke)
            chart.kind == ChartKind.BAR && chart.horizontal -> drawHorizontalBars(canvas, chart, area, text, pad)
            else -> drawVertical(canvas, chart, area, text, pad, stroke)
        }
    }

    private fun drawLegend(canvas: Canvas, entries: List<Pair<String, Int>>, pos: ChartLegend, area: RectF, text: TextPaint, pad: Float) {
        if (entries.isEmpty()) return
        val font = text.textSize
        val swatch = font * 0.8f
        val gap = font * 0.4f
        val rowH = font * 1.5f
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)

        fun drawEntry(label: String, color: Int, x: Float, centerY: Float, maxW: Float) {
            fill.color = color
            canvas.drawRect(x, centerY - swatch / 2f, x + swatch, centerY + swatch / 2f, fill)
            val shown = TextUtils.ellipsize(label, text, max(0f, maxW - swatch - gap), TextUtils.TruncateAt.END).toString()
            canvas.drawText(shown, x + swatch + gap, centerY - (text.ascent() + text.descent()) / 2f, text)
        }

        if (pos == ChartLegend.LEFT || pos == ChartLegend.RIGHT) {
            val colW = min(area.width() * 0.35f, (entries.maxOf { text.measureText(it.first) }) + swatch + gap)
            val rows = min(entries.size, (area.height() / rowH).toInt().coerceAtLeast(1))
            val top = area.centerY() - rows * rowH / 2f
            val x = if (pos == ChartLegend.RIGHT) area.right - colW else area.left
            for (i in 0 until rows) drawEntry(entries[i].first, entries[i].second, x, top + rowH * (i + 0.5f), colW)
            if (pos == ChartLegend.RIGHT) area.right -= colW + pad else area.left += colW + pad
        } else {
            // Centered rows; whatever doesn't fit wraps to the next one.
            val widths = entries.map { min(area.width(), text.measureText(it.first) + swatch + gap) }
            val lines = mutableListOf<MutableList<Int>>(mutableListOf())
            var used = 0f
            widths.forEachIndexed { i, w ->
                val needed = if (lines.last().isEmpty()) w else used + font + w
                if (needed > area.width() && lines.last().isNotEmpty()) {
                    lines += mutableListOf(i); used = w
                } else {
                    lines.last() += i; used = needed
                }
            }
            val maxLines = max(1, (area.height() * 0.3f / rowH).toInt())
            val shownLines = lines.take(maxLines)
            val blockH = shownLines.size * rowH
            val top = if (pos == ChartLegend.BOTTOM) area.bottom - blockH else area.top
            shownLines.forEachIndexed { li, line ->
                val lineW = line.sumOf { widths[it].toDouble() }.toFloat() + font * (line.size - 1)
                var x = area.centerX() - lineW / 2f
                line.forEach { i ->
                    drawEntry(entries[i].first, entries[i].second, x, top + rowH * (li + 0.5f), widths[i])
                    x += widths[i] + font
                }
            }
            if (pos == ChartLegend.BOTTOM) area.bottom -= blockH + pad else area.top += blockH + pad
        }
    }

    private fun drawPie(canvas: Canvas, chart: ChartModel, area: RectF) {
        val s = chart.series.first()
        val values = s.values.map { (it ?: 0.0).coerceAtLeast(0.0) }
        val total = values.sum()
        if (total <= 0.0) return
        val radius = min(area.width(), area.height()) / 2f * 0.95f
        val cx = area.centerX()
        val cy = area.centerY()
        val outer = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
        val hole = radius * chart.holeSize
        val inner = RectF(cx - hole, cy - hole, cx + hole, cy + hole)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        val separator = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.WHITE
            strokeWidth = max(1f, radius * 0.01f)
        }
        val path = Path()
        var start = -90f // first slice starts at 12 o'clock, like Office
        values.forEachIndexed { i, v ->
            val sweep = (v / total * 360.0).toFloat()
            if (sweep <= 0f) return@forEachIndexed
            fill.color = s.pointColors?.getOrNull(i) ?: s.color
            path.reset()
            if (chart.kind == ChartKind.DOUGHNUT) {
                path.arcTo(outer, start, sweep, true)
                path.arcTo(inner, start + sweep, -sweep)
                path.close()
            } else if (sweep >= 359.99f) {
                path.addOval(outer, Path.Direction.CW)
            } else {
                path.moveTo(cx, cy)
                path.arcTo(outer, start, sweep)
                path.close()
            }
            canvas.drawPath(path, fill)
            if (values.size > 1) canvas.drawPath(path, separator)
            start += sweep
        }
    }

    /** (min, max) depending on how series stack. */
    private fun valueRange(chart: ChartModel, count: Int): Pair<Double, Double> {
        if (chart.stacking == ChartStacking.PERCENT) return 0.0 to 100.0
        var lo = 0.0
        var hi = 0.0
        if (chart.stacking == ChartStacking.STACKED) {
            for (i in 0 until count) {
                var pos = 0.0; var neg = 0.0
                chart.series.forEach { s -> val v = s.values.getOrNull(i) ?: 0.0; if (v >= 0) pos += v else neg += v }
                hi = max(hi, pos); lo = min(lo, neg)
            }
        } else {
            chart.series.forEach { s -> s.values.forEach { v -> if (v != null) { hi = max(hi, v); lo = min(lo, v) } } }
        }
        if (hi == lo) hi = lo + 1.0
        return lo to hi
    }

    /** Value drawn for series [si] at category [i], plus its base when stacked. */
    private fun stackedValue(chart: ChartModel, si: Int, i: Int): Pair<Double, Double>? {
        val v = chart.series[si].values.getOrNull(i) ?: return null
        if (chart.stacking == ChartStacking.NONE) return 0.0 to v
        var base = 0.0
        for (k in 0 until si) {
            val prev = chart.series[k].values.getOrNull(i) ?: 0.0
            if ((prev >= 0) == (v >= 0)) base += prev
        }
        if (chart.stacking == ChartStacking.PERCENT) {
            val total = chart.series.sumOf { abs(it.values.getOrNull(i) ?: 0.0) }
            if (total == 0.0) return 0.0 to 0.0
            return base / total * 100.0 to (base + v) / total * 100.0
        }
        return base to base + v
    }

    private fun drawVertical(canvas: Canvas, chart: ChartModel, area: RectF, text: TextPaint, pad: Float, stroke: Float) {
        val count = max(chart.categories.size, chart.series.maxOf { it.values.size })
        if (count == 0) return
        val (lo, hi) = valueRange(chart, count)
        val ticks = NiceScale(lo, hi)
        val percent = chart.stacking == ChartStacking.PERCENT
        val labels = ticks.values().map { formatValue(it, ticks.step, percent) }
        val labelW = labels.maxOf { text.measureText(it) } + pad
        val catH = text.descent() - text.ascent() + pad * 0.5f
        val plot = RectF(area.left + labelW, area.top + text.textSize * 0.5f, area.right - pad * 0.5f, area.bottom - catH)
        if (plot.width() <= 0f || plot.height() <= 0f) return
        fun y(v: Double) = (plot.bottom - (v - ticks.start) / (ticks.end - ticks.start) * plot.height()).toFloat()

        val grid = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = chart.gridColor; strokeWidth = max(1f, text.textSize * 0.08f) }
        ticks.values().forEachIndexed { i, v ->
            val yy = y(v)
            canvas.drawLine(plot.left, yy, plot.right, yy, grid)
            canvas.drawText(labels[i], plot.left - pad * 0.5f - text.measureText(labels[i]), yy - (text.ascent() + text.descent()) / 2f, text)
        }

        val slot = plot.width() / count
        drawCategoryLabels(canvas, chart.categories, count, text, pad) { i -> plot.left + slot * (i + 0.5f) to plot.bottom + pad * 0.25f - text.ascent() }

        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        when (chart.kind) {
            ChartKind.BAR -> {
                val perSlot = if (chart.stacking == ChartStacking.NONE) chart.series.size else 1
                val barW = slot / (perSlot + chart.gapWidth)
                for (i in 0 until count) {
                    val groupLeft = plot.left + slot * i + (slot - barW * perSlot) / 2f
                    chart.series.forEachIndexed { si, s ->
                        val (from, to) = stackedValue(chart, si, i) ?: return@forEachIndexed
                        val x = groupLeft + if (perSlot > 1) barW * si else 0f
                        fill.color = s.color
                        canvas.drawRect(x, min(y(from), y(to)), x + barW, max(y(from), y(to)), fill)
                    }
                }
            }
            ChartKind.AREA -> chart.series.indices.reversed().forEach { si ->
                // Back series first so the first one ends up on top.
                val path = Path()
                val points = (0 until count).map { i -> stackedValue(chart, si, i) ?: (0.0 to 0.0) }
                val xs = (0 until count).map { i -> if (count == 1) plot.centerX() else plot.left + plot.width() * i / (count - 1) }
                path.moveTo(xs[0], y(points[0].second))
                for (i in 1 until count) path.lineTo(xs[i], y(points[i].second))
                for (i in count - 1 downTo 0) path.lineTo(xs[i], y(points[i].first))
                path.close()
                fill.color = chart.series[si].color
                canvas.drawPath(path, fill)
            }
            else -> {
                val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE; strokeWidth = stroke; strokeJoin = Paint.Join.ROUND; strokeCap = Paint.Cap.ROUND
                }
                chart.series.forEachIndexed { si, s ->
                    line.color = s.color
                    fill.color = s.color
                    val path = Path()
                    var drawing = false
                    for (i in 0 until count) {
                        val pair = stackedValue(chart, si, i)
                        if (pair == null) { drawing = false; continue } // gap: break the line
                        val v = pair.second
                        val px = plot.left + slot * (i + 0.5f)
                        val py = y(v)
                        if (drawing) path.lineTo(px, py) else path.moveTo(px, py)
                        drawing = true
                        canvas.drawCircle(px, py, stroke * 1.4f, fill)
                    }
                    canvas.drawPath(path, line)
                }
            }
        }
        // Axis at zero.
        val axis = Paint(grid).apply { color = darker(chart.gridColor) }
        val zero = y(0.0.coerceIn(ticks.start, ticks.end))
        canvas.drawLine(plot.left, zero, plot.right, zero, axis)
    }

    private fun drawHorizontalBars(canvas: Canvas, chart: ChartModel, area: RectF, text: TextPaint, pad: Float) {
        val count = max(chart.categories.size, chart.series.maxOf { it.values.size })
        if (count == 0) return
        val (lo, hi) = valueRange(chart, count)
        val ticks = NiceScale(lo, hi)
        val percent = chart.stacking == ChartStacking.PERCENT
        val catW = min(area.width() * 0.3f, (chart.categories.maxOfOrNull { text.measureText(it) } ?: 0f) + pad)
        val valueH = text.descent() - text.ascent() + pad * 0.5f
        val lastLabel = formatValue(ticks.end, ticks.step, percent)
        val plot = RectF(area.left + catW, area.top, area.right - text.measureText(lastLabel) / 2f, area.bottom - valueH)
        if (plot.width() <= 0f || plot.height() <= 0f) return
        fun x(v: Double) = (plot.left + (v - ticks.start) / (ticks.end - ticks.start) * plot.width()).toFloat()

        val grid = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = chart.gridColor; strokeWidth = max(1f, text.textSize * 0.08f) }
        ticks.values().forEach { v ->
            val xx = x(v)
            canvas.drawLine(xx, plot.top, xx, plot.bottom, grid)
            val label = formatValue(v, ticks.step, percent)
            canvas.drawText(label, xx - text.measureText(label) / 2f, plot.bottom + pad * 0.25f - text.ascent(), text)
        }
        // First category at the bottom, like Office.
        val slot = plot.height() / count
        for (i in 0 until count) {
            val label = chart.categories.getOrNull(i).orEmpty()
            if (label.isEmpty() || slot < text.textSize * 0.8f && i % 2 == 1) continue
            val shown = TextUtils.ellipsize(label, text, catW - pad, TextUtils.TruncateAt.END).toString()
            val cy = plot.bottom - slot * (i + 0.5f)
            canvas.drawText(shown, plot.left - pad * 0.5f - text.measureText(shown), cy - (text.ascent() + text.descent()) / 2f, text)
        }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        val perSlot = if (chart.stacking == ChartStacking.NONE) chart.series.size else 1
        val barH = slot / (perSlot + chart.gapWidth)
        for (i in 0 until count) {
            val groupBottom = plot.bottom - slot * i - (slot - barH * perSlot) / 2f
            chart.series.forEachIndexed { si, s ->
                val (from, to) = stackedValue(chart, si, i) ?: return@forEachIndexed
                val bottom = groupBottom - if (perSlot > 1) barH * si else 0f
                fill.color = s.color
                canvas.drawRect(min(x(from), x(to)), bottom - barH, max(x(from), x(to)), bottom, fill)
            }
        }
        val axis = Paint(grid).apply { color = darker(chart.gridColor) }
        val zero = x(0.0.coerceIn(ticks.start, ticks.end))
        canvas.drawLine(zero, plot.top, zero, plot.bottom, axis)
    }

    private fun drawScatter(canvas: Canvas, chart: ChartModel, area: RectF, text: TextPaint, pad: Float, stroke: Float) {
        val points = chart.series.map { s ->
            s.values.mapIndexedNotNull { i, v -> v?.let { (s.xValues?.getOrNull(i) ?: (i + 1).toDouble()) to it } }
        }
        val all = points.flatten()
        if (all.isEmpty()) return
        val xs = NiceScale(min(0.0, all.minOf { it.first }), all.maxOf { it.first })
        val ys = NiceScale(min(0.0, all.minOf { it.second }), all.maxOf { it.second })
        val yLabels = ys.values().map { formatValue(it, ys.step, false) }
        val labelW = yLabels.maxOf { text.measureText(it) } + pad
        val labelH = text.descent() - text.ascent() + pad * 0.5f
        val plot = RectF(area.left + labelW, area.top + text.textSize * 0.5f, area.right - pad, area.bottom - labelH)
        if (plot.width() <= 0f || plot.height() <= 0f) return
        fun px(v: Double) = (plot.left + (v - xs.start) / (xs.end - xs.start) * plot.width()).toFloat()
        fun py(v: Double) = (plot.bottom - (v - ys.start) / (ys.end - ys.start) * plot.height()).toFloat()

        val grid = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = chart.gridColor; strokeWidth = max(1f, text.textSize * 0.08f) }
        ys.values().forEachIndexed { i, v ->
            canvas.drawLine(plot.left, py(v), plot.right, py(v), grid)
            canvas.drawText(yLabels[i], plot.left - pad * 0.5f - text.measureText(yLabels[i]), py(v) - (text.ascent() + text.descent()) / 2f, text)
        }
        xs.values().forEach { v ->
            canvas.drawLine(px(v), plot.top, px(v), plot.bottom, grid)
            val label = formatValue(v, xs.step, false)
            canvas.drawText(label, px(v) - text.measureText(label) / 2f, plot.bottom + pad * 0.25f - text.ascent(), text)
        }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = stroke; strokeJoin = Paint.Join.ROUND }
        chart.series.forEachIndexed { si, s ->
            val pts = points[si]
            fill.color = s.color
            line.color = s.color
            if (chart.scatterLines && pts.size > 1) {
                val path = Path().apply {
                    moveTo(px(pts[0].first), py(pts[0].second))
                    pts.drop(1).forEach { lineTo(px(it.first), py(it.second)) }
                }
                canvas.drawPath(path, line)
            }
            pts.forEach { canvas.drawCircle(px(it.first), py(it.second), stroke * 1.6f, fill) }
        }
    }

    /** Skips labels evenly when they don't all fit. */
    private fun drawCategoryLabels(
        canvas: Canvas,
        categories: List<String>,
        count: Int,
        text: TextPaint,
        pad: Float,
        position: (Int) -> Pair<Float, Float>,
    ) {
        if (categories.isEmpty()) return
        val (first, _) = position(0)
        val slot = if (count > 1) position(1).first - first else Float.MAX_VALUE
        val widest = categories.maxOf { text.measureText(it) } + pad
        val every = if (slot >= widest) 1 else ceil(widest / slot).toInt().coerceIn(1, count)
        val room = slot * every - pad * 0.5f
        for (i in 0 until min(count, categories.size) step every) {
            val label = TextUtils.ellipsize(categories[i], text, room, TextUtils.TruncateAt.END).toString()
            val (cx, baseline) = position(i)
            canvas.drawText(label, cx - text.measureText(label) / 2f, baseline, text)
        }
    }

    private fun darker(color: Int): Int =
        Color.rgb((Color.red(color) * 0.7f).toInt(), (Color.green(color) * 0.7f).toInt(), (Color.blue(color) * 0.7f).toInt())

    /** No decimals for whole steps, otherwise just enough. */
    private fun formatValue(v: Double, step: Double, percent: Boolean): String {
        val decimals = if (step >= 1.0 || step <= 0.0) 0 else min(4, ceil(-log10(step) - 1e-9).toInt())
        val format = NumberFormat.getNumberInstance().apply {
            minimumFractionDigits = decimals
            maximumFractionDigits = decimals
        }
        val shown = format.format(if (abs(v) < step * 1e-6) 0.0 else v)
        return if (percent) "$shown%" else shown
    }

    /** Axis ticks at 1, 2 or 5 × 10ⁿ, about five of them. */
    private class NiceScale(lo: Double, hi: Double) {
        val step: Double
        val start: Double
        val end: Double

        init {
            val range = niceNumber(max(hi - lo, 1e-9), round = false)
            step = niceNumber(range / 4.0, round = true)
            start = floor(lo / step) * step
            val top = ceil(hi / step) * step
            end = if (top > start) top else start + step
        }

        fun values(): List<Double> {
            val n = ((end - start) / step + 0.5).toInt().coerceIn(1, 50)
            return (0..n).map { start + step * it }
        }

        private fun niceNumber(x: Double, round: Boolean): Double {
            val exp = floor(log10(x))
            val f = x / 10.0.pow(exp)
            val nice = if (round) {
                when { f < 1.5 -> 1.0; f < 3.0 -> 2.0; f < 7.0 -> 5.0; else -> 10.0 }
            } else {
                when { f <= 1.0 -> 1.0; f <= 2.0 -> 2.0; f <= 5.0 -> 5.0; else -> 10.0 }
            }
            return nice * 10.0.pow(exp)
        }
    }
}
