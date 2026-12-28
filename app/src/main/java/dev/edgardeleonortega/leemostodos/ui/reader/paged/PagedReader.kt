package dev.edgardeleonortega.leemostodos.ui.reader.paged

import dev.edgardeleonortega.leemostodos.ui.icons.PixelIcons
import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.i18n.tr
import android.util.LruCache
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import dev.edgardeleonortega.leemostodos.ui.reader.VolumeKeyPaging
import androidx.compose.material3.IconButton
import androidx.compose.foundation.gestures.animateScrollBy
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import dev.edgardeleonortega.leemostodos.ui.icons.PixelIcon as Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.edgardeleonortega.leemostodos.LeemosTodosApp
import dev.edgardeleonortega.leemostodos.domain.model.LibraryCategory
import dev.edgardeleonortega.leemostodos.data.page.PageSource
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

private const val MAX_ZOOM = 5f
private const val DOUBLE_TAP_ZOOM = 2.5f
/** Memory cap; 3× the screen width already looks sharp. */
private const val MAX_RENDER_FACTOR = 3f
/** Several pages are visible while scrolling, so zoomed renders stop at 2×. */
private const val SCROLL_MAX_RENDER_FACTOR = 2f
/** ~48 MB in ARGB. */
private const val MAX_RENDER_PIXELS = 12_000_000f
/** Height of the reader's TopAppBar; the toolbar sits right below it. */
private val TOP_BAR_HEIGHT = 64.dp
private val THUMB_WIDTH = 110.dp
private val THUMB_MAX_HEIGHT = 170.dp

/** Where white paper ends up in night mode. */
private val NIGHT_PAGE = Color(0xFF141414)

/**
 * Night mode: swap light and dark but keep hues (invert, then rotate hue 180°). White paper
 * turns near-black, black text near-white, and a red photo stays red, just lighter. Contrast
 * is pulled back a bit so it doesn't glare.
 */
private val NightFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            0.4879f, -1.2155f, -0.1224f, 0f, 236.75f,
            -0.3621f, -0.3655f, -0.1224f, 0f, 236.75f,
            -0.3621f, -1.2155f, 0.7276f, 0f, 236.75f,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
)

/**
 * Page viewer for PDFs, comics (CBR/CBZ) and slides. Two modes, remembered per format
 * ([scrollKey]), or per library [category] when it has a layout of its own (manga, comics,
 * articles):
 * - Pages: one per screen, swiped sideways (right to left in manga mode).
 * - Scroll: one continuous column (good for text PDFs and webtoons).
 *
 * A tap toggles the UI, pinch or double tap zooms, and the position is the 0-based page number.
 */
@OptIn(FlowPreview::class)
@Composable
fun PagedReader(
    document: PageSource,
    scrollKey: String,
    category: LibraryCategory?,
    initialPosition: String?,
    onPositionChanged: (progress: Float, position: String) -> Unit,
    uiVisible: Boolean,
    onToggleUi: () -> Unit,
    modifier: Modifier = Modifier,
    /** Reports the visible page right away (for the bookmark button). */
    onPageVisible: (Int) -> Unit = {},
    /** External jump request (a bookmark); [onJumpHandled] acknowledges it. */
    jumpTo: Int? = null,
    onJumpHandled: () -> Unit = {},
) {
    val pageCount = document.pageCount
    val settings = (LocalContext.current.applicationContext as LeemosTodosApp).container.settings
    val globalRightToLeft by settings.pagesRightToLeft.collectAsStateWithLifecycle()
    val scrollFormats by settings.pagesScrollFormats.collectAsStateWithLifecycle()
    val categoryLayouts by settings.categoryLayouts.collectAsStateWithLifecycle()
    val layout = category?.let { categoryLayouts[it] }
    val rightToLeft = layout?.rightToLeft ?: globalRightToLeft
    val scrollMode = layout?.scroll ?: (scrollKey in scrollFormats)
    val nightFormats by settings.pagesNightFormats.collectAsStateWithLifecycle()
    val night = scrollKey in nightFormats
    val initialPage = (initialPosition?.toIntOrNull() ?: 0).coerceIn(0, maxOf(0, pageCount - 1))
    // Shared by both modes so switching keeps the page.
    var currentPage by rememberSaveable(document) { mutableIntStateOf(initialPage) }
    var pendingSeek by remember { mutableStateOf<Int?>(null) }
    var showJumpDialog by remember { mutableStateOf(false) }

    // Slider thumbnails, up to ~16 MB, most recent kept.
    val thumbCache = remember(document) {
        object : LruCache<Int, ImageBitmap>(16 * 1024 * 1024) {
            override fun sizeOf(key: Int, value: ImageBitmap) = value.width * value.height * 4
        }
    }
    val thumbPx = with(LocalDensity.current) { THUMB_WIDTH.roundToPx() }
    val loadThumbnail: suspend (Int) -> ImageBitmap? = { page ->
        thumbCache.get(page) ?: document.renderPage(page, thumbPx, cache = false)?.asImageBitmap()?.also { thumbCache.put(page, it) }
    }

    val pageVisible by rememberUpdatedState(onPageVisible)
    LaunchedEffect(Unit) { snapshotFlow { currentPage }.collect { pageVisible(it) } }
    LaunchedEffect(jumpTo) {
        if (jumpTo != null) {
            pendingSeek = jumpTo.coerceIn(0, maxOf(0, pageCount - 1))
            onJumpHandled()
        }
    }

    // Debounced so swiping doesn't write on every page.
    val onPosition by rememberUpdatedState(onPositionChanged)
    LaunchedEffect(pageCount) {
        snapshotFlow { currentPage }
            .distinctUntilChanged()
            .debounce(300)
            .collect { page ->
                val progress = if (pageCount <= 1) 1f else page.toFloat() / (pageCount - 1)
                onPosition(progress, page.toString())
            }
    }
    // Flush on exit even if the debounce hasn't fired, or a quick page turn right before leaving
    // gets lost.
    DisposableEffect(pageCount) {
        onDispose {
            val page = currentPage
            val progress = if (pageCount <= 1) 1f else page.toFloat() / (pageCount - 1)
            onPosition(progress, page.toString())
        }
    }

    Box(modifier.fillMaxSize().background(Color.Black)) {
        if (scrollMode) {
            ScrollPages(
                document = document,
                night = night,
                startPage = currentPage,
                onPageChanged = { currentPage = it },
                seek = pendingSeek,
                onSeekDone = { pendingSeek = null },
                onTap = onToggleUi,
            )
        } else {
            PagerPages(
                document = document,
                night = night,
                startPage = currentPage,
                rightToLeft = rightToLeft,
                onPageChanged = { currentPage = it },
                seek = pendingSeek,
                onSeekDone = { pendingSeek = null },
                onTap = onToggleUi,
            )
        }

        // Right under the reader's title bar (same fade), so the bottom only holds the slider.
        AnimatedVisibility(
            visible = uiVisible && pageCount > 0,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
                .padding(top = TOP_BAR_HEIGHT),
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            PageToolbar(
                page = currentPage,
                pageCount = pageCount,
                rightToLeft = rightToLeft,
                scrollMode = scrollMode,
                night = night,
                onOpenJump = { showJumpDialog = true },
                // A categorized file changes it for its whole category.
                onToggleDirection = {
                    if (category != null && layout != null) {
                        settings.setCategoryLayout(category, layout.copy(rightToLeft = !rightToLeft))
                    } else {
                        settings.setPagesRightToLeft(!rightToLeft)
                    }
                },
                onToggleScroll = {
                    if (category != null && layout != null) {
                        settings.setCategoryLayout(category, layout.copy(scroll = !scrollMode))
                    } else {
                        settings.setPagesScroll(scrollKey, !scrollMode)
                    }
                },
                onToggleNight = { settings.setPagesNight(scrollKey, !night) },
            )
        }
        AnimatedVisibility(
            visible = uiVisible && pageCount > 1,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
        ) {
            PageSlider(
                page = currentPage,
                pageCount = pageCount,
                pageSizes = document.pageSizes,
                loadThumbnail = loadThumbnail,
                rightToLeft = rightToLeft && !scrollMode,
                night = night,
                onSeek = { page -> pendingSeek = page },
            )
        }
    }

    if (showJumpDialog) {
        JumpToPageDialog(
            pageCount = pageCount,
            onDismiss = { showJumpDialog = false },
            onJump = { page ->
                showJumpDialog = false
                pendingSeek = page
            },
        )
    }
}

@Composable
private fun PagerPages(
    document: PageSource,
    night: Boolean,
    startPage: Int,
    rightToLeft: Boolean,
    onPageChanged: (Int) -> Unit,
    seek: Int?,
    onSeekDone: () -> Unit,
    onTap: () -> Unit,
) {
    val pagerState = rememberPagerState(initialPage = startPage) { document.pageCount }
    val pageChanged by rememberUpdatedState(onPageChanged)
    val scope = rememberCoroutineScope()
    VolumeKeyPaging { forward ->
        val target = (pagerState.currentPage + if (forward) 1 else -1).coerceIn(0, maxOf(0, document.pageCount - 1))
        scope.launch { pagerState.animateScrollToPage(target) }
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { pageChanged(it) }
    }
    LaunchedEffect(seek) {
        if (seek != null) {
            pagerState.scrollToPage(seek)
            onSeekDone()
        }
    }
    // Manga mode flips the pager direction: swiping right goes forward.
    CompositionLocalProvider(LocalLayoutDirection provides if (rightToLeft) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1, // keep the neighbors loaded
            key = { it },
            modifier = Modifier.fillMaxSize(),
        ) { index ->
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                ZoomablePage(
                    document = document,
                    index = index,
                    night = night,
                    isCurrent = index == pagerState.currentPage,
                    onTap = onTap,
                )
            }
        }
    }
}

/**
 * Pages stacked vertically at screen width. Zoom (pinch or double tap) scales the whole
 * column; while zoomed, one finger also pans sideways.
 */
@Composable
private fun ScrollPages(
    document: PageSource,
    night: Boolean,
    startPage: Int,
    onPageChanged: (Int) -> Unit,
    seek: Int?,
    onSeekDone: () -> Unit,
    onTap: () -> Unit,
) {
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = startPage)
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    val pageChanged by rememberUpdatedState(onPageChanged)
    val tap by rememberUpdatedState(onTap)

    LaunchedEffect(listState) {
        snapshotFlow { pageAtCenter(listState) }.distinctUntilChanged().collect { pageChanged(it) }
    }
    LaunchedEffect(seek) {
        if (seek != null) {
            listState.scrollToItem(seek)
            onSeekDone()
        }
    }

    // Render at screen width; higher when zoomed, once the gesture settles.
    var renderFactor by remember { mutableFloatStateOf(1f) }
    LaunchedEffect(scale) {
        val target = if (scale > 1.4f) min(scale, SCROLL_MAX_RENDER_FACTOR) else 1f
        if (target > renderFactor) delay(250) // wait for the pinch to finish
        renderFactor = target
    }

    var viewport by remember { mutableStateOf(IntSize.Zero) }
    val scope = rememberCoroutineScope()
    // Volume: move almost a full screen, leaving a bit of the previous one for reference.
    VolumeKeyPaging { forward ->
        val step = viewport.height * 0.9f / scale
        scope.launch { listState.animateScrollBy(if (forward) step else -step) }
    }

    fun clampX(x: Float, s: Float): Float {
        val width = viewport.width.toFloat()
        val max = ((width * s - width) / 2f).coerceAtLeast(0f)
        return x.coerceIn(-max, max)
    }

    // focus: the screen point that should stay under the fingers.
    fun zoomAround(newScale: Float, focus: Offset) {
        val old = scale
        val s = newScale.coerceIn(1f, MAX_ZOOM)
        if (s == old) return
        val cx = viewport.width / 2f
        val cy = viewport.height / 2f
        // X is corrected with the horizontal offset, Y by scrolling the list.
        offsetX = if (s == 1f) 0f else clampX(focus.x - cx - (focus.x - cx - offsetX) * (s / old), s)
        listState.dispatchRawDelta((focus.y - cy) * (1f / old - 1f / s))
        scale = s
    }

    Box(
        Modifier
            .fillMaxSize()
            .clipToBounds()
            .onSizeChanged { viewport = it }
            // Pinch and sideways pan run in the Initial pass, ahead of the list: two fingers only
            // zoom,
            // one finger still scrolls the list vertically.
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val pressed = event.changes.count { it.pressed }
                        if (pressed >= 2) {
                            val zoom = event.calculateZoom()
                            if (zoom != 1f) zoomAround(scale * zoom, event.calculateCentroid())
                            val pan = event.calculatePan()
                            offsetX = clampX(offsetX + pan.x, scale)
                            listState.dispatchRawDelta(-pan.y / scale)
                            event.changes.forEach { it.consume() }
                        } else if (scale > 1f) {
                            offsetX = clampX(offsetX + event.calculatePan().x, scale)
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
    ) {
        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxSize()
                // Before graphicsLayer, so the tap position is in screen coordinates.
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { tap() },
                        onDoubleTap = { point -> zoomAround(if (scale > 1.05f) 1f else DOUBLE_TAP_ZOOM, point) },
                    )
                }
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offsetX
                    transformOrigin = TransformOrigin.Center
                },
        ) {
            items(document.pageCount, key = { it }) { index ->
                ScrollPage(document, index, viewport.width, renderFactor, night)
            }
        }
    }
}

/** The page at the center of the screen, i.e. the one being read. */
private fun pageAtCenter(state: LazyListState): Int {
    val info = state.layoutInfo
    val center = (info.viewportStartOffset + info.viewportEndOffset) / 2
    return info.visibleItemsInfo.firstOrNull { it.offset <= center && it.offset + it.size > center }?.index
        ?: state.firstVisibleItemIndex
}

/** Full width, keeping its aspect ratio. */
@Composable
private fun ScrollPage(document: PageSource, index: Int, widthPx: Int, renderFactor: Float, night: Boolean) {
    val pageSize = document.pageSizes.getOrNull(index) ?: IntSize(1, 1)
    val ratio = (pageSize.width.toFloat() / pageSize.height.coerceAtLeast(1)).coerceIn(0.02f, 50f)
    val maxWidthPx = sqrt(MAX_RENDER_PIXELS * ratio)
    val targetPx = min(widthPx * renderFactor, maxWidthPx).roundToInt().coerceAtLeast(1)
    var bitmap by remember(index) { mutableStateOf<ImageBitmap?>(null) }
    var renderedPx by remember(index) { mutableIntStateOf(0) }
    LaunchedEffect(index, targetPx) {
        if (widthPx <= 0) return@LaunchedEffect // screen width not known yet
        if (bitmap != null && targetPx == renderedPx) return@LaunchedEffect
        // Zoomed renders skip the document cache, they're too big.
        document.renderPage(index, targetPx, cache = renderFactor == 1f)?.let {
            bitmap = it.asImageBitmap()
            renderedPx = targetPx
        }
    }
    Box(
        Modifier.fillMaxWidth().aspectRatio(ratio).background(if (night) NIGHT_PAGE else Color.White),
        contentAlignment = Alignment.Center,
    ) {
        val image = bitmap
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = tr(R.string.page_n, index + 1),
                contentScale = ContentScale.FillBounds,
                colorFilter = if (night) NightFilter else null,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            CircularProgressIndicator(modifier = Modifier.size(28.dp))
        }
    }
}

/** Page number, seek slider (with a thumbnail while dragging) and reading direction. */
/** Page number (tap to jump), night mode, pages/scroll and reading direction. */
@Composable
private fun PageToolbar(
    page: Int,
    pageCount: Int,
    rightToLeft: Boolean,
    scrollMode: Boolean,
    night: Boolean,
    onOpenJump: () -> Unit,
    onToggleDirection: () -> Unit,
    onToggleScroll: () -> Unit,
    onToggleNight: () -> Unit,
) {
    val compact = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
    val pageLabel = tr(R.string.page_x_of_y, page + 1, pageCount)
    // Same color as the title bar above it, so both read as one block.
    Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            // Labels never wrap; on a narrow screen the row scrolls sideways instead.
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .widthIn(min = maxWidth)
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // "192 / 192" so the whole row fits on a phone; screen readers still hear the full label.
                TextButton(
                    onClick = onOpenJump,
                    contentPadding = compact,
                    modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = pageLabel },
                ) {
                    Text("${page + 1} / $pageCount", style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Remembered per format.
                    IconButton(onClick = onToggleNight) {
                        Icon(
                            PixelIcons.Moon,
                            contentDescription = tr(R.string.night_mode),
                            modifier = Modifier.size(22.dp).graphicsLayer { alpha = if (night) 1f else 0.45f },
                        )
                    }
                    // Pages <-> scroll, remembered per format.
                    ToolbarToggle(
                        icon = if (scrollMode) PixelIcons.ListView else PixelIcons.MenuBook,
                        label = tr(if (scrollMode) R.string.mode_scroll else R.string.mode_pages),
                        contentPadding = compact,
                        onClick = onToggleScroll,
                    )
                    // Direction only matters when paging.
                    if (!scrollMode) {
                        ToolbarToggle(
                            icon = if (rightToLeft) PixelIcons.Back else PixelIcons.Forward,
                            label = tr(if (rightToLeft) R.string.direction_manga else R.string.direction_normal),
                            contentPadding = compact,
                            onClick = onToggleDirection,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolbarToggle(icon: ImageVector, label: String, contentPadding: PaddingValues, onClick: () -> Unit) {
    TextButton(onClick = onClick, contentPadding = contentPadding) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
    }
}

/** Seek slider, with a thumbnail of the target page while dragging. */
@Composable
private fun PageSlider(
    page: Int,
    pageCount: Int,
    pageSizes: List<IntSize>,
    loadThumbnail: suspend (Int) -> ImageBitmap?,
    rightToLeft: Boolean,
    night: Boolean,
    onSeek: (Int) -> Unit,
) {
    var dragging by remember { mutableStateOf<Float?>(null) }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val totalWidth = maxWidth
        Column(Modifier.fillMaxWidth()) {
            val drag = dragging
            if (drag != null) {
                // The thumbnail follows the slider thumb (which has 12 dp of padding on each side).
                val fraction = drag / (pageCount - 1)
                val along = if (rightToLeft) 1f - fraction else fraction
                val sliderWidth = totalWidth - 24.dp
                val thumbCenter = 12.dp + 10.dp + (sliderWidth - 20.dp) * along
                val x = (thumbCenter - THUMB_WIDTH / 2).coerceIn(8.dp, totalWidth - THUMB_WIDTH - 8.dp)
                PagePreview(
                    night = night,
                    page = drag.roundToInt(),
                    pageSize = pageSizes.getOrNull(drag.roundToInt()),
                    loadThumbnail = loadThumbnail,
                    modifier = Modifier.offset(x = x).padding(bottom = 8.dp),
                )
            }
            Surface(color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f)) {
                Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 2.dp)) {
                    // In manga mode the slider runs right to left too.
                    CompositionLocalProvider(LocalLayoutDirection provides if (rightToLeft) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                        Slider(
                            value = dragging ?: page.toFloat(),
                            onValueChange = { dragging = it },
                            onValueChangeFinished = {
                                dragging?.let { onSeek(it.roundToInt()) }
                                dragging = null
                            },
                            valueRange = 0f..(pageCount - 1).toFloat(),
                        )
                    }
                }
            }
        }
    }
}

/** Floating preview of the page the slider points at. */
@Composable
private fun PagePreview(
    night: Boolean,
    page: Int,
    pageSize: IntSize?,
    loadThumbnail: suspend (Int) -> ImageBitmap?,
    modifier: Modifier = Modifier,
) {
    var image by remember { mutableStateOf<ImageBitmap?>(null) }
    var imagePage by remember { mutableIntStateOf(-1) }
    LaunchedEffect(page) {
        delay(40) // when dragging fast, only render where the finger stops
        loadThumbnail(page)?.let {
            image = it
            imagePage = page
        }
    }
    val ratio = pageSize?.let { it.height.toFloat() / it.width.coerceAtLeast(1) } ?: 1.4f
    val height: Dp = minOf(THUMB_WIDTH * ratio, THUMB_MAX_HEIGHT)
    val width: Dp = if (THUMB_WIDTH * ratio > THUMB_MAX_HEIGHT) THUMB_MAX_HEIGHT / ratio else THUMB_WIDTH
    Surface(
        modifier = modifier.width(THUMB_WIDTH),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 6.dp,
    ) {
        Column(Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(width, height).background(if (night) NIGHT_PAGE else Color.White),
                contentAlignment = Alignment.Center,
            ) {
                val current = image
                if (current != null) {
                    Image(
                        bitmap = current,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        colorFilter = if (night) NightFilter else null,
                        // Dim the old one while the new one loads.
                        modifier = Modifier.fillMaxSize().graphicsLayer { alpha = if (imagePage == page) 1f else 0.5f },
                    )
                } else {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                }
            }
            Text(
                "${page + 1}",
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

/**
 * A page with its own zoom. Unzoomed, one-finger swipes are left to the pager. Zoomed, one
 * finger pans the page; if it's already at the edge in the swipe direction, the whole gesture
 * goes to the pager (page turn).
 */
@Composable
private fun ZoomablePage(document: PageSource, index: Int, night: Boolean, isCurrent: Boolean, onTap: () -> Unit) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val touchSlop = LocalViewConfiguration.current.touchSlop
    val tap by rememberUpdatedState(onTap)

    // Reset zoom when leaving the page.
    LaunchedEffect(isCurrent) {
        if (!isCurrent) {
            scale = 1f
            offset = Offset.Zero
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val density = LocalDensity.current
        val container = with(density) { Size(maxWidth.toPx(), maxHeight.toPx()) }
        val pageSize = document.pageSizes.getOrNull(index) ?: IntSize(1, 1)
        val fitted = fitInside(pageSize, container)

        fun clamp(o: Offset, s: Float): Offset {
            val maxX = ((fitted.width * s - container.width) / 2f).coerceAtLeast(0f)
            val maxY = ((fitted.height * s - container.height) / 2f).coerceAtLeast(0f)
            return Offset(o.x.coerceIn(-maxX, maxX), o.y.coerceIn(-maxY, maxY))
        }

        fun zoomAround(newScale: Float, focus: Offset) {
            val s = newScale.coerceIn(1f, MAX_ZOOM)
            val center = Offset(container.width / 2f, container.height / 2f)
            // Keep the point under the fingers fixed.
            val newOffset = (focus - center) - (focus - center - offset) * (s / scale)
            scale = s
            offset = if (s == 1f) Offset.Zero else clamp(newOffset, s)
        }

        // Render at on-screen width; higher when zoomed, once it settles.
        val renderFactor = if (scale > 1.4f) min(scale, MAX_RENDER_FACTOR) else 1f
        val pageRatio = pageSize.width.toFloat() / pageSize.height.coerceAtLeast(1)
        val maxWidthPx = sqrt(MAX_RENDER_PIXELS * pageRatio)
        val targetPx = min(fitted.width * renderFactor, maxWidthPx).roundToInt().coerceAtLeast(1)
        var bitmap by remember(index) { mutableStateOf<ImageBitmap?>(null) }
        var renderedPx by remember(index) { mutableIntStateOf(0) }
        LaunchedEffect(index, targetPx) {
            if (bitmap != null) {
                when {
                    targetPx == renderedPx -> return@LaunchedEffect
                    targetPx > renderedPx -> delay(250) // wait for the pinch to finish
                    scale > 1f -> return@LaunchedEffect // still zoomed: keep the detail
                    // Back to normal resolution to free memory.
                }
            }
            // Zoomed renders skip the document cache, they're too big.
            document.renderPage(index, targetPx, cache = renderFactor == 1f)?.let {
                bitmap = it.asImageBitmap()
                renderedPx = targetPx
            }
        }

        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(index, container, fitted) {
                    detectTapGestures(
                        onTap = { tap() },
                        onDoubleTap = { point -> zoomAround(if (scale > 1.05f) 1f else DOUBLE_TAP_ZOOM, point) },
                    )
                }
                .pointerInput(index, container, fitted) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        var decided = false
                        var handOff = false // gesture handed to the pager
                        var accumulated = Offset.Zero
                        do {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.count { it.pressed }
                            if (pressed >= 2) {
                                // Two fingers always zoom.
                                val zoom = event.calculateZoom()
                                val pan = event.calculatePan()
                                if (zoom != 1f) zoomAround(scale * zoom, event.calculateCentroid())
                                if (scale > 1f) offset = clamp(offset + pan, scale)
                                event.changes.forEach { if (it.positionChange() != Offset.Zero) it.consume() }
                                decided = true
                                handOff = false
                            } else if (scale > 1f && !handOff) {
                                val pan = event.calculatePan()
                                if (!decided) {
                                    // Consume nothing until past the threshold so the pager can
                                    // still claim it.
                                    accumulated += pan
                                    if (accumulated.getDistance() > touchSlop) {
                                        decided = true
                                        // Already at the edge in the swipe direction? Then turn the
                                        // page.
                                        val maxX = ((fitted.width * scale - container.width) / 2f).coerceAtLeast(0f)
                                        val horizontal = abs(accumulated.x) > abs(accumulated.y)
                                        val atEdge = (accumulated.x > 0 && offset.x >= maxX - 1f) ||
                                            (accumulated.x < 0 && offset.x <= -maxX + 1f)
                                        handOff = horizontal && atEdge
                                        if (!handOff) {
                                            offset = clamp(offset + accumulated, scale)
                                            event.changes.forEach { it.consume() }
                                        }
                                    }
                                } else {
                                    offset = clamp(offset + pan, scale)
                                    event.changes.forEach { if (it.positionChange() != Offset.Zero) it.consume() }
                                }
                            }
                            // Unzoomed single finger: consume nothing, the pager handles it.
                        } while (event.changes.any { it.pressed })
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            val image = bitmap
            if (image != null) {
                Image(
                    bitmap = image,
                    contentDescription = tr(R.string.page_n, index + 1),
                    contentScale = ContentScale.Fit,
                    colorFilter = if (night) NightFilter else null,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                            transformOrigin = TransformOrigin.Center
                        },
                )
            } else {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(32.dp))
            }
        }
    }
}

/** Fits the page inside the container without distortion. */
private fun fitInside(page: IntSize, container: Size): Size {
    val pageRatio = page.width.toFloat() / page.height.coerceAtLeast(1)
    val containerRatio = container.width / container.height.coerceAtLeast(1f)
    return if (pageRatio > containerRatio) {
        Size(container.width, container.width / pageRatio)
    } else {
        Size(container.height * pageRatio, container.height)
    }
}

@Composable
private fun JumpToPageDialog(
    pageCount: Int,
    onDismiss: () -> Unit,
    onJump: (pageIndex: Int) -> Unit,
) {
    var text by remember { mutableStateOf("") }
    val page = text.toIntOrNull()
    val valid = page != null && page in 1..pageCount

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(R.string.go_to_page)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { value -> text = value.filter { it.isDigit() }.take(6) },
                label = { Text(tr(R.string.page_range, pageCount)) },
                singleLine = true,
                isError = text.isNotEmpty() && !valid,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
        },
        confirmButton = {
            TextButton(onClick = { if (valid) onJump(page!! - 1) }, enabled = valid) { Text(tr(R.string.go)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr(R.string.cancel)) }
        },
    )
}
