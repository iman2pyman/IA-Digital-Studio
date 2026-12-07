# IA Digital Studio

A professional, offline-first Android photo and video editing studio.

## Product direction
- **Platform:** Android
- **Language/UI:** Kotlin + Jetpack Compose
- **Editing model:** On-device processing; no account or cloud upload required
- **Release model:** Freemium
- **Current focus:** A polished editing workspace, persistent non-destructive projects, professional photo adjustments, and offline video trimming.

## Project structure
```
app/
  src/main/
    java/com/iadigital/studio/
      MainActivity.kt
      MediaSessionStore.kt
      PhotoEditProjectStore.kt
      VideoEditProjectStore.kt
      VideoTimelineProjectStore.kt
      VideoTimelineRenderer.kt
      StudioEntitlements.kt
    AndroidManifest.xml
```

## Verification (no APK generation during development)

Open the project in Android Studio (Koala or newer) and sync Gradle. The project uses Android Gradle Plugin 8.7.3, Kotlin 2.0.21, and Compose Material 3.

The GitHub Actions workflow runs unit tests and Android lint only. It deliberately does not run `assembleDebug`, create APK files, or upload APK artifacts. APK generation is deferred until the project is complete and the user explicitly authorizes the final build.

For local verification:
```bash
gradle testDebugUnitTest lintDebug
```

## Implemented editing capabilities

### Photo
- Exposure compensation (-3 to +3 EV), brightness, contrast, saturation, temperature, tint, and hue
- Shadows, highlights, and vibrance with matching live preview and full-resolution export processing
- Vignette and creative color presets
- Straighten, 90-degree rotation, horizontal/vertical flip, and aspect-ratio crop presets with adjustable horizontal/vertical framing; the live preview applies the same transform and crop geometry as the exported image
- JPEG/PNG export with configurable JPEG quality; MediaStore publishing is version-gated for Android 8+ compatibility
- Large-photo export checks source dimensions and estimated heap headroom before full-resolution decoding; it fails safely rather than silently reducing output quality when memory is insufficient
- Automatic local persistence of edit parameters
- Text overlays support reusable typography presets, Persian font families, paragraph alignment, text/background colors, independent outline color, and adjustable shadow strength, blur, and offsets. These settings are saved with the local non-destructive project.
- Live crop preview uses the same rotation, flip, crop ratio, and crop-position geometry as the final export

### Video
- On-device video preview and start/end trimming
- Optional preservation or removal of the source audio track during export
- Local MP4 export through Android media APIs
- Automatic persistence of trim selection

### Workspace
- Android Photo Picker import for multiple images and videos
- Local session restoration and removal of selected media

## Development principles
1. Keep editing and media processing on-device by default.
2. Preserve original media; edits should be non-destructive wherever practical.
3. Request Android media permissions only when needed and prefer the system Photo Picker.
4. Keep premium features clearly separated from the free editing workflow.
5. Never bundle or imitate third-party brand assets.

## Multi-clip video timeline

The workspace now includes a local multi-clip timeline editor for imported videos. Users can add workspace videos, reorder clips, remove clips, and adjust each source range in five-percent increments. Timeline projects are stored locally as versioned JSON, independently of the original media, and restored when the timeline is reopened. Timeline UI state is keyed by stable media URI values so recomposition does not reset in-progress clip ordering or trims.

The timeline stores non-destructive edit decisions locally. Compatible-source combined MP4 stream-copy export is implemented; transitions, re-encoding, audio mixing, and frame-accurate timeline controls are not implemented yet.

Timeline project settings now include 16:9, 9:16, and 1:1 canvas presets, 24/30/60 FPS choices, and a per-clip mute flag. These settings are persisted locally with the clip order and source trim fractions. The current stream-copy export preserves source dimensions and frame rate; canvas and FPS choices remain metadata until the re-encoding renderer is implemented.

### Multi-clip MP4 export
- Offline stream-copy rendering combines compatible clips into one MP4 without re-encoding.
- Per-clip mute settings are honored; enabled audio tracks must share a compatible encoded format.
- Video codec configuration, dimensions, frame rate, and orientation must match across clips. Incompatible sources are rejected with an explanatory error rather than producing a misleading output.
- Trim starts are aligned forward to the next video keyframe, so the exported in/out points can differ slightly from the requested positions.
- Stream-copy preserves the source resolution and frame rate. The timeline's canvas and FPS selections are currently saved as project metadata and do not rescale or re-encode output.
- Export is written to the device's Movies/IA Digital Studio collection.

## Freemium entitlement foundation
- A centralized feature catalog separates free editing from premium capabilities.
- Premium access is represented by a time-aware entitlement model and a provider interface.
- The default provider grants no premium entitlement. Paid access must be supplied by a future marketplace billing integration after purchase verification.
- No fake checkout, local unlock switch, or client-side purchase claim is included. The billing provider and product identifiers must be connected before premium purchases can be offered.
