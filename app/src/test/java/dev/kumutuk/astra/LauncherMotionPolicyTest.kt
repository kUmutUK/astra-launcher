package dev.kumutuk.astra

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherMotionPolicyTest {
    @Test
    fun userNavigationKeepsDrawerMotion() {
        assertTrue(
            shouldAnimateLauncherMotion(LauncherTransitionOrigin.USER_INTERACTION),
        )
    }

    @Test
    fun appLaunchDoesNotCompeteWithSystemWindowTransition() {
        assertFalse(
            shouldAnimateLauncherMotion(LauncherTransitionOrigin.APP_LAUNCH_HANDOFF),
        )
    }

    @Test
    fun homeRestoreDoesNotCompeteWithQuickstepTransition() {
        assertFalse(
            shouldAnimateLauncherMotion(LauncherTransitionOrigin.SYSTEM_HOME_HANDOFF),
        )
    }
}
