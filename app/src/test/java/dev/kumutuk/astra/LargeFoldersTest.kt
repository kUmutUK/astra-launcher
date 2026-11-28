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
    fun emptyListCreatesNoFolder() {
        assertTrue(splitIntoLargeFolders(emptyList<Int>()).isEmpty())
    }
}
