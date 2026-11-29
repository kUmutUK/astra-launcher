package dev.kumutuk.astra

import android.content.Context
import android.content.pm.PackageManager

/**
 * Reports whether this installation has the platform permission used by
 * Launcher3 when registering its HOME remote transition.
 *
 * This is a capability probe only. It does not register a Shell transition;
 * ordinary third-party installs are not eligible for this privileged access.
 */
internal object QuickstepTransitionCapability {
    const val CONTROL_REMOTE_APP_TRANSITION_ANIMATIONS =
        "android.permission.CONTROL_REMOTE_APP_TRANSITION_ANIMATIONS"

    fun hasControlPermission(context: Context): Boolean =
        context.checkSelfPermission(CONTROL_REMOTE_APP_TRANSITION_ANIMATIONS) ==
            PackageManager.PERMISSION_GRANTED

    fun permissionStatus(context: Context): QuickstepTransitionPermissionStatus =
        quickstepTransitionPermissionStatus(hasControlPermission(context))
}

internal enum class QuickstepTransitionPermissionStatus(val logValue: String) {
    GRANTED("granted"),
    DENIED("denied"),
}

internal fun quickstepTransitionPermissionStatus(
    isGranted: Boolean,
): QuickstepTransitionPermissionStatus =
    if (isGranted) {
        QuickstepTransitionPermissionStatus.GRANTED
    } else {
        QuickstepTransitionPermissionStatus.DENIED
    }
