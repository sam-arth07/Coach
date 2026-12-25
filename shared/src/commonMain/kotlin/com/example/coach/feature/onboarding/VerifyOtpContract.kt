package com.example.coach.feature.onboarding

import com.example.coach.core.session.SessionState
import com.example.coach.designsystem.components.CoachSnackbarType

/**
 * MVI Contract for the OTP Verification Screen.
 */
interface VerifyOtpContract {
    data class State(
        val phoneNumber: String = "",
        val otpCode: String = "",
        val timerText: String = "",
        val isResendEnabled: Boolean = false,
        val isVerifyEnabled: Boolean = false,
        val isLoading: Boolean = false,
        /** The code was right. The screen celebrates that and then sends [Intent.OnCelebrationEnd]. */
        val isVerified: Boolean = false,
        /** Counts the codes that were asked for, so each text message is waited for. */
        val codeRequest: Int = 0
    )

    sealed interface Intent {
        /** Binds the number the user entered on the previous screen (from the route key). */
        data class Load(val phoneNumber: String) : Intent
        data class OnOtpChange(val otp: String) : Intent
        data object OnResendClick : Intent
        data object OnVerifyClick : Intent
        data object OnCelebrationEnd : Intent
        data object OnBackClick : Intent
    }

    sealed interface Effect {
        /**
         * Signed in: on to the photo, or home for someone who already has one. If the account
         * couldn't be loaded, the launch screen offers a retry.
         */
        data class SessionResolved(val session: SessionState) : Effect
        data object NavigateBack : Effect
        data class ShowSnackbar(
            val message: String,
            val type: CoachSnackbarType = CoachSnackbarType.Info
        ) : Effect
    }
}
