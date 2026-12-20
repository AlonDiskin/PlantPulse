# Media capture (camera, microphone)

## What the application can ask for
- **Take a photo** or **record a video** (in-app capture or via the
  system camera app).
- **Scan** something with the camera (barcode/QR, document) -> a decoded value.
- **Record audio**; measure sound level.
- Pick existing photos/videos (see external-apps: system picker).

## Semantics
- Results are media items (opaque references or bytes) plus metadata
  (size, duration, time). Scanning returns decoded domain values.
- Quality/resolution choices affect size and time.

## Delivery
- Capture via system app or picker: **one-shot** with UI, may be cancelled.
- In-app preview/scanning: **stream** of results while the screen is active.
- Audio level: **stream**.

## Availability
- Most phones have cameras; some devices lack a back camera, flash or autofocus.
- Microphone may be in use by another app.

## Consent
- `Camera` / `Microphone` for in-app capture.
- Using the system camera app or picker for a one-off photo usually
  needs no camera consent (the user acts in the other app).
- Users see system indicators while camera/microphone are in use.

## Lifecycle and background
**Foreground only.** Background camera/microphone access is not possible
for normal apps (audio recording in background needs a user-visible ongoing operation).

## Failure modes
Consent denied, hardware busy or missing, user cancelled, storage full,
scan not found within time.

## Cost
High battery while active; media files consume storage.

## Contract sketch
```kotlin
interface CodeScanner {
    suspend fun status(): CapabilityStatus
    fun scans(formats: Set<CodeFormat>): Flow<ScannedCode>     // active while collected (foreground)
}

interface PhotoCapture {
    suspend fun status(): CapabilityStatus
    // performed with UI by presentation; application receives the outcome
}
sealed interface CaptureOutcome {
    data class Captured(val media: MediaRef) : CaptureOutcome
    data object Cancelled : CaptureOutcome
    data class Failed(val reason: CaptureFailure) : CaptureOutcome
}
```

## Do NOT put in the contract
Camera APIs, use-cases/lifecycles of camera libraries, URIs/file
providers, codecs, image formats.

## Notes (version-specific, maintained by infrastructure)
-
