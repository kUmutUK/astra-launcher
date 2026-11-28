package dev.kumutuk.astra

import java.text.Normalizer
import java.util.Locale

/** Pure search predicate so matching behavior stays covered by local JVM tests. */
internal fun matchesAppQuery(label: String, packageName: String, rawQuery: String): Boolean {
    val query = foldForSearch(rawQuery.trim())
    if (query.isEmpty()) return true
    return foldForSearch(label).contains(query) ||
        foldForSearch(packageName).contains(query)
}

/**
 * Case-folds Turkish dotted/dotless I and removes Unicode combining marks.
 * NFD normalization also makes composed and decomposed text behave identically.
 */
internal fun foldForSearch(text: String): String {
    val lowercase = text
        .replace('İ', 'i')
        .lowercase(Locale.ROOT)
        .replace('ı', 'i')
    val normalized = Normalizer.normalize(lowercase, Normalizer.Form.NFD)

    return buildString(normalized.length) {
        for (character in normalized) {
            when (Character.getType(character)) {
                Character.NON_SPACING_MARK.toInt(),
                Character.COMBINING_SPACING_MARK.toInt(),
                Character.ENCLOSING_MARK.toInt() -> Unit
                else -> append(character)
            }
        }
    }
}
