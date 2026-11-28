# Validation and evidence boundary

## Current source snapshot

- Version: 0.5.0-dev (versionCode 6)
- Target device: HONOR 200
- Target platform: MagicOS / Android 16 (API 36)
- Minimum supported API: 29
- Architecture: native Android HOME launcher with a dedicated home desktop, searchable app drawer, forty-eight home-shortcut slots across swipeable pages and independent five-item favorites dock
- Source-integrity checks for this revision: pending CI
- Android Lint for this exact source revision: pending CI
- JVM unit tests for this exact source revision: pending CI
- Debug APK build and SHA-256 for this exact source revision: pending CI
- HONOR 200 runtime verification: pending

## Previous evidence (0.3.x)

The owner reported a successful 0.2.0-dev build. The 0.1.0-dev APK was owner-reported to pass five basic HONOR 200 smoke tests. Exact APK/source hashes and a complete device build transcript were not retained. Neither result verifies the 0.5.0-dev launcher architecture.

The previous 0.3.1-dev source record explicitly marked its exact APK build and HONOR 200 dock/card checks as pending.

## Required checks for 0.5.0-dev

1. Run python3 scripts/test-project-integrity.py.
2. Run :app:lintDebug and :app:testDebugUnitTest, including HomePagesTest, PinnedAppsTest, FavoritesTest, AppSearchTest and HomeGreetingTest.
3. Run :app:assembleDebug and record the APK SHA-256.
4. Install as an update with adb install -r ...; select Astra through Android's HOME role prompt; verify the request is shown on first launch and Astra is listed as the default Home app.
5. Verify that Home returns to Astra, Back at the home root does not finish Astra, Back from the app drawer returns to the home desktop, the system Home gesture switches from another app to Astra, and relaunching Astra via a HOME intent restores the desktop without exposing Astra as a normal Recents app.
6. Verify drawer search, app launch, forty-eight-shortcut limit, multi-page swiping, pin/unpin persistence, five-item dock limit, dock launch, empty dock slots, package removal/reinstall and refresh behavior.
7. Check portrait/landscape, keyboard/IME insets, default and enlarged system font scales, status/navigation bar contrast and process/device restart.
8. Record exact source SHA, APK SHA-256, full MagicOS build string, Android API, date, tested steps and pass/fail results. Do not infer device compatibility from compileSdk, CI or a previous APK.

Until these checks are recorded, the 0.5.0-dev revision is source-authored but not device-validated.
