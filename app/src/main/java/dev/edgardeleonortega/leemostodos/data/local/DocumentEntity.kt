package dev.edgardeleonortega.leemostodos.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import dev.edgardeleonortega.leemostodos.domain.model.Document
import dev.edgardeleonortega.leemostodos.domain.model.DocumentFormat

@Entity(tableName = "documents")
data class DocumentEntity(
    @PrimaryKey val uri: String,
    val displayName: String,
    val format: String,
    val sizeBytes: Long,
    val lastOpenedAt: Long,
    val progress: Float = 0f,
    val position: String? = null,
)

fun DocumentEntity.toDomain(): Document? {
    val documentFormat = DocumentFormat.fromName(format) ?: return null
    return Document(
        uri = uri,
        displayName = displayName,
        format = documentFormat,
        sizeBytes = sizeBytes,
        lastOpenedAt = lastOpenedAt,
        progress = progress,
        position = position,
    )
}
