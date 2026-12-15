# CyberShield

CyberShield is an Android app for checking links, messages, and QR codes before you decide what to open. Paste a link from a message or scan a QR code to see its destination, a risk score, and the reasons behind it. For example, the scanner explains when a QR code points to an unencrypted HTTP address.

## Download for Android

CyberShield 1.0.3 requires **Android 7.0 or newer**. Build the APK with the instructions below.

## What you can do

| Screen | What it does |
| --- | --- |
| Home | Paste a link or message to start a check, or open a frequently used tool. |
| Protect | Inspect links and messages, preview QR destinations, check password strength, and generate passwords. |
| Learn | Browse short lessons on phishing, privacy, and passwords, resume the last lesson you opened, or take a five-question quiz. |
| My profile | Review scan and quiz history, manage daily reminders, and choose Light, Dark, or the device appearance setting. |

CyberShield checks domain reputation live with Cloudflare and applies local rules to the full URL. A build configured with `SAFE_BROWSING_API_KEY` also supports a full-URL Google Safe Browsing lookup. The result identifies the service used or says when only local checks were available. The email breach screen is a fictional report that demonstrates how to respond to a breach.

On the password checker, **Save rating to history** stores the strength label, record type, and time under the signed-in user's Firestore scan history. The entered password and its hash stay out of Firestore.

## Build from source

CyberShield is written in **Kotlin** with **Jetpack Compose** and **Material 3**. It uses Firebase Authentication for accounts, Firestore for scan and quiz history, CameraX and ML Kit for QR scanning, and DataStore for local preferences.

Build the current Android source with **Android SDK 35** and **JDK 25**. To enable the optional Google lookup, set `SAFE_BROWSING_API_KEY` in your local `local.properties` before building.

```bash
git clone https://github.com/ferdousali12/CyberShield.git
cd CyberShield
bash ./gradlew :app:assembleDebug
```

On Windows, run `gradlew.bat :app:assembleDebug` from the project directory. The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.
