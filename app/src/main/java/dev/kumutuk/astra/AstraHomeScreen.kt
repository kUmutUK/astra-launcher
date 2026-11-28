package dev.kumutuk.astra

import android.app.role.RoleManager
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.drawable.Drawable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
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

@Composable
fun AstraHomeScreen(
    apps: List<LauncherApp>,
    favorites: List<LauncherApp>,
    onLaunchApp: (LauncherApp) -> Unit,
    onToggleFavorite: (LauncherApp) -> Unit,
) {
    val context = LocalContext.current
    val roleManager = remember { context.getSystemService(RoleManager::class.java) }
    var isDefaultHome by remember { mutableStateOf(roleManager?.isRoleHeld(RoleManager.ROLE_HOME) == true) }
    var query by remember { mutableStateOf("") }
    var now by remember { mutableStateOf(LocalDateTime.now()) }

    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(60_000L)
        }
    }

    val roleRequest = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        isDefaultHome = roleManager?.isRoleHeld(RoleManager.ROLE_HOME) == true
    }

    val visibleApps = remember(apps, query) {
        apps.filter { matchesAppQuery(it.label, it.packageName, query) }
    }
    val dateLabel = remember(now.toLocalDate()) {
        now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", TurkishLocale))
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(TurkishLocale) else it.toString() }
    }
    val monthLabel = remember(now.toLocalDate()) {
        now.format(DateTimeFormatter.ofPattern("MMMM", TurkishLocale)).uppercase(TurkishLocale)
    }
    val timeLabel = now.format(DateTimeFormatter.ofPattern("HH:mm", TurkishLocale))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFF4F6FC),
                        Color(0xFFE9EDF8),
                        Color(0xFFF1F3F9),
                    ),
                ),
            ),
    ) {
        // Soft ambient color fields give the surface depth without requiring wallpaper access.
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 24.dp, end = 8.dp)
                .size(190.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0x557F9CEB), Color(0x007F9CEB)),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 4.dp, bottom = 72.dp)
                .size(220.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0x44B6A4E8), Color(0x00B6A4E8)),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp),
        ) {
            Header(appCount = apps.size)

            ClockCard(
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
                ServiceInfoCard(
                    modifier = Modifier.weight(1f),
                    eyebrow = "BUGÜN",
                    mainText = now.dayOfMonth.toString().padStart(2, '0'),
                    detailText = monthLabel,
                    accent = Color(0xFF687FD1),
                )
                ServiceInfoCard(
                    modifier = Modifier.weight(1f),
                    eyebrow = "UYGULAMALAR",
                    mainText = apps.size.toString(),
                    detailText = "kullanıma hazır",
                    accent = Color(0xFF8B78C8),
                )
            }

            SearchField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.padding(top = 16.dp),
            )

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
                        .padding(top = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFE0E6F7),
                        contentColor = Color(0xFF40548F),
                    ),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Text("Varsayılan ana ekran yap", fontWeight = FontWeight.SemiBold)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (query.isBlank()) "Uygulamalar" else "Arama sonuçları",
                    color = Color(0xFF252B3B),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                )
                Box(modifier = Modifier.weight(1f))
                Text(
                    text = "${visibleApps.size}",
                    color = Color(0xFF727B91),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            if (visibleApps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (apps.isEmpty()) "Uygulamalar yükleniyor…" else "Eşleşen uygulama yok.",
                        color = Color(0xFF727B91),
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(visibleApps, key = { it.componentName.flattenToString() + it.user.hashCode() }) { app ->
                        AppTile(
                            app = app,
                            isFavorite = favorites.any { it.componentName == app.componentName },
                            onClick = { onLaunchApp(app) },
                            onLongClick = { onToggleFavorite(app) },
                        )
                    }
                }
            }

            FavoriteDock(
                favorites = favorites,
                onLaunchApp = onLaunchApp,
                onToggleFavorite = onToggleFavorite,
            )
            Text(
                text = "Bir uygulamaya uzun basarak favorilere ekle veya kaldır",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 5.dp),
                color = Color(0xFF98A0B2),
                fontSize = 9.sp,
                textAlign = TextAlign.Center,
            )
            BottomBrand(isDefaultHome = isDefaultHome)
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
                .size(38.dp)
                .shadow(8.dp, CircleShape, ambientColor = Color(0x228194D9), spotColor = Color(0x228194D9))
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(listOf(Color(0xFF829BE4), Color(0xFF9C8AD8))),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text("A", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
        Column(modifier = Modifier.padding(start = 10.dp)) {
            Text(
                text = "ASTRA",
                color = Color(0xFF293149),
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 2.2.sp,
            )
            Text(
                text = "Akıllı ana ekran",
                color = Color(0xFF7C8498),
                fontSize = 10.sp,
            )
        }
        Box(modifier = Modifier.weight(1f))
        Surface(
            shape = RoundedCornerShape(50),
            color = Color.White.copy(alpha = 0.72f),
        ) {
            Text(
                text = "$appCount uygulama",
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                color = Color(0xFF68728A),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun ClockCard(time: String, date: String, greeting: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(10.dp, RoundedCornerShape(30.dp), ambientColor = Color(0x167184B9), spotColor = Color(0x167184B9)),
        shape = RoundedCornerShape(30.dp),
        color = Color.White.copy(alpha = 0.86f),
    ) {
        Box {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 2.dp)
                    .size(132.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0x55899DE0), Color(0x00899DE0)),
                        ),
                    ),
            )
            Column(modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF8296D5)),
                    )
                    Text(
                        text = "  \$greeting",
                        color = Color(0xFF77829C),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                    )
                }
                Text(
                    text = time,
                    modifier = Modifier.padding(top = 2.dp),
                    color = Color(0xFF252D42),
                    fontSize = 61.sp,
                    lineHeight = 66.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = (-2.8).sp,
                )
                Text(
                    text = date,
                    modifier = Modifier.padding(top = 2.dp),
                    color = Color(0xFF727D96),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun ServiceInfoCard(
    modifier: Modifier = Modifier,
    eyebrow: String,
    mainText: String,
    detailText: String,
    accent: Color,
) {
    Surface(
        modifier = modifier.heightIn(min = 116.dp),
        shape = RoundedCornerShape(24.dp),
        color = Color.White.copy(alpha = 0.78f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = eyebrow,
                    color = Color(0xFF838BA0),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp,
                )
                Text(
                    text = mainText,
                    modifier = Modifier.padding(top = 1.dp),
                    color = Color(0xFF293149),
                    fontSize = 27.sp,
                    lineHeight = 30.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = detailText,
                    color = Color(0xFF858DA1),
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.8f)),
            )
        }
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
        shape = RoundedCornerShape(20.dp),
        color = Color.White.copy(alpha = 0.82f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = Color(0xFF818BA4),
                modifier = Modifier.size(20.dp),
            )
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = Color(0xFF293149),
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {}),
                decorationBox = { innerTextField ->
                    Box {
                        if (value.isEmpty()) {
                            Text(
                                text = "Uygulama veya özellik ara",
                                color = Color(0xFF929AAF),
                                fontSize = 13.sp,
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
                        tint = Color(0xFF818BA4),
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
    isFavorite: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val bitmap = remember(app.componentName, app.icon) { app.icon.asLauncherBitmap() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Image(
                bitmap = bitmap,
                contentDescription = app.label,
                modifier = Modifier.size(53.dp),
            )
            if (isFavorite) {
                Surface(
                    modifier = Modifier.size(17.dp),
                    shape = CircleShape,
                    color = Color(0xFFE9B95E),
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Favorilerde",
                        tint = Color.White,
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
            color = Color(0xFF3B4358),
            fontSize = 10.5.sp,
            lineHeight = 13.sp,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun FavoriteDock(
    favorites: List<LauncherApp>,
    onLaunchApp: (LauncherApp) -> Unit,
    onToggleFavorite: (LauncherApp) -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
        shape = RoundedCornerShape(26.dp),
        color = Color.White.copy(alpha = 0.82f),
    ) {
        if (favorites.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(76.dp)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Favori dock'un hazır",
                    color = Color(0xFF4F5C7A),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Sık kullandığın uygulamalara uzun basarak ekle",
                    color = Color(0xFF9099AD),
                    fontSize = 9.sp,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 9.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                favorites.take(MAX_FAVORITES).forEach { app ->
                    FavoriteDockItem(
                        app = app,
                        modifier = Modifier.weight(1f),
                        onClick = { onLaunchApp(app) },
                        onLongClick = { onToggleFavorite(app) },
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoriteDockItem(
    app: LauncherApp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val bitmap = remember(app.componentName, app.icon) { app.icon.asLauncherBitmap() }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 2.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            bitmap = bitmap,
            contentDescription = app.label,
            modifier = Modifier.size(37.dp),
        )
        Text(
            text = app.label,
            color = Color(0xFF69748D),
            fontSize = 8.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun BottomBrand(isDefaultHome: Boolean) {
    Text(
        text = if (isDefaultHome) "ASTRA  •  ANA EKRAN" else "ASTRA  •  ÖNİZLEME",
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 5.dp, bottom = 8.dp),
        color = Color(0xFF98A0B2),
        fontSize = 9.sp,
        letterSpacing = 1.4.sp,
        textAlign = TextAlign.Center,
    )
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