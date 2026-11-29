package dev.kumutuk.astra

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeFoldersTest {
    @Test
    fun movingItemsKeepsOtherEntriesStable() {
        assertEquals(
            listOf("a", "c", "b", "d"),
            moveHomeItem(listOf("a", "b", "c", "d"), "b", "c", after = true),
        )
    }

    @Test
    fun droppingAnAppOnAnotherCreatesARealFolderAtTheEarlierPosition() {
        val current = HomeLayoutSnapshot(
            orderKeys = listOf("a", "b", "c", "d"),
            folders = emptyList(),
        )

        val next = createHomeFolderFromDrop(current, "d", "b", "home-1")

        assertEquals(listOf("a", "folder:home-1", "c"), next.orderKeys)
        assertEquals(listOf("b", "d"), next.folders.single().appKeys)
        assertEquals("Klasör 1", next.folders.single().name)
    }

    @Test
    fun droppingOntoAnExistingFolderAddsTheAppInsteadOfCreatingAnotherFolder() {
        val current = HomeLayoutSnapshot(
            orderKeys = listOf("folder:home-1", "c"),
            folders = listOf(HomeFolder("home-1", "Sosyal", listOf("a", "b"))),
        )

        val next = createHomeFolderFromDrop(current, "c", "a", "home-2")

        assertEquals(listOf("folder:home-1"), next.orderKeys)
        assertEquals(listOf("a", "b", "c"), next.folders.single().appKeys)
    }

    @Test
    fun droppingAnAppOnAFolderTileAddsItToThatFolder() {
        val current = HomeLayoutSnapshot(
            orderKeys = listOf("a", "folder:home-1"),
            folders = listOf(HomeFolder("home-1", "Araçlar", listOf("b", "c"))),
        )

        val next = addAppToHomeFolder(current, "a", "home-1")

        assertEquals(listOf("folder:home-1"), next.orderKeys)
        assertEquals(listOf("b", "c", "a"), next.folders.single().appKeys)
    }

    @Test
    fun removingAnAppFromAThreeItemFolderKeepsFolderAndRestoresTheApp() {
        val current = HomeLayoutSnapshot(
            orderKeys = listOf("folder:home-1", "z"),
            folders = listOf(HomeFolder("home-1", "Sosyal", listOf("a", "b", "c"))),
        )

        val next = removeAppFromHomeFolder(current, "b", "home-1")

        assertEquals(listOf("folder:home-1", "b", "z"), next.orderKeys)
        assertEquals(listOf("a", "c"), next.folders.single().appKeys)
    }

    @Test
    fun removingAnAppFromATwoItemFolderDissolvesItAndRestoresBothApps() {
        val current = HomeLayoutSnapshot(
            orderKeys = listOf("x", "folder:home-1", "z"),
            folders = listOf(HomeFolder("home-1", "Sosyal", listOf("a", "b"))),
        )

        val next = removeAppFromHomeFolder(current, "a", "home-1")

        assertEquals(listOf("x", "a", "b", "z"), next.orderKeys)
        assertTrue(next.folders.isEmpty())
    }

    @Test
    fun reconcileRemovesUnavailableAppsAndKeepsOnlyValidFolders() {
        val current = HomeLayoutSnapshot(
            orderKeys = listOf("gone", "folder:home-1", "b"),
            folders = listOf(HomeFolder("home-1", "Sosyal", listOf("a", "b", "removed"))),
        )

        val next = reconcileHomeLayout(current, listOf("a", "b", "c"))

        assertEquals(listOf("folder:home-1", "c"), next.orderKeys)
        assertEquals(listOf("a", "b"), next.folders.single().appKeys)
    }

    @Test
    fun movingAnAppOutOfATwoAppFolderKeepsTheOtherMemberOnTheDesktop() {
        val current = HomeLayoutSnapshot(
            orderKeys = listOf("folder:source", "x", "target"),
            folders = listOf(HomeFolder("source", "Old", listOf("source-app", "remaining-app"))),
        )

        val next = createHomeFolderFromDrop(current, "source-app", "target", "new")

        assertEquals(listOf("folder:new", "remaining-app", "x"), next.orderKeys)
        assertEquals(listOf("target", "source-app"), next.folders.single().appKeys)
    }

    @Test
    fun movingAnAppOutOfATwoAppFolderIntoAnotherFolderKeepsItsFormerSibling() {
        val current = HomeLayoutSnapshot(
            orderKeys = listOf("folder:source", "folder:target"),
            folders = listOf(
                HomeFolder("source", "Source", listOf("a", "b")),
                HomeFolder("target", "Target", listOf("c", "d")),
            ),
        )

        val next = addAppToHomeFolder(current, "a", "target")

        assertEquals(listOf("b", "folder:target"), next.orderKeys)
        assertEquals(listOf("c", "d", "a"), next.folders.single().appKeys)
    }

    @Test
    fun folderNameIsTrimmedAndCappedWithoutSplittingEmoji() {
        val normalized = normalizeHomeFolderName(1, "  🚀  Sosyal   Ağlar  ")

        assertTrue(normalized.startsWith("🚀 Sosyal Ağlar"))
        assertNotEquals("", normalized)
        assertTrue(normalized.codePointCount(0, normalized.length) <= MAX_HOME_FOLDER_NAME_CODE_POINTS)
    }
}
