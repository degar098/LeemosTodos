@file:OptIn(ExperimentalReadiumApi::class)

package dev.edgardeleonortega.leemostodos.ui.reader.book

import dev.edgardeleonortega.leemostodos.domain.model.SavedWord
import dev.edgardeleonortega.leemostodos.data.book.WordText
import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.i18n.tr
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.fragment.app.FragmentFactory
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import dev.edgardeleonortega.leemostodos.AppContainer
import dev.edgardeleonortega.leemostodos.data.OpenResult
import dev.edgardeleonortega.leemostodos.domain.model.ReaderFont
import dev.edgardeleonortega.leemostodos.domain.model.ReaderPrefs
import dev.edgardeleonortega.leemostodos.domain.model.ReaderTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import dev.edgardeleonortega.leemostodos.domain.model.LibraryCategory
import dev.edgardeleonortega.leemostodos.domain.model.PageLayout
import kotlinx.coroutines.launch
import org.json.JSONObject
import org.readium.r2.shared.publication.services.search.search
import kotlinx.coroutines.isActive
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import dev.edgardeleonortega.leemostodos.ui.reader.MIN_SEARCH_CHARS
import dev.edgardeleonortega.leemostodos.ui.reader.MAX_SEARCH_RESULTS
import dev.edgardeleonortega.leemostodos.ui.reader.SearchHit
import dev.edgardeleonortega.leemostodos.ui.reader.DocumentSearchState
import kotlin.math.abs
import org.readium.r2.navigator.Decoration
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import dev.edgardeleonortega.leemostodos.domain.model.HighlightColors
import dev.edgardeleonortega.leemostodos.domain.model.AnnotationKind
import dev.edgardeleonortega.leemostodos.domain.model.Annotation
import android.view.MenuItem
import android.view.Menu
import android.view.ActionMode
import org.readium.r2.navigator.epub.EpubNavigatorFactory
import org.readium.r2.navigator.epub.EpubNavigatorFragment
import org.readium.r2.navigator.epub.EpubPreferences
import org.readium.r2.navigator.preferences.FontFamily
import org.readium.r2.navigator.preferences.Color as ReadiumColor
import org.readium.r2.navigator.preferences.Theme
import org.readium.r2.shared.ExperimentalReadiumApi
import org.readium.r2.shared.publication.Link
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.util.AbsoluteUrl
import org.readium.r2.shared.util.toUri

enum class SelectionAction { HIGHLIGHT, NOTE, DEFINE, SAVE_WORD, COPY, SHARE, REMOVE }

/** Request from the text selection menu. */
data class HighlightRequest(val action: SelectionAction)

private const val HIGHLIGHT_PREFIX = "hl-"
private const val MENU_HIGHLIGHT = 1001
private const val MENU_NOTE = 1002
private const val MENU_COPY = 1003
private const val MENU_SHARE = 1004
private const val MENU_REMOVE = 1005
private const val MENU_DEFINE = 1006
private const val MENU_SAVE_WORD = 1007
private const val MIN_EDGE_OVERLAP = 4
/** Distinct from the highlight colors. */
private const val SEARCH_TINT = 0xFFEA8C2E.toInt()
/** Text stored for the list; the full highlight lives in its locator. */
private const val MAX_HIGHLIGHT_CHARS = 600

/** Flattened, with its indent level. */
data class BookTocItem(val link: Link, val title: String, val depth: Int)

/** Page within the current chapter (paged mode only). */
data class PageInfo(val page: Int, val total: Int)

sealed interface BookReaderState {
    data object Loading : BookReaderState
    data class Ready(val title: String, val publication: Publication, val toc: List<BookTocItem>) : BookReaderState
    data class Error(val message: String) : BookReaderState
}

/**
 * Opens the book with Readium and saves progress. Survives rotation, so it also holds the
 * Readium fragment factory.
 */
class BookReaderViewModel(
    private val uri: Uri,
    private val container: AppContainer,
    context: Context,
    /** Where to open instead of the saved progress (a word from "My words"). */
    private val startPosition: String? = null,
) : ViewModel(), EpubNavigatorFragment.Listener, EpubNavigatorFragment.PaginationListener {

    private val appContext = context.applicationContext

    private val _state = MutableStateFlow<BookReaderState>(BookReaderState.Loading)
    val state: StateFlow<BookReaderState> = _state.asStateFlow()

    /** Library category of the book, which may choose between pages and scrolling. */
    private val category = container.libraryFolderRepository.categoryOf(uri)

    /** The general reader settings, with the category's page mode when it has one. */
    val prefs: StateFlow<ReaderPrefs> =
        combine(container.settings.readerPrefs, container.settings.categoryLayouts) { p, l -> withCategory(p, l) }
            .stateIn(
                viewModelScope,
                SharingStarted.Eagerly,
                withCategory(container.settings.readerPrefs.value, container.settings.categoryLayouts.value),
            )

    private fun withCategory(prefs: ReaderPrefs, layouts: Map<LibraryCategory, PageLayout>): ReaderPrefs {
        val layout = category?.let { layouts[it] } ?: return prefs
        return prefs.copy(paged = !layout.scroll)
    }

    private val _uiVisible = MutableStateFlow(true)
    val uiVisible: StateFlow<Boolean> = _uiVisible.asStateFlow()

    private val _locator = MutableStateFlow<Locator?>(null)
    val locator: StateFlow<Locator?> = _locator.asStateFlow()

    private val _pageInfo = MutableStateFlow<PageInfo?>(null)
    val pageInfo: StateFlow<PageInfo?> = _pageInfo.asStateFlow()

    /**
     * Android uses it both to create the fragment and to restore it after rotation. Null until the
     * book loads.
     */
    var navigatorFragmentFactory: FragmentFactory? = null
        private set

    private var publication: Publication? = null

    private val annotationsRepo = container.annotationRepository

    /** In reading order. */
    val annotations: StateFlow<List<Annotation>> = annotationsRepo.observe(uri.toString())
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val currentBookmark: StateFlow<Annotation?> = combine(annotations, _locator, _pageInfo) { list, loc, page ->
        loc ?: return@combine null
        list.firstOrNull { it.kind == AnnotationKind.BOOKMARK && sameSpot(it, loc, page) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** As Readium decorations, drawn over the text. */
    val decorations: StateFlow<List<Decoration>> = annotations.map { list ->
        list.filter { it.kind == AnnotationKind.HIGHLIGHT }.mapNotNull { a ->
            val loc = runCatching { Locator.fromJSON(JSONObject(a.position)) }.getOrNull() ?: return@mapNotNull null
            Decoration(id = "$HIGHLIGHT_PREFIX${a.id}", locator = loc, style = Decoration.Style.Highlight(tint = a.color))
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Tapped in the text, or just created with a note. */
    private val _editing = MutableStateFlow<Annotation?>(null)
    val editing: StateFlow<Annotation?> = _editing.asStateFlow()

    /** The activity grabs the selected text and calls [addHighlight]. */
    private val _highlightRequests = MutableSharedFlow<HighlightRequest>(extraBufferCapacity = 4)
    val highlightRequests: SharedFlow<HighlightRequest> = _highlightRequests.asSharedFlow()

    /**
     * Readium's custom callback replaces the system selection menu, so Copy and Share are added
     * here too.
     */
    private val selectionCallback = object : ActionMode.Callback {
        override fun onCreateActionMode(mode: ActionMode, menu: Menu): Boolean {
            actionMode = mode
            overlapping = emptyList()
            // Hidden unless the selection is already highlighted (the activity checks and rebuilds
            // the menu).
            menu.add(Menu.NONE, MENU_REMOVE, 0, tr(R.string.remove_highlight)).isVisible = false
            _selectionStarted.tryEmit(Unit)
            menu.add(Menu.NONE, MENU_HIGHLIGHT, 0, tr(R.string.highlight))
            menu.add(Menu.NONE, MENU_DEFINE, 1, tr(R.string.define))
            menu.add(Menu.NONE, MENU_SAVE_WORD, 2, tr(R.string.save_word))
            menu.add(Menu.NONE, MENU_NOTE, 3, tr(R.string.add_note))
            menu.add(Menu.NONE, MENU_COPY, 4, tr(R.string.copy))
            menu.add(Menu.NONE, MENU_SHARE, 5, tr(R.string.share))
            return true
        }
        override fun onPrepareActionMode(mode: ActionMode, menu: Menu): Boolean {
            menu.findItem(MENU_REMOVE)?.isVisible = overlapping.isNotEmpty()
            return true
        }
        override fun onActionItemClicked(mode: ActionMode, item: MenuItem): Boolean {
            val request = when (item.itemId) {
                MENU_HIGHLIGHT -> HighlightRequest(SelectionAction.HIGHLIGHT)
                MENU_NOTE -> HighlightRequest(SelectionAction.NOTE)
                MENU_DEFINE -> HighlightRequest(SelectionAction.DEFINE)
                MENU_SAVE_WORD -> HighlightRequest(SelectionAction.SAVE_WORD)
                MENU_COPY -> HighlightRequest(SelectionAction.COPY)
                MENU_SHARE -> HighlightRequest(SelectionAction.SHARE)
                MENU_REMOVE -> HighlightRequest(SelectionAction.REMOVE)
                else -> return false
            }
            _highlightRequests.tryEmit(request)
            mode.finish()
            return true
        }
        override fun onDestroyActionMode(mode: ActionMode) {
            if (actionMode === mode) actionMode = null
        }
    }

    /** Kept to rebuild the menu; released when it closes. */
    private var actionMode: ActionMode? = null

    /** Highlights overlapping the selection. */
    @Volatile
    private var overlapping: List<Annotation> = emptyList()

    /** The activity checks whether the selection is already highlighted. */
    private val _selectionStarted = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val selectionStarted: SharedFlow<Unit> = _selectionStarted.asSharedFlow()

    /** The activity's answer with the current selection: show or hide "Remove highlight". */
    fun onSelectionChecked(selection: Locator?) {
        overlapping = selection?.let(::highlightsAt).orEmpty()
        actionMode?.invalidate()
    }

    fun removeHighlightsAt(selection: Locator) {
        highlightsAt(selection).forEach { annotationsRepo.delete(it.id) }
    }

    /** Same chapter, and one text contains the other or they overlap at an edge. */
    private fun highlightsAt(selection: Locator): List<Annotation> {
        val selected = normalize(selection.text.highlight)
        if (selected.isEmpty()) return emptyList()
        return annotations.value.filter { a ->
            if (a.kind != AnnotationKind.HIGHLIGHT) return@filter false
            val loc = locatorOf(a) ?: return@filter false
            if (loc.href != selection.href) return@filter false
            val saved = normalize(loc.text.highlight ?: a.label)
            saved.isNotEmpty() && (saved.contains(selected) || selected.contains(saved) ||
                overlapsAtEdge(saved, selected) || overlapsAtEdge(selected, saved))
        }
    }

    private fun normalize(text: String?): String = text?.trim()?.replace(Regex("\\s+"), " ")?.lowercase().orEmpty()

    /** [a] ends with the start of [b] (at least a few characters). */
    private fun overlapsAtEdge(a: String, b: String): Boolean {
        val max = minOf(a.length, b.length)
        for (n in max downTo MIN_EDGE_OVERLAP) if (a.endsWith(b.substring(0, n))) return true
        return false
    }

    fun toggleBookmark() {
        currentBookmark.value?.let { annotationsRepo.delete(it.id); return }
        val loc = _locator.value ?: return
        val title = (_state.value as? BookReaderState.Ready)?.title.orEmpty()
        annotationsRepo.add(
            Annotation(
                documentUri = uri.toString(),
                kind = AnnotationKind.BOOKMARK,
                position = loc.toJSON().toString(),
                progress = loc.locations.totalProgression?.toFloat() ?: 0f,
                label = loc.title?.takeIf { it.isNotBlank() } ?: title,
            ),
        )
    }

    /** Saved in yellow; [openNote] opens its note right away. */
    fun addHighlight(selection: Locator, openNote: Boolean) {
        val text = selection.text.highlight?.trim()?.replace(Regex("\\s+"), " ").orEmpty()
        if (text.isEmpty()) return
        val annotation = Annotation(
            documentUri = uri.toString(),
            kind = AnnotationKind.HIGHLIGHT,
            position = selection.toJSON().toString(),
            progress = selection.locations.totalProgression?.toFloat()
                ?: _locator.value?.locations?.totalProgression?.toFloat() ?: 0f,
            label = text.take(MAX_HIGHLIGHT_CHARS),
            color = HighlightColors.YELLOW,
        )
        annotationsRepo.add(annotation) { id -> if (openNote) _editing.value = annotation.copy(id = id) }
    }

    /** Short messages for the activity to show (e.g. a word was saved). */
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 2)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    /** "Save word": the cleaned-up selection plus the sentence it's in, to "My words". */
    fun saveWord(selection: Locator) {
        val raw = selection.text.highlight.orEmpty()
        if (raw.none { it.isLetterOrDigit() }) return
        val word = WordText.cleanWord(raw)
        if (word == null) {
            _messages.tryEmit(tr(R.string.word_too_long))
            return
        }
        val entry = SavedWord(
            word = word,
            context = WordText.sentence(selection.text.before, raw, selection.text.after),
            documentUri = uri.toString(),
            documentName = (_state.value as? BookReaderState.Ready)?.title.orEmpty(),
            position = selection.toJSON().toString(),
            progress = selection.locations.totalProgression?.toFloat()
                ?: _locator.value?.locations?.totalProgression?.toFloat() ?: 0f,
            createdAt = System.currentTimeMillis(),
        )
        container.savedWordRepository.add(entry) { added ->
            _messages.tryEmit(tr(if (added) R.string.word_saved else R.string.word_already_saved, word))
        }
    }

    /** Opens the tapped highlight to change color, note, or delete it. */
    fun onDecorationTapped(decorationId: String): Boolean {
        val id = decorationId.removePrefix(HIGHLIGHT_PREFIX).toLongOrNull() ?: return false
        _editing.value = annotations.value.firstOrNull { it.id == id } ?: return false
        return true
    }

    fun edit(annotation: Annotation) { _editing.value = annotation }

    fun dismissEditing() { _editing.value = null }

    fun saveAnnotation(annotation: Annotation) {
        annotationsRepo.update(annotation)
        _editing.value = null
    }

    fun deleteAnnotation(annotation: Annotation) {
        annotationsRepo.delete(annotation.id)
        if (_editing.value?.id == annotation.id) _editing.value = null
    }

    private val _search = MutableStateFlow(DocumentSearchState())
    val search: StateFlow<DocumentSearchState> = _search.asStateFlow()

    /** Same order as [search]. */
    @Volatile
    private var searchLocators: List<Locator> = emptyList()
    private var searchJob: Job? = null

    /** Marks the selected result on the text. */
    val searchDecorations: StateFlow<List<Decoration>> = _search.map { state ->
        val locator = searchLocators.getOrNull(state.active) ?: return@map emptyList()
        listOf(Decoration(id = "search-active", locator = locator, style = Decoration.Style.Highlight(tint = SEARCH_TINT)))
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /**
     * Searches the whole book with Readium's search service (case- and accent-insensitive).
     * Results stream in while it runs; a new search cancels the previous one.
     */
    @OptIn(ExperimentalReadiumApi::class)
    fun search(query: String) {
        searchJob?.cancel()
        val text = query.trim()
        searchLocators = emptyList()
        if (text.length < MIN_SEARCH_CHARS) {
            _search.value = DocumentSearchState(query = query)
            return
        }
        val pub = publication ?: return
        _search.value = DocumentSearchState(query = query, searching = true)
        searchJob = viewModelScope.launch(Dispatchers.IO) {
            val iterator = pub.search(text)
            if (iterator == null) {
                _search.update { it.copy(searching = false, done = true) }
                return@launch
            }
            try {
                val locators = ArrayList<Locator>()
                val hits = ArrayList<SearchHit>()
                var truncated = false
                while (isActive) {
                    val page = iterator.next().getOrNull() ?: break
                    for (loc in page.locators) {
                        locators += loc
                        hits += SearchHit(
                            title = loc.title,
                            before = loc.text.before.orEmpty(),
                            match = loc.text.highlight.orEmpty(),
                            after = loc.text.after.orEmpty(),
                        )
                    }
                    searchLocators = locators.toList()
                    _search.update { it.copy(hits = hits.toList()) }
                    if (hits.size >= MAX_SEARCH_RESULTS) {
                        truncated = true
                        break
                    }
                }
                _search.update { it.copy(searching = false, done = true, truncated = truncated) }
            } finally {
                iterator.close()
            }
        }
    }

    /** Marks it on the text and returns where to go. */
    fun selectSearchResult(index: Int): Locator? {
        val locator = searchLocators.getOrNull(index) ?: return null
        _search.update { it.copy(active = index) }
        return locator
    }

    fun clearSearch() {
        searchJob?.cancel()
        searchLocators = emptyList()
        _search.value = DocumentSearchState()
    }

    fun locatorOf(annotation: Annotation): Locator? =
        runCatching { Locator.fromJSON(JSONObject(annotation.position)) }.getOrNull()

    /** Same chapter and less than half a page away. */
    private fun sameSpot(bookmark: Annotation, current: Locator, page: PageInfo?): Boolean {
        val saved = locatorOf(bookmark) ?: return false
        if (saved.href != current.href) return false
        val a = saved.locations.progression ?: return false
        val b = current.locations.progression ?: return false
        val tolerance = page?.total?.takeIf { it > 0 }?.let { 0.5 / it } ?: 0.01
        return abs(a - b) <= tolerance
    }

    init {
        load()
    }

    private fun load() = viewModelScope.launch {
        _state.value = try {
            when (val result = container.documentRepository.open(uri)) {
                is OpenResult.Success -> {
                    val document = result.document
                    val file = container.documentRepository.bookFile(document)
                    val pub = container.readium.open(file)
                    if (!pub.conformsTo(Publication.Profile.EPUB)) {
                        pub.close()
                        BookReaderState.Error(tr(R.string.err_book_not_epub))
                    } else {
                        publication = pub
                        navigatorFragmentFactory = EpubNavigatorFactory(pub).createFragmentFactory(
                            initialLocator = parsePosition(startPosition, pub) ?: parsePosition(document.position, pub),
                            initialPreferences = prefs.value.toEpubPreferences(),
                            listener = this@BookReaderViewModel,
                            paginationListener = this@BookReaderViewModel,
                            configuration = EpubNavigatorFragment.Configuration(
                                selectionActionModeCallback = selectionCallback,
                            ),
                        )
                        BookReaderState.Ready(
                            title = pub.metadata.title?.takeIf { it.isNotBlank() }
                                ?: document.displayName.substringBeforeLast('.'),
                            publication = pub,
                            toc = flattenToc(pub),
                        )
                    }
                }
                is OpenResult.Unsupported -> BookReaderState.Error(tr(R.string.unsupported_format_body, result.fileName ?: tr(R.string.this_file)))
                OpenResult.Unreadable -> BookReaderState.Error(
                    tr(R.string.err_book_read),
                )
            }
        } catch (e: Exception) {
            BookReaderState.Error(e.localizedMessage ?: tr(R.string.err_book_generic))
        }
    }

    fun toggleUi() = _uiVisible.update { !it }

    /** Switching pages/scroll in a categorized book changes it for the whole category. */
    fun updatePrefs(transform: (ReaderPrefs) -> ReaderPrefs) {
        val settings = container.settings
        val layout = category?.let { settings.categoryLayouts.value[it] }
        if (category == null || layout == null) {
            settings.updateReaderPrefs(transform)
            return
        }
        val current = prefs.value
        val updated = transform(current)
        if (updated.paged != current.paged) settings.setCategoryLayout(category, layout.copy(scroll = !updated.paged))
        settings.updateReaderPrefs { transform(it).copy(paged = it.paged) }
    }

    /** Called whenever Readium reports a new position. */
    fun onLocatorChanged(locator: Locator) {
        _locator.value = locator
        if (prefs.value.paged.not()) _pageInfo.value = null
        val progress = locator.locations.totalProgression?.toFloat() ?: return
        container.documentRepository.saveProgressLater(uri.toString(), progress, locator.toJSON().toString())
    }

    override fun onPageChanged(pageIndex: Int, totalPages: Int, locator: Locator) {
        _pageInfo.value = if (totalPages > 0) PageInfo(pageIndex + 1, totalPages) else null
    }

    override fun onExternalLinkActivated(url: AbsoluteUrl) {
        if (!url.isHttp) return
        runCatching {
            appContext.startActivity(
                Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    override fun onCleared() {
        publication?.close()
    }

    companion object {
        fun factory(uri: Uri, container: AppContainer, context: Context, startPosition: String? = null) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                BookReaderViewModel(uri, container, context, startPosition) as T
        }
    }
}

/** App prefs -> Readium prefs. */
fun ReaderPrefs.toEpubPreferences(): EpubPreferences = EpubPreferences(
    fontSize = textZoom / 100.0,
    theme = when (theme) {
        ReaderTheme.LIGHT -> Theme.LIGHT
        ReaderTheme.SEPIA -> Theme.SEPIA
        ReaderTheme.DARK -> Theme.DARK
    },
    fontFamily = when (font) {
        ReaderFont.ORIGINAL -> null
        ReaderFont.SERIF -> FontFamily.SERIF
        ReaderFont.SANS -> FontFamily.SANS_SERIF
    },
    scroll = !paged,
    // Exact app colors so the page background matches the screen margins.
    backgroundColor = ReadiumColor(theme.background.toInt()),
    textColor = ReadiumColor(theme.text.toInt()),
)

/**
 * Saved position -> Readium Locator. Also accepts the legacy "chapter:fraction" format so
 * older reading positions still open in the right place.
 */
private fun parsePosition(position: String?, publication: Publication): Locator? {
    if (position.isNullOrBlank()) return null
    if (position.trimStart().startsWith("{")) {
        return runCatching { Locator.fromJSON(JSONObject(position)) }.getOrNull()
    }
    val parts = position.split(':')
    val chapter = parts.getOrNull(0)?.toIntOrNull() ?: return null
    val fraction = parts.getOrNull(1)?.toDoubleOrNull()?.coerceIn(0.0, 1.0) ?: 0.0
    val link = publication.readingOrder.getOrNull(chapter) ?: return null
    return publication.locatorFromLink(link)?.copyWithLocations(progression = fraction)
}

private fun flattenToc(publication: Publication): List<BookTocItem> {
    val result = mutableListOf<BookTocItem>()
    fun walk(links: List<Link>, depth: Int) {
        links.forEach { link ->
            result += BookTocItem(link, link.title?.takeIf { it.isNotBlank() } ?: tr(R.string.untitled), depth)
            walk(link.children, depth + 1)
        }
    }
    walk(publication.tableOfContents, 0)
    if (result.isEmpty()) {
        // No TOC: list the chapters in order.
        publication.readingOrder.forEachIndexed { i, link ->
            result += BookTocItem(link, link.title ?: tr(R.string.chapter_n, i + 1), 0)
        }
    }
    return result
}
