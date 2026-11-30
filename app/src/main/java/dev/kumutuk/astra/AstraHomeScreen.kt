package dev.kumutuk.astra

import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.snap
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.EnterTransition
import android.graphics.Rect as AndroidRect
import android.text.format.DateFormat as AndroidDateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect as ComposeRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.metrics.performance.PerformanceMetricsState
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.absoluteValue
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private val TurkishLocale = Locale("tr", "TR")
private val AstraText = Color(0xFFF0F2F7)
private val AstraMuted = Color(0xFFA0A9BA)
private val AstraSurface = Color(0xFF1B202B)
private val AstraSurfaceRaised = Color(0xFF252C39)
private val AstraTeal = Color(0xFF76C4D7)
private val AstraRose = Color(0xFFEAB2C2)
private val AstraGold = Color(0xFFE2B86B)
private val Glass = Color(0xD91B202B)
private val GlassEdge = Color(0x4076C4D7)
private val IconShape = RoundedCornerShape(percent = 28)
private val CardShape = RoundedCornerShape(26.dp)
private val CardHeight = 168.dp
private const val LARGE_FOLDER_COLUMNS = 3

/**
 * Vertical distance a finger must travel before a swipe opens or closes the
 * app drawer. Small enough to feel immediate, large enough that an accidental
 * touch while scrolling a page never opens the drawer.
 */
private val DrawerSwipeThreshold = 48.dp

/**
 * Draws a home surface as two independently clipped panels. Each panel folds
 * toward its outside edge, so a vertical center seam opens mid-swipe and closes
 * again as the page settles. Pager state is read in the draw phase, avoiding
 * per-frame composition work.
 */
private fun Modifier.verticalSplitRoll(pageOffset: State<Float>?): Modifier {
    if (pageOffset == null) return this

    return drawWithContent {
        val amount = pageOffset.value.absoluteValue.coerceIn(0f, 1f)
        val fold = splitFold(amount)
        if (fold == 0f || size.width <= 1f || size.height <= 1f) {
            drawContent()
            return@drawWithContent
        }

        val center = size.width * 0.5f
        val panelScale = 1f - fold
        val middleY = size.height * 0.5f

        // Transform each original source half first, then clip in transformed
        // coordinates. Inner graphics layers keep child draw commands reusable.
        withTransform({
            scale(
                scaleX = panelScale,
                scaleY = 1f,
                pivot = Offset(0f, middleY),
            )
            clipRect(
                left = 0f,
                top = 0f,
                right = center,
                bottom = size.height,
            )
        }) {
            this@drawWithContent.drawContent()
        }

        withTransform({
            scale(
                scaleX = panelScale,
                scaleY = 1f,
                pivot = Offset(size.width, middleY),
            )
            clipRect(
                left = center,
                top = 0f,
                right = size.width,
                bottom = size.height,
            )
        }) {
            this@drawWithContent.drawContent()
        }
    }
}

/** Pre-normalized fields keep per-keystroke search work small. */
private data class SearchableApp(
    val app: LauncherApp,
    val normalizedLabel: String,
    val normalizedPackageName: String,
)

/** Keeps white labels readable on bright wallpapers. */
private val OnWallpaperShadow = TextStyle(
    shadow = Shadow(color = Color(0x80000000), offset = Offset(0f, 1f), blurRadius = 6f),
)

private fun LayoutCoordinates.androidBoundsInWindow(): AndroidRect? {
    val bounds = boundsInWindow()
    if (bounds.width <= 1f || bounds.height <= 1f) return null
    return AndroidRect(
        bounds.left.roundToInt(),
        bounds.top.roundToInt(),
        bounds.right.roundToInt(),
        bounds.bottom.roundToInt(),
    )
}

@Composable
private fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.96f,
): Modifier {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        // Diving into the press is rigid and immediate; releasing lets the
        // surface spring back through one small overshoot, which reads as
        // physical material rather than a plain size toggle.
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
        label = "press-scale",
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * One item's entrance into a staggered cascade. Each icon rises, grows and
 * fades in with a single spring, one cascade step after the item above it,
 * so a grid flows into place instead of popping in as one block.
 */
@Composable
private fun Modifier.drawerEntrance(delayMillis: Long): Modifier {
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
        translationY = (1f - settled) * 16.dp.toPx()
        val scale = 0.92f + 0.08f * settled
        scaleX = scale
        scaleY = scale
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
internal fun AstraHomeScreen(
    apps: List<LauncherApp>,
    favorites: List<LauncherApp>,
    pinnedApps: List<LauncherApp>,
    folderApps: List<LauncherApp>,
    folderNames: List<String>,
    launcherMode: LauncherMode,
    homeLaunchSerial: Int,
    homePresence: () -> Float,
    onLaunchApp: (LauncherApp, AndroidRect?) -> Unit,
    onToggleFavorite: (LauncherApp) -> Unit,
    onTogglePinned: (LauncherApp) -> Unit,
    onToggleFolder: (LauncherApp) -> Unit,
    onMoveFavorite: (LauncherApp, Int) -> Unit,
    onRenameFolder: (Int, String) -> Unit,
    homeOrderKeys: List<String>,
    homeFolders: List<HomeFolder>,
    onHomeDrop: (String, String, Boolean, Boolean) -> Unit,
    onRemoveAppFromFolder: (String, String) -> Unit,
    onRenameHomeFolder: (String, String) -> Unit,
    onLauncherModeChange: (LauncherMode) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val hapticFeedback = LocalHapticFeedback.current
    val swipeThresholdPx = with(LocalDensity.current) { DrawerSwipeThreshold.toPx() }
    val homeItemBounds = remember { mutableStateMapOf<String, ComposeRect>() }
    var draggingAppKey by remember { mutableStateOf<String?>(null) }
    var dragPosition by remember { mutableStateOf<Offset?>(null) }
    var dragTargetKey by remember { mutableStateOf<String?>(null) }
    var dragTargetFolderId by remember { mutableStateOf<String?>(null) }
    var openedHomeFolder by remember { mutableStateOf<HomeFolder?>(null) }
    // Both modes enter on the desktop. Drawer mode exposes all apps only
    // after the user opens the swipe-up drawer.
    var isDrawerOpen by remember(launcherMode) {
        mutableStateOf(false)
    }
    var query by remember { mutableStateOf("") }
    var focusSearch by remember { mutableStateOf(false) }
    var showModeDialog by remember { mutableStateOf(false) }
    // A drawer left open by an app launch closes without motion on HOME.
    var launchedFromDrawer by remember { mutableStateOf(false) }
    var snapDrawerClose by remember { mutableStateOf(false) }
    val drawerScrimProgress = animateFloatAsState(
        targetValue = if (isDrawerOpen) 1f else 0f,
        animationSpec = if (snapDrawerClose && !isDrawerOpen) {
            snap()
        } else {
            tween(durationMillis = 340, easing = AstraArriveEasing)
        },
        label = "drawer-scrim-progress",
    )
    val favoriteComponents = remember(favorites) {
        favorites.mapTo(HashSet()) { it.componentName }
    }
    val pinnedComponents = remember(pinnedApps) {
        pinnedApps.mapTo(HashSet()) { it.componentName }
    }
    val folderComponents = remember(folderApps) {
        folderApps.mapTo(HashSet()) { it.componentName }
    }
    val userFolderComponents = remember(homeFolders) {
        homeFolders.flatMapTo(HashSet()) { it.appKeys }
    }
    val orderedHomeFolders = remember(homeFolders, homeOrderKeys) {
        val positions = homeOrderKeys.withIndex().associate { it.value to it.index }
        homeFolders.sortedBy { positions[homeFolderItemKey(it.id)] ?: Int.MAX_VALUE }
    }

    val desktopAppKeys = remember(apps, pinnedApps, folderApps, launcherMode, userFolderComponents) {
        selectDesktopAppKeys(
            mode = launcherMode,
            allAppKeys = apps.map { it.componentKey },
            pinnedKeys = pinnedApps.map { it.componentKey },
            folderKeys = folderApps.map { it.componentKey },
        ).filterNot(userFolderComponents::contains)
    }
    val orderedDesktopAppKeys = remember(desktopAppKeys, homeOrderKeys) {
        val available = desktopAppKeys.toHashSet()
        homeOrderKeys.filter { it in available } + desktopAppKeys.filterNot(available::contains)
    }
    val desktopApps = remember(apps, orderedDesktopAppKeys) {
        val appsByKey = apps.associateBy { it.componentKey }
        orderedDesktopAppKeys.mapNotNull(appsByKey::get)
    }
    val firstPageCapacity = when {
        homeFolders.isNotEmpty() -> HOME_WIDGET_USER_FOLDER_PAGE_CAPACITY
        folderApps.isNotEmpty() -> HOME_WIDGET_FOLDER_PAGE_CAPACITY
        else -> HOME_WIDGET_PAGE_CAPACITY
    }
    val homePages = remember(desktopApps, firstPageCapacity) {
        splitHomePages(items = desktopApps, firstPageSize = firstPageCapacity)
    }
    val homePageCount = homePages.size
    val largeFolders = remember(folderApps) { splitIntoLargeFolders(folderApps) }
    val pagerState = rememberPagerState(pageCount = { homePageCount.coerceAtLeast(1) })

    val completeHomeDrag: (LauncherApp) -> Unit = { draggedApp ->
        val position = dragPosition
        if (position != null) {
            val folderTarget = orderedHomeFolders.firstOrNull { folder ->
                homeItemBounds[homeFolderItemKey(folder.id)]?.contains(position) == true
            }
            if (folderTarget != null) {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                onHomeDrop(
                    draggedApp.componentKey,
                    homeFolderItemKey(folderTarget.id),
                    false,
                    false,
                )
            } else {
                val targetApp = desktopApps.firstOrNull { candidate ->
                    candidate.componentKey != draggedApp.componentKey &&
                        homeItemBounds[candidate.componentKey]?.contains(position) == true
                }
                if (targetApp != null) {
                    val targetBounds = homeItemBounds[targetApp.componentKey]
                    if (targetBounds != null) {
                        val nearCenter =
                            (position.x - targetBounds.center.x).absoluteValue <= targetBounds.width * 0.23f &&
                                (position.y - targetBounds.center.y).absoluteValue <= targetBounds.height * 0.23f
                        val after = position.y > targetBounds.center.y ||
                            ((position.y - targetBounds.center.y).absoluteValue <= targetBounds.height * 0.18f &&
                                position.x > targetBounds.center.x)
                        if (nearCenter) {
                            // The drop creates a new folder rather than a move.
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        onHomeDrop(
                            draggedApp.componentKey,
                            targetApp.componentKey,
                            nearCenter,
                            after,
                        )
                    }
                }
            }
        }
        draggingAppKey = null
        dragPosition = null
        dragTargetKey = null
        dragTargetFolderId = null
    }

    // Attach interaction labels without reading animated progress every frame.
    val view = LocalView.current
    val metricsStateHolder = remember(view) {
        PerformanceMetricsState.getHolderForHierarchy(view)
    }
    LaunchedEffect(metricsStateHolder, pagerState) {
        snapshotFlow {
            when {
                isDrawerOpen -> "drawer"
                draggingAppKey != null -> "home_drag"
                pagerState.isScrollInProgress -> "home_roll"
                else -> "idle"
            }
        }.collect { interaction ->
            metricsStateHolder.state?.putState("AstraInteraction", interaction)
        }
    }

    // Android reuses this singleTask activity for the system HOME intent.
    // Restore the surface selected in the persistent launcher mode.
    LaunchedEffect(homeLaunchSerial) {
        if (homeLaunchSerial > 0) {
            snapDrawerClose = launchedFromDrawer
            launchedFromDrawer = false
            isDrawerOpen = false
            query = ""
            keyboardController?.hide()
            focusManager.clearFocus()
            // Never carry a half-turned page into the next visit. This settles on
            // the current page and resets the roll and split to their rest values.
            pagerState.scrollToPage(pagerState.currentPage)
        }
    }

    // Keep the root HOME activity alive. Back clears search, closes the
    // temporary app drawer, or remains on the desktop.
    BackHandler(enabled = true) {
        when {
            query.isNotEmpty() -> {
                query = ""
                keyboardController?.hide()
                focusManager.clearFocus()
            }
            isDrawerOpen -> {
                snapDrawerClose = false
                isDrawerOpen = false
                keyboardController?.hide()
                focusManager.clearFocus()
            }
            else -> {
                keyboardController?.hide()
                focusManager.clearFocus()
            }
        }
    }

    val searchableApps = remember(apps) {
        apps.map { app ->
            SearchableApp(
                app = app,
                normalizedLabel = foldForSearch(app.label),
                normalizedPackageName = foldForSearch(app.packageName),
            )
        }
    }
    val visibleApps = remember(searchableApps, query) {
        val normalizedQuery = foldForSearch(query.trim())
        searchableApps.asSequence()
            .filter { entry ->
                normalizedQuery.isEmpty() ||
                    entry.normalizedLabel.contains(normalizedQuery) ||
                    entry.normalizedPackageName.contains(normalizedQuery)
            }
            .map { it.app }
            .toList()
    }

    LaunchedEffect(homePageCount) {
        if (homePageCount > 0 && pagerState.currentPage >= homePageCount) {
            pagerState.scrollToPage(homePageCount - 1)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // The system wallpaper shows through; only a scrim is drawn on top of it.
        Box(
        modifier = Modifier
            .fillMaxSize()
            // Read the animated value in the draw phase, not during composition.
            .drawBehind {
                val progress = drawerScrimProgress.value
                drawRect(
                    Brush.verticalGradient(
                        listOf(
                            lerp(Color(0x50111720), Color(0xF0111720), progress),
                            lerp(Color(0x2C111720), Color(0xF51B202B), progress),
                            lerp(Color(0x78111720), Color(0xF51B202B), progress),
                        ),
                    ),
                )
            },
    ) {
        // Subtle teal and rose light fields bring the Hyprland palette through
        // without hiding the user's wallpaper.
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 24.dp, end = 10.dp)
                .size(230.dp)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0x3976C4D7), Color(0x0076C4D7)),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 4.dp, bottom = 82.dp)
                .size(210.dp)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0x35EAB2C2), Color(0x00EAB2C2)),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                // Read in the layer phase; app and overview transitions do not recompose.
                .graphicsLayer {
                    val presence = homePresence()
                    val scale = homeContentScale(presence)
                    scaleX = scale
                    scaleY = scale
                    alpha = homeContentAlpha(presence)
                }
                // Reserve bar space even while another app has hidden the bars.
                .windowInsetsPadding(
                    WindowInsets.systemBarsIgnoringVisibility.union(WindowInsets.displayCutout),
                )
                .imePadding(),
        ) {
            AnimatedContent(
                targetState = isDrawerOpen,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    val enter = if (targetState) {
                        // The drawer sheet rises like a surface with weight:
                        // one decelerating spring carries the slide while a
                        // paired spring grows it just short of the edge.
                        fadeIn(tween(190, easing = AstraArriveEasing)) +
                            slideInVertically(
                                spring(
                                    dampingRatio = 0.86f,
                                    stiffness = 370f,
                                ),
                            ) { it / 10 } +
                            scaleIn(
                                spring(
                                    dampingRatio = 0.9f,
                                    stiffness = 430f,
                                ),
                                initialScale = 0.965f,
                            )
                    } else {
                        // The desktop returns with the same emphasized arrival,
                        // rising only a touch so the sheets clearly trade places.
                        fadeIn(tween(220, easing = AstraArriveEasing)) +
                            slideInVertically(tween(280, easing = AstraArriveEasing)) { -it / 26 } +
                            scaleIn(tween(260, easing = AstraArriveEasing), initialScale = 0.99f)
                    }
                    val exit = if (targetState) {
                        // The desktop sinks and dims beneath the arriving sheet,
                        // clearing the stage without a hard cut.
                        fadeOut(tween(160, easing = AstraLeaveEasing)) +
                            slideOutVertically(tween(230, easing = AstraLeaveEasing)) { -it / 30 } +
                            scaleOut(tween(210, easing = AstraLeaveEasing), targetScale = 0.982f)
                    } else {
                        // The drawer leaves downward, accelerating away like a
                        // sheet dropped back into its slot.
                        fadeOut(tween(150, easing = AstraLeaveEasing)) +
                            slideOutVertically(
                                spring(
                                    dampingRatio = 1f,
                                    stiffness = 450f,
                                ),
                            ) { it / 8 } +
                            scaleOut(tween(200, easing = AstraLeaveEasing), targetScale = 0.97f)
                    }
                    if (!targetState && snapDrawerClose) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        enter togetherWith exit
                    }
                },
                label = "home-drawer-transition",
            ) { drawerOpen ->
                if (drawerOpen) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            // Swipe down anywhere to put the drawer away. The
                            // app grid consumes the gesture while it can still
                            // scroll, so this only triggers once its list is
                            // back at the top, exactly like pulling it closed.
                            .pointerInput(swipeThresholdPx) {
                                var totalDrag = 0f
                                var closeRequested = false
                                detectVerticalDragGestures(
                                    onDragStart = {
                                        totalDrag = 0f
                                        closeRequested = false
                                    },
                                    onDragEnd = {
                                        totalDrag = 0f
                                        closeRequested = false
                                    },
                                    onDragCancel = {
                                        totalDrag = 0f
                                        closeRequested = false
                                    },
                                    onVerticalDrag = { change, dragAmount ->
                                        totalDrag += dragAmount
                                        if (!closeRequested && totalDrag >= swipeThresholdPx) {
                                            closeRequested = true
                                            change.consume()
                                            hapticFeedback.performHapticFeedback(
                                                HapticFeedbackType.LongPress,
                                            )
                                            snapDrawerClose = false
                                            isDrawerOpen = false
                                            keyboardController?.hide()
                                            focusManager.clearFocus()
                                        }
                                    },
                                )
                            }
                            .padding(horizontal = 16.dp),
                    ) {
                    AppDrawerHeader(
                        appCount = visibleApps.size,
                        onBack = {
                            snapDrawerClose = false
                            isDrawerOpen = false
                            query = ""
                            focusManager.clearFocus()
                        },
                        onOpenSettings = { showModeDialog = true },
                    )
                    SearchField(
                        value = query,
                        onValueChange = { query = it },
                        onSearch = {
                            val first = visibleApps.firstOrNull()
                            if (query.isNotBlank() && first != null) {
                                launchedFromDrawer = true
                                keyboardController?.hide()
                                focusManager.clearFocus()
                                onLaunchApp(first, null)
                            }
                        },
                        autoFocus = focusSearch,
                        onAutoFocused = { focusSearch = false },
                        modifier = Modifier.padding(top = 16.dp),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 20.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (query.isBlank()) "Tüm uygulamalar" else "Arama sonuçları",
                            color = AstraText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }

                    if (visibleApps.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (apps.isEmpty()) "Uygulamalar yükleniyor…" else "Eşleşen uygulama yok",
                                    color = AstraMuted,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = "Başka bir ad veya paket adı dene",
                                    modifier = Modifier.padding(top = 6.dp),
                                    color = AstraMuted.copy(alpha = 0.65f),
                                    fontSize = 11.sp,
                                )
                            }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 76.dp),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        itemsIndexed(
                            visibleApps,
                            key = { _, app -> app.listKey },
                        ) { index, app ->
                            AppTile(
                                app = app,
                                modifier = Modifier.animateItem(),
                                entranceDelayMillis = entranceDelayMillis(index),
                                isPinned = app.componentName in pinnedComponents,
                                showPinAction = launcherMode == LauncherMode.DRAWER,
                                isFavorite = app.componentName in favoriteComponents,
                                isInFolder = app.componentName in folderComponents,
                                isInHomeFolder = app.componentKey in userFolderComponents,
                                onRemoveHomeFolder = {
                                    homeFolders.firstOrNull { app.componentKey in it.appKeys }?.let { folder ->
                                        onRemoveAppFromFolder(app.componentKey, folder.id)
                                    }
                                },
                                onClick = { sourceBounds ->
                                    launchedFromDrawer = true
                                    keyboardController?.hide()
                                    focusManager.clearFocus()
                                    onLaunchApp(app, sourceBounds)
                                },
                                onTogglePinned = { onTogglePinned(app) },
                                onToggleFavorite = { onToggleFavorite(app) },
                                onToggleFolder = { onToggleFolder(app) },
                            )
                        }
                    }
                }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            // Swipe up anywhere on the desktop to open the
                            // drawer, not only from the search pill. The pager
                            // and any scrolling grid consume their own axes
                            // first, and icon long-press drags consume their
                            // moves, so none of those gestures leak here.
                            .pointerInput(swipeThresholdPx) {
                                var totalDrag = 0f
                                var openRequested = false
                                detectVerticalDragGestures(
                                    onDragStart = {
                                        totalDrag = 0f
                                        openRequested = false
                                    },
                                    onDragEnd = {
                                        totalDrag = 0f
                                        openRequested = false
                                    },
                                    onDragCancel = {
                                        totalDrag = 0f
                                        openRequested = false
                                    },
                                    onVerticalDrag = { change, dragAmount ->
                                        totalDrag += dragAmount
                                        if (!openRequested && totalDrag <= -swipeThresholdPx) {
                                            openRequested = true
                                            change.consume()
                                            hapticFeedback.performHapticFeedback(
                                                HapticFeedbackType.LongPress,
                                            )
                                            isDrawerOpen = true
                                        }
                                    },
                                )
                            },
                    ) {
                    HorizontalPager(
                        state = pagerState,
                        flingBehavior = PagerDefaults.flingBehavior(
                            state = pagerState,
                            snapAnimationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMedium,
                            ),
                            snapPositionalThreshold = 0.4f,
                        ),
                        beyondViewportPageCount = 1,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        key = { page -> page },
                    ) { page ->
                        val pageApps = homePages.getOrNull(page).orEmpty()
                        // Read pager progress in graphics layers so swipes avoid full-page recomposition.
                        val pageOffset = remember(pagerState, page) {
                            derivedStateOf {
                                (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                            }
                        }
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 76.dp),
                            userScrollEnabled = page != 0,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val offset = pageOffset.value.coerceIn(-1f, 1f)
                                    cameraDistance = 24f * density
                                    rotationY = offset * 72f
                                    // The turning page also recedes into depth,
                                    // which reads as layered pages rather than a
                                    // flat 3D spin.
                                    alpha = 1f - offset.absoluteValue * 0.3f
                                    transformOrigin = TransformOrigin(
                                        pivotFractionX = if (offset >= 0f) 1f else 0f,
                                        pivotFractionY = 0.5f,
                                    )
                                },
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                top = 16.dp,
                                end = 16.dp,
                                bottom = 12.dp,
                            ),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            // Service cards live on the first page only.
                            if (page == 0) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    Box(modifier = Modifier.homeWave(order = 0)) {
                                        HomeServiceCards(pageOffset = pageOffset)
                                    }
                                }
                            }
                            if (page == 0 && orderedHomeFolders.isNotEmpty()) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    HomeFolderRow(
                                        folders = orderedHomeFolders,
                                        apps = apps,
                                        onOpenFolder = { openedHomeFolder = it },
                                        onRenameFolder = onRenameHomeFolder,
                                        onBoundsChanged = { key, bounds ->
                                            if (homeItemBounds[key] != bounds) {
                                                homeItemBounds[key] = bounds
                                            }
                                        },
                                        dropTargetFolderId = dragTargetFolderId,
                                    )
                                }
                            }
                            if (page == 0 && folderApps.isNotEmpty()) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    LargeFolderRow(
                                        folders = largeFolders,
                                        folderNames = folderNames,
                                        onLaunchApp = onLaunchApp,
                                        onRemove = onToggleFolder,
                                        onRenameFolder = onRenameFolder,
                                        pageOffset = pageOffset,
                                        )
                                }
                            }
                            if (pageApps.isEmpty() &&
                                (page != 0 || (folderApps.isEmpty() && homeFolders.isEmpty()))
                            ) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    EmptyHomeShortcuts(
                                        modifier = Modifier.fillMaxWidth(),
                                        onOpenDrawer = { isDrawerOpen = true },
                                    )
                                }
                            }
                            itemsIndexed(
                                pageApps,
                                key = { _, app -> app.listKey },
                            ) { index, app ->
                                AppTile(
                                    app = app,
                                    modifier = Modifier
                                        // Reordering and folder drops land with one
                                        // low spring bounce instead of the flat
                                        // default placement.
                                        .animateItem(
                                            fadeInSpec = tween(150, easing = AstraArriveEasing),
                                            placementSpec = spring(
                                                dampingRatio = Spring.DampingRatioLowBouncy,
                                                stiffness = Spring.StiffnessMediumLow,
                                            ),
                                            fadeOutSpec = tween(110),
                                        )
                                        .homeWave(order = 1 + index / 4),
                                    pageOffset = pageOffset,
                                    isPinned = app.componentName in pinnedComponents,
                                    showPinAction = launcherMode == LauncherMode.DRAWER,
                                    isFavorite = app.componentName in favoriteComponents,
                                    isInFolder = app.componentName in folderComponents,
                                    onClick = { sourceBounds -> onLaunchApp(app, sourceBounds) },
                                    onTogglePinned = { onTogglePinned(app) },
                                    onToggleFavorite = { onToggleFavorite(app) },
                                    onToggleFolder = { onToggleFolder(app) },
                                    dragEnabled = !isDrawerOpen,
                                    showActionMenu = true,
                                    isDragging = draggingAppKey == app.componentKey,
                                    isDropTarget = dragTargetKey == app.componentKey,
                                    onBoundsChanged = { key, bounds ->
                                        if (homeItemBounds[key] != bounds) {
                                            homeItemBounds[key] = bounds
                                        }
                                    },
                                    onDragStart = { dragged ->
                                        draggingAppKey = dragged.componentKey
                                        dragPosition = null
                                        dragTargetKey = null
                                        dragTargetFolderId = null
                                    },
                                    onDragMove = { _, position ->
                                        dragPosition = position
                                        val folderTarget = orderedHomeFolders.firstOrNull { folder ->
                                            homeItemBounds[homeFolderItemKey(folder.id)]?.contains(position) == true
                                        }
                                        val appTarget = if (folderTarget == null) {
                                            desktopApps.firstOrNull { candidate ->
                                                candidate.componentKey != draggingAppKey &&
                                                    homeItemBounds[candidate.componentKey]?.contains(position) == true
                                            }
                                        } else null
                                        val nextFolderId = folderTarget?.id
                                        val nextAppKey = appTarget?.componentKey
                                        if (dragTargetFolderId != nextFolderId) dragTargetFolderId = nextFolderId
                                        val nextTarget = nextAppKey ?: nextFolderId?.let(::homeFolderItemKey)
                                        if (dragTargetKey != nextTarget) dragTargetKey = nextTarget
                                    },
                                    onDragEnd = completeHomeDrag,
                                    onDragCancel = {
                                        draggingAppKey = null
                                        dragPosition = null
                                        dragTargetKey = null
                                        dragTargetFolderId = null
                                    },
                                )
                            }
                        }
                    }

                    if (homePageCount > 1) {
                        HomePageIndicator(
                            pageCount = homePageCount,
                            currentPage = { pagerState.currentPage },
                            modifier = Modifier.padding(top = 2.dp, bottom = 2.dp),
                        )
                    }

                    AppDrawerHandle(
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp),
                        onOpenDrawer = { isDrawerOpen = true },
                        onOpenSearch = {
                            focusSearch = true
                            isDrawerOpen = true
                        },
                        onOpenSettings = { showModeDialog = true },
                    )

                    FavoriteDock(
                        favorites = favorites,
                        onLaunchApp = onLaunchApp,
                        onToggleFavorite = onToggleFavorite,
                        onMoveFavorite = onMoveFavorite,
                        onOpenDrawer = { isDrawerOpen = true },
                        modifier = Modifier
                            .homeWave(order = 5)
                            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
                    )
                    }
                }
            }
        }
        val draggedApp = draggingAppKey?.let { key ->
            apps.firstOrNull { it.componentKey == key }
        }
        val density = LocalDensity.current
        if (draggedApp != null) {
            val ghostLift by animateFloatAsState(
                targetValue = if (dragPosition != null) 1f else 0f,
                // The lifted icon pops free of the grid with one spring
                // overshoot, like a sticker peeled off the page.
                animationSpec = spring(
                    dampingRatio = 0.6f,
                    stiffness = 440f,
                ),
                label = "drag-ghost-lift",
            )
            Image(
                bitmap = draggedApp.icon,
                contentDescription = draggedApp.label,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset {
                        val position = dragPosition
                        if (position == null) {
                            IntOffset(-1000, -1000)
                        } else {
                            IntOffset(
                                position.x.roundToInt() - with(density) { 32.dp.roundToPx() },
                                position.y.roundToInt() - with(density) { 32.dp.roundToPx() },
                            )
                        }
                    }
                    .size(64.dp)
                    .graphicsLayer {
                        alpha = ghostLift * 0.96f
                        val lift = 0.92f + 0.14f * ghostLift
                        scaleX = lift
                        scaleY = lift
                        shadowElevation = ghostLift * 24.dp.toPx()
                        shape = IconShape
                        clip = true
                    },
            )
        }
    }

    val activeHomeFolder = openedHomeFolder?.let { opened ->
        homeFolders.firstOrNull { it.id == opened.id }
    }
    activeHomeFolder?.let { folder ->
        HomeFolderDialog(
            folder = folder,
            apps = apps,
            sourceBounds = homeItemBounds[homeFolderItemKey(folder.id)],
            homePresence = homePresence,
            onLaunchApp = onLaunchApp,
            onRemoveApp = { appKey -> onRemoveAppFromFolder(appKey, folder.id) },
            onDismiss = { openedHomeFolder = null },
        )
    }

    if (showModeDialog) {
        LauncherModeDialog(
            selectedMode = launcherMode,
            onSelect = { selected ->
                query = ""
                focusSearch = false
                keyboardController?.hide()
                focusManager.clearFocus()
                onLauncherModeChange(selected)
                showModeDialog = false
            },
            onDismiss = { showModeDialog = false },
        )
    }
    }
}

@Composable
private fun LauncherModeDialog(
    selectedMode: LauncherMode,
    onSelect: (LauncherMode) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ana ekran modu") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LauncherModeOption(
                    title = "Standart",
                    description = "Tüm uygulamalar masaüstünde; klasörler ve favori dock",
                    selected = selectedMode == LauncherMode.STANDARD,
                    onClick = { onSelect(LauncherMode.STANDARD) },
                )
                LauncherModeOption(
                    title = "Çekmece",
                    description = "Masaüstünde sabitlediklerin; yukarı kaydırınca tüm uygulamalar",
                    selected = selectedMode == LauncherMode.DRAWER,
                    onClick = { onSelect(LauncherMode.DRAWER) },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Kapat")
            }
        },
    )
}

@Composable
private fun LauncherModeOption(
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Column(modifier = Modifier.padding(start = 8.dp)) {
            Text(text = title, color = AstraText, fontWeight = FontWeight.SemiBold)
            Text(
                text = description,
                color = AstraMuted,
                fontSize = 11.sp,
            )
        }
    }
}

@Composable
private fun HomePageIndicator(
    pageCount: Int,
    currentPage: () -> Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(pageCount) { page ->
            val selected = page == currentPage()
            val indicatorWidth by animateDpAsState(
                targetValue = if (selected) 16.dp else 6.dp,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
                label = "page-indicator-width",
            )
            val indicatorColor by animateColorAsState(
                targetValue = if (selected) AstraTeal else AstraText.copy(alpha = 0.4f),
                animationSpec = tween(180, easing = FastOutSlowInEasing),
                label = "page-indicator-color",
            )
            Box(
                modifier = Modifier
                    .padding(horizontal = 3.dp)
                    .size(width = indicatorWidth, height = 6.dp)
                    .clip(CircleShape)
                    .background(indicatorColor),
            )
        }
    }
}

@Composable
private fun AppDrawerHandle(
    modifier: Modifier = Modifier,
    onOpenDrawer: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val latestOnOpenDrawer by rememberUpdatedState(onOpenDrawer)
    val hapticFeedback = LocalHapticFeedback.current
    val swipeThresholdPx = with(LocalDensity.current) { DrawerSwipeThreshold.toPx() }
    val searchInteractionSource = remember { MutableInteractionSource() }

    // Search pill: tap it to type right away, swipe it upwards to browse apps.
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(42.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .pointerInput(swipeThresholdPx) {
                    var totalDrag = 0f
                    var drawerRequested = false
                    detectVerticalDragGestures(
                        onDragStart = {
                            totalDrag = 0f
                            drawerRequested = false
                        },
                        onDragEnd = {
                            totalDrag = 0f
                            drawerRequested = false
                        },
                        onDragCancel = {
                            totalDrag = 0f
                            drawerRequested = false
                        },
                        onVerticalDrag = { change, dragAmount ->
                            totalDrag += dragAmount
                            if (!drawerRequested && totalDrag <= -swipeThresholdPx) {
                                drawerRequested = true
                                change.consume()
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                latestOnOpenDrawer()
                            }
                        },
                    )
                }
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Glass)
                    .border(1.dp, GlassEdge, RoundedCornerShape(50))
                    .pressScale(searchInteractionSource, pressedScale = 0.97f)
                    .combinedClickable(
                        interactionSource = searchInteractionSource,
                        onClick = onOpenSearch,
                    )
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Uygulama ara",
                    tint = AstraText,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "Ara",
                    modifier = Modifier.padding(start = 6.dp),
                    color = AstraText,
                    fontSize = 12.sp,
                )
            }
        }
        IconButton(onClick = onOpenSettings, modifier = Modifier.size(42.dp)) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "Ana ekran modu ayarları",
                tint = AstraText,
            )
        }
    }
}

/**
 * Keeps minute ticks and date formatting inside the service-card subtree.
 * The original page-linked left/right split remains attached to both cards.
 */
@Composable
private fun HomeServiceCards(pageOffset: State<Float>?) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(60_000L - System.currentTimeMillis() % 60_000L + 50L)
        }
    }

    val today = now.toLocalDate()
    val dateLabel = remember(today) {
        today.format(DateTimeFormatter.ofPattern("d MMMM", TurkishLocale))
    }
    val weekdayLabel = remember(today) {
        today.format(DateTimeFormatter.ofPattern("EEEE", TurkishLocale))
            .replaceFirstChar { it.titlecase(TurkishLocale) }
    }
    val monthLabel = remember(today) {
        today.format(DateTimeFormatter.ofPattern("MMMM", TurkishLocale))
            .replaceFirstChar { it.titlecase(TurkishLocale) }
    }
    val context = LocalContext.current
    val use24HourClock = AndroidDateFormat.is24HourFormat(context)
    val timeFormatter = remember(use24HourClock) {
        val pattern = AndroidDateFormat.getBestDateTimePattern(
            TurkishLocale,
            if (use24HourClock) "Hm" else "hma",
        )
        DateTimeFormatter.ofPattern(pattern, TurkishLocale)
    }

    Row(
        modifier = Modifier
            .wrapContentWidth()
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        HomeHeroCard(
            time = now.format(timeFormatter),
            date = dateLabel,
            greeting = greetingForHour(now.hour),
            modifier = Modifier.weight(1f),
            pageOffset = pageOffset,
        )
        QuickInfoCard(
            modifier = Modifier.weight(1f),
            label = weekdayLabel,
            value = now.dayOfMonth.toString(),
            detail = monthLabel,
            pageOffset = pageOffset,
        )
    }
}

@Composable
private fun HomeHeroCard(
    time: String,
    date: String,
    greeting: String,
    modifier: Modifier = Modifier,
    pageOffset: State<Float>? = null,
) {
    val rollSplit = Modifier.verticalSplitRoll(pageOffset)
    Box(
        modifier = modifier
            .then(rollSplit)
            .graphicsLayer()
            .height(CardHeight)
            .clip(CardShape)
            .background(
                Brush.linearGradient(
                    listOf(
                        AstraSurfaceRaised.copy(alpha = 0.92f),
                        AstraSurface.copy(alpha = 0.92f),
                    ),
                ),
            ),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(148.dp)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0x5076C4D7), Color(0x0076C4D7)),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(AstraTeal),
                )
                Text(
                    text = "  $greeting",
                    color = AstraMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.1.sp,
                )
                Box(modifier = Modifier.weight(1f))
                Text(
                    text = "YEREL SAAT",
                    color = AstraMuted.copy(alpha = 0.72f),
                    fontSize = 8.sp,
                    letterSpacing = 0.8.sp,
                )
            }
            AnimatedContent(
                targetState = time,
                transitionSpec = {
                    (slideInVertically(tween(180, easing = FastOutSlowInEasing)) { it / 2 } +
                        fadeIn(tween(150))) togetherWith
                        (slideOutVertically(tween(150, easing = FastOutSlowInEasing)) { -it / 2 } +
                            fadeOut(tween(110)))
                },
                label = "clock-minute-transition",
            ) { displayedTime ->
                Text(
                    text = displayedTime,
                    color = AstraTeal,
                    fontSize = if (displayedTime.length > 5) 34.sp else 43.sp,
                    fontWeight = FontWeight.Light,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Text(
                text = date,
                color = AstraText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun QuickInfoCard(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    detail: String,
    pageOffset: State<Float>? = null,
) {
    val rollSplit = Modifier.verticalSplitRoll(pageOffset)
    Box(
        modifier = modifier
            .then(rollSplit)
            .graphicsLayer()
            .height(CardHeight)
            .clip(CardShape)
            .background(
                Brush.linearGradient(
                    listOf(
                        AstraSurfaceRaised.copy(alpha = 0.92f),
                        AstraSurface.copy(alpha = 0.92f),
                    ),
                ),
            ),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 14.dp, bottom = 14.dp)
                .size(8.dp)
                .clip(CircleShape)
                .background(AstraGold),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label.uppercase(TurkishLocale),
                color = AstraRose,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.7.sp,
                maxLines = 1,
            )
            Text(
                text = value,
                color = AstraText,
                fontSize = 56.sp,
                fontWeight = FontWeight.Light,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
            )
            Text(
                text = detail,
                color = AstraMuted,
                fontSize = 12.sp,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun EmptyHomeShortcuts(
    modifier: Modifier = Modifier,
    onOpenDrawer: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .pressScale(interactionSource, pressedScale = 0.985f)
            .clip(CardShape)
            .background(Glass)
            .combinedClickable(interactionSource = interactionSource, onClick = onOpenDrawer)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = null,
            tint = AstraText,
            modifier = Modifier.size(28.dp),
        )
        Text(
            text = "Uygulama ekle",
            modifier = Modifier.padding(top = 8.dp),
            color = AstraText,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
        )
        Text(
            text = "Listeden bir uygulamaya basılı tutup ana ekrana sabitle",
            modifier = Modifier.padding(top = 4.dp),
            color = AstraMuted,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun AppDrawerHeader(
    appCount: Int,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(42.dp)) {
            Icon(
                imageVector = Icons.Default.ArrowBack,
                contentDescription = "Ana ekrana dön",
                tint = AstraText,
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 5.dp),
        ) {
            Text(
                text = "Uygulama çekmecesi",
                color = AstraText,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "$appCount uygulama",
                color = AstraMuted,
                fontSize = 11.sp,
            )
        }
        IconButton(onClick = onOpenSettings, modifier = Modifier.size(42.dp)) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "Ana ekran modu ayarları",
                tint = AstraText,
            )
        }
    }
}

@Composable
private fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    onSearch: () -> Unit,
    autoFocus: Boolean,
    onAutoFocused: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    var fieldFocused by remember { mutableStateOf(false) }
    // Typing focus brightens the pill edge toward teal and adds a faint halo
    // outside it, both drawn without recomposing on every animation frame.
    val focusGlow by animateFloatAsState(
        targetValue = if (fieldFocused) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = 600f,
        ),
        label = "search-focus-glow",
    )
    LaunchedEffect(autoFocus) {
        if (autoFocus) {
            focusRequester.requestFocus()
            keyboardController?.show()
            onAutoFocused()
        }
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .drawBehind {
                val glow = focusGlow
                drawRoundRect(
                    color = lerp(GlassEdge, AstraTeal.copy(alpha = 0.8f), glow),
                    cornerRadius = CornerRadius(size.height / 2f),
                    style = Stroke(width = 1.dp.toPx() + 0.5.dp.toPx() * glow),
                )
                if (glow > 0.02f) {
                    drawRoundRect(
                        color = AstraTeal.copy(alpha = 0.14f * glow),
                        cornerRadius = CornerRadius(size.height / 2f + 4.dp.toPx() * glow),
                        style = Stroke(width = 3.dp.toPx() * glow),
                    )
                }
            },
        shape = RoundedCornerShape(50),
        color = Glass,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = AstraMuted,
                modifier = Modifier.size(20.dp),
            )
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 11.dp)
                    .focusRequester(focusRequester)
                    .onFocusChanged { fieldFocused = it.isFocused },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = AstraText,
                ),
                cursorBrush = SolidColor(AstraText),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                decorationBox = { innerTextField ->
                    Box {
                        if (value.isEmpty()) {
                            Text(
                                text = "Uygulama veya paket adı ara",
                                color = AstraMuted.copy(alpha = 0.75f),
                                fontSize = 12.sp,
                            )
                        }
                        innerTextField()
                    }
                },
            )
            AnimatedVisibility(
                visible = value.isNotEmpty(),
                enter = fadeIn(tween(120)) + scaleIn(tween(160), initialScale = 0.82f),
                exit = fadeOut(tween(100)) + scaleOut(tween(100), targetScale = 0.82f),
            ) {
                IconButton(onClick = { onValueChange("") }, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Aramayı temizle",
                        tint = AstraMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AppTile(
    app: LauncherApp,
    modifier: Modifier = Modifier,
    pageOffset: State<Float>? = null,
    entranceDelayMillis: Long? = null,
    isPinned: Boolean,
    showPinAction: Boolean,
    isFavorite: Boolean,
    isInFolder: Boolean,
    isInHomeFolder: Boolean = false,
    onRemoveHomeFolder: () -> Unit = {},
    onClick: (AndroidRect?) -> Unit,
    onTogglePinned: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleFolder: () -> Unit,
    dragEnabled: Boolean = false,
    showActionMenu: Boolean = false,
    isDragging: Boolean = false,
    isDropTarget: Boolean = false,
    onBoundsChanged: ((String, ComposeRect) -> Unit)? = null,
    onDragStart: (LauncherApp) -> Unit = {},
    onDragMove: (LauncherApp, Offset) -> Unit = { _, _ -> },
    onDragEnd: (LauncherApp) -> Unit = {},
    onDragCancel: () -> Unit = {},
) {
    var menuExpanded by remember(app.componentName) { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val hapticFeedback = LocalHapticFeedback.current
    val rollSplit = Modifier.verticalSplitRoll(pageOffset)
    var launchBounds by remember(app.componentName) { mutableStateOf<AndroidRect?>(null) }
    var tileCoordinates by remember(app.componentName) { mutableStateOf<LayoutCoordinates?>(null) }
    val dragScale by animateFloatAsState(
        targetValue = if (isDragging) 1.08f else 1f,
        // Lifting the icon is rigid; dropping it back lets the tile settle
        // through one gentle bounce so the release feels physical.
        animationSpec = if (isDragging) {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = 700f,
            )
        } else {
            spring(
                dampingRatio = 0.7f,
                stiffness = 480f,
            )
        },
        label = "app-drag-scale",
    )
    val dropTargetGlow by animateFloatAsState(
        targetValue = if (isDropTarget) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = 550f,
        ),
        label = "drop-target-glow",
    )
    // Drawer tiles join the staggered cascade; desktop tiles ride the home
    // wave instead and start with no entrance of their own.
    val entrance = if (entranceDelayMillis != null) {
        Modifier.drawerEntrance(entranceDelayMillis)
    } else {
        Modifier
    }
    val iconTracking = if (pageOffset != null) {
        LocalLaunchIconRegistry.current?.track(app) ?: Modifier
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .then(entrance)
            .then(rollSplit)
            .fillMaxWidth()
            .pressScale(interactionSource)
            .graphicsLayer {
                scaleX = dragScale
                scaleY = dragScale
                alpha = if (isDragging) 0.38f else 1f
                shadowElevation = if (isDragging) 18.dp.toPx() else 0f
            }
            // The drop target ring grows in with one spring, read only in
            // the draw phase so hovering targets do not recompose.
            .drawBehind {
                val glow = dropTargetGlow
                if (glow > 0.02f) {
                    drawRoundRect(
                        color = AstraTeal.copy(alpha = 0.5f + 0.4f * glow),
                        cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                        style = Stroke(width = 2.dp.toPx() * glow),
                    )
                }
            }
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                interactionSource = interactionSource,
                onClick = { onClick(launchBounds) },
                onLongClick = if (dragEnabled) null else ({ menuExpanded = true }),
            )
            .pointerInput(app.componentKey, dragEnabled) {
                if (dragEnabled) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = {
                            menuExpanded = false
                            // Confirm the pickup the moment the icon lifts.
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                            onDragStart(app)
                        },
                        onDragEnd = { onDragEnd(app) },
                        onDragCancel = onDragCancel,
                    ) { change, _ ->
                        change.consume()
                        tileCoordinates?.localToRoot(change.position)?.let { position ->
                            onDragMove(app, position)
                        }
                    }
                }
            }
            .onGloballyPositioned { coordinates ->
                tileCoordinates = coordinates
                onBoundsChanged?.invoke(app.componentKey, coordinates.boundsInRoot())
            }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Image(
                bitmap = app.icon,
                contentDescription = app.label,
                modifier = Modifier
                    .size(56.dp)
                    .then(iconTracking)
                    .clip(IconShape)
                    .onGloballyPositioned { coordinates ->
                        launchBounds = coordinates.androidBoundsInWindow()
                    },
            )
            if (isFavorite) {
                Surface(
                    modifier = Modifier.size(16.dp),
                    shape = CircleShape,
                    color = AstraGold,
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Dock favorisi",
                        tint = AstraSurface,
                        modifier = Modifier.padding(3.dp),
                    )
                }
            }
            if (showActionMenu) {
                Surface(
                    modifier = Modifier
                        .size(24.dp)
                        .align(Alignment.BottomEnd),
                    shape = CircleShape,
                    color = Glass,
                ) {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "${app.label} seçenekleri",
                            tint = AstraText,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
        Text(
            text = app.label,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, start = 1.dp, end = 1.dp),
            color = AstraText,
            style = OnWallpaperShadow,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
        ) {
            if (showPinAction) {
                DropdownMenuItem(
                    text = { Text(if (isPinned) "Ana ekrandan kaldır" else "Ana ekrana sabitle") },
                    onClick = {
                        menuExpanded = false
                        onTogglePinned()
                    },
                )
            }
            DropdownMenuItem(
                text = { Text(if (isFavorite) "Dock'tan kaldır" else "Favori dock'a ekle") },
                onClick = {
                    menuExpanded = false
                    onToggleFavorite()
                },
            )
            if (isInHomeFolder) {
                DropdownMenuItem(
                    text = { Text("Klasörden çıkar") },
                    onClick = {
                        menuExpanded = false
                        onRemoveHomeFolder()
                    },
                )
            } else {
                DropdownMenuItem(
                    text = { Text(if (isInFolder) "Klasörden çıkar" else "Büyük klasöre ekle") },
                    onClick = {
                        menuExpanded = false
                        onToggleFolder()
                    },
                )
            }
        }
    }
}


@Composable
private fun LargeFolderRow(
    folders: List<List<LauncherApp>>,
    folderNames: List<String>,
    onLaunchApp: (LauncherApp, AndroidRect?) -> Unit,
    onRemove: (LauncherApp) -> Unit,
    onRenameFolder: (Int, String) -> Unit,
    pageOffset: State<Float>? = null,
) {
    Row(
        modifier = Modifier
            .wrapContentWidth()
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        repeat(MAX_LARGE_FOLDERS) { index ->
            val folder = folders.getOrNull(index)
            if (folder == null) {
                Box(modifier = Modifier.weight(1f))
            } else {
                LargeFolder(
                    apps = folder,
                    folderIndex = index,
                    folderName = folderNames.getOrNull(index) ?: defaultLargeFolderName(index),
                    onLaunchApp = onLaunchApp,
                    onRemove = onRemove,
                    onRenameFolder = onRenameFolder,
                    modifier = Modifier.weight(1f),
                    pageOffset = pageOffset,
                )
            }
        }
    }
}

@Composable
private fun LargeFolder(
    apps: List<LauncherApp>,
    folderIndex: Int,
    folderName: String,
    onLaunchApp: (LauncherApp, AndroidRect?) -> Unit,
    onRemove: (LauncherApp) -> Unit,
    onRenameFolder: (Int, String) -> Unit,
    modifier: Modifier = Modifier,
    pageOffset: State<Float>? = null,
) {
    var renameDialogOpen by remember(folderIndex) { mutableStateOf(false) }
    var editedName by remember(folderIndex, folderName) { mutableStateOf(folderName) }
    val rollSplit = Modifier.verticalSplitRoll(pageOffset)

    Column(
        modifier = modifier.then(rollSplit).graphicsLayer(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(CardShape)
                .background(Glass)
                .border(1.dp, GlassEdge, CardShape)
                .padding(8.dp),
        ) {
            repeat(LARGE_FOLDER_COLUMNS) { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    repeat(LARGE_FOLDER_COLUMNS) { column ->
                        val app = apps.getOrNull(row * LARGE_FOLDER_COLUMNS + column)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center,
                        ) {
                            AnimatedContent(
                                targetState = app,
                                transitionSpec = {
                                    (fadeIn(tween(150)) +
                                        scaleIn(tween(210, easing = FastOutSlowInEasing), initialScale = 0.9f)) togetherWith
                                        (fadeOut(tween(100)) + scaleOut(tween(120), targetScale = 0.9f))
                                },
                                label = "large-folder-cell-$row-$column",
                            ) { displayedApp ->
                                if (displayedApp != null) {
                                    LargeFolderIcon(
                                        app = displayedApp,
                                        onClick = { sourceBounds -> onLaunchApp(displayedApp, sourceBounds) },
                                        onRemove = { onRemove(displayedApp) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(
                text = folderName,
                modifier = Modifier.padding(start = 6.dp),
                color = AstraText,
                style = OnWallpaperShadow,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            IconButton(
                onClick = {
                    editedName = folderName
                    renameDialogOpen = true
                },
                modifier = Modifier.size(30.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Klasör adını değiştir",
                    tint = AstraMuted,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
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
                        onRenameFolder(folderIndex, editedName)
                        renameDialogOpen = false
                    },
                ) {
                    Text("Kaydet")
                }
            },
            dismissButton = {
                TextButton(onClick = { renameDialogOpen = false }) {
                    Text("İptal")
                }
            },
        )
    }
}

@Composable
private fun LargeFolderIcon(
    app: LauncherApp,
    onClick: (AndroidRect?) -> Unit,
    onRemove: () -> Unit,
) {
    var menuExpanded by remember(app.componentName) { mutableStateOf(false) }
    var launchBounds by remember(app.componentName) { mutableStateOf<AndroidRect?>(null) }
    val interactionSource = remember { MutableInteractionSource() }
    val iconTracking = LocalLaunchIconRegistry.current?.track(app) ?: Modifier
    Box {
        Image(
            bitmap = app.icon,
            contentDescription = app.label,
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
                .aspectRatio(1f)
                .then(iconTracking)
                .clip(IconShape)
                .onGloballyPositioned { coordinates ->
                    launchBounds = coordinates.androidBoundsInWindow()
                }
                .pressScale(interactionSource)
                .combinedClickable(
                    interactionSource = interactionSource,
                    onClick = { onClick(launchBounds) },
                    onLongClick = { menuExpanded = true },
                ),
        )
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
}

@Composable
private fun FavoriteDock(
    favorites: List<LauncherApp>,
    onLaunchApp: (LauncherApp, AndroidRect?) -> Unit,
    onToggleFavorite: (LauncherApp) -> Unit,
    onMoveFavorite: (LauncherApp, Int) -> Unit,
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, GlassEdge, RoundedCornerShape(30.dp)),
        shape = RoundedCornerShape(30.dp),
        color = Glass,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 9.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(MAX_FAVORITES) { index ->
                val app = favorites.getOrNull(index)
                FavoriteDockItem(
                    app = app,
                    index = index,
                    favoriteCount = favorites.size,
                    modifier = Modifier.weight(1f),
                    onClick = { sourceBounds ->
                        if (app == null) onOpenDrawer() else onLaunchApp(app, sourceBounds)
                    },
                    onMove = { offset -> app?.let { onMoveFavorite(it, offset) } },
                    onRemove = { app?.let(onToggleFavorite) },
                )
            }
        }
    }
}

@Composable
private fun FavoriteDockItem(
    app: LauncherApp?,
    index: Int,
    favoriteCount: Int,
    modifier: Modifier = Modifier,
    onClick: (AndroidRect?) -> Unit,
    onMove: (Int) -> Unit,
    onRemove: () -> Unit,
) {
    var menuExpanded by remember(app?.componentName) { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    var launchBounds by remember(app?.componentName) { mutableStateOf<AndroidRect?>(null) }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .pressScale(interactionSource)
                .clip(RoundedCornerShape(16.dp))
                .combinedClickable(
                    interactionSource = interactionSource,
                    onClick = { onClick(launchBounds) },
                    onLongClick = if (app == null) null else {
                        { menuExpanded = true }
                    },
                )
                .padding(horizontal = 2.dp, vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AnimatedContent(
                targetState = app,
                transitionSpec = {
                    (fadeIn(tween(160)) +
                        scaleIn(tween(220, easing = FastOutSlowInEasing), initialScale = 0.88f)) togetherWith
                        (fadeOut(tween(110)) + scaleOut(tween(140), targetScale = 0.9f))
                },
                label = "favorite-dock-slot-$index",
            ) { displayedApp ->
                if (displayedApp != null) {
                    val iconTracking =
                        LocalLaunchIconRegistry.current?.track(displayedApp) ?: Modifier
                    Image(
                        bitmap = displayedApp.icon,
                        contentDescription = displayedApp.label,
                        modifier = Modifier
                            .size(52.dp)
                            .then(iconTracking)
                            .clip(IconShape)
                            .onGloballyPositioned { coordinates ->
                                launchBounds = coordinates.androidBoundsInWindow()
                            },
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(IconShape)
                            .background(Glass),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Dock'a uygulama ekle",
                            tint = AstraText,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
        ) {
            if (index > 0) {
                DropdownMenuItem(
                    text = { Text("Sola taşı") },
                    onClick = {
                        menuExpanded = false
                        onMove(-1)
                    },
                )
            }
            if (index < favoriteCount - 1) {
                DropdownMenuItem(
                    text = { Text("Sağa taşı") },
                    onClick = {
                        menuExpanded = false
                        onMove(1)
                    },
                )
            }
            DropdownMenuItem(
                text = { Text("Dock'tan kaldır") },
                onClick = {
                    menuExpanded = false
                    onRemove()
                },
            )
        }
    }
}
