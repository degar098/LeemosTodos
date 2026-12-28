package dev.edgardeleonortega.leemostodos.ui.reader

import dev.edgardeleonortega.leemostodos.ui.reader.DocumentSearchSheet
import dev.edgardeleonortega.leemostodos.domain.model.Annotation
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ModalBottomSheet
import dev.edgardeleonortega.leemostodos.LeemosTodosApp
import androidx.compose.runtime.remember
import dev.edgardeleonortega.leemostodos.ui.icons.PixelIcons
import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.i18n.tr
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import dev.edgardeleonortega.leemostodos.ui.icons.PixelIcon as Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.ui.text.font.FontWeight
import dev.edgardeleonortega.leemostodos.data.comic.NextVolume
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.edgardeleonortega.leemostodos.ui.reader.book.BookReaderActivity
import dev.edgardeleonortega.leemostodos.ui.reader.paged.PagedReader
import dev.edgardeleonortega.leemostodos.ui.reader.sheet.SheetReader
import dev.edgardeleonortega.leemostodos.ui.reader.txt.TxtReader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    onBack: () -> Unit,
    /** Opens the next volume in place of this one. */
    onOpenNext: (Uri) -> Unit = {},
    viewModel: ReaderViewModel = viewModel(factory = ReaderViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val fontSizeSp by viewModel.fontSizeSp.collectAsStateWithLifecycle()

    val ready = state as? ReaderUiState.Ready
    val isTextReader = ready?.content is ReaderContent.Text
    // PDFs and comics: full screen, tap to toggle the bars.
    val isPages = ready?.content is ReaderContent.Pages
    var pagesUiVisible by rememberSaveable { mutableStateOf(true) }
    ImmersiveSystemBars(hidden = isPages && !pagesUiVisible)
    val context = LocalContext.current
    val settings = remember { (context.applicationContext as LeemosTodosApp).container.settings }
    val keepScreenOn by settings.keepScreenOn.collectAsStateWithLifecycle()
    KeepScreenOn(keepScreenOn)
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val currentBookmark by viewModel.currentBookmark.collectAsStateWithLifecycle()
    var showBookmarks by remember { mutableStateOf(false) }
    val textSearch by viewModel.search.collectAsStateWithLifecycle()
    val activeMatch by viewModel.activeMatch.collectAsStateWithLifecycle()
    var showTextSearch by remember { mutableStateOf(false) }
    var textJump by remember { mutableStateOf<Int?>(null) }
    var jumpTo by remember { mutableStateOf<Int?>(null) }
    val pageCount = ((ready?.content as? ReaderContent.Pages)?.source?.pageCount) ?: 0
    // Last page of a PDF or comic with another one after it in the folder: offer to continue.
    val nextVolume by viewModel.nextVolume.collectAsStateWithLifecycle()
    var visiblePage by rememberSaveable { mutableStateOf(0) }
    val atLastPage = isPages && pageCount > 0 && visiblePage >= pageCount - 1
    var nextDismissed by rememberSaveable { mutableStateOf(false) }
    // Closing the card hides it until the reader leaves the last page and comes back.
    LaunchedEffect(atLastPage) { if (!atLastPage) nextDismissed = false }

    val topBar: @Composable () -> Unit = {
        TopAppBar(
            title = {
                Text(
                    text = ready?.document?.displayName.orEmpty(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(PixelIcons.Back, contentDescription = tr(R.string.back))
                }
            },
            actions = {
                if (isTextReader) {
                    IconButton(onClick = { showTextSearch = true }) {
                        Icon(PixelIcons.Search, contentDescription = tr(R.string.search_in_document))
                    }
                    BookmarkButtons(
                        bookmarked = currentBookmark != null,
                        onToggle = { viewModel.toggleBookmark(0) },
                        onOpenList = { showBookmarks = true },
                    )
                    TextButton(onClick = viewModel::decreaseFont) { Text("A−") }
                    TextButton(onClick = viewModel::increaseFont) { Text("A+") }
                }
                if (isPages) {
                    BookmarkButtons(
                        bookmarked = currentBookmark != null,
                        onToggle = { viewModel.toggleBookmark(pageCount) },
                        onOpenList = { showBookmarks = true },
                    )
                }
            },
        )
    }

    Scaffold(
        // safeDrawing keeps content out from under the camera cutout. In the page viewer the image
        // is
        // edge to edge and the bar floats on top.
        contentWindowInsets = if (isPages) WindowInsets(0) else WindowInsets.safeDrawing,
        topBar = { if (!isPages) topBar() },
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            when (val s = state) {
                ReaderUiState.Loading ->
                    CircularProgressIndicator(Modifier.align(Alignment.Center))

                is ReaderUiState.Ready -> when (val content = s.content) {
                    is ReaderContent.Text -> TxtReader(
                        content = content.content,
                        fontSizeSp = fontSizeSp,
                        initialPosition = viewModel.lastPosition,
                        onPositionChanged = viewModel::saveProgress,
                        highlight = activeMatch,
                        jumpTo = textJump,
                        onJumpHandled = { textJump = null },
                        onFirstVisible = viewModel::onPageVisible,
                    )
                    is ReaderContent.Pages -> PagedReader(
                        document = content.source,
                        scrollKey = s.document.format.name,
                        category = viewModel.category,
                        initialPosition = viewModel.lastPosition,
                        onPositionChanged = viewModel::saveProgress,
                        uiVisible = pagesUiVisible,
                        onToggleUi = { pagesUiVisible = !pagesUiVisible },
                        onPageVisible = { page ->
                            visiblePage = page
                            viewModel.onPageVisible(page)
                        },
                        jumpTo = jumpTo,
                        onJumpHandled = { jumpTo = null },
                    )
                    is ReaderContent.Sheet -> SheetReader(
                        workbook = content.workbook,
                        initialPosition = viewModel.lastPosition,
                        onPositionChanged = viewModel::saveProgress,
                    )
                    ReaderContent.ExternalBook -> {
                        // EPUB, FB2 and DOCX have their own Readium activity; close this one.
                        val context = LocalContext.current
                        LaunchedEffect(s.document.uri) {
                            context.startActivity(BookReaderActivity.intent(context, Uri.parse(s.document.uri)))
                            onBack()
                        }
                    }
                }

                is ReaderUiState.Unsupported -> MessageView(
                    icon = PixelIcons.Error,
                    title = tr(R.string.unsupported_format),
                    body = tr(R.string.unsupported_format_body, s.fileName ?: tr(R.string.this_file)),
                )

                is ReaderUiState.Error -> MessageView(
                    icon = PixelIcons.Error,
                    title = tr(R.string.could_not_open),
                    body = s.message,
                )
            }
            if (isPages) {
                AnimatedVisibility(visible = pagesUiVisible, enter = fadeIn(), exit = fadeOut()) {
                    topBar()
                }
            }
            val next = nextVolume
            AnimatedVisibility(
                visible = next != null && atLastPage && !nextDismissed,
                // Above the page slider while it shows.
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (pagesUiVisible && pageCount > 1) 64.dp else 24.dp),
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                // Keeps the last name while the card slides away.
                val shown = remember { mutableStateOf<NextVolume.Next?>(null) }
                if (next != null) shown.value = next
                shown.value?.let { volume ->
                    NextVolumeCard(
                        name = volume.name.substringBeforeLast('.'),
                        onOpen = { onOpenNext(volume.uri) },
                        onDismiss = { nextDismissed = true },
                    )
                }
            }
            // TXT with a selected search result: previous/next.
            if (isTextReader && textSearch.active >= 0 && textSearch.hits.isNotEmpty()) {
                SearchResultsPill(
                    index = textSearch.active,
                    count = textSearch.hits.size,
                    onPrevious = { viewModel.selectSearchResult(textSearch.active - 1)?.let { textJump = searchJumpTarget(it) } },
                    onNext = { viewModel.selectSearchResult(textSearch.active + 1)?.let { textJump = searchJumpTarget(it) } },
                    onOpenList = { showTextSearch = true },
                    onClose = viewModel::clearSearch,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp),
                )
            }
        }
    }

    if (showTextSearch) {
        DocumentSearchSheet(
            state = textSearch,
            onSearch = viewModel::searchText,
            onSelect = { index ->
                showTextSearch = false
                viewModel.selectSearchResult(index)?.let { textJump = searchJumpTarget(it) }
            },
            onDismiss = { showTextSearch = false },
        )
    }

    if (showBookmarks) {
        PageBookmarksSheet(
            bookmarks = bookmarks,
            onDismiss = { showBookmarks = false },
            onOpen = { bookmark ->
                showBookmarks = false
                val target = bookmark.position.toIntOrNull()
                if (isTextReader) textJump = target else jumpTo = target
            },
            onDelete = viewModel::deleteBookmark,
        )
    }
}

/**
 * "Next in this folder", the file name (up to three lines, so long names still read) and
 * Continue. Shown on the last page.
 */
@Composable
private fun NextVolumeCard(name: String, onOpen: () -> Unit, onDismiss: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 3.dp,
        shadowElevation = 6.dp,
        modifier = Modifier.padding(horizontal = 16.dp).widthIn(max = 520.dp).fillMaxWidth(),
    ) {
        Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    tr(R.string.next_in_folder),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(PixelIcons.Close, contentDescription = tr(R.string.close), modifier = Modifier.size(20.dp))
                }
            }
            // Body font: easier to read than the pixel display font for long names.
            Text(
                name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 8.dp),
            )
            Spacer(Modifier.height(10.dp))
            Button(onClick = onOpen, modifier = Modifier.align(Alignment.End).padding(end = 8.dp)) {
                Text(tr(R.string.open_next))
            }
        }
    }
}

/** Ribbon (toggle here) and bookmark list, for the top bar. */
@Composable
private fun BookmarkButtons(bookmarked: Boolean, onToggle: () -> Unit, onOpenList: () -> Unit) {
    IconButton(onClick = onToggle) {
        Icon(
            if (bookmarked) PixelIcons.Bookmark else PixelIcons.BookmarkBorder,
            contentDescription = tr(if (bookmarked) R.string.remove_bookmark else R.string.add_bookmark),
        )
    }
    IconButton(onClick = onOpenList) {
        Icon(PixelIcons.ListView, contentDescription = tr(R.string.bookmarks))
    }
}

/** Land one line above the match for context. */
private fun searchJumpTarget(block: Int) = (block - 1).coerceAtLeast(0)

/** Page bookmarks for PDFs, comics and slides; paragraph bookmarks for TXT. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PageBookmarksSheet(
    bookmarks: List<Annotation>,
    onDismiss: () -> Unit,
    onOpen: (Annotation) -> Unit,
    onDelete: (Annotation) -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Text(
            tr(R.string.bookmarks),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        )
        LazyColumn {
            if (bookmarks.isEmpty()) item { EmptyListHint(tr(R.string.no_bookmarks)) }
            items(bookmarks, key = { it.id }) { bookmark ->
                val page = (bookmark.position.toIntOrNull() ?: 0) + 1
                BookmarkRow(
                    // TXT: start of the bookmarked text. PDFs and comics: page number.
                    title = bookmark.label.ifBlank { tr(R.string.page_n, page) },
                    subtitle = percentLabel(bookmark.progress),
                    onClick = { onOpen(bookmark) },
                    onDelete = { onDelete(bookmark) },
                )
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

/** Settings option. */
@Composable
private fun KeepScreenOn(enabled: Boolean) {
    val view = LocalView.current
    DisposableEffect(enabled, view) {
        view.keepScreenOn = enabled
        onDispose { view.keepScreenOn = false }
    }
}

/** Hides the system bars (a swipe from the edge peeks them). */
@Composable
private fun ImmersiveSystemBars(hidden: Boolean) {
    val view = LocalView.current
    val window = view.context.findActivity()?.window ?: return
    DisposableEffect(hidden, window) {
        val controller = WindowCompat.getInsetsController(window, view)
        if (hidden) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose { controller.show(WindowInsetsCompat.Type.systemBars()) }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun MessageView(icon: ImageVector, title: String, body: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(56.dp))
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
    }
}
