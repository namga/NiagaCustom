# YUMY Minimal Launcher

A native Android home-screen launcher starter inspired by minimalist vertical app-list launchers. It uses original YUMY branding and does not copy Niagara's proprietary assets or code.

## Implemented in this starter
- Android HOME activity so Android can select it as the default launcher.
- Installed-app discovery and launching.
- Vertical alphabetical app list and instant search.
- Clock/date, favorites (long-press an app), swipe gesture hint.
- Dark/light appearance and accent color choices.
- Settings shortcuts for Android notification access, usage access and default-home selection.
- Notification-listener service declaration (opt-in).
- GitHub Actions workflow for debug APK and optional signed release AAB.

## Build
Open this folder in Android Studio (Hedgehog or newer) with JDK 17 and Android SDK 35, allow Gradle sync, then run `:app:assembleDebug`.

The GitHub Actions workflow installs Gradle 8.9 automatically, so a Gradle wrapper is not required for the CI build. Android Studio can import the project and sync using Gradle 8.9.

## GitHub Actions signing secrets
For a signed AAB, add these repository secrets:
- `YUMY_KEYSTORE_BASE64`: base64-encoded `.jks` / `.keystore` file
- `YUMY_KEYSTORE_PASSWORD`
- `YUMY_KEY_ALIAS`
- `YUMY_KEY_PASSWORD`

Without signing secrets, the workflow builds the debug APK only. Never commit the keystore or passwords.

## Important feature status
This is an MVP starter, not a complete Niagara-equivalent feature set. Widget hosting/placement, real weather provider, calendar agenda, icon-pack parsing, notification badges, robust backup/restore, usage dashboard, app drawer alphabet scrubber and persisted favorites are not yet implemented. Android widget hosting and notification access require device-level integration and user-granted permissions. Usage stats require special user-granted access. Weather needs a selected provider/API and network/privacy design.

## Device compatibility
The project uses minSdk 23 and targetSdk 35. Actual support varies by OEM and Android version. Kindle Fire devices may restrict some Android settings intents and app-widget host behavior. Test default-home selection and widget hosting on each target device.
