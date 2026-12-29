package dev.edgardeleonortega.leemostodos.data.index

import android.net.Uri
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import dev.edgardeleonortega.leemostodos.domain.model.DocumentFormat

@Entity(tableName = "indexed_files", indices = [Index("treeUri")])
data class IndexedFileEntity(
    @PrimaryKey val uri: String,
    val treeUri: String,
    val name: String,
    /**
     * What search matches: file name + folder names (minus the root), lowercase and without
     * accents. "berserk" finds "Berserk/Vol 01.cbz", "cronica" finds "Crónica".
     */
    val searchText: String,
    /** "Reading › Novels › Fantasy" */
    val parentPath: String,
    val format: String,
    val sizeBytes: Long,
    val lastModified: Long,
    /** Last scan that saw this file; older rows are stale. */
    val scanId: Long,
)

data class IndexedFile(
    val uri: Uri,
    val name: String,
    val format: DocumentFormat,
    val sizeBytes: Long,
    val folderPath: String,
)

fun IndexedFileEntity.toDomain(): IndexedFile? {
    val documentFormat = DocumentFormat.fromName(format) ?: return null
    return IndexedFile(
        uri = Uri.parse(uri),
        name = name,
        format = documentFormat,
        sizeBytes = sizeBytes,
        folderPath = parentPath,
    )
}
