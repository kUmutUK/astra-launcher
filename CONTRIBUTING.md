# Contributing to Astra Launcher

Astra's application UI, domain logic and Android framework bridge live in
Rust under native/src. The Android manifest, Gradle packaging project and
upstream AndroidX GameActivity AAR remain as platform scaffolding.

## Local checks

Run these commands with the pinned toolchain:

    cargo fmt --manifest-path native/Cargo.toml -- --check
    cargo test --manifest-path native/Cargo.toml
    python3 scripts/test-project-integrity.py
    ./gradlew :app:lintDebug :app:assembleDebug
    ./gradlew :app:assemblePreview

Use the pinned Rust toolchain, Android NDK, SDK, Gradle and JDK versions from
rust-toolchain.toml and docs/BUILD-TOOLCHAIN.md. Do not introduce unversioned
or dynamic dependency selectors.

## Architecture

- native/src/domain.rs: launcher state, settings, filtering, ordering,
  favorites, folders and page projection.
- native/src/platform/android.rs: LauncherApps, RoleManager, app launching,
  icon rasterization and preference migration through JNI.
- native/src/ui.rs: egui application surfaces and interactions.
- native/src/lib.rs: Android GameActivity entrypoint and eframe startup.

Keep Astra-owned Java limited to the single Activity subclass required by
AndroidX GameActivity. It may only extend GameActivity and load the Rust shared
library; do not put launcher state, UI, or application behavior in Java/Kotlin.
Prefer the Rust platform adapter for public Android APIs.

## Device validation

Do not claim MagicOS compatibility from a host Rust test or CI APK build.
Any HONOR 200 result must include exact commit, APK SHA-256, MagicOS build,
Android API level, date, reproduction steps, outcome and limitations. Keep
emulator, CI and physical-device evidence separate.

Use public Android APIs. Do not add QUERY_ALL_PACKAGES, root requirements,
accessibility-service privilege or other powerful permissions for convenience.
