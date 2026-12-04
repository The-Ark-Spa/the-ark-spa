# The Ark Spa — Native Android Personal Admin App

This is an isolated native Android application for the single owner of The Ark Spa.

## Isolation
- All Android app code lives under `personal-admin/native-android/`.
- Work is being developed on the dedicated pull-request branch; it does not deploy or modify the public website or existing Web Admin.
- The app has no remote backend or external database dependency.
- Website publishing and app-to-website data synchronization are intentionally deferred.

## App
- Application ID: `com.thearkspa.owner`
- Kotlin + Jetpack Compose
- Minimum Android version: API 26 (Android 8.0)
- Compile/target SDK: 35; Java 17
- The Ark Spa green, gold and cream visual identity, logo and Buddha hero artwork
- Bottom navigation: Home, Manage, Bookings and Settings
- Home displays the live website in an Android WebView.
- Manage contains Overview and ten management sections: Therapies & Services, Rates & Pricing, Offers & Discounts, Gallery & Media, Website Content, Forms Management, Business Hours, Contact & Social, Branding & Images, and Footer & Sections.
- Manage records support on-device Add/Edit/Delete, search, section filters, field validation and local previews.
- Rates & Pricing is the only section with Default/Manual rate mode. The permanent default rate is stored separately from the temporary manual override; restoring Default removes the manual override.
- Bookings contains a local appointment register with Add/Edit/Delete, status changes, customer search, status filtering, and mobile/date/time validation. WhatsApp and Website Appointment destination switches are local preferences only.
- Settings contains owner-device locking, an honest four-system local health summary, and JSON backup file export/import with validation and confirmation.

## Data and integration boundary
- Management records and appointments are stored locally on this Android installation using app-private SharedPreferences.
- Backup/Restore covers those local app records and booking preferences only.
- Changes made in the app do not currently update the public website or Web Admin. Booking destination toggles are also local preferences and do not alter live booking behavior.
- GitHub is not connected from inside the app; no access token is stored.
- No permanent website defaults, remote storage, server sync, or publishing flow is implemented in this phase.

## Owner-only device security
- The system biometric/device-credential prompt is required before the owner dashboard is shown.
- On Android 11 (API 30) and newer, the prompt accepts strong biometrics or the device's secure screen credential (PIN, pattern or password).
- On Android 8–10, this build requires a supported strong biometric credential.
- First successful authentication enrolls this app installation on the current device.
- An installation-specific random marker is encrypted using an AES-256-GCM key held by Android Keystore.
- The app locks when it moves to the background. `FLAG_SECURE` blocks screenshots and recent-app snapshots while the app is open.
- Android app backup is disabled and cleartext network traffic is disabled.
- No owner password, biometric template, PIN, or raw credential is stored by this app. Android handles the authentication prompt.
- This is local device/app access protection, not remote identity proof. A compromised/rooted operating system is outside this local gate's protection boundary.

## Build and verification
Open this directory in Android Studio, install Android SDK Platform 35 and JDK 17, then run:

```bash
gradle :app:assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`. The GitHub Actions workflow runs Gradle configuration checks, Android lint, unit-test task and debug APK build, then uploads the APK as a workflow artifact.

Automated build success does not prove physical-device installation, biometric enrollment, real-world UI behavior, or website integration. Those still require owner-phone testing.

## Deferred
- Website/Web Admin data integration and publishing
- Remote authorization and GitHub connection
- Permanent website defaults and website synchronization
- Native Android release signing and Play Store packaging
- Physical device installation and owner-device verification
