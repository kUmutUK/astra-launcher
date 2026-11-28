package dev.kumutuk.astra

import android.content.ComponentName
import android.content.pm.LauncherActivityInfo
import android.graphics.drawable.Drawable
import android.os.UserHandle

data class LauncherApp(
    val label: String,
    val packageName: String,
    val componentName: ComponentName,
    val user: UserHandle,
    val icon: Drawable,
)

internal fun LauncherActivityInfo.toLauncherApp(): LauncherApp = LauncherApp(
    label = label.toString(),
    packageName = applicationInfo.packageName,
    componentName = componentName,
    user = user,
    icon = getIcon(0),
)
