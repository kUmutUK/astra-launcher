# Astra Launcher

## 0.23.0-dev — Experimental gesture return handoff

- Add an optional GestureNavContract implementation for the app-to-home icon return path, based on Lawnchair's non-Quickstep fallback.
- Reuse the actual visible desktop, favorites-dock or large-folder preview icon position and a short-lived SurfaceControl-backed icon surface.
- Keep the feature off by default on Xiaomi/Redmi/POCO, Oppo/ColorOS, OnePlus, Samsung, Huawei/Honor and Meizu builds; manual opt-in remains available.
- Keep Android/ColorOS as the owner of app-opening and Recents task transitions. This is not QuickSwitch/Quickstep support.
- Add compatibility policy tests; increment Android versionCode to 37.

## 0.22.0-dev — System handoff motion isolation

- Keep the drawer fade/slide and wallpaper scrim for user-driven navigation only.
- Snap the drawer closed when an app is launched from the drawer, leaving the app-window transition entirely to Android/ColorOS.
- Restore HOME and the first desktop page without a second Compose drawer, scrim or pager animation during Quickstep/Recents handoff.
- Add regression tests for the distinction between user navigation and system-owned transitions.
- Increment Android versionCode to 36.

## 0.21.0-dev — Root-controlled system animations

- Add a dedicated panel for reading and changing Android's three global animation scales.
- Use root only after the user verifies access and opens the panel; accept no free-form shell commands.
- Read back and verify all values after applying; offer 1x defaults and an all-off preset.
- Keep the standard flat pager and Android/ColorOS-owned app-window transitions.
- Target Xiaomi Mi 11 Lite running ColorOS-based Android 13 (API 33); versionCode 35.

## 0.20.0-dev — Standard launcher motion

- Replace the 72° edge-pivoted page Roll with the standard flat horizontal pager and Compose's default fling behavior.
- Remove vertical split rendering from app icons, cards and folder previews.
- Let Android/MagicOS own app-window open/close transitions; remove icon-origin Scale-Up and the synthetic HOME return transform.
- Keep restrained press feedback and simple fade/slide transitions for drawer and content updates.
- Increment Android versionCode to 34.

## 0.19.0-dev — Explicit root access check

- Add an optional Root access section to Astra settings.
- Request root only after the user taps the check button; never invoke `su` during launcher startup.
- Run only the fixed, read-only `id -u` probe, with a bounded timeout and explicit handling for granted, denied, unavailable and interrupted access.
- Keep root access out of the launcher’s normal app-launch and home-screen paths.


**Current source snapshot: 0.23.0-dev**  
Target device: Xiaomi Mi 11 Lite · Target ROM: ColorOS-based Android 13 (API 33) · Root: user-authorized su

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


Astra is a native Android HOME-role launcher with two selectable layouts. Root access is optional: the launcher only checks it after an explicit tap in settings, and the check runs a fixed read-only identity command. The normal launcher experience does not require root. Standard mode is the default and places all launchable apps directly on the desktop across swipeable pages; apps grouped into large folders are represented inside their folder rather than duplicated as loose tiles. Drawer mode keeps a shortcut desktop and opens the full app list with an upward swipe. Both modes retain the clock/date cards, folders and favorites dock, and the selected mode is saved across restarts. Astra does not modify firmware or require root; the stock HONOR launcher remains installed and can be selected again in Android settings.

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
