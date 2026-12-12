# Yotsuba — Android Material 3 starter

A native Kotlin + Jetpack Compose Material 3 imageboard-reader UI prototype.

## Included
- Material 3 components and Android 12+ dynamic colour palettes
- Home, board directory, board detail, thread reader, saved and settings screens
- Light/dark theme toggle
- Curated sample boards and placeholder thread content
- Minimum Android 8.0 (API 26)

## Build
Open this folder in Android Studio (Koala or newer), allow Gradle sync, then run the `app` configuration on an emulator or device.

## Current limitation
This is a UI prototype, not a live 4chan client. It uses local sample data and does not connect to 4chan, fetch remote media, submit posts, or implement CAPTCHA. Live integration needs a separately reviewed backend/API implementation and robust content-safety controls.

## Stack
- Kotlin 2.0.21
- Android Gradle Plugin 8.7.3
- Jetpack Compose
- Material 3
- Navigation Compose
