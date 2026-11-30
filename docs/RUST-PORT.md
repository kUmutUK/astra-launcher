# Rust-native migration notes

## Boundary

The `rust-native` branch is an independent rewrite based on the unchanged `main` commit
`3572557c166da58fe637015e929eb80b64f7fbeb`. Its package ID is
`dev.kumutuk.astra.rust`, allowing the test build to coexist with the Compose app.

There are no project-owned Kotlin or Java source files in the Android application module.
Android provides `NativeActivity`; the Rust shared library is loaded through
`android.app.lib_name=astra`. Winit uses the Android NativeActivity backend and eframe
renders the interface with egui/OpenGL.

## First milestone

- Register Android HOME, DEFAULT and LAUNCHER intent filters.
- Query MAIN/LAUNCHER activities exposed by the manifest package-visibility query.
- Convert Android `ResolveInfo` data into Rust `LauncherApp` models.
- Start an app through an explicit Android Intent with `FLAG_ACTIVITY_NEW_TASK`.
- Implement Turkish-insensitive search and deterministic app paging in platform-independent Rust.
- Add tests for search, paging, sorting and favorite-cap behavior.

## Not yet ported

This milestone does not claim feature parity with the Compose branch. App icons use a text
monogram, favorites are not yet wired to persistent storage or the UI, and folders, drag/drop,
drawer mode, wallpaper/time cards, Roll motion, package-change callbacks and Quickstep
transitions remain future work.

## Migration order

1. Rasterize and cache Android adaptive icons without blocking the UI thread.
2. Add persistent Rust storage for favorites, dock order, desktop order and folders.
3. Add package-change invalidation and retained app snapshots.
4. Port folder creation/editing, desktop drag/drop and Standard/Drawer modes.
5. Rebuild clock/date cards and split Roll page motion in egui.
6. Add launch-origin feedback and validate Android HOME task behavior on HONOR 200.

Each step needs CI evidence and a fresh device smoke test before it is marked complete.
