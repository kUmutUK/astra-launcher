package dev.kumutuk.astra

/** Maximum number of shortcuts shown in the home-screen grid. */
internal const val MAX_HOME_SHORTCUTS = 48
internal const val HOME_PAGE_CAPACITY = 16

/**
 * Keeps a stable, bounded home-screen shortcut order.
 * A shortcut is independent from the five-item favorites dock.
 */
internal fun splitHomeShortcutKeys(
    keys: List<String>,
    pageSize: Int = HOME_PAGE_CAPACITY,
): List<List<String>> {
    require(pageSize > 0) { "pageSize must be positive" }
    return keys.asSequence()
        .filter(String::isNotBlank)
        .distinct()
        .take(MAX_HOME_SHORTCUTS)
        .toList()
        .chunked(pageSize)
}

internal fun togglePinnedAppKey(
    current: List<String>,
    key: String,
    maxShortcuts: Int = MAX_HOME_SHORTCUTS,
): PinnedAppsToggleResult {
    require(key.isNotBlank()) { "Pinned app key must not be blank" }
    require(maxShortcuts > 0) { "maxShortcuts must be positive" }

    val normalized = current.distinct()
    return when {
        key in normalized -> PinnedAppsToggleResult(
            keys = normalized.filterNot { it == key },
            isPinned = false,
            limitReached = false,
        )
        normalized.size >= maxShortcuts -> PinnedAppsToggleResult(
            keys = normalized,
            isPinned = false,
            limitReached = true,
        )
        else -> PinnedAppsToggleResult(
            keys = normalized + key,
            isPinned = true,
            limitReached = false,
        )
    }
}

internal data class PinnedAppsToggleResult(
    val keys: List<String>,
    val isPinned: Boolean,
    val limitReached: Boolean,
)

internal fun resolvePinnedApps(
    apps: List<LauncherApp>,
    pinnedKeys: List<String>,
): List<LauncherApp> {
    val byKey = apps.associateBy { it.componentName.flattenToString() }
    return pinnedKeys.distinct().mapNotNull(byKey::get).take(MAX_HOME_SHORTCUTS)
}
