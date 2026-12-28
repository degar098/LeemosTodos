package dev.edgardeleonortega.leemostodos.data.index

import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.i18n.tr
import android.net.Uri
import dev.edgardeleonortega.leemostodos.data.comic.NaturalOrder
import dev.edgardeleonortega.leemostodos.data.storage.FolderBrowser
import dev.edgardeleonortega.leemostodos.domain.model.DocumentFormat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

sealed interface IndexStatus {
    data object Idle : IndexStatus
    data class Scanning(val found: Int) : IndexStatus
    data class Failed(val message: String) : IndexStatus
}

/**
 * Index of every document under the library folders, subfolders included.
 *
 * Walking a folder through SAF is slow, so it runs in the background and lands in Room, one
 * folder after another. Searches hit Room and return instantly, and results update live while
 * indexing.
 */
class LibraryIndex(
    private val dao: IndexedFileDao,
    private val browser: FolderBrowser,
    private val scope: CoroutineScope,
) {

    private val _status = MutableStateFlow<IndexStatus>(IndexStatus.Idle)
    val status: StateFlow<IndexStatus> = _status.asStateFlow()

    @Volatile private var job: Job? = null
    @Volatile private var runningTrees: List<Uri> = emptyList()

    /** When each folder finished its last scan. */
    private val finishedAt = java.util.concurrent.ConcurrentHashMap<Uri, Long>()

    /**
     * Scans [treeUris] (the whole library) and forgets folders not in it. Without [force],
     * folders scanned recently are skipped (avoids rescanning every time the app resumes).
     */
    fun requestReindex(treeUris: List<Uri>, force: Boolean = false) {
        if (job?.isActive == true) {
            if (!force && runningTrees == treeUris) return
            // A folder was added or removed mid-scan, or the user asked for a fresh one.
            job?.cancel()
        }
        val now = System.currentTimeMillis()
        val due = if (force) treeUris else treeUris.filter { now - (finishedAt[it] ?: 0L) >= MIN_INTERVAL_MS }
        runningTrees = treeUris
        job = scope.launch {
            dao.deleteOtherFolders(treeUris.map { it.toString() })
            var found = 0
            var failed = false
            // One unreadable folder doesn't stop the others.
            for (tree in due) {
                val count = reindex(tree, foundBefore = found)
                if (count == null) failed = true else found += count
            }
            _status.value = if (failed) IndexStatus.Failed(tr(R.string.err_index_folder)) else IndexStatus.Idle
        }
    }

    /** Documents per folder, by tree URI. */
    fun observeCounts(): Flow<Map<String, Int>> =
        dao.observeCounts().map { rows -> rows.associate { it.treeUri to it.count } }

    /**
     * Matches file and folder names. Every word must appear, in any order, ignoring case and
     * accents:
     * "camara harry" finds "Harry Potter y la Cámara", "berserk 12" finds "Berserk/Vol 12.cbr".
     */
    fun search(treeUris: List<Uri>, query: String, formats: Set<DocumentFormat>): Flow<List<IndexedFile>> {
        val words = TextNormalizer.words(query)
        // SQL filters by the longest (most selective) word; the rest are checked here.
        val sqlWord = words.maxByOrNull { it.length }.orEmpty()
        return dao.search(
            treeUris = treeUris.map { it.toString() },
            pattern = TextNormalizer.escapeLike(sqlWord),
            formats = formats.map { it.name },
            limit = MAX_RESULTS,
        ).map { rows ->
            rows.asSequence()
                .filter { row -> words.all { it in row.searchText } }
                .mapNotNull { it.toDomain() }
                .sortedWith(compareBy(NaturalOrder) { it.name })
                .toList()
        }
    }

    /** Documents found in [treeUri], or null if the scan failed. */
    private suspend fun reindex(treeUri: Uri, foundBefore: Int): Int? {
        val treeKey = treeUri.toString()
        val scanId = System.currentTimeMillis()
        var found = 0
        var hadErrors = false
        _status.value = IndexStatus.Scanning(foundBefore)

        try {
            // BFS queue of (folder id, readable path to it).
            val pending = ArrayDeque<Pair<String, List<String>>>()
            pending.addLast(browser.rootDocumentId(treeUri) to listOf(browser.displayName(treeUri)))

            while (pending.isNotEmpty()) {
                currentCoroutineContext().ensureActive()
                val (documentId, path) = pending.removeFirst()

                val entries = try {
                    browser.list(treeUri, documentId)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    hadErrors = true // unreadable folder: skip it, keep going
                    continue
                }

                val parentPath = path.joinToString(PATH_SEPARATOR)
                // The root name isn't searchable: if it's called "Books", searching "books" would
                // match everything.
                val searchableFolders = path.drop(1).joinToString(" ")
                val files = entries.mapNotNull { entry ->
                    val format = entry.format
                    if (entry.isDirectory || format == null) return@mapNotNull null
                    IndexedFileEntity(
                        uri = entry.uri.toString(),
                        treeUri = treeKey,
                        name = entry.name,
                        searchText = TextNormalizer.normalize("$searchableFolders ${entry.name}"),
                        parentPath = parentPath,
                        format = format.name,
                        sizeBytes = entry.sizeBytes,
                        lastModified = entry.lastModified,
                        scanId = scanId,
                    )
                }
                if (files.isNotEmpty()) {
                    dao.upsertAll(files)
                    found += files.size
                    _status.value = IndexStatus.Scanning(foundBefore + found)
                }

                if (path.size < MAX_DEPTH) {
                    entries.filter { it.isDirectory }
                        .forEach { pending.addLast(it.documentId to path + it.name) }
                }
            }

            // If any folder failed, don't delete anything. Better a stale result than a missing
            // file.
            if (!hadErrors) dao.deleteStale(treeKey, scanId)
            finishedAt[treeUri] = System.currentTimeMillis()
            return found
        } catch (e: CancellationException) {
            // Cancelled because the library changed; the new scan sets the status.
            throw e
        } catch (e: Exception) {
            return null
        }
    }

    companion object {
        const val PATH_SEPARATOR = " › "
        const val MAX_RESULTS = 500
        private const val MAX_DEPTH = 25
        private const val MIN_INTERVAL_MS = 60_000L
    }
}
