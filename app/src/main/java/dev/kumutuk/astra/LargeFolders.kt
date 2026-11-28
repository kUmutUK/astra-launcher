package dev.kumutuk.astra

/** A large folder shows a 3 x 3 grid whose icons launch directly. */
internal const val LARGE_FOLDER_CAPACITY = 9
internal const val MAX_LARGE_FOLDERS = 2
internal const val MAX_FOLDER_APPS = LARGE_FOLDER_CAPACITY * MAX_LARGE_FOLDERS

/** Folders fill in order; removing an entry shifts later entries forward. */
internal fun <T> splitIntoLargeFolders(entries: List<T>): List<List<T>> =
    entries.take(MAX_FOLDER_APPS).chunked(LARGE_FOLDER_CAPACITY)
