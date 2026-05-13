# Tele Cloud ☁️

A powerful, efficient, and deeply integrated Android application that uses Telegram's "Saved Messages" as an unlimited cloud storage and auto-backup engine.

**Lead Developer & Creator**: ⏤𝑫ꫝ𝒓𝒌𝒃𝒐𝒚 𖠌𐎙ꭙ⁷

---

## ⚠️ Copyright and License (Strictly Enforced)

**© 2026 ⏤𝑫ꫝ𝒓𝒌𝒃𝒐𝒚 𖠌𐎙ꭙ⁷. All Rights Reserved.**

This software is provided for personal use and educational purposes only. **NO ONE** has permission to distribute, repackage, or upload this application (or any derivative works/APKs) to the Google Play Store, F-Droid, Amazon Appstore, or ANY other platform. 

This repository and its codebase are strictly protected by copyright. Do not clone this project and pass it off as your own real app.

---

## 🛠 Tech Stack

Tele Cloud is built using modern and experimental Android paradigms:
* **UI Framework**: Jetpack Compose (100% Kotlin)
* **Background Tasks**: Android WorkManager (Coroutine Workers)
* **Image Loading & Preview**: Coil with custom Gesture Detectors for pan/zoom mapping.
* **Telegram Core**: [Chaquopy](https://chaquo.com/chaquopy/) (Python embedded in Android) executing [Telethon](https://docs.telethon.dev/) for direct MTProto API access.
* **Architecture**: Bi-directional asynchronous Kotlin ↔ Python bridging via JNI.

---

## ⚙️ Setup & Configuration

For security reasons, NO API keys or Keystore signatures are hardcoded in this repository. To build this project yourself, you must configure your local environment:

### 1. Telegram API Keys
You must provide your own Telegram API credentials.
1. Obtain your `API ID` and `API HASH` from [my.telegram.org](https://my.telegram.org).
2. Open `app/src/main/java/com/darkk/tele/MainActivity.kt`.
3. Locate the variables `apiId` and `apiHash` inside the `CloudRoot` composable (around line 222).
4. Replace `"YOUR_API_ID_HERE"` and `"YOUR_API_HASH_HERE"` with your actual keys.

### Signing the APK (for Release)

Create or modify the `local.properties` file in the root of the project to define your signing keys. The Android Gradle build will automatically read these variables to sign your production APKs.

```properties
# local.properties
KEYSTORE_PATH=/path/to/your/keystore.jks
KEYSTORE_PASSWORD=your_store_password
KEY_ALIAS=your_key_alias
KEY_PASSWORD=your_key_password
```

---

## 🚀 How to Build on Linux (Terminal Commands)

Ensure you have the Android SDK installed and Java 17 configured.

1. **Clone the repository:**
   ```bash
   git clone git@github.com:d0x-dev/telecloud.git
   cd telecloud
   ```

2. **Set executable permissions for Gradle Wrapper:**
   ```bash
   chmod +x gradlew
   ```

3. **Build Debug APK:**
   ```bash
   ./gradlew assembleDebug
   ```
   *(Output: `app/build/outputs/apk/debug/app-debug.apk`)*

4. **Build Shrunk & Signed Release APK:**
   ```bash
   ./gradlew assembleRelease
   ```
   *(Output: `app/build/outputs/apk/release/app-release.apk`)*
   > **Note**: This will utilize the R8 compiler and Resource Shrinker to dramatically reduce the APK size by stripping out unused Python modules, XML files, and Kotlin code. Ensure `local.properties` is configured as shown above.
