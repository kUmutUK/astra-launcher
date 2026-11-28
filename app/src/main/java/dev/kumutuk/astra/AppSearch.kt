package dev.kumutuk.astra

import java.util.Locale

/** Pure search predicate so matching behavior stays covered by local JVM tests. */
internal fun matchesAppQuery(label: String, packageName: String, rawQuery: String): Boolean {
    val query = foldForSearch(rawQuery.trim())
    if (query.isEmpty()) return true
    return foldForSearch(label).contains(query) ||
        foldForSearch(packageName).contains(query)
}

/**
 * Lower-cases text and drops Turkish diacritics, so "muzik" finds "Müzik" and
 * dotted and dotless I are treated as the same letter.
 */
internal fun foldForSearch(text: String): String = text
    .replace('İ', 'i')
    .lowercase(Locale.ROOT)
    .map { char ->
        when (char) {
            'ı' -> 'i'
            'ç' -> 'c'
            'ğ' -> 'g'
            'ö' -> 'o'
            'ş' -> 's'
            'ü' -> 'u'
            else -> char
        }
    }
    .joinToString("")
