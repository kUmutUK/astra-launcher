# Astra Launcher

**Current source snapshot: 0.22.0-dev**  
Target device: HONOR 200 · Target platform: MagicOS / Android 16 (API 36)

## 0.22.0-dev — Premium motion pass

- Drive the app drawer as a weighty sheet: one decelerating spring lifts it in, the desktop sinks away beneath an emphasized scrim, and both share one arrive/leave easing pair so the whole launcher moves as a single material.
- Cascade drawer and folder icons in with a staggered spring entrance — leading icons lead by 14 ms steps (capped at 18) and the tail rises together — repeating cleanly on every drawer open and search filter.
- Press any tile and it dives rigidly, then springs back through one gentle overshoot; reorders, folder drops and folder-content changes land on a low spring bounce, so neighbors spring aside instead of sliding.
- Deepen the desktop page turn: the moving page dims slightly as it recedes while its split halves fold and rejoin; the dragged icon pops free with one spring and the drop-target ring grows in and out.
- Settle the folder morph through one small overshoot while its shadow rises with the panel, and brighten the drawer search pill toward teal with a faint halo while focused.
- CI and HONOR 200 runtime verification pending.

## 0.21.0-dev — Desktop-wide drawer gestures and sharper feedback

- Open the app drawer by swiping up anywhere on the desktop, not only from the search pill; page swipes and icon long-press drags keep their own gestures.
- Close the drawer by swiping down from its header, search field or empty state; the app grid consumes the gesture while it can still scroll, so pulling down at the top closes it.
- Confirm icon pickup, folder creation, folder adds and both drawer swipes with one haptic tick, and give user-folder tiles and folder content the same bounded press-down feedback as desktop tiles.
- Filter gesture-navigation icon replies to icons actually inside the window, so neighbouring composed pager pages can no longer receive an off-screen animation target.
- Use a collision-proof lazy-list key and skip redundant per-layout bounds writes during page swipes.
- CI and HONOR 200 runtime verification pending.

## 0.20.0-dev — Morphing folders and explicit app transitions

- Launch applications from their actual icon position with Android Scale-Up; use a fade fallback when no icon origin exists.
- Bring HOME back with a visible, bounded scale-and-opacity settle and a shorter staggered icon wave.
- Expand user-created folders directly from their home tile into a large same-window panel; close by reversing to the exact tile position.
- Keep the folder overlay in the HOME Compose layer rather than launching a separate Android Dialog window.
- Add geometry tests for the folder's start/end morph and fade tests for HOME return.
- CI and HONOR 200 runtime verification pending.

## 0.19.0-dev — Home interactions and animated folders

- Long-press and drag desktop icons to reorder them; the new order is saved across restarts.
- Drop one app onto another to create a persistent folder, or drop onto a folder to add it.
- Open folders with a spring expansion, close with a fade/scale transition, rename them and remove apps.
- Keep icon-origin app launch and the Android-owned app-close transition separate.
- CI and HONOR 200 device verification pending.

## 0.18.8-dev — Visible split Roll

- Fold each left/right panel by up to 28% mid-swipe and rejoin them at rest.
- Remove the black seam lines and settle the pager when HOME is pressed.
- Add home leave/return motion and the gesture-navigation icon-position reply.
- Pending CI and device verification.

## 0.18.7-dev — Quickstep HOME transition diagnostics

- Declare the privileged remote-transition permission as an optional system-build hook.
- Report whether the device actually grants that permission in debug HOME lifecycle logs.
- Document the boundary between app-owned icon launches and the system-owned Recents-to-HOME transition.
- Do not apply a fake Compose scale correction when the platform does not delegate the HOME transition.

## 0.18.6-dev — Native HOME task separation

- Reserve MainActivity exclusively for Android's HOME role and move first-run role consent to LauncherSetupActivity.
- Match AOSP Launcher3's HOME task attributes and use a dedicated empty task affinity.
- Log selected HOME component, task ID, root status and lifecycle events in debug builds.

## 0.18.5-dev — Retained icons and no rescan on return

- Keep the current app snapshot and rasterized icons in process memory if Android recreates the HOME Activity.
- Do not reload the entire app list on every return from another app.
- Listen for package changes while Astra is in the background and refresh only when the installed-app set or icon data changes.
- Restore favorites, pinned shortcuts and folder contents immediately from the retained snapshot.

## 0.18.4-dev — Icon launch reveal and stationary HOME

- Use Android Clip Reveal anchored to the tapped icon for desktop, drawer, folder and dock launches.
- Keep the last active desktop page when returning to HOME.
- Remove launcher-owned vertical/fade/scale re-entry motion so the desktop remains stationary.
- Use a fade fallback for search launches without an icon origin.

## 0.18.2-dev — App launch and return motion

- Launch apps with a native scale-up animation anchored to the tapped icon on the desktop, drawer, folders and favorites dock.
- Bring the HOME surface back with a restrained spring fade/scale settle after returning from an app.
- Leave the target app's close and predictive-back transition to Android.

## 0.18.1-dev — Full-width page Roll

- Let each desktop page rotate across the full screen width instead of leaving fixed side gutters.
- Keep app-grid content and bottom controls inset by 16 dp, so only the page transition becomes edge-to-edge.
- Preserve the 72° Roll and vertical split animation.

## 0.18.0-dev — Animation-preserving performance pass

- Keep the 72° page Roll and vertical left/right split animation on icons, cards and folders.
- Reduce animation-time recomposition by drawing the drawer scrim in the draw phase and isolating clock/date state.
- Cache app identity keys and folder grouping; prepare icon bitmaps before first display.
- Use the release-optimised `preview` APK for smoothness testing; debug builds retain frame diagnostics.


Astra is a native Android HOME-role launcher with two selectable layouts. Standard mode is the default and places all launchable apps directly on the desktop across swipeable pages; apps grouped into large folders are represented inside their folder rather than duplicated as loose tiles. Drawer mode keeps a shortcut desktop and opens the full app list with an upward swipe. Both modes retain the clock/date cards, folders and favorites dock, and the selected mode is saved across restarts. Astra does not modify firmware or require root; the stock HONOR launcher remains installed and can be selected again in Android settings.

## 0.17.3-dev — Direct-drawn vertical split and smoother Roll

- Keep the native 72° edge-pivoted page turn and stable favorites dock/page controls.
- Draw each app tile, clock/info card and large-folder preview twice through mirrored left/right clipping regions.
- Fold the halves around their outer edges so the vertical center seam opens visibly during the swipe.
- Remove all per-item RuntimeShader/RenderEffect layers; the split runs in Compose's draw phase.
- Increase pager settling stiffness for a more responsive release.

## 0.17.0-dev — Reference-matched cylindrical Roll

- Use a directional, one-edge cylindrical projection that follows the swipe direction.
- Keep icons, labels and service cards on one continuous rolling grid surface; do not split individual icons.
- Keep the favorites dock and page controls stable while the grid rolls.


## 0.13.0-dev — Split icon Roll and clean page depth

- Remove the dark page shadow during rotation so the wallpaper remains visible behind the turning page.
- Split each home icon into two clipped halves; they fold away from the center seam with opposing 3D rotations and rejoin when the swipe ends.
- Keep the per-frame half-icon transforms in graphics layers and preserve the existing page-swipe spring.
- Increment Android versionCode to 20.

## 0.12.0-dev — Roll page transitions and fixed widget page

- Keep the clock/date page stationary vertically; its first page has a fixed app budget (12 apps, or 4 when folders are shown) and later pages retain the normal 16-app capacity.
- Add a Realme-style Roll transition: pages rotate around their vertical edge with camera perspective and a soft depth/scale fade.
- Let app icons fan out individually by a few dp and tilt slightly during the page turn, then settle back into their grid.
- Increment Android versionCode to 19.

## 0.11.0-dev — Fluid home-page swiping

- Tune horizontal page snapping with a no-bounce spring and a responsive 0.4-page commit threshold.
- Keep one neighboring desktop page composed so its grid is prepared before a swipe reaches it.
- Add subtle drag-linked parallax and scale on a graphics layer, avoiding a full layout animation during the gesture.
- Increment Android versionCode to 18.

## 0.10.0-dev — Fluid motion

- Animate desktop/drawer transitions and blend the wallpaper scrim instead of switching surfaces instantly.
- Use a restrained spring press response across app tiles, folders, search and the favorites dock.
- Animate grid placement, dock-slot and folder changes, the page indicator and clock minute transition.
- Pre-index favorite/pinned/folder membership to reduce repeated list scans during composition.
- Increment Android versionCode to 17.

## 0.9.0-dev — Smoothness and dock control

- Keep the last known app list and saved shortcuts when Android temporarily fails to enumerate launchable activities; a failed scan no longer prunes user data.
- Move favorites one position left or right from the dock item's long-press menu.
- Pre-normalize app labels and package names when the app list changes, reducing repeated Unicode work while typing.
- Rasterize uncached icons outside the cache lock so package callbacks cannot block the UI on icon rendering.
- Require a deliberate upward swipe before opening the drawer, avoiding accidental opens from small finger movement.
- Increment Android versionCode to 16.

## 0.8.1-dev — Standard and drawer modes

- Correct Standard mode to show all launchable apps on the desktop; Drawer mode uses pinned desktop shortcuts plus a swipe-up app drawer.
- Give each large folder a persistent custom name; names are trimmed, whitespace-normalized and safely limited by Unicode code point.
- Remove stale favorites, home shortcuts and folder entries when their exact launcher activity is no longer available, even if its package remains installed.

## 0.7.0-dev — Large folders

- Up to two large folders of nine apps each on the first home page; icons launch directly. Add apps from the long-press menu.
- Tapping the search pill opens the drawer with the keyboard ready; swiping it up opens the drawer without the keyboard.

## 0.6.3-dev — Responsive and refresh refinement

- Adapt home and app-drawer grids to available width instead of assuming a fixed four-column layout.
- Follow Android's preferred 12/24-hour clock setting and use a locale-aware time pattern.
- Debounce bursts of package-change callbacks so rapid installs/updates do not queue repeated full app scans.
- Cache rasterized app icons by package, activity and user, with package-specific invalidation; invalidate only changed packages and always refresh app labels.
- Normalize Unicode text before Turkish-insensitive search so composed and decomposed accents match consistently.
- Increment Android versionCode to 11.

## 0.6.2-dev — Search and interaction refinement

- Render app icons on the loader thread instead of during composition.
- Search ignores Turkish diacritics; the keyboard search key opens the first result; apps sort in Turkish alphabetical order.
- Forget shortcuts of uninstalled apps so they no longer occupy dock or home slots.
- Dock long-press opens a menu instead of removing the app immediately.
- Align the clock to the minute and use a fixed card height with a bounded row width.

## 0.6.1-dev — HarmonyOS × NixOS visual refinement

- Retain the system wallpaper, rounded-square icons, first-page clock/calendar cards, search pill and translucent dock.
- Restore the graphite, teal, rose and gold palette from the NixOS/Hyprland desktop, with subtle wallpaper scrims and ambient accent light.
- Use consistent dark glass cards with restrained outlines and cleaner clock/calendar typography.
- Keep platform adaptive-icon masking intact and give legacy icons a graphite tile.
- CI validation and HONOR 200 runtime verification are tracked in docs/VALIDATION.md.

## 0.5.1-dev — Home launcher

- A dedicated home screen with a live clock, Turkish date and restrained information cards.
- A separate searchable app drawer containing launchable Android apps.
- In Drawer mode, up to forty-eight ordered desktop shortcuts across horizontally swipeable pages (sixteen positions per page), stored in app-private preferences.
- A five-slot favorites dock, persisted independently from home shortcuts.
- In Drawer mode, long-press apps to pin/unpin desktop shortcuts; in both modes, long-press to add/remove a dock favorite or large-folder entry. Swipe horizontally between pages and swipe up from the bottom handle to open the app drawer.
- A dedicated Android HOME activity. A temporary first-run entry requests the HOME role; after approval, its app-drawer shortcut disables itself so Astra is reached through the system Home action instead of being opened like a regular app.
- Back closes the app drawer first and is consumed at the root desktop; the HOME activity stays out of the ordinary Recents list.

Custom large-folder names and dock item reordering are implemented. Free-form desktop drag-and-drop placement, real Android AppWidget hosting and wallpaper-derived color extraction remain future milestones.

## Toolchain

AGP 9.5.1 · Gradle 9.9.2 · Kotlin/Compose compiler 2.4.21 · Compose BOM 2026.04.01 · Activity Compose 1.13.0 · API 36 · Build Tools 36.0.0 · JDK 17.

## Validation

The source-integrity gate, Android Lint, JVM unit tests and debug APK build must pass for the exact commit before it is treated as build-validated. The current 0.13.0-dev revision requires CI execution and a fresh HONOR 200 split-icon/page-background smoke test. See docs/VALIDATION.md for the evidence boundary and device checklist.
