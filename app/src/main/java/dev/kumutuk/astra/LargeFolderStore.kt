package dev.kumutuk.astra

import android.content.Context

/** App-private persistence for the ordered contents of the large folders. */
internal class LargeFolderStore(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun loadKeys(): List<String> = preferences.getString(KEY_FOLDER_APPS, null)
        ?.split(ENTRY_SEPARATOR)
        ?.filter(String::isNotBlank)
        ?.distinct()
        ?.take(MAX_FOLDER_APPS)
        .orEmpty()

    fun toggle(key: String): PinnedAppsToggleResult {
        val result = togglePinnedAppKey(loadKeys(), key, MAX_FOLDER_APPS)
        if (!result.limitReached) save(result.keys)
        return result
    }

    /** Returns the saved keys after forgetting uninstalled apps. */
    fun prune(isInstalled: (String) -> Boolean): List<String> {
        val current = loadKeys()
        val retained = retainInstalledKeys(current, isInstalled)
        if (retained != current) save(retained)
        return retained
    }

    private fun save(keys: List<String>) {
        preferences.edit()
            .putString(KEY_FOLDER_APPS, keys.joinToString(ENTRY_SEPARATOR))
            .apply()
    }

    private companion object {
        const val PREFERENCES_NAME = "astra_launcher_preferences"
        const val KEY_FOLDER_APPS = "large_folder_components"
        const val ENTRY_SEPARATOR = "\n"
    }
}
