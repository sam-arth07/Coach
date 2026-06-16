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
import com.preat.peekaboo.ui.camera.PeekabooCamera
import com.preat.peekaboo.ui.camera.rememberPeekabooCameraState

/**
 * Pixel-perfect implementation of the "Take a Quick Selfie" Screen with Peekaboo.
 */
@Composable
fun SelfieCaptureScreen(
    state: SelfieCaptureContract.State,
    effect: SharedFlow<SelfieCaptureContract.Effect>,
    onIntent: (SelfieCaptureContract.Intent) -> Unit
) {
    var showCamera by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // Peekaboo Camera State
    val cameraState = rememberPeekabooCameraState(
        onCapture = { bytes: ByteArray? ->
            showCamera = false
            if (bytes != null) {
                onIntent(SelfieCaptureContract.Intent.OnImageCaptured(bytes))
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
            bytes.firstOrNull()?.let {
                onIntent(SelfieCaptureContract.Intent.OnImageCaptured(it))
            } ?: onIntent(SelfieCaptureContract.Intent.OnCaptureCancelled)
        }
    )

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

    CoachBaseScreen(
        isLoading = state.isLoading,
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
                isLoading = state.isLoading,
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
                isLoading = state.isLoading,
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
                isLoading = state.isLoading,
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
                    if (showCamera) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            PeekabooCamera(
                                state = cameraState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape),
                                permissionDeniedContent = {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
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
                                            onClick = { showCamera = false },
                                            variant = CoachButtonVariant.Outlined
                                        )
                                    }
                                }
                            )
                        }
                    } else if (capturedBitmap != null) {
                        Image(
                            bitmap = capturedBitmap,
                            contentDescription = "Selfie",
                            modifier = Modifier
                                .fillMaxSize()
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
            
            // Camera Controls (Placement: Below the circular preview)
            if (showCamera) {
                Spacer(modifier = Modifier.height(CoachTheme.spacing.medium))
                
                IconButton(
                    onClick = { cameraState.toggleCamera() },
                    modifier = Modifier
                        .size(48.dp)
                        .background(CoachTheme.colors.surfaceSecondary, CircleShape)
                        .border(1.dp, CoachTheme.colors.inputBorder, CircleShape)
                ) {
                    Icon(
                        painter = rememberVectorPainter(Lucide.SwitchCamera),
                        contentDescription = "Switch Camera",
                        tint = CoachTheme.colors.brandPrimary,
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
                if (state.capturedPhotoBytes != null) {
                    CoachButton(
                        text = "Confirm & Continue",
                        onClick = { onIntent(SelfieCaptureContract.Intent.OnConfirmCapturedImage) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.isLoading,
                        loading = state.isLoading,
                        variant = CoachButtonVariant.Filled
                    )

                    CoachButton(
                        text = "Retake Photo",
                        onClick = { 
                            onIntent(SelfieCaptureContract.Intent.OnRetakeClick)
                            showCamera = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.isLoading,
                        variant = CoachButtonVariant.Outlined
                    )
                } else {
                    CoachButton(
                        text = if (showCamera) "Take Photo" else "Capture Selfie",
                        onClick = { 
                            if (showCamera) {
                                cameraState.capture()
                            } else {
                                showCamera = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.isLoading,
                        loading = state.isLoading,
                        variant = CoachButtonVariant.Filled
                    )

                    if (showCamera) {
                        CoachButton(
                            text = "Cancel",
                            onClick = { showCamera = false },
                            modifier = Modifier.fillMaxWidth(),
                            variant = CoachButtonVariant.Outlined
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
                        color = CoachTheme.colors.textSecondary
                    ),
                    onClick = { offset ->
                        footerText.getStringAnnotations(tag = "UPLOAD", start = offset, end = offset)
                            .firstOrNull()?.let {
                                pickerLauncher.launch()
                            }
                    }
                )

                Spacer(modifier = Modifier.height(CoachTheme.spacing.medium))
            }
        }
    }
}
