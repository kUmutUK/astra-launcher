# Astra Launcher — Rust Native

**Branch:** `rust-native`  
**Base commit:** `3572557c166da58fe637015e929eb80b64f7fbeb`  
**Target:** HONOR 200 · Android 16 / API 36 · ARM64

This branch is an isolated native-Rust rewrite track. It does not change `main`.
Its application ID is `dev.kumutuk.astra.rust`, so it can be installed alongside the
Compose application built from `main`.

## Architecture

- **Application logic:** Rust.
- **UI and rendering:** Rust with egui/eframe and the Glow renderer.
- **Android entry point:** the OS-provided `android.app.NativeActivity`, connected to Rust with Winit and android-activity.
- **Android system calls:** JNI from Rust for listing launchable apps and starting the selected activity.
- **APK packaging:** Gradle packages the Rust `libastra.so` native library.
- **Project-owned Kotlin/Java source:** none in the Android app module.

egui/eframe is MIT OR Apache-2.0 licensed, so this choice is compatible with the repository's existing MIT license.

## First migration milestone

Implemented in this branch:

- Android HOME and DEFAULT intent filters, plus a regular launcher entry for initial setup.
- NativeActivity bootstrap without a project-owned Java/Kotlin Activity.
- Android PackageManager enumeration of MAIN/LAUNCHER activities through JNI.
- App launch through Android's normal Intent API.
- Turkish-insensitive app search.
- A responsive, paged four-column app grid.
- Rust unit tests for search normalization, deterministic ordering, page bounds and favorite-cap logic.

Not yet migrated from the Kotlin/Compose line:

- Adaptive app-icon rasterization and caching.
- Persistent favorites, pinned shortcuts and desktop ordering.
- Large folders, user folders and drag-and-drop.
- Standard/Drawer mode switching and drawer gestures.
- Clock/date cards and wallpaper integration.
- Split-Roll page motion, folder morphs and staggered spring animations.
- Package-change callbacks, launch-origin transitions and Quickstep integration.
- Full HONOR 200 / MagicOS runtime verification.

This is a native Rust foundation, not a feature-parity release. The original implementation remains available on `main`.

## Build

Requirements: JDK 17, Android SDK 36, Android NDK 27.2.12479018, Rust stable (1.95 or newer) and cargo-ndk 4.1.2.

Install the Android Rust targets and build:

```sh
rustup target add aarch64-linux-android x86_64-linux-android
cargo install cargo-ndk --locked --version 4.1.2
export ANDROID_HOME="$HOME/Android/Sdk"
export ANDROID_NDK_HOME="$ANDROID_HOME/ndk/27.2.12479018"
./scripts/build-rust-android.sh
```

Core checks:

```sh
cargo fmt --manifest-path rust/Cargo.toml -- --check
cargo test --manifest-path rust/Cargo.toml
```

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`

After installation, select **Astra Launcher** in Android Settings → Apps → Default apps → Home app. It is also exposed as a regular app entry for initial testing.

## Validation boundary

A successful CI build proves Rust compilation and APK packaging only. It does not prove smooth animation, icon correctness, OEM HOME-role behavior or runtime stability on the HONOR 200. Those require device testing and are not marked complete here.
