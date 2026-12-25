package com.example.coach.feature.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.SwitchCamera
import com.example.coach.designsystem.components.*
import com.example.coach.designsystem.theme.CoachTheme
import com.preat.peekaboo.image.picker.SelectionMode
import com.preat.peekaboo.image.picker.rememberImagePickerLauncher
import com.preat.peekaboo.image.picker.toImageBitmap
import com.preat.peekaboo.ui.camera.CameraMode
import com.preat.peekaboo.ui.camera.PeekabooCamera
import com.preat.peekaboo.ui.camera.rememberPeekabooCameraState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Pixel-perfect implementation of the "Take a Quick Selfie" Screen with Peekaboo.
 *
 * NOTE on "BufferQueue has been abandoned":
 * This error occurs when the SurfaceView is detached while the camera is still streaming.
 * We solve this by keeping the camera alive in the background until the captured result is fully processed.
 */
@Composable
fun SelfieCaptureScreen(
    state: SelfieCaptureContract.State,
    onIntent: (SelfieCaptureContract.Intent) -> Unit
) {
    // UI state to control whether we should SHOW the camera or the result.
    // We don't immediately remove the camera from the hierarchy; we just overlay it.
    var uiMode by remember { mutableStateOf(if (state.capturedPhotoBytes == null) UiMode.CAMERA else UiMode.PREVIEW) }
    var isFrontCameraUsed by remember { mutableStateOf(false) }
    var currentCameraMode by remember { mutableStateOf<CameraMode>(CameraMode.Front) }
    // Capture-in-flight flag owned by us. Never gate UI on cameraState.isCapturing:
    // peekaboo's ImageCaptureCallback only overrides onCaptureSuccess, so a failed
    // capture never resets isCapturing, and its setter is internal — once stuck true,
    // app code has no way to clear it.
    var isTakingPhoto by remember { mutableStateOf(false) }
    var showCancelDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // Peekaboo Camera State
    val cameraState = rememberPeekabooCameraState(
        initialCameraMode = CameraMode.Front,
        onCapture = { bytes: ByteArray? ->
            isTakingPhoto = false
            if (bytes != null) {
                isFrontCameraUsed = currentCameraMode == CameraMode.Front
                onIntent(SelfieCaptureContract.Intent.OnImageCaptured(bytes))
                // Delay switching UI mode to allow native layer to settle
                scope.launch {
                    delay(200)
                    uiMode = UiMode.PREVIEW
                }
            } else {
                onIntent(SelfieCaptureContract.Intent.OnCaptureCancelled)
            }
        }
    )

    // Peekaboo Image Picker Launcher
    val pickerLauncher = rememberImagePickerLauncher(
        selectionMode = SelectionMode.Single,
        scope = scope,
        onResult = { bytes: List<ByteArray> ->
            uiMode = UiMode.PREVIEW
            isFrontCameraUsed = false
            bytes.firstOrNull()?.let {
                onIntent(SelfieCaptureContract.Intent.OnImageCaptured(it))
            } ?: onIntent(SelfieCaptureContract.Intent.OnCaptureCancelled)
        }
    )

    // Watchdog: peekaboo swallows capture errors (no onError override in its
    // ImageCaptureCallback), so if no result ever arrives, unstick the UI and
    // surface an error instead of spinning forever.
    LaunchedEffect(isTakingPhoto) {
        if (isTakingPhoto) {
            delay(10_000)
            isTakingPhoto = false
            onIntent(SelfieCaptureContract.Intent.OnCaptureError("Couldn't capture photo. Please try again."))
        }
    }

    // Handle back press or external state changes
    LaunchedEffect(state.capturedPhotoBytes) {
        if (state.capturedPhotoBytes == null) {
            uiMode = UiMode.CAMERA
        }
    }

    // Platform-agnostic Image Decoding (Peekaboo utility)
    val capturedBitmap: ImageBitmap? = remember(state.capturedPhotoBytes) {
        state.capturedPhotoBytes?.let {
            try {
                it.toImageBitmap()
            } catch (_: Exception) {
                null
            }
        }
    }

    val isLoading = state.isLoading || isTakingPhoto

    CoachBaseScreen(
        isLoading = isLoading,
        error = state.error,
        onRetry = { onIntent(SelfieCaptureContract.Intent.Refresh) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = CoachTheme.spacing.large),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(CoachTheme.spacing.huge))

            // Header Section — loading is handled by CoachBaseScreen's overlay.
            Text(
                text = state.title,
                style = CoachTheme.typography.headlineMedium,
                color = CoachTheme.colors.textPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(CoachTheme.spacing.small))

            Text(
                text = state.subtitle,
                style = CoachTheme.typography.bodyLarge,
                color = CoachTheme.colors.textSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.weight(1f))

            // Large Circular Image Container.
            // Deliberately NOT wrapped in CoachShimmerBox: the shimmer removes its
            // content from composition while loading, which disposes PeekabooCamera
            // mid-capture — CameraX unbindAll() aborts the pending takePicture,
            // peekaboo drops the onError callback, and isCapturing never resets,
            // leaving the screen in an infinite loader.
            Box(
                modifier = Modifier.size(280.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(280.dp)
                        .border(
                            width = 4.dp,
                            color = CoachTheme.colors.inputBorder,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    // ROBUST SOLUTION: Always keep PeekabooCamera in composition but control visibility
                    // This prevents "BufferQueue abandoned" error by not detaching the SurfaceView
                    // until we are absolutely sure we don't need it.
                    PeekabooCamera(
                        state = cameraState,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .graphicsLayer {
                                // Hide camera by setting alpha 0 instead of removing it
                                alpha = if (uiMode == UiMode.CAMERA) 1f else 0f
                            },
                        permissionDeniedContent = {
                            if (uiMode == UiMode.CAMERA) {
                                Column(
                                    modifier = Modifier.fillMaxSize().background(CoachTheme.colors.surfaceSecondary),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "Camera permission denied.",
                                        style = CoachTheme.typography.bodyMedium,
                                        color = CoachTheme.colors.feedbackError,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(CoachTheme.spacing.small))
                                    CoachButton(
                                        text = "Go Back",
                                        // Permission denied — nothing in progress to lose,
                                        // so leave directly without the confirm dialog.
                                        onClick = { onIntent(SelfieCaptureContract.Intent.OnCancelClick) },
                                        variant = CoachButtonVariant.Outlined,
                                        enabled = !isLoading
                                    )
                                }
                            }
                        }
                    )

                    // Overlay the captured result when ready
                    if (uiMode == UiMode.PREVIEW) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(CoachTheme.colors.surfacePrimary)
                        ) {
                            if (capturedBitmap != null) {
                                Image(
                                    bitmap = capturedBitmap,
                                    contentDescription = "Selfie",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            if (isFrontCameraUsed) {
                                                scaleX = -1f
                                            }
                                        }
                                        .clip(CircleShape),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                )
                            } else {
                                CoachAvatar(
                                    size = 280.dp,
                                    modifier = Modifier.clip(CircleShape)
                                )
                            }
                        }
                    }
                }
            }

            // Camera Controls (Placement: Below the circular preview)
            if (uiMode == UiMode.CAMERA) {
                Spacer(modifier = Modifier.height(CoachTheme.spacing.medium))

                IconButton(
                    onClick = {
                        cameraState.toggleCamera()
                        currentCameraMode = if (currentCameraMode == CameraMode.Front) CameraMode.Back else CameraMode.Front
                    },
                    enabled = !isLoading,
                    modifier = Modifier
                        .size(48.dp)
                        .background(
                            if (isLoading) {
                                CoachTheme.colors.surfaceSecondary.copy(alpha = 0.5f)
                            } else {
                                CoachTheme.colors.surfaceSecondary
                            },
                            CircleShape
                        )
                        .border(
                            1.dp,
                            if (isLoading) {
                                CoachTheme.colors.inputBorder.copy(alpha = 0.5f)
                            } else {
                                CoachTheme.colors.inputBorder
                            },
                            CircleShape
                        )
                ) {
                    Icon(
                        painter = rememberVectorPainter(Lucide.SwitchCamera),
                        contentDescription = "Switch Camera",
                        tint = if (isLoading) {
                            CoachTheme.colors.brandPrimary.copy(alpha = 0.5f)
                        } else {
                            CoachTheme.colors.brandPrimary
                        },
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Action & Footer Section
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)
            ) {
                if (uiMode == UiMode.PREVIEW && state.capturedPhotoBytes != null) {
                    CoachButton(
                        text = "Confirm & Continue",
                        onClick = {
                            onIntent(SelfieCaptureContract.Intent.OnConfirmCapturedImage)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isLoading,
                        loading = isLoading,
                        variant = CoachButtonVariant.Filled
                    )

                    CoachButton(
                        text = "Retake Photo",
                        onClick = {
                            onIntent(SelfieCaptureContract.Intent.OnRetakeClick)
                            uiMode = UiMode.CAMERA
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isLoading,
                        variant = CoachButtonVariant.Outlined
                    )
                } else {
                    CoachButton(
                        text = "Take Photo",
                        onClick = {
                            if (cameraState.isCameraReady) {
                                onIntent(SelfieCaptureContract.Intent.OnCaptureSelfieClick)
                                isTakingPhoto = true
                                cameraState.capture()
                            } else {
                                // capture() with no camera bound sets isCapturing=true
                                // and silently does nothing — never call it early.
                                onIntent(SelfieCaptureContract.Intent.OnCaptureError("Camera isn't ready yet. Please try again."))
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isLoading,
                        loading = isLoading,
                        variant = CoachButtonVariant.Filled
                    )

                    CoachButton(
                        text = "Cancel",
                        onClick = { showCancelDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        variant = CoachButtonVariant.Outlined,
                        enabled = !isLoading
                    )
                }

                Text(
                    text = "Make sure your face is well lit and visible.",
                    style = CoachTheme.typography.labelMedium,
                    color = CoachTheme.colors.textSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(CoachTheme.spacing.large))

                if (state.capturedPhotoBytes == null && uiMode == UiMode.CAMERA) {
                    val footerText = buildAnnotatedString {
                        append("Having trouble? ")
                        pushStringAnnotation(tag = "UPLOAD", annotation = "upload")
                        withStyle(
                            style = SpanStyle(
                                color = CoachTheme.colors.brandPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        ) {
                            append("Upload from Gallery.")
                        }
                        pop()
                    }

                    androidx.compose.foundation.text.ClickableText(
                        text = footerText,
                        style = CoachTheme.typography.bodyMedium.copy(
                            textAlign = TextAlign.Center,
                            color = if (isLoading) {
                                CoachTheme.colors.textSecondary.copy(alpha = 0.5f)
                            } else {
                                CoachTheme.colors.textSecondary
                            }
                        ),
                        onClick = { offset ->
                            if (!isLoading) {
                                footerText.getStringAnnotations(tag = "UPLOAD", start = offset, end = offset)
                                    .firstOrNull()?.let {
                                        onIntent(SelfieCaptureContract.Intent.OnUploadFromGalleryClick)
                                        pickerLauncher.launch()
                                    }
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(CoachTheme.spacing.medium))
            }
        }

        if (showCancelDialog) {
            CoachConfirmDialog(
                title = "Cancel selfie verification?",
                message = "A selfie is required to finish setting up your account. You'll be taken back and can complete this step later.",
                confirmText = "Yes, Cancel",
                dismissText = "Keep Going",
                onConfirm = {
                    showCancelDialog = false
                    onIntent(SelfieCaptureContract.Intent.OnCancelClick)
                },
                onDismiss = { showCancelDialog = false }
            )
        }
    }
}

private enum class UiMode {
    CAMERA,
    PREVIEW
}
