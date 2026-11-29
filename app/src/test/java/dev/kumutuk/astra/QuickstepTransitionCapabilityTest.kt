package dev.kumutuk.astra

import org.junit.Assert.assertEquals
import org.junit.Test

class QuickstepTransitionCapabilityTest {
    @Test
    fun grantedSystemPermissionIsReportedAsGranted() {
        assertEquals(
            QuickstepTransitionPermissionStatus.GRANTED,
            quickstepTransitionPermissionStatus(true),
        )
        assertEquals("granted", quickstepTransitionPermissionStatus(true).logValue)
    }

    @Test
    fun missingSystemPermissionIsReportedAsDenied() {
        assertEquals(
            QuickstepTransitionPermissionStatus.DENIED,
            quickstepTransitionPermissionStatus(false),
        )
        assertEquals("denied", quickstepTransitionPermissionStatus(false).logValue)
    }
}
