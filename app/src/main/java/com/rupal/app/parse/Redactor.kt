package com.rupal.app.parse

/**
 * Masks long digit runs (account numbers, phone numbers, references) in text before it leaves
 * the app in an export. Amounts written after Rs/INR/₹ or with paise are kept so parsers can be tuned.
 * Names can't be detected reliably, so the person exporting still reviews the file.
 */
object Redactor {

    private val LONG_DIGITS = Regex("(?<![0-9.])[0-9]{6,}(?![0-9])")
    private val CURRENCY_BEFORE = Regex("(?:Rs\\.?|INR|₹)\\s*$", RegexOption.IGNORE_CASE)

    fun redact(text: String): String = LONG_DIGITS.replace(text) { match ->
        val before = text.substring(maxOf(0, match.range.first - 5), match.range.first)
        val after = text.substring(match.range.last + 1).take(3)
        val isAmount = CURRENCY_BEFORE.containsMatchIn(before) || after.matches(Regex("^\\.[0-9]{2}.*"))
        if (isAmount) match.value else mask(match.value)
    }

    fun mask(digits: String): String {
        val keep = if (digits.length >= 10) 4 else 2
        return "X".repeat(digits.length - keep) + digits.takeLast(keep)
    }
}
