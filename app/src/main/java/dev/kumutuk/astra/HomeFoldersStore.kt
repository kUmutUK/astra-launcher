package dev.kumutuk.astra

import android.content.Context
import android.util.Base64
import java.nio.charset.StandardCharsets

/** Persists home-screen ordering and user-created folders independently of large folders. */
internal class HomeFoldersStore(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun load(): HomeLayoutSnapshot {
        val order = preferences.getString(KEY_ORDER, null)
            ?.lineSequence()
            ?.filter(String::isNotBlank)
            ?.mapNotNull(::decode)
            ?.toList()
            .orEmpty()
        val folders = preferences.getString(KEY_FOLDERS, null)
            ?.lineSequence()
            ?.filter(String::isNotBlank)
            ?.mapNotNull(::decodeFolder)
            ?.toList()
            .orEmpty()
        return HomeLayoutSnapshot(order, folders)
    }

    fun reconcile(availableAppKeys: List<String>): HomeLayoutSnapshot =
        reconcileHomeLayout(load(), availableAppKeys).also(::save)

    fun move(sourceKey: String, targetKey: String, after: Boolean): HomeLayoutSnapshot =
        load().let { current ->
            current.copy(orderKeys = moveHomeItem(current.orderKeys, sourceKey, targetKey, after))
        }.also(::save)

    fun createFolder(sourceAppKey: String, targetAppKey: String): HomeLayoutSnapshot {
        val nextId = preferences.getLong(KEY_NEXT_FOLDER_ID, 1L).coerceAtLeast(1L)
        preferences.edit().putLong(KEY_NEXT_FOLDER_ID, nextId + 1L).apply()
        return createHomeFolderFromDrop(
            current = load(),
            sourceAppKey = sourceAppKey,
            targetAppKey = targetAppKey,
            folderId = "home-$nextId",
        ).also(::save)
    }

    fun addToFolder(appKey: String, folderId: String): HomeLayoutSnapshot =
        addAppToHomeFolder(load(), appKey, folderId).also(::save)

    fun removeFromFolder(appKey: String, folderId: String): HomeLayoutSnapshot =
        removeAppFromHomeFolder(load(), appKey, folderId).also(::save)

    fun renameFolder(folderId: String, rawName: String): HomeLayoutSnapshot {
        val current = load()
        val index = current.folders.indexOfFirst { it.id == folderId }
        if (index < 0) return current
        val folders = current.folders.toMutableList()
        folders[index] = folders[index].copy(name = normalizeHomeFolderName(index, rawName))
        return current.copy(folders = folders).also(::save)
    }

    fun save(snapshot: HomeLayoutSnapshot) {
        preferences.edit()
            .putString(KEY_ORDER, snapshot.orderKeys.joinToString("\n", transform = ::encode))
            .putString(
                KEY_FOLDERS,
                snapshot.folders.joinToString("\n") { folder ->
                    listOf(
                        encode(folder.id),
                        encode(folder.name),
                        folder.appKeys.joinToString(",", transform = ::encode),
                    ).joinToString("|")
                },
            )
            .apply()
    }

    private fun encode(value: String): String =
        Base64.encodeToString(value.toByteArray(StandardCharsets.UTF_8), Base64.NO_WRAP)

    private fun decode(value: String): String? = runCatching {
        String(Base64.decode(value, Base64.NO_WRAP), StandardCharsets.UTF_8)
    }.getOrNull()

    private fun decodeFolder(value: String): HomeFolder? {
        val parts = value.split("|")
        if (parts.size != 3) return null
        val id = decode(parts[0])?.takeIf(String::isNotBlank) ?: return null
        val name = decode(parts[1]) ?: return null
        val keys = parts[2].split(",").mapNotNull(::decode).filter(String::isNotBlank).distinct()
        return HomeFolder(id, name, keys)
    }

    private companion object {
        const val PREFERENCES_NAME = "astra_launcher_preferences"
        const val KEY_ORDER = "home_item_order_v1"
        const val KEY_FOLDERS = "home_user_folders_v1"
        const val KEY_NEXT_FOLDER_ID = "home_next_folder_id_v1"
    }
}
