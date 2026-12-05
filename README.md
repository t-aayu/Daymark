# Daymark

**A daily midnight countdown wallpaper studio for Android.**

Daymark turns your home screen and lock screen into a living countdown that automatically updates every night at **12:00 AM**—rendering custom photos, curated gradient backdrops, and expressive typography right onto your wallpaper.

---

## Features

- **Midnight Countdown Dashboard**
  - Live `HH : MM : SS` countdown to midnight with a subtle day-elapsed progress indicator.
  - Active wallpaper preview card with quick **Customize** and **Apply** actions.
  - One-tap **Pause / Resume** automation control—resuming recalculates remaining days and immediately refreshes your wallpaper.
- **Interactive Wallpaper Studio**
  - Direct **2-finger gestures** on the live phone canvas to drag, pinch-resize, and rotate countdown elements (`Days`, `Event`, or `Linked` together), with magnetic center snap guides.
  - Optional lock-screen clock overlay guide so your typography never clashes with system clocks.
  - Flexible event modes: **Count Down To** a future date or **Count Up From** a milestone, with customizable connecting phrases (`to`, `until`, `since`, etc.), date subtitles, and journey progress bars.
- **Custom Backgrounds & Installed AI App Launcher**
  - Pick any photo using the zero-permission **Android Photo Picker** (`PickVisualMedia`).
  - Launch installed AI apps (Gemini, ChatGPT, Copilot, Claude, Grok, Canva, and more) pre-loaded with a customizable wallpaper prompt, then import the generated image straight into Studio.
  - Includes curated studio backdrops with adjustable scrim dimming.
- **Curated Templates & Typography**
  - Built-in design styles: *Minimal*, *Glass Pill*, *Time Ring*, *Editorial*, *Poster*, and *Progress Card*.
  - Bundled local fonts: *Space Grotesk*, *Plus Jakarta Sans*, *Playfair Display*, *Bebas Neue*, *JetBrains Mono*, and *Caveat*.
- **Target Selection & Safety Confirmations**
  - Choose to apply wallpapers to your **Home Screen**, **Lock Screen**, or **Home & Lock Screens**.
  - Confirmation dialogs guard key actions including resuming/pausing automation, applying wallpapers, applying templates, resetting text layout, starting a fresh event, and deleting saved events.
- **Theming & Personalization**
  - **Dark**, **Light**, and **System** theme modes.
  - **Material You Dynamic Color** (Android 12+) alongside curated accents: *Daymark Blue*, *Deep Teal*, *Slate Blue*, *Forest Sage*, and *Warm Terracotta*.
- **100% On-Device Persistence**
  - Multiple countdown events stored locally with **Room**, and preferences persisted with **DataStore**.

---

## Privacy & Permissions

Daymark runs entirely locally on your device—no accounts, tracking, or cloud uploads.

| Permission | Purpose |
| --- | --- |
| `android.permission.SET_WALLPAPER` | Renders and applies your countdown wallpaper to Home/Lock screens |
| `android.permission.RECEIVE_BOOT_COMPLETED` | Re-schedules daily 12:00 AM wallpaper refreshes after reboot or time/date changes |

Image selection uses Android's built-in **Photo Picker**, requiring no broad storage permissions.

---

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose + Material Design 3 (edge-to-edge & adaptive layouts for compact/wide screens)
- **Architecture:** MVVM with `ViewModel`, `StateFlow`, and Kotlin Coroutines
- **Local Storage:** Room (`CountdownEventEntity` / DAO) + Jetpack DataStore Preferences
- **Image Loading:** Coil (`coil-compose`)
- **Scheduling:** Android `AlarmManager` + `BroadcastReceiver` (`MidnightWallpaperReceiver`, `BootCompletedReceiver`)
- **SDK Targets:** `minSdk = 24` (Android 7.0) · `targetSdk = 36` · `compileSdk = 36.1` · Java 11 · Gradle 9.3.1

---

## Project Structure

```text
app/src/main/java/com/example/
├── MainActivity.kt                  # Edge-to-edge host activity
├── data/
│   ├── local/                       # Room database, DAO, entity
│   ├── CountdownEventRepository.kt  # Saved events CRUD repository
│   └── WallpaperRepository.kt       # DataStore config & photo storage
├── model/                           # WallpaperConfig, templates, EpochDayUtil, enums
├── render/                          # High-res Canvas/Bitmap wallpaper renderer & system applier
├── scheduler/                       # Midnight alarm scheduling & boot/time receivers
├── ui/
│   ├── DaymarkStudioScreen.kt       # Main scaffold, navigation, Studio workspace, dialogs
│   ├── DashboardScreen.kt           # Midnight countdown dashboard & active showcase
│   ├── TemplatesScreen.kt           # Filterable live-preview template gallery
│   ├── SettingsScreen.kt            # Automation toggle, theme, Dynamic Color, accents, privacy
│   ├── components/                  # Interactive canvas, editor panels, sheets, confirmation dialog
│   └── theme/                       # Material 3 color schemes, brand glass tokens, typography
├── util/                            # Installed AI app discovery & prompt launcher
└── viewmodel/                       # DaymarkViewModel & UI/confirmation state
```

---

## Building & Testing Locally

1. Clone the repository:
   ```bash
   git clone <your-repo-url>
   cd Daymark
   ```
2. Prepare the environment file (required by the Secrets Gradle Plugin):
   ```bash
   cp .env.example .env
   ```
3. Run unit tests:
   ```bash
   gradle :app:testDebugUnitTest
   ```
4. Build a debug APK:
   ```bash
   gradle :app:assembleDebug
   ```
   Output APK: `app/build/outputs/apk/debug/app-debug.apk`

> **Note:** Make sure Android SDK 36 (`platforms;android-36` / `build-tools;36.0.0`) and JDK 21 (or compatible Gradle JDK) are installed, and avoid creating a `local.properties` file if `ANDROID_SDK_ROOT` is already set in your environment.

---

## GitHub Actions & APK Releases

This repository includes `.github/workflows/release-apk.yml`, which automatically runs unit tests, builds an APK, computes its SHA-256 checksum, and publishes a GitHub Release whenever you:

- Push a version tag (`v*`, e.g. `git tag v1.0.0 && git push origin v1.0.0`), or
- Trigger **Release Android APK** manually from the **Actions** tab.

### Setting Up GitHub Secrets for Signed Release APKs

If no signing secrets are set, `auto` mode publishes a `debug`-signed pre-release APK. To publish signed production `release` APKs, add three repository secrets:

1. **Generate an Android upload keystore** (keep the alias as `upload`, as configured in `app/build.gradle.kts`):
   ```bash
   keytool -genkeypair -v \
     -keystore my-upload-key.jks \
     -keyalg RSA \
     -keysize 2048 \
     -validity 10000 \
     -alias upload
   ```
   When prompted, enter a **keystore password**, a **key password** (you can press Enter to reuse the keystore password, or set one), and your certificate details (e.g., name/organization).

2. **Encode `my-upload-key.jks` to a single-line Base64 string**:
   - **Linux:**
     ```bash
     base64 -w 0 my-upload-key.jks
     ```
   - **macOS:**
     ```bash
     base64 -i my-upload-key.jks | tr -d '\n' | pbcopy
     ```
   - **Windows (PowerShell):**
     ```powershell
     [Convert]::ToBase64String([IO.File]::ReadAllBytes("my-upload-key.jks")) | Set-Clipboard
     ```

3. **Add the secrets on GitHub**:
   Open your GitHub repository → **Settings** → **Secrets and variables** → **Actions** → **New repository secret**, and add:

   | Secret Name | Value |
   | --- | --- |
   | `KEYSTORE_BASE64` | The single-line Base64 output from step 2 |
   | `STORE_PASSWORD` | The keystore password you chose in step 1 |
   | `KEY_PASSWORD` | The key password for the `upload` alias (same as keystore password if reused) |

> **Important:** Back up `my-upload-key.jks` securely offline and **never commit it to Git** (it is ignored in `.gitignore`). Also see [`.github/RELEASE_GUIDE.md`](.github/RELEASE_GUIDE.md).
