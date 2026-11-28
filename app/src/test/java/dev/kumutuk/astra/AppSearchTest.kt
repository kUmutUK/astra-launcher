package dev.kumutuk.astra

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSearchTest {
    @Test
    fun blankQueryMatchesEveryApp() {
        assertTrue(matchesAppQuery("Ayarlar", "com.android.settings", "   "))
    }

    @Test
    fun labelSearchIgnoresCase() {
        assertTrue(matchesAppQuery("YouTube", "com.google.android.youtube", "you"))
    }

    @Test
    fun packageNameCanBeSearched() {
        assertTrue(matchesAppQuery("Ayarlar", "com.android.settings", "android.settings"))
    }

    @Test
    fun searchIgnoresTurkishDiacritics() {
        assertTrue(matchesAppQuery("Müzik", "com.example.player", "muzik"))
        assertTrue(matchesAppQuery("Çağrı", "com.example.dialer", "cagri"))
    }

    @Test
    fun dottedAndDotlessIMatchEachOther() {
        assertTrue(matchesAppQuery("İletiler", "com.example.sms", "ile"))
        assertTrue(matchesAppQuery("Instagram", "com.example.photos", "ıns"))
    }

    @Test
    fun unrelatedQueryDoesNotMatch() {
        assertFalse(matchesAppQuery("Kamera", "com.hihonor.camera", "takvim"))
    }
}
