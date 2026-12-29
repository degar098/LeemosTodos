package dev.edgardeleonortega.leemostodos.domain.model

/** How pages turn in the viewer and whether books scroll. scroll wins over rightToLeft. */
data class PageLayout(val rightToLeft: Boolean, val scroll: Boolean)

/**
 * What a folder holds. Some categories also set how their files open (can be changed in the reader,
 * for the whole category).
 */
enum class LibraryCategory(val key: String, val defaultLayout: PageLayout?) {
    MANGA("manga", PageLayout(rightToLeft = true, scroll = false)),
    COMICS("comics", PageLayout(rightToLeft = false, scroll = false)),
    BOOKS("books", null),
    ARTICLES("articles", PageLayout(rightToLeft = false, scroll = true)),
    DOCUMENTS("documents", null),

    /** Named by the user ("Magazines", "Recipes"...). */
    OTHER("other", null),
    ;

    companion object {
        fun fromKey(key: String?): LibraryCategory = entries.firstOrNull { it.key == key } ?: OTHER
    }
}

/**
 * [name] is saved so the card can show it even when the folder isn't available. [customLabel] only
 * for OTHER.
 */
data class LibraryFolder(
    val treeUri: String,
    val name: String,
    val category: LibraryCategory,
    val customLabel: String? = null,
)
