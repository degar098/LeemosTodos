package dev.edgardeleonortega.leemostodos.ui.library

import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.i18n.tr
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.edgardeleonortega.leemostodos.LeemosTodosApp
import dev.edgardeleonortega.leemostodos.data.DocumentRepository
import dev.edgardeleonortega.leemostodos.data.LibraryFolderRepository
import dev.edgardeleonortega.leemostodos.data.LibraryProblem
import dev.edgardeleonortega.leemostodos.data.index.LibraryIndex
import dev.edgardeleonortega.leemostodos.data.settings.SettingsStore
import dev.edgardeleonortega.leemostodos.data.storage.FolderEntry
import dev.edgardeleonortega.leemostodos.domain.model.Document
import dev.edgardeleonortega.leemostodos.domain.model.LibraryCategory
import dev.edgardeleonortega.leemostodos.domain.model.LibraryFolder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** One breadcrumb level: root › Novels › Fantasy. */
data class FolderLevel(val documentId: String, val name: String)

/** A card on the library home. [count] is null until the folder has been indexed. */
data class FolderCard(val folder: LibraryFolder, val problem: LibraryProblem?, val count: Int?)

/** What's shown inside a library folder. */
data class FolderUiState(
    val folder: LibraryFolder? = null,
    val folderUri: Uri? = null,
    val problem: LibraryProblem? = null,
    val path: List<FolderLevel> = emptyList(),
    val entries: List<FolderEntry> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
) {
    val canGoUp: Boolean get() = path.size > 1
}

class LibraryViewModel(
    private val repository: DocumentRepository,
    private val folders: LibraryFolderRepository,
    private val index: LibraryIndex,
    private val settings: SettingsStore,
) : ViewModel() {

    /** true = cover grid, false = list. */
    val gridView: StateFlow<Boolean> = settings.gridView

    fun toggleGridView() = settings.setGridView(!settings.gridView.value)

    /** null until the database answers, so "no recent files" isn't shown while it loads. */
    val documents: StateFlow<List<Document>?> = repository.observeRecent()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Progress by URI, to show it in the folder view too. */
    val progressByUri: StateFlow<Map<String, Float>> = documents
        .map { list -> list.orEmpty().associate { it.uri to it.progress } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** Bumped on resume so a revoked permission shows on its card. */
    private val accessCheck = MutableStateFlow(0)

    /** Library home: one card per folder, in the order they were added. */
    val cards: StateFlow<List<FolderCard>?> =
        combine(folders.folders, index.observeCounts(), accessCheck) { list, counts, _ ->
            list.map { FolderCard(it, folders.problem(it), counts[it.treeUri]) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _folder = MutableStateFlow(FolderUiState())

    /** The folder being browsed; its [FolderUiState.folder] is null on the library home. */
    val folder: StateFlow<FolderUiState> = _folder.asStateFlow()

    /**
     * "Continue reading": unfinished recent documents. Every folder on the home, only that
     * folder's inside it.
     */
    val continueReading: StateFlow<List<Document>> = combine(documents, _folder) { list, state ->
        val open = state.folder
        list.orEmpty()
            .filter { it.progress < 0.995f }
            .filter { open == null || folders.folderOf(Uri.parse(it.uri))?.treeUri == open.treeUri }
            .take(6)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** A folder picked in Android's picker, waiting for its category. */
    private val _pendingFolder = MutableStateFlow<Uri?>(null)
    val pendingFolder: StateFlow<Uri?> = _pendingFolder.asStateFlow()

    /**
     * Android didn't let the app keep access to a folder just picked: usually a cloud app that
     * only lends its folders for a moment.
     */
    private val _addFailed = MutableStateFlow(false)
    val addFailed: StateFlow<Boolean> = _addFailed.asStateFlow()

    fun dismissAddFailed() {
        _addFailed.value = false
    }

    private var loadJob: Job? = null

    private var setupJob: Job? = null

    init {
        viewModelScope.launch { folders.refreshNames() }
        viewModelScope.launch {
            folders.folders.collect { list ->
                // The open folder was removed, or picked again at another place.
                val open = _folder.value.folder
                if (open != null) {
                    val current = list.firstOrNull { it.treeUri == open.treeUri }
                    if (current == null) closeFolder() else _folder.update { it.copy(folder = current) }
                }
                reindex(force = false)
            }
        }
    }

    /** Where Android's folder picker opens to add a folder: the old library, to pick it again. */
    fun pickerStart(): Uri? = folders.pickerStart()

    fun pickerStart(folder: LibraryFolder): Uri? = folders.pickerStart(folder)

    /** Name of the library folder from before, when it has to be picked again. */
    fun legacyFolderName(): String? = folders.legacyFolderName()

    /** The user picked a folder to add; the category dialog shows next. */
    fun onFolderPicked(tree: Uri) {
        _pendingFolder.value = tree
    }

    fun cancelPendingFolder() {
        _pendingFolder.value = null
    }

    fun addPendingFolder(category: LibraryCategory, customLabel: String?) {
        val tree = _pendingFolder.value ?: return
        _pendingFolder.value = null
        viewModelScope.launch {
            runCatching { folders.addFolder(tree, category, customLabel) }
                .onFailure { _addFailed.value = true }
        }
    }

    fun updateCategory(folder: LibraryFolder, category: LibraryCategory, customLabel: String?) =
        folders.updateCategory(folder.treeUri, category, customLabel)

    fun removeFolder(folder: LibraryFolder) = folders.removeFolder(folder.treeUri)

    /** A folder that lost access or moved, picked again. */
    fun replaceFolder(folder: LibraryFolder, tree: Uri) {
        viewModelScope.launch {
            runCatching { folders.replaceFolder(folder.treeUri, tree) }
                .onSuccess { if (_folder.value.folder?.treeUri == folder.treeUri) closeFolder() }
                .onFailure { _addFailed.value = true }
        }
    }

    /** From a card on the home. */
    fun openLibraryFolder(folder: LibraryFolder) {
        setupJob?.cancel()
        loadJob?.cancel()
        val tree = Uri.parse(folder.treeUri)
        val problem = folders.problem(folder)
        if (problem != null) {
            _folder.value = FolderUiState(folder = folder, isLoading = false, problem = problem)
            return
        }
        _folder.value = FolderUiState(folder = folder, folderUri = tree)
        setupJob = viewModelScope.launch {
            // Deleted, or on an SD card that was removed.
            if (!folders.isReachable(tree)) {
                _folder.value = FolderUiState(folder = folder, isLoading = false, problem = LibraryProblem.MISSING)
                return@launch
            }
            val name = folder.name.ifEmpty { folders.folderName(tree) }
            _folder.update { it.copy(path = listOf(FolderLevel(folders.rootDocumentId(tree), name))) }
            load()
        }
    }

    /** Back to the library home. */
    fun closeFolder() {
        setupJob?.cancel()
        loadJob?.cancel()
        _folder.value = FolderUiState()
    }

    fun openFolder(entry: FolderEntry) {
        if (!entry.isDirectory) return
        _folder.update { it.copy(path = it.path + FolderLevel(entry.documentId, entry.name), entries = emptyList()) }
        load()
    }

    /** Up one folder, or back to the home from a folder's root. false if already on the home. */
    fun goUp(): Boolean {
        val state = _folder.value
        when {
            state.canGoUp -> {
                _folder.update { it.copy(path = it.path.dropLast(1), entries = emptyList()) }
                load()
            }
            state.folder != null -> closeFolder()
            else -> return false
        }
        return true
    }

    /** Jumps to a breadcrumb level. */
    fun goTo(levelIndex: Int) {
        val path = _folder.value.path
        if (levelIndex !in path.indices || levelIndex == path.lastIndex) return
        _folder.update { it.copy(path = path.take(levelIndex + 1), entries = emptyList()) }
        load()
    }

    /**
     * Reloads what's visible and refreshes the search index.
     * [force] = true when the user taps refresh, false on resume.
     */
    fun refresh(force: Boolean) {
        accessCheck.update { it + 1 }
        val state = _folder.value
        val open = state.folder
        if (open != null) {
            // Permission changed or the folder appeared/disappeared (e.g. an SD card): rebuild.
            if (state.problem != null || folders.problem(open) != null) openLibraryFolder(open) else load()
        }
        reindex(force)
    }

    fun onDocumentPicked(uri: Uri) = repository.rememberAccess(uri)

    fun remove(document: Document) {
        viewModelScope.launch { repository.remove(document.uri) }
    }

    private fun reindex(force: Boolean) = index.requestReindex(folders.accessibleFolders(), force)

    private fun load() {
        val state = _folder.value
        val tree = state.folderUri ?: return
        val level = state.path.lastOrNull() ?: return

        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _folder.update { it.copy(isLoading = true, error = null) }
            try {
                val entries = folders.list(tree, level.documentId)
                _folder.update { it.copy(entries = entries, isLoading = false) }
            } catch (e: CancellationException) {
                throw e // cancelled because the user switched folders; not an error
            } catch (e: Exception) {
                _folder.update { it.copy(isLoading = false, error = tr(R.string.err_folder_moved)) }
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as LeemosTodosApp
                LibraryViewModel(
                    repository = app.container.documentRepository,
                    folders = app.container.libraryFolderRepository,
                    index = app.container.libraryIndex,
                    settings = app.container.settings,
                )
            }
        }
    }
}
