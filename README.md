# Astra Launcher

**Current source snapshot: 0.19.0-dev**  
Target device: HONOR 200 · Target platform: MagicOS / Android 15+ (API 29+)

Astra is a native Android HOME-role launcher whose user interface, domain
logic and Android platform bridge are written in Rust using egui/eframe. A
minimal Java Activity subclass is retained solely because AndroidX GameActivity
requires a concrete startup Activity; it only extends GameActivity and loads
the Rust shared library. It contains no launcher UI or application logic.
AndroidX GameActivity remains the lifecycle, keyboard and text-input host.

## 0.19.0-dev — Rust application rewrite

- Replace the Kotlin/Jetpack Compose application layer with one Rust
  `cdylib` built for arm64-v8a, armeabi-v7a, x86 and x86_64.
- Render the launcher in Rust using egui/eframe.
- Move HOME role requests, app discovery, icon rasterization, app launching,
  persisted settings and Android system-service calls behind a Rust JNI
  platform adapter.
- Use one minimal Java GameActivity subclass as the required Android startup
  bridge; all Astra UI, launcher behavior and platform logic stay in Rust.
- Preserve the existing SharedPreferences keys for favorites, shortcuts,
  launcher mode, large-folder contents and folder names.
- Keep all work on the separate `feat/rust-core-port` branch until CI and
  HONOR 200 validation succeed.

## Features

- Android HOME role request and a reusable single-task HOME Activity.
- Standard desktop mode and a pinned-shortcut desktop with a searchable app
  drawer.
- Turkish-insensitive app search and Turkish alphabetical app sorting.
- Five-item favorites dock with one-position reordering.
- Up to two named large folders, with nine app shortcuts each.
- A compact first desktop page and subsequent pages of up to sixteen apps.
- Android application labels and icons loaded through LauncherApps.
- App and folder preferences kept compatible with the previous Astra storage
  keys.
- Icon-origin clip-reveal launch animation when Android exposes the expected
  window geometry.

## Build

Required tools are pinned in `rust-toolchain.toml`,
`gradle/libs.versions.toml` and `docs/BUILD-TOOLCHAIN.md`.

Install Rust 1.95.0 with rustfmt and the four Android targets, JDK 17, Android
SDK Platform 36, Build Tools 36.0.0 and NDK 28.2.13676358. Then run:

```bash
cargo fmt --manifest-path native/Cargo.toml -- --check
cargo test --manifest-path native/Cargo.toml
python3 scripts/test-project-integrity.py
./gradlew :app:lintDebug :app:assembleDebug
./gradlew :app:assemblePreview
```

Gradle runs `scripts/build-rust-android.sh` before the Android app build and
packages `libastra_launcher.so` for all four standard Android ABIs. The Rust
target directory and generated native libraries are build outputs; do not
commit them.

## Install and select HOME

After CI has produced a verified debug APK:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -a android.intent.action.MAIN -c android.intent.category.HOME
```

Select Astra in Android's system HOME-role prompt. The stock HONOR launcher is
not removed and can be selected again in Android settings.

## Platform boundary

Astra uses public Android APIs through Rust JNI: LauncherApps,
RoleManager, SharedPreferences, ActivityOptions and Android's current-user
UserHandle. Android's declarative manifest, a minimal Java Activity subclass
and the upstream GameActivity AAR remain as the required platform host. The
Java class only extends GameActivity and loads the Rust library.
That does not make the Astra launcher UI or business logic Kotlin-based.

This is a third-party launcher, not a privileged system package. It cannot
self-grant Android's signature-protected Quickstep/Overview permissions.
Full OEM Recents integration may require a ROM/system-signed build; the Rust
rewrite does not claim to bypass that Android security boundary.

## Validation boundary

CI can prove source integrity, Rust unit tests, Android lint, native cross-build
and APK packaging. It cannot prove that MagicOS treats Astra's HOME and
Recents transitions identically to the stock HONOR launcher. Do not describe
the build as physically tested until the HONOR 200 smoke test in
`docs/VALIDATION.md` has been completed and recorded with the APK SHA-256.
