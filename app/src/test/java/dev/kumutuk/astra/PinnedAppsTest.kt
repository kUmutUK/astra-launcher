package dev.kumutuk.astra

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PinnedAppsTest {
    @Test
    fun addsShortcutToEndOfHomeGrid() {
        val result = togglePinnedAppKey(listOf("camera", "browser"), "messages")

        assertEquals(listOf("camera", "browser", "messages"), result.keys)
        assertTrue(result.isPinned)
        assertFalse(result.limitReached)
    }

    @Test
    fun togglingExistingShortcutRemovesIt() {
        val result = togglePinnedAppKey(listOf("camera", "browser"), "camera")

        assertEquals(listOf("browser"), result.keys)
        assertFalse(result.isPinned)
        assertFalse(result.limitReached)
    }

    @Test
    fun preventsMoreThanTwelveShortcutsWithoutChangingOrder() {
        val current = (1..MAX_HOME_SHORTCUTS).map(Int::toString)
        val result = togglePinnedAppKey(current, "thirteenth")

        assertEquals(current, result.keys)
        assertFalse(result.isPinned)
        assertTrue(result.limitReached)
    }

    @Test
    fun removesDuplicateKeysBeforeAppending() {
        val result = togglePinnedAppKey(listOf("camera", "camera", "browser"), "messages")

        assertEquals(listOf("camera", "browser", "messages"), result.keys)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsBlankShortcutKey() {
        togglePinnedAppKey(emptyList(), "  ")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNonPositiveLimit() {
        togglePinnedAppKey(emptyList(), "camera", maxShortcuts = 0)
    }
}
