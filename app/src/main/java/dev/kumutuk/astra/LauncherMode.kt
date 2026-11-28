package dev.kumutuk.astra

/** Selects the surface shown when Android opens Astra as the HOME app. */
internal enum class LauncherMode(val storageValue: String) {
    STANDARD("standard"),
    DRAWER("drawer");

    companion object {
        fun fromStorage(rawValue: String?): LauncherMode =
            values().firstOrNull { it.storageValue == rawValue } ?: STANDARD
    }
}
