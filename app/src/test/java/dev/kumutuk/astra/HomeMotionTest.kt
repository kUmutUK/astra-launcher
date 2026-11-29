package dev.kumutuk.astra

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeMotionTest {
    @Test
    fun restingHomeIsNotScaled() {
        assertEquals(1f, homeContentScale(1f), 0f)
    }

    @Test
    fun coveredHomeRecedes() {
        assertEquals(HOME_RECEDED_SCALE, homeContentScale(0f), 0.0001f)
    }

    @Test
    fun overshootNeverEnlargesTheHome() {
        assertEquals(1f, homeContentScale(1.4f), 0f)
        assertEquals(HOME_RECEDED_SCALE, homeContentScale(-0.4f), 0.0001f)
    }
}
