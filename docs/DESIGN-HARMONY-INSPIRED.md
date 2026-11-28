# Astra home launcher — NixOS and HarmonyOS design direction

## Intent

Astra remains a standard Android launcher using the public HOME role API. The design borrows broad, documented home-screen patterns—service-card hierarchy, large touch targets, shortcut areas and a dedicated app drawer—without copying Huawei/HONOR proprietary assets, private system components or code.

The second visual reference is the owner's NixOS + Hyprland + Serpantinum desktop: graphite surfaces, teal/rose/gold accents, soft layered depth, compact system-style labels and restrained typography. Phone UI remains native Android and adapts to Android's own status/navigation bars and app lifecycle.

## 0.6.0-dev visual direction

This section replaces the NixOS palette described below. The system wallpaper is shown behind the desktop (windowShowWallpaper, no permission needed), icons share one rounded-square mask, the first page carries square clock and calendar cards, and a search pill sits above a translucent dock. No Huawei assets, fonts or code are used.

## 0.5.0-dev home architecture

- **Home desktop:** live local clock/date, concise local information, manually pinned app shortcuts and a persistent five-slot dock.
- **App drawer:** a separate searchable grid of installed launchable activities. Long-press an app to open its shortcut/favorite actions.
- **Home shortcuts:** up to forty-eight shortcuts over horizontally swipeable pages (sixteen positions per page), ordered by the user's pin sequence and persisted in app-private preferences.
- **Favorites dock:** up to five shortcuts, stored separately from the home grid. Empty dock slots open the app drawer.
- **HOME task behavior:** Astra requests Android's HOME role on first launch; the activity is a reusable singleTask HOME target and excluded from ordinary Recents. Android's HOME intent restores the desktop surface even if a drawer/search was open.
- **Back behavior:** Back exits the drawer to the home desktop. At the desktop root it does not finish the launcher Activity. The Home button/gesture—not Back—is the system action that switches from another app to the selected HOME app.
- **Package updates:** the existing LauncherApps.Callback continues to refresh the app list; unresolved shortcut keys are not rendered until their app is available again.

The information cards show only local values (date and installed-app count). No weather, battery, network, calendar, AI suggestions or hardware telemetry is fabricated.

## Deliberate scope boundaries

Astra supports named large folders, swipeable desktop pages and one-slot favorites-dock reordering from the dock item's long-press menu. It does not yet provide resizable service widgets, Android AppWidget hosting, free-form desktop drag-and-drop placement, icon packs, notification badges or wallpaper-color extraction. These require distinct public Android APIs and their own interaction, permission and device validation; they are not simulated with non-functional UI.

Astra does not replace firmware, require root, remove the stock HONOR launcher or claim access to private HarmonyOS services. The system HOME role must be selected by the user through Android's role prompt.

## Reference principles

- HarmonyOS home screens organize apps and services into accessible home surfaces, shortcut bars and pages.
- Service widgets should be glanceable and use simple, unambiguous touch targets.
- The NixOS reference uses Serpantinum for its shell, a JetBrains Mono / Iosevka typography mix, wallpaper-aware Material You theming on desktop, a muted rose/teal accent palette, rounded Hyprland surfaces and carefully limited animations.

The mobile palette is intentionally bundled in the app for this increment; it does not try to read NixOS settings from the phone or require wallpaper permissions.

## Motion language

- Desktop/drawer changes use short fade, slide and scale transitions with a separately blended wallpaper scrim.
- Horizontal desktop pages settle with a no-bounce spring; one adjacent page stays composed to make the next grid ready.
- The clock/date widget page is vertically locked and reserves fewer loose app slots (12 without folders, 4 with folders); remaining apps continue on standard 16-item pages.
- The Roll transition follows swipe direction with a visible 72° edge-pivoted native page transform. Each app tile, widget card and large-folder preview is redrawn as two independently clipped left/right panels; the panels scale around their outer edges to open a vertical center seam. This uses Compose draw-phase transforms rather than per-item RuntimeShader/RenderEffect layers.
- Every home app tile, both information-widget cards and each large-folder preview split along a vertical center seam into left/right panels that rotate apart in sync with the cylindrical page roll. The favorites dock, page indicator, drawer handle and app drawer remain outside this per-item split effect.
- A small drag-linked counter-parallax and scale runs on the page graphics layer, keeping the gesture responsive without re-laying out every tile.
- Press feedback is a restrained 0.96–0.985 scale spring without bounce; scale updates are isolated to a graphics layer.
- App-grid items use stable keys and placement animations, so filtering and list changes do not make unrelated icons jump abruptly.
- Folder cells, dock slots, page indicators and the clock minute change use their own short transitions rather than animating the entire screen.
- Favorite, pinned and folder membership is pre-indexed when state changes, avoiding repeated scans for every visible app tile.

## Validation

Run python3 scripts/test-project-integrity.py, Android Lint, JVM unit tests and assembleDebug. Then install as an update on the HONOR 200, select Astra as the default Home app, and test Home/Back behavior, app launching/return, drawer search, shortcut pin/unpin, dock pin/unpin, persistence, package removal/reinstall, keyboard insets and enlarged system font scale. Do not mark the feature device-validated until those checks are recorded in docs/VALIDATION.md.
