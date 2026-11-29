package dev.kumutuk.astra

import android.graphics.Rect as AndroidRect
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val HomeFolderSurface = Color(0xE61B202B)
private val HomeFolderEdge = Color(0x5576C4D7)
private val HomeFolderText = Color(0xFFF0F2F7)
private val HomeFolderMuted = Color(0xFFA0A9BA)
private val HomeFolderShape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp)
private val HomeIconShape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp)

@Composable
internal fun HomeFolderRow(
    folders: List<HomeFolder>,
    apps: List<LauncherApp>,
    onOpenFolder: (HomeFolder) -> Unit,
    onRenameFolder: (String, String) -> Unit,
    onBoundsChanged: (String, Rect) -> Unit,
    dropTargetFolderId: String? = null,
    modifier: Modifier = Modifier,
) {
    val byKey = remember(apps) { apps.associateBy { it.componentKey } }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        folders.forEach { folder ->
            var visible by remember(folder.id) { mutableStateOf(false) }
            LaunchedEffect(folder.id) { visible = true }
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(160)) + scaleIn(
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = Spring.StiffnessLow,
                    ),
                    initialScale = 0.72f,
                ),
                exit = fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.86f),
            ) {
                HomeFolderTile(
                    folder = folder,
                    previewApps = folder.appKeys.take(4).mapNotNull(byKey::get),
                    onClick = { onOpenFolder(folder) },
                    onRename = { name -> onRenameFolder(folder.id, name) },
                    onBoundsChanged = { bounds -> onBoundsChanged(homeFolderItemKey(folder.id), bounds) },
                    isDropTarget = dropTargetFolderId == folder.id,
                )
            }
        }
    }
}

@Composable
private fun HomeFolderTile(
    folder: HomeFolder,
    previewApps: List<LauncherApp>,
    onClick: () -> Unit,
    onRename: (String) -> Unit,
    onBoundsChanged: (Rect) -> Unit,
    isDropTarget: Boolean,
) {
    var menuExpanded by remember(folder.id) { mutableStateOf(false) }
    var renameDialogOpen by remember(folder.id) { mutableStateOf(false) }
    var editedName by remember(folder.id, folder.name) { mutableStateOf(folder.name) }

    Column(
        modifier = Modifier
            .width(84.dp)
            .border(
                width = if (isDropTarget) 2.dp else 0.dp,
                color = if (isDropTarget) HomeFolderEdge else Color.Transparent,
                shape = HomeFolderShape,
            )
            .clip(HomeFolderShape)
            .background(HomeFolderSurface)
            .onGloballyPositioned { onBoundsChanged(it.boundsInRoot()) }
            .combinedClickable(
                onClick = onClick,
                onLongClick = { menuExpanded = true },
            )
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(HomeFolderShape)
                .background(Color(0x55252C39)),
            contentAlignment = Alignment.Center,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                previewApps.chunked(2).forEach { rowApps ->
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        rowApps.forEach { app ->
                            Image(
                                bitmap = app.icon,
                                contentDescription = app.label,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(HomeIconShape),
                            )
                        }
                        if (rowApps.size == 1) {
                            Box(Modifier.size(28.dp))
                        }
                    }
                }
            }
        }
        Text(
            text = folder.name,
            modifier = Modifier.padding(top = 5.dp),
            color = HomeFolderText,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
    DropdownMenu(
        expanded = menuExpanded,
        onDismissRequest = { menuExpanded = false },
    ) {
        DropdownMenuItem(
            text = { Text("Klasör adını değiştir") },
            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
            onClick = {
                menuExpanded = false
                editedName = folder.name
                renameDialogOpen = true
            },
        )
    }
    if (renameDialogOpen) {
        AlertDialog(
            onDismissRequest = { renameDialogOpen = false },
            title = { Text("Klasör adını değiştir") },
            text = {
                OutlinedTextField(
                    value = editedName,
                    onValueChange = { editedName = it },
                    singleLine = true,
                    label = { Text("Klasör adı") },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRename(editedName)
                        renameDialogOpen = false
                    },
                ) { Text("Kaydet") }
            },
            dismissButton = {
                TextButton(onClick = { renameDialogOpen = false }) { Text("İptal") }
            },
        )
    }
}

@Composable
internal fun HomeFolderDialog(
    folder: HomeFolder,
    apps: List<LauncherApp>,
    onLaunchApp: (LauncherApp, AndroidRect?) -> Unit,
    onRemoveApp: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var visible by remember(folder.id) { mutableStateOf(false) }
    var closing by remember(folder.id) { mutableStateOf(false) }
    val byKey = remember(apps) { apps.associateBy { it.componentKey } }
    val folderApps = remember(folder, byKey) { folder.appKeys.mapNotNull(byKey::get) }

    LaunchedEffect(folder.id) {
        visible = true
    }

    val close: () -> Unit = {
        if (!closing) {
            closing = true
            scope.launch {
                visible = false
                delay(190)
                onDismiss()
            }
        }
    }

    Dialog(
        onDismissRequest = close,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x88000000)),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(160)) + scaleIn(
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = Spring.StiffnessLow,
                    ),
                    initialScale = 0.84f,
                ),
                exit = fadeOut(tween(140)) + scaleOut(tween(150), targetScale = 0.9f),
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .widthIn(max = 380.dp)
                        .heightIn(max = 560.dp),
                    shape = HomeFolderShape,
                    color = HomeFolderSurface,
                    tonalElevation = 10.dp,
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = folder.name,
                                modifier = Modifier.weight(1f),
                                color = HomeFolderText,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            IconButton(onClick = close) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Klasörü kapat",
                                    tint = HomeFolderMuted,
                                )
                            }
                        }
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 76.dp),
                            contentPadding = PaddingValues(bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            items(folderApps, key = { it.listKey }) { app ->
                                HomeFolderAppItem(
                                    app = app,
                                    onClick = { bounds ->
                                        close()
                                        onLaunchApp(app, bounds)
                                    },
                                    onRemove = { onRemoveApp(app.componentKey) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeFolderAppItem(
    app: LauncherApp,
    onClick: (AndroidRect?) -> Unit,
    onRemove: () -> Unit,
) {
    var menuExpanded by remember(app.componentKey) { mutableStateOf(false) }
    var launchBounds by remember(app.componentKey) { mutableStateOf<AndroidRect?>(null) }
    val iconTracking = LocalLaunchIconRegistry.current?.track(app) ?: Modifier
    Column(
        modifier = Modifier
            .clip(HomeFolderShape)
            .combinedClickable(
                onClick = { onClick(launchBounds) },
                onLongClick = { menuExpanded = true },
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            bitmap = app.icon,
            contentDescription = app.label,
            modifier = Modifier
                .size(54.dp)
                .then(iconTracking)
                .clip(HomeIconShape)
                .onGloballyPositioned { coordinates ->
                    val bounds = coordinates.boundsInWindow()
                    launchBounds = AndroidRect(
                        bounds.left.toInt(),
                        bounds.top.toInt(),
                        bounds.right.toInt(),
                        bounds.bottom.toInt(),
                    )
                },
        )
        Text(
            text = app.label,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 5.dp),
            color = HomeFolderText,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
    DropdownMenu(
        expanded = menuExpanded,
        onDismissRequest = { menuExpanded = false },
    ) {
        DropdownMenuItem(
            text = { Text("Klasörden çıkar") },
            onClick = {
                menuExpanded = false
                onRemove()
            },
        )
    }
}
