# Void Android

Native Android version of Void built with Kotlin and Jetpack Compose.

## What Is Included

- Deep dark Void home screen with the centered pulsing download button.
- Clipboard URL detection and validation.
- Backend download flow using the existing FastAPI `/v1/downloads` API.
- Gallery save through `MediaStore`.
- Local history storage with play, share, and delete actions.
- Optional rewarded AdMob flow for high-speed download mode.

## Backend URL

The Android app reads the backend URL from the Gradle property `voidBackendBaseUrl` or the environment variable `VOID_BACKEND_BASE_URL` at build time.

For emulator development:

```bash
gradle :app:assembleDebug
```

The debug default is `http://10.0.2.2:8000`, which points an Android emulator back to your Mac.

For a physical phone on the same Wi-Fi as your Mac:

```bash
gradle :app:assembleDebug -PvoidBackendBaseUrl=http://<your-mac-lan-ip>:8000
```

For cellular, another Wi-Fi network, TestFlight-style external testing, or Play Store release, a LAN IP like `192.168.x.x` will not work. Deploy the FastAPI backend to a public HTTPS host, then build with:

```bash
gradle :app:assembleRelease -PvoidBackendBaseUrl=https://<your-public-void-backend>
```

The Android app cannot download YouTube/TikTok/etc. directly without that backend because extraction and file preparation happen through `yt-dlp` on the server.

## AdMob TODOs

The app currently uses Google's rewarded test ad unit and sample app ID.

- Replace the manifest app ID in `app/src/main/AndroidManifest.xml`.
- Replace the rewarded ad unit in `app/src/main/java/com/akeem/voidapp/ads/RewardedAdManager.kt`.
- Keep test IDs in debug builds and production IDs only in release builds.
- Add a consent flow before requesting ads for regions where consent is required.

## Build And Install

Open this `android/` folder in Android Studio, let it sync, then run the `app` configuration on an emulator or Android phone.

From a terminal with Android SDK and Gradle installed:

```bash
cd android
gradle :app:assembleDebug -PvoidBackendBaseUrl=https://<backend-host>
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
