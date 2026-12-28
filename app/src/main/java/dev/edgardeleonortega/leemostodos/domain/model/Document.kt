package dev.edgardeleonortega.leemostodos.domain.model

/**
 * A document the user has opened at least once.
 *
 * [position] is opaque; each reader interprets it (paragraph index in TXT, page number in PDF,
 * locator in EPUB...).
 */
data class Document(
    val uri: String,
    val displayName: String,
    val format: DocumentFormat,
    val sizeBytes: Long,
    val lastOpenedAt: Long,
    val progress: Float,
    val position: String?,
)
