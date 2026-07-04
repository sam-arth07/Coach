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
import kotlinx.coroutines.flow.SharedFlow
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
    effect: SharedFlow<SelfieCaptureContract.Effect>,
    onIntent: (SelfieCaptureContract.Intent) -> Unit
) {
    // UI state to control whether we should SHOW the camera or the result.
    // We don't immediately remove the camera from the hierarchy; we just overlay it.
    var uiMode by remember { mutableStateOf(if (state.capturedPhotoBytes == null) UiMode.CAMERA else UiMode.PREVIEW) }
    var isFrontCameraUsed by remember { mutableStateOf(false) }
    var currentCameraMode by remember { mutableStateOf<CameraMode>(CameraMode.Front) }
    val scope = rememberCoroutineScope()

    // Peekaboo Camera State
    val cameraState = rememberPeekabooCameraState(
        initialCameraMode = CameraMode.Front,
        onCapture = { bytes: ByteArray? ->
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

    // Handle back press or external state changes
    LaunchedEffect(state.capturedPhotoBytes) {
        if (state.capturedPhotoBytes == null) {
            uiMode = UiMode.CAMERA
        }
    }

    // Side Effect Handling
    LaunchedEffect(effect) {
        effect.collect { sideEffect ->
            when (sideEffect) {
                is SelfieCaptureContract.Effect.ShowSnackbar -> {
                    CoachSnackbarManager.showMessage(sideEffect.message)
                }
                else -> {}
            }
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

    val isLoading = state.isLoading || cameraState.isCapturing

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

            // Header Section
            CoachShimmerBox(
                isLoading = isLoading,
                modifier = Modifier.fillMaxWidth(0.6f).height(32.dp)
            ) {
                Text(
                    text = state.title,
                    style = CoachTheme.typography.headlineMedium,
                    color = CoachTheme.colors.textPrimary,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(CoachTheme.spacing.small))

            CoachShimmerBox(
                isLoading = isLoading,
                modifier = Modifier.fillMaxWidth(0.8f).height(48.dp)
            ) {
                Text(
                    text = state.subtitle,
                    style = CoachTheme.typography.bodyLarge,
                    color = CoachTheme.colors.textSecondary,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            // Large Circular Image Container
            CoachShimmerBox(
                isLoading = isLoading,
                modifier = Modifier.size(280.dp),
                shape = CircleShape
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
                                        text = "Cancel",
                                        onClick = { uiMode = UiMode.PREVIEW },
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
                            if (isLoading) CoachTheme.colors.surfaceSecondary.copy(alpha = 0.5f) 
                            else CoachTheme.colors.surfaceSecondary, 
                            CircleShape
                        )
                        .border(
                            1.dp, 
                            if (isLoading) CoachTheme.colors.inputBorder.copy(alpha = 0.5f) 
                            else CoachTheme.colors.inputBorder, 
                            CircleShape
                        )
                ) {
                    Icon(
                        painter = rememberVectorPainter(Lucide.SwitchCamera),
                        contentDescription = "Switch Camera",
                        tint = if (isLoading) CoachTheme.colors.brandPrimary.copy(alpha = 0.5f) 
                               else CoachTheme.colors.brandPrimary,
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
                        text = if (uiMode == UiMode.CAMERA) "Take Photo" else "Capture Selfie",
                        onClick = { 
                            if (uiMode == UiMode.CAMERA) {
                                onIntent(SelfieCaptureContract.Intent.OnCaptureSelfieClick)
                                cameraState.capture()
                            } else {
                                uiMode = UiMode.CAMERA
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isLoading,
                        loading = isLoading,
                        variant = CoachButtonVariant.Filled
                    )

                    if (uiMode == UiMode.CAMERA) {
                        CoachButton(
                            text = "Cancel",
                            onClick = { uiMode = UiMode.PREVIEW },
                            modifier = Modifier.fillMaxWidth(),
                            variant = CoachButtonVariant.Outlined,
                            enabled = !isLoading
                        )
                    }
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
                            color = if (isLoading) CoachTheme.colors.textSecondary.copy(alpha = 0.5f) 
                                    else CoachTheme.colors.textSecondary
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
    }
}

private enum class UiMode {
    CAMERA,
    PREVIEW
}
