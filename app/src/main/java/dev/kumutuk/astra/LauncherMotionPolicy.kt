package dev.kumutuk.astra

/** Identifies whether a surface change belongs to the user or the system. */
internal enum class LauncherTransitionOrigin {
    USER_INTERACTION,
    APP_LAUNCH_HANDOFF,
    SYSTEM_HOME_HANDOFF,
}

/**
 * Compose drawer motion is reserved for user navigation.
 * App launch and HOME/Recents transitions are owned by Android/ColorOS.
 */
internal fun shouldAnimateLauncherMotion(origin: LauncherTransitionOrigin): Boolean =
    origin == LauncherTransitionOrigin.USER_INTERACTION
