package dev.edgardeleonortega.leemostodos.ui.reader.sheet

import dev.edgardeleonortega.leemostodos.ui.theme.ReadingFontFamily
import dev.edgardeleonortega.leemostodos.ui.icons.PixelIcons
import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.i18n.tr
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import dev.edgardeleonortega.leemostodos.ui.icons.PixelIcon as Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.edgardeleonortega.leemostodos.data.office.xlsx.CellAlign
import dev.edgardeleonortega.leemostodos.data.office.xlsx.XlsxCell
import dev.edgardeleonortega.leemostodos.data.office.xlsx.XlsxSheet
import dev.edgardeleonortega.leemostodos.data.office.xlsx.XlsxWorkbook
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val MIN_ZOOM = 0.6f
private const val MAX_ZOOM = 2f
private const val ZOOM_STEP = 0.2f
private val ROW_HEIGHT = 26.dp
private val ROW_HEADER_WIDTH = 48.dp
private val CELL_PADDING = 6.dp
/** Width of one Excel column-width "character". */
private const val DP_PER_CHAR = 7.5f

/**
 * Spreadsheet viewer: frozen column letters and row numbers, two-way scrolling, sheet tabs
 * and zoom. Tapping a cell shows its full content.
 *
 * Saved position: "sheet:row".
 */
@OptIn(FlowPreview::class)
@Composable
fun SheetReader(
    workbook: XlsxWorkbook,
    initialPosition: String?,
    onPositionChanged: (progress: Float, position: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val (initialSheet, initialRow) = remember {
        val parts = initialPosition?.split(':')
        (parts?.getOrNull(0)?.toIntOrNull() ?: 0).coerceIn(0, workbook.sheets.lastIndex.coerceAtLeast(0)) to
            (parts?.getOrNull(1)?.toIntOrNull() ?: 0)
    }
    var sheetIndex by rememberSaveable { mutableIntStateOf(initialSheet) }
    var zoom by rememberSaveable { mutableFloatStateOf(1f) }
    val loaded = remember { mutableStateMapOf<Int, Result<XlsxSheet>>() }
    val loadLock = remember { Mutex() } // the workbook isn't thread-safe
    val recent = remember { ArrayDeque<Int>() }

    LaunchedEffect(sheetIndex) {
        if (sheetIndex !in loaded) {
            val result = withContext(Dispatchers.IO) {
                loadLock.withLock { runCatching { workbook.loadSheet(sheetIndex) } }
            }
            loaded[sheetIndex] = result
        }
        // Keep only the current and previous sheet: workbooks with many big sheets ran out of
        // memory
        // when flipping through them.
        recent.remove(sheetIndex)
        recent.addLast(sheetIndex)
        while (recent.size > 2) loaded.remove(recent.removeFirst())
    }

    Column(modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (val result = loaded[sheetIndex]) {
                null -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                else -> result.fold(
                    onSuccess = { sheet ->
                        key(sheetIndex) {
                            // Captured here so the previous sheet saves its row under its own
                            // index.
                            val shownSheet = sheetIndex
                            SheetGrid(
                                sheet = sheet,
                                zoom = zoom,
                                initialRow = if (sheetIndex == initialSheet) initialRow else 0,
                                onFirstRowChanged = { row ->
                                    val progress = if (sheet.rowCount > 0) row.toFloat() / sheet.rowCount else 0f
                                    onPositionChanged(progress, "$shownSheet:$row")
                                },
                            )
                        }
                    },
                    onFailure = { error ->
                        Text(
                            tr(R.string.err_sheet_read, error.localizedMessage ?: error.javaClass.simpleName),
                            modifier = Modifier.align(Alignment.Center).padding(24.dp),
                        )
                    },
                )
            }
        }
        HorizontalDivider()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                if (workbook.sheets.size > 1) {
                    ScrollableTabRow(selectedTabIndex = sheetIndex, edgePadding = 8.dp) {
                        workbook.sheets.forEachIndexed { index, info ->
                            Tab(
                                selected = index == sheetIndex,
                                onClick = { sheetIndex = index },
                                text = { Text(info.name, maxLines = 1) },
                            )
                        }
                    }
                } else {
                    Text(
                        workbook.sheets.firstOrNull()?.name.orEmpty(),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    )
                }
            }
            IconButton(onClick = { zoom = (zoom - ZOOM_STEP).coerceAtLeast(MIN_ZOOM) }, enabled = zoom > MIN_ZOOM) {
                Icon(PixelIcons.ZoomOut, contentDescription = tr(R.string.zoom_out))
            }
            IconButton(onClick = { zoom = (zoom + ZOOM_STEP).coerceAtMost(MAX_ZOOM) }, enabled = zoom < MAX_ZOOM) {
                Icon(PixelIcons.ZoomIn, contentDescription = tr(R.string.zoom_in))
            }
        }
    }
}

@OptIn(FlowPreview::class)
@Composable
private fun SheetGrid(
    sheet: XlsxSheet,
    zoom: Float,
    initialRow: Int,
    onFirstRowChanged: (Int) -> Unit,
) {
    if (sheet.message != null && sheet.rowCount == 0) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(sheet.message, modifier = Modifier.padding(24.dp))
        }
        return
    }

    val density = LocalDensity.current
    val colors = GridColors(
        background = MaterialTheme.colorScheme.surface,
        header = MaterialTheme.colorScheme.surfaceContainerHigh,
        line = MaterialTheme.colorScheme.outlineVariant,
        text = MaterialTheme.colorScheme.onSurface,
        headerText = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    val measurer = rememberTextMeasurer(cacheSize = 1024)

    val rowHeight = with(density) { (ROW_HEIGHT * zoom).toPx() }
    val headerWidth = with(density) { (ROW_HEADER_WIDTH * zoom).toPx() }
    val padding = with(density) { (CELL_PADDING * zoom).toPx() }
    val columnX = remember(sheet, zoom) {
        FloatArray(sheet.columns.size + 1).also { xs ->
            sheet.columnWidths.forEachIndexed { i, w -> xs[i + 1] = xs[i] + with(density) { (w * DP_PER_CHAR * zoom).dp.toPx() } }
        }
    }
    val totalWidth = columnX.last()
    val cellStyle = TextStyle(fontFamily = ReadingFontFamily, fontSize = (13 * zoom).sp, color = colors.text)
    val headerStyle = TextStyle(fontFamily = ReadingFontFamily, fontSize = (12 * zoom).sp, color = colors.headerText, fontWeight = FontWeight.Medium)

    // Own horizontal scroll (with fling) shared by every row.
    var viewportWidth by remember { mutableFloatStateOf(0f) }
    var rawOffsetX by remember(sheet) { mutableFloatStateOf(0f) }
    val maxOffset = (totalWidth - (viewportWidth - headerWidth)).coerceAtLeast(0f)
    // Keep the offset in bounds when zoom or size changes.
    val offsetX = rawOffsetX.coerceIn(0f, maxOffset)
    val horizontal = rememberScrollableState { delta ->
        val current = rawOffsetX.coerceIn(0f, maxOffset)
        val target = (current - delta).coerceIn(0f, maxOffset)
        rawOffsetX = target
        current - target
    }
    val currentOffset by rememberUpdatedState(offsetX)

    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialRow.coerceIn(0, (sheet.rowCount - 1).coerceAtLeast(0)))
    val onRow by rememberUpdatedState(onFirstRowChanged)
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }.debounce(400).collect { onRow(it) }
    }
    // Flush the current row on exit (or sheet change) even if the debounce hasn't fired.
    DisposableEffect(listState) {
        onDispose { onRow(listState.firstVisibleItemIndex) }
    }

    var selected by remember { mutableStateOf<Pair<String, XlsxCell>?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .onSizeChanged { viewportWidth = it.width.toFloat() }
            .scrollable(horizontal, Orientation.Horizontal),
    ) {
        if (sheet.truncated) {
            Surface(color = MaterialTheme.colorScheme.secondaryContainer) {
                Text(
                    tr(R.string.sheet_too_big, java.text.NumberFormat.getIntegerInstance().format(100_000)),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
        // Column letters.
        Canvas(Modifier.fillMaxWidth().height(ROW_HEIGHT * zoom)) {
            drawRect(colors.header)
            drawVisibleColumns(sheet, columnX, offsetX, headerWidth) { col, left, width ->
                drawLine(colors.line, Offset(left + width, 0f), Offset(left + width, size.height))
                drawCellText(measurer, XlsxWorkbook.columnName(sheet.columns[col]), headerStyle, left, width, padding, CellAlign.CENTER)
            }
            drawRect(colors.header, size = Size(headerWidth, size.height))
            drawLine(colors.line, Offset(0f, size.height - 1), Offset(size.width, size.height - 1))
            drawLine(colors.line, Offset(headerWidth, 0f), Offset(headerWidth, size.height))
        }
        LazyColumn(state = listState, modifier = Modifier.weight(1f).fillMaxWidth()) {
            items(count = sheet.rowCount) { position ->
                val realRow = sheet.realRowAt(position)
                val row = sheet.row(realRow)
                Canvas(
                    Modifier
                        .fillMaxWidth()
                        .height(ROW_HEIGHT * zoom)
                        .pointerInput(sheet, zoom, realRow) {
                            detectTapGestures { tap ->
                                if (tap.x < headerWidth) return@detectTapGestures
                                val x = tap.x - headerWidth + currentOffset
                                val col = columnX.indexOfLast { it <= x }.coerceIn(0, sheet.columns.lastIndex)
                                val cell = row?.cellAt(sheet.columns[col]) ?: return@detectTapGestures
                                selected = (XlsxWorkbook.columnName(sheet.columns[col]) + (realRow + 1)) to cell
                            }
                        },
                ) {
                    drawRect(colors.background)
                    drawVisibleColumns(sheet, columnX, offsetX, headerWidth) { col, left, width ->
                        drawLine(colors.line, Offset(left + width, 0f), Offset(left + width, size.height))
                        val cell = row?.cellAt(sheet.columns[col]) ?: return@drawVisibleColumns
                        val style = if (cell.bold) cellStyle.copy(fontWeight = FontWeight.Bold) else cellStyle
                        val align = if (cell.align == CellAlign.DEFAULT) {
                            if (cell.numeric) CellAlign.RIGHT else CellAlign.LEFT
                        } else {
                            cell.align
                        }
                        drawCellText(measurer, cell.text, style, left, width, padding, align)
                    }
                    drawLine(colors.line, Offset(0f, size.height - 1), Offset(size.width, size.height - 1))
                    // Row number, pinned left.
                    drawRect(colors.header, size = Size(headerWidth, size.height))
                    drawLine(colors.line, Offset(headerWidth, 0f), Offset(headerWidth, size.height))
                    drawCellText(measurer, (realRow + 1).toString(), headerStyle, 0f, headerWidth, padding / 2, CellAlign.CENTER)
                }
            }
        }
    }

    selected?.let { (reference, cell) ->
        AlertDialog(
            onDismissRequest = { selected = null },
            confirmButton = { TextButton(onClick = { selected = null }) { Text(tr(R.string.close)) } },
            title = { Text(tr(R.string.cell_title, reference)) },
            text = {
                SelectionContainer(Modifier.verticalScroll(rememberScrollState())) {
                    Text(cell.text, style = MaterialTheme.typography.bodyLarge.copy(fontFamily = ReadingFontFamily))
                }
            },
        )
    }
}

private class GridColors(
    val background: Color,
    val header: Color,
    val line: Color,
    val text: Color,
    val headerText: Color,
)

/** Only the columns on screen (binary search for the first one). */
private inline fun DrawScope.drawVisibleColumns(
    sheet: XlsxSheet,
    columnX: FloatArray,
    offsetX: Float,
    headerWidth: Float,
    block: DrawScope.(col: Int, left: Float, width: Float) -> Unit,
) {
    if (sheet.columns.isEmpty()) return
    var first = columnX.binarySearch(offsetX).let { if (it >= 0) it else -it - 2 }.coerceIn(0, sheet.columns.lastIndex)
    clipRect(left = headerWidth) {
        while (first < sheet.columns.size) {
            val left = headerWidth + columnX[first] - offsetX
            if (left > size.width) break
            this.block(first, left, columnX[first + 1] - columnX[first])
            first++
        }
    }
}

private fun DrawScope.drawCellText(
    measurer: TextMeasurer,
    text: String,
    style: TextStyle,
    left: Float,
    width: Float,
    padding: Float,
    align: CellAlign,
) {
    val available = (width - 2 * padding).toInt()
    if (available <= 0 || text.isEmpty()) return
    val layout = measurer.measure(
        AnnotatedString(text.replace('\n', ' ')),
        style = style,
        overflow = TextOverflow.Ellipsis,
        softWrap = false,
        maxLines = 1,
        constraints = Constraints(maxWidth = available),
    )
    val x = when (align) {
        CellAlign.RIGHT -> left + width - padding - layout.size.width
        CellAlign.CENTER -> left + (width - layout.size.width) / 2
        else -> left + padding
    }
    drawText(layout, topLeft = Offset(x, (size.height - layout.size.height) / 2))
}
