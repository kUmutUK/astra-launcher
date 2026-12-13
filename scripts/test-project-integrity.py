#!/usr/bin/env python3
"""Fast source-level regression checks for launcher behavior and release invariants."""
from pathlib import Path
import re
import sys
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parent.parent
MANIFEST = ROOT / "app/src/main/AndroidManifest.xml"
WORKFLOW = ROOT / ".github/workflows/check.yml"
CATALOG = ROOT / "gradle/libs.versions.toml"


def fail(message: str) -> None:
    print(f"FAIL: {message}", file=sys.stderr)
    raise SystemExit(1)


manifest = ET.parse(MANIFEST).getroot()
android_ns = "{http://schemas.android.com/apk/res/android}"
activities = manifest.findall("application/activity")
home_activities = []
for activity in activities:
    for intent_filter in activity.findall("intent-filter"):
        actions = {node.get(android_ns + "name") for node in intent_filter.findall("action")}
        categories = {node.get(android_ns + "name") for node in intent_filter.findall("category")}
        if (
            "android.intent.action.MAIN" in actions
            and "android.intent.category.HOME" in categories
            and "android.intent.category.DEFAULT" in categories
        ):
            home_activities.append(activity)
if len(home_activities) != 1:
    fail(f"expected exactly one MAIN/HOME/DEFAULT activity, found {len(home_activities)}")
if home_activities[0].get(android_ns + "exported") != "true":
    fail("the HOME activity must explicitly set android:exported=true")
if home_activities[0].get(android_ns + "excludeFromRecents") != "true":
    fail("the HOME activity must stay out of the ordinary app Recents list")
if home_activities[0].get(android_ns + "launchMode") != "singleTask":
    fail("the HOME activity must have a single reusable task")

setup_aliases = manifest.findall("application/activity-alias")
setup_alias = [
    alias for alias in setup_aliases
    if alias.get(android_ns + "name") == ".LauncherSetup"
    and alias.get(android_ns + "targetActivity") == ".MainActivity"
]
if len(setup_alias) != 1:
    fail("the temporary launcher entry must be a distinct alias targeting MainActivity")
if setup_alias[0].get(android_ns + "enabled") != "true":
    fail("the temporary setup entry must be enabled for first-run setup")
if setup_alias[0].get(android_ns + "exported") != "true":
    fail("the temporary setup entry must be externally launchable")
for activity in activities:
    for intent_filter in activity.findall("intent-filter"):
        categories = {node.get(android_ns + "name") for node in intent_filter.findall("category")}
        if "android.intent.category.LAUNCHER" in categories:
            fail("the system HOME activity must not also be a regular app-drawer entry")

manifest_text = MANIFEST.read_text(encoding="utf-8")
if "QUERY_ALL_PACKAGES" in manifest_text:
    fail("broad QUERY_ALL_PACKAGES permission is not allowed")
if "android.intent.category.LAUNCHER" not in manifest_text:
    fail("manifest must declare targeted launcher-intent package visibility")

catalog = CATALOG.read_text(encoding="utf-8")
if re.search(r'(?m)^\w+\s*=\s*"[^"\n]*(?:\\+|latest\.release|latest\.integration)', catalog):
    fail("dynamic dependency version selector found in the version catalog")
if "org.jetbrains.kotlin.android" in catalog:
    fail("AGP 9 built-in Kotlin must not be combined with kotlin-android plugin")
if "org.jetbrains.kotlin.plugin.compose" not in catalog:
    fail("Jetpack Compose compiler plugin must be explicitly pinned")
if 'compose-bom = "2026.04.01"' not in catalog:
    fail("Compose BOM must remain compatible with compileSdk 36")
if 'activity-compose = "1.13.0"' not in catalog:
    fail("Activity Compose must use the stable 1.13.0 release")
if 'androidx-compose-animation = { module = "androidx.compose.animation:animation" }' not in catalog:
    fail("Compose Animation must be declared in the Compose version catalog")
root_build = (ROOT / "build.gradle.kts").read_text(encoding="utf-8")
app_build = (ROOT / "app/build.gradle.kts").read_text(encoding="utf-8")
if "implementation(libs.androidx.compose.animation)" not in app_build:
    fail("the launcher must depend explicitly on Compose Animation")
if 'metrics-performance = "1.0.0"' not in catalog:
    fail("JankStats version must remain explicitly pinned")
if 'androidx-metrics-performance = { module = "androidx.metrics:metrics-performance", version.ref = "metrics-performance" }' not in catalog:
    fail("JankStats must be declared in the version catalog")
if "implementation(libs.androidx.metrics.performance)" not in app_build:
    fail("the app must include JankStats frame diagnostics")
if 'create("preview")' not in app_build or 'initWith(getByName("release"))' not in app_build:
    fail("preview must inherit release optimisation")
source_version = (ROOT / "SOURCE_VERSION").read_text(encoding="utf-8").strip()
if source_version != "0.23.0-dev":
    fail("SOURCE_VERSION must match the current app source snapshot")
if "kotlin.android" in root_build or "kotlin.android" in app_build:
    fail("remove separate kotlin-android plugin when using AGP built-in Kotlin")

wrapper_path = ROOT / "gradle/wrapper/gradle-wrapper.properties"
if not wrapper_path.exists():
    fail("Gradle wrapper properties are missing")
wrapper = wrapper_path.read_text(encoding="utf-8")
if not re.search(r"(?m)^distributionSha256Sum=[0-9a-f]{64}$", wrapper):
    fail("Gradle distribution checksum must be a 64-character SHA-256")
if "gradle-9.9.2-bin.zip" not in wrapper:
    fail("Gradle wrapper URL does not match the documented pinned version")
if "971fcd7150ca4ba04852c0b2ca0d2d0ab9468e14b03473eab19528809914c76b" not in wrapper:
    fail("Gradle wrapper SHA-256 does not match the official Gradle 9.9.2 checksum")
if 'agp = "9.5.1"' not in catalog or 'kotlin = "2.4.21"' not in catalog:
    fail("AGP/Kotlin pins do not match the validated toolchain")
for workflow_path in (ROOT / ".github/workflows").glob("*.yml"):
    workflow_text = workflow_path.read_text(encoding="utf-8")
    if "gradle-version: '9.9.2'" not in workflow_text:
        fail(f"{workflow_path.name} must use Gradle 9.9.2")
    if "build-tools;36.0.0" not in workflow_text:
        fail(f"{workflow_path.name} must install Android Build Tools 36.0.0")

workflow = WORKFLOW.read_text(encoding="utf-8")
for required in ("testDebugUnitTest", "lintDebug", "assembleDebug", "assemblePreview", "test-project-integrity.py"):
    if required not in workflow:
        fail(f"CI workflow does not run required gate: {required}")
release_workflow = (ROOT / ".github/workflows/release.yml").read_text(encoding="utf-8")
for required in ("GITHUB_SHA", "gh run list", "merge-base --is-ancestor", "vMAJOR.MINOR.PATCH"):
    if required not in release_workflow:
        fail(f"release workflow is missing provenance gate: {required}")

for workflow_path in (ROOT / ".github/workflows").glob("*.yml"):
    workflow_text = workflow_path.read_text(encoding="utf-8")
    for line_number, line in enumerate(workflow_text.splitlines(), start=1):
        if " uses: " in f" {line}" and not re.search(r"uses:\s+[^@\s]+@[0-9a-f]{40}(?:\s+#|\s*$)", line):
            fail(f"{workflow_path.name}:{line_number} action is not pinned to a commit SHA")

repository = (ROOT / "app/src/main/java/dev/kumutuk/astra/LauncherRepository.kt").read_text(encoding="utf-8")
activity = (ROOT / "app/src/main/java/dev/kumutuk/astra/MainActivity.kt").read_text(encoding="utf-8")
if "getActivityList" not in repository or "startMainActivity" not in activity:
    fail("launcher must use LauncherApps discovery and launch APIs")

test_file = ROOT / "app/src/test/java/dev/kumutuk/astra/AppSearchTest.kt"
if not test_file.exists():
    fail("launcher search unit tests are missing")

greeting_test = ROOT / "app/src/test/java/dev/kumutuk/astra/HomeGreetingTest.kt"
if not greeting_test.exists():
    fail("time-of-day greeting unit tests are missing")

home_screen = (ROOT / "app/src/main/java/dev/kumutuk/astra/AstraHomeScreen.kt").read_text(encoding="utf-8")
if "PerformanceMetricsState.getHolderForHierarchy(view)" not in home_screen or "snapshotFlow {" not in home_screen or '"home_swipe"' not in home_screen:
    fail("frame diagnostics must distinguish flat home swipes and drawer interactions without per-frame recomposition")
if "pagerState.animateScrollToPage(" in home_screen or "pagerState.scrollToPage(homeRestorePage)" not in home_screen:
    fail("HOME restoration must snap directly to the target icon page without a second Compose page animation")
if "launchFromDrawer(first)" not in home_screen or "onClick = { launchFromDrawer(app) }" not in home_screen:
    fail("drawer app launches must hand off without a competing drawer-close animation")
for required in (
    "LauncherTransitionOrigin.APP_LAUNCH_HANDOFF",
    "LauncherTransitionOrigin.SYSTEM_HOME_HANDOFF",
    "EnterTransition.None togetherWith ExitTransition.None",
    "withFrameNanos { }",
    "animationSpec = if (animateLauncherMotion)",
):
    if required not in home_screen:
        fail(f"system transition handoff motion policy is missing: {required}")
motion_policy_test = ROOT / "app/src/test/java/dev/kumutuk/astra/LauncherMotionPolicyTest.kt"
if not motion_policy_test.exists():
    fail("launcher system-handoff motion regression tests are missing")
for required in (
    "userNavigationKeepsDrawerMotion",
    "appLaunchDoesNotCompeteWithSystemWindowTransition",
    "homeRestoreDoesNotCompeteWithQuickstepTransition",
):
    if required not in motion_policy_test.read_text(encoding="utf-8"):
        fail(f"launcher system-handoff motion test is missing: {required}")
if "modifier = Modifier.weight(1f).fillMaxWidth()" not in home_screen:
    fail("the desktop pager viewport must span the full available width")
if "contentPadding = PaddingValues(\n                                start = 16.dp,\n                                top = 16.dp,\n                                end = 16.dp," not in home_screen:
    fail("desktop visual margins must stay inside the grid, not around the rotating page")
if ".imePadding()\n                .padding(horizontal = 16.dp)" in home_screen:
    fail("the root home container must not inset the rotating page viewport")

for required in (
    "HomeHeroCard(",
    "QuickInfoCard(",
    "AppDrawerHeader(",
    "SearchField(",
    "FavoriteDock(",
    "EmptyHomeShortcuts(",
    "BackHandler(enabled = true)",
    "HorizontalPager(",
    "rememberPagerState(",
    "AppDrawerHandle(",
    "LaunchedEffect(homeLaunchSerial)",
):
    if required not in home_screen:
        fail(f"Home launcher is missing required component or behavior: {required}")

theme = (ROOT / "app/src/main/java/dev/kumutuk/astra/AstraTheme.kt").read_text(encoding="utf-8")
if "darkColorScheme(" not in theme:
    fail("NixOS-inspired dark surface palette is missing")
for required in ("0xFF76C4D7", "0xFFEAB2C2", "0xFFE2B86B", "0xFF1B202B"):
    if required not in home_screen and required not in theme:
        fail(f"the NixOS/Hyprland accent palette is missing: {required}")
launcher_app = (ROOT / "app/src/main/java/dev/kumutuk/astra/LauncherApp.kt").read_text(encoding="utf-8")
for required in ("@Immutable", "val componentKey: String", "val listKey: String", "bitmap.prepareToDraw()"):
    if required not in launcher_app:
        fail(f"launcher app hot-path optimisation is missing: {required}")
icon_rendering = launcher_app
if "drawAt(canvas, 0, sizePx)" not in icon_rendering:
    fail("adaptive icons must retain Android's platform rendering and mask")
if "listOfNotNull(background, foreground)" in icon_rendering:
    fail("adaptive icon layers must not be stretched manually")

main_activity = (ROOT / "app/src/main/java/dev/kumutuk/astra/MainActivity.kt").read_text(encoding="utf-8")
for required in ("JankStats.createAndTrack(window, jankFrameListener)", "frameData.isJank", "jankStats?.isTrackingEnabled = false", "ApplicationInfo.FLAG_DEBUGGABLE", 'JANK_TAG = "AstraJank"'):
    if required not in main_activity:
        fail(f"debug frame diagnostics are missing required behavior: {required}")
if not (ROOT / "docs/PERFORMANCE.md").exists():
    fail("performance investigation and Rust decision notes are missing")
if "RoleManager.ROLE_HOME" not in activity or "createRequestRoleIntent" not in activity:
    fail("the temporary setup entry must request Android's default HOME role")
if "LauncherSetup" not in activity or "setComponentEnabledSetting" not in activity:
    fail("the temporary setup entry must disable itself after HOME role consent")
if "hasCategory(Intent.CATEGORY_LAUNCHER)" not in activity:
    fail("the setup entry must be distinguishable from system HOME launches")
if "isAppearanceLightStatusBars = false" not in main_activity:
    fail("dark status-bar icon contrast must match the dark home surface")
if "launcherApps.startMainActivity(app.componentName, app.user, null, null)" not in main_activity:
    fail("app launches must delegate their window transition to Android/MagicOS")
for forbidden in ("ActivityOptions", "makeScaleUpAnimation", "awaitingHomeReturnAnimation", "homeReturnSerial"):
    if forbidden in main_activity:
        fail(f"synthetic app/HOME window motion must remain disabled: {forbidden}")

if "versionCode = 37" not in app_build or 'versionName = "0.23.0-dev"' not in app_build:
    fail("current source version must match app versionCode 36")

root_access = (ROOT / "app/src/main/java/dev/kumutuk/astra/RootAccess.kt").read_text(encoding="utf-8")
for required in (
    'ProcessBuilder("su", "-c", command)',
    "settings put global window_animation_scale",
    "settings put global transition_animation_scale",
    "settings put global animator_duration_scale",
    "internal fun buildApplyCommand(",
    "internal fun isValidScale(",
):
    if required not in root_access:
        fail(f"root animation controller is missing its fixed setting contract: {required}")
for required in (
    "rootAnimationResult = rootAnimationResult.value",
    "onReadSystemAnimationScales = ::readSystemAnimationScales",
    "onApplySystemAnimationScales = ::applySystemAnimationScales",
):
    if required not in main_activity:
        fail(f"root animation state is not connected to the launcher UI: {required}")
if "SystemAnimationDialog(" not in home_screen or "Sistem animasyonlarını yönet" not in home_screen:
    fail("root-gated system animation controls are missing from Astra settings")

gesture_contract = (ROOT / "app/src/main/java/dev/kumutuk/astra/GestureNavContract.kt").read_text(encoding="utf-8")
for required in (
    "EXTRA_GESTURE_CONTRACT",
    "EXTRA_ICON_POSITION",
    "EXTRA_ICON_SURFACE",
    "EXTRA_ON_FINISH_CALLBACK",
    "class GestureNavReturnSurfaceView",
    "gestureNavContractEnabledByDefault",
    "HANDOFF_TIMEOUT_MS",
):
    if required not in gesture_contract:
        fail(f"GestureNavContract return handoff is missing required behavior: {required}")
for required in (
    "GestureNavContract.fromIntent(intent)",
    "gestureNavContractEnabledByDefault(",
    "onGestureNavEnabledChange = ::setGestureNavEnabled",
):
    if required not in main_activity:
        fail(f"GestureNavContract state is not wired into MainActivity: {required}")
for required in (
    "GestureNavReturnOverlay(",
    "onIconBoundsChanged = onDesktopIconBoundsChanged",
    "onIconBoundsChanged = onDockIconBoundsChanged",
    "onIconBoundsChanged = onFolderIconBoundsChanged",
):
    if required not in home_screen:
        fail(f"GestureNavContract icon return target is missing: {required}")
gesture_nav_test = ROOT / "app/src/test/java/dev/kumutuk/astra/GestureNavCompatibilityTest.kt"
if not gesture_nav_test.exists():
    fail("GestureNavContract OEM-default regression tests are missing")
for required in (
    "xiaomiDeviceDisablesGestureContractByDefault",
    "colorOsBuildDisablesGestureContractByDefault",
    "aospLikeBuildKeepsGestureContractAvailableByDefault",
):
    if required not in gesture_nav_test.read_text(encoding="utf-8"):
        fail(f"GestureNavContract compatibility test is missing: {required}")

favorites_logic = (ROOT / "app/src/main/java/dev/kumutuk/astra/Favorites.kt").read_text(encoding="utf-8")
favorites_store = (ROOT / "app/src/main/java/dev/kumutuk/astra/FavoritesStore.kt").read_text(encoding="utf-8")
for required in ("toggleFavoriteKey", "MAX_FAVORITES", "limitReached"):
    if required not in favorites_logic:
        fail(f"favorite dock logic is missing invariant: {required}")
if "getSharedPreferences" not in favorites_store or "favorite_components" not in favorites_store:
    fail("favorite dock selections must persist in app-private preferences")
if "combinedClickable" not in home_screen or "FavoriteDock(" not in home_screen:
    fail("home screen must expose app context actions and the persistent dock")
if not (ROOT / "app/src/test/java/dev/kumutuk/astra/FavoritesTest.kt").exists():
    fail("favorite toggle regression tests are missing")
for required in ("moveFavoriteKey", "movesFavoriteOnePositionLeftAndRight", "movingFirstOrLastFavoritePastTheEdge"):
    if required not in favorites_logic and required not in (ROOT / "app/src/test/java/dev/kumutuk/astra/FavoritesTest.kt").read_text(encoding="utf-8"):
        fail(f"favorite dock reordering regression coverage is missing: {required}")
if "fun move(key: String, offset: Int)" not in favorites_store:
    fail("favorite dock reordering must persist through FavoritesStore")

pinned_logic = (ROOT / "app/src/main/java/dev/kumutuk/astra/PinnedApps.kt").read_text(encoding="utf-8")
pinned_store = (ROOT / "app/src/main/java/dev/kumutuk/astra/PinnedAppsStore.kt").read_text(encoding="utf-8")
for required in ("togglePinnedAppKey", "MAX_HOME_SHORTCUTS", "limitReached"):
    if required not in pinned_logic:
        fail(f"home shortcut logic is missing invariant: {required}")
if "getSharedPreferences" not in pinned_store or "home_pinned_components" not in pinned_store:
    fail("home shortcuts must persist in app-private preferences")
if not (ROOT / "app/src/test/java/dev/kumutuk/astra/PinnedAppsTest.kt").exists():
    fail("home shortcut regression tests are missing")

if "onMoveFavorite" not in home_screen or "Sola taşı" not in home_screen or "Sağa taşı" not in home_screen:
    fail("favorite dock must expose one-slot left/right reordering from its item menu")
if "rememberUpdatedState" not in home_screen or "swipeThresholdPx" not in home_screen:
    fail("app drawer swipe must use a deliberate movement threshold")
if "SearchableApp(" not in home_screen or "normalizedLabel" not in home_screen:
    fail("app search fields must be pre-normalized when the app list changes")
for required in (
    'label = "home-drawer-transition"',
    'label = "drawer-scrim-progress"',
    "Modifier.animateItem()",
    'label = "favorite-dock-slot-$index"',
    'label = "large-folder-cell-$row-$column"',
    "favoriteComponents = remember(favorites)",
    "pinnedComponents = remember(pinnedApps)",
    "folderComponents = remember(folderApps)",
    "collectIsPressedAsState()",
    "return graphicsLayer",
    "beyondViewportPageCount = 1",
    "userScrollEnabled = page != 0",
    "splitHomePages(",
    "itemsIndexed(",
    "private fun HomeHeroCard(",
    "private fun QuickInfoCard(",
    "private fun LargeFolderRow(",
    "private fun LargeFolder(",
    "private fun AppTile(",
):
    if required not in home_screen:
        fail(f"standard launcher motion or indexed launcher state is missing: {required}")
for forbidden in (
    "rotationY =",
    "TransformOrigin(",
    "verticalSplitRoll(",
    "drawWithContent",
    "homeReturnProgress",
    "homeReturnSerial",
    "PagerDefaults.flingBehavior(",
    "pageOffset",
    "scaleIn(",
    "scaleOut(",
):
    if forbidden in home_screen:
        fail(f"the standard HOME path must not use custom page transforms: {forbidden}")
if "RuntimeShader" in home_screen or "RenderEffect" in home_screen:
    fail("the standard home path must not use custom shader transition effects")
if "graphicsLayer" in home_screen and "return graphicsLayer" not in home_screen:
    fail("per-page and per-card graphics layers must not remain after removing Roll")
if "ActivityOptions" in home_screen or "makeScaleUpAnimation" in home_screen:
    fail("system window transitions must not use app-icon ActivityOptions")
if "onGloballyPositioned" not in home_screen or "boundsInWindow()" not in home_screen:
    fail("GestureNavContract must track icon positions for the system return handoff")
if "scaleIn(tween(210" in home_screen or "scaleIn(tween(220" in home_screen:
    fail("folder and dock content updates should use simple fades, not scale-pop transitions")
for required in ("private fun HomeServiceCards(", ".drawBehind {", "currentPage = { pagerState.currentPage }", "val largeFolders = remember(folderApps)"):
    if required not in home_screen:
        fail(f"animation-time recomposition isolation is missing: {required}")


if ".pressScale(interactionSource)" not in home_screen:
    fail("app tiles must retain their graphics-layer press animation for split replay")
if "shadowElevation = distance" in home_screen:
    fail("the rolling home page must not cast a dark rectangular shadow over the wallpaper")
if "BackHandler(enabled = true)" not in home_screen:
    fail("the launcher root must consume Back instead of finishing the Home activity")
if "createRequestRoleIntent(RoleManager.ROLE_HOME)" not in activity:
    fail("the setup entry must request Android's default HOME role")
if "hasCategory(Intent.CATEGORY_HOME)" not in main_activity or "homeLaunchSerial.value += 1" not in main_activity:
    fail("reused system HOME intents must restore the desktop instead of stale app UI")
pinned_logic = (ROOT / "app/src/main/java/dev/kumutuk/astra/PinnedApps.kt").read_text(encoding="utf-8")
for required in (
    "MAX_HOME_SHORTCUTS = 48",
    "HOME_PAGE_CAPACITY = 16",
    "HOME_WIDGET_PAGE_CAPACITY = 12",
    "HOME_WIDGET_FOLDER_PAGE_CAPACITY = 4",
    "splitHomeShortcutKeys",
    "splitHomePages",
):
    if required not in pinned_logic:
        fail(f"multi-page home layout is missing invariant: {required}")
if not (ROOT / "app/src/test/java/dev/kumutuk/astra/HomePagesTest.kt").exists():
    fail("multi-page shortcut layout regression tests are missing")

# Responsive layout, clock preference, cached refresh and normalized search checks.
if home_screen.count("GridCells.Adaptive(minSize = 76.dp)") != 2:
    fail("home and app-drawer grids must adapt to the available width")
if "AndroidDateFormat.is24HourFormat(context)" not in home_screen or "getBestDateTimePattern" not in home_screen:
    fail("the home clock must follow Android's 12/24-hour preference")
if "displayedTime.length > 5" not in home_screen:
    fail("the wider 12-hour clock label must use a compact font size")
if "invalidatePackage" not in repository or "iconCache" not in repository:
    fail("launcher repository must cache icons and invalidate changed packages")
if "val rendered = activityInfo.getIcon(0).asLauncherBitmap()" not in repository or "iconCache.getOrPut(key)" not in repository:
    fail("icon rendering must happen outside the cache monitor")
if "postDelayed(refreshRunnable" not in main_activity or "removeCallbacks(refreshRunnable)" not in main_activity:
    fail("package-change refreshes must be debounced and cancelled with the Activity")
search_logic = (ROOT / "app/src/main/java/dev/kumutuk/astra/AppSearch.kt").read_text(encoding="utf-8")
if "Normalizer.normalize" not in search_logic or "NON_SPACING_MARK" not in search_logic:
    fail("app search must normalize composed and decomposed Unicode text")

folder_store = (ROOT / "app/src/main/java/dev/kumutuk/astra/LargeFolderStore.kt").read_text(encoding="utf-8")
folder_logic = (ROOT / "app/src/main/java/dev/kumutuk/astra/LargeFolders.kt").read_text(encoding="utf-8")
for required in ("large_folder_components", "loadNames", "rename", "large_folder_name_"):
    if required not in folder_store:
        fail(f"large folder persistence is missing: {required}")
for required in ("MAX_LARGE_FOLDERS = 2", "LARGE_FOLDER_CAPACITY = 9", "normalizeLargeFolderName"):
    if required not in folder_logic:
        fail(f"large folder model is missing: {required}")
if "LargeFolderRow(" not in home_screen or "AlertDialog(" not in home_screen or "Icons.Default.Edit" not in home_screen:
    fail("large folders must render and expose a rename action")
if "folderNames = folderNames.value" not in main_activity or "onRenameFolder = ::renameFolder" not in main_activity:
    fail("large folder names must flow through Activity state")
if not (ROOT / "app/src/test/java/dev/kumutuk/astra/LargeFoldersTest.kt").exists():
    fail("large folder regression tests are missing")
if not (ROOT / "app/src/test/java/dev/kumutuk/astra/ShortcutCleanupTest.kt").exists():
    fail("launchable-component cleanup regression tests are missing")

shortcut_cleanup = (ROOT / "app/src/main/java/dev/kumutuk/astra/ShortcutCleanup.kt").read_text(encoding="utf-8")
if "retainLaunchableKeys" not in shortcut_cleanup:
    fail("shortcut cleanup must use exact launcher component keys")
for store_path in (
    ROOT / "app/src/main/java/dev/kumutuk/astra/FavoritesStore.kt",
    ROOT / "app/src/main/java/dev/kumutuk/astra/PinnedAppsStore.kt",
    ROOT / "app/src/main/java/dev/kumutuk/astra/LargeFolderStore.kt",
):
    if "retainLaunchableKeys" not in store_path.read_text(encoding="utf-8"):
        fail(f"{store_path.name} must clean by exact launcher component")
if "availableComponents" not in main_activity or "isPackageInstalled" in main_activity:
    fail("Activity refresh must prune shortcuts from the current launchable component list")
if "scan.exceptionOrNull()" not in main_activity or "keeping the last known launcher state" not in main_activity:
    fail("a failed app scan must preserve the last known list and persisted shortcuts")

mode_logic = (ROOT / "app/src/main/java/dev/kumutuk/astra/LauncherMode.kt").read_text(encoding="utf-8")
mode_store = (ROOT / "app/src/main/java/dev/kumutuk/astra/LauncherModeStore.kt").read_text(encoding="utf-8")
for required in ("STANDARD", "DRAWER", 'STANDARD("standard")', 'DRAWER("drawer")', "?: STANDARD"):
    if required not in mode_logic:
        fail(f"launcher mode model is missing invariant: {required}")
for required in ("getSharedPreferences", "KEY_LAUNCHER_MODE", "LauncherMode.fromStorage", "preferences.edit()"):
    if required not in mode_store:
        fail(f"launcher mode persistence is missing: {required}")
if "launcherMode = launcherMode.value" not in main_activity or "onLauncherModeChange = ::setLauncherMode" not in main_activity:
    fail("launcher mode must be loaded and wired through Activity state")
if "remember(launcherMode)" not in home_screen or "LauncherModeDialog(" not in home_screen:
    fail("launcher mode selection must update the home surface and expose its settings dialog")
if "selectDesktopAppKeys(" not in home_screen or "launcherMode == LauncherMode.DRAWER" not in home_screen:
    fail("desktop rendering must choose all apps in Standard mode and pinned shortcuts in Drawer mode")
if "primaryDrawer" in home_screen:
    fail("the app drawer must remain a secondary surface in both launcher modes")
if "showPinAction = launcherMode == LauncherMode.DRAWER" not in home_screen:
    fail("app pinning must be available only for the Drawer desktop")
if not (ROOT / "app/src/test/java/dev/kumutuk/astra/LauncherModeTest.kt").exists():
    fail("launcher mode default and persistence regression tests are missing")

validation_doc = (ROOT / "docs/VALIDATION.md").read_text(encoding="utf-8")
if "Required checks for 0.22.0-dev" not in validation_doc:
    fail("validation checklist must match the current source version")
if "Required checks for 0.12.0-dev" in validation_doc:
    fail("validation checklist must not retain the previous source version")

readme = (ROOT / "README.md").read_text(encoding="utf-8")
if "Folders, real Android AppWidget hosting" in readme:
    fail("README must not list implemented large folders as a future milestone")

launcher_mode_test = (ROOT / "app/src/test/java/dev/kumutuk/astra/LauncherModeTest.kt").read_text(encoding="utf-8")
for required in (
    "standardModeShowsEveryLaunchableAppWithoutTheOldShortcutLimit",
    "drawerModeShowsOnlyPinnedAppsOnTheDesktop",
    "appsInsideLargeFoldersAreNotDuplicatedAsDesktopTiles",
    "selectDesktopAppKeys",
):
    if required not in launcher_mode_test:
        fail(f"launcher mode regression coverage is missing: {required}")
mode_logic = (ROOT / "app/src/main/java/dev/kumutuk/astra/LauncherMode.kt").read_text(encoding="utf-8")
if "LauncherMode.STANDARD -> allAppKeys" not in mode_logic or "LauncherMode.DRAWER -> pinnedKeys" not in mode_logic:
    fail("desktop mode projection must map Standard to all apps and Drawer to pinned shortcuts")

print("OK: HOME role lifecycle, standard flat pager, platform-owned app transitions, restrained UI motion, scoped Compose state, preview build and tests.")
