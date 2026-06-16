# Camera Improvements and Confirmation Workflow

Add a camera toggle feature and a manual confirmation step after capturing a selfie to prevent immediate navigation.

## Proposed Changes

### [Onboarding Feature]

#### [SelfieCaptureContract.kt](file:///C:/Users/Samarth/Desktop/Coach/shared/src/commonMain/kotlin/com/example/coach/feature/onboarding/SelfieCaptureContract.kt)

- Add `OnConfirmCapturedImage` and `OnRetakeClick` to the `Intent` interface.
- These intents will handle the user's choice after a photo is captured.

#### [SelfieCaptureViewModel.kt](file:///C:/Users/Samarth/Desktop/Coach/shared/src/commonMain/kotlin/com/example/coach/feature/onboarding/SelfieCaptureViewModel.kt)

- Update `handleIntent` to handle `OnConfirmCapturedImage` and `OnRetakeClick`.
- Move the navigation logic (`CompleteOnboarding`) from `processCapturedImage` to the `OnConfirmCapturedImage` handler.
- `processCapturedImage` will now only update the state with the captured bytes.
- `OnRetakeClick` will clear the `capturedPhotoBytes` in the state.

#### [SelfieCaptureScreen.kt](file:///C:/Users/Samarth/Desktop/Coach/shared/src/commonMain/kotlin/com/example/coach/feature/onboarding/SelfieCaptureScreen.kt)

- **Camera Toggle**: Add a `CoachIconButton` (using a flip/camera-switch icon) as an overlay on the `PeekabooCamera` to call `cameraState.toggleCamera()`.
- **Confirmation UI**:
    - When a photo is captured (`capturedPhotoBytes != null`), display two primary actions: "Confirm & Continue" and "Retake Photo".
    - Clicking "Confirm & Continue" will trigger `OnConfirmCapturedImage`.
    - Clicking "Retake Photo" will trigger `OnRetakeClick` and show the camera again.
- Update the bottom action section to support these new states.

---

## Verification Plan

### Automated Tests
- No new automated tests planned as this is primarily a UI/Flow change.

### Manual Verification
1. **Camera Toggle**:
   - Open the Selfie Capture screen.
   - Click "Capture Selfie".
   - Click the camera toggle button.
   - Verify that the camera switches between front and back.
2. **Confirmation Workflow**:
   - Capture a photo.
   - Verify that the app stays on the current screen and shows the captured image.
   - Verify that "Confirm" and "Retake" buttons are visible.
   - Click "Retake":
     - Verify that the image is cleared and the camera opens again.
   - Click "Confirm":
     - Verify that the loading state is shown.
     - Verify that the app navigates to the next screen after the simulated delay.
