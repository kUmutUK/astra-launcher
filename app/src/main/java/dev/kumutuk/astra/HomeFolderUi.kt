package dev.kumutuk.astra

import android.graphics.Rect as AndroidRect
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.lazy.grid.itemsIndexed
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val HomeFolderSurface = Color(0xE61B202B)
private val HomeFolderEdge = Color(0x5576C4D7)
private val HomeFolderText = Color(0xFFF0F2F7)
private val HomeFolderMuted = Color(0xFFA0A9BA)
private val HomeFolderShape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp)
private val HomeIconShape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp)

/**
 * Press feedback for user-created folder surfaces. Mirrors the desktop tile
 * press scale from AstraHomeScreen so both surfaces answer touches alike:
 * a rigid dive on press, one gentle overshoot on release.
 */
@Composable
private fun Modifier.folderPressScale(
    interactionSource: MutableInteractionSource,
): Modifier {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = if (isPressed) {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = PRESS_DIVE_STIFFNESS,
            )
        } else {
            spring(
                dampingRatio = PRESS_RELEASE_DAMPING,
                stiffness = PRESS_RELEASE_STIFFNESS,
            )
        },
        label = "folder-press-scale",
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * One folder item's entrance into the opened folder's staggered cascade.
 * Mirrors the drawer cascade from AstraHomeScreen: each icon rises, grows
 * and fades in one spring, one step after the item above it.
 */
@Composable
private fun Modifier.folderEntrance(delayMillis: Long): Modifier {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(delayMillis) {
        delay(delayMillis)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.8f,
                stiffness = 430f,
            ),
        )
    }
    return graphicsLayer {
        val settled = progress.value
        alpha = settled
        translationY = (1f - settled) * 14.dp.toPx()
        val scale = 0.92f + 0.08f * settled
        scaleX = scale
        scaleY = scale
    }
}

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
    val interactionSource = remember { MutableInteractionSource() }
    // The drop target ring grows in with one spring, read only in the draw
    // phase so hovering the folder during a drag does not recompose it.
    val dropTargetGlow by animateFloatAsState(
        targetValue = if (isDropTarget) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = 550f,
        ),
        label = "folder-drop-target-glow",
    )

    Column(
        modifier = Modifier
            .width(84.dp)
            .folderPressScale(interactionSource)
            .drawBehind {
                val glow = dropTargetGlow
                if (glow > 0.02f) {
                    drawRoundRect(
                        color = HomeFolderEdge.copy(alpha = 0.5f + 0.4f * glow),
                        cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                        style = Stroke(width = 2.dp.toPx() * glow),
                    )
                }
            }
            .clip(HomeFolderShape)
            .background(HomeFolderSurface)
            .onGloballyPositioned { onBoundsChanged(it.boundsInRoot()) }
            .combinedClickable(
                interactionSource = interactionSource,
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
    sourceBounds: Rect?,
    homePresence: () -> Float,
    onLaunchApp: (LauncherApp, AndroidRect?) -> Unit,
    onRemoveApp: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val byKey = remember(apps) { apps.associateBy { it.componentKey } }
    val folderApps = remember(folder, byKey) { folder.appKeys.mapNotNull(byKey::get) }

    var targetBounds by remember(folder.id) { mutableStateOf<Rect?>(null) }
    var animationReady by remember(folder.id) { mutableStateOf(false) }
    var closing by remember(folder.id) { mutableStateOf(false) }
    var startScaleX by remember(folder.id) { mutableStateOf(0.84f) }
    var startScaleY by remember(folder.id) { mutableStateOf(0.84f) }
    var startTranslationX by remember(folder.id) { mutableStateOf(0f) }
    var startTranslationY by remember(folder.id) { mutableStateOf(0f) }

    val folderScaleX = remember(folder.id) { Animatable(1f) }
    val folderScaleY = remember(folder.id) { Animatable(1f) }
    val folderTranslationX = remember(folder.id) { Animatable(0f) }
    val folderTranslationY = remember(folder.id) { Animatable(0f) }
    val folderScrimProgress = remember(folder.id) { Animatable(0f) }
    val folderSurfaceAlpha = remember(folder.id) { Animatable(0f) }
    // The panel's shadow rises with the surface itself, so the folder lands
    // as a lifted sheet rather than popping in at full depth.
    val folderElevation = remember(folder.id) { Animatable(0f) }

    LaunchedEffect(targetBounds, sourceBounds) {
        val destination = targetBounds ?: return@LaunchedEffect
        if (animationReady) return@LaunchedEffect

        val origin = sourceBounds
            ?.takeIf { it.width > 0f && it.height > 0f }
            ?.let { source ->
                calculateHomeFolderMorphOrigin(
                    sourceLeft = source.left,
                    sourceTop = source.top,
                    sourceWidth = source.width,
                    sourceHeight = source.height,
                    targetLeft = destination.left,
                    targetTop = destination.top,
                    targetWidth = destination.width,
                    targetHeight = destination.height,
                )
            } ?: HomeFolderMorphOrigin(
                scaleX = 0.84f,
                scaleY = 0.84f,
                translationX = 0f,
                translationY = 0f,
            )

        startScaleX = origin.scaleX
        startScaleY = origin.scaleY
        startTranslationX = origin.translationX
        startTranslationY = origin.translationY
        folderScaleX.snapTo(origin.scaleX)
        folderScaleY.snapTo(origin.scaleY)
        folderTranslationX.snapTo(origin.translationX)
        folderTranslationY.snapTo(origin.translationY)
        folderSurfaceAlpha.snapTo(0.94f)
        animationReady = true

        coroutineScope {
            // One slightly under-damped spring carries the whole morph, so
            // the folder settles through one small overshoot on arrival.
            launch { folderScaleX.animateTo(1f, spring(dampingRatio = 0.82f, stiffness = 410f)) }
            launch { folderScaleY.animateTo(1f, spring(dampingRatio = 0.82f, stiffness = 410f)) }
            launch { folderTranslationX.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = 410f)) }
            launch { folderTranslationY.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = 410f)) }
            launch { folderScrimProgress.animateTo(0.56f, tween(210, easing = AstraArriveEasing)) }
            launch { folderSurfaceAlpha.animateTo(1f, tween(120)) }
            launch { folderElevation.animateTo(26f, tween(260, easing = AstraArriveEasing)) }
        }
    }

    val close: () -> Unit = {
        if (!closing) {
            closing = true
            scope.launch {
                if (animationReady) {
                    coroutineScope {
                        launch { folderScaleX.animateTo(startScaleX, tween(200, easing = AstraLeaveEasing)) }
                        launch { folderScaleY.animateTo(startScaleY, tween(200, easing = AstraLeaveEasing)) }
                        launch { folderTranslationX.animateTo(startTranslationX, tween(200, easing = AstraLeaveEasing)) }
                        launch { folderTranslationY.animateTo(startTranslationY, tween(200, easing = AstraLeaveEasing)) }
                        launch { folderScrimProgress.animateTo(0f, tween(170, easing = AstraLeaveEasing)) }
                        launch { folderSurfaceAlpha.animateTo(0.88f, tween(150, easing = AstraLeaveEasing)) }
                        launch { folderElevation.animateTo(0f, tween(160, easing = AstraLeaveEasing)) }
                    }
                }
                onDismiss()
            }
        }
    }

    BackHandler(enabled = true, onBack = close)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(20f)
            .graphicsLayer {
                val presence = homePresence()
                val scale = homeContentScale(presence)
                scaleX = scale
                scaleY = scale
                alpha = homeContentAlpha(presence)
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = folderScrimProgress.value }
                .background(Color.Black)
                .clickable { close() },
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .widthIn(max = 380.dp)
                .heightIn(min = 240.dp, max = 560.dp)
                .onGloballyPositioned { coordinates ->
                    if (targetBounds == null) {
                        targetBounds = coordinates.boundsInRoot()
                    }
                }
                .graphicsLayer {
                    transformOrigin = TransformOrigin.Center
                    scaleX = folderScaleX.value
                    scaleY = folderScaleY.value
                    translationX = folderTranslationX.value
                    translationY = folderTranslationY.value
                    alpha = folderSurfaceAlpha.value
                    shadowElevation = folderElevation.value.dp.toPx()
                    shape = HomeFolderShape
                    clip = true
                },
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
                    // Apps flow into the opened folder one cascade step apart,
                    // and removals spring the remaining apps closed.
                    itemsIndexed(
                        folderApps,
                        key = { _, app -> app.listKey },
                    ) { index, app ->
                        HomeFolderAppItem(
                            app = app,
                            modifier = Modifier.animateItem(
                                fadeInSpec = tween(150, easing = AstraArriveEasing),
                                placementSpec = spring(
                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                    stiffness = Spring.StiffnessMediumLow,
                                ),
                                fadeOutSpec = tween(110),
                            ),
                            entranceDelayMillis = entranceDelayMillis(index),
                            onClick = { bounds -> onLaunchApp(app, bounds) },
                            onRemove = { onRemoveApp(app.componentKey) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeFolderAppItem(
    app: LauncherApp,
    modifier: Modifier = Modifier,
    entranceDelayMillis: Long?,
    onClick: (AndroidRect?) -> Unit,
    onRemove: () -> Unit,
) {
    var menuExpanded by remember(app.componentKey) { mutableStateOf(false) }
    var launchBounds by remember(app.componentKey) { mutableStateOf<AndroidRect?>(null) }
    val iconTracking = LocalLaunchIconRegistry.current?.track(app) ?: Modifier
    val interactionSource = remember { MutableInteractionSource() }
    val entrance = if (entranceDelayMillis != null) {
        Modifier.folderEntrance(entranceDelayMillis)
    } else {
        Modifier
    }
    Column(
        modifier = modifier
            .then(entrance)
            .folderPressScale(interactionSource)
            .clip(HomeFolderShape)
            .combinedClickable(
                interactionSource = interactionSource,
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
