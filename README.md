# YT+ or YT-plus

A fast, privacy-first YouTube client for Android built with Jetpack Compose, Media3, and NewPipeExtractor. YT+ pairs a sleek dark interface with background playback, Picture-in-Picture, offline video and audio downloads, and local library management—without requiring a Google account.

## Overview

YT+ gives you a clean, responsive way to browse and watch YouTube content while keeping your data strictly on your device. From Trending and a locally personalized For You feed to full-screen vertical Shorts with Plus controls, everything runs locally with zero account login or cloud tracking.

## Key Features

- **Privacy-First & Account-Free**: Powered by NewPipeExtractor, with subscriptions, playlists, liked videos, and watch history stored locally on your device.
- **Sleek Dark Interface**: Built natively with Jetpack Compose for smooth scrolling and a clean, distraction-free viewing experience.
- **Rich Playback with Media3**: Supports background audio playback, Picture-in-Picture (PiP), and customizable subtitles.
- **Enhanced Shorts Experience**: Full-screen vertical Shorts viewer featuring quick Plus controls for playback speed, auto-scroll, quality selection, and distraction-free mode.
- **Offline Downloads**: Download videos or audio tracks directly to your device for offline playback anytime.
- **Personalized Feeds**: Explore Trending videos alongside a locally generated For You feed tailored from your on-device activity.

## Repository Layout

```text
YT-plus/
  app/                 Main Android application module
  gradle/              Gradle wrapper files
  LICENSE              GNU General Public License v3.0
  README.md            Project documentation
  build.gradle.kts     Root Gradle build script
  gradle.properties    Gradle configuration properties
  gradlew              Unix/macOS Gradle wrapper script
  gradlew.bat          Windows Gradle wrapper script
  gradlew.sh           Shell script helper
  metadata.json        Project metadata
  settings.gradle.kts  Gradle project settings

```

## Getting Started

1. Clone the repository to your local machine:
```bash
git clone [https://github.com/Araafgamer17/YT-plus.git](https://github.com/Araafgamer17/YT-plus.git)

```


2. Open the project in Android Studio and allow Gradle to sync.
3. Build and run the `app` module on a connected device or emulator, or build from the command line:
```bash
./gradlew assembleDebug

```


On Windows, run:
```bat
.\gradlew.bat assembleDebug

```
