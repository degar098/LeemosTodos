package dev.edgardeleonortega.leemostodos.domain.model

import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.i18n.tr

/**
 * [layout]:
 * - FIXED: fixed pages (PDF, comics, slides).
 * - REFLOWABLE: text that reflows with font size (EPUB, FB2, TXT, DOCX).
 * - SHEET: spreadsheets.
 */
enum class DocumentFormat(
    private val baseLabel: String,
    val extensions: Set<String>,
    val mimeTypes: Set<String>,
    val layout: Layout,
) {
    PDF(
        baseLabel = "PDF",
        extensions = setOf("pdf"),
        mimeTypes = setOf("application/pdf"),
        layout = Layout.FIXED,
    ),
    EPUB(
        baseLabel = "EPUB",
        extensions = setOf("epub"),
        mimeTypes = setOf("application/epub+zip"),
        layout = Layout.REFLOWABLE,
    ),
    FB2(
        baseLabel = "FB2",
        extensions = setOf("fb2"),
        mimeTypes = setOf(
            "application/x-fictionbook+xml",
            "application/x-fictionbook",
            "text/fb2+xml",
        ),
        layout = Layout.REFLOWABLE,
    ),
    TXT(
        baseLabel = "Texto",
        extensions = setOf("txt", "text"),
        mimeTypes = setOf("text/plain"),
        layout = Layout.REFLOWABLE,
    ),
    DOCX(
        baseLabel = "Word",
        extensions = setOf("docx"),
        mimeTypes = setOf("application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
        layout = Layout.REFLOWABLE,
    ),
    XLSX(
        baseLabel = "Excel",
        extensions = setOf("xlsx"),
        mimeTypes = setOf("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
        layout = Layout.SHEET,
    ),
    PPTX(
        baseLabel = "PowerPoint",
        extensions = setOf("pptx"),
        mimeTypes = setOf("application/vnd.openxmlformats-officedocument.presentationml.presentation"),
        layout = Layout.FIXED,
    ),
    CBR(
        baseLabel = "CBR comic",
        extensions = setOf("cbr"),
        mimeTypes = setOf("application/vnd.comicbook-rar", "application/x-cbr"),
        layout = Layout.FIXED,
    ),
    CBZ(
        baseLabel = "CBZ comic",
        extensions = setOf("cbz"),
        mimeTypes = setOf("application/vnd.comicbook+zip", "application/x-cbz"),
        layout = Layout.FIXED,
    );

    /** Translated where needed. */
    val label: String
        get() = when (this) {
            TXT -> tr(R.string.format_text)
            CBR -> tr(R.string.format_cbr)
            CBZ -> tr(R.string.format_cbz)
            else -> baseLabel
        }

    enum class Layout { FIXED, REFLOWABLE, SHEET }

    companion object {
        fun fromFileName(fileName: String?): DocumentFormat? {
            val ext = fileName?.substringAfterLast('.', missingDelimiterValue = "")?.lowercase()
            if (ext.isNullOrEmpty()) return null
            return entries.firstOrNull { ext in it.extensions }
        }

        fun fromMimeType(mimeType: String?): DocumentFormat? {
            val mime = mimeType?.lowercase() ?: return null
            return entries.firstOrNull { mime in it.mimeTypes }
        }

        fun fromName(name: String): DocumentFormat? = entries.firstOrNull { it.name == name }
    }
}
