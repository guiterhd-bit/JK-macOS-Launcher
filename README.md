# JK macOS Launcher (prototype v0.2.1)

Android TV launcher prototype for Xiaomi TV. Build APK with GitHub Actions.

## Build

Build toolchain: JDK 17, Gradle 8.7, Android Gradle Plugin 8.6.1, compileSdk 35, build-tools 35.0.0. The workflow discovers `sdkmanager` from the runner SDK and does not request the obsolete SDK package `tools`.

1. Create a GitHub repository and upload the entire project.
2. Push to `main` (or `master`) or run **Actions → Android CI → Run workflow**.
3. Download artifact `JK-macOS-Launcher-debug`.
4. Install `app-debug.apk` on the TV and choose it as the Home app.

## Current prototype
- Android TV HOME / LEANBACK launcher entry point.
- App dock populated from installed Leanback/Launcher apps.
- macOS-style Dock magnification wave: focused icon scales up and lifts; nearby icons scale progressively according to their distance.
- Smooth 190 ms focus animation and automatic horizontal scrolling to keep the selected app visible.
- App labels brighten on focus; DPAD Left/Right moves the magnification across the Dock.
- DPAD Up switches to demo channel cards; DPAD Down returns to apps.
- Long OK on a dock app opens management actions (hide from dock / app info).
- Menu provides Xiaomi Settings, Wi-Fi panel, Bluetooth panel, wallpaper picker.
- JK Tivi launch integration uses package `com.iptv.jktivi` and SEARCH intent.

## Important limitations
- This is a clean starter project, not a decompiled/rebuilt copy of launcherT.
- The supplied launcherT.apk did not expose an `OverlayService` class name in its DEX strings; it contains accessibility service resources. The exact original service implementation cannot be preserved from the APK alone. `JKVoiceAccessibilityService` is only an integration hook, not a replacement for the original OverlayService.
- JK Voice detection hook currently observes package `com.jkvoice.assistant`; it deliberately does not draw a competing overlay yet.
- Channel names are demo data. Replace them with the actual `drawable-nopi` assets and JK Tivi channel mapping once those assets / source project are supplied.
- Weather and Contact are currently represented by a placeholder header; their original working implementations have not yet been ported.
- Wi-Fi / Bluetooth settings panels depend on Xiaomi firmware and Android permissions. This launcher opens system panels/settings; it does not claim privileged direct toggling.
- Hiding an app removes it from this launcher's dock only. It does not uninstall the app.

## Next integration
Provide the decoded `launcherT_src` project (especially the original service classes and resources), `drawable-nopi` channel assets, and the actual JK Tivi channel mapping. Merge these into this project without changing the package IDs or service behavior unnecessarily.
