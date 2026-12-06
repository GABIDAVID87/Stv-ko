# Segovia TV + Kodi source integration (Android TV)

## What this source integration changes

- Keeps the Kodi source tree and native player implementation in place. No Kodi C/C++ decoder or player-core files are replaced.
- Adds the supplied Segovia TV Kotlin screens and data layer to Kodi's Android application module.
- Kodi's original `Splash` still performs its storage/asset initialization. A normal launcher start then opens `com.segovia.tv.MainActivity`, so Segovia TV is the home screen.
- When Segovia TV starts playback, `ExternalPlayerLauncher` sends `ACTION_VIEW` with the Worker URL to the existing Kodi `Main` NativeActivity in the same APK.
- Kodi's existing `Main.onCreate/onNewIntent` forwards the intent to the original native C++ `CXBMCApp::onNewIntent`, which handles `ACTION_VIEW` and opens the URL in Kodi's player core.
- If another file manager opens a video with Kodi, Kodi's original Splash `ACTION_VIEW` route is preserved and goes directly to Kodi Main.

## Important source finding

In the supplied Kodi source, there is no separate Android `VideoPlayerActivity` equivalent to VLC's. The Android activity that hosts Kodi's native UI/player is `Main.java.in` (`NativeActivity`). Its `_onNewIntent()` bridge forwards media intents to Kodi's C++ implementation. `XBMCApp.cpp` handles `ACTION_VIEW` / `ACTION_GET_CONTENT`. This is the entry point used here; Kodi's native player implementation remains untouched.

## Known limitations of this first integration pass

- This source ZIP has not been built with the full Android SDK/NDK + Kodi native toolchain in this environment. It is not represented as a verified APK/build.
- The supplied Segovia source was previously coupled to VLC's `PlaybackService` for live progress. That VLC-specific service connection remains as a harmless legacy attempt and will not connect in this Kodi build. Consequently, live Kodi playback progress / automatic updates to Seguir viendo are not implemented yet.
- `playM3U()` currently launches the selected/first valid episode URL only. Kodi's native ACTION_VIEW bridge receives a single media URI; passing Segovia's extra arrays does not automatically create a Kodi playlist. Queue integration needs a separate Kodi-native playlist/API step.
- Resume position is passed as metadata but Kodi's current Android intent bridge does not consume Segovia's `position` extra. Resume seeking needs a native Kodi-side/API implementation.

## Build note

The Android Gradle packaging module now includes Kotlin, AppCompat, AndroidX Media, Material, and Glide dependencies. The full Kodi build still requires Kodi's documented CMake/NDK dependency build before Gradle packaging; this ZIP is source integration, not a standalone Gradle-only Kodi project.
