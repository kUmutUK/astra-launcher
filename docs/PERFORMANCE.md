# Astra animation control and frame pacing

## Current device target

- Device: Xiaomi Mi 11 Lite
- ROM: ColorOS-based Android 13 (API 33)
- Root: user-authorized `su` access
- App version: 0.21.0-dev

The exact Mi 11 Lite variant and ColorOS port build should be recorded with device test results. The three Android global animation-scale settings are platform APIs and are not tied to the phone's GPU variant.

## Root-controlled system animation scales

Astra exposes three independently adjustable, root-gated system values:

- `window_animation_scale`: normal window animation speed.
- `transition_animation_scale`: activity/window transition speed.
- `animator_duration_scale`: duration multiplier for Animator-based animations.

Values range from 0x to 10x. 0x disables that category; 1x is the normal default. All three affect the entire operating system, not just Astra. Use the 1x preset to return to Android's normal speed. The controller reads values before editing, validates each number, writes only the fixed allowlisted keys, and reads them back to verify that the ROM accepted the changes.

No root command runs during launcher startup, HOME handling or app launch. The panel is shown only after the user explicitly verifies root access. It does not accept arbitrary commands or system-property edits. If ColorOS ignores or rewrites a setting, Astra reports the values actually read back instead of claiming success.

## HONOR 200 historical test records

Older 0.18.x–0.20.0-dev notes about MagicOS and the 72° page Roll describe previous development targets. They are not current device verification for the Mi 11 Lite.

## Capture on the Mi 11 Lite

Use the debug APK to collect frame diagnostics:

```bash
adb logcat -c
adb logcat -v time -s AstraJank:W
```

Test each of these separately:

1. Read existing values without changing them.
2. Apply 1x to all three settings and compare normal app open/close behavior.
3. Apply 0.5x to all three settings and verify that transitions become faster without being disabled.
4. Apply 0x to all three settings, verify that system transitions are disabled, then restore 1x.
5. Set different values on each slider and confirm that all three are independently persisted and read back.
6. Open Recents, return HOME and confirm Astra's grid does not replay a synthetic grow/fade transform.
7. Restart the phone and re-read the values to determine whether this ROM preserves the global values across reboot.

Use the 1x preset to restore the normal Android animation speed. Do not claim ROM-wide effects are device-verified until these checks have been run on the installed ColorOS build.

## Release boundary

CI proves source integrity, lint, unit tests and APK assembly. It cannot prove that a vendor ROM applies the documented global animation settings identically to AOSP. Record the exact model variant, ColorOS build fingerprint, Android API, source SHA, APK SHA-256 and pass/fail results for device validation.
