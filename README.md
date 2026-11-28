# Astra Launcher

**Current source snapshot: 0.3.1-dev**  
Target device: HONOR 200 · Target platform: MagicOS 10 / Android 16 (API 36)

Astra is an independent Android home-screen launcher inspired by HarmonyOS card-based layouts. It remains a standard Android `ROLE_HOME` app; it does not modify firmware, require root, or replace the stock HONOR launcher.

## 0.3.1-dev

- HarmonyOS-inspired live clock, Turkish date and greeting.
- Rounded date and app-count summary cards with a content-responsive 116dp minimum height to prevent clipped detail rows.
- Persistent five-app favorites dock; long-press an app to pin/unpin, tap a dock item to launch.
- Favorites stored in app-private SharedPreferences.
- Android version: `versionCode 4`, `versionName 0.3.1-dev`.

## Toolchain

AGP 9.5.1 · Gradle 9.9.2 · Kotlin/Compose compiler 2.4.21 · Compose BOM 2026.04.01 · Activity Compose 1.13.0 · API 36 · Build Tools 36.0.0 · JDK 17.

## Validation

The source snapshot's internal SHA-256 manifest and source-integrity script passed at packaging time. Previous 0.1.0-dev device checks were owner-reported; 0.3.1-dev still requires a fresh Android build and HONOR 200 verification. See `docs/VALIDATION.md` in the source tree for the evidence boundary.

The complete 0.3.1-dev source tree is being imported as the next repository update.
