# Astra Rust core

This crate owns deterministic launcher rules that do not need Android framework
objects: Turkish-insensitive app search, shortcut ordering and limits, desktop
mode projection, time-of-day greeting selection, and large-folder name
normalization.

The Kotlin NativeCore object is the narrow JNI boundary. Android-specific work
remains in Kotlin:

- HOME Activity, LauncherApps, PackageManager, and Context access
- Compose UI, page transitions, icon drawing, accessibility, and touch input
- SharedPreferences reads/writes and lifecycle/task integration

JNI is used for discrete actions only. Do not call Rust once per Compose frame
or move the existing Compose Roll renderer into a native library without
device traces showing that the renderer is the bottleneck.

Run the pure Rust regression suite with:

```bash
cargo test --manifest-path native/Cargo.toml
cargo fmt --manifest-path native/Cargo.toml -- --check
```

Android builds compile libastra_core.so for all four standard Android ABIs
using the installed NDK. The Gradle task places the libraries in its generated
jniLibs directory; no compiled native artifacts are committed.
