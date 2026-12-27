# Status Island

Native Android prototype for a transparent status-information overlay.

## Current prototype
- Live clock using the system 12/24-hour preference
- Battery percentage and Wi-Fi indicator
- Generic cellular signal bars and an alarm-clock glyph
- Transparent drawing: no background, capsule, blur, or black strip
- Foreground service and explicit overlay-permission flow

## Important limitation
A third-party app cannot fully replace or reliably hide Android's system status bar over every app on all Android 15 / MIUI builds. The overlay may be layered below protected system UI. Device-specific testing is required.

## Build
Open in Android Studio with JDK 17, sync Gradle, then Build > Build APK(s).

Package: com.statusisland
Minimum Android: 8.0 (API 26)
Target SDK: 35
