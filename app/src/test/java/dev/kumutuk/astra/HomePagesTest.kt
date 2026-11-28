package dev.kumutuk.astra

import org.junit.Assert.assertEquals
import org.junit.Test

class HomePagesTest {
    @Test
    fun splitsShortcutsIntoOrderedHomePages() {
        val keys = (1..19).map { "app-$it" }
        val pages = splitHomeShortcutKeys(keys)

        assertEquals(2, pages.size)
        assertEquals((1..16).map { "app-$it" }, pages[0])
        assertEquals(listOf("app-17", "app-18", "app-19"), pages[1])
    }

    @Test
    fun removesDuplicatesAndHonorsMaximumShortcutCount() {
        val keys = listOf("a", "a") + (1..60).map { "app-$it" }
        val pages = splitHomeShortcutKeys(keys)

        assertEquals(MAX_HOME_SHORTCUTS, pages.flatten().size)
        assertEquals(pages.flatten().distinct(), pages.flatten())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNonPositivePageSize() {
        splitHomeShortcutKeys(listOf("a"), pageSize = 0)
    }
}
