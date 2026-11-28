package dev.kumutuk.astra

/** A large folder shows a 3 x 3 grid whose icons launch directly. */
internal const val LARGE_FOLDER_CAPACITY = 9
internal const val MAX_LARGE_FOLDERS = 2
internal const val MAX_FOLDER_APPS = LARGE_FOLDER_CAPACITY * MAX_LARGE_FOLDERS
internal const val MAX_LARGE_FOLDER_NAME_CODE_POINTS = 18

/** Folders fill in order; removing an entry shifts later entries forward. */
internal fun <T> splitIntoLargeFolders(entries: List<T>): List<List<T>> =
    entries.take(MAX_FOLDER_APPS).chunked(LARGE_FOLDER_CAPACITY)

internal fun defaultLargeFolderName(index: Int): String {
    require(index in 0 until MAX_LARGE_FOLDERS) { "Folder index is out of range" }
    return NativeCore.defaultFolderName(index) ?: "Klasör ${index + 1}"
}

/** Collapse whitespace and cap names by Unicode code point, not UTF-16 unit. */
internal fun normalizeLargeFolderName(index: Int, rawName: String): String {
    require(index in 0 until MAX_LARGE_FOLDERS) { "Folder index is out of range" }
    NativeCore.normalizeFolderName(index, rawName)?.let { return it }

    val collapsed = rawName.trim().replace(Regex("\\s+"), " ")
    val points = collapsed.codePoints()
        .limit(MAX_LARGE_FOLDER_NAME_CODE_POINTS.toLong())
        .toArray()
    val normalized = String(points, 0, points.size)
    return normalized.ifBlank { defaultLargeFolderName(index) }
}
