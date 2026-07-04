package com.example.coach.feature.onboarding

import com.example.coach.designsystem.components.CoachSnackbarType

/**
 * MVI Contract for the Mobile Verification Screen.
 */
interface MobileVerificationContract {
    data class State(
        val mobileNumber: String = "",
        val isTermsAccepted: Boolean = false,
        val isSendOtpEnabled: Boolean = false,
        val isLoading: Boolean = false,
        val error: String? = null
    )

    sealed interface Intent {
        data class OnMobileNumberChange(val number: String) : Intent
        data class OnTermsAcceptedChange(val accepted: Boolean) : Intent
        data object OnSendOtpClick : Intent
        data object OnTermsClick : Intent
        data object OnPrivacyPolicyClick : Intent
        data object Refresh : Intent
    }

    sealed interface Effect {
        data class MapsToOtp(val number: String) : Effect
        data class ShowSnackbar(
            val message: String,
            val type: CoachSnackbarType = CoachSnackbarType.Info
        ) : Effect
    }
}
