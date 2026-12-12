# Astra frame-pacing investigation

## Current motion model

Astra now uses a standard flat horizontal Compose pager. The previous 72° edge-pivoted Roll and per-surface vertical split painter have been removed because they introduced nonstandard geometry, extra drawing work and visual artifacts. App-window open/close transitions are delegated to Android/MagicOS; HOME re-entry no longer applies a second launcher-wide transform.

Keep the main gesture path simple: normal pager gesture handling and settling, no per-frame perspective transforms, no repeated split drawing and no JNI/Rust hop from a Compose frame. The small press response and simple drawer fades are not part of the pager hot path.

## Capture on the HONOR 200

Install the 0.20.0-dev **debug APK** for frame logs, then run:

```bash
adb logcat -c
adb logcat -v time -s AstraJank:W
```

While the log is open, perform the same repeatable sequence:

1. Leave the launcher idle for a few seconds.
2. Swipe between home pages slowly several times.
3. Flick quickly, reverse direction mid-swipe, and repeat at both page edges.
4. Open and close the app drawer a few times.
5. Launch an app and return with Back.
6. Open Recents and return to HOME several times.
7. Leave the launcher idle again.

Stop the log capture with Ctrl+C and share the `AstraJank` lines. The log includes frame duration and the tagged interaction state (`home_swipe`, `drawer`, or `idle`). JankStats is enabled only in debug builds; healthy frames are not logged. Use the release-optimised, debug-signed **preview APK** for smoothness comparisons; it omits debug-only frame logging.

For deeper diagnosis, record an Android Studio **System Trace** while repeating the same sequence. Inspect the Display/Janky frames track and compare the main thread, RenderThread, and GPU completion.

## Root boundary

Root access is not required to obtain normal launcher motion. Do not change global animation scale values or patch system packages to compensate for launcher-side transforms. Such changes affect the whole device and can make MagicOS transitions less predictable. Keep root access separate from the normal UI.

## Release boundary

CI can prove compilation, lint, unit tests, and artifact integrity. It cannot prove smoothness on the HONOR 200. Do not claim that frame pacing or normal system transitions have been device-verified until the same test sequence has been run on the phone.
