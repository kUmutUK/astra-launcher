package dev.kumutuk.astra

import android.content.ComponentName
import android.graphics.RectF
import android.os.UserHandle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned

/** Tracks the desktop, folder and dock icons that are currently laid out. */
internal class LaunchIconRegistry {
    private class Entry(val app: LauncherApp) {
        var coordinates: LayoutCoordinates? = null
    }

    private val entries = LinkedHashSet<Any>()

    /**
     * Window bounds of a fully visible icon for the app, or null if none is on
     * screen. Icons on neighbouring pager pages stay composed but sit fully
     * outside the window; they are rejected so a gesture reply always targets
     * an icon the user can actually see.
     */
    fun visibleBounds(
        component: ComponentName,
        user: UserHandle,
        windowWidthPx: Float,
        windowHeightPx: Float,
    ): RectF? =
        entries.asSequence()
            .filterIsInstance<Entry>()
            .filter { it.app.componentName == component && it.app.user == user }
            .mapNotNull { entry ->
                val coordinates = entry.coordinates?.takeIf { it.isAttached }
                    ?: return@mapNotNull null
                val bounds = coordinates.boundsInWindow()
                // Neighbouring pager pages are composed but clipped off screen.
                if (bounds.width < coordinates.size.width * 0.9f || bounds.width <= 1f) {
                    null
                } else if (
                    !isIconVisibleInWindow(
                        left = bounds.left,
                        top = bounds.top,
                        right = bounds.right,
                        bottom = bounds.bottom,
                        windowWidthPx = windowWidthPx,
                        windowHeightPx = windowHeightPx,
                    )
                ) {
                    null
                } else {
                    RectF(bounds.left, bounds.top, bounds.right, bounds.bottom)
                }
            }
            .firstOrNull()

    @Composable
    fun track(app: LauncherApp): Modifier {
        val entry = remember(app) { Entry(app) }
        DisposableEffect(entry) {
            entries.add(entry)
            onDispose { entries.remove(entry) }
        }
        return Modifier.onGloballyPositioned { entry.coordinates = it }
    }
}

internal val LocalLaunchIconRegistry = staticCompositionLocalOf<LaunchIconRegistry?> { null }
