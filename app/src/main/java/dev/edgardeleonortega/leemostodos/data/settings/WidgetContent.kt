package dev.edgardeleonortega.leemostodos.data.settings

/** What the home screen widget may show about the user's reading (it's visible to anyone). */
enum class WidgetContent(val key: String) {
    /** Covers, titles and progress. */
    FULL("full"),

    /** Covers and progress, no titles. */
    COVERS_ONLY("covers"),

    /** Nothing about the files: a "continue reading" button only. */
    HIDDEN("hidden"),
    ;

    companion object {
        fun fromKey(key: String?): WidgetContent = entries.firstOrNull { it.key == key } ?: FULL
    }
}
