package dev.edgardeleonortega.leemostodos.domain.model

import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.i18n.tr

/** ARGB. Used in Compose and in the CSS injected into the book. */
enum class ReaderTheme(
    private val labelRes: Int,
    val background: Long,
    val text: Long,
    val link: Long,
) {
    LIGHT(R.string.theme_light, 0xFFFFFFFF, 0xFF1C1B1F, 0xFF1A5FB4),
    SEPIA(R.string.theme_sepia, 0xFFF4ECD8, 0xFF5B4636, 0xFF8A4B08),
    DARK(R.string.theme_dark, 0xFF121212, 0xFFDEDEDE, 0xFF8AB4F8);

    val label: String get() = tr(labelRes)
    val cssBackground: String get() = cssColor(background)
    val cssText: String get() = cssColor(text)
    val cssLink: String get() = cssColor(link)

    private fun cssColor(argb: Long): String = "#%06X".format(argb and 0xFFFFFF)
}

/** The book's own font, or force serif / sans-serif. */
enum class ReaderFont(private val labelRes: Int, val cssFamily: String?) {
    ORIGINAL(R.string.font_original, null),
    SERIF(R.string.font_serif, "Georgia, 'Noto Serif', serif"),
    SANS(R.string.font_sans, "'Roboto', 'Noto Sans', sans-serif"),
    ;

    val label: String get() = tr(labelRes)
}

/** Book reader appearance, shared by all books. */
data class ReaderPrefs(
    /** Percent; 100 = the book's size. */
    val textZoom: Int = 100,
    val theme: ReaderTheme = ReaderTheme.LIGHT,
    val font: ReaderFont = ReaderFont.ORIGINAL,
    /** true = horizontal pages, false = vertical scroll. */
    val paged: Boolean = true,
) {
    companion object {
        const val MIN_ZOOM = 60
        /** Readium reflows at any size. */
        const val MAX_ZOOM = 250
        const val ZOOM_STEP = 10
    }
}
