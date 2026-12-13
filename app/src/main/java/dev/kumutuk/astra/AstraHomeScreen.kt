package dev.kumutuk.astra

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import android.graphics.RectF
import android.text.format.DateFormat as AndroidDateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.sp
import androidx.metrics.performance.PerformanceMetricsState
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import androidx.compose.runtime.withFrameNanos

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

@Composable
private fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.98f,
): Modifier {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = tween(durationMillis = 90, easing = FastOutSlowInEasing),
        label = "press-scale",
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AstraHomeScreen(
    apps: List<LauncherApp>,
    favorites: List<LauncherApp>,
    pinnedApps: List<LauncherApp>,
    folderApps: List<LauncherApp>,
    folderNames: List<String>,
    launcherMode: LauncherMode,
    rootAccessResult: RootAccessResult,
    onCheckRootAccess: () -> Unit,
    rootAnimationResult: RootAnimationResult,
    onReadSystemAnimationScales: () -> Unit,
    onApplySystemAnimationScales: (SystemAnimationScales) -> Unit,
    homeLaunchSerial: Int,
    gestureNavEnabled: Boolean,
    gestureNavRequest: GestureNavRequest?,
    onGestureNavEnabledChange: (Boolean) -> Unit,
    onGestureNavFinished: () -> Unit,
    onLaunchApp: (LauncherApp) -> Unit,
    onToggleFavorite: (LauncherApp) -> Unit,
    onTogglePinned: (LauncherApp) -> Unit,
    onToggleFolder: (LauncherApp) -> Unit,
    onMoveFavorite: (LauncherApp, Int) -> Unit,
    onRenameFolder: (Int, String) -> Unit,
    onLauncherModeChange: (LauncherMode) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    // Both modes enter on the desktop. Drawer mode exposes all apps only
    // after the user opens the swipe-up drawer.
    var isDrawerOpen by remember(launcherMode) {
        mutableStateOf(false)
    }
    var query by remember { mutableStateOf("") }
    var focusSearch by remember { mutableStateOf(false) }
    var showModeDialog by remember { mutableStateOf(false) }
    var showSystemAnimationDialog by remember { mutableStateOf(false) }
    var transitionOrigin by remember {
        mutableStateOf(LauncherTransitionOrigin.USER_INTERACTION)
    }
    val animateLauncherMotion = shouldAnimateLauncherMotion(transitionOrigin)
    val drawerScrimProgress = animateFloatAsState(
        targetValue = if (isDrawerOpen) 1f else 0f,
        animationSpec = if (animateLauncherMotion) {
            tween(durationMillis = 260, easing = FastOutSlowInEasing)
        } else {
            snap()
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

    val desktopAppKeys = remember(apps, pinnedApps, folderApps, launcherMode) {
        selectDesktopAppKeys(
            mode = launcherMode,
            allAppKeys = apps.map { it.componentKey },
            pinnedKeys = pinnedApps.map { it.componentKey },
            folderKeys = folderApps.map { it.componentKey },
        )
    }
    val desktopApps = remember(apps, desktopAppKeys) {
        val appsByKey = apps.associateBy { it.componentKey }
        desktopAppKeys.mapNotNull(appsByKey::get)
    }
    val firstPageCapacity = if (folderApps.isNotEmpty()) {
        HOME_WIDGET_FOLDER_PAGE_CAPACITY
    } else {
        HOME_WIDGET_PAGE_CAPACITY
    }
    val homePages = remember(desktopApps, firstPageCapacity) {
        splitHomePages(items = desktopApps, firstPageSize = firstPageCapacity)
    }
    val homePageCount = homePages.size
    val largeFolders = remember(folderApps) { splitIntoLargeFolders(folderApps) }
    val pagerState = rememberPagerState(pageCount = { homePageCount.coerceAtLeast(1) })
    val desktopIconBounds = remember { mutableStateMapOf<String, RectF>() }
    val dockIconBounds = remember { mutableStateMapOf<String, RectF>() }
    val folderIconBounds = remember { mutableStateMapOf<String, RectF>() }
    val onDesktopIconBoundsChanged: (String, RectF) -> Unit = { key, bounds ->
        if (desktopIconBounds[key] != bounds) desktopIconBounds[key] = RectF(bounds)
    }
    val onDockIconBoundsChanged: (String, RectF) -> Unit = { key, bounds ->
        if (dockIconBounds[key] != bounds) dockIconBounds[key] = RectF(bounds)
    }
    val onFolderIconBoundsChanged: (String, RectF) -> Unit = { key, bounds ->
        if (folderIconBounds[key] != bounds) folderIconBounds[key] = RectF(bounds)
    }
    val gestureTarget = remember(gestureNavRequest, apps) {
        gestureNavRequest?.let { request ->
            apps.firstOrNull {
                it.componentName == request.componentName && it.user == request.user
            }
        }
    }
    val gestureTargetBounds = gestureTarget?.let {
        desktopIconBounds[it.listKey]
            ?: dockIconBounds[it.listKey]
            ?: folderIconBounds[it.listKey]
    }
    val hiddenDesktopIconKey = gestureTarget?.listKey?.takeIf {
        desktopIconBounds[it] != null && gestureNavEnabled && gestureNavRequest != null
    }
    val hiddenDockIconKey = gestureTarget?.listKey?.takeIf {
        desktopIconBounds[it] == null && dockIconBounds[it] != null &&
            gestureNavEnabled && gestureNavRequest != null
    }
    val hiddenFolderIconKey = gestureTarget?.listKey?.takeIf {
        desktopIconBounds[it] == null && dockIconBounds[it] == null &&
            folderIconBounds[it] != null && gestureNavEnabled && gestureNavRequest != null
    }
    val gestureTargetPage = gestureTarget?.let { target ->
        homePages.indexOfFirst { page -> page.any { it.listKey == target.listKey } }
    } ?: -1
    val homeRestorePage = if (
        gestureNavEnabled && gestureNavRequest != null && gestureTargetPage >= 0
    ) {
        gestureTargetPage
    } else {
        0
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
                pagerState.isScrollInProgress -> "home_swipe"
                else -> "idle"
            }
        }.collect { interaction ->
            metricsStateHolder.state?.putState("AstraInteraction", interaction)
        }
    }

    // External task transitions belong to Android/ColorOS, not to a second
    // launcher-owned drawer/scrim animation. Keep the suppression through the
    // first composed frame, then restore normal user-driven drawer motion.
    LaunchedEffect(transitionOrigin) {
        if (transitionOrigin != LauncherTransitionOrigin.USER_INTERACTION) {
            withFrameNanos { }
            transitionOrigin = LauncherTransitionOrigin.USER_INTERACTION
        }
    }

    // Android reuses this singleTask activity for the system HOME intent.
    // Restore the desktop synchronously while Quickstep performs the task
    // transition. Never animate the pager or drawer on top of that transition.
    LaunchedEffect(homeLaunchSerial) {
        if (homeLaunchSerial > 0) {
            desktopIconBounds.clear()
            dockIconBounds.clear()
            folderIconBounds.clear()
            transitionOrigin = LauncherTransitionOrigin.SYSTEM_HOME_HANDOFF
            isDrawerOpen = false
            query = ""
            keyboardController?.hide()
            focusManager.clearFocus()
            pagerState.scrollToPage(homeRestorePage)
        }
    }

    // Drawer-origin app launches are another system handoff: close the drawer
    // without a competing Compose fade/slide while Android opens the app.
    val launchFromDrawer: (LauncherApp) -> Unit = { app ->
        transitionOrigin = LauncherTransitionOrigin.APP_LAUNCH_HANDOFF
        isDrawerOpen = false
        query = ""
        keyboardController?.hide()
        focusManager.clearFocus()
        onLaunchApp(app)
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
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding(),
        ) {
            AnimatedContent(
                targetState = isDrawerOpen,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    if (animateLauncherMotion) {
                        val enter = fadeIn(tween(160)) +
                            slideInVertically(tween(180, easing = FastOutSlowInEasing)) {
                                if (targetState) it / 18 else -it / 24
                            }
                        val exit = fadeOut(tween(120)) +
                            slideOutVertically(tween(140, easing = FastOutSlowInEasing)) {
                                if (targetState) -it / 28 else it / 18
                            }
                        enter togetherWith exit
                    } else {
                        EnterTransition.None togetherWith ExitTransition.None
                    }
                },
                label = "home-drawer-transition",
            ) { drawerOpen ->
                if (drawerOpen) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                    ) {
                    AppDrawerHeader(
                        appCount = visibleApps.size,
                        onBack = {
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
                                launchFromDrawer(first)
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
                        items(
                            visibleApps,
                            key = { it.listKey },
                        ) { app ->
                            AppTile(
                                app = app,
                                modifier = Modifier.animateItem(),
                                isPinned = app.componentName in pinnedComponents,
                                showPinAction = launcherMode == LauncherMode.DRAWER,
                                isFavorite = app.componentName in favoriteComponents,
                                isInFolder = app.componentName in folderComponents,
                                onClick = { launchFromDrawer(app) },
                                onTogglePinned = { onTogglePinned(app) },
                                onToggleFavorite = { onToggleFavorite(app) },
                                onToggleFolder = { onToggleFolder(app) },
                            )
                        }
                    }
                }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                    HorizontalPager(
                        state = pagerState,
                        beyondViewportPageCount = 1,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        key = { page -> page },
                    ) { page ->
                        val pageApps = homePages.getOrNull(page).orEmpty()
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 76.dp),
                            userScrollEnabled = page != 0,
                            modifier = Modifier.fillMaxSize(),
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
                                    HomeServiceCards()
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
                                        onIconBoundsChanged = onFolderIconBoundsChanged,
                                        hiddenIconKey = hiddenFolderIconKey,
                                    )
                                }
                            }
                            if (pageApps.isEmpty() && (page != 0 || folderApps.isEmpty())) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    EmptyHomeShortcuts(
                                        modifier = Modifier.fillMaxWidth(),
                                        onOpenDrawer = { isDrawerOpen = true },
                                    )
                                }
                            }
                            itemsIndexed(
                                pageApps,
                                key = { _, app -> app.componentKey + app.user.hashCode() },
                            ) { index, app ->
                                AppTile(
                                    app = app,
                                    modifier = Modifier.animateItem(),
                                                                        isPinned = app.componentName in pinnedComponents,
                                    showPinAction = launcherMode == LauncherMode.DRAWER,
                                    isFavorite = app.componentName in favoriteComponents,
                                    isInFolder = app.componentName in folderComponents,
                                    onClick = { onLaunchApp(app) },
                                    onIconBoundsChanged = onDesktopIconBoundsChanged,
                                    hideIcon = hiddenDesktopIconKey == app.listKey,
                                    onTogglePinned = { onTogglePinned(app) },
                                    onToggleFavorite = { onToggleFavorite(app) },
                                    onToggleFolder = { onToggleFolder(app) },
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
                        onIconBoundsChanged = onDockIconBoundsChanged,
                        hiddenIconKey = hiddenDockIconKey,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
                    )
                    }
                }
            }
        }
        if (
            gestureNavEnabled &&
            gestureNavRequest != null &&
            gestureTarget != null &&
            gestureTargetBounds != null
        ) {
            GestureNavReturnOverlay(
                request = gestureNavRequest,
                icon = gestureTarget.icon,
                bounds = gestureTargetBounds,
                onFinished = onGestureNavFinished,
            )
        }
    }

    if (showModeDialog) {
        LauncherModeDialog(
            selectedMode = launcherMode,
            rootAccessResult = rootAccessResult,
            gestureNavEnabled = gestureNavEnabled,
            onGestureNavEnabledChange = onGestureNavEnabledChange,
            onCheckRootAccess = onCheckRootAccess,
            onOpenSystemAnimations = {
                showModeDialog = false
                showSystemAnimationDialog = true
                onReadSystemAnimationScales()
            },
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
    if (showSystemAnimationDialog) {
        SystemAnimationDialog(
            result = rootAnimationResult,
            onRead = onReadSystemAnimationScales,
            onApply = onApplySystemAnimationScales,
            onDismiss = { showSystemAnimationDialog = false },
        )
    }
}

@Composable
private fun LauncherModeDialog(
    selectedMode: LauncherMode,
    rootAccessResult: RootAccessResult,
    gestureNavEnabled: Boolean,
    onGestureNavEnabledChange: (Boolean) -> Unit,
    onCheckRootAccess: () -> Unit,
    onOpenSystemAnimations: () -> Unit,
    onSelect: (LauncherMode) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Astra ayarları") },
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
                Text(
                    text = "Root erişimi",
                    color = AstraText,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Text(
                    text = rootAccessResult.message,
                    color = AstraMuted,
                    fontSize = 11.sp,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "GestureNavContract dönüş animasyonu",
                            color = AstraText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = "Root gerektirmez. Uygulamadan ana ekrana dönüşte simge yüzeyini Android'e bildirir; Quickstep değildir ve ColorOS gibi ROM'larda uyumsuz olabilir.",
                            color = AstraMuted,
                            fontSize = 10.sp,
                        )
                    }
                    Switch(
                        checked = gestureNavEnabled,
                        onCheckedChange = onGestureNavEnabledChange,
                    )
                }
                Text(
                    text = "Root yalnızca dokunduğunda istenir. Astra, serbest shell komutu çalıştırmaz; sistem animasyonları için yalnızca üç sabit Android ayarını yönetir.",
                    color = AstraMuted.copy(alpha = 0.8f),
                    fontSize = 10.sp,
                )
                TextButton(
                    onClick = onCheckRootAccess,
                    enabled = rootAccessResult.status != RootAccessStatus.CHECKING,
                ) {
                    Text(
                        if (rootAccessResult.status == RootAccessStatus.CHECKING) {
                            "Kontrol ediliyor…"
                        } else {
                            "Root erişimini denetle"
                        },
                    )
                }
                if (rootAccessResult.status == RootAccessStatus.GRANTED) {
                    TextButton(onClick = onOpenSystemAnimations) {
                        Text("Sistem animasyonlarını yönet")
                    }
                }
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
private fun SystemAnimationDialog(
    result: RootAnimationResult,
    onRead: () -> Unit,
    onApply: (SystemAnimationScales) -> Unit,
    onDismiss: () -> Unit,
) {
    var values by remember { mutableStateOf(SystemAnimationScales.defaults()) }
    LaunchedEffect(result.scales) {
        result.scales?.let { values = it }
    }
    val busy = result.status == RootAnimationStatus.LOADING ||
        result.status == RootAnimationStatus.APPLYING

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sistem animasyonları") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = result.message,
                    color = AstraMuted,
                    fontSize = 11.sp,
                )
                SystemAnimationScaleSlider(
                    title = "Pencere animasyonu",
                    value = values.window,
                    onValueChange = { values = values.copy(window = it) },
                )
                SystemAnimationScaleSlider(
                    title = "Uygulama geçişi",
                    value = values.transition,
                    onValueChange = { values = values.copy(transition = it) },
                )
                SystemAnimationScaleSlider(
                    title = "Animator süresi",
                    value = values.animator,
                    onValueChange = { values = values.copy(animator = it) },
                )
                Text(
                    text = "0x animasyonu kapatır · 1x varsayılan · 10x çok yavaş",
                    color = AstraMuted,
                    fontSize = 10.sp,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextButton(
                        onClick = { values = SystemAnimationScales.defaults() },
                        enabled = !busy,
                    ) {
                        Text("Hepsini 1x yap")
                    }
                    TextButton(
                        onClick = { values = SystemAnimationScales.disabled() },
                        enabled = !busy,
                    ) {
                        Text("Hepsini kapat")
                    }
                }
                TextButton(onClick = onRead, enabled = !busy) {
                    Text("Değerleri yeniden oku")
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onApply(values) },
                enabled = !busy,
            ) {
                Text(if (result.status == RootAnimationStatus.APPLYING) "Uygulanıyor…" else "Uygula")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Kapat")
            }
        },
    )
}


@Composable
private fun GestureNavReturnOverlay(
    request: GestureNavRequest,
    icon: androidx.compose.ui.graphics.ImageBitmap,
    bounds: RectF,
    onFinished: () -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val width = with(density) { bounds.width().coerceAtLeast(1f).toDp() }
    val height = with(density) { bounds.height().coerceAtLeast(1f).toDp() }
    val surfaceView = remember(context) { GestureNavReturnSurfaceView(context) }

    androidx.compose.runtime.DisposableEffect(surfaceView) {
        onDispose { surfaceView.release() }
    }

    AndroidView(
        factory = { surfaceView },
        modifier = Modifier
            .offset {
                IntOffset(bounds.left.roundToInt(), bounds.top.roundToInt())
            }
            .size(width, height),
        update = { view ->
            view.bind(
                request = request,
                bitmap = icon.asAndroidBitmap(),
                position = bounds,
                onFinished = onFinished,
            )
        },
    )
}

@Composable
private fun SystemAnimationScaleSlider(
    title: String,
    value: Float,
    onValueChange: (Float) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = "$title · ${String.format(Locale.US, "%.1f", value)}x",
            color = AstraText,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0f..10f,
            steps = 19,
        )
    }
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
    val swipeThresholdPx = with(LocalDensity.current) { 48.dp.toPx() }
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
private fun HomeServiceCards() {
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
                    )
        QuickInfoCard(
            modifier = Modifier.weight(1f),
            label = weekdayLabel,
            value = now.dayOfMonth.toString(),
            detail = monthLabel,
                    )
    }
}

@Composable
private fun HomeHeroCard(
    time: String,
    date: String,
    greeting: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            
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
                    fadeIn(tween(120)) togetherWith fadeOut(tween(120))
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
) {
    Box(
        modifier = modifier
            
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
            .border(1.dp, GlassEdge, RoundedCornerShape(50)),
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
                    .focusRequester(focusRequester),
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
                enter = fadeIn(tween(120)),
                exit = fadeOut(tween(100)),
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
    isPinned: Boolean,
    showPinAction: Boolean,
    isFavorite: Boolean,
    isInFolder: Boolean,
    onClick: () -> Unit,
    onTogglePinned: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleFolder: () -> Unit,
    onIconBoundsChanged: ((String, RectF) -> Unit)? = null,
    hideIcon: Boolean = false,
) {
    var menuExpanded by remember(app.componentName) { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(interactionSource)
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                interactionSource = interactionSource,
                onClick = onClick,
                onLongClick = { menuExpanded = true },
            )
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Image(
                bitmap = app.icon,
                contentDescription = app.label,
                modifier = Modifier
                    .size(56.dp)
                    .clip(IconShape)
                    .graphicsLayer { alpha = if (hideIcon) 0f else 1f }
                    .onGloballyPositioned { coordinates ->
                        val bounds = coordinates.boundsInWindow()
                        onIconBoundsChanged?.invoke(
                            app.listKey,
                            RectF(bounds.left, bounds.top, bounds.right, bounds.bottom),
                        )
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


@Composable
private fun LargeFolderRow(
    folders: List<List<LauncherApp>>,
    folderNames: List<String>,
    onLaunchApp: (LauncherApp) -> Unit,
    onRemove: (LauncherApp) -> Unit,
    onRenameFolder: (Int, String) -> Unit,
    onIconBoundsChanged: ((String, RectF) -> Unit)? = null,
    hiddenIconKey: String? = null,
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
                    onIconBoundsChanged = onIconBoundsChanged,
                    hiddenIconKey = hiddenIconKey,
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
    onLaunchApp: (LauncherApp) -> Unit,
    onRemove: (LauncherApp) -> Unit,
    onRenameFolder: (Int, String) -> Unit,
    modifier: Modifier = Modifier,
    onIconBoundsChanged: ((String, RectF) -> Unit)? = null,
    hiddenIconKey: String? = null,
) {
    var renameDialogOpen by remember(folderIndex) { mutableStateOf(false) }
    var editedName by remember(folderIndex, folderName) { mutableStateOf(folderName) }

    Column(
        modifier = modifier,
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
                                    fadeIn(tween(120)) togetherWith fadeOut(tween(100))
                                },
                                label = "large-folder-cell-$row-$column",
                            ) { displayedApp ->
                                if (displayedApp != null) {
                                    LargeFolderIcon(
                                        app = displayedApp,
                                        onClick = { onLaunchApp(displayedApp) },
                                        onRemove = { onRemove(displayedApp) },
                                        onIconBoundsChanged = onIconBoundsChanged,
                                        hideIcon = hiddenIconKey == displayedApp.listKey,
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
    onClick: () -> Unit,
    onRemove: () -> Unit,
    onIconBoundsChanged: ((String, RectF) -> Unit)? = null,
    hideIcon: Boolean = false,
) {
    var menuExpanded by remember(app.componentName) { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    Box {
        Image(
            bitmap = app.icon,
            contentDescription = app.label,
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
                .aspectRatio(1f)
                .clip(IconShape)
                .graphicsLayer { alpha = if (hideIcon) 0f else 1f }
                .onGloballyPositioned { coordinates ->
                    val bounds = coordinates.boundsInWindow()
                    onIconBoundsChanged?.invoke(
                        app.listKey,
                        RectF(bounds.left, bounds.top, bounds.right, bounds.bottom),
                    )
                }
                .pressScale(interactionSource)
                .combinedClickable(
                    interactionSource = interactionSource,
                    onClick = onClick,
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
    onLaunchApp: (LauncherApp) -> Unit,
    onToggleFavorite: (LauncherApp) -> Unit,
    onMoveFavorite: (LauncherApp, Int) -> Unit,
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier,
    onIconBoundsChanged: ((String, RectF) -> Unit)? = null,
    hiddenIconKey: String? = null,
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
                    onClick = {
                        if (app == null) onOpenDrawer() else onLaunchApp(app)
                    },
                    onMove = { offset -> app?.let { onMoveFavorite(it, offset) } },
                    onRemove = { app?.let(onToggleFavorite) },
                    onIconBoundsChanged = onIconBoundsChanged,
                    hideIcon = hiddenIconKey == app?.listKey,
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
    onClick: () -> Unit,
    onMove: (Int) -> Unit,
    onRemove: () -> Unit,
    onIconBoundsChanged: ((String, RectF) -> Unit)? = null,
    hideIcon: Boolean = false,
) {
    var menuExpanded by remember(app?.componentName) { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .pressScale(interactionSource)
                .clip(RoundedCornerShape(16.dp))
                .combinedClickable(
                    interactionSource = interactionSource,
                    onClick = onClick,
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
                    fadeIn(tween(120)) togetherWith fadeOut(tween(100))
                },
                label = "favorite-dock-slot-$index",
            ) { displayedApp ->
                if (displayedApp != null) {
                    Image(
                        bitmap = displayedApp.icon,
                        contentDescription = displayedApp.label,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(IconShape)
                            .graphicsLayer { alpha = if (hideIcon) 0f else 1f }
                            .onGloballyPositioned { coordinates ->
                                val bounds = coordinates.boundsInWindow()
                                onIconBoundsChanged?.invoke(
                                    displayedApp.listKey,
                                    RectF(bounds.left, bounds.top, bounds.right, bounds.bottom),
                                )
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
