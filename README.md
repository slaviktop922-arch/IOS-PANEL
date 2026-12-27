# Status Island

Native Android app that draws a transparent status-information overlay: clock, optional alarm indicator, mobile signal, Wi-Fi and battery percentage. The drawing itself has no background, blur, capsule or black strip.

## Build
GitHub Actions builds a debug APK on every push to `main`, on pull requests and on manual workflow runs. The APK is uploaded as a workflow artifact; pushes to `main` also publish a GitHub Release with the newest test APK.

Package: `com.statusisland`  
Minimum Android: 8.0 (API 26)  
Target SDK: 35  
Build: Gradle 8.9 / Android Gradle Plugin 8.7.3 / Kotlin 2.0.21

## Setup on device
1. Install the APK.
2. Open Status Island and grant **Display over other apps**.
3. Grant phone permission to show the actual mobile signal level.
4. Turn on **Показывать панель**.
5. Optional: allow notifications so Android can show the persistent foreground-service notification.

The settings screen has horizontal/vertical position, size and light/dark icon controls. If enabled, the app attempts to restore the panel after device reboot.

## Important Android limitation
A regular third-party app cannot reliably hide or replace Android's protected system status bar across every other app. This app draws its own transparent overlay above app content; depending on Android 15 / MIUI window layering, stock status-bar icons may remain visible or overlap. No ordinary overlay permission can guarantee a system-wide status-bar replacement. The final behavior must be checked on the Redmi 13C itself.

The mobile signal value is taken from Android telephony callbacks when the phone-state permission is granted. The current implementation reports the default active telephony subscription, not a separate indicator for every SIM.
