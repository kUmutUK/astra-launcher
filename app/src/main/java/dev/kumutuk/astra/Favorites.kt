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

/**
 * Puts [key] into dock [slot], the way a drag-and-drop onto that slot behaves.
 *
 * The dock stays compact (no gaps), so a slot past the last app appends.
 * An app already in the dock is moved to [slot]. A new app dropped on a full
 * dock replaces the app that currently occupies [slot].
 */
internal fun placeFavoriteKey(
    current: List<String>,
    key: String,
    slot: Int,
    maxFavorites: Int = MAX_FAVORITES,
): List<String> {
    require(key.isNotBlank()) { "Favorite key must not be blank" }
    require(maxFavorites > 0) { "maxFavorites must be positive" }

    val result = current.asSequence()
        .filter(String::isNotBlank)
        .distinct()
        .take(maxFavorites)
        .toMutableList()
    val existing = result.indexOf(key)
    if (existing >= 0) result.removeAt(existing)

    if (existing < 0 && result.size >= maxFavorites) {
        result[slot.coerceIn(0, result.lastIndex)] = key
    } else {
        result.add(slot.coerceIn(0, result.size), key)
    }
    return result
}
