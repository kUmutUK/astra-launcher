# Astra validation record

## Source snapshot

- Version: 0.19.0-dev
- Application runtime: Rust 1.95.0 / egui 0.37.0
- Android host: AndroidX GameActivity 4.4.2
- Android compile/target SDK: 36
- NDK: 28.2.13676358
- Target device: HONOR 200 / MagicOS

## CI gates

A source revision is build-validated only when the exact commit passes:

1. `python3 scripts/test-project-integrity.py`
2. `cargo fmt --manifest-path native/Cargo.toml -- --check`
3. `cargo test --manifest-path native/Cargo.toml`
4. `gradle :app:lintDebug`
5. `gradle :app:assembleDebug`
6. `gradle :app:assemblePreview`

The Android Gradle build invokes the NDK cross-build for arm64-v8a,
armeabi-v7a, x86 and x86_64. The workflow uploads each APK with a SHA-256 file.

## HONOR 200 physical-device checklist

The following checks are required before the rewrite is marked device-validated:

- Install as an update and confirm the package signature/install path is valid.
- Select Astra using Android's system HOME-role prompt.
- Confirm Astra appears as the system Home surface rather than a transient app page.
- Open several installed applications and return Home using the system gesture/button.
- Open Recents, switch between apps and return to Home; record any MagicOS-specific
  task/Overview behavior separately from Astra's code.
- Check app labels, adaptive icons, Turkish search, app launch and return behavior.
- Check the soft keyboard, search filtering, focus dismissal and system-bar insets.
- Check Standard/Drawer mode, app pinning, folder membership, folder rename,
  favorite limit/reordering and persistence after process restart.
- Uninstall an app and refresh; the stale shortcut must be pruned without erasing
  unrelated saved items.
- Check system font scaling and portrait layout at the phone's normal display size.

## Evidence status

CI evidence and physical-device evidence are separate. Do not write a successful
HONOR 200 result here until the APK has actually been installed and each listed
interaction has been exercised on the device. Preserve the tested commit SHA,
APK SHA-256, MagicOS version, Android API level and test date with the result.

## Known platform boundary

A normal third-party launcher can request the public HOME role. It cannot
self-grant signature-protected Quickstep/Overview permissions. If MagicOS
continues to own the Recents transition, a complete stock-like Overview
integration may require an OEM ROM/system-signed component. A successful Rust
build does not prove privileged Recents integration.
