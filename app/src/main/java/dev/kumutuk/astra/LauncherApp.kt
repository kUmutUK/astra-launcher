package dev.kumutuk.astra

import android.content.ComponentName
import android.content.pm.LauncherActivityInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.UserHandle
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

data class LauncherApp(
    val label: String,
    val packageName: String,
    val componentName: ComponentName,
    val user: UserHandle,
    /** Pre-rendered off the main thread; see [asLauncherBitmap]. */
    val icon: ImageBitmap,
)

internal fun LauncherActivityInfo.toLauncherApp(): LauncherApp = LauncherApp(
    label = label.toString(),
    packageName = applicationInfo.packageName,
    componentName = componentName,
    user = user,
    icon = getIcon(0).asLauncherBitmap(),
)

/**
 * Keep Android's AdaptiveIconDrawable mask and effects intact. The launcher
 * applies one shared rounded-square crop in Compose after rasterization.
 */
private fun Drawable.asLauncherBitmap(): ImageBitmap {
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
    return bitmap.asImageBitmap()
}

private fun Drawable.drawAt(canvas: Canvas, start: Int, end: Int) {
    val previousBounds = Rect(bounds)
    setBounds(start, start, end, end)
    draw(canvas)
    bounds = previousBounds
}
