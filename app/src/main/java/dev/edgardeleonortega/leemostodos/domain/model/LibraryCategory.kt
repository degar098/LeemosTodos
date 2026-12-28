package dev.edgardeleonortega.leemostodos.domain.model

/**
 * How pages turn in the page viewer (PDF, comics, slides) and whether books scroll.
 * [scroll] wins over [rightToLeft]: a continuous column has no turning direction.
 */
data class PageLayout(val rightToLeft: Boolean, val scroll: Boolean)

/**
 * What a library folder holds. Some categories also choose how their files open; the user can
 * still change it in the reader, and that change then applies to the whole category.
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
 * A folder of the library, chosen in Android's folder picker.
 *
 * @param treeUri what Android gave for the folder; the app keeps read access to it.
 * @param name folder name, saved so the card shows it even while the folder isn't available.
 * @param customLabel category name the user typed, only for [LibraryCategory.OTHER].
 */
data class LibraryFolder(
    val treeUri: String,
    val name: String,
    val category: LibraryCategory,
    val customLabel: String? = null,
)
