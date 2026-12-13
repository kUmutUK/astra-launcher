## 0.23.0-dev

- Add an opt-in Android GestureNavContract return surface, following Lawnchair's non-Quickstep fallback.
- Report the visible desktop, favorites-dock or large-folder icon bounds with a temporary SurfaceControl-backed icon surface.
- Keep OEM-customised ROMs (including Xiaomi/ColorOS families) disabled by default; the user can explicitly enable the experimental handoff.
- Keep app-opening and Recents/Quickstep task transitions under Android/ColorOS; this does not add QuickSwitch or a Quickstep provider.
- Add compatibility-default regression tests and preserve the existing no-double-animation HOME/drawer policy.
- Increment Android versionCode to 37.

## 0.22.0-dev

- Reserve Compose drawer fade/slide and wallpaper-scrim animation for user-driven navigation.
- Snap the drawer closed when launching an app from the drawer so it does not animate over Android/ColorOS app-window opening.
- On reused HOME intents, reset drawer/search and snap the pager to page zero without a second animation competing with Quickstep/Recents.
- Keep Android/ColorOS as the sole owner of app-window open/close transitions.
- Add unit regression tests for user navigation versus system transition handoffs.
- Increment Android versionCode to 36.

## 0.21.0-dev

- Add a root-gated System animations panel for Android's window, activity-transition and animator-duration scale values.
- Read and write only the fixed Settings.Global keys; validate values to 0x–10x and reject arbitrary shell input.
- Verify the values after applying and show the actual values returned by the ROM.
- Keep all root commands behind explicit user actions; never request root during launcher startup.
- Update the current validation target to Xiaomi Mi 11 Lite, ColorOS-based Android 13 (API 33).
- Increment Android versionCode to 35.

## 0.20.0-dev

- Replace the 72° edge-pivoted page Roll with a standard flat horizontal pager using Compose's default fling behavior.
- Remove the vertical left/right split painter and per-surface drawing layers from icons, service cards and folders.
- Remove ActivityOptions icon-origin Scale-Up; Android/MagicOS now owns application window open/close transitions.
- Remove synthetic HOME re-entry fade/scale/translation so returning from Recents does not replay a launcher-wide animation.
- Keep short, restrained press feedback and simple fade/slide transitions for drawer and content updates.
- Increment Android versionCode to 34.

## 0.19.0-dev

- Add an optional, user-initiated root access check to Astra settings.
- Restrict the probe to the fixed, read-only `id -u` command; do not accept shell text from the UI or request root during startup.
- Run the check off the main thread with a 25-second timeout and handle granted, denied, unavailable, timed-out and interrupted states.
- Add unit coverage for accepting only a successful UID 0 response.
- Increment Android versionCode to 33.

## 0.18.2-dev

- Add native Android scale-up launch transitions anchored to the tapped app icon across desktop, drawer, large folders and favorites dock.
- Animate HOME re-entry with a restrained spring fade/scale/vertical settle after returning from an app.
- Keep target-app close and predictive-back transitions under Android's control; do not add an artificial launcher-side delay.
- Increment Android versionCode to 32.

## 0.18.1-dev

- Extend the desktop pager to the full available screen width so the 72° page turn no longer exposes the old 16 dp side gutters.
- Keep the 16 dp visual inset inside the grid content and preserve the drawer, handle and favorites-dock margins.
- Preserve the native page Roll and vertical left/right split animation.
- Increment Android versionCode to 31.

## 0.18.0-dev

- Preserve the 72° edge-pivoted page Roll and vertical left/right split on app tiles, widget cards and large-folder previews.
- Move the drawer scrim animation read into the draw phase and isolate the clock/date minute tick inside its own card subtree.
- Precompute launcher component/list keys, mark launcher app models immutable, pre-upload icon bitmaps and cache large-folder grouping.
- Add a release-optimised, debug-signed preview build for on-device smoothness comparisons; CI publishes its APK and SHA-256.
- Keep JankStats debug-only for diagnosis; do not add a per-frame JNI/Rust hop without evidence that it addresses the measured bottleneck.
- Increment Android versionCode to 30.

## 0.17.3-dev

- Replace the ineffective RuntimeShader split with two direct, clipped drawing passes for each home app tile, widget card and large-folder preview.
- Scale left and right panels around their outer edges so the top-to-bottom center seam opens visibly with pager progress.
- Remove all per-item RenderEffect/RuntimeShader layers and avoid extra offscreen compositing.
- Preserve the native 72° page roll; slightly increase pager settling stiffness.
- Increment Android versionCode to 27.

## 0.17.2-dev

- Keep the native 72° edge-pivoted page turn and the stable favorites dock/page controls.
- Share one compiled split shader across app tiles and one across equal-width widget/folder surfaces per page, instead of compiling a shader for every item.
- Force offscreen compositing for each split surface so Android applies the shader consistently.
- Increase the visible left/right panel separation and remove the extra full-grid shader pass to reduce GPU work during swipes.
- Increment Android versionCode to 26.

## 0.17.1-dev

- Restore the visible 72° edge-pivoted 3D page turn on Android 13+ as well as older supported Android versions.
- Keep the AGSL cylindrical surface shader and the vertical left/right split on app tiles, both widget cards and large-folder previews.
- Keep the favorites dock and page controls outside the transformed grid.
- Record the runtime regression reported on HONOR 200: the shader-only page transform in 0.17.0-dev behaved like a normal horizontal slide.
- Increment Android versionCode to 25 for safe in-place updates.

## 0.17.0-dev

- Match the supplied Realme Roll reference more closely with a directional, one-edge cylindrical projection driven by swipe progress.
- Split every home-screen app tile, both information-widget cards and each large-folder preview into left/right panels along a top-to-bottom seam; the panels rotate apart with the cylindrical page roll.
- Keep the favorites dock and page controls outside the rolling grid so they remain stable during the transition.
- Remove the extra edge-hinged page rotation from the AGSL path; retain a simpler 3D fallback on Android versions without RuntimeShader.
- Increment Android versionCode to 24.

## 0.16.0-dev

- Restore the prominent edge-pivoted 72° 3D page Roll while retaining the cylindrical page-surface shader on Android 13+.
- Restore per-icon horizontal center splitting: the upper and lower halves fold in opposite directions in sync with the page swipe, then rejoin at rest.
- Keep the same 3D page-turn fallback on Android versions without AGSL RuntimeShader.
- Increment Android versionCode to 23.

## 0.15.0-dev

- Replace the edge-hinged page turn with a horizontally curved cylindrical Roll effect driven by an AGSL shader on Android 13+.
- Keep app icons whole; the page surface itself bends across its width as the user swipes, with a lightweight 3D fallback on older Android versions.
- Increment Android versionCode to 22.

## 0.14.0-dev

- Split each home-screen app icon into top and bottom halves along a horizontal seam; the two pieces fold around the X axis during Roll motion and rejoin at rest.
- Preserve the wallpaper-safe page Roll transition and keep per-frame icon transforms inside graphics layers.
- Increment Android versionCode to 21.

## 0.13.0-dev

- Remove the rotating page's dark drop shadow so the live wallpaper remains visible behind the page turn.
- Split each home-screen app icon into two clipped halves that fold away from the center seam during Roll motion and rejoin at rest.
- Keep per-frame split transforms inside graphics layers to avoid rebuilding the full app grid while swiping.
- Increment Android versionCode to 20.

## 0.12.0-dev

- Lock vertical scrolling on the clock/date widget page and use a smaller first-page app capacity so its contents fit without hiding overflow behind a scroll gesture.
- Add a perspective Roll page transition with edge rotation, depth and soft scale/fade.
- Animate home app icons independently with subtle fan-out and tilt during page turns.
- Increment Android versionCode to 19.

## 0.11.0-dev

- Make horizontal desktop-page swipes settle with a no-bounce spring and a responsive page threshold.
- Prepare one adjacent page ahead of time to reduce first-frame work during page changes.
- Add subtle finger-tracked parallax and scale using a graphics layer rather than remeasuring page contents.
- Increment Android versionCode to 18.

## 0.10.0-dev

- Animate transitions between the home desktop and app drawer with restrained slide, scale and fade motion plus a smoothly blended wallpaper scrim.
- Add a consistent spring-based press response to app tiles, folder icons, the search pill, empty desktop card and favorites dock.
- Animate keyed grid-item placement while filtering, and animate dock slots, folder cells, page indicators and the minute clock.
- Precompute favorite, pinned and folder membership sets so visible tiles do not repeatedly scan the same lists during composition.
- Add the explicitly pinned-by-BOM Compose Animation module.
- Increment Android versionCode to 17.

## 0.9.0-dev

- Keep the last known app list and saved shortcuts when a temporary LauncherApps scan fails; do not prune favorites, pinned apps or folders from a failed scan.
- Move favorites one position left or right from the dock item's long-press menu, with deterministic boundary behavior and persistent ordering.
- Pre-normalize app labels and package names when the app list changes so each search keystroke only checks cached fields.
- Render cache misses outside the icon-cache monitor to avoid blocking the main thread during package-change invalidation.
- Require a deliberate 48dp upward drag on the search pill before opening the drawer.
- Strengthen CI source-cleanliness and require a successful check run on the exact main-branch commit before building a release.
- Increment Android versionCode to 16.

## 0.8.1-dev

- Correct Standard mode so every launchable app is shown on the desktop across as many pages as needed; apps grouped in large folders are represented by their folder instead of duplicate tiles.
- Make Drawer mode a conventional shortcut desktop with a swipe-up app drawer; both modes always return HOME to the desktop.
- Keep app pinning available only in Drawer mode and add regression tests for both desktop projections, large-folder de-duplication and more than 48 Standard-mode apps.
- Increment Android versionCode to 15.

## 0.8.0-dev

- Add selectable Standard and Drawer launch modes; Standard is the default and the selected mode persists across restarts.
- Drawer mode opens the full app list directly from Android HOME, while Standard retains the existing desktop and swipe-up app drawer.
- Add regression coverage for the Standard default, saved mode values and safe fallback for unknown preferences.
- Increment Android versionCode to 14.

## 0.7.1-dev

- Add persistent, editable names for both large folders with whitespace normalization and safe Unicode code-point limits.
- Prune favorites, home shortcuts and folder entries by exact launchable activity component instead of package-installed state.
- Add regression coverage for stale launcher activities and folder-name behavior.
- Increment Android versionCode to 13.

## 0.7.0-dev

- Add up to two large folders (3 x 3, direct launch) on the first home page, managed from the app long-press menu.
- Open the keyboard when the search pill is tapped.
- Increment Android versionCode to 12.

## 0.6.3-dev

- Make home and app-drawer grids responsive to available screen width.
- Respect the Android system 12/24-hour clock preference with a locale-aware time pattern; scale the time label for the wider 12-hour form.
- Debounce package-change bursts and cache unchanged app icon bitmaps across refreshes.
- Invalidate cached icons for changed packages and prune entries for apps that are no longer launchable.
- Normalize Unicode text before case- and diacritic-insensitive Turkish app search.
- Increment Android versionCode to 11.

## 0.6.2-dev

- Render app icons on the loader thread instead of during composition.
- Search ignores Turkish diacritics; the keyboard search key opens the first result; apps sort in Turkish alphabetical order.
- Forget shortcuts of uninstalled apps so they no longer occupy dock or home slots.
- Dock long-press opens a menu instead of removing the app immediately.
- Align the clock to the minute and use a fixed card height with a bounded row width.
- Increment Android versionCode to 10.

## 0.6.0-dev

- Redesign the home screen in a HarmonyOS-inspired style: system wallpaper, rounded-square icons, square clock and calendar cards, search pill, translucent dock without labels.
- Move the cards onto the first home page; the HOME action now returns to that page.
- Replace the NixOS palette with a blue and white one.
- Increment Android versionCode to 8.

## [Unreleased]

## 0.6.1-dev

- Restore the NixOS/Hyprland-inspired graphite, teal, rose and gold palette while retaining the HarmonyOS-inspired first-page widget layout and system wallpaper.
- Add subtle wallpaper scrims and ambient accent light fields, plus restrained glass-edge outlines for the search pill and dock.
- Redesign clock and calendar cards with consistent dark surfaces, clearer hierarchy and a monospace time/date treatment.
- Preserve Android adaptive icon rendering and masking instead of manually stretching foreground/background layers; use a graphite tile for legacy icons.
- Align system bar icon appearance with the dark translucent HOME surface.
- Increment Android versionCode to 9.



## 0.5.1-dev

- Separate the system HOME activity from the temporary setup/app-drawer entry.
- Request Android's HOME role only from the temporary setup entry; after consent, disable that entry so Astra no longer appears as a regular app icon.
- Remove the in-launcher "make default home" button; the HOME desktop is now only the system home surface.
- Keep Back on the desktop root and close the drawer before returning to the desktop.
- Increment Android versionCode to 7 for safe in-place updates from 0.5.0-dev.

## 0.5.0-dev

- Request Android's default HOME role on first launch; keep a manual fallback action if the user declines.
- Keep the reusable singleTask HOME activity out of the ordinary Recents task list and restore the desktop when Android reuses it for a HOME intent.
- Add horizontally swipeable home pages with 16 shortcut positions per page and a 48-shortcut total limit.
- Add a visible app-drawer swipe handle and page indicators.
- Increment Android versionCode to 6 for safe in-place updates from 0.4.0-dev.

## 0.4.0-dev

- Replace the previous all-apps-first screen with a persistent Android Home experience: a dedicated desktop, an app drawer, and a five-slot favorites dock.
- Add up to twelve ordered home shortcuts, independently persisted from dock favorites.
- Add long-press app actions for pinning/unpinning shortcuts and dock favorites.
- Keep the root launcher alive when Back is pressed; Back closes the app drawer first and otherwise stays on the home screen.
- Introduce a NixOS/Hyprland-inspired graphite, teal, rose and gold palette with HarmonyOS-style information cards and spacious touch targets.
- Increment Android versionCode to 5 for safe in-place updates from 0.3.1-dev.

## 0.3.1-dev

- Fix clipped detail text in the date and app-count summary cards by replacing the fixed 94dp height with a content-responsive minimum height of 116dp.
- Increment Android versionCode to 4 so this development build updates the installed 0.3.0-dev package in place.
- Extend the source-integrity gate to prevent reintroducing the fixed-height card regression.

## 0.3.0-dev

- Add a persistent five-app favorites dock under the app grid.
- Add long-press pin/unpin gestures to app tiles and dock items, with a visual favorite marker on pinned apps.
- Persist dock order in app-private SharedPreferences; no new runtime permissions or external storage are required.
- Increment Android versionCode to 3 for safe in-place updates from 0.2.0-dev.
- Add six JVM regression cases for dock state transitions and limits.

## 0.2.0-dev

- Introduce the first HarmonyOS-inspired visual pass: spacious rounded information cards, cool gradient background, large clock/date, localized greeting and larger app icons.
- Increment Android versionCode to 2 so the new debug APK can update the previously installed development build.
- Large folders, configurable dock, home-page navigation and real Android AppWidget hosting remain future milestones.

## 0.1.0-dev toolchain and launcher baseline

- Add Android Home role support, launchable-app discovery, search, app launching and package-change refresh.
- Add source integrity checks, unit tests and Android CI/release workflows.
- Pin stable AGP 9.5.1, Gradle 9.9.2, Kotlin/Compose compiler plugin 2.4.21, Compose BOM 2026.04.01, Activity Compose 1.13.0, Android API 36, Build Tools 36.0.0 and JDK 17.
- The owner reported five basic HONOR 200 device checks passing on the 0.1.0-dev APK; exact source/APK hashes and the full device build string were not retained.
