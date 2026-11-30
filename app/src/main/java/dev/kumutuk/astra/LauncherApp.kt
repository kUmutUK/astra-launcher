package dev.kumutuk.astra

import android.content.ComponentName
import android.content.pm.LauncherActivityInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.UserHandle
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

@Immutable
data class LauncherApp(
    val label: String,
    val packageName: String,
    val componentName: ComponentName,
    val user: UserHandle,
    /** Pre-rendered off the main thread; see [asLauncherBitmap]. */
    val icon: ImageBitmap,
) {
    /** Stable persisted launcher key, calculated once when the app is loaded. */
    val componentKey: String = componentName.flattenToString()

    /**
     * Stable lazy-list key, including the Android user profile. The '#'
     * separator cannot appear inside a flattened component name, so two
     * different profiles can never collide into one key by concatenation.
     */
    val listKey: String = "$componentKey#${user.hashCode()}"
}

internal fun LauncherActivityInfo.toLauncherApp(icon: ImageBitmap): LauncherApp = LauncherApp(
    label = label.toString(),
    packageName = applicationInfo.packageName,
    componentName = componentName,
    user = user,
    icon = icon,
)

/**
 * Keep Android's AdaptiveIconDrawable mask and effects intact. The launcher
 * applies one shared rounded-square crop in Compose after rasterization.
 */
internal fun Drawable.asLauncherBitmap(): ImageBitmap {
    val sizePx = 192
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    if (this is AdaptiveIconDrawable) {
        drawAt(canvas, 0, sizePx)
    } else {
        canvas.drawColor(android.graphics.Color.rgb(27, 32, 43))
        val inset = sizePx / 10
        drawAt(canvas, inset, sizePx - inset)
    }
    bitmap.prepareToDraw()
    return bitmap.asImageBitmap()
}

private fun Drawable.drawAt(canvas: Canvas, start: Int, end: Int) {
    val previousBounds = Rect(bounds)
    setBounds(start, start, end, end)
    draw(canvas)
    bounds = previousBounds
}
