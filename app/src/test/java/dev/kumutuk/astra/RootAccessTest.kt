package dev.kumutuk.astra

import org.junit.Assert.assertFalse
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
}
