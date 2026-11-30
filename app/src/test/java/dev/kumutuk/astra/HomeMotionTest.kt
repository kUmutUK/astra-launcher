package dev.kumutuk.astra

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
    fun waveEndsWithEveryRowAtRest() {
        for (order in 0..8) {
            assertEquals(1f, waveItemProgress(1f, order), 0.0001f)
            assertEquals(0f, waveItemProgress(0f, order), 0f)
        }
        assertEquals(1f, waveItemScale(1f), 0.0001f)
    }

    @Test
    fun lowerRowsFollowUpperRows() {
        assertTrue(waveItemProgress(0.4f, 0) > waveItemProgress(0.4f, 3))
    }

    @Test
    fun overshootNeverEnlargesTheHome() {
        assertEquals(1f, homeContentScale(1.4f), 0f)
        assertEquals(HOME_RECEDED_SCALE, homeContentScale(-0.4f), 0.0001f)
    }

    @Test
    fun coveredHomeFadesAndReturnsToFullOpacity() {
        assertEquals(HOME_RECEDED_ALPHA, homeContentAlpha(0f), 0.0001f)
        assertEquals(1f, homeContentAlpha(1f), 0f)
        assertEquals(1f, homeContentAlpha(1.4f), 0f)
    }

    @Test
    fun staggeredEntranceFollowsOneStepPerLeadingItem() {
        assertEquals(0L, entranceDelayMillis(0))
        assertEquals(ENTRANCE_STAGGER_STEP_MS, entranceDelayMillis(1))
        assertEquals(
            ENTRANCE_STAGGER_STEP_MS * 2,
            entranceDelayMillis(2),
        )
    }

    @Test
    fun staggeredEntranceNeverMakesTheTailWait() {
        assertEquals(
            entranceDelayMillis(ENTRANCE_STAGGER_ITEMS),
            entranceDelayMillis(ENTRANCE_STAGGER_ITEMS + 1),
        )
        assertEquals(
            entranceDelayMillis(ENTRANCE_STAGGER_ITEMS),
            entranceDelayMillis(500),
        )
        assertTrue(entranceDelayMillis(ENTRANCE_STAGGER_ITEMS) <= 300L)
    }

    @Test
    fun staggeredEntranceRejectsNegativeIndexes() {
        assertEquals(0L, entranceDelayMillis(-3))
    }
}
