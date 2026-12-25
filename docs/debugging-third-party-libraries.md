# Debugging third-party library issues

A playbook for diagnosing misbehaving third-party libraries in this project, built
from a real incident. Case study first, method second.

> Peekaboo's camera has since been replaced by our own (`core/camera/`); the method below still applies.

## Case study: peekaboo camera capture → infinite loader (fixed 2026-07-04)

**Symptom:** On the selfie onboarding screen, tapping "Take Photo" left the loader
spinning forever with every button disabled. Picking from the gallery worked fine.

**Root cause (a chain of four links, two ours, two the library's):**

1. `SelfieCaptureScreen` computed `isLoading = state.isLoading || cameraState.isCapturing`,
   i.e. it gated the whole screen on a library-owned flag.
2. `CoachShimmerBox` *removes* its content from composition while loading (it's an
   `if (isLoading) shimmer else content()`, not an overlay). The camera circle was
   wrapped in one, so the instant `capture()` set `isCapturing = true`, the very next
   frame disposed `PeekabooCamera`.
3. Disposing the camera runs peekaboo's `onDispose { cameraProvider?.unbindAll() }`
   and nulls its internal `triggerCaptureAnchor`. CameraX aborts the in-flight
   `takePicture()` and reports it through `onError`.
4. Peekaboo's `ImageCaptureCallback` (v0.5.2) only overrides `onCaptureSuccess` —
   `onError` is silently dropped, so `stopCapturing()` never runs. `isCapturing`
   stays `true` forever, and its setter is `internal`, so app code cannot reset it.

Result: a deterministic deadlock. Gallery was unaffected because the image picker
never touches `PeekabooCameraState`.

**Fix (all in `SelfieCaptureScreen.kt`):**

- Replaced the dependency on `cameraState.isCapturing` with a locally owned
  `isTakingPhoto` flag, reset in the `onCapture` callback and by a 10s watchdog
  `LaunchedEffect` that fires an `OnCaptureError` intent if no result ever arrives
  (covers peekaboo's swallowed `onError`).
- Removed the `CoachShimmerBox` around the camera circle so the camera is never
  taken out of composition while a capture is in flight (visibility during
  preview is still handled by the alpha trick, which keeps it composed).
- Guarded `capture()` behind `cameraState.isCameraReady` — calling it before the
  camera binds sets `isCapturing = true` and invokes a null anchor, i.e. it
  silently does nothing while still flipping the stuck flag.

## The method (what actually found this)

1. **Diff the working path against the broken path.** Gallery worked, camera didn't.
   The only thing the camera path touched that gallery didn't was
   `cameraState.isCapturing` → that flag was the prime suspect within minutes.
2. **Read the library's source at the exact pinned version — never from memory or
   docs.** Get the version from `gradle/libs.versions.toml`, then pull the files:
   `https://raw.githubusercontent.com/<owner>/<repo>/v<version>/<path>` (peekaboo is
   `onseok/peekaboo`; note the `v` tag prefix). Trace the suspect flag: where is it
   set true, and *every* place it's set back false. If any set-true path has no
   matching reset (here: error paths), you've likely found it.
3. **Check the failure-path callbacks specifically.** Libraries commonly wire the
   happy path and forget `onError` / cancellation. An un-overridden error callback
   plus a UI gated on the "in progress" flag equals a hang.
4. **Check lifecycle/disposal interactions.** In Compose, anything that removes a
   library composable from composition (`if`-based loaders like `CoachShimmerBox`,
   `AnimatedVisibility`, navigation) runs its `DisposableEffect`s. If the library
   holds native resources (camera, player, sensors), disposal mid-operation is a
   classic way to trigger the forgotten error path from step 3.
5. **Check what you can't reach.** `internal set` / private state means once the
   library wedges, the app can't unwedge it. Rule: never gate app-critical UI
   solely on library-owned state — mirror it in a flag you own, and add a timeout
   watchdog as the escape hatch.

## Rules of thumb distilled

- Own your loading flags; treat library progress flags as advisory, not as gates.
- Keep composables that own native resources in composition during async work;
  hide with `alpha`/overlays, never with `if`.
- Every "start operation" needs a guaranteed "end" — if the library can't promise
  one, a watchdog timeout must.
- Pin-version source reading beats documentation, changelogs, and guesswork.
