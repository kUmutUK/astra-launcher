package dev.kumutuk.astra

internal const val HOME_FOLDER_ITEM_PREFIX = "folder:"
internal const val MAX_HOME_FOLDERS = 24
internal const val MAX_HOME_FOLDER_APPS = 48
internal const val MAX_HOME_FOLDER_NAME_CODE_POINTS = 18

internal data class HomeFolder(
    val id: String,
    val name: String,
    val appKeys: List<String>,
)

internal data class HomeLayoutSnapshot(
    val orderKeys: List<String>,
    val folders: List<HomeFolder>,
)

internal fun homeFolderItemKey(id: String): String = HOME_FOLDER_ITEM_PREFIX + id

internal fun normalizeHomeFolderName(index: Int, rawName: String): String {
    val collapsed = rawName.trim().replace(Regex("\\s+"), " ")
        .replace("|", " ")
        .replace(",", " ")
    val points = collapsed.codePoints()
        .limit(MAX_HOME_FOLDER_NAME_CODE_POINTS.toLong())
        .toArray()
    val normalized = String(points, 0, points.size)
    return normalized.ifBlank { "Klasör ${index + 1}" }
}

/** Reorders one top-level app or folder while keeping all other entries stable. */
internal fun moveHomeItem(
    current: List<String>,
    sourceKey: String,
    targetKey: String,
    after: Boolean,
): List<String> {
    if (sourceKey == targetKey) return current.distinct()
    val ordered = current.filter(String::isNotBlank).distinct().toMutableList()
    val sourceIndex = ordered.indexOf(sourceKey)
    val targetIndex = ordered.indexOf(targetKey)
    if (sourceIndex < 0 || targetIndex < 0) return ordered

    ordered.removeAt(sourceIndex)
    val adjustedTarget = ordered.indexOf(targetKey)
    val insertion = adjustedTarget + if (after) 1 else 0
    ordered.add(insertion.coerceIn(0, ordered.size), sourceKey)
    return ordered
}

/** Dropping one app onto another creates a named folder at the earlier position. */
internal fun createHomeFolderFromDrop(
    current: HomeLayoutSnapshot,
    sourceAppKey: String,
    targetAppKey: String,
    folderId: String,
): HomeLayoutSnapshot {
    require(sourceAppKey.isNotBlank() && targetAppKey.isNotBlank())
    require(sourceAppKey != targetAppKey)
    require(folderId.isNotBlank())

    val targetFolderIndex = current.folders.indexOfFirst { targetAppKey in it.appKeys }
    val sourceFolderIndex = current.folders.indexOfFirst { sourceAppKey in it.appKeys }
    if (targetFolderIndex >= 0 && sourceFolderIndex == targetFolderIndex) return current

    val folders = current.folders.toMutableList()
    val order = current.orderKeys.toMutableList()

    if (targetFolderIndex >= 0) {
        val targetFolderId = current.folders[targetFolderIndex].id
        if (current.folders[targetFolderIndex].appKeys.size >= MAX_HOME_FOLDER_APPS) return current

        if (sourceFolderIndex >= 0) {
            val sourceFolder = folders[sourceFolderIndex]
            val sourceToken = homeFolderItemKey(sourceFolder.id)
            val sourceTokenIndex = order.indexOf(sourceToken)
            val remaining = sourceFolder.appKeys.filterNot { it == sourceAppKey }
            if (remaining.size >= 2) {
                folders[sourceFolderIndex] = sourceFolder.copy(appKeys = remaining)
            } else {
                folders.removeAt(sourceFolderIndex)
                if (sourceTokenIndex >= 0) {
                    order.remove(sourceToken)
                    if (remaining.size == 1) {
                        order.add(sourceTokenIndex.coerceAtMost(order.size), remaining.single())
                    }
                } else {
                    order.addAll(remaining)
                }
            }
        }
        order.remove(sourceAppKey)

        val refreshedTargetIndex = folders.indexOfFirst { it.id == targetFolderId }
        if (refreshedTargetIndex < 0) return current
        val target = folders[refreshedTargetIndex]
        folders[refreshedTargetIndex] = target.copy(
            appKeys = (target.appKeys + sourceAppKey).distinct().take(MAX_HOME_FOLDER_APPS),
        )
        return current.copy(orderKeys = order.distinct(), folders = folders)
    }

    if (current.folders.size >= MAX_HOME_FOLDERS) return current

    val sourceAnchor = if (sourceFolderIndex >= 0) {
        current.orderKeys.indexOf(homeFolderItemKey(current.folders[sourceFolderIndex].id))
    } else {
        current.orderKeys.indexOf(sourceAppKey)
    }
    val targetAnchor = current.orderKeys.indexOf(targetAppKey)
    val anchorIndex = listOf(sourceAnchor, targetAnchor)
        .filter { it >= 0 }
        .minOrNull()
        ?: current.orderKeys.size
    var dissolvedFolderRemainder: String? = null

    if (sourceFolderIndex >= 0) {
        val sourceFolder = folders[sourceFolderIndex]
        val sourceToken = homeFolderItemKey(sourceFolder.id)
        val sourceTokenIndex = order.indexOf(sourceToken)
        val remaining = sourceFolder.appKeys.filterNot { it == sourceAppKey }
        if (remaining.size >= 2) {
            folders[sourceFolderIndex] = sourceFolder.copy(appKeys = remaining)
        } else {
            folders.removeAt(sourceFolderIndex)
            if (sourceTokenIndex >= 0) {
                order.remove(sourceToken)
                if (remaining.size == 1) {
                    dissolvedFolderRemainder = remaining.single()
                    order.add(sourceTokenIndex.coerceAtMost(order.size), remaining.single())
                }
            } else {
                order.addAll(remaining)
            }
        }
    }

    val nextOrder = order.filterNot { it == sourceAppKey || it == targetAppKey }.toMutableList()
    // Use the first surviving item at or after the earlier source/target slot as
    // an anchor, so the new folder occupies the original position after removals.
    val anchorKey = dissolvedFolderRemainder?.takeIf { it in nextOrder }
        ?: current.orderKeys.drop(anchorIndex).firstOrNull { it in nextOrder }
    val insertAt = anchorKey?.let(nextOrder::indexOf) ?: nextOrder.size
    nextOrder.add(insertAt, homeFolderItemKey(folderId))

    folders += HomeFolder(
        id = folderId,
        name = normalizeHomeFolderName(folders.size, ""),
        appKeys = listOf(targetAppKey, sourceAppKey),
    )
    return HomeLayoutSnapshot(nextOrder.distinct(), folders.take(MAX_HOME_FOLDERS))
}

/** A dragged app can also be dropped onto an existing folder tile. */
internal fun addAppToHomeFolder(
    current: HomeLayoutSnapshot,
    appKey: String,
    folderId: String,
): HomeLayoutSnapshot {
    require(appKey.isNotBlank() && folderId.isNotBlank())
    val targetIndex = current.folders.indexOfFirst { it.id == folderId }
    if (targetIndex < 0) return current
    val target = current.folders[targetIndex]
    if (appKey in target.appKeys || target.appKeys.size >= MAX_HOME_FOLDER_APPS) return current

    val folders = current.folders.toMutableList()
    val order = current.orderKeys.toMutableList()
    val sourceIndex = folders.indexOfFirst { it.appKeys.contains(appKey) }
    if (sourceIndex >= 0 && folders[sourceIndex].id != folderId) {
        val source = folders[sourceIndex]
        val sourceToken = homeFolderItemKey(source.id)
        val sourceTokenIndex = order.indexOf(sourceToken)
        val remaining = source.appKeys.filterNot { it == appKey }
        if (remaining.size >= 2) {
            folders[sourceIndex] = source.copy(appKeys = remaining)
        } else {
            folders.removeAt(sourceIndex)
            if (sourceTokenIndex >= 0) {
                order.remove(sourceToken)
                if (remaining.size == 1) {
                    order.add(sourceTokenIndex.coerceAtMost(order.size), remaining.single())
                }
            } else {
                order.addAll(remaining)
            }
        }
    }
    order.remove(appKey)

    val refreshedTargetIndex = folders.indexOfFirst { it.id == folderId }
    if (refreshedTargetIndex < 0) return current
    val refreshedTarget = folders[refreshedTargetIndex]
    folders[refreshedTargetIndex] = refreshedTarget.copy(appKeys = refreshedTarget.appKeys + appKey)
    return current.copy(orderKeys = order.distinct(), folders = folders)
}

/** Removing the last loose app dissolves a folder instead of leaving a one-icon folder. */
internal fun removeAppFromHomeFolder(
    current: HomeLayoutSnapshot,
    appKey: String,
    folderId: String,
): HomeLayoutSnapshot {
    val index = current.folders.indexOfFirst { it.id == folderId }
    if (index < 0) return current
    val folder = current.folders[index]
    if (appKey !in folder.appKeys) return current

    val remaining = folder.appKeys.filterNot { it == appKey }
    val folders = current.folders.toMutableList()
    val order = current.orderKeys.toMutableList()
    val tokenIndex = order.indexOf(homeFolderItemKey(folderId))
    if (remaining.size >= 2) {
        folders[index] = folder.copy(appKeys = remaining)
        val insertAt = if (tokenIndex >= 0) tokenIndex + 1 else order.size
        order.remove(appKey)
        order.add(insertAt.coerceIn(0, order.size), appKey)
    } else {
        folders.removeAt(index)
        if (tokenIndex >= 0) {
            order.removeAt(tokenIndex)
            order.addAll(tokenIndex, folder.appKeys)
        } else {
            order.addAll(folder.appKeys)
        }
    }
    return HomeLayoutSnapshot(order.distinct(), folders)
}

/** Prunes uninstalled apps and repairs stale/missing item-order entries. */
internal fun reconcileHomeLayout(
    current: HomeLayoutSnapshot,
    availableAppKeys: List<String>,
): HomeLayoutSnapshot {
    val available = availableAppKeys.filter(String::isNotBlank).distinct().toHashSet()
    val seen = HashSet<String>()
    val folders = current.folders.asSequence()
        .take(MAX_HOME_FOLDERS)
        .mapIndexedNotNull { index, folder ->
            val members = folder.appKeys
                .filter { it in available && seen.add(it) }
                .distinct()
                .take(MAX_HOME_FOLDER_APPS)
            if (members.size < 2) null else folder.copy(
                name = normalizeHomeFolderName(index, folder.name),
                appKeys = members,
            )
        }
        .toList()
    val folderIds = folders.mapTo(HashSet()) { it.id }
    val folderedApps = folders.flatMapTo(HashSet()) { it.appKeys }
    val validOrder = current.orderKeys.filter { key ->
        if (key.startsWith(HOME_FOLDER_ITEM_PREFIX)) {
            key.removePrefix(HOME_FOLDER_ITEM_PREFIX) in folderIds
        } else {
            key in available && key !in folderedApps
        }
    }.distinct()
    val missingFolders = folders.map { homeFolderItemKey(it.id) }.filterNot(validOrder::contains)
    val missingApps = availableAppKeys
        .filter { it !in folderedApps && it !in validOrder }
    return HomeLayoutSnapshot(validOrder + missingFolders + missingApps, folders)
}
