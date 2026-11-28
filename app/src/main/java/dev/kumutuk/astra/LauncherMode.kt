package dev.kumutuk.astra

/** Selects the surface shown when Android opens Astra as the HOME app. */
enum class LauncherMode(val storageValue: String) {
    STANDARD("standard"),
    DRAWER("drawer");

    companion object {
        fun fromStorage(rawValue: String?): LauncherMode =
            values().firstOrNull { it.storageValue == rawValue } ?: STANDARD
    }
}

/**
 * Chooses desktop entries for the selected layout.
 *
 * Standard puts every launchable app on the desktop. Apps explicitly placed
 * in a large folder are represented by that folder instead of a duplicate tile.
 * Drawer keeps only user-pinned desktop shortcuts; the full app list remains
 * available from the swipe-up drawer.
 */
internal fun selectDesktopAppKeys(
    mode: LauncherMode,
    allAppKeys: List<String>,
    pinnedKeys: List<String>,
    folderKeys: List<String>,
): List<String> {
    NativeCore.selectDesktopAppKeys(
        mode.storageValue,
        allAppKeys,
        pinnedKeys,
        folderKeys,
    )?.let { return it }

    val source = when (mode) {
        LauncherMode.STANDARD -> allAppKeys
        LauncherMode.DRAWER -> pinnedKeys
    }
    val keysInFolders = folderKeys.filter(String::isNotBlank).toHashSet()
    return source.asSequence()
        .filter(String::isNotBlank)
        .distinct()
        .filterNot(keysInFolders::contains)
        .toList()
}
