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

    @Test
    fun widgetPageUsesTwelveAppsAndLaterPagesUseSixteen() {
        val pages = splitHomePages((1..30).toList(), firstPageSize = HOME_WIDGET_PAGE_CAPACITY)

        assertEquals((1..12).toList(), pages[0])
        assertEquals((13..28).toList(), pages[1])
        assertEquals(listOf(29, 30), pages[2])
    }

    @Test
    fun widgetPageWithFoldersKeepsOnlyFourLooseApps() {
        val pages = splitHomePages((1..22).toList(), firstPageSize = HOME_WIDGET_FOLDER_PAGE_CAPACITY)

        assertEquals((1..4).toList(), pages[0])
        assertEquals((5..20).toList(), pages[1])
        assertEquals(listOf(21, 22), pages[2])
    }

    @Test
    fun userCreatedFolderRowLeavesTheClockPageWithOneLooseAppSlot() {
        val pages = splitHomePages(
            (1..19).toList(),
            firstPageSize = HOME_WIDGET_USER_FOLDER_PAGE_CAPACITY,
        )

        assertEquals(listOf(1), pages[0])
        assertEquals((2..17).toList(), pages[1])
        assertEquals(listOf(18, 19), pages[2])
    }

    @Test
    fun splitHomePagesKeepsEveryEntryAndHandlesEmptyInput() {
        val items = (1..MAX_HOME_SHORTCUTS).toList()
        val pages = splitHomePages(items, firstPageSize = HOME_WIDGET_PAGE_CAPACITY)

        assertEquals(items, pages.flatten())
        assertEquals(
            emptyList<Int>(),
            splitHomePages(emptyList<String>(), firstPageSize = HOME_WIDGET_PAGE_CAPACITY).flatten(),
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNonPositivePageSize() {
        splitHomeShortcutKeys(listOf("a"), pageSize = 0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNonPositiveWidgetPageSize() {
        splitHomePages(listOf("a"), firstPageSize = 0)
    }
}
