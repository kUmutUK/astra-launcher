package dev.kumutuk.astra

import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.SharedPreferences
import android.graphics.Color as AndroidColor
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

class MainActivity : ComponentActivity() {
    private val apps = mutableStateOf<List<LauncherApp>>(emptyList())
    private val favorites = mutableStateOf<List<LauncherApp>>(emptyList())
    private val pinnedApps = mutableStateOf<List<LauncherApp>>(emptyList())
    private val folderApps = mutableStateOf<List<LauncherApp>>(emptyList())
    private val folderNames = mutableStateOf<List<String>>(emptyList())
    private val launcherMode = mutableStateOf(LauncherMode.STANDARD)
    private val homeLaunchSerial = mutableStateOf(0)
    private val gestureNavRequest = mutableStateOf<GestureNavRequest?>(null)
    private val gestureNavEnabled = mutableStateOf(false)
    private val loader = Executors.newSingleThreadExecutor()
    private val rootProbeExecutor = Executors.newSingleThreadExecutor()
    private val rootAccessResult = mutableStateOf(RootAccessResult.notChecked())
    private val rootAnimationResult = mutableStateOf(RootAnimationResult.notLoaded())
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
    private lateinit var motionPreferences: SharedPreferences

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

        motionPreferences = getSharedPreferences(MOTION_PREFERENCES, MODE_PRIVATE)
        gestureNavEnabled.value = motionPreferences.getBoolean(
            GESTURE_NAV_ENABLED_KEY,
            gestureNavContractEnabledByDefault(
                manufacturer = android.os.Build.MANUFACTURER,
                brand = android.os.Build.BRAND,
                display = android.os.Build.DISPLAY,
            ),
        )
        if (isHomeIntent(intent) && gestureNavEnabled.value) {
            gestureNavRequest.value = GestureNavContract.fromIntent(intent)
        }

        launcherApps = getSystemService(LauncherApps::class.java)
        repository = LauncherRepository(launcherApps, packageName)
        favoritesStore = FavoritesStore(this)
        pinnedAppsStore = PinnedAppsStore(this)
        largeFolderStore = LargeFolderStore(this)
        launcherModeStore = LauncherModeStore(this)
        folderNames.value = largeFolderStore.loadNames()
        launcherMode.value = launcherModeStore.load()

        setContent {
            AstraTheme {
                AstraHomeScreen(
                    apps = apps.value,
                    favorites = favorites.value,
                    pinnedApps = pinnedApps.value,
                    folderApps = folderApps.value,
                    folderNames = folderNames.value,
                    launcherMode = launcherMode.value,
                    rootAccessResult = rootAccessResult.value,
                    onCheckRootAccess = ::checkRootAccess,
                    rootAnimationResult = rootAnimationResult.value,
                    onReadSystemAnimationScales = ::readSystemAnimationScales,
                    onApplySystemAnimationScales = ::applySystemAnimationScales,
                    homeLaunchSerial = homeLaunchSerial.value,
                    gestureNavEnabled = gestureNavEnabled.value,
                    gestureNavRequest = gestureNavRequest.value,
                    onGestureNavEnabledChange = ::setGestureNavEnabled,
                    onGestureNavFinished = { gestureNavRequest.value = null },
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
            isHomeIntent(intent) -> {
                homeLaunchSerial.value += 1
                gestureNavRequest.value = if (gestureNavEnabled.value) {
                    GestureNavContract.fromIntent(intent)
                } else {
                    null
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (!callbackRegistered) {
            launcherApps.registerCallback(packageCallback, mainHandler)
            callbackRegistered = true
        }
    }

    override fun onResume() {
        super.onResume()
        if (isHomeRoleHeld()) disableSetupEntry()
        startJankTracking()
        refreshApps()
    }

    override fun onPause() {
        jankStats?.isTrackingEnabled = false
        super.onPause()
    }

    override fun onStop() {
        if (callbackRegistered) {
            launcherApps.unregisterCallback(packageCallback)
            callbackRegistered = false
        }
        super.onStop()
    }

    override fun onDestroy() {
        jankStats?.isTrackingEnabled = false
        jankStats = null
        mainHandler.removeCallbacks(refreshRunnable)
        loader.shutdownNow()
        rootProbeExecutor.shutdownNow()
        super.onDestroy()
    }

    private fun setGestureNavEnabled(enabled: Boolean) {
        gestureNavEnabled.value = enabled
        motionPreferences.edit().putBoolean(GESTURE_NAV_ENABLED_KEY, enabled).apply()
        if (!enabled) gestureNavRequest.value = null
    }

    private fun isHomeIntent(intent: Intent?): Boolean =
        intent?.action == Intent.ACTION_MAIN &&
            intent.hasCategory(Intent.CATEGORY_HOME)

    private fun checkRootAccess() {
        if (
            rootAccessResult.value.status == RootAccessStatus.CHECKING ||
            rootProbeExecutor.isShutdown
        ) {
            return
        }

        rootAccessResult.value = RootAccessResult.checking()
        rootProbeExecutor.execute {
            val result = RootAccessProbe.check()
            mainHandler.post {
                if (!isFinishing && !isDestroyed) {
                    rootAccessResult.value = result
                }
            }
        }
    }

    private fun readSystemAnimationScales() {
        if (rootAccessResult.value.status != RootAccessStatus.GRANTED) {
            rootAnimationResult.value = RootAnimationResult.error(
                "Önce Astra ayarlarından root erişimini doğrula.",
            )
            return
        }
        if (
            rootAnimationResult.value.status == RootAnimationStatus.LOADING ||
            rootAnimationResult.value.status == RootAnimationStatus.APPLYING ||
            rootProbeExecutor.isShutdown
        ) {
            return
        }

        rootAnimationResult.value = RootAnimationResult.loading()
        rootProbeExecutor.execute {
            val result = RootAnimationController.read()
            mainHandler.post {
                if (!isFinishing && !isDestroyed) {
                    rootAnimationResult.value = result
                }
            }
        }
    }

    private fun applySystemAnimationScales(scales: SystemAnimationScales) {
        if (rootAccessResult.value.status != RootAccessStatus.GRANTED) {
            rootAnimationResult.value = RootAnimationResult.error(
                "Root erişimi doğrulanmadığı için sistem ayarları değiştirilemedi.",
            )
            return
        }
        if (
            rootAnimationResult.value.status == RootAnimationStatus.LOADING ||
            rootAnimationResult.value.status == RootAnimationStatus.APPLYING ||
            rootProbeExecutor.isShutdown
        ) {
            return
        }

        rootAnimationResult.value = RootAnimationResult.applying()
        rootProbeExecutor.execute {
            val result = RootAnimationController.apply(scales)
            mainHandler.post {
                if (!isFinishing && !isDestroyed) {
                    rootAnimationResult.value = result
                }
            }
        }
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
                    val availableComponents = result
                        .mapTo(HashSet()) { it.componentKey }
                    val isLaunchableComponent: (String) -> Boolean = availableComponents::contains
                    val favoriteKeys = favoritesStore.prune(isLaunchableComponent)
                    val pinnedKeys = pinnedAppsStore.prune(isLaunchableComponent)
                    val folderKeys = largeFolderStore.prune(isLaunchableComponent)
                    apps.value = result
                    folderApps.value = resolveFolderApps(result, folderKeys)
                    favorites.value = resolveFavoriteApps(result, favoriteKeys)
                    pinnedApps.value = resolvePinnedApps(result, pinnedKeys)
                }
            }
        }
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

    private fun launchApp(app: LauncherApp) {
        runCatching {
            // Let Android/MagicOS provide the normal application-window transition.
            launcherApps.startMainActivity(app.componentName, app.user, null, null)
        }.onFailure { error ->
            Toast.makeText(
                this,
                "Uygulama açılamadı: ${error.localizedMessage ?: "bilinmeyen hata"}",
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    private companion object {
        const val TAG = "AstraLauncher"
        const val JANK_TAG = "AstraJank"
        const val APP_REFRESH_DEBOUNCE_MS = 180L
        const val MOTION_PREFERENCES = "astra_motion_preferences"
        const val GESTURE_NAV_ENABLED_KEY = "gesture_nav_contract_enabled"
    }
}
