# wearos-expandnotif

<p align="center">
  <img src="docs/social-preview.png" alt="wearos-expandnotif: notifications open full screen in any app, just like on the watch face">
</p>

A small Wear OS app that opens new notifications full screen wherever you are, the way they open on the watch face.

On the watch face, Wear OS shows an incoming notification full screen. Inside an app it only shows a small icon at the bottom of the screen, and you have to tap it to read the notification. This app is an accessibility service that taps that icon for you as soon as it appears.

Tested on a Pixel Watch 2 (Wear OS 6, API 37).

## Setup

1. Install. Either download `wearos-expandnotif-<version>.apk` from [Releases](https://github.com/draumaz/wearos-expandnotif/releases) and run `adb install wearos-expandnotif-<version>.apk`, or build from source with `./gradlew installDebug`.
2. Open **wearos-expandnotif** on the watch and tap **Turn on**, then enable the service in Accessibility settings.

   Or over adb (for a debug build, the package is `xyz.draumaz.wearosexpandnotif.debug`):

   ```
   adb shell settings put secure enabled_accessibility_services \
     xyz.draumaz.wearosexpandnotif/xyz.draumaz.wearosexpandnotif.AutoExpandService
   ```

   This replaces any other enabled accessibility services; to keep them, add this one to the existing list, separated by `:`.

3. Use **Send test** in the app to check it works.

The **Auto-expand** switch pauses it without turning the service off.

## How it works

The service listens for window changes from system UI and looks for the notification icon (`com.google.android.wearable.sysui:id/hun_icon`). When it finds the icon, it clicks it; if the click action fails, it taps the icon's position instead. It reads nothing else on screen and stores nothing.

Because it depends on that system UI view ID, a Wear OS update could break it.
