package dev.kumutuk.astra

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LargeFoldersTest {
    @Test
    fun fillsFoldersInOrder() {
        val folders = splitIntoLargeFolders((1..11).toList())

        assertEquals(listOf((1..9).toList(), listOf(10, 11)), folders)
    }

    @Test
    fun ignoresEntriesBeyondTheLastFolder() {
        val folders = splitIntoLargeFolders((1..30).toList())

        assertEquals(MAX_LARGE_FOLDERS, folders.size)
        assertEquals(MAX_FOLDER_APPS, folders.flatten().size)
    }

    @Test
    fun largeFolderTileKeysAreStableAndIndexed() {
        assertEquals("large-folder:0", largeFolderItemKey(0))
        assertEquals("large-folder:1", largeFolderItemKey(1))
    }

    @Test
    fun emptyListCreatesNoFolder() {
        assertTrue(splitIntoLargeFolders(emptyList<Int>()).isEmpty())
    }

    @Test
    fun defaultNamesAreDistinctAndIndexed() {
        assertEquals("Klasör 1", defaultLargeFolderName(0))
        assertEquals("Klasör 2", defaultLargeFolderName(1))
    }

    @Test
    fun folderNameCollapsesWhitespaceAndTrimsEdges() {
        assertEquals("Sosyal Ağlar", normalizeLargeFolderName(0, "  Sosyal\n   Ağlar  "))
    }

    @Test
    fun folderNameLimitCountsUnicodeCodePointsWithoutSplittingEmoji() {
        val name = "🚀".repeat(MAX_LARGE_FOLDER_NAME_CODE_POINTS + 2)
        val normalized = normalizeLargeFolderName(0, name)

        assertEquals(
            MAX_LARGE_FOLDER_NAME_CODE_POINTS,
            normalized.codePointCount(0, normalized.length),
        )
    }

    @Test
    fun blankFolderNameRestoresItsDefaultName() {
        assertEquals("Klasör 2", normalizeLargeFolderName(1, "   "))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnknownFolderIndex() {
        defaultLargeFolderName(MAX_LARGE_FOLDERS)
    }
}
