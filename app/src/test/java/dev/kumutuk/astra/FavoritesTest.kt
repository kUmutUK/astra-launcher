package dev.kumutuk.astra

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FavoritesTest {
    @Test
    fun addsFavoriteToEndOfDock() {
        val result = toggleFavoriteKey(listOf("camera", "messages"), "browser")

        assertEquals(listOf("camera", "messages", "browser"), result.keys)
        assertTrue(result.isPinned)
        assertFalse(result.limitReached)
    }

    @Test
    fun togglingExistingFavoriteRemovesIt() {
        val result = toggleFavoriteKey(listOf("camera", "messages"), "camera")

        assertEquals(listOf("messages"), result.keys)
        assertFalse(result.isPinned)
        assertFalse(result.limitReached)
    }

    @Test
    fun preventsMoreThanFiveFavoritesWithoutChangingOrder() {
        val current = listOf("a", "b", "c", "d", "e")
        val result = toggleFavoriteKey(current, "f")

        assertEquals(current, result.keys)
        assertFalse(result.isPinned)
        assertTrue(result.limitReached)
    }

    @Test
    fun removesDuplicateKeysBeforeAppending() {
        val result = toggleFavoriteKey(listOf("camera", "camera", "messages"), "browser")

        assertEquals(listOf("camera", "messages", "browser"), result.keys)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsBlankFavoriteKey() {
        toggleFavoriteKey(emptyList(), "  ")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNonPositiveLimit() {
        toggleFavoriteKey(emptyList(), "camera", maxFavorites = 0)
    }

    @Test
    fun movesFavoriteOnePositionLeftAndRight() {
        val current = listOf("camera", "messages", "browser")

        assertEquals(
            listOf("messages", "camera", "browser"),
            moveFavoriteKey(current, "messages", -1),
        )
        assertEquals(
            listOf("camera", "browser", "messages"),
            moveFavoriteKey(current, "messages", 1),
        )
    }

    @Test
    fun movingFirstOrLastFavoritePastTheEdgeKeepsOrder() {
        val current = listOf("camera", "messages", "browser")

        assertEquals(current, moveFavoriteKey(current, "camera", -1))
        assertEquals(current, moveFavoriteKey(current, "browser", 1))
    }

    @Test
    fun movingMissingFavoriteDoesNotChangeTheDock() {
        val current = listOf("camera", "messages")

        assertEquals(current, moveFavoriteKey(current, "calendar", 1))
    }

    @Test
    fun movingFavoriteNormalizesDuplicateAndBlankKeys() {
        assertEquals(
            listOf("messages", "camera", "browser"),
            moveFavoriteKey(listOf("camera", "", "messages", "camera", "browser"), "camera", 1),
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsFavoriteMoveLargerThanOneSlot() {
        moveFavoriteKey(listOf("camera", "messages"), "camera", 2)
    }
}