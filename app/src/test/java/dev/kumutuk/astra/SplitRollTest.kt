package dev.kumutuk.astra

import org.junit.Assert.assertEquals
import org.junit.Test

class SplitRollTest {
    @Test
    fun settledPagesAreNotSplit() {
        assertEquals(0f, splitFold(0f), 0f)
        assertEquals(0f, splitFold(1f), 0f)
    }

    @Test
    fun splitPeaksHalfwayThroughTheSwipe() {
        assertEquals(MAX_SPLIT_FOLD, splitFold(0.5f), 0.0001f)
    }

    @Test
    fun splitIsSymmetricAroundTheMidpoint() {
        assertEquals(splitFold(0.25f), splitFold(0.75f), 0.0001f)
    }
}
