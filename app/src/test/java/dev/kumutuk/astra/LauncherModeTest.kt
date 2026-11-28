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
}
