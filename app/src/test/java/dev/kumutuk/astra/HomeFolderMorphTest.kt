package dev.kumutuk.astra

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeFolderMorphTest {
    @Test
    fun expandedPanelStartsExactlyOverItsSourceTile() {
        val origin = calculateHomeFolderMorphOrigin(
            sourceLeft = 20f,
            sourceTop = 120f,
            sourceWidth = 84f,
            sourceHeight = 92f,
            targetLeft = 18f,
            targetTop = 210f,
            targetWidth = 360f,
            targetHeight = 460f,
        )

        val mappedLeft = 18f + origin.translationX + 360f / 2f -
            (360f * origin.scaleX) / 2f
        val mappedTop = 210f + origin.translationY + 460f / 2f -
            (460f * origin.scaleY) / 2f

        assertEquals(20f, mappedLeft, 0.0001f)
        assertEquals(120f, mappedTop, 0.0001f)
        assertEquals(84f / 360f, origin.scaleX, 0.0001f)
        assertEquals(92f / 460f, origin.scaleY, 0.0001f)
    }

    @Test
    fun tinySourceGeometryIsBounded() {
        val origin = calculateHomeFolderMorphOrigin(
            sourceLeft = 0f,
            sourceTop = 0f,
            sourceWidth = 0f,
            sourceHeight = 0f,
            targetLeft = 0f,
            targetTop = 0f,
            targetWidth = 400f,
            targetHeight = 600f,
        )

        assertEquals(0.08f, origin.scaleX, 0f)
        assertEquals(0.08f, origin.scaleY, 0f)
    }
}
