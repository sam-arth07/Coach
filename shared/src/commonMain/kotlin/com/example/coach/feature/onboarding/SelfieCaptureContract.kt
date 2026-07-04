package com.example.coach.feature.onboarding

import com.example.coach.core.session.UserRole
import com.example.coach.designsystem.components.CoachSnackbarType

/**
 * MVI Contract for the Selfie Capture Screen.
 */
interface SelfieCaptureContract {
    data class State(
        val capturedPhotoBytes: ByteArray? = null,
        val isLoading: Boolean = false,
        val error: String? = null,
        val title: String = "Take a Quick Selfie",
        val subtitle: String = "We'll match this with your verified Aadhaar photo to confirm your identity."
    )

    sealed interface Intent {
        data object OnCaptureSelfieClick : Intent
        data object OnUploadFromGalleryClick : Intent
        data class OnImageCaptured(val bytes: ByteArray) : Intent
        data object OnConfirmCapturedImage : Intent
        data object OnRetakeClick : Intent
        data object OnCaptureCancelled : Intent
        data object OnCancelClick : Intent
        data class OnCaptureError(val message: String) : Intent
        data object Refresh : Intent
    }

    sealed interface Effect {
        data class ShowSnackbar(
            val message: String,
            val type: CoachSnackbarType = CoachSnackbarType.Info
        ) : Effect
        data class CompleteOnboarding(val role: UserRole) : Effect
        data object NavigateBack : Effect
        data object MapsToPermissions : Effect
    }
}
