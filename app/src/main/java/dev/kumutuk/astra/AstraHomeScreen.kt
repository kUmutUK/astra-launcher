package dev.kumutuk.astra

import android.app.role.RoleManager
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.drawable.Drawable
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val TurkishLocale = Locale("tr", "TR")
private val AstraSurface = Color(0xFF1B202B)
private val AstraSurfaceRaised = Color(0xFF252C39)
private val AstraText = Color(0xFFF0F2F7)
private val AstraMuted = Color(0xFFA0A9BA)
private val AstraTeal = Color(0xFF76C4D7)
private val AstraRose = Color(0xFFEAB2C2)
private val AstraGold = Color(0xFFE2B86B)

@Composable
fun AstraHomeScreen(
    apps: List<LauncherApp>,
    favorites: List<LauncherApp>,
    pinnedApps: List<LauncherApp>,
    homeLaunchSerial: Int,
    onLaunchApp: (LauncherApp) -> Unit,
    onToggleFavorite: (LauncherApp) -> Unit,
    onTogglePinned: (LauncherApp) -> Unit,
) {
    val context = LocalContext.current
    val roleManager = remember { context.getSystemService(RoleManager::class.java) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var isDefaultHome by remember {
        mutableStateOf(roleManager?.isRoleHeld(RoleManager.ROLE_HOME) == true)
    }
    var isDrawerOpen by remember { mutableStateOf(false) }
    var homeRolePrompted by rememberSaveable { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var now by remember { mutableStateOf(LocalDateTime.now()) }

    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(30_000L)
        }
    }

    val roleRequest = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        isDefaultHome = roleManager?.isRoleHeld(RoleManager.ROLE_HOME) == true
    }

    // Ask once on first launch so Astra is registered as the system HOME app.
    // The manual action remains available if the user declines the request.
    LaunchedEffect(roleManager) {
        val manager = roleManager ?: return@LaunchedEffect
        if (
            manager.isRoleAvailable(RoleManager.ROLE_HOME) &&
            !manager.isRoleHeld(RoleManager.ROLE_HOME) &&
            !homeRolePrompted
        ) {
            homeRolePrompted = true
            roleRequest.launch(manager.createRequestRoleIntent(RoleManager.ROLE_HOME))
        }
    }

    // Android reuses this singleTask activity for the system HOME intent.
    // Restore the desktop instead of keeping a stale drawer/search surface.
    LaunchedEffect(homeLaunchSerial) {
        isDefaultHome = roleManager?.isRoleHeld(RoleManager.ROLE_HOME) == true
        if (homeLaunchSerial > 0) {
            isDrawerOpen = false
            query = ""
            keyboardController?.hide()
            focusManager.clearFocus()
        }
    }

    // Keep the root Home activity alive. Back closes the app drawer first and
    // otherwise leaves the user on the launcher instead of finishing it.
    BackHandler(enabled = true) {
        when {
            isDrawerOpen -> {
                isDrawerOpen = false
                query = ""
                keyboardController?.hide()
                focusManager.clearFocus()
            }
            query.isNotEmpty() -> {
                query = ""
                keyboardController?.hide()
                focusManager.clearFocus()
            }
            else -> {
                keyboardController?.hide()
                focusManager.clearFocus()
            }
        }
    }

    val visibleApps = remember(apps, query) {
        apps.filter { matchesAppQuery(it.label, it.packageName, query) }
    }
    val dateLabel = remember(now.toLocalDate()) {
        now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", TurkishLocale))
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(TurkishLocale) else it.toString() }
    }
    val monthLabel = remember(now.toLocalDate()) {
        now.format(DateTimeFormatter.ofPattern("MMMM", TurkishLocale))
            .uppercase(TurkishLocale)
    }
    val timeLabel = now.format(DateTimeFormatter.ofPattern("HH:mm", TurkishLocale))
    val homePages = remember(pinnedApps) { pinnedApps.chunked(HOME_PAGE_CAPACITY) }
    val homePageCount = homePages.size
    val pagerState = rememberPagerState(pageCount = { homePageCount.coerceAtLeast(1) })

    LaunchedEffect(homePageCount) {
        if (homePageCount > 0 && pagerState.currentPage >= homePageCount) {
            pagerState.scrollToPage(homePageCount - 1)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF11151D),
                        Color(0xFF171E29),
                        Color(0xFF111720),
                    ),
                ),
            ),
    ) {
        // Ambient fields echo the layered Hyprland desktop without competing
        // with app icons or requiring wallpaper access.
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 18.dp, end = 2.dp)
                .size(230.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0x3376C4D7), Color(0x0076C4D7)),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 0.dp, bottom = 80.dp)
                .size(220.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0x2EEAB2C2), Color(0x00EAB2C2)),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .padding(horizontal = 20.dp),
        ) {
            if (isDrawerOpen) {
                AppDrawerHeader(
                    appCount = visibleApps.size,
                    onBack = {
                        isDrawerOpen = false
                        query = ""
                        focusManager.clearFocus()
                    },
                )
                SearchField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.padding(top = 16.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (query.isBlank()) "TÜM UYGULAMALAR" else "ARAMA SONUÇLARI",
                        color = AstraText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp,
                    )
                    Box(modifier = Modifier.weight(1f))
                    Text(
                        text = "${visibleApps.size}",
                        color = AstraMuted,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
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
                        columns = GridCells.Fixed(4),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(
                            visibleApps,
                            key = { it.componentName.flattenToString() + it.user.hashCode() },
                        ) { app ->
                            AppTile(
                                app = app,
                                isPinned = pinnedApps.any { it.componentName == app.componentName },
                                isFavorite = favorites.any { it.componentName == app.componentName },
                                onClick = {
                                    isDrawerOpen = false
                                    query = ""
                                    keyboardController?.hide()
                                    focusManager.clearFocus()
                                    onLaunchApp(app)
                                },
                                onTogglePinned = { onTogglePinned(app) },
                                onToggleFavorite = { onToggleFavorite(app) },
                            )
                        }
                    }
                }
                Text(
                    text = "ASTRA  /  UYGULAMA ARŞİVİ",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 10.dp),
                    color = AstraMuted.copy(alpha = 0.65f),
                    fontSize = 9.sp,
                    letterSpacing = 1.5.sp,
                    textAlign = TextAlign.Center,
                )
            } else {
                Header(appCount = apps.size)

                if (!isDefaultHome) {
                    Button(
                        onClick = {
                            val intent: Intent? = roleManager
                                ?.takeIf { it.isRoleAvailable(RoleManager.ROLE_HOME) }
                                ?.createRequestRoleIntent(RoleManager.ROLE_HOME)
                            if (intent != null) roleRequest.launch(intent)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AstraSurfaceRaised,
                            contentColor = AstraTeal,
                        ),
                        shape = RoundedCornerShape(18.dp),
                    ) {
                        Text("ASTRA'YI VARSAYILAN ANA EKRAN YAP", fontWeight = FontWeight.SemiBold)
                    }
                }

                HomeHeroCard(
                    time = timeLabel,
                    date = dateLabel,
                    greeting = greetingForHour(now.hour),
                    modifier = Modifier.padding(top = 20.dp),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    QuickInfoCard(
                        modifier = Modifier.weight(1f),
                        label = "BUGÜN",
                        value = now.dayOfMonth.toString().padStart(2, '0'),
                        detail = monthLabel,
                        accent = AstraRose,
                    )
                    QuickInfoCard(
                        modifier = Modifier.weight(1f),
                        label = "UYGULAMA ARŞİVİ",
                        value = apps.size.toString(),
                        detail = "yüklü uygulama",
                        accent = AstraTeal,
                        onClick = { isDrawerOpen = true },
                    )
                }

                SectionHeader(
                    title = "Masaüstü",
                    action = "Tüm uygulamalar",
                    onAction = { isDrawerOpen = true },
                    modifier = Modifier.padding(top = 22.dp, bottom = 10.dp),
                )

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f),
                    key = { page -> page },
                ) { page ->
                    val pageApps = homePages.getOrNull(page).orEmpty()
                    if (pageApps.isEmpty()) {
                        EmptyHomeShortcuts(
                            modifier = Modifier.fillMaxSize(),
                            onOpenDrawer = { isDrawerOpen = true },
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 4.dp, bottom = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(
                                pageApps,
                                key = { it.componentName.flattenToString() + it.user.hashCode() },
                            ) { app ->
                                AppTile(
                                    app = app,
                                    isPinned = true,
                                    isFavorite = favorites.any { it.componentName == app.componentName },
                                    onClick = { onLaunchApp(app) },
                                    onTogglePinned = { onTogglePinned(app) },
                                    onToggleFavorite = { onToggleFavorite(app) },
                                )
                            }
                        }
                    }
                }

                if (homePageCount > 1) {
                    HomePageIndicator(
                        pageCount = homePageCount,
                        currentPage = pagerState.currentPage,
                        modifier = Modifier.padding(top = 2.dp, bottom = 2.dp),
                    )
                }

                FavoriteDock(
                    favorites = favorites,
                    onLaunchApp = onLaunchApp,
                    onToggleFavorite = onToggleFavorite,
                    onOpenDrawer = { isDrawerOpen = true },
                    modifier = Modifier.padding(top = 10.dp),
                )

                AppDrawerHandle(
                    modifier = Modifier.padding(top = 8.dp, bottom = 7.dp),
                    onOpenDrawer = { isDrawerOpen = true },
                )
            }
        }
    }
}

@Composable
private fun HomePageIndicator(
    pageCount: Int,
    currentPage: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(pageCount) { page ->
            Box(
                modifier = Modifier
                    .padding(horizontal = 3.dp)
                    .size(if (page == currentPage) 7.dp else 5.dp)
                    .clip(CircleShape)
                    .background(
                        if (page == currentPage) AstraTeal else AstraMuted.copy(alpha = 0.38f),
                    ),
            )
        }
    }
}

@Composable
private fun AppDrawerHandle(
    modifier: Modifier = Modifier,
    onOpenDrawer: () -> Unit,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(24.dp)
            .combinedClickable(onClick = onOpenDrawer)
            .pointerInput(onOpenDrawer) {
                detectVerticalDragGestures { change, dragAmount ->
                    if (dragAmount < -2f) {
                        change.consume()
                        onOpenDrawer()
                    }
                }
            },
        color = Color.Transparent,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(width = 38.dp, height = 4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(AstraMuted.copy(alpha = 0.52f)),
            )
            Text(
                text = "YUKARI KAYDIR  •  TÜM UYGULAMALAR",
                modifier = Modifier.padding(top = 4.dp),
                color = AstraMuted.copy(alpha = 0.66f),
                fontSize = 7.sp,
                letterSpacing = 1.1.sp,
            )
        }
    }
}

@Composable
private fun Header(appCount: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .shadow(12.dp, RoundedCornerShape(15.dp), ambientColor = Color(0x3376C4D7))
                .clip(RoundedCornerShape(15.dp))
                .background(
                    Brush.linearGradient(listOf(AstraTeal, AstraRose)),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text("A", color = Color(0xFF17212A), fontWeight = FontWeight.Black, fontSize = 21.sp)
        }
        Column(modifier = Modifier.padding(start = 11.dp)) {
            Text(
                text = "ASTRA",
                color = AstraText,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 2.4.sp,
            )
            Text(
                text = "MOBILE  /  HOME ENVIRONMENT",
                color = AstraMuted,
                fontSize = 8.sp,
                letterSpacing = 0.8.sp,
            )
        }
        Box(modifier = Modifier.weight(1f))
        Surface(
            shape = RoundedCornerShape(50),
            color = AstraSurfaceRaised,
        ) {
            Text(
                text = "$appCount APPS",
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                color = AstraTeal,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
            )
        }
    }
}

@Composable
private fun HomeHeroCard(
    time: String,
    date: String,
    greeting: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(14.dp, RoundedCornerShape(30.dp), ambientColor = Color(0x2276C4D7)),
        shape = RoundedCornerShape(30.dp),
        color = AstraSurface,
    ) {
        Box {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 4.dp, end = 2.dp)
                    .size(150.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0x3376C4D7), Color(0x0076C4D7)),
                        ),
                    ),
            )
            Column(modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(AstraTeal),
                    )
                    Text(
                        text = "  $greeting",
                        color = AstraMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.8.sp,
                    )
                    Box(modifier = Modifier.weight(1f))
                    Text(
                        text = "LOCAL TIME",
                        color = AstraMuted.copy(alpha = 0.58f),
                        fontSize = 8.sp,
                        letterSpacing = 1.2.sp,
                    )
                }
                Text(
                    text = time,
                    modifier = Modifier.padding(top = 3.dp),
                    color = AstraText,
                    fontSize = 58.sp,
                    lineHeight = 62.sp,
                    fontWeight = FontWeight.Light,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = (-3).sp,
                )
                Text(
                    text = date,
                    modifier = Modifier.padding(top = 1.dp),
                    color = AstraMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun QuickInfoCard(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    detail: String,
    accent: Color,
    onClick: (() -> Unit)? = null,
) {
    Surface(
        modifier = modifier
            .height(96.dp)
            .then(if (onClick != null) Modifier.combinedClickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(22.dp),
        color = AstraSurface.copy(alpha = 0.96f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    color = AstraMuted,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.0.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = value,
                    modifier = Modifier.padding(top = 2.dp),
                    color = AstraText,
                    fontSize = 26.sp,
                    lineHeight = 29.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = detail,
                    color = AstraMuted,
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    action: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            color = AstraText,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
        )
        Box(modifier = Modifier.weight(1f))
        Surface(
            modifier = Modifier.combinedClickable(onClick = onAction),
            shape = RoundedCornerShape(50),
            color = AstraSurfaceRaised,
        ) {
            Text(
                text = action,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                color = AstraTeal,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun EmptyHomeShortcuts(
    modifier: Modifier = Modifier,
    onOpenDrawer: () -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = AstraSurface.copy(alpha = 0.72f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(AstraSurfaceRaised),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = AstraTeal,
                    modifier = Modifier.size(25.dp),
                )
            }
            Text(
                text = "Masaüstünü oluştur",
                modifier = Modifier.padding(top = 12.dp),
                color = AstraText,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "Uygulama arşivinden sık kullandıklarını ana ekrana sabitle",
                modifier = Modifier
                    .padding(top = 5.dp)
                    .fillMaxWidth(0.86f),
                color = AstraMuted,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                lineHeight = 16.sp,
            )
            Button(
                onClick = onOpenDrawer,
                modifier = Modifier.padding(top = 14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AstraTeal,
                    contentColor = Color(0xFF10232A),
                ),
                shape = RoundedCornerShape(15.dp),
            ) {
                Text("UYGULAMALARI GÖR", fontWeight = FontWeight.Bold, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun AppDrawerHeader(
    appCount: Int,
    onBack: () -> Unit,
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
        Column(modifier = Modifier.padding(start = 5.dp)) {
            Text(
                text = "Uygulama arşivi",
                color = AstraText,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Yüklü uygulamalar ve kısayollar",
                color = AstraMuted,
                fontSize = 10.sp,
            )
        }
        Box(modifier = Modifier.weight(1f))
        Text(
            text = appCount.toString().padStart(2, '0'),
            color = AstraTeal,
            fontSize = 13.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp),
        shape = RoundedCornerShape(19.dp),
        color = AstraSurfaceRaised,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = AstraTeal,
                modifier = Modifier.size(20.dp),
            )
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 11.dp),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = AstraText,
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {}),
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
            if (value.isNotEmpty()) {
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
    isPinned: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onTogglePinned: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    val bitmap = remember(app.componentName, app.icon) { app.icon.asLauncherBitmap() }
    var menuExpanded by remember(app.componentName) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(19.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = { menuExpanded = true },
            )
            .padding(vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Image(
                bitmap = bitmap,
                contentDescription = app.label,
                modifier = Modifier.size(49.dp),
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
                        tint = Color(0xFF2B2418),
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
            color = AstraText.copy(alpha = 0.9f),
            fontSize = 10.sp,
            lineHeight = 13.sp,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
        ) {
            DropdownMenuItem(
                text = { Text(if (isPinned) "Ana ekrandan kaldır" else "Ana ekrana sabitle") },
                onClick = {
                    menuExpanded = false
                    onTogglePinned()
                },
            )
            DropdownMenuItem(
                text = { Text(if (isFavorite) "Dock'tan kaldır" else "Favori dock'a ekle") },
                onClick = {
                    menuExpanded = false
                    onToggleFavorite()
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
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(25.dp),
        color = AstraSurfaceRaised.copy(alpha = 0.97f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 9.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(MAX_FAVORITES) { index ->
                val app = favorites.getOrNull(index)
                FavoriteDockItem(
                    app = app,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (app == null) onOpenDrawer() else onLaunchApp(app)
                    },
                    onLongClick = if (app == null) null else {
                        { onToggleFavorite(app) }
                    },
                )
            }
        }
    }
}

@Composable
private fun FavoriteDockItem(
    app: LauncherApp?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
) {
    val bitmap = if (app == null) {
        null
    } else {
        remember(app.componentName, app.icon) { app.icon.asLauncherBitmap() }
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = 2.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = app?.label,
                modifier = Modifier.size(37.dp),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(37.dp)
                    .clip(CircleShape)
                    .background(AstraSurface),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Dock'a uygulama ekle",
                    tint = AstraTeal,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Text(
            text = app?.label ?: "Ekle",
            color = AstraMuted,
            fontSize = 8.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

private fun Drawable.asLauncherBitmap(): ImageBitmap {
    val sizePx = 160
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val previousBounds = Rect(bounds)
    setBounds(0, 0, sizePx, sizePx)
    draw(canvas)
    bounds = previousBounds
    return bitmap.asImageBitmap()
}
