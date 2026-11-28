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

    @Test
    fun placeInsertsNewAppAtDroppedSlot() {
        assertEquals(listOf("a", "x", "b"), placeFavoriteKey(listOf("a", "b"), "x", 1))
    }

    @Test
    fun placeOnEmptySlotAppendsWithoutLeavingGaps() {
        assertEquals(listOf("a", "x"), placeFavoriteKey(listOf("a"), "x", 4))
        assertEquals(listOf("x"), placeFavoriteKey(emptyList(), "x", 3))
    }

    @Test
    fun placeMovesExistingFavoriteToDroppedSlot() {
        assertEquals(listOf("c", "a", "b"), placeFavoriteKey(listOf("a", "b", "c"), "c", 0))
        assertEquals(listOf("b", "c", "a"), placeFavoriteKey(listOf("a", "b", "c"), "a", 2))
    }

    @Test
    fun placeOnFullDockReplacesAppInThatSlot() {
        val full = listOf("a", "b", "c", "d", "e")
        assertEquals(listOf("a", "b", "x", "d", "e"), placeFavoriteKey(full, "x", 2))
    }

    @Test
    fun placeReordersWithinFullDockWithoutDroppingApps() {
        val full = listOf("a", "b", "c", "d", "e")
        assertEquals(listOf("e", "a", "b", "c", "d"), placeFavoriteKey(full, "e", 0))
    }

    @Test(expected = IllegalArgumentException::class)
    fun placeRejectsBlankKey() {
        placeFavoriteKey(emptyList(), " ", 0)
    }
}
