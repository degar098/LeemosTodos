package dev.edgardeleonortega.leemostodos.ui.search

import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.i18n.tr
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.edgardeleonortega.leemostodos.LeemosTodosApp
import dev.edgardeleonortega.leemostodos.data.DocumentRepository
import dev.edgardeleonortega.leemostodos.data.LibraryFolderRepository
import dev.edgardeleonortega.leemostodos.data.index.IndexStatus
import dev.edgardeleonortega.leemostodos.data.index.IndexedFile
import dev.edgardeleonortega.leemostodos.data.index.LibraryIndex
import dev.edgardeleonortega.leemostodos.domain.model.DocumentFormat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Quick filters by document type. */
enum class FormatFilter(private val labelRes: Int, val formats: Set<DocumentFormat>) {
    ALL(R.string.filter_all, DocumentFormat.entries.toSet()),
    PDF(0, setOf(DocumentFormat.PDF)),
    BOOKS(R.string.filter_books, setOf(DocumentFormat.EPUB, DocumentFormat.FB2)),
    COMICS(R.string.filter_comics, setOf(DocumentFormat.CBR, DocumentFormat.CBZ)),
    OFFICE(0, setOf(DocumentFormat.DOCX, DocumentFormat.XLSX, DocumentFormat.PPTX)),
    TEXT(R.string.format_text, setOf(DocumentFormat.TXT)),
    ;

    /** "PDF" and "Office" are the same in every language. */
    val label: String
        get() = when (this) {
            PDF -> "PDF"
            OFFICE -> "Office"
            else -> tr(labelRes)
        }
}

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class SearchViewModel(
    private val index: LibraryIndex,
    folders: LibraryFolderRepository,
    documents: DocumentRepository,
) : ViewModel() {

    /** Every library folder the app can read: search covers all of them. */
    private val trees: List<Uri> = folders.accessibleFolders()

    /** Compose state so the cursor doesn't jump while typing. */
    var query by mutableStateOf("")
        private set

    private val _filter = MutableStateFlow(FormatFilter.ALL)
    val filter: StateFlow<FormatFilter> = _filter.asStateFlow()

    val status: StateFlow<IndexStatus> = index.status

    val indexedCount: StateFlow<Int> = index.observeCounts()
        .map { counts -> trees.sumOf { counts[it.toString()] ?: 0 } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /**
     * null = nothing to search yet (empty text and the "All" filter). Empty text with a filter
     * lists everything of that type ("all my PDFs").
     */
    val results: StateFlow<List<IndexedFile>?> =
        combine(snapshotFlow { query }.debounce(150), _filter) { q, f -> q.trim() to f }
            .flatMapLatest { (q, f) ->
                when {
                    trees.isEmpty() -> flowOf(emptyList())
                    q.isEmpty() && f == FormatFilter.ALL -> flowOf(null)
                    else -> index.search(trees, q, f.formats)
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val progressByUri: StateFlow<Map<String, Float>> = documents.observeRecent()
        .map { list -> list.associate { it.uri to it.progress } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val hasFolder: Boolean get() = trees.isNotEmpty()

    init {
        if (trees.isNotEmpty()) index.requestReindex(trees)
    }

    fun onQueryChange(value: String) {
        query = value
    }

    fun onFilterChange(value: FormatFilter) {
        _filter.value = value
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as LeemosTodosApp
                SearchViewModel(
                    index = app.container.libraryIndex,
                    folders = app.container.libraryFolderRepository,
                    documents = app.container.documentRepository,
                )
            }
        }
    }
}
