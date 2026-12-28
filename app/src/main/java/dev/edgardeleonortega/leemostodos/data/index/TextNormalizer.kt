package dev.edgardeleonortega.leemostodos.data.index

import java.text.Normalizer
import java.util.Locale

object TextNormalizer {

    private val COMBINING_MARKS = Regex("\\p{Mn}+")
    private val WHITESPACE = Regex("\\s+")

    /** "Crónica de una Muerte" -> "cronica de una muerte" (ñ becomes n). */
    fun normalize(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFD)
            .replace(COMBINING_MARKS, "")
            .lowercase(Locale.ROOT)

    /** "  Harry  cámara " -> ["harry", "camara"] */
    fun words(query: String): List<String> =
        normalize(query).split(WHITESPACE).filter { it.isNotEmpty() }

    /** Escapes LIKE wildcards (% and _) so they match literally. */
    fun escapeLike(text: String): String =
        text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
}
