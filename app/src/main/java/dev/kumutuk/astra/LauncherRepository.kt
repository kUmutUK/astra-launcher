package dev.kumutuk.astra

import android.content.ComponentName
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.os.Process
import android.os.UserHandle
import androidx.compose.ui.graphics.ImageBitmap
import java.text.Collator
import java.util.Locale

/**
 * Reads launchable activities while reusing unchanged rasterized icons.
 * Labels are deliberately read on every refresh so locale/resource changes
 * are reflected even when the underlying package icon has not changed.
 */
class LauncherRepository(
    private val launcherApps: LauncherApps,
    private val ownPackageName: String,
) {
    private data class IconKey(
        val packageName: String,
        val componentName: ComponentName,
        val user: UserHandle,
    )

    private data class CachedIcon(
        val lastUpdateTime: Long,
        val bitmap: ImageBitmap,
    )

    private val iconCache = mutableMapOf<IconKey, CachedIcon>()

    /** Invalidate only the changed package; unrelated app icons remain reusable. */
    fun invalidatePackage(packageName: String) {
        synchronized(iconCache) {
            iconCache.keys.removeAll { it.packageName == packageName }
        }
    }

    fun loadLaunchableApps(): List<LauncherApp> {
        val activities = launcherApps.getActivityList(null, Process.myUserHandle())
        val activeKeys = HashSet<IconKey>(activities.size)
        val result = ArrayList<LauncherApp>(activities.size)

        for (activityInfo in activities) {
            val packageName = activityInfo.applicationInfo.packageName
            if (packageName == ownPackageName) continue

            val key = IconKey(
                packageName = packageName,
                componentName = activityInfo.componentName,
                user = activityInfo.user,
            )
            activeKeys += key
            result += activityInfo.toLauncherApp(cachedIcon(activityInfo, key))
        }

        // Forget cache entries for apps that are no longer launchable.
        synchronized(iconCache) {
            iconCache.keys.retainAll(activeKeys)
        }

        return result.sortedWith(
            compareBy(Collator.getInstance(Locale("tr", "TR"))) { it.label },
        )
    }

    private fun cachedIcon(
        activityInfo: LauncherActivityInfo,
        key: IconKey,
    ): ImageBitmap {
        val lastUpdateTime = activityInfo.applicationInfo.lastUpdateTime
        return synchronized(iconCache) {
            val cached = iconCache[key]
            if (cached?.lastUpdateTime == lastUpdateTime) {
                cached.bitmap
            } else {
                activityInfo.getIcon(0).asLauncherBitmap().also { bitmap ->
                    iconCache[key] = CachedIcon(lastUpdateTime, bitmap)
                }
            }
        }
    }
}
