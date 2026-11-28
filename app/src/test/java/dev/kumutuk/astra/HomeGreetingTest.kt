package dev.kumutuk.astra

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeGreetingTest {
    @Test
    fun morningHoursUseMorningGreeting() {
        assertEquals("GÜNAYDIN", greetingForHour(5))
        assertEquals("GÜNAYDIN", greetingForHour(11))
    }

    @Test
    fun daytimeHoursUseDayGreeting() {
        assertEquals("İYİ GÜNLER", greetingForHour(12))
        assertEquals("İYİ GÜNLER", greetingForHour(17))
    }

    @Test
    fun eveningAndNightHoursUseEveningGreeting() {
        assertEquals("İYİ AKŞAMLAR", greetingForHour(18))
        assertEquals("İYİ AKŞAMLAR", greetingForHour(23))
        assertEquals("İYİ AKŞAMLAR", greetingForHour(0))
    }

    @Test(expected = IllegalArgumentException::class)
    fun invalidHourIsRejected() {
        greetingForHour(24)
    }
}
