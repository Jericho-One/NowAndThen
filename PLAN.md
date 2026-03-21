# NowAndThen - Modern Android Rewrite Plan

## Overview

Recreate the NowAndThen photo-stitching app using **Kotlin**, **Jetpack Compose**, **MVVM architecture**, and **CameraX** (the modern Android camera API). The app allows users to take or import a base photo, overlay a second photo on top, and stitch the two together using a shape-based mask.

---

## Architecture

```
app/
├── ui/
│   ├── theme/              # Material 3 theme, colors, typography
│   ├── navigation/         # NavHost, routes, nav graph
│   ├── screens/
│   │   ├── home/           # HomeScreen + HomeViewModel
│   │   ├── camera/         # CameraScreen + CameraViewModel
│   │   └── editor/         # EditorScreen + EditorViewModel
│   └── components/         # Reusable composables (sliders, overlay, drawing canvas)
├── data/
│   ├── repository/         # ImageRepository (save/load/delete images)
│   └── model/              # Data classes (ImagePair, BlendResult, etc.)
├── domain/
│   └── usecase/            # CombineImagesUseCase, SaveImageUseCase
├── di/                     # Hilt modules
└── util/                   # Bitmap helpers, EXIF utils, extensions
```

**Key libraries:**
- Jetpack Compose + Material 3
- CameraX (camera-core, camera-camera2, camera-lifecycle, camera-view)
- Hilt (dependency injection)
- Coil (image loading in Compose)
- Navigation Compose
- Accompanist Permissions
- Kotlin Coroutines + Flow

---

## Phase 1: Project Scaffolding

### Step 1.1 — Create New Android Project
- Create a new Android project at the repo root (or replace `N&T/`)
- **Package:** `com.nowandthen`
- **Min SDK:** 26 (Android 8.0)
- **Target/Compile SDK:** 35
- **Language:** Kotlin
- **Build system:** Gradle (Kotlin DSL)

### Step 1.2 — Add Dependencies
```kotlin
// build.gradle.kts (app)
dependencies {
    // Compose BOM
    implementation(platform("androidx.compose:compose-bom:2025.02.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")

    // Navigation
    implementation("androidx.navigation:navigation-compose:2.8.5")

    // CameraX
    val cameraVersion = "1.4.1"
    implementation("androidx.camera:camera-core:$cameraVersion")
    implementation("androidx.camera:camera-camera2:$cameraVersion")
    implementation("androidx.camera:camera-lifecycle:$cameraVersion")
    implementation("androidx.camera:camera-view:$cameraVersion")

    // Hilt
    implementation("com.google.dagger:hilt-android:2.51.1")
    kapt("com.google.dagger:hilt-compiler:2.51.1")
    implementation("androidx.hilt:hilt-navigation-compose:1.2.0")

    // Coil for Compose
    implementation("io.coil-kt:coil-compose:2.7.0")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
}
```

### Step 1.3 — Configure Hilt
- Create `NowAndThenApplication` class annotated with `@HiltAndroidApp`
- Create `MainActivity` annotated with `@AndroidEntryPoint`
- Set up `AppModule` in `di/` for providing repositories

### Step 1.4 — Set Up Theme & Navigation Shell
- Define Material 3 theme (dark/light)
- Create `NavHost` with 3 routes: `home`, `camera/{overlayUri}`, `editor/{baseUri}/{overlayUri}`
- Wire up `MainActivity` to `setContent { NowAndThenApp() }`

---

## Phase 2: Home Screen

### Step 2.1 — HomeScreen UI
A clean, modern landing screen with two primary actions:

```
┌────────────────────────┐
│                        │
│     NowAndThen Logo    │
│                        │
│  ┌──────────────────┐  │
│  │  Capture & Blend │  │
│  └──────────────────┘  │
│                        │
│  ┌──────────────────┐  │
│  │   Superimpose    │  │
│  └──────────────────┘  │
│                        │
└────────────────────────┘
```

### Step 2.2 — HomeViewModel
- State: `HomeUiState` (selected URIs, navigation events)
- **"Capture & Blend" flow:**
  1. Launch photo picker (Android's built-in `PickVisualMedia`) to select overlay image
  2. On selection, navigate to `CameraScreen` with overlay URI
- **"Superimpose" flow:**
  1. Launch photo picker for base image
  2. Launch photo picker again for overlay image
  3. Navigate to `EditorScreen` with both URIs

### Step 2.3 — Photo Picker Integration
- Use `ActivityResultContracts.PickVisualMedia()` (modern replacement for `ACTION_PICK`)
- Register result launchers via `rememberLauncherForActivityResult`
- Handle URI permissions with `FLAG_GRANT_READ_URI_PERMISSION`

---

## Phase 3: Camera Screen

### Step 3.1 — CameraX Setup
- Use `CameraX` with `PreviewView` wrapped in `AndroidView` composable
- Bind camera to lifecycle via `ProcessCameraProvider`
- Configure `ImageCapture` use case for taking photos
- Use back-facing camera by default

### Step 3.2 — CameraScreen UI
```
┌────────────────────────┐
│                        │
│   Camera Preview       │
│   ┌──────────────┐     │
│   │  Overlay     │     │
│   │  (adjustable)│     │
│   └──────────────┘     │
│                        │
│  Transparency: ──●──── │
│  Rotation:     ────●── │
│                        │
│       [ Capture ]      │
└────────────────────────┘
```

- **Camera preview** fills the screen
- **Overlay image** rendered on top with adjustable opacity and rotation
- **Transparency slider** — controls overlay alpha (0–100%)
- **Rotation slider** — rotates overlay (0–360 degrees) with snap-to-zero near center
- **Capture button** — takes photo and navigates to editor

### Step 3.3 — CameraViewModel
- State: `CameraUiState` (transparency, rotation, overlayUri, capturedPhotoUri)
- Handle image capture via `ImageCapture.takePicture()` with `OutputFileOptions`
- Save captured photo to app-specific storage (`MediaStore` or cache)
- On capture complete, navigate to `EditorScreen`

### Step 3.4 — Overlay Composable
- Render overlay image using `Image` composable (loaded via Coil)
- Apply `graphicsLayer { alpha = transparency; rotationZ = rotation }` modifiers
- Make overlay draggable with `Modifier.pointerInput` for pan gestures (enhancement over original)

---

## Phase 4: Editor Screen

### Step 4.1 — EditorScreen UI
```
┌────────────────────────┐
│                        │
│   Base Image           │
│   ┌──────────────┐     │
│   │  Overlay     │     │
│   │  (adjustable)│     │
│   └──────────────┘     │
│                        │
│  Transparency: ──●──── │
│  Rotation:     ────●── │
│                        │
│  [ Draw Mode ]         │
│       [ Stitch ]       │
└────────────────────────┘
```

- Display base image with overlay on top (same transparency/rotation controls)
- **Draw Mode toggle** — enables rectangle drawing on the canvas
- **Drawing canvas** — user draws rectangles to define blend/mask regions
- **Stitch button** — executes the image combination

### Step 4.2 — Drawing Canvas
- Custom `Canvas` composable with `Modifier.pointerInput` for touch input
- User drags to draw filled rectangles (like the original `DrawingView`)
- Maintain list of drawn `Rect` objects in state
- Undo support — tap to remove last rectangle
- Rectangles rendered with semi-transparent fill to preview mask area

### Step 4.3 — EditorViewModel
- State: `EditorUiState` (baseImageUri, overlayUri, transparency, rotation, drawnShapes, isProcessing, result)
- `combineImages()` method:
  1. Load both bitmaps
  2. Scale overlay to match base dimensions
  3. Apply rotation transform to overlay
  4. Generate mask bitmap from drawn rectangles
  5. Pixel-by-pixel blend: where mask is non-transparent, use overlay pixel; otherwise keep base pixel
  6. Return combined bitmap
- Run blending on `Dispatchers.Default` (CPU-bound work off main thread)

### Step 4.4 — Save/Export Dialog
- After stitching, show result preview with dialog:
  - **"Save"** — save to device gallery via `MediaStore.Images` API
  - **"Discard"** — delete temp file, return to home
- Use `ContentResolver` + `MediaStore` for saving (modern approach, no raw file paths)
- Show share intent option to share the result directly

---

## Phase 5: Image Processing (Domain Layer)

### Step 5.1 — CombineImagesUseCase
```kotlin
class CombineImagesUseCase @Inject constructor() {
    suspend operator fun invoke(
        baseBitmap: Bitmap,
        overlayBitmap: Bitmap,
        maskBitmap: Bitmap,
        overlayAlpha: Float,
        overlayRotation: Float
    ): Bitmap = withContext(Dispatchers.Default) {
        // 1. Scale overlay to base dimensions
        // 2. Apply rotation
        // 3. Apply alpha
        // 4. For each pixel: if mask is non-transparent, blend overlay onto base
        // 5. Return result bitmap
    }
}
```

### Step 5.2 — SaveImageUseCase
```kotlin
class SaveImageUseCase @Inject constructor(
    private val repository: ImageRepository
) {
    suspend operator fun invoke(bitmap: Bitmap, displayName: String): Uri {
        return repository.saveToGallery(bitmap, displayName)
    }
}
```

### Step 5.3 — ImageRepository
- `saveToGallery(bitmap, name)` — uses `MediaStore.Images.Media` to insert
- `loadBitmap(uri)` — loads and auto-rotates using EXIF data
- `deleteTempFile(uri)` — cleanup
- Handle orientation correction via `ExifInterface`

---

## Phase 6: Permissions & Polish

### Step 6.1 — Runtime Permissions
- Camera permission: request before opening camera screen
- Use Accompanist Permissions or Compose-native permission APIs
- Storage permissions: `READ_MEDIA_IMAGES` (API 33+) or `READ_EXTERNAL_STORAGE` (older)
- Graceful handling with rationale dialogs

### Step 6.2 — Error Handling
- Handle missing camera gracefully
- Handle permission denial with re-request option
- Handle image loading failures (corrupted files, unsupported formats)
- Show user-friendly error messages via Snackbar

### Step 6.3 — UI Polish
- Loading indicators during image processing
- Smooth transitions between screens
- Haptic feedback on capture
- Edge-to-edge display support
- Proper back navigation handling

---

## Phase 7: Testing & Finalization

### Step 7.1 — Unit Tests
- `CombineImagesUseCase` — verify pixel blending logic
- ViewModels — verify state transitions
- `ImageRepository` — verify save/load operations

### Step 7.2 — UI Tests
- Navigation flow tests
- Permission request flow
- Slider interaction tests

### Step 7.3 — Manual Testing Checklist
- [ ] Capture & Blend: pick overlay → camera preview with overlay → capture → draw mask → stitch → save
- [ ] Superimpose: pick base → pick overlay → draw mask → stitch → save
- [ ] Transparency slider works in camera and editor
- [ ] Rotation slider works with snap-to-zero
- [ ] Drawing rectangles defines correct mask area
- [ ] Saved image appears in device gallery
- [ ] Orientation handling for portrait/landscape photos
- [ ] Permission denied states handled gracefully

---

## Implementation Order

| Order | Task | Estimated Complexity |
|-------|------|---------------------|
| 1 | Phase 1: Project scaffolding, deps, Hilt, theme, nav | Medium |
| 2 | Phase 2: Home screen + photo picker | Low |
| 3 | Phase 5.3: ImageRepository (needed by other phases) | Medium |
| 4 | Phase 3: Camera screen with CameraX + overlay | High |
| 5 | Phase 4: Editor screen + drawing canvas | High |
| 6 | Phase 5.1-5.2: Image combination + save use cases | High |
| 7 | Phase 6: Permissions, error handling, polish | Medium |
| 8 | Phase 7: Testing | Medium |

---

## Key Improvements Over Original

1. **CameraX** instead of deprecated `Camera` API — lifecycle-aware, device-compatible
2. **Jetpack Compose** instead of XML layouts — declarative, reactive UI
3. **MVVM** with ViewModels + StateFlow — clean separation of concerns
4. **Hilt DI** — testable, modular architecture
5. **MediaStore API** — no raw file paths, works on all modern Android versions
6. **Photo Picker** — modern `PickVisualMedia` contract, no storage permission needed for picking
7. **Coroutines** instead of AsyncTask (deprecated) — structured concurrency
8. **Material 3** — modern design language
9. **Draggable overlay** — users can position the overlay image (enhancement)
10. **Undo support** for drawn shapes (enhancement)
