package dev.kumutuk.astra

import org.junit.Assert.assertEquals
import org.junit.Test

class ShortcutCleanupTest {
    @Test
    fun removesOnlyKeysOfUninstalledPackagesAndKeepsOrder() {
        val keys = listOf("a.app/.Main", "gone.app/.Main", "b.app/.Main")

        val result = retainInstalledKeys(keys) { it != "gone.app" }

        assertEquals(listOf("a.app/.Main", "b.app/.Main"), result)
    }
}
