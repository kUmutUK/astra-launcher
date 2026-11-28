# Validation and evidence boundary

## Current source snapshot

- Version: 0.14.0-dev (versionCode 21)
- Target device: HONOR 200
- Target platform: MagicOS / Android 16 (API 36)
- Minimum supported API: 29
- Architecture: separate system HOME activity, temporary first-run launcher alias, selectable persistent Standard (default: all launchable apps across desktop pages) and Drawer (pinned desktop shortcuts plus swipe-up app drawer) modes, searchable adaptive app grid with pre-normalized search fields keyed placement animations, animated desktop/drawer transitions, spring press feedback, graphics-layer page Roll motion, top/bottom horizontally split app icons and a vertically locked widget page, forty-eight pinned shortcut slots in Drawer mode, two persistent named 3×3 large folders and an independent five-item reorderable favorites dock
- Source-integrity checks: passed (PR CI run [#46164852012](https://github.com/kUmutUK/astra-launcher/actions/runs/46164852012), source commit `bfbbb2573c19ee066bdf6830b5c0d2a6a9771364`)
- Android Lint: passed in CI run #46164852012
- JVM unit tests: passed in CI run #46164852012
- Debug APK build and SHA-256: passed in CI run #46164852012; APK SHA-256: `64fd340b918bc5c6e977a74bcc92dce79cdf6c1f7dd482b81045f3a999bc7490`
- HONOR 200 runtime verification: pending

## Previous evidence (0.3.x)

The owner reported a successful 0.2.0-dev build. The 0.1.0-dev APK was owner-reported to pass five basic HONOR 200 smoke tests. Exact APK/source hashes and a complete device build transcript were not retained. Neither result verifies the 0.5.0-dev launcher architecture.

The previous 0.3.1-dev source record explicitly marked its exact APK build and HONOR 200 dock/card checks as pending.

## Required checks for 0.14.0-dev

1. Run python3 scripts/test-project-integrity.py.
2. Run :app:lintDebug and :app:testDebugUnitTest, including HomePagesTest, PinnedAppsTest, FavoritesTest, AppSearchTest (including composed/decomposed Unicode), LargeFoldersTest, ShortcutCleanupTest and LauncherModeTest.
3. Run :app:assembleDebug and record the APK SHA-256.
4. Install as an update with adb install -r ...; open Astra's temporary setup entry and approve the Android HOME role request; verify the setup entry disappears from the ordinary app drawer after consent and Astra is selected as the default Home app.
5. Verify that the system HOME activity is the only HOME entry, the setup alias is disabled after consent, Home returns to Astra, Back at the home root is consumed, Back from the app drawer returns to the desktop in Standard mode, and Astra is absent from ordinary Recents.
6. Verify wallpaper visibility and label readability on bright/dark wallpapers; check that adaptive icon masks and effects remain intact and legacy icons use the graphite tile. Check 12/24-hour clock preference changes, adaptive grid column counts in portrait/landscape and clock/calendar card layout at normal and enlarged font scales, the search-pill outline and swipe-up, and the dock outline/translucency. Verify drawer search, app launch, forty-eight-shortcut limit, multi-page swiping, pin/unpin persistence, five-item dock limit, dock launch, empty dock slots, package removal/reinstall, exact launcher-component cleanup, icon cache invalidation, burst package refreshes and refresh behavior.
7. Verify both launcher modes: fresh install and missing/unknown preference open Standard with every launchable app represented on the desktop across all required pages (64+ apps must not be truncated); apps assigned to large folders appear in the folder and are not duplicated as loose tiles. Switching to Drawer keeps the user on the desktop and shows only pinned shortcuts there; swiping up opens the complete app grid. Back clears search first, then closes the drawer, and HOME always returns to the desktop. Both choices survive process and device restarts; mode settings remain accessible from the desktop and drawer.
8. Check portrait/landscape, keyboard/IME insets, default and enlarged system font scales, status/navigation bar contrast and process/device restart. In the dock, long-press each favorite and verify left/right moves, boundary behavior, removal and order persistence across process restart.
9. On the clock/date page, confirm vertical swipes do not scroll the page. Verify the widget page remains fully visible with 12 loose apps, or 4 when one/two folders are present, while subsequent pages continue to hold up to 16 apps. Repeat with portrait, landscape and enlarged font scale. Test slow horizontal drags, fast flicks, direction reversals and page edges; confirm the Roll rotation follows the finger, each icon visibly separates into top and bottom halves along a horizontal center seam, folds around the X axis and re-joins cleanly, the wallpaper stays visible behind the rotating page without a black shadow block, and no clipping or stutter appears. Also verify desktop/drawer and Back transitions, large-list filtering, dock reordering and folder-cell changes.
10. Record exact source SHA, APK SHA-256, full MagicOS build string, Android API, date, tested steps and pass/fail results. Do not infer device compatibility from compileSdk, CI or a previous APK.

Verify that a simulated LauncherApps enumeration failure leaves the last known app list, favorites, pinned shortcuts and folder contents untouched; a later successful scan must still prune genuinely unavailable launcher components. Confirm that icon-cache invalidation does not hold the cache monitor during drawable rasterization and that repeated search keystrokes use the precomputed normalized label/package fields.

Also verify large folders: add/remove, 18-app limit, direct launch, custom names (including blank-name reset and long Unicode names), name persistence, app removal when its launcher activity disappears while the package remains installed, small and landscape screens; search pill tap opens the keyboard and swipe-up does not.

The 0.13.0-dev CI run passed source integrity, Android Lint, JVM unit tests, debug APK assembly, checksum creation, clean-checkout verification and artifact upload. Its split-icon appearance and page-background behavior have not yet been device-verified. The 0.14.0-dev CI run (#46164852012) also passed source integrity, Android Lint, JVM unit tests, debug APK assembly, checksum creation, clean-checkout verification and artifact upload. The horizontal top/bottom split appearance remains pending HONOR 200 runtime validation.
