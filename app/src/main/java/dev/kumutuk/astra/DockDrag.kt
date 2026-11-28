package dev.kumutuk.astra

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import kotlin.math.absoluteValue

/**
 * Shared state for the system-launcher style "lift an icon and drop it on the
 * dock" gesture. Desktop tiles and dock slots feed it window coordinates; the
 * home screen draws the floating icon and highlights the hovered slot.
 *
 * Dropping a desktop app on a dock slot places it there, dropping a dock app on
 * another slot reorders the dock, and dropping a dock app anywhere else removes it.
 */
@Stable
internal class DockDragController(
    private val onPlace: (LauncherApp, Int) -> Unit,
    private val onRemove: (LauncherApp) -> Unit,
) {
    /** The app being dragged, or null when nothing is lifted. */
    var app by mutableStateOf<LauncherApp?>(null)
        private set

    /** Dock index the drag started from, or -1 when it started on the desktop. */
    var sourceDockIndex by mutableIntStateOf(-1)
        private set

    /** Finger position in window coordinates. */
    var pointer by mutableStateOf(Offset.Zero)
        private set

    /** Dock slot under the finger, or -1 when the finger is not over the dock. */
    var hoverSlot by mutableIntStateOf(-1)
        private set

    // Layout bounds are written from onGloballyPositioned and only read while dragging,
    // so they do not need to be snapshot state.
    var dockBounds: Rect? = null
    val slotBounds = HashMap<Int, Rect>()

    fun start(app: LauncherApp, dockIndex: Int, position: Offset) {
        this.app = app
        sourceDockIndex = dockIndex
        move(position)
    }

    fun move(position: Offset) {
        pointer = position
        hoverSlot = slotAt(position)
    }

    /** Applies the drop and clears the drag state. */
    fun drop() {
        val dragged = app ?: return
        val slot = hoverSlot
        val fromDock = sourceDockIndex >= 0
        cancel()
        when {
            slot >= 0 -> onPlace(dragged, slot)
            fromDock -> onRemove(dragged)
        }
    }

    fun cancel() {
        app = null
        sourceDockIndex = -1
        hoverSlot = -1
    }

    private fun slotAt(position: Offset): Int {
        val dock = dockBounds ?: return -1
        if (!dock.inflate(DOCK_HIT_SLOP_PX).contains(position)) return -1
        return slotBounds.entries
            .minByOrNull { (it.value.center.x - position.x).absoluteValue }
            ?.key ?: -1
    }

    private companion object {
        const val DOCK_HIT_SLOP_PX = 24f
    }
}
