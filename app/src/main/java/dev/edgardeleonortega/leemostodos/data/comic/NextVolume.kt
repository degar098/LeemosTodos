package dev.edgardeleonortega.leemostodos.data.comic

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import dev.edgardeleonortega.leemostodos.domain.model.DocumentFormat

/** Finds the next volume of a series: the next PDF or comic in the same folder of the library. */
object NextVolume {

    data class Next(val uri: Uri, val name: String)

    /** Formats read page by page that usually come split into volumes. */
    private val SERIES_FORMATS = setOf(DocumentFormat.PDF, DocumentFormat.CBR, DocumentFormat.CBZ)

    fun appliesTo(format: DocumentFormat): Boolean = format in SERIES_FORMATS

    /**
     * The file after [uri] in its folder, in natural order ("Vol 9" before "Vol 10"). Only for
     * documents opened from the library: the access the user gave to the library folder covers
     * its subfolders. Null for the last one, or a file shared by another app (Android doesn't say
     * which folder it's in).
     */
    fun after(context: Context, uri: Uri): Next? {
        if (!DocumentsContract.isDocumentUri(context, uri) || !isInTree(uri)) return null
        val resolver = context.contentResolver
        val documentId = DocumentsContract.getDocumentId(uri)
        val treeId = DocumentsContract.getTreeDocumentId(uri)
        val parentId = parentOf(context, uri, documentId) ?: return null
        // Only inside the library: Android refuses to list anything above it anyway.
        if (parentId != treeId && !parentId.startsWith("$treeId/")) return null

        val children = DocumentsContract.buildChildDocumentsUriUsingTree(uri, parentId)
        val siblings = ArrayList<Pair<String, String>>()
        resolver.query(
            children,
            arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE),
            null, null, null,
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getString(0) ?: continue
                val name = cursor.getString(1) ?: continue
                if (cursor.getString(2) == Document.MIME_TYPE_DIR || name.startsWith(".")) continue
                if (DocumentFormat.fromFileName(name) in SERIES_FORMATS) siblings += id to name
            }
        } ?: return null

        val sorted = siblings.sortedWith(compareBy(NaturalOrder) { it.second })
        val index = sorted.indexOfFirst { it.first == documentId }
        if (index < 0) return null
        val (id, name) = sorted.getOrNull(index + 1) ?: return null
        return Next(DocumentsContract.buildDocumentUriUsingTree(uri, id), name)
    }

    private fun isInTree(uri: Uri): Boolean = uri.pathSegments.firstOrNull() == "tree"

    /**
     * The folder holding [documentId]. Asks the provider first; storage IDs are also paths
     * ("primary:Manga/Berserk/Vol 1.cbr"), which covers providers that don't answer.
     */
    private fun parentOf(context: Context, uri: Uri, documentId: String): String? {
        val path = runCatching { DocumentsContract.findDocumentPath(context.contentResolver, uri)?.path }.getOrNull()
        if (path != null && path.size >= 2) return path[path.size - 2]
        return documentId.substringBeforeLast('/', "").takeIf { it.isNotEmpty() }
    }
}
