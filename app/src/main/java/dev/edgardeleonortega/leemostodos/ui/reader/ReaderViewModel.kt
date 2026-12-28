package dev.edgardeleonortega.leemostodos.ui.reader

import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import dev.edgardeleonortega.leemostodos.ui.reader.MIN_SEARCH_CHARS
import dev.edgardeleonortega.leemostodos.ui.reader.MAX_SEARCH_RESULTS
import dev.edgardeleonortega.leemostodos.ui.reader.SearchHit
import dev.edgardeleonortega.leemostodos.ui.reader.DocumentSearchState
import dev.edgardeleonortega.leemostodos.data.storage.TextSearch
import dev.edgardeleonortega.leemostodos.data.storage.TextMatch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.SharingStarted
import dev.edgardeleonortega.leemostodos.domain.model.AnnotationKind
import dev.edgardeleonortega.leemostodos.domain.model.Annotation
import dev.edgardeleonortega.leemostodos.data.AnnotationRepository
import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.i18n.tr
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.edgardeleonortega.leemostodos.LeemosTodosApp
import dev.edgardeleonortega.leemostodos.data.DocumentRepository
import dev.edgardeleonortega.leemostodos.data.LibraryFolderRepository
import dev.edgardeleonortega.leemostodos.domain.model.LibraryCategory
import dev.edgardeleonortega.leemostodos.data.OpenResult
import dev.edgardeleonortega.leemostodos.data.office.xlsx.XlsxWorkbook
import dev.edgardeleonortega.leemostodos.data.page.PageSource
import dev.edgardeleonortega.leemostodos.data.storage.TextContent
import dev.edgardeleonortega.leemostodos.domain.model.Document
import dev.edgardeleonortega.leemostodos.domain.model.DocumentFormat
import dev.edgardeleonortega.leemostodos.ui.navigation.Routes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import dev.edgardeleonortega.leemostodos.data.comic.NextVolume

/** What each reader needs to draw itself. */
sealed interface ReaderContent {
    data class Text(val content: TextContent) : ReaderContent
    /** PDFs, comics and PPTX slides: anything shown as page images. */
    data class Pages(val source: PageSource) : ReaderContent
    data class Sheet(val workbook: XlsxWorkbook) : ReaderContent
    /** EPUB, FB2 and DOCX open in their own Readium activity. */
    data object ExternalBook : ReaderContent
}

sealed interface ReaderUiState {
    data object Loading : ReaderUiState
    data class Ready(val document: Document, val content: ReaderContent) : ReaderUiState
    data class Unsupported(val fileName: String?) : ReaderUiState
    data class Error(val message: String) : ReaderUiState
}

class ReaderViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: DocumentRepository,
    private val annotationRepository: AnnotationRepository,
    folders: LibraryFolderRepository,
) : ViewModel() {

    private val uri: Uri = Uri.parse(checkNotNull(savedStateHandle.get<String>(Routes.ARG_URI)))

    /** Library category of the document; manga opens right to left, articles scroll... */
    val category: LibraryCategory? = folders.categoryOf(uri)

    private val _uiState = MutableStateFlow<ReaderUiState>(ReaderUiState.Loading)
    val uiState: StateFlow<ReaderUiState> = _uiState.asStateFlow()

    private val _fontSizeSp = MutableStateFlow(DEFAULT_FONT_SP)
    val fontSizeSp: StateFlow<Float> = _fontSizeSp.asStateFlow()

    /** The Document's position goes stale as you read. */
    var lastPosition: String? = null
        private set

    /** In page order. */
    val bookmarks: StateFlow<List<Annotation>> = annotationRepository.observe(uri.toString())
        .map { list -> list.filter { it.kind == AnnotationKind.BOOKMARK } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val currentPage = MutableStateFlow(0)

    /** Bookmark on the visible page, if any. */
    val currentBookmark: StateFlow<Annotation?> = combine(bookmarks, currentPage) { list, page ->
        list.firstOrNull { it.position == page.toString() }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun onPageVisible(page: Int) { currentPage.value = page }

    private val _nextVolume = MutableStateFlow<NextVolume.Next?>(null)

    /** Next PDF or comic in the same folder, offered on the last page. */
    val nextVolume: StateFlow<NextVolume.Next?> = _nextVolume.asStateFlow()

    private fun findNextVolume(document: Document) {
        if (!NextVolume.appliesTo(document.format)) return
        viewModelScope.launch {
            _nextVolume.value = withContext(Dispatchers.IO) { runCatching { repository.nextVolume(uri) }.getOrNull() }
        }
    }

    /**
     * Toggles a bookmark on the visible page (PDF, comics, slides) or, in TXT, on the paragraph at
     * the top of the screen, labeled with the start of its text.
     */
    fun toggleBookmark(pageCount: Int) {
        currentBookmark.value?.let { annotationRepository.delete(it.id); return }
        val page = currentPage.value
        val blocks = ((uiState.value as? ReaderUiState.Ready)?.content as? ReaderContent.Text)?.content?.blocks
        val count = blocks?.size ?: pageCount
        val label = blocks?.let { textLabel(it, page) }.orEmpty()
        annotationRepository.add(
            Annotation(
                documentUri = uri.toString(),
                kind = AnnotationKind.BOOKMARK,
                position = page.toString(),
                progress = if (count <= 1) 1f else page.toFloat() / (count - 1),
                label = label,
            ),
        )
    }

    /** First non-blank text from [index], truncated. */
    private fun textLabel(blocks: List<String>, index: Int): String {
        val text = (index until minOf(blocks.size, index + 20)).asSequence()
            .map { blocks[it].trim() }
            .firstOrNull { it.isNotEmpty() }
            ?.replace(Regex("\\s+"), " ")
            .orEmpty()
        return if (text.length > BOOKMARK_LABEL_CHARS) text.take(BOOKMARK_LABEL_CHARS).trimEnd() + "…" else text
    }

    fun deleteBookmark(annotation: Annotation) = annotationRepository.delete(annotation.id)

    private val _search = MutableStateFlow(DocumentSearchState())
    val search: StateFlow<DocumentSearchState> = _search.asStateFlow()

    /** Same order as the [search] results. */
    @Volatile
    private var matches: List<TextMatch> = emptyList()
    private var searchJob: Job? = null

    /** The selected match, to highlight it in the text. */
    val activeMatch: StateFlow<TextMatch?> = _search.map { matches.getOrNull(it.active) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun searchText(query: String) {
        searchJob?.cancel()
        matches = emptyList()
        val text = query.trim()
        val blocks = ((uiState.value as? ReaderUiState.Ready)?.content as? ReaderContent.Text)?.content?.blocks
        if (text.length < MIN_SEARCH_CHARS || blocks == null) {
            _search.value = DocumentSearchState(query = query)
            return
        }
        _search.value = DocumentSearchState(query = query, searching = true)
        searchJob = viewModelScope.launch(Dispatchers.Default) {
            val found = TextSearch.find(blocks, text, MAX_SEARCH_RESULTS)
            val hits = found.map { m ->
                val block = blocks[m.block]
                SearchHit(
                    title = null,
                    before = block.substring(maxOf(0, m.start - SNIPPET_CONTEXT), m.start),
                    match = block.substring(m.start, m.end),
                    after = block.substring(m.end, minOf(block.length, m.end + SNIPPET_CONTEXT)),
                )
            }
            matches = found
            _search.value = DocumentSearchState(
                query = query,
                hits = hits,
                searching = false,
                done = true,
                truncated = found.size >= MAX_SEARCH_RESULTS,
            )
        }
    }

    /** Returns the block to scroll to. */
    fun selectSearchResult(index: Int): Int? {
        val match = matches.getOrNull(index) ?: return null
        _search.update { it.copy(active = index) }
        return match.block
    }

    fun clearSearch() {
        searchJob?.cancel()
        matches = emptyList()
        _search.value = DocumentSearchState()
    }

    init {
        load()
    }

    private fun load() = viewModelScope.launch {
        _uiState.value = try {
            when (val result = repository.open(uri)) {
                is OpenResult.Success -> {
                    val document = result.document
                    lastPosition = document.position
                    ReaderUiState.Ready(document, loadContent(document)).also { findNextVolume(document) }
                }
                is OpenResult.Unsupported -> ReaderUiState.Unsupported(result.fileName)
                OpenResult.Unreadable -> ReaderUiState.Error(
                    tr(R.string.err_reader_read),
                )
            }
        } catch (e: SecurityException) {
            ReaderUiState.Error(
                tr(R.string.err_reader_protected),
            )
        } catch (e: Exception) {
            ReaderUiState.Error(tr(R.string.err_reader_generic, e.localizedMessage.orEmpty()))
        }
    }

    private suspend fun loadContent(document: Document): ReaderContent = when (document.format) {
        DocumentFormat.TXT -> ReaderContent.Text(repository.readText(uri))
        DocumentFormat.PDF -> ReaderContent.Pages(repository.openPdf(uri))
        DocumentFormat.CBR, DocumentFormat.CBZ ->
            ReaderContent.Pages(repository.openComic(uri, document.sizeBytes))
        DocumentFormat.EPUB, DocumentFormat.FB2, DocumentFormat.DOCX -> ReaderContent.ExternalBook
        DocumentFormat.PPTX -> ReaderContent.Pages(repository.openPptx(uri, document.sizeBytes))
        DocumentFormat.XLSX -> ReaderContent.Sheet(repository.openXlsx(uri, document.sizeBytes))
    }

    override fun onCleared() {
        val ready = uiState.value as? ReaderUiState.Ready ?: return
        when (val content = ready.content) {
            is ReaderContent.Pages -> {
                content.source.close()
                // A comic closed on its last page (finished, or left for the next volume): its
                // extracted pages go now instead of waiting for the cache limit.
                val format = ready.document.format
                val lastPage = content.source.pageCount - 1
                if ((format == DocumentFormat.CBR || format == DocumentFormat.CBZ) && lastPage >= 0 && currentPage.value >= lastPage) {
                    repository.evictComicLater(uri, ready.document.sizeBytes)
                }
            }
            is ReaderContent.Sheet -> content.workbook.close()
            else -> Unit
        }
    }

    fun saveProgress(progress: Float, position: String) {
        lastPosition = position
        repository.saveProgressLater(uri.toString(), progress, position)
    }

    fun increaseFont() = _fontSizeSp.update { (it + 2f).coerceAtMost(MAX_FONT_SP) }
    fun decreaseFont() = _fontSizeSp.update { (it - 2f).coerceAtLeast(MIN_FONT_SP) }

    companion object {
        const val DEFAULT_FONT_SP = 18f
        private const val MIN_FONT_SP = 12f
        private const val MAX_FONT_SP = 36f

        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as LeemosTodosApp
                ReaderViewModel(
                    createSavedStateHandle(),
                    app.container.documentRepository,
                    app.container.annotationRepository,
                    app.container.libraryFolderRepository,
                )
            }
        }
    }
}

/** Characters of context around each hit. */
private const val SNIPPET_CONTEXT = 80

private const val BOOKMARK_LABEL_CHARS = 70
