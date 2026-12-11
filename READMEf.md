# CyberShield

CyberShield is an Android app that helps you check links, messages, and QR codes before you open them. It shows what looks risky and explains why. For example, if a QR code leads to an HTTP link, CyberShield tells 
you that the connection is not encrypted.

## Download the app

 the app link (https://drive.google.com/file/d/1lz_dj5wYQlWFizC7-PuEGZja59MqQP1I/view?usp=drivesdk)

The app works on **Android 7.0 and newer**. Open the link, tap **Download**, and open the APK file on your Android phone. After installing it, open CyberShield and create an account or sign in.

## What you can do

- **Home** gives you a place to paste a link or message and check it.
- **Protect** lets you scan QR codes, check for common scam signs, test password strength, and generate passwords.
- **Learn** has short lessons about phishing, privacy, and passwords. You can continue the last lesson you opened or take a five-question quiz.
- **My profile** shows your scan history and quiz average. You can also manage daily reminders and choose Light, Dark, or your phone’s appearance setting.

## How the checks work

CyberShield looks for common warning signs, like an unencrypted link or wording often used in scam messages. A low-risk result can help you decide what to do, but it cannot guarantee a link is safe.

The email breach screen shows a fictional example and explains what to do if a password is exposed.

## How I built it

I built CyberShield in **Kotlin** using **Jetpack Compose** for the screens. The app uses **Firebase Authentication** for sign-in and **Firestore** to save scan and quiz history. **CameraX** and **ML Kit** handle QR scanning, 
and **DataStore** saves settings like your appearance choice.

