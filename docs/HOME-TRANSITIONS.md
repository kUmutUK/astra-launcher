# HOME and Recents transition investigation

## Findings on HONOR 200 / MagicOS

The device log captured an OEM transition named `QuickstepLaunchHome` when
HONOR Home was selected. The same capture showed Shell's
`RemoteTransitionHandler` running that transition for the HOME task and the
closing app task.

This is different from an animation inside Astra's Compose tree. Astra's
`MainActivity` remains the same HOME task when returning (`onNewIntent` then
`onResume`, with the task ID retained). Scaling or fading Compose content
cannot replace a window-level transition already owned by WindowManager /
SystemUI Shell.

## AOSP Quickstep integration

AOSP Launcher3's `QuickstepTransitionManager` creates a
`RemoteTransition` for the app-to-HOME path, filters it to a HOME target plus
a closing standard app, and registers it through `SystemUiProxy`. The
implementation checks
`android.permission.CONTROL_REMOTE_APP_TRANSITION_ANIMATIONS` before
registering or unregistering the transition.

References:

- [AOSP Launcher3 QuickstepTransitionManager](https://android.googlesource.com/platform/packages/apps/Launcher3/+/0f00c35268/quickstep/src/com/android/launcher3/QuickstepTransitionManager.java)
- [AOSP framework permission declaration](https://android.googlesource.com/platform/frameworks/base/+/main/core/res/AndroidManifest.xml)

The framework declares this permission as hidden and explicitly says it is
not for third-party applications. Its current protection level is
`signature|privileged|recents`. A normal APK cannot obtain it through a
runtime permission prompt or by becoming the default HOME app.

## What this Astra update does

- Declares the permission as an optional hook for a future OEM/system-image
  build. The declaration does not grant it.
- Checks the actual permission state at runtime.
- Adds `remoteTransitionPermission=granted|denied` to debug
  `AstraLauncher HOME_TASK` lifecycle lines.
- Keeps app-icon launch animations separate from the system-owned
  Recents-to-HOME transition.

A normal installation is expected to log
`remoteTransitionPermission=denied`. This is diagnostic information, not a
successful animation fix.

## What a real system-level fix requires

The HOME transition needs a compatible Quickstep/Shell integration and the
platform to grant the privileged permission to the launcher package. Depending
on the OEM implementation, this requires firmware/vendor integration or a
system-image build that includes the launcher as an eligible privileged
component and exposes the required Shell transition interface.

The permission by itself is not enough: the launcher must also implement the
remote animation runner, transition filter, registration lifecycle, and the
SystemUI/Shell bridge. HONOR's implementation may differ from AOSP, so even a
privileged AOSP integration is not guaranteed to work unchanged on stock
MagicOS.

## 0.18.8-dev: home motion and the gesture-navigation contract

- AOSP Launcher3 also offers third-party homes a non-privileged contract: during
  a swipe to HOME the intent carries `gesture_nav_contract_v1`, and the launcher
  may reply with the closing app's icon position
  ([source](https://android.googlesource.com/platform/packages/apps/Launcher3/+/master/src/com/android/launcher3/GestureNavContract.java)).
  Astra now replies when a matching icon is visible. Whether MagicOS sends the
  contract is unverified.
- The home content recedes on pause and settles on resume. This replaces the
  earlier rule against launcher-owned motion; it must be checked on device for
  double scaling or jank. The scale never exceeds 1.
- The overview cards and their motion remain system-owned.

