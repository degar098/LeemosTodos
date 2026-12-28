package dev.edgardeleonortega.leemostodos.domain.model

enum class AnnotationKind { BOOKMARK, HIGHLIGHT }

/** A bookmark (saved position) or highlight (colored text with an optional note). */
data class Annotation(
    val id: Long = 0,
    val documentUri: String,
    val kind: AnnotationKind,
    val position: String,
    val progress: Float,
    val label: String,
    val color: Int = 0,
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

/** Same colors as the pixel icons. */
object HighlightColors {
    const val YELLOW = 0xFFF6C445.toInt()
    const val GREEN = 0xFF3DB05C.toInt()
    const val BLUE = 0xFF2FA4D6.toInt()
    const val PINK = 0xFFF59AC0.toInt()
    val all = listOf(YELLOW, GREEN, BLUE, PINK)
}
