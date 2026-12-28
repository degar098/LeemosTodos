package dev.edgardeleonortega.leemostodos.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import dev.edgardeleonortega.leemostodos.domain.model.Annotation
import dev.edgardeleonortega.leemostodos.domain.model.AnnotationKind

@Entity(tableName = "annotations", indices = [Index("documentUri")])
data class AnnotationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val documentUri: String,
    val kind: String,
    /** Readium locator JSON for books, page number for PDFs and comics. */
    val position: String,
    /** 0..1, for sorting and the percentage label. */
    val progress: Float,
    /** Bookmark: chapter title. Highlight: the highlighted text. */
    val label: String,
    val color: Int = 0,
    val note: String? = null,
    val createdAt: Long,
)

fun AnnotationEntity.toDomain() = Annotation(
    id = id,
    documentUri = documentUri,
    kind = if (kind == KIND_HIGHLIGHT) AnnotationKind.HIGHLIGHT else AnnotationKind.BOOKMARK,
    position = position,
    progress = progress,
    label = label,
    color = color,
    note = note,
    createdAt = createdAt,
)

fun Annotation.toEntity() = AnnotationEntity(
    id = id,
    documentUri = documentUri,
    kind = if (kind == AnnotationKind.HIGHLIGHT) KIND_HIGHLIGHT else KIND_BOOKMARK,
    position = position,
    progress = progress,
    label = label,
    color = color,
    note = note,
    createdAt = createdAt,
)

private const val KIND_BOOKMARK = "bookmark"
private const val KIND_HIGHLIGHT = "highlight"
