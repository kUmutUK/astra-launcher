package dev.kumutuk.astra

import android.content.pm.LauncherApps
import android.os.Process
import java.text.Collator
import java.util.Locale

class LauncherRepository(
    private val launcherApps: LauncherApps,
    private val ownPackageName: String,
) {
    fun loadLaunchableApps(): List<LauncherApp> = launcherApps
        .getActivityList(null, Process.myUserHandle())
        .asSequence()
        .filterNot { it.applicationInfo.packageName == ownPackageName }
        .map { it.toLauncherApp() }
        .sortedWith(compareBy(Collator.getInstance(Locale("tr", "TR"))) { it.label })
        .toList()
}
