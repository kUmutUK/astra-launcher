# Astra Launcher — Rust Native

**Branch:** `rust-native`  
**Base commit:** `3572557c166da58fe637015e929eb80b64f7fbeb`  
**Target:** HONOR 200 · Android 16 / API 36 · ARM64

This is an independent native-Rust rewrite track. It does not change `main`. Its package ID is
`dev.kumutuk.astra.rust`, so the Rust build can be installed next to the existing Compose app.

## Architecture

- Application logic, layout, animation state, search, folders and persistence: Rust.
- UI and rendering: Rust with egui/eframe and the Glow renderer.
- Android entry point: OS-provided `android.app.NativeActivity`, connected with Winit/android-activity.
- Android system integration: JNI from Rust for PackageManager, adaptive icons, wallpaper, HOME role and app launch.
- APK packaging: Gradle packages the Rust `libastra.so` native library.
- No project-owned Kotlin, Java or Kotlin-DSL files remain. Android's manifest/resources and Groovy Gradle files are packaging/platform declarations; launcher behavior is implemented in Rust.

## Ported features

- Standard and Drawer home modes.
- Android MAIN/LAUNCHER activity discovery and native adaptive app icons.
- Turkish-insensitive search across app labels and package names.
- Persistent five-slot favorites dock with slot ordering/removal.
- Persistent Drawer-mode desktop pinning (48 shortcut limit).
- Two large folders with nine app slots each and editable names.
- User-created folders, app-to-folder drops, folder-to-folder membership updates, dissolve-on-small-folder behavior, rename and removal.
- Desktop drag reorder and drop-to-create folder.
- Clock/date cards with Turkish greeting and local date/time.
- Current Android wallpaper as the desktop backdrop.
- Swipe-up drawer open and swipe-down close, searchable app grid and first-result launch.
- Desktop page-capacity rules and page indicator, an icon split-fold page-turn effect, drawer spring motion, staggered drawer entrances and press feedback.
- App launch transitions anchored to the clicked icon bounds.
- Android HOME-role consent prompt.

Settings are JSON in Android's private app files directory. No network access, account, root or firmware modification is required.

## Build

Requirements: JDK 17, Android SDK 36, Android NDK 27.2.12479018, Rust stable and cargo-ndk 4.1.2.

```sh
rustup target add aarch64-linux-android x86_64-linux-android
cargo install cargo-ndk --locked --version 4.1.2
export ANDROID_HOME="$HOME/Android/Sdk"
export ANDROID_NDK_HOME="$ANDROID_HOME/ndk/27.2.12479018"
./scripts/build-rust-android.sh
```

Core checks:

```sh
cargo fmt --manifest-path rust/Cargo.toml
cargo test --manifest-path rust/Cargo.toml
```

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`

Install it alongside the Compose version and choose Astra from Android Settings → Apps → Default apps → Home app, or use the in-app HOME-role prompt.

## Validation boundary

The CI build validates host-side Rust tests, Android ARM64/x86_64 native library compilation, Android Lint and APK packaging. It does not prove smooth runtime behavior, correct touch bounds, OEM wallpaper access or HOME task lifecycle on the HONOR 200. Those require a fresh device smoke test and must remain marked pending until it is actually performed.

## Known migration boundaries

Quickstep's privileged gesture-navigation callback is not yet ported; ordinary app-launch icon-origin scale-up is implemented. Android package changes are refreshed on a periodic foreground rescan rather than a Kotlin BroadcastReceiver. The current page-turn effect splits icon artwork; it is not yet a pixel-identical reproduction of the Compose 72-degree 3D page Roll, and the home-folder panel does not yet reproduce the original tile-to-panel morph. Touch bounds, wallpaper behavior and OEM animation timing still need HONOR 200 validation.
