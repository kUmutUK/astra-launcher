# Astra Launcher — Rust application

Astra's application UI and application/domain logic are implemented in Rust.
The Android Activity/IME host is AndroidX GameActivity. A minimal Java
subclass at app/src/main/java/dev/kumutuk/astra/AstraGameActivity.java is
required as the concrete startup Activity and only loads the Rust library;
Android's manifest and Gradle project remain the standard packaging layer.

- `src/domain.rs`: app models, filtering, ordering, favorites, pages, folder
  names, launcher modes and persistent settings data.
- `src/platform/android.rs`: public Android services through JNI.
- `src/ui.rs`: Rust/egui launcher surfaces and interaction.
- `src/lib.rs`: Android entrypoint and eframe startup.

## Host tests

```bash
cargo fmt --manifest-path native/Cargo.toml -- --check
cargo test --manifest-path native/Cargo.toml
```

## Android build

Install the pinned Rust targets and Android NDK, then run the root Gradle build.
Gradle invokes `scripts/build-rust-android.sh` and packages the four generated
`libastra_launcher.so` ABI variants. Do not commit `native/target` or
generated APKs.

The Kotlin/Compose launcher implementation has been removed from
`app/src/main/java`. The external GameActivity AAR is still present because
Android requires an Activity entry point and its native input bridge.
