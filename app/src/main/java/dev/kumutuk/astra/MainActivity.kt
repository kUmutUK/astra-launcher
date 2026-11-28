package dev.kumutuk.astra

import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import androidx.core.view.WindowCompat
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {
    private val apps = mutableStateOf<List<LauncherApp>>(emptyList())
    private val favorites = mutableStateOf<List<LauncherApp>>(emptyList())
    private val pinnedApps = mutableStateOf<List<LauncherApp>>(emptyList())
    private val homeLaunchSerial = mutableStateOf(0)
    private val loader = Executors.newSingleThreadExecutor()
    private lateinit var launcherApps: LauncherApps
    private lateinit var repository: LauncherRepository
    private lateinit var favoritesStore: FavoritesStore
    private lateinit var pinnedAppsStore: PinnedAppsStore
    private var callbackRegistered = false

    private val packageCallback = object : LauncherApps.Callback() {
        override fun onPackageAdded(packageName: String, user: UserHandle) = refreshApps()
        override fun onPackageRemoved(packageName: String, user: UserHandle) = refreshApps()
        override fun onPackageChanged(packageName: String, user: UserHandle) = refreshApps()
        override fun onPackagesAvailable(
            packageNames: Array<out String>,
            user: UserHandle,
            replacing: Boolean,
        ) = refreshApps()

        override fun onPackagesUnavailable(
            packageNames: Array<out String>,
            user: UserHandle,
            replacing: Boolean,
        ) = refreshApps()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = AndroidColor.TRANSPARENT
        window.navigationBarColor = AndroidColor.TRANSPARENT
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        launcherApps = getSystemService(LauncherApps::class.java)
        repository = LauncherRepository(launcherApps, packageName)
        favoritesStore = FavoritesStore(this)
        pinnedAppsStore = PinnedAppsStore(this)

        setContent {
            AstraTheme {
                AstraHomeScreen(
                    apps = apps.value,
                    favorites = favorites.value,
                    pinnedApps = pinnedApps.value,
                    homeLaunchSerial = homeLaunchSerial.value,
                    onLaunchApp = ::launchApp,
                    onToggleFavorite = ::toggleFavorite,
                    onTogglePinned = ::togglePinned,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            homeLaunchSerial.value += 1
        }
    }

    override fun onStart() {
        super.onStart()
        if (!callbackRegistered) {
            launcherApps.registerCallback(packageCallback, Handler(Looper.getMainLooper()))
            callbackRegistered = true
        }
    }

    override fun onResume() {
        super.onResume()
        refreshApps()
    }

    override fun onStop() {
        if (callbackRegistered) {
            launcherApps.unregisterCallback(packageCallback)
            callbackRegistered = false
        }
        super.onStop()
    }

    override fun onDestroy() {
        loader.shutdownNow()
        super.onDestroy()
    }

    private fun refreshApps() {
        if (!::repository.isInitialized || loader.isShutdown) return
        loader.execute {
            val result = runCatching(repository::loadLaunchableApps).getOrElse { emptyList() }
            val favoriteKeys = favoritesStore.loadKeys()
            val pinnedKeys = pinnedAppsStore.loadKeys()
            runOnUiThread {
                if (!isFinishing && !isDestroyed) {
                    apps.value = result
                    favorites.value = resolveFavoriteApps(result, favoriteKeys)
                    pinnedApps.value = resolvePinnedApps(result, pinnedKeys)
                }
            }
        }
    }

    private fun toggleFavorite(app: LauncherApp) {
        val result = favoritesStore.toggle(app.componentName.flattenToString())
        favorites.value = resolveFavoriteApps(apps.value, result.keys)
        val message = when {
            result.limitReached -> "Favori dock en fazla $MAX_FAVORITES uygulama tutabilir"
            result.isPinned -> "${app.label} dock'a eklendi"
            else -> "${app.label} dock'tan kaldırıldı"
        }
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun togglePinned(app: LauncherApp) {
        val result = pinnedAppsStore.toggle(app.componentName.flattenToString())
        pinnedApps.value = resolvePinnedApps(apps.value, result.keys)
        val message = when {
            result.limitReached -> "Ana ekranda en fazla $MAX_HOME_SHORTCUTS kısayol olabilir"
            result.isPinned -> "${app.label} ana ekrana eklendi"
            else -> "${app.label} ana ekrandan kaldırıldı"
        }
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun launchApp(app: LauncherApp) {
        runCatching {
            launcherApps.startMainActivity(app.componentName, app.user, null, null)
        }.onFailure { error ->
            Toast.makeText(
                this,
                "Uygulama açılamadı: ${error.localizedMessage ?: "bilinmeyen hata"}",
                Toast.LENGTH_SHORT,
            ).show()
        }
    }
}
