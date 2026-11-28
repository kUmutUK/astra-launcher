package dev.kumutuk.astra

/**
 * Drops shortcut keys ("package/class") whose exact launcher component is no
 * longer exposed by LauncherApps. A package can remain installed while one
 * of its launcher activities is removed or disabled.
 */
internal fun retainLaunchableKeys(
    keys: List<String>,
    isLaunchableComponent: (String) -> Boolean,
): List<String> = keys.filter { key ->
    key.isNotBlank() && isLaunchableComponent(key)
}
