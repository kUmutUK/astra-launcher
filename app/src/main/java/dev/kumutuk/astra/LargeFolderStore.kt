package dev.kumutuk.astra

import android.content.Context

/** App-private persistence for the ordered contents and names of large folders. */
internal class LargeFolderStore(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun loadKeys(): List<String> = preferences.getString(KEY_FOLDER_APPS, null)
        ?.split(ENTRY_SEPARATOR)
        ?.filter(String::isNotBlank)
        ?.distinct()
        ?.take(MAX_FOLDER_APPS)
        .orEmpty()

    fun loadNames(): List<String> = (0 until MAX_LARGE_FOLDERS).map { index ->
        preferences.getString(folderNameKey(index), null)
            ?.let { normalizeLargeFolderName(index, it) }
            ?: defaultLargeFolderName(index)
    }

    fun rename(index: Int, rawName: String): List<String> {
        val normalized = normalizeLargeFolderName(index, rawName)
        preferences.edit()
            .putString(folderNameKey(index), normalized)
            .apply()
        return loadNames()
    }

    fun toggle(key: String): PinnedAppsToggleResult {
        val result = togglePinnedAppKey(loadKeys(), key, MAX_FOLDER_APPS)
        if (!result.limitReached) save(result.keys)
        return result
    }

    /** Returns saved keys whose exact launcher component is still available. */
    fun prune(isLaunchableComponent: (String) -> Boolean): List<String> {
        val current = loadKeys()
        val retained = retainLaunchableKeys(current, isLaunchableComponent)
        if (retained != current) save(retained)
        return retained
    }

    private fun save(keys: List<String>) {
        preferences.edit()
            .putString(KEY_FOLDER_APPS, keys.joinToString(ENTRY_SEPARATOR))
            .apply()
    }

    private fun folderNameKey(index: Int): String {
        require(index in 0 until MAX_LARGE_FOLDERS) { "Folder index is out of range" }
        return "$KEY_FOLDER_NAME_PREFIX$index"
    }

    private companion object {
        const val PREFERENCES_NAME = "astra_launcher_preferences"
        const val KEY_FOLDER_APPS = "large_folder_components"
        const val KEY_FOLDER_NAME_PREFIX = "large_folder_name_"
        const val ENTRY_SEPARATOR = "\n"
    }
}
