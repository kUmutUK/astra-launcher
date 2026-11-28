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

    private companion object {
        const val PREFERENCES_NAME = "astra_launcher_preferences"
        const val KEY_FAVORITES = "favorite_components"
        const val ENTRY_SEPARATOR = "\n"
    }
}
