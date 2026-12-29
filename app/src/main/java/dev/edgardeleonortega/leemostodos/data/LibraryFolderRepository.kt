package dev.edgardeleonortega.leemostodos.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.data.settings.SettingsStore
import dev.edgardeleonortega.leemostodos.data.storage.FolderBrowser
import dev.edgardeleonortega.leemostodos.data.storage.FolderEntry
import dev.edgardeleonortega.leemostodos.data.storage.SafPaths
import dev.edgardeleonortega.leemostodos.domain.model.LibraryCategory
import dev.edgardeleonortega.leemostodos.domain.model.LibraryFolder
import dev.edgardeleonortega.leemostodos.i18n.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.io.File

enum class LibraryProblem { NO_FOLDER, NO_ACCESS, MISSING }

/**
 * Folders picked with the system folder picker. We only ever get access to those, no storage
 * permission.
 */
class LibraryFolderRepository(
    context: Context,
    private val settings: SettingsStore,
    private val browser: FolderBrowser,
    private val migration: LegacyMigration,
) {
    private val resolver = context.applicationContext.contentResolver

    val folders: StateFlow<List<LibraryFolder>> = settings.libraryFolders

    /** Only the ones we can still read (search and the index use this). */
    fun accessibleFolders(): List<Uri> = folders.value.map { Uri.parse(it.treeUri) }.filter(::hasAccess)

    fun folder(treeUri: String): LibraryFolder? = folders.value.firstOrNull { it.treeUri == treeUri }

    /** Cheap check. Deleted folders or a removed SD card show up in isReachable instead. */
    fun problem(folder: LibraryFolder): LibraryProblem? =
        if (hasAccess(Uri.parse(folder.treeUri))) null else LibraryProblem.NO_ACCESS

    suspend fun isReachable(folder: Uri): Boolean = browser.isReachable(folder)

    /**
     * Takes persistable access and migrates old file:// data. Re-adding a folder that's already
     * there just updates its category.
     */
    suspend fun addFolder(tree: Uri, category: LibraryCategory, customLabel: String?) = withContext(Dispatchers.IO) {
        resolver.takePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        runCatching { migration.migrateInto(tree) }
        val name = runCatching { browser.displayName(tree) }.getOrDefault("")
        val added = LibraryFolder(tree.toString(), name, category, customLabel.cleanLabel(category))
        val current = folders.value
        settings.setLibraryFolders(
            if (current.any { it.treeUri == added.treeUri }) {
                current.map { if (it.treeUri == added.treeUri) added else it }
            } else {
                current + added
            },
        )
    }

    fun updateCategory(treeUri: String, category: LibraryCategory, customLabel: String?) {
        settings.setLibraryFolders(
            folders.value.map {
                if (it.treeUri == treeUri) it.copy(category = category, customLabel = customLabel.cleanLabel(category)) else it
            },
        )
    }

    /** Re-picked after losing access (maybe somewhere else). Keeps category and position. */
    suspend fun replaceFolder(oldTreeUri: String, tree: Uri) = withContext(Dispatchers.IO) {
        val old = folder(oldTreeUri) ?: return@withContext
        resolver.takePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        runCatching { migration.migrateInto(tree) }
        val name = runCatching { browser.displayName(tree) }.getOrDefault(old.name)
        val updated = old.copy(treeUri = tree.toString(), name = name)
        settings.setLibraryFolders(
            folders.value
                .filter { it.treeUri != updated.treeUri || it.treeUri == oldTreeUri }
                .map { if (it.treeUri == oldTreeUri) updated else it },
        )
        if (oldTreeUri != updated.treeUri) releaseAccess(oldTreeUri)
    }

    /** Files aren't touched. */
    fun removeFolder(treeUri: String) {
        settings.setLibraryFolders(folders.value.filter { it.treeUri != treeUri })
        releaseAccess(treeUri)
    }

    /** Folders migrated from the old single-folder setting have no name yet. */
    suspend fun refreshNames() = withContext(Dispatchers.IO) {
        val current = folders.value
        if (current.none { it.name.isEmpty() }) return@withContext
        settings.setLibraryFolders(
            current.map { folder ->
                if (folder.name.isNotEmpty() || !hasAccess(Uri.parse(folder.treeUri))) folder
                else folder.copy(name = runCatching { browser.displayName(Uri.parse(folder.treeUri)) }.getOrDefault(""))
            },
        )
    }

    /** Library folder the URI goes through. Null for files from other apps or "Open file". */
    fun folderOf(document: Uri): LibraryFolder? {
        if (document.pathSegments.firstOrNull() != "tree") return null
        val treeId = runCatching { DocumentsContract.getTreeDocumentId(document) }.getOrNull() ?: return null
        return folders.value.firstOrNull { folder ->
            val tree = Uri.parse(folder.treeUri)
            tree.authority == document.authority &&
                runCatching { DocumentsContract.getTreeDocumentId(tree) }.getOrNull() == treeId
        }
    }

    fun categoryOf(document: Uri): LibraryCategory? = folderOf(document)?.category

    /** Opens at the old path-based library folder so re-picking it is one tap. */
    fun pickerStart(): Uri? {
        if (folders.value.isNotEmpty()) return null
        val legacy = settings.legacyLibraryPath ?: return null
        val id = SafPaths.documentIdFor(File(legacy)) ?: return null
        return DocumentsContract.buildDocumentUri(SafPaths.EXTERNAL_STORAGE_AUTHORITY, id)
    }

    fun pickerStart(folder: LibraryFolder): Uri? = runCatching {
        val tree = Uri.parse(folder.treeUri)
        DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
    }.getOrNull()

    /** Null once migrated. */
    fun legacyFolderName(): String? =
        settings.legacyLibraryPath?.takeIf { folders.value.isEmpty() }?.let { File(it).name.ifEmpty { null } }

    /** "Internal storage › Books › Manga", for Settings. */
    fun readablePath(folder: LibraryFolder): String {
        val tree = Uri.parse(folder.treeUri)
        val id = runCatching { DocumentsContract.getTreeDocumentId(tree) }.getOrNull() ?: return folder.name
        val volume = id.substringBefore(':', "")
        val parts = id.substringAfter(':').split('/').filter { it.isNotEmpty() }
        val volumeName = when (volume) {
            "primary" -> tr(R.string.vol_internal)
            "home" -> "Documents"
            else -> volume.ifEmpty { tree.authority.orEmpty() }
        }
        return (listOf(volumeName) + parts).joinToString(" › ")
    }

    fun rootDocumentId(folder: Uri): String = browser.rootDocumentId(folder)

    suspend fun folderName(folder: Uri): String = browser.displayName(folder)

    suspend fun list(folder: Uri, documentId: String): List<FolderEntry> = browser.list(folder, documentId)

    private fun hasAccess(tree: Uri): Boolean =
        resolver.persistedUriPermissions.any { it.uri == tree && it.isReadPermission }

    /** unless another library entry uses the same tree */
    private fun releaseAccess(treeUri: String) {
        if (folders.value.any { it.treeUri == treeUri }) return
        runCatching { resolver.releasePersistableUriPermission(Uri.parse(treeUri), Intent.FLAG_GRANT_READ_URI_PERMISSION) }
    }

    private fun String?.cleanLabel(category: LibraryCategory): String? =
        this?.trim()?.take(MAX_LABEL)?.ifEmpty { null }?.takeIf { category == LibraryCategory.OTHER }

    companion object {
        const val MAX_LABEL = 30
    }
}
