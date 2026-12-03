# The Ark Spa — Native Android Foundation

This is an isolated native Android application project for the owner-only Personal Admin App.

## Isolation guarantee
- All files in this project live under `personal-admin/native-android/`.
- No public website HTML/CSS/JS, existing Web Admin files, Worker files, API configuration, appointment state, or deployment workflow are modified by this foundation commit.
- The Android app currently contains a native Jetpack Compose shell only. It does not sign in, read or write website data, publish changes, or change appointment availability.

## Current foundation
- Android application ID: `com.thearkspa.owner`
- Kotlin + Jetpack Compose
- Minimum Android version: API 26 (Android 8.0)
- Compile/target SDK: 35
- Java toolchain target: 17
- No INTERNET permission and no backend/Cloudflare/Supabase integration at this stage.
- Green/gold/cream brand tokens are established in the native UI.

## Build
Open this directory in Android Studio (Ladybug or newer), install Android SDK Platform 35 and JDK 17, then run the `app` configuration. For a local debug APK:

```bash
gradle :app:assembleDebug
```

The debug APK will be at `app/build/outputs/apk/debug/app-debug.apk`.

## Deliberately deferred to later steps
- Exact original Buddha hero image and production logo asset matching.
- Owner authentication and secure credential/device binding.
- Real website/Admin integration and GitHub operations.
- Appointment, content, offers, analytics, backup and restore actions.
- Release signing and device installation testing.

No feature is presented as functional until its real data flow and failure paths are implemented and tested.


## Automated verification

The repository workflow `.github/workflows/personal-admin-android.yml` runs Android lint, unit tests, and a debug APK build when this project changes. The generated APK is uploaded as a short-lived workflow artifact. A successful GitHub Pages deployment is not evidence that this native Android project compiles.
