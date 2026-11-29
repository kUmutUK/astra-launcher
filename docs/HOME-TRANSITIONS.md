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

## What the 0.20.0-dev Astra update does

- Declares the permission as an optional hook for a future OEM/system-image
  build. The declaration does not grant it.
- Checks the actual permission state at runtime.
- Adds `remoteTransitionPermission=granted|denied` to debug
  `AstraLauncher HOME_TASK` lifecycle lines.
- Uses Android Scale-Up for measured icon launches, starting from the actual tile
  bounds; use explicit window enter/exit fade resources for launches without an
  icon origin. This uses a different platform path from Clip Reveal.
- Animates the visible HOME Compose layer with scale and opacity when the
  launcher is covered and when it resumes. This is a launcher-owned return
  effect, not a replacement for the system's app-window close animation.
- Keeps the system-owned Recents-to-HOME window transition separate.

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


## 0.20.0-dev: explicit app launch and HOME return motion

- App launches from a measured tile use `ActivityOptions.makeScaleUpAnimation`
  with that tile's local coordinates. A launch without an icon origin uses
  `ActivityOptions.makeCustomAnimation` with explicit fade window resources.
- When Astra resumes, its HOME content animates from a reduced scale/opacity
  to rest. This is the part a regular launcher can own without privileged
  Shell integration.
- The user-created folder surface no longer lives in a separate Android
  Dialog window. It measures the desktop tile and morphs a same-window overlay
  from that tile to the expanded panel; Back, outside tap and the close icon
  reverse the same transform.
- The Android application being closed still owns its own exit/predictive-back
  transition. The normal third-party HOME role cannot replace that window
  transition on stock firmware. The system's gesture-navigation icon-position
  contract may add a native return-to-icon effect when the OEM sends it.

