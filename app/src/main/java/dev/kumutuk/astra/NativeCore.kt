package dev.kumutuk.astra

/**
 * JNI boundary for app-owned launcher rules.
 *
 * Compose rendering and Android framework calls remain on the Android side.
 * Native calls are made only for discrete operations, never on animation frames.
 */
internal object NativeCore {
    val isAvailable: Boolean = try {
        System.loadLibrary("astra_core")
        true
    } catch (_: LinkageError) {
        // Host-side JVM tests do not load Android JNI libraries; their Kotlin
        // compatibility path keeps those tests executable without an emulator.
        false
    }

    private external fun nativeFoldForSearch(value: String): String
    private external fun nativeMatchesAppQuery(
        label: String,
        packageName: String,
        query: String,
    ): Boolean

    private external fun nativeToggleKeys(
        current: String,
        key: String,
        maxItems: Int,
    ): String

    private external fun nativeMoveFavoriteKey(
        current: String,
        key: String,
        offset: Int,
        maxItems: Int,
    ): String

    private external fun nativeSelectDesktopAppKeys(
        mode: String,
        allKeys: String,
        pinnedKeys: String,
        folderKeys: String,
    ): String

    private external fun nativeNormalizeFolderName(index: Int, rawName: String): String
    private external fun nativeDefaultFolderName(index: Int): String
    private external fun nativeGreetingForHour(hour: Int): String

    fun foldForSearch(value: String): String? =
        callNative { nativeFoldForSearch(value) }

    fun matchesAppQuery(label: String, packageName: String, query: String): Boolean? =
        callNative { nativeMatchesAppQuery(label, packageName, query) }

    fun toggleKeys(current: List<String>, key: String, maxItems: Int): List<String>? =
        callNative {
            decodeKeys(nativeToggleKeys(encodeKeys(current), key, maxItems))
        }

    fun moveFavoriteKey(
        current: List<String>,
        key: String,
        offset: Int,
        maxItems: Int,
    ): List<String>? = callNative {
        decodeKeys(nativeMoveFavoriteKey(encodeKeys(current), key, offset, maxItems))
    }

    fun selectDesktopAppKeys(
        mode: String,
        allKeys: List<String>,
        pinnedKeys: List<String>,
        folderKeys: List<String>,
    ): List<String>? = callNative {
        decodeKeys(
            nativeSelectDesktopAppKeys(
                mode,
                encodeKeys(allKeys),
                encodeKeys(pinnedKeys),
                encodeKeys(folderKeys),
            ),
        )
    }

    fun normalizeFolderName(index: Int, rawName: String): String? =
        callNative { nativeNormalizeFolderName(index, rawName) }

    fun defaultFolderName(index: Int): String? =
        callNative { nativeDefaultFolderName(index) }

    fun greetingForHour(hour: Int): String? =
        callNative { nativeGreetingForHour(hour) }

    private inline fun <T> callNative(block: () -> T): T? {
        if (!isAvailable) return null
        return try {
            block()
        } catch (_: LinkageError) {
            null
        }
    }

    private fun encodeKeys(keys: List<String>): String = keys.joinToString("\n")

    private fun decodeKeys(value: String): List<String> =
        if (value.isEmpty()) emptyList() else value.split('\n')
}
