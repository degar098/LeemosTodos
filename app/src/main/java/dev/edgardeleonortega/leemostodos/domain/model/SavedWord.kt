package dev.edgardeleonortega.leemostodos.domain.model

/** A word or short phrase the user saved while reading, with the sentence it came from. */
data class SavedWord(
    val id: Long = 0,
    val word: String,
    /** The sentence around the word, as it appeared in the book. */
    val context: String,
    val documentUri: String,
    /** Book title at the time it was saved, so the list still reads well if the file moves. */
    val documentName: String,
    /** Readium locator JSON, to open the book right there. */
    val position: String,
    val progress: Float,
    val createdAt: Long,
)
