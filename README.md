# BarFree

Xposed/Vector module that lets Chromium-based Android browsers hide their toolbar on scroll while an accessibility service is enabled.

## Problem

Chromium keeps the browser controls pinned when any enabled accessibility service declares the `canPerformGestures` capability (`AccessibilityServiceInfo.CAPABILITY_CAN_PERFORM_GESTURES`, bit 32). Automation and key-mapping apps (Key Mapper, Tasker/AutoInput, KDE Connect, AnyDesk, Sleep as Android and others) commonly declare it, so the toolbar never hides. Samsung Internet and Firefox do not apply this check.

## How it works

In the browser process only, BarFree clears bit 32 from the `mCapabilities` field of the `AccessibilityServiceInfo` objects returned by `AccessibilityManager.getEnabledAccessibilityServiceList()` and `getInstalledAccessibilityServiceList()`. These are per-call copies in the app's process, so the system and the services are unaffected. Editing the field is used instead of hooking `getCapabilities()` because that trivial getter can be inlined by ART into compiled browser code, which bypasses the hook.

Side effect: in the scoped browsers, a service is no longer treated as gesture-capable. A real screen reader (TalkBack) is unaffected through touch exploration, which is a separate check, but verify this if you rely on one.

## Requirements

An Xposed-compatible framework (developed and tested with [Vector](https://github.com/JingMatrix/Vector) on Android 15, LineageOS 22.2). Root is required by the framework, not by the module.

## Install

1. Install the APK from Releases.
2. Enable the module in the framework manager and add your browsers to its scope. Suggested scope (declared by the module): `com.android.chrome`, `com.gemnium.browser`, `com.brave.browser`, `app.vanadium.browser`, `com.vivaldi.browser`, `com.microsoft.emmx`.
3. Force-stop the browser and reopen it. `logcat -s a11yfix` shows `cleared gestures bit ...` when the hook acts. Note that a global `log.tag` set above INFO is irrelevant because the module logs at WARN.

## Tested

- Gemnium 159.0.8154.33 on a BlackBerry Key2 (Android 15) with Key Mapper and Key2 Toolbox enabled: the bottom toolbar hides on scroll.
- Not tested: Chrome, Vanadium, Brave, Vivaldi, Edge, other services. The relevant Chromium logic (`AccessibilityState`, tab browser-controls constraints) was read from Gemnium 159 only; older or newer builds may differ.

## Build

Requires the Android SDK (build-tools 36, platform android-36), JDK and `zip`:

```bash
./build.sh   # creates a self-signed debug.jks on first run and writes a11yfix.apk
```

`stubs/` holds compile-only copies of the Xposed API signatures and is not packaged.
