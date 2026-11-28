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

    NativeCore.toggleKeys(current, key, maxFavorites)?.let { nativeKeys ->
        val normalized = current.distinct()
        return FavoriteToggleResult(
            keys = nativeKeys,
            isPinned = key in nativeKeys,
            limitReached = key !in normalized &&
                nativeKeys == normalized &&
                normalized.size >= maxFavorites,
        )
    }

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
    val byKey = apps.associateBy { it.componentKey }
    return favoriteKeys.distinct().mapNotNull(byKey::get).take(MAX_FAVORITES)
}

/**
 * Moves a favorite one slot without changing the relative order of other apps.
 * The caller clamps the offset to one step so the dock remains predictable.
 */
internal fun moveFavoriteKey(
    current: List<String>,
    key: String,
    offset: Int,
    maxFavorites: Int = MAX_FAVORITES,
): List<String> {
    require(offset in -1..1) { "Favorite offset must be -1, 0 or 1" }
    require(maxFavorites > 0) { "maxFavorites must be positive" }

    NativeCore.moveFavoriteKey(current, key, offset, maxFavorites)?.let { return it }

    val normalized = current.asSequence()
        .filter(String::isNotBlank)
        .distinct()
        .take(maxFavorites)
        .toMutableList()
    val from = normalized.indexOf(key)
    if (from < 0 || offset == 0) return normalized

    val target = (from + offset).coerceIn(0, normalized.lastIndex)
    if (target == from) return normalized
    val moved = normalized.removeAt(from)
    normalized.add(target, moved)
    return normalized
}
