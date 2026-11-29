# Validation and evidence boundary

## Current source snapshot

- Version: 0.19.0-dev (versionCode 39)
- Target device: HONOR 200
- Target platform: MagicOS / Android 16 (API 36)
- Minimum supported API: 29
- Architecture: separate system HOME activity, separate first-run setup Activity, selectable persistent Standard and Drawer modes, searchable adaptive app grid, process-retained app/bitmap snapshot and package callbacks with no full app rescan on normal HOME return, icon-origin Android ActivityOptions Clip Reveal launches and launcher-owned home leave/return scale motion, native 72° edge-pivoted page Roll, retained per-surface graphics layers with draw-phase left/right clipping and folding for app tiles and widget/folder surfaces, stable favorites dock and vertically locked widget page, forty-eight pinned shortcut slots in Drawer mode, two persistent named 3×3 large folders, user-created persistent folders with animated open/close and drag-to-create, persistent home-grid ordering, and an independent five-item reorderable favorites dock
- Source-integrity checks for this revision: pending CI
- Android Lint for this revision: pending CI
- JVM unit tests for this revision: pending CI
- Debug and preview APK builds and SHA-256 values for this revision: pending CI
- Debug frame diagnostics: JankStats (debug builds only), tagged with `home_roll`, `drawer` and `idle` interaction state
- HONOR 200 runtime verification: pending

## Previous evidence (0.3.x)

The owner reported a successful 0.2.0-dev build. The 0.1.0-dev APK was owner-reported to pass five basic HONOR 200 smoke tests. Exact APK/source hashes and a complete device build transcript were not retained. Neither result verifies the 0.5.0-dev launcher architecture.

The previous 0.3.1-dev source record explicitly marked its exact APK build and HONOR 200 dock/card checks as pending.

## Required checks for 0.19.0-dev

1. Run python3 scripts/test-project-integrity.py.
2. Run :app:lintDebug and :app:testDebugUnitTest, including HomePagesTest, PinnedAppsTest, FavoritesTest, AppSearchTest (including composed/decomposed Unicode), LargeFoldersTest, ShortcutCleanupTest and LauncherModeTest.
3. Run :app:assembleDebug and :app:assemblePreview; record both APK SHA-256 values. Use preview for smoothness comparisons and debug for JankStats logs.
4. Install as an update with adb install -r ...; open the separate Astra setup entry and approve the Android HOME role request; verify LauncherSetupActivity disables itself after consent and Astra is selected as the default Home app.
5. Verify MainActivity is the sole MAIN/HOME/DEFAULT activity and LauncherSetupActivity is a different MAIN/LAUNCHER component. Confirm HOME uses empty task affinity and singleTask, HOME returns to the same task, Back at the home root is consumed, and only the setup Activity—not HOME—is excluded from Recents.
6. On a debug build, collect `adb logcat -s AstraLauncher` while opening/closing apps and opening Recents. Confirm `HOME_TASK` consistently reports the selected Astra MainActivity and stable task identity; investigate any unexpected onDestroy/onCreate pair during normal app switching.
7. Verify wallpaper visibility and label readability on bright/dark wallpapers; check that adaptive icon masks and effects remain intact and legacy icons use the graphite tile. Check 12/24-hour clock preference changes, adaptive grid column counts in portrait/landscape and clock/calendar card layout at normal and enlarged font scales, the search-pill outline and swipe-up, and the dock outline/translucency. Verify drawer search, app launch, forty-eight-shortcut limit, multi-page swiping, pin/unpin persistence, five-item dock limit, dock launch, empty dock slots, package removal/reinstall, exact launcher-component cleanup, icon cache invalidation, burst package refreshes and refresh behavior.
8. Verify both launcher modes: fresh install and missing/unknown preference open Standard with every launchable app represented on the desktop across all required pages (64+ apps must not be truncated); apps assigned to large folders appear in the folder and are not duplicated as loose tiles. Switching to Drawer keeps the user on the desktop and shows only pinned shortcuts there; swiping up opens the complete app grid. Back clears search first, then closes the drawer, and HOME always returns to the desktop. Both choices survive process and device restarts; mode settings remain accessible from the desktop and drawer.
9. Check portrait/landscape, keyboard/IME insets, default and enlarged system font scales, status/navigation bar contrast and process/device restart. In the dock, long-press each favorite and verify left/right moves, boundary behavior, removal and order persistence across process restart.
10. On the clock/date page, confirm vertical swipes do not scroll the page. Verify the widget page remains fully visible with 12 loose apps, 4 when only large folders are present, or 1 when user-created folders are present (including when both folder types exist), while subsequent pages continue to hold up to 16 apps. Repeat with portrait, landscape and enlarged font scale. Test slow horizontal drags, fast flicks, direction reversals and page edges; confirm the page viewport reaches both physical display edges with no fixed left/right gutters, while grid content keeps its 16 dp inset; confirm the page turns around its leading edge with the 72° native transform; every home app tile, both widget cards and each large-folder preview split vertically into left/right panels, open with the same direction and rejoin at rest; the dock and page controls remain stable; the wallpaper stays visible without a black shadow block; and no clipping or stutter appears. Also verify desktop/drawer and Back transitions, large-list filtering, dock reordering and folder-cell changes.
11. From desktop pages 1, 2 and 3+, launch an app and return with Back; verify HOME restores the exact page instead of jumping to the clock/widget page. Repeat with Recents and verify no page reset.
12. Verify icon-origin Clip Reveal on desktop, app drawer, folders and favorites dock; verify search launch uses the fade fallback. On HONOR 200, record whether MagicOS honors the Android ActivityOptions animation. Confirm source geometry is correct with status bar, navigation mode and landscape; repeat fast taps.
13. Confirm the home content recedes when an app or Recents opens and settles to exactly 100% on return, with no double scaling, and the selected desktop page unchanged. With gesture navigation, record whether the closing window lands on the app icon. Record the system/OEM-controlled app-close transition separately; a true synchronized icon-to-window morph requires remote app-transition control that may not be granted to a third-party launcher.
14. Return from an app repeatedly while the HOME Activity remains alive: confirm no full LauncherApps scan, no icon flash/reload, and immediate rendering of the retained app snapshot. Recreate the HOME Activity within the same process and confirm icons, favorites, pinned shortcuts and folders appear without an empty/loading frame. Install, update and remove a test app while Astra is in the background, then confirm the long-lived LauncherApps callback refreshes affected icon-cache entries and updates the app list.
15. Record exact source SHA, APK SHA-256, full MagicOS build string, Android API, date, tested steps and pass/fail results. Do not infer device compatibility from compileSdk, CI or a previous APK.

Verify that a simulated LauncherApps enumeration failure leaves the last known app list, favorites, pinned shortcuts and folder contents untouched; a later successful scan must still prune genuinely unavailable launcher components. Confirm that icon-cache invalidation does not hold the cache monitor during drawable rasterization and that repeated search keystrokes use the precomputed normalized label/package fields.

Also verify large folders: add/remove, 18-app limit, direct launch, custom names (including blank-name reset and long Unicode names), name persistence, app removal when its launcher activity disappears while the package remains installed, small and landscape screens; search pill tap opens the keyboard and swipe-up does not.

The owner reported after installing 0.17.2-dev on HONOR 200 that the transition remained unsmooth and the icon/folder/widget split was still invisible. The 0.17.4-dev follow-up keeps the verified split geometry and places retained Compose graphics layers beneath the split draw modifier on the widget cards and folder surfaces; app tiles already use a graphics layer for press feedback. The two split halves can therefore reuse retained child draw instructions rather than repeatedly traversing the full content tree. CI and HONOR 200 performance validation are pending for this revision.


The 0.18.0-dev snapshot does not change the working Roll geometry. It adds debug-only JankStats collection so slow frames are logged with their current interaction state. Use the capture steps in PERFORMANCE.md before selecting a Rust/JNI or GPU-renderer implementation; a native call on every Compose frame is not assumed to improve frame pacing.

13. Verify desktop drag interactions: long-press an app, move it to another tile's edge to reorder, and release over a tile center to create a folder. Confirm the lifted icon follows the finger, the destination tile highlights, neighboring tiles animate into place, and the folder appears at the earlier position. Restart Astra and confirm the order and folder contents persist. Drag another app onto a folder tile, open and close the folder repeatedly, rename it, remove one app, and verify a two-app folder dissolves cleanly when one member is removed. Repeat with multiple pages, Drawer mode, portrait/landscape and a large app list. Confirm drawer long-press actions remain available and no drag starts while the app drawer is open.
