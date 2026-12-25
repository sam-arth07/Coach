package com.example.coach.feature.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant
import com.example.coach.designsystem.components.CoachConfirmDialog
import com.example.coach.designsystem.theme.CoachTheme
import com.preat.peekaboo.image.picker.SelectionMode
import com.preat.peekaboo.image.picker.rememberImagePickerLauncher
import com.preat.peekaboo.image.picker.toImageBitmap

/**
 * The last step: a photo for the profile. The camera takes it by itself once the face is well
 * placed, see [SelfieCameraStep]; then the person decides whether to use it.
 */
@Composable
fun SelfieCaptureScreen(
    state: SelfieCaptureContract.State,
    onIntent: (SelfieCaptureContract.Intent) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = true,
        onBackCompleted = { onIntent(SelfieCaptureContract.Intent.OnBackClick) }
    )
    val photo = rememberPhoto(state.capturedPhotoBytes)

    // Kept here so the picked photo still arrives when the camera has given way to the review.
    var isChoosingPhoto by remember { mutableStateOf(false) }
    val gallery = rememberImagePickerLauncher(
        selectionMode = SelectionMode.Single,
        scope = rememberCoroutineScope(),
        onResult = { photos ->
            isChoosingPhoto = false
            photos.firstOrNull()?.let { onIntent(SelfieCaptureContract.Intent.OnImageCaptured(it)) }
        }
    )
    // Android's gallery is a screen of its own, which doesn't always say that it was closed.
    LifecycleResumeEffect(Unit) {
        isChoosingPhoto = false
        onPauseOrDispose { }
    }

    when {
        state.isDone -> OnboardingDoneScreen(
            photo = photo,
            isCoach = state.isCoach,
            onContinue = { onIntent(SelfieCaptureContract.Intent.OnFinishClick) },
            modifier = modifier
        )
        state.capturedPhotoBytes != null -> SelfieReview(state, photo, onIntent, modifier)
        else -> SelfieCameraStep(
            isPaused = state.isConfirmingCancel || isChoosingPhoto,
            onIntent = onIntent,
            onGalleryClick = {
                isChoosingPhoto = true
                gallery.launch()
            },
            onResume = { isChoosingPhoto = false },
            modifier = modifier
        )
    }

    if (state.isConfirmingCancel) {
        LeaveDialog(onIntent)
    }
}

@Composable
private fun LeaveDialog(onIntent: (SelfieCaptureContract.Intent) -> Unit) {
    CoachTheme {
        CoachConfirmDialog(
            title = "Leave without a photo?",
            message = "It's the last step, and people like to see who they are talking to. " +
                "You can also add it later: the app will ask again.",
            confirmText = "Leave",
            dismissText = "Keep going",
            onConfirm = { onIntent(SelfieCaptureContract.Intent.OnCancelConfirmed) },
            onDismiss = { onIntent(SelfieCaptureContract.Intent.OnCancelDismissed) }
        )
    }
}

@Composable
private fun SelfieReview(
    state: SelfieCaptureContract.State,
    photo: ImageBitmap?,
    onIntent: (SelfieCaptureContract.Intent) -> Unit,
    modifier: Modifier = Modifier
) {
    OnboardingStepScreen(
        step = OnboardingStep.Photo,
        title = if (photo == null) "That photo won't open" else "Looking good!",
        subtitle = if (photo == null) "Please try another one." else "This is what people see on your profile.",
        onBack = { onIntent(SelfieCaptureContract.Intent.OnBackClick) },
        modifier = modifier,
        isLoading = state.isLoading,
        actions = {
            CoachButton(
                text = "Use this photo",
                onClick = { onIntent(SelfieCaptureContract.Intent.OnConfirmCapturedImage) },
                modifier = Modifier.fillMaxWidth(),
                enabled = photo != null,
                loading = state.isLoading
            )
            CoachButton(
                text = "Take another",
                onClick = { onIntent(SelfieCaptureContract.Intent.OnRetakeClick) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isLoading,
                variant = CoachButtonVariant.Outlined
            )
        }
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            SelfieFrame(progress = if (photo == null) 0f else 1f) {
                if (photo != null) {
                    Image(
                        bitmap = photo,
                        contentDescription = "Your photo",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberPhoto(bytes: ByteArray?): ImageBitmap? = remember(bytes) {
    try {
        bytes?.toImageBitmap()
    } catch (@Suppress("TooGenericExceptionCaught", "SwallowedException") e: Exception) {
        // Each platform throws its own when a file from the gallery isn't a picture.
        null
    }
}
