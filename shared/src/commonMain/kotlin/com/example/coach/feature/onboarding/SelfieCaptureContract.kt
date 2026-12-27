package com.example.coach.feature.onboarding

import com.example.coach.designsystem.components.CoachSnackbarType

/**
 * MVI Contract for the Selfie Capture Screen.
 */
interface SelfieCaptureContract {
    data class State(
        val capturedPhotoBytes: ByteArray? = null,
        val isLoading: Boolean = false,
        /** The photo is saved and onboarding is over; the screen celebrates that until it is left. */
        val isDone: Boolean = false,
        val isCoach: Boolean = false,
        /** For the congratulations. */
        val firstName: String = "",
        val isConfirmingCancel: Boolean = false
    )

    sealed interface Intent {
        data class OnImageCaptured(val bytes: ByteArray) : Intent
        data object OnConfirmCapturedImage : Intent
        data object OnRetakeClick : Intent
        data object OnCaptureError : Intent

        /** The back arrow or gesture, whatever the screen is showing. */
        data object OnBackClick : Intent
        data object OnCancelConfirmed : Intent
        data object OnCancelDismissed : Intent
        data object OnFinishClick : Intent
    }

    sealed interface Effect {
        data class ShowSnackbar(
            val message: String,
            val type: CoachSnackbarType = CoachSnackbarType.Info
        ) : Effect

        /** Home; a coach goes on to their profile, which learners need to see before booking. */
        data class CompleteOnboarding(val isCoach: Boolean) : Effect
        data object NavigateBack : Effect
    }
}
