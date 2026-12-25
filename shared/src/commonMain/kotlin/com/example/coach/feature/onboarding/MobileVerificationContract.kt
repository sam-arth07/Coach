package com.example.coach.feature.onboarding

import com.example.coach.core.model.Country
import com.example.coach.core.model.DEFAULT_COUNTRY
import com.example.coach.designsystem.components.CoachSnackbarType

/**
 * MVI Contract for the Mobile Verification Screen.
 */
interface MobileVerificationContract {
    data class State(
        val mobileNumber: String = "",
        val selectedCountry: Country = DEFAULT_COUNTRY,
        val isCountryPickerOpen: Boolean = false,
        val isTermsAccepted: Boolean = false,
        val isLoading: Boolean = false
    ) {
        /** The number to send the code to, or null while it is incomplete. */
        val e164Number: String? get() = selectedCountry.toE164(mobileNumber)
        val isSendOtpEnabled: Boolean get() = isTermsAccepted && e164Number != null
    }

    sealed interface Intent {
        data class OnMobileNumberChange(val number: String) : Intent
        data object OnCountryClicked : Intent
        data class OnCountrySelected(val country: Country) : Intent
        data object OnCountryPickerDismissed : Intent
        data class OnTermsAcceptedChange(val accepted: Boolean) : Intent
        data object OnSendOtpClick : Intent
        data object OnTermsClick : Intent
        data object OnPrivacyPolicyClick : Intent
        data object OnBackClick : Intent
    }

    sealed interface Effect {
        data class MapsToOtp(val number: String) : Effect
        data object NavigateBack : Effect
        data class ShowSnackbar(
            val message: String,
            val type: CoachSnackbarType = CoachSnackbarType.Info
        ) : Effect
    }
}
