package dev.kumutuk.astra

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IconVisibilityTest {
    @Test
    fun iconInsideTheWindowIsAValidTarget() {
        assertTrue(
            isIconVisibleInWindow(
                left = 40f,
                top = 60f,
                right = 160f,
                bottom = 240f,
                windowWidthPx = 1080f,
                windowHeightPx = 2400f,
            ),
        )
    }

    @Test
    fun offScreenNeighbouringPageIconsAreNotTargets() {
        // A pager page composed to the left of the window.
        assertFalse(
            isIconVisibleInWindow(
                left = -160f,
                top = 60f,
                right = -40f,
                bottom = 240f,
                windowWidthPx = 1080f,
                windowHeightPx = 2400f,
            ),
        )
        // A pager page composed to the right of the window.
        assertFalse(
            isIconVisibleInWindow(
                left = 1120f,
                top = 60f,
                right = 1240f,
                bottom = 240f,
                windowWidthPx = 1080f,
                windowHeightPx = 2400f,
            ),
        )
    }

    @Test
    fun iconAboveOrBelowTheWindowIsNotATarget() {
        assertFalse(
            isIconVisibleInWindow(
                left = 40f,
                top = -240f,
                right = 160f,
                bottom = -60f,
                windowWidthPx = 1080f,
                windowHeightPx = 2400f,
            ),
        )
        assertFalse(
            isIconVisibleInWindow(
                left = 40f,
                top = 2460f,
                right = 160f,
                bottom = 2640f,
                windowWidthPx = 1080f,
                windowHeightPx = 2400f,
            ),
        )
    }

    @Test
    fun partiallyVisibleIconRemainsATarget() {
        assertTrue(
            isIconVisibleInWindow(
                left = -60f,
                top = 60f,
                right = 60f,
                bottom = 240f,
                windowWidthPx = 1080f,
                windowHeightPx = 2400f,
            ),
        )
        assertTrue(
            isIconVisibleInWindow(
                left = 1020f,
                top = 60f,
                right = 1140f,
                bottom = 240f,
                windowWidthPx = 1080f,
                windowHeightPx = 2400f,
            ),
        )
    }

    @Test
    fun unknownWindowSizeKeepsEveryCandidate() {
        assertTrue(
            isIconVisibleInWindow(
                left = -160f,
                top = -240f,
                right = -40f,
                bottom = -60f,
                windowWidthPx = 0f,
                windowHeightPx = 0f,
            ),
        )
    }
}
