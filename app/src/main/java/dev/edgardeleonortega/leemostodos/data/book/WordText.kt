package dev.edgardeleonortega.leemostodos.data.book

/** Turns a text selection into a saved word and the sentence it was read in. */
object WordText {

    /** Longer selections are passages, not words; "My words" isn't for them. */
    const val MAX_WORD_LENGTH = 60

    /** How much of the sentence to keep on each side of the word. */
    private const val MAX_SIDE = 140

    private val WHITESPACE = Regex("\\s+")

    /** "«corrían,»" -> "corrían". Null when nothing is left or it's too long to be a word. */
    fun cleanWord(selection: String): String? {
        val word = selection.replace(WHITESPACE, " ").trim { !it.isLetterOrDigit() }
        return word.takeIf { it.isNotEmpty() && it.length <= MAX_WORD_LENGTH }
    }

    /**
     * The sentence around [highlight], from Readium's text around a selection: from the last
     * sentence end in [before] to the first one in [after]. Very long sentences are cut at a word
     * boundary with "…".
     */
    fun sentence(before: String?, highlight: String, after: String?): String {
        val left = before.orEmpty().let { text ->
            val start = text.indexOfLast { it in SENTENCE_END } + 1
            text.substring(start)
        }.let { side ->
            if (side.length <= MAX_SIDE) side.trimStart() else "…" + side.takeLast(MAX_SIDE).substringAfter(' ')
        }
        val right = after.orEmpty().let { text ->
            val end = text.indexOfFirst { it in SENTENCE_END }
            if (end < 0) text else text.substring(0, end + 1) + closingQuotes(text, end + 1)
        }.let { side ->
            if (side.length <= MAX_SIDE) side.trimEnd() else side.take(MAX_SIDE).substringBeforeLast(' ') + "…"
        }
        return (left + highlight + right).replace(WHITESPACE, " ").trim()
    }

    /** Keeps a closing quote or bracket that follows the sentence end: …dijo.» */
    private fun closingQuotes(text: String, from: Int): String =
        text.drop(from).takeWhile { it in CLOSERS }

    private val SENTENCE_END = setOf('.', '!', '?', '…', '\n')
    private val CLOSERS = setOf('»', '”', '"', '’', '\'', ')', ']')
}
