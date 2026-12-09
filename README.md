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


## v2.3.0 — Pro experience update

### Pop-up folders
- Create named folders from the home screen using the folder button.
- Long-press an app in the full app list and choose a folder.
- Tap a folder chip to open its pop-up and launch a contained app.
- Folder membership is stored locally in SharedPreferences.

### Widget Stacks
- Open **Settings → Open widget stacks** to add widgets exposed by installed Android apps.
- YUMY uses Android `AppWidgetHost` / `AppWidgetManager`; the system widget picker and provider configuration screens are used.
- Multiple widgets can be kept in the stack and browsed with Previous / Next. Widget IDs are persisted locally.
- Widget binding remains subject to Android system confirmation and device/vendor launcher restrictions.

### Icon Assistant
- Smart mode applies a category-inspired tint to installed app artwork (media, photo, messaging, navigation, finance, and general apps).
- Original, Tinted, Round, and Dots modes remain available.
- Smart categorization is heuristic and local; it does not download third-party icon packs or generate bespoke artwork for every app.

### App identity
- Added a YUMY adaptive launcher icon and density-specific legacy icons.
- App version: **2.3.0** (versionCode 230).

### Build verification
The source archive and workflow are prepared, but no Android Gradle build was run in this environment. Run the GitHub Actions workflow to verify compilation and obtain the APK/AAB.


## v2.3.1 — Alphabet Rail fast-scroll fix

- Replaced the previous A–Z query-filter behavior with real list navigation.
- Tapping or dragging across the right-side A–Z rail jumps to the first matching app.
- If a letter has no installed apps, navigation moves to the next available initial (or the last app).
- The rail is hidden while search text is active and no longer overwrites the search query.
- App version: **2.3.1** (versionCode 231).

The rail uses Jetpack Compose pointer input and `LazyListState.animateScrollToItem()` for touch/drag navigation. Build verification must be completed by GitHub Actions or Android Studio.


## v2.3.2 — Privacy Edition

- Removed `QUERY_ALL_PACKAGES`; app discovery is scoped to activities matching `ACTION_MAIN` + `CATEGORY_LAUNCHER` through the manifest `<queries>` declaration. Android documents scoped intent queries as the preferred alternative to broad package visibility.
- Removed Usage Access permission and the non-functional Usage Breaker UI/code. This release does not inspect app-usage history.
- Removed the unused Notification Listener service and its settings shortcut. YUMY does not read notification content.
- Removed the invalid `BIND_APPWIDGET` uses-permission declaration. Widget hosting continues through Android's widget picker/bind/configuration system flows.
- Disabled Android backup for launcher preferences to avoid unintended backup of locally stored launcher configuration.
- Added a separate `MAIN` + `LAUNCHER` intent filter so YUMY is visible in the app drawer as well as in Android's Home-app chooser.
- Kept `INTERNET` only because preset wallpapers are fetched from HTTPS image URLs.
- Version: **2.3.2** (versionCode 232).

### Privacy scope and limitations
This is a privacy-minimized build, not a guarantee that every Xiaomi/Motorola security scanner will approve the APK. Device-vendor reputation checks, signing identity, sideloading heuristics and other static checks can still trigger warnings. The launcher still needs to enumerate launchable apps because launching installed apps is its core function; visibility is limited to launcher activities rather than the full installed-package inventory.

### Verification
Manifest and source were reviewed for the removed broad/unused permissions. The ZIP is integrity-checked. A full Android Gradle build and OEM-device installation test have not been run in this environment; run GitHub Actions and test on Xiaomi and Motorola before distribution.
