package dev.kumutuk.astra

import android.content.Context

/** Persists the user's preferred launcher surface in app-private preferences. */
internal class LauncherModeStore(context: Context) {
    private val preferences = context.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )

    fun load(): LauncherMode =
        LauncherMode.fromStorage(preferences.getString(KEY_LAUNCHER_MODE, null))

    fun save(mode: LauncherMode): LauncherMode {
        preferences.edit()
            .putString(KEY_LAUNCHER_MODE, mode.storageValue)
            .apply()
        return mode
    }

    private companion object {
        const val PREFERENCES_NAME = "astra_launcher_preferences"
        const val KEY_LAUNCHER_MODE = "launcher_mode"
    }
}
