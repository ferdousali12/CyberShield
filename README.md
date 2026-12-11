# CyberShield

CyberShield is an Android app for checking links, messages, and QR codes before you decide what to open. Paste a link from a message or scan a QR code to see its destination, a risk score, and the reasons behind it. For example, the scanner explains when a QR code points to an unencrypted HTTP address.

## Download for Android

**[Download CyberShield 1.0.2 on Google Drive](https://drive.google.com/file/d/1lz_dj5wYQlWFizC7-PuEGZja59MqQP1I/view?usp=drivesdk)**

This signed APK requires **Android 7.0 or newer**. Open the link, choose **Download**, then open the APK on your Android device. The same download can update a previous CyberShield APK from this project that uses the same signing key.

## What you can do

| Screen | What it does |
| --- | --- |
| Home | Paste a link or message to start a check, or open a frequently used tool. |
| Protect | Inspect links and messages, preview QR destinations, check password strength, and generate passwords. |
| Learn | Browse short lessons on phishing, privacy, and passwords, resume the last lesson you opened, or take a five-question quiz. |
| My profile | Review scan and quiz history, manage daily reminders, and choose Light, Dark, or the device appearance setting. |

The APK uses local rules to flag suspicious link and message patterns. A low-risk result is one signal to consider before opening a link. The email breach screen is a fictional report that demonstrates how to respond to a breach.

## Build from source

CyberShield is written in **Kotlin** with **Jetpack Compose** and **Material 3**. It uses Firebase Authentication for accounts, Firestore for scan and quiz history, CameraX and ML Kit for QR scanning, and DataStore for local preferences.

The APK above was built from [commit `f43d2c4`](https://github.com/ferdousali12/CyberShield/commit/f43d2c47e26b6bfae748ab6bb0f3f0b5070f346f). To build the current Android source, use **Android SDK 35** and **JDK 25**:

```bash
git clone --branch cybershield-fixes https://github.com/ferdousali12/CyberShield.git
cd CyberShield
bash ./gradlew :app:assembleDebug
```

On Windows, run `gradlew.bat :app:assembleDebug` from the project directory. The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.
