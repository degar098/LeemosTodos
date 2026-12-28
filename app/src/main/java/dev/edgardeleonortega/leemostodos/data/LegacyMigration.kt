package dev.edgardeleonortega.leemostodos.data

import android.net.Uri
import android.provider.DocumentsContract
import dev.edgardeleonortega.leemostodos.data.local.AnnotationDao
import dev.edgardeleonortega.leemostodos.data.local.DocumentDao
import dev.edgardeleonortega.leemostodos.data.local.SavedWordDao
import dev.edgardeleonortega.leemostodos.data.storage.SafPaths

/**
 * Earlier versions read storage by path, so recents, reading progress, bookmarks, highlights and
 * saved words were stored under file:// URIs. When the user picks the library folder, the ones
 * for files inside it move to the URIs Android gives for that folder, so nothing is lost.
 * Entries for files outside it stay as they were: they open again once a folder holding them is
 * chosen.
 */
class LegacyMigration(
    private val documents: DocumentDao,
    private val annotations: AnnotationDao,
    private val savedWords: SavedWordDao,
) {

    suspend fun migrateInto(tree: Uri) {
        val treeId = DocumentsContract.getTreeDocumentId(tree)
        val root = SafPaths.fileForDocumentId(treeId)?.absolutePath?.trimEnd('/') ?: return

        /** file:///storage/emulated/0/Leer/Berserk/1.cbr -> the same file inside [tree]. */
        fun newUriFor(old: String): String? {
            val uri = Uri.parse(old)
            if (uri.scheme != "file") return null
            val path = uri.path?.trimEnd('/') ?: return null
            val relative = when {
                path == root -> return null // the folder itself isn't a document
                path.startsWith("$root/") -> path.removePrefix("$root/")
                else -> return null
            }
            // A volume root ("primary:") has no slash before its contents.
            val documentId = if (treeId.endsWith(":")) treeId + relative else "$treeId/$relative"
            return DocumentsContract.buildDocumentUriUsingTree(tree, documentId).toString()
        }

        for (old in documents.getAll()) {
            val newUri = newUriFor(old.uri) ?: continue
            val existing = documents.get(newUri)
            // Already opened through the new folder too: keep whichever was read more recently.
            if (existing == null || existing.lastOpenedAt < old.lastOpenedAt) documents.upsert(old.copy(uri = newUri))
            documents.delete(old.uri)
        }
        for (old in annotations.documentUris()) {
            newUriFor(old)?.let { annotations.moveDocument(old, it) }
        }
        for (old in savedWords.documentUris()) {
            newUriFor(old)?.let { savedWords.moveDocument(old, it) }
        }
    }
}
