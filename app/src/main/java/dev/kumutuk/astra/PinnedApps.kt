package dev.kumutuk.astra

/** Maximum number of shortcuts shown in the home-screen grid. */
internal const val MAX_HOME_SHORTCUTS = 48
internal const val HOME_PAGE_CAPACITY = 16
// Keep the clock/date page static while leaving room for its cards and dock.
internal const val HOME_WIDGET_PAGE_CAPACITY = 12
internal const val HOME_WIDGET_FOLDER_PAGE_CAPACITY = 4

/** Gives the widget page a smaller fixed app budget; later pages use the normal capacity. */
internal fun <T> splitHomePages(
    items: List<T>,
    firstPageSize: Int,
    pageSize: Int = HOME_PAGE_CAPACITY,
): List<List<T>> {
    require(firstPageSize > 0) { "firstPageSize must be positive" }
    require(pageSize > 0) { "pageSize must be positive" }
    if (items.isEmpty()) return emptyList()

    return buildList {
        add(items.take(firstPageSize))
        addAll(items.drop(firstPageSize).chunked(pageSize))
    }
}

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

    NativeCore.toggleKeys(current, key, maxShortcuts)?.let { nativeKeys ->
        val normalized = current.distinct()
        return PinnedAppsToggleResult(
            keys = nativeKeys,
            isPinned = key in nativeKeys,
            limitReached = key !in normalized &&
                nativeKeys == normalized &&
                normalized.size >= maxShortcuts,
        )
    }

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
    val byKey = apps.associateBy { it.componentKey }
    return pinnedKeys.distinct().mapNotNull(byKey::get).take(MAX_HOME_SHORTCUTS)
}
