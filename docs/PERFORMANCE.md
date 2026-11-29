# Astra frame-pacing investigation

## Scope

This stage keeps the working Compose Roll transition and its left/right split unchanged. It adds debug-only frame diagnostics so performance decisions can be based on the HONOR 200 rather than guesses.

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
5. Launch an app from the desktop, return with Back, and repeat using gesture navigation and three-button navigation.
6. Create a folder, open it from its home tile, close it with Back/outside tap, launch an app from inside it, and return.
7. Long-press and drag a desktop icon, reorder two icons, create a folder, then open and close that folder repeatedly.
8. Leave the launcher idle again.

Stop the log capture with Ctrl+C and share the `AstraJank` lines. The log includes frame duration and the tagged interaction state (`home_roll`, `home_drag`, `drawer`, or `idle`). JankStats is enabled only in debug builds, and healthy frames are not logged. Use the release-optimised, debug-signed **preview APK** for smoothness comparisons; it omits debug-only frame logging.

For deeper diagnosis, record an Android Studio **System Trace** while repeating the same sequence. Inspect the Display/Janky frames track and compare the main thread, RenderThread, and GPU completion. This tells us whether missed frames are dominated by app CPU work or rendering/GPU work.

## Rust decision gate

A Rust library is not automatically a faster Android UI. The current transition is driven by Compose state and graphics layers. Calling Rust through JNI for every animation frame would add a Kotlin/native boundary to the hot path and is not the first optimization to try.

The implementation path depends on the trace:

- **App/main-thread CPU bound:** first reduce expensive Compose work and allocations. Rust is only worth prototyping for a measured, app-owned CPU-heavy calculation that can run off the UI thread in batches.
- **RenderThread/GPU bound:** a Rust helper that only calculates progress will not fix the bottleneck. The meaningful Rust experiment would be a separate native GPU renderer (for example, a single-pass GLES/Vulkan renderer) that batches the split surfaces and accepts gesture progress without per-item JNI calls.
- **Neither is consistently bound:** keep the current Compose renderer and focus on input/gesture tuning and frame pacing.

Any native-renderer prototype must live on a separate branch and be compared against the Compose implementation on the same HONOR 200 build, refresh-rate setting, gesture sequence, and wallpaper. It must preserve icon launch, folders, widgets, the dock, accessibility semantics, and the existing launcher/back behavior before it can replace the Compose path.

## Release boundary

CI can prove compilation, lint, unit tests, and artifact integrity. It cannot prove smoothness on the HONOR 200. Do not mark the Rust renderer or a frame-rate improvement as complete until the device trace and side-by-side test demonstrate it.
