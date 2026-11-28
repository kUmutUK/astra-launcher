# Validation and evidence boundary

## Current source snapshot

- Version: `0.3.1-dev`
- Target device: HONOR 200
- Target system: MagicOS 10 / Android 16 (API 36)
- Minimum supported API: 29
- Source implementation: HarmonyOS-inspired card-led home screen, content-responsive summary cards and persistent five-item favorites dock
- Source-integrity regression script for this revision: **run locally in the packaging environment and passed**
- APK build for this exact source revision: **not run**
- Android emulator test for this exact source revision: **not run**
- HONOR 200 test for the 0.3.1-dev card-sizing hotfix and favorites dock: **pending**
- Owner-reported 0.2.0-dev build success: the owner confirmed the Android build completed, but no APK/source hash or build transcript is retained here.

## Prior device baseline (0.1.0-dev, owner-reported)

The owner reported that the earlier 0.1.0-dev APK:

1. Was selected as the default Home app.
2. Returned to the Astra home screen successfully.
3. Listed installed launchable apps correctly.
4. Searched for and launched an app successfully.
5. Remained the default launcher after a device restart.

All five checks were reported as passing. The exact source SHA, APK SHA-256, full MagicOS build string, and Android API for that APK were not retained. Therefore this is a useful owner-reported baseline, not independently reproducible evidence and not validation of the later 0.2.0-dev visual screen, 0.3.0-dev favorites dock or 0.3.1-dev card-sizing hotfix.

## Required checks for 0.3.1-dev

1. Run `python3 scripts/test-project-integrity.py`.
2. Run Android Lint and JVM unit tests, including `HomeGreetingTest` and `FavoritesTest`.
3. Assemble the debug APK and record its SHA-256.
4. Install the APK as an update (`adb install -r ...`) and verify the app remains selectable as the Home app.
5. On the HONOR 200, verify that both summary-card detail rows remain visible without clipping at the default font scale; also check larger system font scaling, clock/date rendering, search keyboard/insets, icon grid scrolling, favorite pin/unpin, five-item limit, dock app launching, persistence after app/device restart, Home return, and app removal/reinstall behavior.
6. Check portrait/landscape and system light/dark appearance; document known limits.

For a new device test, append the exact source SHA, APK SHA-256, MagicOS full build string, Android API, date, test steps and pass/fail result. Do not infer device compatibility from `compileSdk`, CI, or a previous APK.
