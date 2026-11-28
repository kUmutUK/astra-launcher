# Build toolchain pins

Snapshot checked: 2026-11-29. Keep versions explicit; do not use dynamic
selectors.

| Tool | Version | Purpose |
|---|---:|---|
| Rust | 1.95.0 | Astra application runtime and native library |
| Rust targets | aarch64-linux-android, armv7-linux-androideabi, i686-linux-android, x86_64-linux-android | Android ABI support |
| egui / eframe | 0.37.0 | Full Rust launcher UI and OpenGL runtime |
| winit | 0.30.13 | GameActivity window and input integration |
| jni | 0.22.4 | Rust-to-Android framework calls |
| AndroidX GameActivity | 4.4.2 | Upstream Android Activity/IME host |
| Android Gradle Plugin | 9.5.1 | Android package and resource build |
| Gradle | 9.9.2 | Pinned Gradle runtime |
| Android SDK | 36 | Compile/target platform |
| Build Tools | 36.0.0 | APK packaging tools |
| Android NDK | 28.2.13676358 | Rust cross-linkers and Android native build |
| JDK | 17 | AGP runtime |

## Application architecture

Astra-owned application code lives under `native/src`:

- `domain.rs`: settings, search, app ordering, desktop modes, favorites,
  folders, page splitting and greeting rules.
- `platform/android.rs`: LauncherApps discovery, icon rasterization,
  RoleManager HOME selection, ActivityOptions app launch and SharedPreferences.
- `ui.rs`: Rust/egui desktop, app drawer, app tiles, dock, folders and settings.
- `lib.rs`: Android GameActivity entrypoint and eframe initialization.

AndroidX GameActivity is a prebuilt upstream AAR. It provides the Java Activity
host and text-input bridge required by Android; Astra does not ship its own
Kotlin/Java Activity implementation. The manifest and Gradle files are
declarative Android packaging metadata, not a second application layer.

## Build behavior

`scripts/build-rust-android.sh` uses the installed NDK LLVM toolchain to build
`libastra_launcher.so` for all four ABIs. The Gradle `preBuild` task packages
those shared libraries from its generated jniLibs directory.

The host `cargo test` run validates the portable Rust domain module. The
Android Gradle build compiles the Android-only UI and JNI modules for the
target ABIs. CI must pass both paths before an APK is called build-validated.

## References

- [egui / eframe 0.37.0](https://docs.rs/eframe/0.37.0/eframe/)
- [AndroidApp and Java main-thread JNI bridge](https://docs.rs/android-activity/latest/android_activity/struct.AndroidApp.html)
- [jni 0.22 migration guide](https://github.com/jni-rs/jni-rs/blob/master/crates/jni/docs/0.22-MIGRATION.md)
- [AndroidX Games / GameActivity release notes](https://developer.android.com/jetpack/androidx/releases/games)
- [Rust Android target support](https://doc.rust-lang.org/rustc/platform-support/android.html)
