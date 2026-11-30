## 0.24.0-rust — Feature migration

- Replace the placeholder monogram grid with Android PackageManager app icons, rendered from AdaptiveIconDrawable to PNG by Android Canvas through JNI.
- Port persistent Rust state for Standard/Drawer modes, five ordered dock favorites, 48 pinned shortcuts, two large folders and user-created home folders.
- Port the home ordering, folder creation, folder add/remove/dissolve, rename, cleanup and app-search rules with Rust unit tests.
- Add the clock/date/greeting service cards, wallpaper background, searchable drawer, home page budget, page indicator and five-slot dock.
- Add desktop app reordering and drop-to-create/drop-to-add folder gestures, contextual actions, app launch scale-up bounds and Android HOME role consent.
- Add an icon split-fold page-turn effect, spring-like drawer motion, press scale and staggered drawer entrances in Rust; the original full-page 3D Roll and folder morph remain device-tuning work.
- Persist settings as versioned JSON in Android's private app files directory.
- CI and HONOR 200 runtime verification pending.

## 0.23.0-rust

- Start an isolated Rust-native launcher rewrite on the rust-native branch, based on main commit 3572557c166da58fe637015e929eb80b64f7fbeb.
- Replace the app's Kotlin/Jetpack Compose runtime with Rust, egui/eframe and the Android NativeActivity entry point.
- Add Rust/JNI integration for Android MAIN/LAUNCHER activity discovery and explicit app launch.
- Add Turkish-insensitive search, deterministic app ordering, paged app-grid state and Rust unit tests.
- Keep the original Kotlin/Compose implementation unchanged on main; this branch is a first migration milestone, not feature parity.
- CI and HONOR 200 runtime verification pending.

## 0.22.0-dev

- Give the app drawer a spring-driven sheet motion: it rises on one decelerating spring while the desktop sinks away beneath a soft emphasized scrim, and it drops back into its slot the same way; both share one arrive/leave easing pair so every surface moves as one material.
- Cascade drawer icons in with a staggered spring entrance: leading icons lead by one 14 ms step each (capped at 18 items so the tail never waits), and the cascade repeats on every drawer open and search filter change.
- Make every press rigid on the way down and gently overshooting on the way up (asymmetric press springs) across desktop tiles, drawer tiles, user-folder tiles, folder content items and dock favorites.
- Land reorders, folder drops and folder-content changes on a low spring bounce with explicit animateItem specs, so neighboring icons spring aside instead of sliding linearly.
- Recede the turning desktop page into depth (it dims slightly while its halves fold), lift the dragged icon with one spring overshoot, and grow the drop-target ring in and out with a spring instead of a hard border toggle.
- Settle the folder morph through one small overshoot while its shadow rises with the panel, and cascade the folder's apps in one step apart with the same spring language.
- Brighten the drawer search pill toward teal with a faint outer halo while focused, drawn only in the draw phase.
- Add staggered-entrance regression tests; increment Android versionCode to 42.
- CI and HONOR 200 runtime verification pending.

## 0.21.0-dev

- Open the app drawer by swiping up anywhere on the desktop; the pager, scrolling grids and icon long-press drags consume their own gestures first so nothing else changes.
- Close the app drawer by pulling it down from the header, search field or empty state; the drawer grid keeps its scroll until it is back at the top.
- Add one haptic tick to icon pickup, folder creation, folder adds and both drawer swipe gestures, and bounded press-down feedback on user-folder tiles and folder content items.
- Reject gesture-navigation icon replies for icons outside the window, so a neighbouring composed pager page can no longer answer with an off-screen position; add unit tests for the visibility predicate.
- Make the lazy-list key collision-proof with a '#' separator and skip unchanged bounds writes on every layout pass; increment Android versionCode to 41.
- CI and HONOR 200 runtime verification pending.

## 0.20.0-dev

- Replace the unreliable OEM-dependent Clip Reveal app launch with explicit window enter/exit scale and fade animations; keep a fade fallback for launches without an icon origin.
- Increase the HOME return motion to a visible but bounded scale/opacity settle and shorten the row reveal wave.
- Replace the separate user-folder Dialog window with a same-window morphing overlay that expands from the measured folder tile and closes back to its exact origin.
- Add geometry and animation regression tests; increment Android versionCode to 40.
- CI and HONOR 200 runtime verification pending.

## 0.19.0-dev

- Add persistent home-screen folders created by dragging one app icon onto another.
- Add direct drop targets for adding apps to folders, plus folder rename and app removal.
- Add animated folder open/close transitions with spring expansion and restrained fade/scale exit.
- Add long-press drag-and-drop on desktop app tiles, drop-edge reordering and center-drop folder creation.
- Animate moved tiles with Compose item placement and lift/scale feedback while dragging.
- Preserve the existing icon-origin Android Clip Reveal launch path and HOME return animation; Android/MagicOS continues to own target-app close transitions.
- Increment Android versionCode to 39.
- CI and HONOR 200 runtime verification pending.

## 0.18.8-dev

- Make the left/right split visible: each panel now folds by up to 28% of its width, peaking halfway through a swipe and returning to zero at both resting positions.
- Remove the two black seam lines drawn during the page turn.
- Settle the pager on its current page when the HOME intent arrives, so a half-turned page is not carried over.
- Add unit tests for the split curve.
- Recede the home content to 92% when an app or the overview covers it, and settle it back to 100% on return.
- Delay the return motion briefly and bring cards, icon rows and the dock back in a fading wave.
- Answer the gesture-navigation contract with the closing app's icon position, on systems that send it.
- Increment Android versionCode to 38.
- Not yet verified on a device.

## 0.18.6-dev

- Reserve MainActivity exclusively for Android's selected HOME role; first-run setup now uses a separate LauncherSetupActivity.
- Align the HOME manifest with AOSP Launcher3 task semantics, including empty task affinity, singleTask, clearTaskOnLaunch, stateNotNeeded and resumeWhilePausing.
- Remove excludeFromRecents and alwaysRetainTaskState from HOME; exclude only the one-time setup Activity.
- Add debug HOME_TASK lifecycle diagnostics for selected HOME component, task ID, root status and Activity destruction.
- Increment Android versionCode to 36.

## 0.18.5-dev

- Keep the last complete app list and rasterized icon bitmaps in process memory across HOME Activity recreation.
- Stop rescanning every installed app whenever the user returns from another app; perform the initial scan only when no snapshot exists.
- Keep LauncherApps package callbacks registered for the HOME Activity lifetime so installs, removals and updates still refresh the list while Astra is in the background.
- Publish a new app snapshot only when its app models or cached icons actually change, avoiding unnecessary Compose page/grid reconstruction.
- Restore favorites, pinned shortcuts and folder contents immediately from the retained app snapshot.
- Increment Android versionCode to 35.

## 0.18.3-dev

- Preserve the currently active desktop page when Android returns to HOME; do not jump to the clock/widget page.
- Convert Compose window-space icon bounds to ActivityOptions source-view coordinates and screen-space LauncherApps source bounds.
- Use a visible 300 ms HOME re-entry motion after returning from another app.
- Keep a system fade fallback when an app is launched from search without an icon origin.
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
