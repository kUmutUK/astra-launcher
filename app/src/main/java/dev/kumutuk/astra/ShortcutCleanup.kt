package dev.kumutuk.astra

/**
 * Drops shortcut keys ("package/class") whose package is no longer installed,
 * so invisible entries do not keep occupying dock or home-screen slots.
 */
internal fun retainInstalledKeys(
    keys: List<String>,
    isInstalled: (String) -> Boolean,
): List<String> = keys.filter { isInstalled(it.substringBefore('/')) }
