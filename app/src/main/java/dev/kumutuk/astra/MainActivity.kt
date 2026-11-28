package dev.kumutuk.astra

import android.app.ActivityOptions
import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.graphics.Rect
import android.view.View
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.metrics.performance.JankStats
import androidx.metrics.performance.PerformanceMetricsState
import androidx.compose.runtime.mutableStateOf
import androidx.core.view.WindowCompat
import java.util.concurrent.Executors

private data class ResolvedLaunchBounds(
    val sourceBoundsOnScreen: Rect,
    val startBoundsInSourceView: Rect,
)

private fun View.resolveLaunchBounds(boundsInWindow: Rect): ResolvedLaunchBounds {
    val windowLocation = IntArray(2)
    val screenLocation = IntArray(2)
    getLocationInWindow(windowLocation)
    getLocationOnScreen(screenLocation)

    val localBounds = Rect(boundsInWindow).apply {
        offset(-windowLocation[0], -windowLocation[1])
    }
    val screenBounds = Rect(localBounds).apply {
        offset(screenLocation[0], screenLocation[1])
    }
    return ResolvedLaunchBounds(
        sourceBoundsOnScreen = screenBounds,
        startBoundsInSourceView = localBounds,
    )
}

class MainActivity : ComponentActivity() {
    private val apps = mutableStateOf(retainedApps)
    private val favorites = mutableStateOf<List<LauncherApp>>(emptyList())
    private val pinnedApps = mutableStateOf<List<LauncherApp>>(emptyList())
    private val folderApps = mutableStateOf<List<LauncherApp>>(emptyList())
    private val folderNames = mutableStateOf<List<String>>(emptyList())
    private val launcherMode = mutableStateOf(LauncherMode.STANDARD)
    private val homeLaunchSerial = mutableStateOf(0)
    private val loader = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val refreshRunnable = Runnable { loadApps() }

    private lateinit var launcherApps: LauncherApps
    private lateinit var repository: LauncherRepository
    private lateinit var favoritesStore: FavoritesStore
    private lateinit var pinnedAppsStore: PinnedAppsStore
    private lateinit var largeFolderStore: LargeFolderStore
    private lateinit var launcherModeStore: LauncherModeStore
    private var callbackRegistered = false
    private var homeRoleRequestInFlight = false
    private var jankStats: JankStats? = null

    // Debug-only frame reporting. Healthy frames do not allocate log messages.
    private val jankFrameListener = JankStats.OnFrameListener { frameData ->
        if (frameData.isJank) {
            val durationMs = frameData.frameDurationUiNanos / 1_000_000L
            Log.w(JANK_TAG, "slow frame ${durationMs}ms $frameData")
        }
    }

    private val homeRoleRequest = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        homeRoleRequestInFlight = false
        if (isHomeRoleHeld()) {
            enterSystemHome()
        } else {
            Toast.makeText(
                this,
                "Astra varsayılan ana ekran olarak seçilmedi.",
                Toast.LENGTH_LONG,
            ).show()
            finish()
        }
    }

    private val packageCallback = object : LauncherApps.Callback() {
        override fun onPackageAdded(packageName: String, user: UserHandle) =
            refreshApps(packageName)

        override fun onPackageRemoved(packageName: String, user: UserHandle) =
            refreshApps(packageName)

        override fun onPackageChanged(packageName: String, user: UserHandle) =
            refreshApps(packageName)

        override fun onPackagesAvailable(
            packageNames: Array<out String>,
            user: UserHandle,
            replacing: Boolean,
        ) = refreshApps(*packageNames)

        override fun onPackagesUnavailable(
            packageNames: Array<out String>,
            user: UserHandle,
            replacing: Boolean,
        ) = refreshApps(*packageNames)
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

        // Use the application context so the process-retained repository cannot leak this Activity.
        launcherApps = applicationContext.getSystemService(LauncherApps::class.java)
        repository = retainedRepository ?: LauncherRepository(launcherApps, packageName).also {
            retainedRepository = it
        }
        favoritesStore = FavoritesStore(this)
        pinnedAppsStore = PinnedAppsStore(this)
        largeFolderStore = LargeFolderStore(this)
        launcherModeStore = LauncherModeStore(this)
        folderNames.value = largeFolderStore.loadNames()
        launcherMode.value = launcherModeStore.load()
        // A recreated HOME Activity can immediately display the last complete
        // app snapshot and restore its persisted groupings without a blank grid.
        if (apps.value.isNotEmpty()) restoreAppSelections(apps.value)

        if (!callbackRegistered) {
            launcherApps.registerCallback(packageCallback, mainHandler)
            callbackRegistered = true
        }

        setContent {
            AstraTheme {
                AstraHomeScreen(
                    apps = apps.value,
                    favorites = favorites.value,
                    pinnedApps = pinnedApps.value,
                    folderApps = folderApps.value,
                    folderNames = folderNames.value,
                    launcherMode = launcherMode.value,
                    homeLaunchSerial = homeLaunchSerial.value,
                    onLaunchApp = ::launchApp,
                    onToggleFavorite = ::toggleFavorite,
                    onTogglePinned = ::togglePinned,
                    onToggleFolder = ::toggleFolder,
                    onMoveFavorite = ::moveFavorite,
                    onRenameFolder = ::renameFolder,
                    onLauncherModeChange = ::setLauncherMode,
                )
            }
        }

        if (isLauncherSetupIntent(intent)) {
            window.decorView.post { beginHomeRoleSetup() }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        when {
            isLauncherSetupIntent(intent) -> window.decorView.post { beginHomeRoleSetup() }
            intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME) -> {
                homeLaunchSerial.value += 1
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (isHomeRoleHeld()) disableSetupEntry()
        startJankTracking()
        // Package callbacks keep the snapshot current while HOME is stopped.
        // Do not rescan every installed app on each return from another app.
        if (apps.value.isEmpty()) refreshApps()
    }

    override fun onPause() {
        jankStats?.isTrackingEnabled = false
        super.onPause()
    }

    override fun onDestroy() {
        jankStats?.isTrackingEnabled = false
        jankStats = null
        mainHandler.removeCallbacks(refreshRunnable)
        if (callbackRegistered) {
            launcherApps.unregisterCallback(packageCallback)
            callbackRegistered = false
        }
        loader.shutdownNow()
        super.onDestroy()
    }

    private fun startJankTracking() {
        if ((applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) == 0) return

        val tracker = jankStats ?: runCatching {
            JankStats.createAndTrack(window, jankFrameListener)
        }.onFailure { error ->
            Log.w(TAG, "Unable to initialize frame pacing diagnostics", error)
        }.getOrNull() ?: return

        jankStats = tracker
        PerformanceMetricsState.getHolderForHierarchy(window.decorView).state?.apply {
            putState("Activity", "AstraHome")
            putState("AstraInteraction", "idle")
        }
        tracker.isTrackingEnabled = true
    }

    private fun isLauncherSetupIntent(intent: Intent?): Boolean =
        intent?.action == Intent.ACTION_MAIN &&
            intent.hasCategory(Intent.CATEGORY_LAUNCHER)

    private fun isHomeRoleHeld(): Boolean =
        getSystemService(RoleManager::class.java)?.isRoleHeld(RoleManager.ROLE_HOME) == true

    private fun beginHomeRoleSetup() {
        val roleManager = getSystemService(RoleManager::class.java)
        when {
            roleManager?.isRoleHeld(RoleManager.ROLE_HOME) == true -> enterSystemHome()
            roleManager?.isRoleAvailable(RoleManager.ROLE_HOME) != true -> {
                Toast.makeText(
                    this,
                    "Bu cihazda Android varsayılan ana ekran seçimi kullanılamıyor.",
                    Toast.LENGTH_LONG,
                ).show()
                finish()
            }
            homeRoleRequestInFlight -> Unit
            else -> {
                homeRoleRequestInFlight = true
                homeRoleRequest.launch(
                    roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME),
                )
            }
        }
    }

    private fun disableSetupEntry() {
        val setupAlias = ComponentName(packageName, "$packageName.LauncherSetup")
        if (
            packageManager.getComponentEnabledSetting(setupAlias) !=
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        ) {
            packageManager.setComponentEnabledSetting(
                setupAlias,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP,
            )
        }
    }

    private fun enterSystemHome() {
        disableSetupEntry()
        startActivity(
            Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    /**
     * Burst package callbacks are debounced. Only invalidated icons are
     * rerendered; other app bitmaps are reused by the repository.
     */
    private fun refreshApps(vararg changedPackages: String) {
        if (!::repository.isInitialized || loader.isShutdown) return
        changedPackages.forEach(repository::invalidatePackage)
        mainHandler.removeCallbacks(refreshRunnable)
        mainHandler.postDelayed(refreshRunnable, APP_REFRESH_DEBOUNCE_MS)
    }

    private fun loadApps() {
        if (!::repository.isInitialized || loader.isShutdown) return
        loader.execute {
            val scan = runCatching(repository::loadLaunchableApps)
            val scanError = scan.exceptionOrNull()
            if (scanError != null) {
                // A transient PackageManager/LauncherApps failure is not an empty
                // app list. Keep the last known state and, importantly, do not prune
                // persisted favorites, shortcuts or folder entries.
                Log.w(TAG, "App scan failed; keeping the last known launcher state", scanError)
                return@execute
            }
            val result = scan.getOrThrow()
            runOnUiThread {
                if (!isFinishing && !isDestroyed) {
                    // Read on the main thread so a concurrent toggle cannot be overwritten.
                    // Keep the exact last-known app/bitmap objects when nothing
                    // changed. Re-publishing an equivalent scan needlessly rebuilds
                    // Compose's derived home pages and can flash icons on resume.
                    if (apps.value == result) return@runOnUiThread
                    retainedApps = result
                    apps.value = result
                    restoreAppSelections(result)
                }
            }
        }
    }

    private fun restoreAppSelections(availableApps: List<LauncherApp>) {
        val availableComponents = availableApps
            .mapTo(HashSet()) { it.componentKey }
        val isLaunchableComponent: (String) -> Boolean = availableComponents::contains
        val favoriteKeys = favoritesStore.prune(isLaunchableComponent)
        val pinnedKeys = pinnedAppsStore.prune(isLaunchableComponent)
        val folderKeys = largeFolderStore.prune(isLaunchableComponent)
        folderApps.value = resolveFolderApps(availableApps, folderKeys)
        favorites.value = resolveFavoriteApps(availableApps, favoriteKeys)
        pinnedApps.value = resolvePinnedApps(availableApps, pinnedKeys)
    }

    private fun toggleFavorite(app: LauncherApp) {
        val result = favoritesStore.toggle(app.componentKey)
        favorites.value = resolveFavoriteApps(apps.value, result.keys)
        val message = when {
            result.limitReached -> "Favori dock en fazla $MAX_FAVORITES uygulama tutabilir"
            result.isPinned -> "${app.label} dock'a eklendi"
            else -> "${app.label} dock'tan kaldırıldı"
        }
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun moveFavorite(app: LauncherApp, offset: Int) {
        val keys = favoritesStore.move(app.componentKey, offset)
        favorites.value = resolveFavoriteApps(apps.value, keys)
    }

    private fun togglePinned(app: LauncherApp) {
        val result = pinnedAppsStore.toggle(app.componentKey)
        pinnedApps.value = resolvePinnedApps(apps.value, result.keys)
        val message = when {
            result.limitReached -> "Ana ekranda en fazla $MAX_HOME_SHORTCUTS kısayol olabilir"
            result.isPinned -> "${app.label} ana ekrana eklendi"
            else -> "${app.label} ana ekrandan kaldırıldı"
        }
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun toggleFolder(app: LauncherApp) {
        val result = largeFolderStore.toggle(app.componentKey)
        folderApps.value = resolveFolderApps(apps.value, result.keys)
        val message = when {
            result.limitReached -> "Büyük klasörler en fazla $MAX_FOLDER_APPS uygulama tutabilir"
            result.isPinned -> "${app.label} klasöre eklendi"
            else -> "${app.label} klasörden çıkarıldı"
        }
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun resolveFolderApps(
        available: List<LauncherApp>,
        keys: List<String>,
    ): List<LauncherApp> {
        val byKey = available.associateBy { it.componentKey }
        return keys.mapNotNull(byKey::get)
    }

    private fun renameFolder(index: Int, name: String) {
        folderNames.value = largeFolderStore.rename(index, name)
    }

    private fun setLauncherMode(mode: LauncherMode) {
        launcherMode.value = launcherModeStore.save(mode)
    }

    private fun launchApp(app: LauncherApp, sourceBounds: Rect?) {
        runCatching {
            val decorView = window.decorView
            val resolvedBounds = sourceBounds
                ?.takeIf { it.width() > 0 && it.height() > 0 }
                ?.let(decorView::resolveLaunchBounds)
            val options = resolvedBounds?.let { bounds ->
                ActivityOptions.makeClipRevealAnimation(
                    decorView,
                    bounds.startBoundsInSourceView.left,
                    bounds.startBoundsInSourceView.top,
                    bounds.startBoundsInSourceView.width(),
                    bounds.startBoundsInSourceView.height(),
                ).toBundle()
            } ?: ActivityOptions.makeCustomAnimation(
                this,
                android.R.anim.fade_in,
                android.R.anim.fade_out,
            ).toBundle()
            launcherApps.startMainActivity(
                app.componentName,
                app.user,
                resolvedBounds?.sourceBoundsOnScreen,
                options,
            )
        }.onFailure { error ->
            Toast.makeText(
                this,
                "Uygulama açılamadı: ${error.localizedMessage ?: "bilinmeyen hata"}",
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    private companion object {
        // Retain app models and rasterized ImageBitmaps through HOME Activity
        // recreation. The repository receives applicationContext-backed services.
        @Volatile
        private var retainedRepository: LauncherRepository? = null

        @Volatile
        private var retainedApps: List<LauncherApp> = emptyList()

        const val TAG = "AstraLauncher"
        const val JANK_TAG = "AstraJank"
        const val APP_REFRESH_DEBOUNCE_MS = 180L
    }
}
