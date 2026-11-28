package dev.kumutuk.astra

import android.content.Context

/** App-private persistence for ordered home-screen shortcuts. */
internal class PinnedAppsStore(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun loadKeys(): List<String> = preferences.getString(KEY_PINNED_APPS, null)
        ?.split(ENTRY_SEPARATOR)
        ?.filter(String::isNotBlank)
        ?.distinct()
        ?.take(MAX_HOME_SHORTCUTS)
        .orEmpty()

    fun toggle(key: String): PinnedAppsToggleResult {
        val result = togglePinnedAppKey(loadKeys(), key)
        if (!result.limitReached) {
            preferences.edit()
                .putString(KEY_PINNED_APPS, result.keys.joinToString(ENTRY_SEPARATOR))
                .apply()
        }
        return result
    }

    /** Returns the saved keys after forgetting uninstalled apps. */
    fun prune(isLaunchableComponent: (String) -> Boolean): List<String> {
        val current = loadKeys()
        val retained = retainLaunchableKeys(current, isLaunchableComponent)
        if (retained != current) {
            preferences.edit()
                .putString(KEY_PINNED_APPS, retained.joinToString(ENTRY_SEPARATOR))
                .apply()
        }
        return retained
    }

    private companion object {
        const val PREFERENCES_NAME = "astra_launcher_preferences"
        const val KEY_PINNED_APPS = "home_pinned_components"
        const val ENTRY_SEPARATOR = "\n"
    }
}
