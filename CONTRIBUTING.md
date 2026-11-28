# Contributing

Keep changes small, testable and explicit about their validation scope. Do not claim MagicOS device compatibility from a desktop build or emulator-only test.

## Local checks

```bash
python3 scripts/test-project-integrity.py
./gradlew :app:lintDebug :app:testDebugUnitTest :app:assembleDebug
```

Use the pinned Gradle Wrapper and JDK/Android SDK versions documented in the README. Never replace fixed dependency versions with `+`, `latest.release`, or unpinned dynamic selectors.

## Device validation record

For any HONOR 200 / MagicOS result, include the exact source commit, APK SHA-256, MagicOS build, Android API level, test date, steps, outcome and known limitations. Separate emulator, CI and physical-device results. Never mark a device test complete without an actual run.

## Scope

Prefer public Android APIs. Avoid `QUERY_ALL_PACKAGES`; use `LauncherApps` and narrowly scoped package visibility. Do not request root, accessibility-service access, notification access or other powerful permissions unless a feature has a justified, documented need and a clear user-controlled opt-in.
