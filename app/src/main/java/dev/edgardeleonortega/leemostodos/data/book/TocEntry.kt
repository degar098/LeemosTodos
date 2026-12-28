package dev.edgardeleonortega.leemostodos.data.book

/** [fragment] is an optional anchor inside the chapter. */
data class TocEntry(val title: String, val spineIndex: Int, val fragment: String?, val depth: Int)
