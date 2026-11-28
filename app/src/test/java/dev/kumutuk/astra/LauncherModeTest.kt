package dev.kumutuk.astra

import org.junit.Assert.assertEquals
import org.junit.Test

class LauncherModeTest {
    @Test
    fun missingPreferenceDefaultsToStandardMode() {
        assertEquals(LauncherMode.STANDARD, LauncherMode.fromStorage(null))
    }

    @Test
    fun unknownPreferenceSafelyDefaultsToStandardMode() {
        assertEquals(LauncherMode.STANDARD, LauncherMode.fromStorage("legacy-value"))
    }

    @Test
    fun persistedModeValuesRestoreBothModes() {
        assertEquals(LauncherMode.STANDARD, LauncherMode.fromStorage("standard"))
        assertEquals(LauncherMode.DRAWER, LauncherMode.fromStorage("drawer"))
    }

    @Test
    fun modeStorageValuesAreStable() {
        assertEquals("standard", LauncherMode.STANDARD.storageValue)
        assertEquals("drawer", LauncherMode.DRAWER.storageValue)
    }

    @Test
    fun standardModeShowsEveryLaunchableAppWithoutTheOldShortcutLimit() {
        val allApps = (1..64).map { "app-$it" }

        assertEquals(
            allApps,
            selectDesktopAppKeys(
                mode = LauncherMode.STANDARD,
                allAppKeys = allApps,
                pinnedKeys = listOf("app-2"),
                folderKeys = emptyList(),
            ),
        )
    }

    @Test
    fun drawerModeShowsOnlyPinnedAppsOnTheDesktop() {
        assertEquals(
            listOf("app-b", "app-a"),
            selectDesktopAppKeys(
                mode = LauncherMode.DRAWER,
                allAppKeys = listOf("app-a", "app-b", "app-c"),
                pinnedKeys = listOf("app-b", "app-a"),
                folderKeys = emptyList(),
            ),
        )
    }

    @Test
    fun appsInsideLargeFoldersAreNotDuplicatedAsDesktopTiles() {
        assertEquals(
            listOf("app-a", "app-c"),
            selectDesktopAppKeys(
                mode = LauncherMode.STANDARD,
                allAppKeys = listOf("app-a", "app-b", "app-c"),
                pinnedKeys = emptyList(),
                folderKeys = listOf("app-b"),
            ),
        )
    }

    @Test
    fun desktopSelectionDropsBlankAndDuplicateKeys() {
        assertEquals(
            listOf("app-a", "app-b"),
            selectDesktopAppKeys(
                mode = LauncherMode.STANDARD,
                allAppKeys = listOf("app-a", "", "app-a", "app-b"),
                pinnedKeys = emptyList(),
                folderKeys = emptyList(),
            ),
        )
    }
}
