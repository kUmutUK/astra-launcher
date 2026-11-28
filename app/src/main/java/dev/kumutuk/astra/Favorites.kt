package dev.kumutuk.astra

/** Maximum number of app shortcuts shown in the home dock. */
internal const val MAX_FAVORITES = 5

/** Keeps favorite order stable and limits the home dock to a compact five-item row. */
internal fun toggleFavoriteKey(
    current: List<String>,
    key: String,
    maxFavorites: Int = MAX_FAVORITES,
): FavoriteToggleResult {
    require(key.isNotBlank()) { "Favorite key must not be blank" }
    require(maxFavorites > 0) { "maxFavorites must be positive" }

    val normalized = current.distinct()
    return when {
        key in normalized -> FavoriteToggleResult(
            keys = normalized.filterNot { it == key },
            isPinned = false,
            limitReached = false,
        )
        normalized.size >= maxFavorites -> FavoriteToggleResult(
            keys = normalized,
            isPinned = false,
            limitReached = true,
        )
        else -> FavoriteToggleResult(
            keys = normalized + key,
            isPinned = true,
            limitReached = false,
        )
    }
}

internal data class FavoriteToggleResult(
    val keys: List<String>,
    val isPinned: Boolean,
    val limitReached: Boolean,
)

internal fun resolveFavoriteApps(
    apps: List<LauncherApp>,
    favoriteKeys: List<String>,
): List<LauncherApp> {
    val byKey = apps.associateBy { it.componentName.flattenToString() }
    return favoriteKeys.distinct().mapNotNull(byKey::get).take(MAX_FAVORITES)
}
