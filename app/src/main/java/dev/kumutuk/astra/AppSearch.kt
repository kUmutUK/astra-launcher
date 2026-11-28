package dev.kumutuk.astra

/** Pure search predicate so matching behavior stays covered by local JVM tests. */
internal fun matchesAppQuery(label: String, packageName: String, rawQuery: String): Boolean {
    val query = rawQuery.trim()
    if (query.isEmpty()) return true
    return label.contains(query, ignoreCase = true) ||
        packageName.contains(query, ignoreCase = true)
}
