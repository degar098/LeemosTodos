package dev.edgardeleonortega.leemostodos.data.storage

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.data.comic.NaturalOrder
import dev.edgardeleonortega.leemostodos.domain.model.DocumentFormat
import dev.edgardeleonortega.leemostodos.i18n.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A subfolder or supported document inside the library folder. */
data class FolderEntry(
    /** Key for reading progress and recents. */
    val uri: Uri,
    /** Android's ID for it; for subfolders this is what goes to [FolderBrowser.list]. */
    val documentId: String,
    val name: String,
    val isDirectory: Boolean,
    val format: DocumentFormat?,
    val sizeBytes: Long,
    val lastModified: Long,
)

/**
 * Lists the library folder through Android (the folder the user chose in the system picker).
 * The app has no storage permission: this access covers that folder and everything inside it,
 * nothing else.
 *
 * [folder] is always the tree URI of the library root.
 */
class FolderBrowser(context: Context) {

    private val resolver = context.applicationContext.contentResolver

    fun rootDocumentId(folder: Uri): String = DocumentsContract.getTreeDocumentId(folder)

    suspend fun displayName(folder: Uri): String = withContext(Dispatchers.IO) {
        val root = DocumentsContract.buildDocumentUriUsingTree(folder, rootDocumentId(folder))
        runCatching {
            resolver.query(root, arrayOf(Document.COLUMN_DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: tr(R.string.my_folder)
    }

    /** Whether the folder still exists and can be read. */
    suspend fun isReachable(folder: Uri): Boolean = withContext(Dispatchers.IO) {
        val root = DocumentsContract.buildDocumentUriUsingTree(folder, rootDocumentId(folder))
        runCatching {
            resolver.query(root, arrayOf(Document.COLUMN_DOCUMENT_ID), null, null, null)?.use { it.moveToFirst() } ?: false
        }.getOrDefault(false)
    }

    /** Subfolders first, then supported documents, in natural order. */
    suspend fun list(folder: Uri, documentId: String): List<FolderEntry> = withContext(Dispatchers.IO) {
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(folder, documentId)
        val cursor = resolver.query(children, COLUMNS, null, null, null)
            ?: throw IllegalStateException(tr(R.string.err_read_folder))
        cursor.use {
            buildList {
                while (it.moveToNext()) {
                    val id = it.getString(0) ?: continue
                    val name = it.getString(1) ?: continue
                    if (name.startsWith(".")) continue // hidden
                    val isDirectory = it.getString(2) == Document.MIME_TYPE_DIR
                    val format = if (isDirectory) null else DocumentFormat.fromFileName(name) ?: continue
                    add(
                        FolderEntry(
                            uri = DocumentsContract.buildDocumentUriUsingTree(folder, id),
                            documentId = id,
                            name = name,
                            isDirectory = isDirectory,
                            format = format,
                            sizeBytes = if (isDirectory || it.isNull(3)) -1L else it.getLong(3),
                            lastModified = if (it.isNull(4)) 0L else it.getLong(4),
                        ),
                    )
                }
            }
        }.sortedWith(
            compareBy<FolderEntry> { !it.isDirectory }
                .thenComparator { a, b -> NaturalOrder.compare(a.name, b.name) },
        )
    }

    private companion object {
        val COLUMNS = arrayOf(
            Document.COLUMN_DOCUMENT_ID,
            Document.COLUMN_DISPLAY_NAME,
            Document.COLUMN_MIME_TYPE,
            Document.COLUMN_SIZE,
            Document.COLUMN_LAST_MODIFIED,
        )
    }
}
