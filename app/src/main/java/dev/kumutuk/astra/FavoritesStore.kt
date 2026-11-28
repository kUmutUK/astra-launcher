package dev.kumutuk.astra

import android.content.Context

/** Small, dependency-free persistent store for the user's ordered home dock. */
internal class FavoritesStore(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun loadKeys(): List<String> = preferences.getString(KEY_FAVORITES, null)
        ?.split(ENTRY_SEPARATOR)
        ?.filter(String::isNotBlank)
        ?.distinct()
        ?.take(MAX_FAVORITES)
        .orEmpty()

    fun toggle(key: String): FavoriteToggleResult {
        val result = toggleFavoriteKey(loadKeys(), key)
        if (!result.limitReached) {
            preferences.edit()
                .putString(KEY_FAVORITES, result.keys.joinToString(ENTRY_SEPARATOR))
                .apply()
        }
        return result
    }

    /** Moves a favorite one slot and persists the resulting dock order. */
    fun move(key: String, offset: Int): List<String> {
        val reordered = moveFavoriteKey(loadKeys(), key, offset)
        preferences.edit()
            .putString(KEY_FAVORITES, reordered.joinToString(ENTRY_SEPARATOR))
            .apply()
        return reordered
    }

    /** Drops [key] into dock [slot] (drag and drop) and persists the resulting order. */
    fun place(key: String, slot: Int): List<String> {
        val placed = placeFavoriteKey(loadKeys(), key, slot)
        preferences.edit()
            .putString(KEY_FAVORITES, placed.joinToString(ENTRY_SEPARATOR))
            .apply()
        return placed
    }

    /** Returns the saved keys after forgetting uninstalled apps. */
    fun prune(isLaunchableComponent: (String) -> Boolean): List<String> {
        val current = loadKeys()
        val retained = retainLaunchableKeys(current, isLaunchableComponent)
        if (retained != current) {
            preferences.edit()
                .putString(KEY_FAVORITES, retained.joinToString(ENTRY_SEPARATOR))
                .apply()
        }
        return retained
    }

    private companion object {
        const val PREFERENCES_NAME = "astra_launcher_preferences"
        const val KEY_FAVORITES = "favorite_components"
        const val ENTRY_SEPARATOR = "\n"
    }
}
