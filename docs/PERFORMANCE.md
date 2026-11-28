# Astra Rust launcher performance

## Current rendering path

Astra's app UI is now authored in Rust and rendered by egui/eframe with the
Glow backend. AndroidX GameActivity is used for Android Activity lifecycle and
text input. Rust calls Android services through the JNI bridge.

This is a language and architecture migration, not an asserted speedup.
Rendering cost depends on UI composition, OpenGL driver behavior, icon upload,
input latency and the device's frame scheduler. No frame-rate improvement is
claimed until measurements are made on the HONOR 200.

## Device capture

Use the preview APK for ordinary smoothness checks. To inspect the platform:

```bash
adb logcat -c
adb logcat -v time -s AstraLauncher:V
```

Repeat the same sequence on each build:

1. Leave the HOME screen idle.
2. Swipe between desktop pages and open/close the app drawer.
3. Type Turkish and Latin search queries with the software keyboard.
4. Open applications from the desktop, drawer, folders and dock.
5. Return from applications, switch through Recents and repeat.
6. Add/remove favorites, reorder dock items and open both large folders.

For frame timing, capture an Android Studio System Trace or Perfetto trace.
Compare UI-thread work, RenderThread/GPU completion, SurfaceFlinger and missed
frame deadlines. Record display refresh mode, battery/thermal state, wallpaper,
APK SHA-256 and source commit so comparisons are repeatable.

## Decision gate

- If Rust-side app/domain processing is expensive, profile it before changing
  data structures or adding background work.
- If UI composition is expensive, reduce widget churn and avoid rebuilding icon
  textures on every frame.
- If GPU/RenderThread is the bottleneck, reducing Rust CPU work will not resolve
  it; inspect texture uploads, overdraw and GL rendering first.
- Avoid JNI calls inside frame rendering. Android service calls should remain
  discrete and outside the per-frame paint path.

## Release boundary

CI can verify native compilation, lint, tests and APK packaging. Only the
physical-device trace and a repeated comparison can support performance claims.
