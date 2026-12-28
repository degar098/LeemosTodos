package dev.edgardeleonortega.leemostodos.data.office.xlsx

import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.i18n.tr
import java.math.BigDecimal
import java.math.MathContext
import java.text.DateFormatSymbols
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToLong

/**
 * Formats a number the way Excel would for the cell's format: decimals, thousands, percent,
 * currency, scientific, dates and times. Exotic stuff (fractions, conditions) falls back to
 * General.
 */
class XlsxNumberFormat(
    private val date1904: Boolean,
    private val locale: Locale = Locale.getDefault(),
) {
    private val symbols = DecimalFormatSymbols.getInstance(locale)
    private val dateSymbols = DateFormatSymbols.getInstance(locale)
    private val decimalCache = HashMap<String, DecimalFormat>()

    fun format(value: Double, formatCode: String?): String {
        if (value.isNaN() || value.isInfinite()) return tr(R.string.xlsx_num_error)
        val code = formatCode?.trim().orEmpty()
        if (code.isEmpty() || code.equals("General", ignoreCase = true) || code == "@") return general(value)

        // positive;negative;zero;text
        val sections = splitSections(code)
        val (section, absolute) = when {
            value < 0 && sections.size >= 2 -> sections[1] to true
            value == 0.0 && sections.size >= 3 -> sections[2] to false
            else -> sections[0] to false
        }
        val v = if (absolute) abs(value) else value
        if (CONDITION.containsMatchIn(section)) return general(value)
        val clean = cleanSection(section)
        return try {
            if (isDateFormat(clean)) formatDate(v, clean) else formatNumber(v, clean)
        } catch (e: Exception) {
            general(value)
        }
    }

    /** "General": up to 10 significant digits, no trailing zeros. */
    fun general(value: Double): String {
        if (value == floor(value) && abs(value) < 1e11) return value.toLong().toString()
        if (abs(value) >= 1e11 || (abs(value) < 1e-9 && value != 0.0)) {
            return DecimalFormat("0.#####E00", symbols).format(value).replace("E", "E+").replace("E+-", "E-")
        }
        val plain = BigDecimal(value).round(MathContext(10)).stripTrailingZeros().toPlainString()
        return if (symbols.decimalSeparator == '.') plain else plain.replace('.', symbols.decimalSeparator)
    }

    private fun formatNumber(value: Double, section: String): String {
        // Split literal text (prefix and suffix) from the numeric pattern.
        val prefix = StringBuilder()
        val pattern = StringBuilder()
        val suffix = StringBuilder()
        var i = 0
        var inPattern = false
        var patternDone = false
        while (i < section.length) {
            val c = section[i]
            val target = if (patternDone) suffix else if (inPattern) pattern else prefix
            when {
                c == '"' -> {
                    val end = section.indexOf('"', i + 1).let { if (it < 0) section.length else it }
                    (if (inPattern) { patternDone = true; suffix } else target).append(section, i + 1, end)
                    i = end
                }
                c == '\\' && i + 1 < section.length -> {
                    (if (inPattern) { patternDone = true; suffix } else target).append(section[i + 1])
                    i++
                }
                c == '_' || c == '*' -> i++ // char-width space / fill: ignored
                c in "#0?,." && !patternDone -> {
                    inPattern = true
                    pattern.append(c)
                }
                (c == 'E' || c == 'e') && inPattern && !patternDone && i + 1 < section.length && section[i + 1] in "+-" -> {
                    pattern.append('E')
                    i++ // sign is added separately
                    while (i + 1 < section.length && section[i + 1] in "0#") { pattern.append('0'); i++ }
                }
                c == '%' -> (if (inPattern) { patternDone = true; suffix } else target).append('%')
                else -> {
                    if (inPattern) patternDone = true
                    (if (patternDone) suffix else target).append(c)
                }
            }
            i++
        }
        if (pattern.isEmpty()) return prefix.toString() + general(value) + suffix
        val percent = '%' in prefix || '%' in suffix
        var number = if (percent) value * 100 else value

        var p = pattern.toString().replace('?', '#')
        // Trailing commas scale by 1000 ("#,##0," -> thousands).
        while (p.endsWith(",")) {
            number /= 1000
            p = p.dropLast(1)
        }
        if (p.startsWith(".")) p = "0$p"
        if (!p.any { it == '0' || it == '#' }) p = "0"
        val scientific = 'E' in p
        val formatter = decimalCache.getOrPut(p) { DecimalFormat(p, symbols).apply { isGroupingUsed = ',' in p } }
        var text = formatter.format(number)
        if (scientific && !text.contains("E-")) text = text.replace("E", "E+")
        return prefix.toString() + text + suffix
    }

    private fun formatDate(value: Double, section: String): String {
        val dateTime = serialToDateTime(value) ?: return general(value)
        val elapsedHours = (value * 24).let { floor(it).toLong() }
        val tokens = tokenize(section)
        val hasAmPm = tokens.any { it.kind == Kind.AMPM }
        val out = StringBuilder()
        tokens.forEachIndexed { index, token ->
            out.append(
                when (token.kind) {
                    Kind.LITERAL -> token.text
                    Kind.YEAR -> if (token.text.length <= 2) "%02d".format(dateTime.year % 100) else dateTime.year.toString()
                    Kind.MONTH_OR_MINUTE -> {
                        val minute = isMinute(tokens, index)
                        when {
                            minute -> if (token.text.length >= 2) "%02d".format(dateTime.minute) else dateTime.minute.toString()
                            token.text.length == 1 -> dateTime.monthValue.toString()
                            token.text.length == 2 -> "%02d".format(dateTime.monthValue)
                            token.text.length == 3 -> dateSymbols.shortMonths[dateTime.monthValue - 1].trimEnd('.')
                            token.text.length == 5 -> dateSymbols.months[dateTime.monthValue - 1].take(1)
                            else -> dateSymbols.months[dateTime.monthValue - 1]
                        }
                    }
                    Kind.DAY -> when (token.text.length) {
                        1 -> dateTime.dayOfMonth.toString()
                        2 -> "%02d".format(dateTime.dayOfMonth)
                        3 -> dateSymbols.shortWeekdays[dateTime.dayOfWeek.value % 7 + 1].trimEnd('.')
                        else -> dateSymbols.weekdays[dateTime.dayOfWeek.value % 7 + 1]
                    }
                    Kind.HOUR -> {
                        val h = if (hasAmPm) (dateTime.hour % 12).let { if (it == 0) 12 else it } else dateTime.hour
                        if (token.text.length >= 2) "%02d".format(h) else h.toString()
                    }
                    Kind.ELAPSED_HOURS -> elapsedHours.toString()
                    Kind.SECOND -> if (token.text.length >= 2) "%02d".format(dateTime.second) else dateTime.second.toString()
                    Kind.AMPM -> if (dateTime.hour < 12) token.text.substringBefore('/') else token.text.substringAfter('/')
                },
            )
        }
        return out.toString()
    }

    private fun serialToDateTime(serial: Double): LocalDateTime? {
        if (serial < 0 || serial > 2_958_465) return null // past year 9999
        var days = floor(serial).toLong()
        val seconds = ((serial - days) * 86_400).roundToLong().let { if (it >= 86_400) { days++; 0 } else it }
        val base = when {
            date1904 -> LocalDate.of(1904, 1, 1)
            days < 60 -> LocalDate.of(1899, 12, 31) // Excel treats 1900 as a leap year
            else -> LocalDate.of(1899, 12, 30)
        }
        return base.plusDays(days).atStartOfDay().plusSeconds(seconds)
    }

    private enum class Kind { LITERAL, YEAR, MONTH_OR_MINUTE, DAY, HOUR, ELAPSED_HOURS, SECOND, AMPM }
    private class Token(val kind: Kind, val text: String)

    private fun tokenize(section: String): List<Token> {
        val tokens = mutableListOf<Token>()
        var i = 0
        fun run(ch: Char): String {
            val start = i
            while (i < section.length && section[i].lowercaseChar() == ch) i++
            return section.substring(start, i)
        }
        while (i < section.length) {
            val c = section[i]
            val lower = c.lowercaseChar()
            when {
                c == '"' -> {
                    val end = section.indexOf('"', i + 1).let { if (it < 0) section.length else it }
                    tokens += Token(Kind.LITERAL, section.substring(i + 1, end))
                    i = end + 1
                }
                c == '\\' && i + 1 < section.length -> { tokens += Token(Kind.LITERAL, section[i + 1].toString()); i += 2 }
                c == '[' -> {
                    val end = section.indexOf(']', i).let { if (it < 0) section.length else it }
                    val inner = section.substring(i + 1, end).lowercase()
                    if (inner.isNotEmpty() && inner.all { it == 'h' }) tokens += Token(Kind.ELAPSED_HOURS, inner)
                    i = end + 1
                }
                section.regionMatches(i, "AM/PM", 0, 5, ignoreCase = true) -> {
                    tokens += Token(
                        Kind.AMPM,
                        if (locale.language == "es") "a.m./p.m."
                        else java.text.DateFormatSymbols.getInstance(locale).amPmStrings.joinToString("/"),
                    )
                    i += 5
                }
                section.regionMatches(i, "A/P", 0, 3, ignoreCase = true) -> {
                    tokens += Token(Kind.AMPM, "a/p")
                    i += 3
                }
                lower == 'y' || lower == 'e' -> tokens += Token(Kind.YEAR, run(lower))
                lower == 'm' -> tokens += Token(Kind.MONTH_OR_MINUTE, run('m'))
                lower == 'd' -> tokens += Token(Kind.DAY, run('d'))
                lower == 'h' -> tokens += Token(Kind.HOUR, run('h'))
                lower == 's' -> tokens += Token(Kind.SECOND, run('s'))
                c == '.' && i + 1 < section.length && section[i + 1] == '0' -> {
                    // fractional seconds are dropped
                    i++
                    while (i < section.length && section[i] == '0') i++
                }
                c == '_' || c == '*' -> i += 2
                else -> { tokens += Token(Kind.LITERAL, c.toString()); i++ }
            }
        }
        return tokens
    }

    /** "m" means minutes right after hours or right before seconds. */
    private fun isMinute(tokens: List<Token>, index: Int): Boolean {
        val before = tokens.subList(0, index).lastOrNull { it.kind != Kind.LITERAL }
        val after = tokens.subList(index + 1, tokens.size).firstOrNull { it.kind != Kind.LITERAL }
        return before?.kind == Kind.HOUR || before?.kind == Kind.ELAPSED_HOURS || after?.kind == Kind.SECOND
    }

    private fun isDateFormat(section: String): Boolean {
        var i = 0
        while (i < section.length) {
            val c = section[i]
            when {
                c == '"' -> i = section.indexOf('"', i + 1).let { if (it < 0) section.length else it }
                c == '\\' -> i++
                c == '[' -> {
                    val end = section.indexOf(']', i).let { if (it < 0) section.length else it }
                    val inner = section.substring(i + 1, end).lowercase()
                    if (inner.isNotEmpty() && inner.all { it == 'h' || it == 'm' || it == 's' }) return true
                    i = end
                }
                c.lowercaseChar() in "ydmhse" -> return true
            }
            i++
        }
        return false
    }

    companion object {
        private val CONDITION = Regex("""\[[<>=]""")
        private val COLOR_OR_LOCALE = Regex("""\[(?!h+\]|m+\]|s+\])[^\]]*\]""", RegexOption.IGNORE_CASE)
        private val CURRENCY = Regex("""\[\$([^\-\]]*)(-[^\]]*)?\]""")

        /** Excel's built-in formats (not written in the file). */
        val BUILT_IN: Map<Int, String> = mapOf(
            0 to "General", 1 to "0", 2 to "0.00", 3 to "#,##0", 4 to "#,##0.00",
            9 to "0%", 10 to "0.00%", 11 to "0.00E+00", 12 to "General", 13 to "General",
            14 to "dd/mm/yyyy", 15 to "d-mmm-yy", 16 to "d-mmm", 17 to "mmm-yy",
            18 to "h:mm AM/PM", 19 to "h:mm:ss AM/PM", 20 to "h:mm", 21 to "h:mm:ss", 22 to "dd/mm/yyyy h:mm",
            37 to "#,##0 ;(#,##0)", 38 to "#,##0 ;(#,##0)", 39 to "#,##0.00;(#,##0.00)", 40 to "#,##0.00;(#,##0.00)",
            45 to "mm:ss", 46 to "[h]:mm:ss", 47 to "mm:ss", 48 to "##0.0E+0", 49 to "@",
        )

        private fun splitSections(code: String): List<String> {
            val sections = mutableListOf<String>()
            val current = StringBuilder()
            var inQuote = false
            var i = 0
            while (i < code.length) {
                val c = code[i]
                when {
                    c == '"' -> { inQuote = !inQuote; current.append(c) }
                    c == '\\' && i + 1 < code.length -> { current.append(c).append(code[i + 1]); i++ }
                    c == ';' && !inQuote -> { sections += current.toString(); current.clear() }
                    else -> current.append(c)
                }
                i++
            }
            sections += current.toString()
            return sections
        }

        /** Drops colors ([Red]) and locale tags, keeps the currency symbol. */
        private fun cleanSection(section: String): String {
            val withCurrency = CURRENCY.replace(section) { m -> "\"" + m.groupValues[1] + "\"" }
            return COLOR_OR_LOCALE.replace(withCurrency, "")
        }
    }
}
