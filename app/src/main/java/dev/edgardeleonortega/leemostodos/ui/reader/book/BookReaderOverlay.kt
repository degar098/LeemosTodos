package dev.edgardeleonortega.leemostodos.ui.reader.book

import dev.edgardeleonortega.leemostodos.ui.icons.PixelIcons
import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.i18n.tr
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import dev.edgardeleonortega.leemostodos.ui.icons.PixelIcon as Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.edgardeleonortega.leemostodos.domain.model.ReaderFont
import dev.edgardeleonortega.leemostodos.domain.model.ReaderPrefs
import dev.edgardeleonortega.leemostodos.domain.model.ReaderTheme
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.saveable.rememberSaveable
import dev.edgardeleonortega.leemostodos.domain.model.Annotation
import dev.edgardeleonortega.leemostodos.domain.model.AnnotationKind
import dev.edgardeleonortega.leemostodos.ui.reader.BookmarkRow
import dev.edgardeleonortega.leemostodos.ui.reader.EmptyListHint
import dev.edgardeleonortega.leemostodos.ui.reader.HighlightEditDialog
import dev.edgardeleonortega.leemostodos.ui.reader.HighlightRow
import dev.edgardeleonortega.leemostodos.ui.reader.percentLabel
import dev.edgardeleonortega.leemostodos.ui.reader.DocumentSearchSheet
import dev.edgardeleonortega.leemostodos.ui.reader.SearchResultsPill
import org.readium.r2.shared.publication.Link
import org.readium.r2.shared.publication.Locator

/**
 * Reader UI drawn over the book: top bar, bottom bar, TOC and appearance. Touches outside
 * the controls go through to the book.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookReaderOverlay(
    viewModel: BookReaderViewModel,
    onBack: () -> Unit,
    onGoTo: (Link) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onGoToLocator: (Locator) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val annotations by viewModel.annotations.collectAsStateWithLifecycle()
    val currentBookmark by viewModel.currentBookmark.collectAsStateWithLifecycle()
    val editing by viewModel.editing.collectAsStateWithLifecycle()
    val visible by viewModel.uiVisible.collectAsStateWithLifecycle()
    val locator by viewModel.locator.collectAsStateWithLifecycle()
    val pageInfo by viewModel.pageInfo.collectAsStateWithLifecycle()
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()

    var showToc by remember { mutableStateOf(false) }
    var showAppearance by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    val search by viewModel.search.collectAsStateWithLifecycle()

    Box(Modifier.fillMaxSize()) {
        when (val s = state) {
            BookReaderState.Loading -> Surface(Modifier.fillMaxSize(), color = Color(prefs.theme.background)) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            }

            is BookReaderState.Error -> Surface(Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(PixelIcons.Error, contentDescription = null, modifier = Modifier.size(56.dp))
                    Spacer(Modifier.height(16.dp))
                    Text(tr(R.string.could_not_open), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(s.message, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(24.dp))
                    Button(onClick = onBack) { Text(tr(R.string.back)) }
                }
            }

            is BookReaderState.Ready -> {
                AnimatedVisibility(
                    visible = visible,
                    modifier = Modifier.align(Alignment.TopCenter),
                    enter = slideInVertically { -it } + fadeIn(),
                    exit = slideOutVertically { -it } + fadeOut(),
                ) {
                    TopAppBar(
                        title = { Text(s.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        navigationIcon = {
                            IconButton(onClick = onBack) {
                                Icon(PixelIcons.Back, contentDescription = tr(R.string.back))
                            }
                        },
                        actions = {
                            IconButton(onClick = { showSearch = true }) {
                                Icon(PixelIcons.Search, contentDescription = tr(R.string.search_in_document))
                            }
                            IconButton(onClick = viewModel::toggleBookmark) {
                                Icon(
                                    if (currentBookmark != null) PixelIcons.Bookmark else PixelIcons.BookmarkBorder,
                                    contentDescription = tr(if (currentBookmark != null) R.string.remove_bookmark else R.string.add_bookmark),
                                )
                            }
                        },
                    )
                }
                AnimatedVisibility(
                    visible = visible,
                    modifier = Modifier.align(Alignment.BottomCenter),
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut(),
                ) {
                    BottomBar(
                        title = locator?.title ?: s.title,
                        positionText = positionText(locator, pageInfo),
                        onToc = { showToc = true },
                        onPrevious = onPrevious,
                        onNext = onNext,
                        onAppearance = { showAppearance = true },
                    )
                }

                // Previous/next pill once a result is selected.
                if (search.active >= 0 && search.hits.isNotEmpty()) {
                    SearchResultsPill(
                        index = search.active,
                        count = search.hits.size,
                        onPrevious = { viewModel.selectSearchResult(search.active - 1)?.let(onGoToLocator) },
                        onNext = { viewModel.selectSearchResult(search.active + 1)?.let(onGoToLocator) },
                        onOpenList = { showSearch = true },
                        onClose = viewModel::clearSearch,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = if (visible) 104.dp else 28.dp),
                    )
                }
                if (showSearch) {
                    DocumentSearchSheet(
                        state = search,
                        onSearch = viewModel::search,
                        onSelect = { index ->
                            showSearch = false
                            viewModel.selectSearchResult(index)?.let(onGoToLocator)
                        },
                        onDismiss = { showSearch = false },
                    )
                }
                if (showToc) {
                    NavigationSheet(
                        items = s.toc,
                        current = locator,
                        annotations = annotations,
                        onDismiss = { showToc = false },
                        onSelect = { item ->
                            showToc = false
                            onGoTo(item.link)
                        },
                        onOpenAnnotation = { annotation ->
                            showToc = false
                            viewModel.locatorOf(annotation)?.let(onGoToLocator)
                        },
                        onEditAnnotation = viewModel::edit,
                        onDeleteAnnotation = viewModel::deleteAnnotation,
                    )
                }
                editing?.let { annotation ->
                    HighlightEditDialog(
                        annotation = annotation,
                        onSave = viewModel::saveAnnotation,
                        onDelete = viewModel::deleteAnnotation,
                        onDismiss = viewModel::dismissEditing,
                    )
                }
                if (showAppearance) {
                    AppearanceSheet(
                        prefs = prefs,
                        onChange = viewModel::updatePrefs,
                        onDismiss = { showAppearance = false },
                    )
                }
            }
        }
    }
}

private fun positionText(locator: Locator?, pageInfo: PageInfo?): String {
    val percent = ((locator?.locations?.totalProgression ?: 0.0) * 100).toInt().coerceIn(0, 100)
    val page = pageInfo?.let { tr(R.string.book_position_page, it.page, it.total) }
    // Joined here: Android trims the trailing space a string resource would need.
    return listOfNotNull(page, tr(R.string.book_position_percent, percent)).joinToString(" · ")
}

@Composable
private fun BottomBar(
    title: String,
    positionText: String,
    onToc: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onAppearance: () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onToc) {
                Icon(PixelIcons.ListView, contentDescription = tr(R.string.toc))
            }
            IconButton(onClick = onPrevious) {
                Icon(PixelIcons.ChevronLeft, contentDescription = tr(R.string.previous_page))
            }
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(title, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    positionText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onNext) {
                Icon(PixelIcons.ChevronRight, contentDescription = tr(R.string.next_page))
            }
            IconButton(onClick = onAppearance) {
                Icon(PixelIcons.FormatSize, contentDescription = tr(R.string.appearance))
            }
        }
    }
}

private enum class NavTab { TOC, BOOKMARKS, HIGHLIGHTS }

/** TOC, bookmarks and highlights in one tabbed sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NavigationSheet(
    items: List<BookTocItem>,
    current: Locator?,
    annotations: List<Annotation>,
    onDismiss: () -> Unit,
    onSelect: (BookTocItem) -> Unit,
    onOpenAnnotation: (Annotation) -> Unit,
    onEditAnnotation: (Annotation) -> Unit,
    onDeleteAnnotation: (Annotation) -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf(NavTab.TOC) }
    val bookmarks = annotations.filter { it.kind == AnnotationKind.BOOKMARK }
    val highlights = annotations.filter { it.kind == AnnotationKind.HIGHLIGHT }

    // Current chapter = the last TOC entry pointing to the same file.
    val currentHref = current?.href?.removeFragment()?.toString()
    val currentIndex = items.indexOfLast { it.link.url().removeFragment().toString() == currentHref }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (currentIndex - 3).coerceAtLeast(0))

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(selected = tab == NavTab.TOC, onClick = { tab = NavTab.TOC }, label = { Text(tr(R.string.toc)) })
            FilterChip(
                selected = tab == NavTab.BOOKMARKS,
                onClick = { tab = NavTab.BOOKMARKS },
                label = { Text(tr(R.string.bookmarks) + countSuffix(bookmarks.size)) },
            )
            FilterChip(
                selected = tab == NavTab.HIGHLIGHTS,
                onClick = { tab = NavTab.HIGHLIGHTS },
                label = { Text(tr(R.string.highlights) + countSuffix(highlights.size)) },
            )
        }
        when (tab) {
            NavTab.TOC -> LazyColumn(state = listState) {
                itemsIndexed(items) { index, item ->
                    val isCurrent = index == currentIndex
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                        color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(item) }
                            .padding(start = (24 + item.depth * 16).dp, end = 24.dp, top = 12.dp, bottom = 12.dp),
                    )
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
            NavTab.BOOKMARKS -> LazyColumn {
                if (bookmarks.isEmpty()) item { EmptyListHint(tr(R.string.no_bookmarks)) }
                items(bookmarks, key = { it.id }) { bookmark ->
                    BookmarkRow(
                        title = bookmark.label,
                        subtitle = percentLabel(bookmark.progress),
                        onClick = { onOpenAnnotation(bookmark) },
                        onDelete = { onDeleteAnnotation(bookmark) },
                    )
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
            NavTab.HIGHLIGHTS -> LazyColumn {
                if (highlights.isEmpty()) item { EmptyListHint(tr(R.string.no_highlights)) }
                items(highlights, key = { it.id }) { highlight ->
                    HighlightRow(
                        annotation = highlight,
                        onClick = { onOpenAnnotation(highlight) },
                        onEdit = { onEditAnnotation(highlight) },
                        onDelete = { onDeleteAnnotation(highlight) },
                    )
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

private fun countSuffix(n: Int) = if (n > 0) " ($n)" else ""

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppearanceSheet(
    prefs: ReaderPrefs,
    onChange: ((ReaderPrefs) -> ReaderPrefs) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
        ) {
            Text(tr(R.string.appearance), style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(16.dp))

            Text(tr(R.string.reading_mode), style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = prefs.paged,
                    onClick = { onChange { it.copy(paged = true) } },
                    label = { Text(tr(R.string.mode_pages)) },
                )
                FilterChip(
                    selected = !prefs.paged,
                    onClick = { onChange { it.copy(paged = false) } },
                    label = { Text(tr(R.string.mode_scroll)) },
                )
            }
            Spacer(Modifier.height(16.dp))

            Text(tr(R.string.text_size), style = MaterialTheme.typography.labelLarge)
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = {
                        onChange { it.copy(textZoom = (it.textZoom - ReaderPrefs.ZOOM_STEP).coerceAtLeast(ReaderPrefs.MIN_ZOOM)) }
                    },
                    enabled = prefs.textZoom > ReaderPrefs.MIN_ZOOM,
                ) { Text("A−") }
                Text("${prefs.textZoom}%", textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                OutlinedButton(
                    onClick = {
                        onChange { it.copy(textZoom = (it.textZoom + ReaderPrefs.ZOOM_STEP).coerceAtMost(ReaderPrefs.MAX_ZOOM)) }
                    },
                    enabled = prefs.textZoom < ReaderPrefs.MAX_ZOOM,
                ) { Text("A+") }
            }

            Spacer(Modifier.height(16.dp))
            Text(tr(R.string.theme), style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReaderTheme.entries.forEach { theme ->
                    FilterChip(
                        selected = prefs.theme == theme,
                        onClick = { onChange { it.copy(theme = theme) } },
                        label = { Text(theme.label) },
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(tr(R.string.font), style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReaderFont.entries.forEach { font ->
                    FilterChip(
                        selected = prefs.font == font,
                        onClick = { onChange { it.copy(font = font) } },
                        label = { Text(font.label) },
                    )
                }
            }
        }
    }
}
