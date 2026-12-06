# IA Digital Studio

A professional, offline-first Android photo and video editing studio.

## Product direction
- **Platform:** Android
- **Language/UI:** Kotlin + Jetpack Compose
- **Editing model:** On-device processing; no account or cloud upload required
- **Release model:** Freemium
- **Initial focus:** A polished editing workspace, media import, non-destructive edit sessions, photo tools, and video trimming.

## Project structure
```
app/
  src/main/
    java/com/iadigital/studio/
      MainActivity.kt
    AndroidManifest.xml
```

## Build
Open the project in Android Studio (Koala or newer) and sync Gradle. The project uses Android Gradle Plugin 8.7.3, Kotlin 2.0.21, and Compose Material 3.

For a local debug build:
```bash
gradle assembleDebug
```

## Development principles
1. Keep editing and media processing on-device by default.
2. Preserve original media; edits should be non-destructive wherever practical.
3. Request Android media permissions only when needed and prefer the system Photo Picker.
4. Keep premium features clearly separated from the free editing workflow.
5. Never bundle or imitate third-party brand assets.
