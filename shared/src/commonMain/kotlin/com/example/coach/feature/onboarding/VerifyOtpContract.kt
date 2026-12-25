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
        val timerText: String = "00:30s",
        val isResendEnabled: Boolean = false,
        val isVerifyEnabled: Boolean = false,
        val isLoading: Boolean = false,
        val error: String? = null
    )

    sealed interface Intent {
        /** Binds the number the user entered on the previous screen (from the route key). */
        data class Load(val phoneNumber: String) : Intent
        data class OnOtpChange(val otp: String) : Intent
        data object OnResendClick : Intent
        data object OnVerifyClick : Intent
        data object Refresh : Intent
    }

    sealed interface Effect {
        data object MapsToVerificationSuccess : Effect

        /** The code was right, but the account behind it couldn't be loaded; the launch screen offers a retry. */
        data class SessionUnresolved(val session: SessionState) : Effect
        data class ShowSnackbar(
            val message: String,
            val type: CoachSnackbarType = CoachSnackbarType.Info
        ) : Effect
    }
}
