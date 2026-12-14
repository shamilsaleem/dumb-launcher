# Dump Launcher

A quiet, retro Android launcher built to reduce phone usage.

Dump Launcher replaces a busy home screen with a simple one: a clock, today's screen time, and eight essential apps. Everything else is intentionally kept behind a small dose of friction.

<p align="center">
  <img src="docs/screenshot.jpg" alt="Dump Launcher home screen" width="320" />
</p>

## Why Dump Launcher?

Most launchers make apps easier to reach. Dump Launcher does the opposite. It keeps the apps you actually need close by and makes casual app opening a deliberate choice.

It is not a security tool. The PIN is there to interrupt autopilot, not to protect secrets.

## Features

- Retro pixel interface with a customizable background and ink colour
- Clock, date, next alarm, and today's screen time on the home screen
- Up to eight essential apps, arranged in a 4x2 grid
- Essential apps launch instantly with no PIN
- Apps outside the essentials, plus the system dialer/emergency apps, open through a randomized 4-digit PIN challenge
- Randomized PIN keypad and PIN refresh to discourage muscle memory
- Optional quick-unlock window of 1, 5, or 15 minutes
- All Apps view with A-Z groups, search, app info, and long-press actions
- Support for work-profile apps
- Configurable search and AI providers
- Optional PIN digit display, keypad beep, and compact essentials mode
- Set-as-home flow and a settings screen for personalization

## The Essential Pass and PIN gate

### Essential Pass

The home screen has eight slots. Those eight apps are the **Essential Pass**: they open immediately, without a PIN. Choose them carefully. They should be the tools you genuinely need throughout the day.

You can add or remove essential apps from the All Apps view or from Launcher Settings. If the grid is full, remove an app before adding another.

### PIN gate

Apps outside the essential grid are locked behind a PIN gate. The system dialer and emergency-dial apps are always available so emergency calls are never blocked.

1. Tap a non-essential app.
2. A random 4-digit PIN is displayed on screen.
3. Type the same PIN on the randomized keypad.
4. After a correct PIN, the app opens.

The PIN changes after a wrong attempt and automatically refreshes after a minute. Three wrong attempts trigger a 10-second cooldown and a new PIN. The keypad digits are shuffled each time, and you can choose whether entered digits are shown or masked.

After unlocking a non-essential app, you can optionally keep other non-essential apps unlocked for 1, 5, or 15 minutes. Setting the window to **OFF** requires the PIN again every time.

## Getting started

1. Install the APK.
2. Open Dump Launcher and choose it as your home app when prompted, or use **Launcher Settings > HOME APP**.
3. Grant usage access if you want the screen-time total on the home screen. Without it, the total shows as `--`.
4. Open **All Apps** by swiping from the home screen.
5. Long-press an app and choose **ADD TO ESSENTIALS** to give it the Essential Pass.
6. Open **Launcher Settings** to change the theme, providers, PIN behaviour, and essentials.

## Build from source

Requirements:

- JDK 17
- Android SDK 35
- Android Studio or the Android command-line tools

Build a debug APK:

```bash
./gradlew :app:assembleDebug
```

The APK is written to:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Build an unsigned release APK:

```bash
./gradlew :app:assembleRelease
```

The unsigned release APK is written to:

```text
app/build/outputs/apk/release/app-release-unsigned.apk
```

Sign it with your own keystore before distributing:

```bash
apksigner sign \
  --ks /path/to/your-keystore.jks \
  --out app/build/outputs/apk/release/app-release-signed.apk \
  app/build/outputs/apk/release/app-release-unsigned.apk
```

## Project layout

```text
app/src/main/java/com/dumpphone/launcher/
├── data/       Launcher state, persistence, app discovery, home-role helpers
├── ui/         Compose screens and components
└── MainActivity.kt

app/src/main/res/   Icons, fonts, themes, and Android resources
```

## Technical notes

- Written in Kotlin with Jetpack Compose
- State is stored locally with DataStore and kotlinx.serialization
- Minimum Android version: Android 8.0 (API 26)
- Target and compile SDK: 35
- The app can be selected as the system Home app
- Usage access is used only for the screen-time total; there are no app limits or blocking features

## Developer

Built by **Shamil Saleem**.

- GitHub: [@shamilsaleem](https://github.com/shamilsaleem)
- Instagram: [@shamil.saleem](https://www.instagram.com/shamil.saleem/)

AI development assistance: **DeepSeek V4.1 Flash** through **OpenCode**.
