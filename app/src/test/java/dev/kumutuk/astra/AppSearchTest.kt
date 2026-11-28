package dev.kumutuk.astra

import java.text.Normalizer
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
    fun searchMatchesComposedAndDecomposedUnicode() {
        val decomposedLabel = Normalizer.normalize("Müzik", Normalizer.Form.NFD)
        val decomposedQuery = Normalizer.normalize("ÇAĞRI", Normalizer.Form.NFD)

        assertTrue(matchesAppQuery("Müzik", "com.example.player", decomposedLabel))
        assertTrue(matchesAppQuery(decomposedLabel, "com.example.player", "muzik"))
        assertTrue(matchesAppQuery("Çağrı", "com.example.dialer", decomposedQuery))
    }

    @Test
    fun unrelatedQueryDoesNotMatch() {
        assertFalse(matchesAppQuery("Kamera", "com.hihonor.camera", "takvim"))
    }
}
