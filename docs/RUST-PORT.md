# Rust-native migration

## Architecture boundary

The `rust-native` branch is based on the unchanged main commit
`3572557c166da58fe637015e929eb80b64f7fbeb`.

The app module contains no project-owned Kotlin or Java source. Android provides
`NativeActivity`; Rust code runs through `android-activity` / Winit and draws with egui/eframe.
JNI is used only where the platform API is required: app discovery, adaptive icon rasterization,
wallpaper access, Android's HOME role and starting app activities.

## Ported functionality

- Standard and Drawer modes, desktop pages and widget-page budgets.
- Turkish-normalized app label/package search.
- Native app icons from `ResolveInfo.loadIcon` / `AdaptiveIconDrawable`.
- Persistent favorites, pinned apps, large folders and user folders.
- Reordering, drop-to-folder, drop-to-create, rename, remove and folder-dissolve rules.
- Five-slot dock, searchable drawer and empty states.
- Turkish clock/date/greeting cards and Android wallpaper.
- Swipe drawer controls, page indicator, split Roll fold and spring-like UI transitions.
- App launch with ActivityOptions scale-up anchored to icon bounds.
- HOME-role consent through Android RoleManager.

State uses a versioned JSON file in the app's private files directory. The existing Compose
application can remain installed because this branch uses `dev.kumutuk.astra.rust`.

## Verification still required

GitHub Actions is responsible for Rust formatting/tests, native ARM64 and x86_64 compilation,
Android lint and APK assembly. Only a real HONOR 200 smoke test can verify touch gestures,
folder interactions, home-role selection, wallpaper behavior, icon correctness, launch/return
motion and long-duration process stability.

## Explicit platform-specific omission

AOSP Quickstep's privileged gesture-navigation remote callback is not included. That API is
system/OEM-sensitive and not generally available to a third-party app. Ordinary launches still
use icon-origin ActivityOptions scale-up.
