# Saathi (SafeHaven)

Saathi (app label: **SafeHaven**) is an Android safety-focused app built with **Kotlin** and **Jetpack Compose**.
It includes emergency workflows, map-based safety features, AI assistance, and a secure document vault.

## Tech Stack

- Kotlin
- Android Jetpack Compose + Material 3
- Navigation Compose
- Room (local database)
- Google Maps (Maps SDK + Maps Compose)
- Google Play Services Location
- Gemini Generative AI SDK
- Biometric + AndroidX Security Crypto
- Coil (image loading)

## Project Structure

- `app/` - Android app module
- `app/src/main/java/com/example/saathi/` - Kotlin source code
- `app/src/main/res/` - Resources (strings, themes, XML)
- `gradle/libs.versions.toml` - Dependency versions catalog

## Requirements

- Android Studio (latest stable recommended)
- JDK 11
- Android SDK with support for:
  - `minSdk 24`
  - `targetSdk 36`
  - `compileSdk 36` (minor API level 1)

## Setup

1. Clone the repository.
2. Open the project in Android Studio.
3. Sync Gradle.
4. Add API keys (see below).
5. Run on emulator or physical device.

## API Keys Configuration

### 1) Google Maps API Key

Set the key in `app/src/main/AndroidManifest.xml`:

```xml
<meta-data
    android:name="com.google.android.geo.API_KEY"
    android:value="YOUR_GOOGLE_MAPS_API_KEY" />
```

### 2) Gemini API Key

Set the key in `app/src/main/java/com/example/saathi/ai/GeminiConfig.kt`:

```kotlin
object GeminiConfig {
    const val MODEL_NAME = "gemini-2.5-flash"
    const val API_KEY = "YOUR_GEMINI_API_KEY"
}
```

Important:
- Do not commit real API keys to source control.
- Prefer moving secrets to local properties or secure runtime config before production release.

## Build and Run

### Debug build

```bash
./gradlew assembleDebug
```

On Windows PowerShell:

```powershell
.\gradlew.bat assembleDebug
```

### Install debug build on connected device

```bash
./gradlew installDebug
```

### Run tests

```bash
./gradlew test
```

### Instrumentation tests

```bash
./gradlew connectedAndroidTest
```

## Main App Flow

- Onboarding screen for first-time users
- Authentication screen on app launch
- Bottom navigation for:
  - Map
  - AI Chat
  - SOS Hub
  - Vault
  - Settings

## Permissions Used

Declared in `AndroidManifest.xml`:

- `ACCESS_FINE_LOCATION`
- `ACCESS_COARSE_LOCATION`
- `INTERNET`
- `SEND_SMS`
- `READ_CONTACTS`
- `POST_NOTIFICATIONS`
- `READ_EXTERNAL_STORAGE` (max SDK 32)
- `READ_MEDIA_IMAGES`
- `READ_MEDIA_VIDEO`
- `READ_MEDIA_AUDIO`

## Current Package and App Identity

- Package: `com.example.saathi`
- Root project name: `Saathi`
- App display name: `SafeHaven`

## Notes

- This project currently keeps API key placeholders in code/manifest.
- Before release, review data handling, permission rationale flows, and secure key management.
- Consider enabling ProGuard/R8 minification for release builds as needed.

## License

Add your preferred license here (for example: MIT, Apache-2.0, proprietary).
