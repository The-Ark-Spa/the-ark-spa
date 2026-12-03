# The Ark Spa — Native Android Personal Admin App

This is an isolated native Android application for the single owner of The Ark Spa.

## Isolation guarantee
- App implementation lives under `personal-admin/native-android/`.
- The public website, existing Web Admin, Worker/API, booking state and their deployment configuration are not modified by the app security work.
- This app currently does not sign in to or modify website data. Website authorization and app-to-website authorization must be implemented and verified separately in the integration phase.

## Current app foundation
- Android application ID: `com.thearkspa.owner`
- Kotlin + Jetpack Compose
- Minimum Android version: API 26 (Android 8.0)
- Compile/target SDK: 35
- Java target: 17
- Green/gold/cream The Ark Spa brand palette
- GitHub-hosted logo and Buddha hero artwork

## Owner-only device security (Step 5)
- A system biometric/device-credential prompt is required before the owner dashboard is shown.
- On Android 11 (API 30) and newer, the prompt accepts strong biometrics or the device's secure screen credential (PIN, pattern or password).
- On Android 8–10, this build requires a supported strong biometric credential.
- First successful authentication enrolls this app installation on the current device.
- An installation-specific random marker is encrypted using an AES-256-GCM key held by Android Keystore. The encrypted marker is checked after subsequent successful system authentication.
- The app returns to its locked screen when it moves to the background.
- `FLAG_SECURE` blocks screenshots and recent-app snapshots while the app is open.
- Android app backup is disabled and cleartext network traffic is disabled.
- No owner password, biometric template, PIN, or raw credential is stored by this app. Android handles the authentication prompt.

### Important security boundary
This is local device/app access protection. It does not yet prove owner identity to a website or authorize remote API operations; those controls belong in the later integration step and must be enforced by the remote system too. The app should only be installed by the owner on the owner's own secured phone. A compromised/rooted operating system is outside this local gate's protection boundary.

If the app's local device-binding record becomes invalid, access fails closed. Since no business data is stored in this app yet, reinstalling the app allows the owner to enroll the installation again. Do not clear app data as a routine troubleshooting step.

## Build
Open this directory in Android Studio, install Android SDK Platform 35 and JDK 17, then run the `app` configuration. For a local debug APK:

```bash
gradle :app:assembleDebug
```

The debug APK will be at `app/build/outputs/apk/debug/app-debug.apk`.

## Still deferred
- Real website/Web Admin integration and remote authorization
- App management actions for appointments, offers, rates, gallery and content
- Backup/restore workflows for actual business data
- Release signing, physical device installation and owner-device verification

No feature is presented as functional until its real data flow and failure paths are implemented and tested.

## Automated verification
The repository workflow `.github/workflows/personal-admin-android.yml` runs Android lint, unit tests and a debug APK build when this project changes. The generated APK is uploaded as a short-lived workflow artifact. A successful GitHub Pages deployment is not evidence that the Android app compiles.
