package dev.kumutuk.astra

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RootAccessTest {
    @Test
    fun onlySuccessfulUidZeroOutputIsAccepted() {
        assertTrue(RootAccessProbe.isRootUid(exitCode = 0, output = "0"))
        assertTrue(RootAccessProbe.isRootUid(exitCode = 0, output = "0\n"))
    }

    @Test
    fun nonRootOrFailedCommandsAreRejected() {
        assertFalse(RootAccessProbe.isRootUid(exitCode = 0, output = "2000"))
        assertFalse(RootAccessProbe.isRootUid(exitCode = 1, output = "0"))
        assertFalse(RootAccessProbe.isRootUid(exitCode = 0, output = "uid=0(root)"))
        assertFalse(RootAccessProbe.isRootUid(exitCode = 0, output = ""))
    }

    @Test
    fun parsesAllThreeSystemAnimationScales() {
        val scales = RootAnimationController.parseScales(
            exitCode = 0,
            output = "0.5\n1.0\n1.5\n",
        )
        assertEquals(SystemAnimationScales(0.5f, 1f, 1.5f), scales)
    }

    @Test
    fun unsetGlobalSettingsUseAndroidDefaultScale() {
        val scales = RootAnimationController.parseScales(
            exitCode = 0,
            output = "null\nnull\nnull\n",
        )
        assertEquals(SystemAnimationScales.defaults(), scales)
    }

    @Test
    fun failedOrMalformedScaleOutputIsRejected() {
        assertNull(RootAnimationController.parseScales(exitCode = 1, output = "1\n1\n1"))
        assertNull(RootAnimationController.parseScales(exitCode = 0, output = "1\n1"))
        assertNull(RootAnimationController.parseScales(exitCode = 0, output = "1\nNaN\n1"))
        assertNull(RootAnimationController.parseScales(exitCode = 0, output = "1\n-1\n1"))
        assertNull(RootAnimationController.parseScales(exitCode = 0, output = "1\n1\n11"))
    }

    @Test
    fun onlyFiniteValuesFromZeroToTenAreAccepted() {
        assertTrue(RootAnimationController.isValidScale(0f))
        assertTrue(RootAnimationController.isValidScale(0.5f))
        assertTrue(RootAnimationController.isValidScale(1f))
        assertTrue(RootAnimationController.isValidScale(10f))
        assertFalse(RootAnimationController.isValidScale(-0.01f))
        assertFalse(RootAnimationController.isValidScale(10.01f))
        assertFalse(RootAnimationController.isValidScale(Float.NaN))
        assertFalse(RootAnimationController.isValidScale(Float.POSITIVE_INFINITY))
    }

    @Test
    fun applyCommandUsesOnlyTheThreeWhitelistedGlobalKeys() {
        val command = RootAnimationController.buildApplyCommand(
            SystemAnimationScales(window = 0f, transition = 0.5f, animator = 2f),
        )
        assertNotNull(command)
        assertTrue(command!!.contains("settings put global window_animation_scale 0.00"))
        assertTrue(command.contains("settings put global transition_animation_scale 0.50"))
        assertTrue(command.contains("settings put global animator_duration_scale 2.00"))
        assertFalse(command.contains("setprop"))
        assertFalse(command.contains("input "))
    }

    @Test
    fun invalidValuesCannotProduceAWriteCommand() {
        assertNull(
            RootAnimationController.buildApplyCommand(
                SystemAnimationScales(window = 1f, transition = 10.1f, animator = 1f),
            ),
        )
    }
}
