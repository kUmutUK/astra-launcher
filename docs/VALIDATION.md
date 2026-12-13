# Validation and evidence boundary

## Current source snapshot

- Version: 0.23.0-dev (versionCode 37)
- Target device: Xiaomi Mi 11 Lite
- Target platform: ColorOS-based Android 13 (API 33)
- Minimum supported API: 29
- Architecture: separate system HOME activity, temporary first-run launcher alias, selectable persistent Standard and Drawer modes, searchable adaptive app grid, flat horizontal pager with platform-default settling, user-only Compose drawer motion, no-motion app-launch and HOME handoffs to Android/ColorOS, root-gated controls for three Android global animation scales, opt-in GestureNavContract return-surface handoff with OEM-safe defaults, stationary HOME re-entry, restrained press feedback, stable favorites dock and vertically locked widget page, forty-eight pinned shortcut slots in Drawer mode, two persistent named 3×3 large folders and an independent five-item reorderable favorites dock
- Source-integrity checks for this revision: pending CI
- Android Lint for this revision: pending CI
- JVM unit tests for this revision: pending CI
- Debug and preview APK builds and SHA-256 values for this revision: pending CI
- Debug frame diagnostics: JankStats (debug builds only), tagged with `home_swipe`, `drawer` and `idle` interaction state
- Mi 11 Lite ColorOS runtime verification: pending

## Previous evidence (0.3.x)

The owner reported a successful 0.2.0-dev build. The 0.1.0-dev APK was owner-reported to pass five basic HONOR 200 smoke tests. Exact APK/source hashes and a complete device build transcript were not retained. Neither result verifies the 0.5.0-dev launcher architecture.

The previous 0.3.1-dev source record explicitly marked its exact APK build and HONOR 200 dock/card checks as pending.

## Required checks for 0.23.0-dev

1. Run python3 scripts/test-project-integrity.py.
2. Run :app:lintDebug and :app:testDebugUnitTest, including HomePagesTest, PinnedAppsTest, FavoritesTest, AppSearchTest (including composed/decomposed Unicode), LargeFoldersTest, ShortcutCleanupTest and LauncherModeTest.
3. Run :app:assembleDebug and :app:assemblePreview; record both APK SHA-256 values. Use preview for smoothness comparisons and debug for JankStats logs.
4. Install as an update with adb install -r ...; open Astra's temporary setup entry and approve the Android HOME role request; verify the setup entry disappears from the ordinary app drawer after consent and Astra is selected as the default Home app.
5. Verify that the system HOME activity is the only HOME entry, the setup alias is disabled after consent, Home returns to Astra, Back at the home root is consumed, Back from the app drawer returns to the desktop in Standard mode, and Astra is absent from ordinary Recents.
6. Verify wallpaper visibility and label readability on bright/dark wallpapers; check that adaptive icon masks and effects remain intact and legacy icons use the graphite tile. Check 12/24-hour clock preference changes, adaptive grid column counts in portrait/landscape and clock/calendar card layout at normal and enlarged font scales, the search-pill outline and swipe-up, and the dock outline/translucency. Verify drawer search, app launch, forty-eight-shortcut limit, multi-page swiping, pin/unpin persistence, five-item dock limit, dock launch, empty dock slots, package removal/reinstall, exact launcher-component cleanup, icon cache invalidation, burst package refreshes and refresh behavior.
7. Verify both launcher modes: fresh install and missing/unknown preference open Standard with every launchable app represented on the desktop across all required pages (64+ apps must not be truncated); apps assigned to large folders appear in the folder and are not duplicated as loose tiles. Switching to Drawer keeps the user on the desktop and shows only pinned shortcuts there; swiping up opens the complete app grid. Back clears search first, then closes the drawer, and HOME always returns to the desktop. Both choices survive process and device restarts; mode settings remain accessible from the desktop and drawer.
8. Check portrait/landscape, keyboard/IME insets, default and enlarged system font scales, status/navigation bar contrast and process/device restart. In the dock, long-press each favorite and verify left/right moves, boundary behavior, removal and order persistence across process restart.
9. On the clock/date page, confirm vertical swipes do not scroll the page. Verify the widget page remains fully visible with 12 loose apps, or 4 when one/two folders are present, while subsequent pages continue to hold up to 16 apps. Repeat with portrait, landscape and enlarged font scale. Test slow horizontal drags, fast flicks, direction reversals and page edges; confirm the pager stays a flat horizontal slide with no Y-axis rotation, perspective fold, icon/card/folder split, black gap or forced scaling. Confirm wallpaper and grid margins remain stable and page settling feels consistent in both directions. Also verify desktop/drawer and Back transitions, large-list filtering, dock reordering and folder-cell changes.
10. Launch apps from desktop, drawer, large-folder preview and favorites dock. Confirm Astra supplies no ActivityOptions transition or icon source bounds; Android/ColorOS controls the app-window animation. Specifically launch from the drawer and confirm the drawer and wallpaper scrim snap away rather than running a competing Compose fade/slide over the app-opening transition. Verify rapid taps do not queue duplicate launches.
11. Return from launched apps with Back, HOME and Recents with GestureNavContract disabled. Confirm the HOME surface stays at its existing scale, opacity and vertical position; a HOME intent must close any open drawer and reset the pager without an animated pager/drawer/scrim transition. It must not replay a synthetic HOME entrance animation. Confirm the app's own close and predictive-back transition remains Android-controlled.
12. On an AOSP-like emulator/device, explicitly enable GestureNavContract and test returns from desktop, dock and large-folder preview icons. Confirm the requested icon is the only hidden source icon while its SurfaceView is active, the icon position is reported, and the surface is removed after the finish callback or timeout. On the Xiaomi Mi 11 Lite / ColorOS-based Android 13 target, verify the option defaults off; only test manual opt-in after confirming the ROM still completes HOME navigation and Recents correctly. Disable it again if any stuck/duplicate icon or transition occurs.
12. Record exact source SHA, APK SHA-256, full installed ColorOS build string, Android API, date, tested steps and pass/fail results. Do not infer device compatibility from compileSdk, CI or a previous APK.

Verify that a simulated LauncherApps enumeration failure leaves the last known app list, favorites, pinned shortcuts and folder contents untouched; a later successful scan must still prune genuinely unavailable launcher components. Confirm that icon-cache invalidation does not hold the cache monitor during drawable rasterization and that repeated search keystrokes use the precomputed normalized label/package fields.

Also verify large folders: add/remove, 18-app limit, direct launch, custom names (including blank-name reset and long Unicode names), name persistence, app removal when its launcher activity disappears while the package remains installed, small and landscape screens; search pill tap opens the keyboard and swipe-up does not.

The owner reported after installing 0.17.2-dev on HONOR 200 that the transition remained unsmooth and the icon/folder/widget split was still invisible. The 0.17.4-dev follow-up keeps the verified split geometry and places retained Compose graphics layers beneath the split draw modifier on the widget cards and folder surfaces; app tiles already use a graphics layer for press feedback. The two split halves can therefore reuse retained child draw instructions rather than repeatedly traversing the full content tree. CI and HONOR 200 performance validation are pending for this revision.


The 0.18.0-dev snapshot does not change the working Roll geometry. It adds debug-only JankStats collection so slow frames are logged with their current interaction state. Use the capture steps in PERFORMANCE.md before selecting a Rust/JNI or GPU-renderer implementation; a native call on every Compose frame is not assumed to improve frame pacing.

## Optional root-access verification

- Opening Astra or returning HOME must not invoke `su` or display a root-manager prompt.
- In Astra settings, tap **Root erişimini denetle** and verify the root manager is asked only at that moment.
- Verify the granted state requires exit code 0 and the exact `id -u` output `0`; a non-root UID or failed command must not be shown as granted.
- Verify denied, missing-`su`, timeout and activity-destroyed states do not crash the launcher or block the main thread.
- Confirm root checks run only after a user action. Verify the animation panel reads and writes only window_animation_scale, transition_animation_scale and animator_duration_scale; invalid values, non-finite values and arbitrary shell input are rejected. After apply, confirm the displayed values match settings get output. The 1x and all-off presets must update all three values together.



## Standard-motion and root-animation boundary

- The HOME pager remains flat; no 72° rotation, split painter, icon-origin Scale-Up or synthetic HOME re-entry transform may return.
- The app-window transition remains Android/ColorOS-owned. Drawer Compose motion is enabled only for user navigation; app-launch and HOME/Recents handoffs snap immediately. Root animation controls affect OS-wide scale values, not only Astra, and do not resolve transition-ownership conflicts.
- Root access must never run during startup or ordinary app launching. Read/write operations are user-initiated and limited to the three whitelisted Settings.Global animation keys.
- Values must be validated to finite 0x–10x, and every write must be followed by a read-back verification.
- Runtime verification is required on the Xiaomi Mi 11 Lite with the exact installed ColorOS ROM build. Older HONOR 200/MagicOS notes are historical evidence only.
