# YUMY Minimal Launcher 2.2.0 — Pro-inspired feature update

YUMY is an independently implemented Niagara-inspired Android home launcher. This release adds a first set of Pro-inspired controls while keeping the original YUMY UI and code.

## Implemented in 2.2.0
- Theme Studio with five YUMY-curated themes and local wallpaper selection.
- Persistent Sans / Serif / Monospace font selection.
- Icon display modes: Original, Tinted, Rounded and Dots (a minimal all-app dot treatment inspired by the concept of Niagara Dots; not Niagara assets).
- Custom clock: 12-hour / 24-hour format and Large / Compact size.
- Hide Status Bar full-screen home option.
- Usage Breaker gentle reminder: reads Android daily UsageStats after the user grants Usage Access and displays a reminder when the most-used app exceeds the chosen threshold. It does not block apps or interrupt other apps.
- Wired-headset Music Apps section: surfaces likely music/media apps when Android reports a wired headset connection. It uses app-name/package heuristics and is not a full audio-session detector.
- Existing favorites, app search, app list and A–Z filter rail retained.
- Custom wallpaper URI permission is persisted when the document provider supports it.

## Android permissions / setup
- Set YUMY as the default Home app in Android settings.
- Usage Breaker requires the user to enable **Usage Access** for YUMY. The launcher opens the relevant Android settings page.
- Notification listener service remains declared but notification previews are not part of this release.
- Hide Status Bar uses Android full-screen window flags; behavior may vary by OEM/system navigation mode.

## Not yet implemented (planned follow-up)
These Niagara Pro concepts need separate native Android work and are not represented as finished features in this build:
- Community theme browser, theme import/export and cloud sharing.
- Anycons-style app categorization engine, full third-party icon-pack APK support and Icon Assistant per-app replacement workflow.
- App/folder pop-ups, app-list pop-up folders, and widget stacks.
- Native calendar agenda and live weather widgets (including provider/location configuration).
- Double-tap-to-sleep (requires a device-admin or accessibility-based opt-in flow).
- Bluetooth headset/media-session detection beyond wired-headset broadcasts.

## Originality
The feature concepts are inspired by the public Niagara Pro feature overview. YUMY uses its own implementation, branding, layout, theme names and wallpaper choices; it does not include Niagara's proprietary code, icon assets, theme files or Anycons model.

Preset wallpapers load from Unsplash URLs and require internet access. Local wallpaper images are selected by the user from Android storage.

## Build
- Android Studio, JDK 17, Android SDK 35, Gradle 8.9.
- GitHub Actions workflow builds a debug APK. It can build a signed release AAB when the documented `YUMY_KEYSTORE_*` secrets are configured.
- No local Android Gradle build was run in the generation environment; run the GitHub Actions workflow to validate the full Android toolchain and produce installable artifacts.
