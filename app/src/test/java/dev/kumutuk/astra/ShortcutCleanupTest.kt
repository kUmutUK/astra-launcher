package dev.kumutuk.astra

import org.junit.Assert.assertEquals
import org.junit.Test

class ShortcutCleanupTest {
    @Test
    fun removesUnavailableLauncherComponentsAndKeepsOrder() {
        val keys = listOf("a.app/.Main", "gone.app/.Main", "b.app/.Main")
        val available = setOf("a.app/.Main", "b.app/.Main")

        val result = retainLaunchableKeys(keys, available::contains)

        assertEquals(listOf("a.app/.Main", "b.app/.Main"), result)
    }

    @Test
    fun removesStaleActivityEvenWhenAnotherActivityInPackageRemains() {
        val keys = listOf("mail.app/.OldEntry", "mail.app/.Main", "browser.app/.Main")
        val available = setOf("mail.app/.Main", "browser.app/.Main")

        val result = retainLaunchableKeys(keys, available::contains)

        assertEquals(listOf("mail.app/.Main", "browser.app/.Main"), result)
    }

    @Test
    fun dropsBlankOrMalformedStoredKeysWhenNotLaunchable() {
        val keys = listOf("", " ", "not-a-component", "valid.app/.Main")
        val available = setOf("valid.app/.Main")

        assertEquals(
            listOf("valid.app/.Main"),
            retainLaunchableKeys(keys, available::contains),
        )
    }
}
