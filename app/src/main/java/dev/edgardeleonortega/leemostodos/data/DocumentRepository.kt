package dev.edgardeleonortega.leemostodos.data

import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.i18n.tr
import android.net.Uri
import dev.edgardeleonortega.leemostodos.data.comic.ComicDocument
import dev.edgardeleonortega.leemostodos.data.comic.NextVolume
import dev.edgardeleonortega.leemostodos.data.local.DocumentDao
import dev.edgardeleonortega.leemostodos.data.local.DocumentEntity
import dev.edgardeleonortega.leemostodos.data.local.toDomain
import dev.edgardeleonortega.leemostodos.data.office.pptx.PptxDocument
import dev.edgardeleonortega.leemostodos.data.office.xlsx.XlsxWorkbook
import dev.edgardeleonortega.leemostodos.data.pdf.PdfDocument
import dev.edgardeleonortega.leemostodos.data.storage.DocumentStorage
import dev.edgardeleonortega.leemostodos.data.storage.TextContent
import dev.edgardeleonortega.leemostodos.domain.model.Document
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.map

sealed interface OpenResult {
    data class Success(val document: Document) : OpenResult
    data class Unsupported(val fileName: String?) : OpenResult
    data object Unreadable : OpenResult
}

class DocumentRepository(
    private val dao: DocumentDao,
    private val storage: DocumentStorage,
    private val scope: CoroutineScope,
) {

    private val pendingProgress = ConcurrentHashMap<String, Pair<Float, String?>>()
    private val progressLock = Mutex()

    /**
     * Not tied to the reader's lifecycle: leaving the reader destroys its scope and the last page
     * would be lost. Only the latest value per document is written.
     */
    fun saveProgressLater(uri: String, progress: Float, position: String?) {
        pendingProgress[uri] = progress to position
        scope.launch {
            progressLock.withLock {
                val (p, pos) = pendingProgress.remove(uri) ?: return@withLock
                dao.updateProgress(uri, p.coerceIn(0f, 1f), pos)
            }
        }
    }

    fun observeRecent(): Flow<List<Document>> =
        dao.observeAll().map { list -> list.mapNotNull { it.toDomain() } }

    /** Whether [uri] is one of the recent documents (the widget may only open those). */
    suspend fun isRecent(uri: String): Boolean = dao.get(uri) != null

    /** Call right after the user picks a file in the system picker. */
    fun rememberAccess(uri: Uri) {
        storage.takePersistablePermission(uri)
    }

    suspend fun open(uri: Uri): OpenResult {
        val info = storage.inspect(uri) ?: return OpenResult.Unreadable
        val format = info.format ?: return OpenResult.Unsupported(info.displayName)

        val existing = dao.get(uri.toString())
        val entity = DocumentEntity(
            uri = uri.toString(),
            displayName = info.displayName ?: existing?.displayName ?: tr(R.string.doc_default_name),
            format = format.name,
            sizeBytes = info.sizeBytes,
            lastOpenedAt = System.currentTimeMillis(),
            progress = existing?.progress ?: 0f,
            position = existing?.position,
        )
        dao.upsert(entity)
        return OpenResult.Success(checkNotNull(entity.toDomain()))
    }

    suspend fun saveProgress(uri: String, progress: Float, position: String?) {
        dao.updateProgress(uri, progress.coerceIn(0f, 1f), position)
    }

    suspend fun remove(uri: String) {
        dao.delete(uri)
        storage.releasePersistablePermission(Uri.parse(uri))
    }

    suspend fun readText(uri: Uri): TextContent = storage.readText(uri)

    suspend fun openPdf(uri: Uri): PdfDocument = storage.openPdf(uri)

    suspend fun openComic(uri: Uri, sizeBytes: Long): ComicDocument = storage.openComic(uri, sizeBytes)

    /** The next PDF or comic in the document's library folder, if any. */
    fun nextVolume(uri: Uri): NextVolume.Next? = storage.nextVolume(uri)

    /** Frees a finished comic's extracted pages. Outlives the reader, like [saveProgressLater]. */
    fun evictComicLater(uri: Uri, sizeBytes: Long) {
        scope.launch(Dispatchers.IO) { runCatching { storage.evictComic(uri, sizeBytes) } }
    }

    suspend fun openPptx(uri: Uri, sizeBytes: Long): PptxDocument = storage.openPptx(uri, sizeBytes)

    suspend fun openXlsx(uri: Uri, sizeBytes: Long): XlsxWorkbook = storage.openXlsx(uri, sizeBytes)

    /** Local EPUB for the book reader (a copy, or the FB2/DOCX conversion). */
    suspend fun bookFile(document: Document): java.io.File = storage.bookFile(
        uri = Uri.parse(document.uri),
        format = document.format,
        sizeBytes = document.sizeBytes,
        title = document.displayName.substringBeforeLast('.'),
    )
}
