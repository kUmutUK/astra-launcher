package dev.kumutuk.astra

import java.text.Normalizer
import java.util.Locale

/** Search predicate; Android builds use the Rust core, JVM tests use the parity path. */
internal fun matchesAppQuery(label: String, packageName: String, rawQuery: String): Boolean {
    NativeCore.matchesAppQuery(label, packageName, rawQuery)?.let { return it }

    val query = foldForSearchKotlin(rawQuery.trim())
    if (query.isEmpty()) return true
    return foldForSearchKotlin(label).contains(query) ||
        foldForSearchKotlin(packageName).contains(query)
}

/**
 * Case-folds Turkish dotted/dotless I and removes Unicode combining marks.
 * NFD normalization also makes composed and decomposed text behave identically.
 */
internal fun foldForSearch(text: String): String =
    NativeCore.foldForSearch(text) ?: foldForSearchKotlin(text)

private fun foldForSearchKotlin(text: String): String {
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
