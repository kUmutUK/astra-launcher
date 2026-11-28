# Build toolchain pins

Snapshot checked: 2026-11-29. Versions are explicit; do not replace them with dynamic selectors.

| Tool | Version | Reason / compatibility note |
|---|---:|---|
| Android Gradle Plugin | 9.5.1 | Stable patch release in the AGP 9.5 line; supports up to API 37 and requires Gradle 9.6.0 or newer. |
| Gradle | 9.9.2 | Official Gradle 9.9.2 binary distribution; SHA-256 is pinned in wrapper properties. |
| Kotlin | AGP built-in Kotlin + Compose compiler plugin 2.4.21 | Use the Compose compiler plugin matching the Kotlin toolchain; do not also apply `org.jetbrains.kotlin.android` with AGP built-in Kotlin. |
| Compose BOM | 2026.04.01 | Compose 1.11 stable line, selected to keep compileSdk 36; Compose 1.12+ moves to API 37. |
| Activity Compose | 1.13.0 | Android Activity integration. |
| Android SDK | 36 | Android 16 target for the HONOR 200 / MagicOS 10. |
| Build Tools | 36.0.0 | AGP 9.5 default Build Tools version. |
| Android NDK | 28.2.13676358 | Pinned LLVM toolchain used to compile the Rust JNI library for Android ABIs. |
| Rust | 1.90.0 | Pinned compiler and rustfmt version for the native launcher core. |
| JDK | 17 | AGP 9.5 minimum/default JDK. |

## Rust / Android native core

`native/` is a Rust library crate built as both `cdylib` and `rlib`. The
`NativeCore` Kotlin object is its JNI boundary. Gradle runs
`scripts/build-rust-android.sh` before Android pre-build and packages
`libastra_core.so` for arm64-v8a, armeabi-v7a, x86, and x86_64.

The app currently keeps Android framework integration and Jetpack Compose in
Kotlin. Rust owns deterministic data rules and search normalization; it is not
called from the per-frame page animation path. The JNI library is compiled
locally from source and is not checked into Git.

On Linux x86_64, install the pinned NDK through Android SDK Manager and build
with the normal Gradle commands. The build helper discovers
`ANDROID_NDK_HOME`, `ANDROID_NDK_ROOT`, or the newest installed NDK below
`ANDROID_HOME/ndk`.

Run the native regression suite:

```bash
cargo fmt --all -- --check
cargo test --manifest-path native/Cargo.toml
```

Primary references:

- [AGP 9.5.0 release notes](https://developer.android.com/build/releases/agp-9-5-0-release-notes)
- [AGP compatibility table](https://developer.android.com/build/releases/about-agp)
- [Compose compiler setup and current BOM](https://developer.android.com/develop/ui/compose/setup-compose-dependencies-and-compiler)
- [Kotlin releases](https://kotlinlang.org/docs/releases.html)
- [Gradle 9.9.2 release notes](https://docs.gradle.org/9.9.2/release-notes.html)
- [Official Gradle release checksums](https://gradle.org/release-checksums/)
- [Rust Android target support](https://doc.rust-lang.org/rustc/platform-support/android.html)

AGP 9.x provides built-in Kotlin support, so the separate
`org.jetbrains.kotlin.android` plugin is intentionally omitted. AGP 9.5.x
requires Gradle 9.6.0 or newer, uses Android SDK Build Tools 36.0.0 by default,
and requires JDK 17. The project pins Gradle 9.9.2, which satisfies that Gradle
minimum. The Compose compiler Gradle plugin is pinned to Kotlin 2.4.21.
The official Gradle binary distribution SHA-256 is
`971fcd7150ca4ba04852c0b2ca0d2d0ab9468e14b03473eab19528809914c76b`.
